package com.tessera.launcher.data.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.tessera.launcher.data.helper.DriveAuthResult
import com.tessera.launcher.data.helper.GoogleDriveBackupManager
import com.tessera.launcher.data.license.LicenseManager
import com.tessera.launcher.data.preference.LauncherPreferences
import com.tessera.launcher.ui.viewmodel.delegates.BillingAndLicenseDelegate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Agendador periódico via JobScheduler para executar backup automático
 * das preferências do Tessera Launcher no Google Drive (`appDataFolder`).
 */
object GoogleDriveBackupScheduler {

    private const val JOB_ID_PERIODIC_DRIVE_BACKUP = 4091
    private const val PERIODIC_INTERVAL_MS = 24L * 60L * 60L * 1000L

    fun schedulePeriodic(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        val existing = scheduler.getPendingJob(JOB_ID_PERIODIC_DRIVE_BACKUP)
        if (existing != null) return

        val component = ComponentName(context, GoogleDriveBackupJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID_PERIODIC_DRIVE_BACKUP, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(PERIODIC_INTERVAL_MS)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(jobInfo) }
    }

    fun cancelPeriodic(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        runCatching { scheduler.cancel(JOB_ID_PERIODIC_DRIVE_BACKUP) }
    }
}

class GoogleDriveBackupJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        runningJob = serviceScope.launch {
            var reschedule = false
            try {
                val prefs = LauncherPreferences(applicationContext)
                if (!prefs.isAutoDriveBackupEnabled()) {
                    GoogleDriveBackupScheduler.cancelPeriodic(applicationContext)
                    return@launch
                }

                val billingDelegate = BillingAndLicenseDelegate(
                    preferences = prefs,
                    licenseManager = LicenseManager(applicationContext)
                )
                val licenseStatus = billingDelegate.resolveEffectiveLicenseStatus()
                if (!licenseStatus.hasProAccess) {
                    return@launch
                }

                val accountEmail = prefs.getDriveBackupAccountEmail()
                    ?: prefs.getGoogleAccountEmail()
                when (val auth = GoogleDriveBackupManager.requestDriveAccessToken(applicationContext, accountEmail)) {
                    is DriveAuthResult.Authorized -> {
                        val json = prefs.exportBackupJson()
                        val upload = GoogleDriveBackupManager.uploadBackup(auth.accessToken, json)
                        upload.onSuccess {
                            prefs.setLastDriveBackupAt(System.currentTimeMillis())
                            prefs.setLastDriveBackupError(null)
                            if (!auth.accountEmail.isNullOrBlank()) {
                                prefs.setDriveBackupAccountEmail(auth.accountEmail)
                            }
                        }.onFailure { err ->
                            prefs.setLastDriveBackupError(err.localizedMessage ?: "Falha na sincronização automática.")
                            reschedule = true
                        }
                    }
                    is DriveAuthResult.NeedsResolution -> {
                        prefs.setLastDriveBackupError("Autorize novamente o Google Drive em Geral & Backup.")
                    }
                    is DriveAuthResult.Error -> {
                        prefs.setLastDriveBackupError(auth.message)
                        reschedule = true
                    }
                }
            } catch (_: Throwable) {
                reschedule = true
            } finally {
                jobFinished(params, reschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
