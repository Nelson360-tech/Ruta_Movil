"""Convierte uno o varios GTFS (.zip) en una base SQLite: backend/gtfs.db

Uso (desde la carpeta backend):
    python gtfs_cargar.py "ruta/al/archivo.zip"
Cada zip se guarda con su nombre (sin .zip) como 'feed'. Si lo repites, se reemplaza.
"""
import csv
import io
import sqlite3
import sys
import zipfile
from pathlib import Path

DB = Path(__file__).parent / "gtfs.db"

ENTEROS = {
    "stop_sequence", "headway_secs", "route_type", "exception_type", "direction_id",
    "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
}
REALES = {"stop_lat", "stop_lon"}

TABLAS = {
    "stops.txt": ("stops", ["stop_id", "stop_name", "stop_lat", "stop_lon"]),
    "routes.txt": ("routes", ["route_id", "route_short_name", "route_long_name", "route_type"]),
    "trips.txt": ("trips", ["trip_id", "route_id", "service_id", "trip_headsign", "direction_id"]),
    "stop_times.txt": (
        "stop_times",
        ["trip_id", "stop_id", "stop_sequence", "arrival_time", "departure_time"],
    ),
    "calendar.txt": (
        "calendar",
        ["service_id", "monday", "tuesday", "wednesday", "thursday", "friday",
         "saturday", "sunday", "start_date", "end_date"],
    ),
    "calendar_dates.txt": ("calendar_dates", ["service_id", "date", "exception_type"]),
    "frequencies.txt": ("frequencies", ["trip_id", "start_time", "end_time", "headway_secs"]),
}

INDICES = [
    "CREATE INDEX IF NOT EXISTS ix_stops ON stops(feed, stop_id)",
    "CREATE INDEX IF NOT EXISTS ix_stops_pos ON stops(stop_lat, stop_lon)",
    "CREATE INDEX IF NOT EXISTS ix_routes ON routes(feed, route_id)",
    "CREATE INDEX IF NOT EXISTS ix_trips ON trips(feed, trip_id)",
    "CREATE INDEX IF NOT EXISTS ix_trips_route ON trips(feed, route_id)",
    "CREATE INDEX IF NOT EXISTS ix_st_stop ON stop_times(feed, stop_id)",
    "CREATE INDEX IF NOT EXISTS ix_st_trip ON stop_times(feed, trip_id)",
]


def tipo(col):
    if col in ENTEROS:
        return "INTEGER"
    if col in REALES:
        return "REAL"
    return "TEXT"


def cargar_tabla(con, zf, feed, archivo, tabla, columnas):
    if archivo not in zf.namelist():
        print(f"  - {archivo}: no existe, se omite")
        return
    defs = ", ".join(f"{c} {tipo(c)}" for c in columnas)
    con.execute(f"CREATE TABLE IF NOT EXISTS {tabla} (feed TEXT, {defs})")
    con.execute(f"DELETE FROM {tabla} WHERE feed = ?", (feed,))
    marcas = ",".join("?" * (len(columnas) + 1))
    sql = f"INSERT INTO {tabla} VALUES ({marcas})"

    total = 0
    lote = []
    with zf.open(archivo) as f:
        lector = csv.DictReader(io.TextIOWrapper(f, encoding="utf-8-sig", newline=""))
        for fila in lector:
            lote.append([feed] + [fila.get(c, "") for c in columnas])
            if len(lote) >= 50000:
                con.executemany(sql, lote)
                total += len(lote)
                lote = []
        if lote:
            con.executemany(sql, lote)
            total += len(lote)
    con.commit()
    print(f"  - {archivo}: {total} filas")


def main():
    if len(sys.argv) < 2:
        print("Uso: python gtfs_cargar.py archivo.zip [otro.zip ...]")
        return
    con = sqlite3.connect(DB)
    for ruta in sys.argv[1:]:
        feed = Path(ruta).stem
        print(f"Cargando {feed} ...")
        with zipfile.ZipFile(ruta) as zf:
            for archivo, (tabla, columnas) in TABLAS.items():
                cargar_tabla(con, zf, feed, archivo, tabla, columnas)

    print("Creando índices ...")
    for sql in INDICES:
        try:
            con.execute(sql)
        except sqlite3.OperationalError:
            pass
    con.commit()

    print("\nResumen de líneas por tipo:")
    for fila in con.execute(
        "SELECT feed, route_type, COUNT(*) FROM routes GROUP BY feed, route_type"
    ):
        print("  ", fila)
    con.close()


if __name__ == "__main__":
    main()