# 🗺️ RutaMovil — Asistente de movilidad con IA y voz

[![Android CI](https://github.com/Nelson360-tech/Ruta_Movil/actions/workflows/android.yml/badge.svg)](https://github.com/Nelson360-tech/Ruta_Movil/actions/workflows/android.yml)

> Proyecto universitario — Ingeniería Informática (Universidad Carlemany)

RutaMovil es una app Android de navegación que no solo calcula rutas: te habla. Le preguntas por voz cómo vas, cuánto tardas, qué tiempo hace o si hay incidencias en tu camino, y un asistente de IA te responde en voz alta usando los datos reales de tu ruta.

## 📸 Capturas

### Pantalla principal
![Pantalla principal](docs/capturas/principal.png)

### Navegación
![Navegación](docs/capturas/navegacion.png)

### Asistente por voz
![Asistente](docs/capturas/asistente.png)

## ✨ Funcionalidades

**Rutas y navegación**
- Rutas en coche, a pie y en bici, con ruta dibujada sobre el mapa y resumen paso a paso.
- Navegación guiada con indicaciones por voz (TextToSpeech), seguimiento de tu posición y recálculo periódico por si hay una ruta mejor.
- Origen flexible: tu ubicación GPS o un origen escrito a mano, con autocompletado de lugares.
- Preferencias de navegación: evitar tráfico, preferir autopistas, modo de transporte por defecto.

**Asistente de IA por voz**
- Pulsas el botón 🤖, hablas y te responde en voz alta.
- Conoce tu origen, destino, duración, distancia, las incidencias de tu ruta y el tiempo en el origen.
- Está instruido para no inventar: si no tiene un dato, lo dice.
- Si el micrófono falla, cae a un cuadro de texto con preguntas sugeridas.

**Incidencias y datos en vivo**
- Incidencias de la DGT (DATEX II v3.7): se pintan en el mapa solo las que están sobre tu ruta, y la app avisa por voz cuando te acercas a una.
- Consejos colaborativos de otros usuarios sobre destinos concretos (Supabase), con indicador de estado.

**Organización personal**
- Favoritos, historial de rutas y detección de la ruta más frecuente según hora y día.
- Rutinas detectadas automáticamente en segundo plano y predicción de tráfico (actual frente a histórico).
- Recordatorios de salida según la hora a la que quieres llegar, con notificación.
- Compartir ruta por WhatsApp.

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
    App --> OW[OpenWeatherMap]
```

### App Android

Clean Architecture por capas (`data` / `domain` / `usecases` / `viewmodel` / `ui`):

- **Use Cases** independientes: rutas, favoritos, recordatorios, compartir, historial, detección de patrones y predicción de tráfico.
- **Repositories** para rutas, favoritos, historial, recordatorios, clima y Supabase.
- **ViewModels** con `LiveData` para el estado de carga, error y resultado.
- **Hilt** para inyección de dependencias en pantallas, ViewModels y el worker de rutinas (`@HiltWorker`).
- **WorkManager** para detectar rutinas en segundo plano y **AlarmManager** para los recordatorios.
- **Room** como caché local (rutas, favoritos, historial, recordatorios, rutinas e incidencias DGT).
- Corrutinas ligadas al ciclo de vida (`lifecycleScope` / `viewModelScope`), sin `GlobalScope`.
- Textos de la interfaz en `strings.xml`.

### Backend propio (FastAPI) en `backend/`

- `GET /salud`: comprobación de estado.
- `POST /ruta`: calcula la ruta con OpenRouteService. La clave del servicio vive solo en el servidor, nunca en la app.
- `POST /asistente`: recibe la pregunta y el contexto de la ruta, y devuelve una respuesta breve pensada para ser escuchada.
- Capa de **proveedor de IA intercambiable** (`proveedores.py`): cambiar de modelo es cambiar una variable de entorno, sin tocar la app.
- Acceso protegido con un token de aplicación (`X-App-Token`).

## 🛠️ Stack técnico

- **App:** Kotlin, Android Views, Room, Retrofit/OkHttp, Coroutines, WorkManager, Hilt
- **Mapas:** osmdroid con teselas de CARTO y datos de © OpenStreetMap contributors
- **Rutas:** OpenRouteService (vía backend); OSRM como proveedor alternativo y para calcular duraciones
- **Autocompletado:** Photon (Komoot)
- **Incidencias:** datos abiertos de la DGT (DATEX II v3.7), con caché local en Room
- **Tiempo:** OpenWeatherMap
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
- Instrucciones de transporte público (bus y metro) con datos GTFS.
- Ampliar la cobertura de tests.
- Desplegar el backend (ahora corre en local) y publicar un APK de demostración.