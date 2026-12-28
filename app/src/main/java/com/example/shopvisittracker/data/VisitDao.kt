package com.example.shopvisittracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @Insert
    suspend fun insert(visit: Visit)

    @Query("SELECT * FROM visits WHERE visitedAt >= :startOfDay AND visitedAt < :startOfTomorrow ORDER BY visitedAt DESC")
    fun observeVisitsForToday(startOfDay: Long, startOfTomorrow: Long): Flow<List<Visit>>

    @Query("SELECT * FROM visits WHERE isSynced = 0 ORDER BY visitedAt ASC")
    suspend fun getPendingVisits(): List<Visit>

    @Query("UPDATE visits SET isSynced = 1 WHERE id = :visitId")
    suspend fun markSynced(visitId: Long)
}
