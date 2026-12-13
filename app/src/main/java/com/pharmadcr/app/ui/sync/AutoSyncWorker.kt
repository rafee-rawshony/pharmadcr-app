package com.pharmadcr.app.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pharmadcr.app.PharmaDcrApp

// Runs silently in the background as soon as internet comes back
class AutoSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as PharmaDcrApp

        // Skip if user is logged out
        if (app.sessionManager.getToken().isNullOrBlank()) {
            return Result.success()
        }

        val visitsUploaded = app.visitRepository.uploadPendingVisits()
        val doctorsUploaded = app.doctorRepository.uploadPendingNewDoctors()
        val prescriptionsUploaded = app.prescriptionRepository.uploadPendingPrescriptions()
        val masterSynced = app.syncRepository.syncMasterData().isSuccess

        return if (visitsUploaded && doctorsUploaded && prescriptionsUploaded && masterSynced) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}

// Tells Android OS to wake up AutoSyncWorker when internet is connected
object AutoSyncScheduler {

    private const val WORK_NAME = "pharmadcr_silent_auto_sync"

    fun enqueueWhenOnline(context: Context) {
        val networkConstraint = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<AutoSyncWorker>()
            .setConstraints(networkConstraint)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
