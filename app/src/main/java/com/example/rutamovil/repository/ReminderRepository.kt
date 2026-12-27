package com.example.rutamovil.repository

import com.example.rutamovil.data.database.Recordatorio
import com.example.rutamovil.data.database.RutaDao

class ReminderRepository(
    private val dao: RutaDao
) {
    suspend fun saveReminder(recordatorio: Recordatorio) = dao.insertarRecordatorio(recordatorio)

    suspend fun getActiveReminders(): List<Recordatorio> = dao.obtenerRecordatoriosActivos()

    suspend fun deactivateReminder(id: Int) = dao.desactivarRecordatorio(id)
}