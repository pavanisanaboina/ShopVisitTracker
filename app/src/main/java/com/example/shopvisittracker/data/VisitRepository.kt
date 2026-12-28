package com.example.shopvisittracker.data

import java.util.Calendar
import kotlinx.coroutines.flow.Flow

class VisitRepository(private val dao: VisitDao) {
    fun observeTodayVisits(): Flow<List<Visit>> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tomorrow = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        return dao.observeVisitsForToday(start.timeInMillis, tomorrow.timeInMillis)
    }

    suspend fun addVisit(shopName: String, outcome: String, note: String) {
        dao.insert(
            Visit(
                shopName = shopName.trim(),
                outcome = outcome.trim(),
                note = note.trim(),
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getPendingVisits(): List<Visit> = dao.getPendingVisits()

    suspend fun markSynced(visitId: Long) = dao.markSynced(visitId)
}
