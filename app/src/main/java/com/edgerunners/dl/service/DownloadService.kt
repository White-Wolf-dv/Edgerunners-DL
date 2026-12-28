package com.edgerunners.dl.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.edgerunners.dl.EdgerunnersApp
import com.edgerunners.dl.MainActivity
import com.edgerunners.dl.R
import com.edgerunners.dl.domain.DownloadJob
import com.edgerunners.dl.domain.JobStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var workerJob: Job? = null

    @Volatile
    private var activeJobId: String? = null

    @Volatile
    private var lastNotificationMs: Long = 0L

    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val targetId = intent.getStringExtra(EXTRA_JOB_ID)
                if (targetId != null) {
                    handleCancel(targetId)
                }
            }

            ACTION_PROCESS_QUEUE, null -> {
                startForegroundSafe(buildNotification("edgerunners DL", "در حال بررسی صف دانلود...", 0, true, null))
                ensureWorkerRunning()
            }
        }
        return START_NOT_STICKY
    }

    private fun handleCancel(jobId: String) {
        val app = application as EdgerunnersApp
        app.queueRepository.updateJob(jobId) {
            it.copy(
                status = JobStatus.CANCELLED,
                statusLine = "توسط کاربر لغو شد",
                speedText = "",
                etaText = "",
            )
        }
        if (activeJobId == jobId) {
            app.ytDlpEngine.cancelProcess(jobId)
            workerJob?.cancel()
            workerJob = null
            activeJobId = null
            ensureWorkerRunning()
        }
    }

    private fun ensureWorkerRunning() {
        if (workerJob?.isActive == true) return
        val app = application as EdgerunnersApp
        workerJob = serviceScope.launch {
            try {
                while (true) {
                    val next = app.queueRepository.nextQueued() ?: break
                    processSingleJob(app, next)
                }
            } finally {
                activeJobId = null
                workerJob = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private suspend fun processSingleJob(app: EdgerunnersApp, job: DownloadJob) {
        activeJobId = job.id
        app.queueRepository.updateJob(job.id) {
            it.copy(
                status = JobStatus.RUNNING,
                progressPercent = 0f,
                statusLine = "در حال اتصال به YouTube...",
                errorMessage = null,
            )
        }
        updateNotification(job.spec.title, "در حال اتصال به YouTube...", 0, true, job.id, force = true)

        val stagingDir = File(cacheDir, "edgerunners_staging/${job.id}")
        try {
            val files = app.ytDlpEngine.downloadToStaging(
                jobId = job.id,
                spec = job.spec,
                stagingDir = stagingDir,
            ) { snap ->
                val current = app.queueRepository.getJob(job.id)
                if (current?.status == JobStatus.CANCELLED) return@downloadToStaging

                val mappedPct = if (snap.percent >= 0f) snap.percent else current?.progressPercent ?: 0f
                app.queueRepository.updateJob(job.id) {
                    it.copy(
                        status = if (snap.isMerging) JobStatus.MERGING else JobStatus.RUNNING,
                        progressPercent = mappedPct,
                        speedText = snap.speedText,
                        etaText = snap.etaText,
                        statusLine = snap.statusLine,
                    )
                }
                val summary = buildString {
                    append(snap.statusLine)
                    if (snap.speedText.isNotBlank()) append(" · ${snap.speedText}")
                    if (snap.etaText.isNotBlank()) append(" · ETA ${snap.etaText}")
                }
                updateNotification(
                    title = job.spec.title,
                    text = summary,
                    progress = mappedPct.toInt().coerceIn(0, 100),
                    indeterminate = snap.percent < 0f || snap.isMerging,
                    jobId = job.id,
                    force = snap.isMerging,
                )
            }

            val mainFile = files.first()
            val exported = app.mediaExporter.export(
                sourceFile = mainFile,
                kind = job.spec.kind,
                fallbackTitle = job.spec.title,
            )

            // Also export subtitle file when present
            files.drop(1).filter { it.extension.lowercase() in setOf("srt", "vtt") }.forEach { sub ->
                runCatching { app.mediaExporter.export(sub, job.spec.kind, sub.nameWithoutExtension) }
            }

            app.queueRepository.updateJob(job.id) {
                it.copy(
                    status = JobStatus.COMPLETED,
                    progressPercent = 100f,
                    speedText = "",
                    etaText = "",
                    statusLine = "ذخیره شد در Downloads/EdgerunnersDL",
                    outputUriString = exported.uriString,
                    outputDisplayName = exported.displayName,
                    mimeType = exported.mimeType,
                )
            }
            postCompletionNotification(job.spec.title, exported.displayName, job.id.hashCode())
        } catch (_: CancellationException) {
            app.queueRepository.updateJob(job.id) {
                it.copy(
                    status = JobStatus.CANCELLED,
                    statusLine = "توسط کاربر لغو شد",
                    speedText = "",
                    etaText = "",
                )
            }
        } catch (e: Throwable) {
            val current = app.queueRepository.getJob(job.id)
            if (current?.status != JobStatus.CANCELLED) {
                app.queueRepository.updateJob(job.id) {
                    it.copy(
                        status = JobStatus.FAILED,
                        speedText = "",
                        etaText = "",
                        statusLine = "دانلود ناموفق بود",
                        errorMessage = e.message ?: "خطای نامشخص هنگام دانلود",
                    )
                }
            }
        } finally {
            runCatching { stagingDir.deleteRecursively() }
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID_ACTIVE,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NOTIF_ID_ACTIVE, notification)
        }
    }

    private fun updateNotification(
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean,
        jobId: String?,
        force: Boolean = false,
    ) {
        val now = System.currentTimeMillis()
        if (!force && now - lastNotificationMs < 450L) return
        lastNotificationMs = now
        notificationManager.notify(
            NOTIF_ID_ACTIVE,
            buildNotification(title, text, progress, indeterminate, jobId),
        )
    }

    private fun buildNotification(
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean,
        jobId: String?,
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, indeterminate)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (jobId != null) {
            val cancelIntent = PendingIntent.getService(
                this,
                jobId.hashCode(),
                Intent(this, DownloadService::class.java).apply {
                    action = ACTION_CANCEL
                    putExtra(EXTRA_JOB_ID, jobId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, getString(R.string.notif_cancel), cancelIntent)
        }

        return builder.build()
    }

    private fun postCompletionNotification(title: String, filename: String, id: Int) {
        val openIntent = PendingIntent.getActivity(
            this,
            id,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("دانلود کامل شد")
            .setContentText(filename.ifBlank { title })
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager.notify(id, notif)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_downloads_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.channel_downloads_desc)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val CHANNEL_ID = "edgerunners_dl_active"
        const val NOTIF_ID_ACTIVE = 47821
        const val ACTION_PROCESS_QUEUE = "com.edgerunners.dl.action.PROCESS_QUEUE"
        const val ACTION_CANCEL = "com.edgerunners.dl.action.CANCEL"
        const val EXTRA_JOB_ID = "extra_job_id"

        fun start(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PROCESS_QUEUE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun cancel(context: Context, jobId: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_JOB_ID, jobId)
            }
            context.startService(intent)
        }
    }
}
