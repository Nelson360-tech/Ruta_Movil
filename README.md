# 🗺️ RutaMovil — Asistente de movilidad con IA y voz

[![Android CI](https://github.com/Nelson360-tech/Ruta_Movil/actions/workflows/android.yml/badge.svg)](https://github.com/Nelson360-tech/Ruta_Movil/actions/workflows/android.yml)

> Proyecto universitario — Ingeniería Informática (Universidad Carlemany)

RutaMovil es una app Android de navegación que no solo calcula rutas: te habla. Le preguntas por voz cómo vas, cuánto tardas o si hay incidencias en tu camino, y un asistente de IA te responde en voz alta usando los datos de tu ruta.

## ✨ Funcionalidades

- **Rutas y navegación** en coche, a pie y en bici, con indicaciones por voz (TextToSpeech) y recálculo periódico de la ruta.
- **Origen flexible**: tu ubicación GPS o un origen escrito a mano, con autocompletado de lugares.
- **Incidencias de la DGT** (DATEX II v3.7): se pintan en el mapa solo las que están en tu ruta y la app te avisa por voz cuando se acercan.
- **Asistente de IA por voz**: pulsas el botón 🤖, hablas y te responde en voz alta. Conoce tu origen, destino, duración, distancia e incidencias de la ruta, y no inventa datos que no tiene.
- **Rutinas y predicción de tráfico**: detecta tus patrones de viaje y compara la congestión actual con la histórica.
- **Consejos colaborativos** de otros usuarios sobre destinos concretos (Supabase).
- **Favoritos, historial y recordatorios** de llegada con notificaciones, y compartir ruta por WhatsApp.

## 📸 Capturas

### Pantalla principal
![Pantalla principal](docs/capturas/principal.png)

### Navegación
![Navegación](docs/capturas/navegacion.png)

### Asistente por voz
![Asistente](docs/capturas/asistente.png)

## 🏗️ Arquitectura

```mermaid
flowchart LR
    App[App Android] -->|/ruta| BE[Backend FastAPI]
    App -->|/asistente| BE
    BE --> ORS[OpenRouteService]
    BE --> IA[Modelo de IA]
    App --> DGT[DGT DATEX II]
    App --> SB[Supabase]
    App --> PH[Photon geocoder]
```

**App Android** con Clean Architecture por capas (`data` / `domain` / `usecases` / `viewmodel` / `ui`):

- **Use Cases** independientes por dominio: rutas, favoritos, recordatorios, compartir, detección de patrones y predicción de tráfico.
- **Repositories** para rutas, favoritos, historial, recordatorios y Supabase.
- **ViewModels** con `LiveData` para el estado de carga, error y resultado.
- **Hilt** para inyección de dependencias: todos los ViewModels de la pantalla principal usan `@HiltViewModel`. **WorkManager** para tareas en segundo plano.
- Corrutinas ligadas al ciclo de vida (`lifecycleScope` / `viewModelScope`), sin `GlobalScope`.

**Backend propio (FastAPI)** en `backend/`:

- `POST /ruta`: calcula la ruta con OpenRouteService. La clave del servicio vive solo en el servidor, nunca en la app.
- `POST /asistente`: recibe la pregunta y el contexto de la ruta, y devuelve una respuesta breve pensada para ser escuchada.
- Capa de **proveedor de IA intercambiable**: cambiar de modelo es cambiar una variable de entorno, sin tocar la app.
- Acceso protegido con un token de aplicación.

## 🛠️ Stack técnico

- **App:** Kotlin, Android Views, Room, OkHttp, Coroutines, WorkManager, Hilt
- **Mapas:** osmdroid con teselas de CARTO y datos de © OpenStreetMap contributors
- **Rutas:** OpenRouteService (vía backend); OSRM como proveedor alternativo
- **Autocompletado:** Photon (Komoot)
- **Incidencias:** datos abiertos de la DGT (DATEX II v3.7), con caché local en Room
- **Voz:** SpeechRecognizer (entrada) y TextToSpeech (salida)
- **Backend:** Python, FastAPI, httpx
- **Colaborativo:** Supabase (Postgres)
- **Calidad:** tests con JUnit y MockK, e integración continua con GitHub Actions (compila y ejecuta los tests en cada push)

## 🔐 Seguridad

Ninguna clave se sube al repositorio. En la app se leen de `local.properties` y en el backend de un archivo `.env`; ambos están en `.gitignore`. La app ya no depende de Google Maps ni de sus claves.

## ⚙️ Cómo ejecutarlo

### 1. Backend

```bash
cd backend
python -m venv .venv
.venv\Scripts\activate        # en Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env          # en Windows: Copy-Item .env.example .env
```

Rellena `backend/.env` con tus claves (`GEMINI_API_KEY`, `ORS_API_KEY`, `APP_TOKEN`...) y arranca:

```bash
uvicorn main:app --reload
```

### 2. App Android

1. Clona el repositorio.
2. En la raíz, crea `local.properties` con:

```
CARTO_KEY=tu_clave_de_carto
APP_TOKEN=el_mismo_token_que_en_el_backend
```

3. Abre el proyecto en Android Studio y ejecútalo en un emulador (la app llega al backend de tu PC por `10.0.2.2:8000`).

### 3. Tests

```bash
./gradlew testDebugUnitTest
```

## 📌 Estado y próximos pasos

En desarrollo activo. Funcionan la navegación, las incidencias DGT, el asistente por voz, favoritos, historial, recordatorios y rutinas.

Próximos pasos:

- Avisos que la app dice sola durante la navegación, redactados por la IA.
- Instrucciones de transporte público (bus y metro).
- Terminar la migración a Hilt (pantalla de navegación) y ampliar la cobertura de tests.
- Desplegar el backend (ahora corre en local) y publicar un APK de demostración.