package com.example.rutamovil.data.database

import androidx.room.*
import com.example.rutamovil.domain.model.Routine

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines WHERE dayOfWeek = :day")
    suspend fun getByDay(day: Int): List<Routine>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(routine: Routine)

    @Query("SELECT * FROM routines")
    suspend fun getAll(): List<Routine>
}