import os
from typing import List, Optional

import httpx
from dotenv import load_dotenv

load_dotenv()

from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel
from transporte import router as transporte_router

from proveedores import ErrorIA, obtener_proveedor

app = FastAPI(title="Ruta Móvil - Asistente")
ia = obtener_proveedor()

SISTEMA = (
   "Eres el asistente de voz de una app de navegación llamada Ruta Móvil. "
       "Hablas en español de España, de forma natural y cercana. "
       "Responde en 1 o 2 frases cortas, pensadas para ser escuchadas mientras "
       "el usuario se desplaza: sin listas, sin markdown, sin emojis. "
       "Usa solo los datos del contexto. Conoces la duración estimada de la ruta, "
       "las incidencias de la DGT y el tiempo meteorológico si aparece en el contexto. "
       "Si te preguntan algo que no está ahí, dilo con honestidad y no inventes "
       "tráfico, horarios ni incidencias."
)


class Contexto(BaseModel):
    origen: Optional[str] = None
    destino: Optional[str] = None
    modo: Optional[str] = None
    duracion_min: Optional[int] = None
    distancia: Optional[str] = None
    incidencias: List[str] = []
    tiempo: Optional[str] = None

class Peticion(BaseModel):
    mensaje: str
    contexto: Optional[Contexto] = None
    aviso: bool = False

class RutaPeticion(BaseModel):
    origin_lat: float
    origin_lng: float
    dest_lat: float
    dest_lng: float
    mode: str = "driving"


def texto_contexto(c: Optional[Contexto]) -> str:
    if c is None:
        return "Sin contexto de ruta."
    lineas = []
    if c.origen:
        lineas.append(f"Origen: {c.origen}")
    if c.destino:
        lineas.append(f"Destino: {c.destino}")
    if c.modo:
        lineas.append(f"Modo: {c.modo}")
    if c.duracion_min is not None:
        lineas.append(f"Duración estimada: {c.duracion_min} min")
    if c.distancia:
        lineas.append(f"Distancia: {c.distancia}")
    if c.incidencias:
        lineas.append("Incidencias en la ruta: " + "; ".join(c.incidencias))
    if c.tiempo:
        lineas.append(f"Tiempo: {c.tiempo}")
    resultado = "\n".join(lineas) or "Sin contexto de ruta."
    print("CONTEXTO:", resultado)
    return resultado
app.include_router(transporte_router)


@app.get("/salud")
def salud():
    return {"ok": True}


@app.post("/asistente")
async def asistente(p: Peticion, x_app_token: Optional[str] = Header(default=None)):
    token = os.getenv("APP_TOKEN")
    if token and x_app_token != token:
        raise HTTPException(status_code=401, detail="No autorizado")

    mensaje = f"Contexto:\n{texto_contexto(p.contexto)}\n\nUsuario: {p.mensaje}"
    try:
        respuesta = await ia.responder(SISTEMA, mensaje)
    except ErrorIA:
        if p.aviso:
            raise HTTPException(status_code=503, detail="IA no disponible")
        return {
            "respuesta": "Ahora mismo no puedo responder. Inténtalo de nuevo en un momento."
        }
    return {"respuesta": respuesta}


@app.post("/ruta")
async def ruta(p: RutaPeticion, x_app_token: Optional[str] = Header(default=None)):
    token = os.getenv("APP_TOKEN")
    if token and x_app_token != token:
        raise HTTPException(status_code=401, detail="No autorizado")
    perfil = {
        "walking": "foot-walking",
        "bicycling": "cycling-regular",
    }.get(p.mode.lower(), "driving-car")

    url = f"https://api.heigit.org/openrouteservice/v2/directions/{perfil}/geojson"
    body = {
        "coordinates": [
            [p.origin_lng, p.origin_lat],
            [p.dest_lng, p.dest_lat]
        ],
        "instructions": True,
        "language": "es"
    }
    headers = {
        "Authorization": os.getenv("ORS_API_KEY", ""),
        "Content-Type": "application/json"
    }

    async with httpx.AsyncClient(timeout=20) as client:
        print("Llamando a ORS...")
        r = await client.post(url, json=body, headers=headers)
        print("ORS respondió:", r.status_code)

    if r.status_code != 200:
        raise HTTPException(status_code=502, detail=f"ORS {r.status_code}: {r.text[:200]}")

    return r.json()