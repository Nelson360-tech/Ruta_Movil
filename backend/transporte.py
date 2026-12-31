import math
import os
import sqlite3
from pathlib import Path
from typing import Optional

from fastapi import APIRouter, Depends, Header, HTTPException

DB = Path(__file__).parent / "gtfs.db"
TIPOS = {0: "metro ligero", 1: "metro", 2: "cercanías", 3: "autobús"}


def comprobar_token(x_app_token: Optional[str] = Header(default=None)):
    token = os.getenv("APP_TOKEN")
    if token and x_app_token != token:
        raise HTTPException(status_code=401, detail="No autorizado")


router = APIRouter(prefix="/transporte", dependencies=[Depends(comprobar_token)])


def conectar():
    if not DB.exists():
        raise HTTPException(status_code=503, detail="Datos de transporte no cargados")
    con = sqlite3.connect(DB)
    con.row_factory = sqlite3.Row
    return con


def distancia(lat1, lon1, lat2, lon2):
    r = 6371000
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dp = p2 - p1
    dl = math.radians(lon2 - lon1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return 2 * r * math.asin(math.sqrt(a))


def paradas_cerca(con, lat, lon, radio, max_por_feed=12):
    dlat = radio / 111000
    dlon = radio / (111000 * math.cos(math.radians(lat)))
    filas = con.execute(
        "SELECT feed, stop_id, stop_name, stop_lat, stop_lon FROM stops s "
        "WHERE stop_lat BETWEEN ? AND ? AND stop_lon BETWEEN ? AND ? "
        "AND EXISTS (SELECT 1 FROM paso p WHERE p.feed = s.feed AND p.stop_id = s.stop_id)",
        (lat - dlat, lat + dlat, lon - dlon, lon + dlon),
    ).fetchall()
    res = {}
    for f in filas:
        d = distancia(lat, lon, f["stop_lat"], f["stop_lon"])
        if d <= radio:
            res.setdefault(f["feed"], []).append(
                {"stop_id": f["stop_id"], "nombre": f["stop_name"], "distancia_m": round(d)}
            )
    for feed in res:
        res[feed].sort(key=lambda p: p["distancia_m"])
        res[feed] = res[feed][:max_por_feed]
    return res


@router.get("/cerca")
def cerca(lat: float, lon: float, radio: int = 500):
    con = conectar()
    try:
        return paradas_cerca(con, lat, lon, radio)
    finally:
        con.close()


@router.get("/directo")
def directo(olat: float, olon: float, dlat: float, dlon: float, radio: int = 500):
    con = conectar()
    try:
        po = paradas_cerca(con, olat, olon, radio)
        pd = paradas_cerca(con, dlat, dlon, radio)
        opciones = []
        for feed, origenes in po.items():
            destinos = pd.get(feed)
            if not destinos:
                continue
            mo = {p["stop_id"]: p for p in origenes}
            md = {p["stop_id"]: p for p in destinos}
            q_o = ",".join("?" * len(mo))
            q_d = ",".join("?" * len(md))
            sql = (
                "SELECT r.route_short_name AS linea, r.route_type AS tipo, "
                "a.trip_headsign AS hacia, a.stop_id AS sube, b.stop_id AS baja, "
                "MIN(b.seq - a.seq) AS paradas "
                "FROM paso a "
                "JOIN paso b ON b.feed = a.feed AND b.trip_id = a.trip_id AND b.seq > a.seq "
                "JOIN routes r ON r.feed = a.feed AND r.route_id = a.route_id "
                f"WHERE a.feed = ? AND a.stop_id IN ({q_o}) AND b.stop_id IN ({q_d}) "
                "GROUP BY r.route_id, a.trip_headsign, a.stop_id, b.stop_id"
            )
            params = [feed, *mo.keys(), *md.keys()]
            for f in con.execute(sql, params).fetchall():
                caminar = mo[f["sube"]]["distancia_m"] + md[f["baja"]]["distancia_m"]
                opciones.append(
                    {
                        "linea": f["linea"],
                        "tipo": TIPOS.get(int(f["tipo"]), "otro"),
                        "hacia": f["hacia"],
                        "sube_en": mo[f["sube"]]["nombre"],
                        "baja_en": md[f["baja"]]["nombre"],
                        "paradas": f["paradas"],
                        "caminar_m": caminar,
                    }
                )
        opciones.sort(key=lambda o: (o["caminar_m"], o["paradas"]))
        return {"opciones": opciones[:10]}
    finally:
        con.close()