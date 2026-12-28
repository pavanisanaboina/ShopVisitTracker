package com.example.shopvisittracker.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.shopvisittracker.data.VisitDatabase
import com.example.shopvisittracker.data.VisitRepository
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.random.Random

/** Simulates a server call. Some calls fail so WorkManager's retry path can be seen. */
private object FakeVisitApi {
    suspend fun uploadVisit() {
        delay(500)
        if (Random.nextInt(100) < 30) {
            throw IOException("The fake server is temporarily unavailable")
        }
    }
}

class VisitSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val repository = VisitRepository(VisitDatabase.getInstance(applicationContext).visitDao())
        return try {
            for (visit in repository.getPendingVisits()) {
                FakeVisitApi.uploadVisit()
                repository.markSynced(visit.id)
            }
            Result.success()
        } catch (error: IOException) {
            Result.retry()
        }
    }
}
