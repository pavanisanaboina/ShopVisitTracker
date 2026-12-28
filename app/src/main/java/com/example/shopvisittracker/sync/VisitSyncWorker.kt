package com.example.shopvisittracker.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.shopvisittracker.data.VisitDatabase
import com.example.shopvisittracker.data.VisitRepository
import kotlinx.coroutines.delay
import java.io.IOException

/** Simulates a server call. Some calls fail so WorkManager's retry path can be seen. */
private object FakeVisitApi {
    suspend fun uploadVisit(visit: com.example.shopvisittracker.data.Visit) {
        delay(250)
        // Simulated successful server response. Replace with a real API call when available.
        Log.d(TAG, "Fake API accepted visit ${visit.id}")
    }
}

private const val TAG = "VisitSyncWorker"
const val SYNCING_VISIT_ID = "syncing_visit_id"

class VisitSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val repository = VisitRepository(VisitDatabase.getInstance(applicationContext).visitDao())
        Log.i(TAG, "Sync started; attempt=${runAttemptCount + 1}")
        return try {
            // Drain Room until there are no pending rows. This covers visits saved while
            // this unique worker is already running.
            while (true) {
                val pendingVisits = repository.getPendingVisits()
                if (pendingVisits.isEmpty()) break
                for (visit in pendingVisits) {
                    setProgress(workDataOf(SYNCING_VISIT_ID to visit.id))
                    Log.i(TAG, "Uploading visit ${visit.id}")
                    FakeVisitApi.uploadVisit(visit)
                    repository.markSynced(visit.id)
                    Log.i(TAG, "Visit ${visit.id} marked synced after API success")
                }
            }
            setProgress(workDataOf(SYNCING_VISIT_ID to -1L))
            Log.i(TAG, "Sync completed successfully")
            Result.success()
        } catch (error: IOException) {
            Log.w(TAG, "Upload failed; WorkManager will retry", error)
            Result.retry()
        } catch (error: Exception) {
            Log.e(TAG, "Unexpected sync error; WorkManager will retry", error)
            Result.retry()
        }
    }
}
