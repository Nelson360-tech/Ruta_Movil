import os

import httpx


class ErrorIA(Exception):
    pass


class ProveedorIA:
    async def responder(self, sistema: str, mensaje: str) -> str:
        raise NotImplementedError


class Gemini(ProveedorIA):
    def __init__(self):
        self.clave = os.environ["GEMINI_API_KEY"]
        self.modelo = os.getenv("GEMINI_MODELO", "gemini-2.5-flash")

    async def responder(self, sistema: str, mensaje: str) -> str:
        url = (
            "https://generativelanguage.googleapis.com/v1beta/models/"
            f"{self.modelo}:generateContent"
        )
        cuerpo = {
            "systemInstruction": {"parts": [{"text": sistema}]},
            "contents": [{"role": "user", "parts": [{"text": mensaje}]}],
            "generationConfig": {"maxOutputTokens": 500, "temperature": 0.5},
        }
        async with httpx.AsyncClient(timeout=20) as cliente:
            r = await cliente.post(
                url, json=cuerpo, headers={"x-goog-api-key": self.clave}
            )
        if r.status_code != 200:
            raise ErrorIA(f"Gemini {r.status_code}: {r.text[:200]}")
        try:
            return r.json()["candidates"][0]["content"]["parts"][0]["text"].strip()
        except (KeyError, IndexError):
            raise ErrorIA("Respuesta vacía de Gemini")


def obtener_proveedor() -> ProveedorIA:
    nombre = os.getenv("PROVEEDOR_IA", "gemini").lower()
    if nombre == "gemini":
        return Gemini()
    raise ErrorIA(f"Proveedor desconocido: {nombre}")