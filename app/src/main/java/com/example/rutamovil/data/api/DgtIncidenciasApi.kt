package com.example.rutamovil.data.api

import android.content.Context
import android.util.Xml
import com.example.rutamovil.data.IncidenciaDgt
import com.example.rutamovil.data.database.IncidenciaDao
import com.example.rutamovil.data.database.IncidenciaEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

class DgtIncidenciasApi(
    private val dao: IncidenciaDao,
    context: Context
) {

    private val client = OkHttpClient()

    private val url = "https://nap.dgt.es/datex2/v3/dgt/SituationPublication/datex2_v37.xml"
    private val prefs = context.getSharedPreferences("dgt_cache", Context.MODE_PRIVATE)
    private val CACHE_TTL_MS = 5 * 60 * 1000L // 5 minutos

    suspend fun descargarIncidencias(): List<IncidenciaDgt> = withContext(Dispatchers.IO) {
        val ultimaDescarga = prefs.getLong("ultima_descarga", 0L)
        val ahora = System.currentTimeMillis()

        // 1. Si hay caché reciente, devolverla
        if (ahora - ultimaDescarga < CACHE_TTL_MS) {
            val cacheadas = dao.obtenerTodas()
            if (cacheadas.isNotEmpty()) {
                android.util.Log.e("DGT_API", "Usando caché: ${cacheadas.size}")
                return@withContext cacheadas.map { it.toDomain() }
            }
        }

        // 2. Si no, descargar
        try {
            val request = Request.Builder().url(url).build()
            val xml = client.newCall(request).execute().use { response ->
                android.util.Log.e("DGT_API", "HTTP ${response.code}")
                if (!response.isSuccessful) null else response.body?.string()
            }
            if (xml == null) return@withContext dao.obtenerTodas().map { it.toDomain() }
            android.util.Log.e("DGT_API", "tamaño: ${xml.length}")

            val incidencias = parsearXml(xml)

            // 3. Guardar en Room solo si hay datos
            if (incidencias.isNotEmpty()) {
                try {
                    dao.reemplazarTodas(incidencias.map { it.toEntity() })
                    prefs.edit().putLong("ultima_descarga", ahora).apply()
                    android.util.Log.e("DGT_API", "Guardadas en caché: ${incidencias.size}")
                } catch (e: Exception) {
                    android.util.Log.e("DGT_API", "Error guardando caché: ${e.message}")
                }
            }

            incidencias
        } catch (e: Exception) {
            android.util.Log.e("DGT_API", "ERROR: ${e.message}")
            dao.obtenerTodas().map { it.toDomain() }
        }
    }

    private fun parsearXml(xml: String): List<IncidenciaDgt> {
        val incidencias = mutableListOf<IncidenciaDgt>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var eventType = parser.eventType

        var id = ""
        var tipo = ""
        var causa = ""
        var carretera = ""
        var km = ""
        var sentido = ""
        var provincia = ""
        var descripcion = ""
        var lat = 0.0
        var lng = 0.0
        var inicio = ""
        var fin = ""
        var estado = ""

        while (eventType != XmlPullParser.END_DOCUMENT) {
            val name = parser.name?.substringAfter(":") ?: ""
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (name) {
                        "situationRecord" -> {
                            id = parser.getAttributeValue(null, "id") ?: ""
                            tipo = parser.getAttributeValue(null, "xsi:type")
                                ?: parser.getAttributeValue(null, "type") ?: ""
                            causa = ""; carretera = ""; km = ""; sentido = ""; provincia = ""
                            descripcion = ""; lat = 0.0; lng = 0.0; inicio = ""; fin = ""; estado = ""
                        }
                        "causeType" -> causa = parser.nextText().trim()
                        "roadMaintenanceType" -> descripcion = parser.nextText().trim()
                        "roadName" -> carretera = parser.nextText().trim()
                        "kilometerPoint" -> km = parser.nextText().trim()
                        "tpegDirectionRoad" -> sentido = parser.nextText().trim()
                        "province" -> provincia = parser.nextText().trim()
                        "latitude" -> lat = parser.nextText().trim().toDoubleOrNull() ?: 0.0
                        "longitude" -> lng = parser.nextText().trim().toDoubleOrNull() ?: 0.0
                        "overallStartTime" -> inicio = parser.nextText().trim()
                        "overallEndTime" -> fin = parser.nextText().trim()
                        "validityStatus" -> estado = parser.nextText().trim()
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (name == "situationRecord" && lat != 0.0 && lng != 0.0) {
                        incidencias.add(
                            IncidenciaDgt(
                                id = id,
                                tipo = tipo.substringAfter(":").ifEmpty { tipo },
                                causa = causa,
                                carretera = carretera,
                                km = km,
                                sentido = sentido,
                                provincia = provincia,
                                descripcion = descripcion,
                                latitud = lat,
                                longitud = lng,
                                inicio = inicio,
                                fin = fin,
                                estado = estado
                            )
                        )
                    }
                }
            }
            eventType = parser.next()
        }

        android.util.Log.e("DGT_API", "Incidencias parseadas: ${incidencias.size}")
        android.util.Log.e("DGT_API", "Primera incidencia: ${incidencias.firstOrNull()}")
        return incidencias
    }
}

// Mapeos entre Entity y dominio
private fun IncidenciaEntity.toDomain() = IncidenciaDgt(
    id = id,
    tipo = tipo,
    causa = causa,
    carretera = carretera,
    km = km,
    sentido = sentido,
    provincia = provincia,
    descripcion = descripcion,
    latitud = latitud,
    longitud = longitud,
    inicio = inicio,
    fin = fin,
    estado = estado
)

private fun IncidenciaDgt.toEntity() = IncidenciaEntity(
    id = id,
    tipo = tipo,
    causa = causa,
    carretera = carretera,
    km = km,
    sentido = sentido,
    provincia = provincia,
    descripcion = descripcion,
    latitud = latitud,
    longitud = longitud,
    inicio = inicio,
    fin = fin,
    estado = estado
)