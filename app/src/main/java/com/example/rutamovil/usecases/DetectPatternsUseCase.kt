package com.example.rutamovil.usecases

import com.example.rutamovil.domain.model.Routine
import com.example.rutamovil.repository.HistoryRepository
import java.util.UUID

class DetectPatternsUseCase(
    private val historyRepository: HistoryRepository
) {
    suspend operator fun invoke(): List<Routine> {
        val history = historyRepository.getAllHistory()
        val patterns = mutableListOf<Routine>()

        if (history.isEmpty()) return patterns

        // Agrupar por día de semana + hora (ventana de 1 hora)
        val grouped = history.groupBy { trip ->
            "${trip.diaSemana}_${trip.horaDelDia}"
        }

        grouped.forEach { (_, trips) ->
            // Si hay 3 o más viajes similares, es un patrón
            if (trips.size >= 3) {
                val firstTrip = trips.first()
                val day = firstTrip.diaSemana
                val hour = firstTrip.horaDelDia

                // Encontrar destino más frecuente
                val destGroups = trips.groupingBy { trip ->
                    "${trip.destinoLat}_${trip.destinoLng}"
                }.eachCount()

                val mostFrequentDest = destGroups.maxByOrNull { it.value }

                mostFrequentDest?.let { (destKey, _) ->
                    val coords = destKey.split("_")
                    patterns.add(
                        Routine(
                            id = UUID.randomUUID().toString(),
                            dayOfWeek = day,
                            timeWindow = hour * 60 * 60 * 1000L,
                            originLat = firstTrip.origenLat,
                            originLng = firstTrip.origenLng,
                            destinationLat = coords[0].toDouble(),
                            destinationLng = coords[1].toDouble(),
                            confidence = trips.size.toFloat() / 30f
                        )
                    )
                }
            }
        }

        return patterns
    }
}