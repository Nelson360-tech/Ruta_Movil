package com.example.rutamovil.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.rutamovil.data.database.RoutineDao
import com.example.rutamovil.repository.HistoryRepository
import com.example.rutamovil.usecases.DetectPatternsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class CheckRoutinesWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val historyRepository: HistoryRepository,
    private val routineDao: RoutineDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val detectPatterns = DetectPatternsUseCase(historyRepository)
            val routines = detectPatterns()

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