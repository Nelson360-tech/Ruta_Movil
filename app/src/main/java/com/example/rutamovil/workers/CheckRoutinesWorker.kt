package com.example.rutamovil.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.rutamovil.data.database.RutaDatabase
import com.example.rutamovil.repository.HistoryRepository
import com.example.rutamovil.usecases.DetectPatternsUseCase

class CheckRoutinesWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val database = RutaDatabase.getInstance(applicationContext)
            val historyRepository = HistoryRepository(database.rutaDao())
            val detectPatterns = DetectPatternsUseCase(historyRepository)
            val routines = detectPatterns()

            val routineDao = database.routineDao()
            routines.forEach { routine ->
                routineDao.insert(routine)
            }

            if (routines.isNotEmpty()) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.failure()
        }
    }
}