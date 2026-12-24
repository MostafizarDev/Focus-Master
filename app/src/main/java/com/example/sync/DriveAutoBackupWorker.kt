package com.example.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.hub.PersonalHubStore
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettingsStore
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class DriveAutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = UserSettingsStore(applicationContext)
        val settings = store.settingsFlow.first()
        if (!settings.googleDriveAutoBackup) return Result.success()

        val manager = GoogleDriveBackupManager()
        val auth = manager.requestAuthorization(applicationContext)
        if (auth !is DriveAuthResult.Authorized) {
            // Requires interactive user consent or offline; fail quietly without disrupting user.
            return Result.success()
        }

        val db = FocusDatabase.getInstance(applicationContext)
        val hubJson = PersonalHubStore(applicationContext).exportJson()
        val json = BackupJsonCodec.exportToJson(db, settings, personalHubJson = hubJson)
        val uploaded = manager.uploadBackup(auth.accessToken, json).getOrNull()
        if (uploaded != null) {
            store.update {
                it.copy(
                    googleDriveConnected = true,
                    lastDriveBackupAtMillis = System.currentTimeMillis(),
                    lastDriveBackupFileName = uploaded.name
                )
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "focus_master_drive_auto_backup"

        fun syncSchedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<DriveAutoBackupWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
