package com.uniloader.app.service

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
import androidx.core.app.ServiceCompat
import com.uniloader.app.MainActivity
import com.uniloader.app.R
import com.uniloader.app.data.MediaStoreSaver
import com.uniloader.app.data.PreferencesStore
import com.uniloader.app.engine.YtDlpEngine
import com.uniloader.app.model.DownloadTask
import com.uniloader.app.model.HistoryItem
import com.uniloader.app.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

object DownloadQueueController {
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _activeTaskId = MutableStateFlow<String?>(null)
    val activeTaskId: StateFlow<String?> = _activeTaskId.asStateFlow()

    @Volatile
    private var cancelledIds: MutableSet<String> = mutableSetOf()

    fun enqueue(task: DownloadTask) {
        _tasks.update { listOf(task) + it }
    }

    fun updateTask(id: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
    }

    fun nextQueued(): DownloadTask? {
        return _tasks.value.lastOrNull { it.status == TaskStatus.QUEUED }
    }

    fun setActive(id: String?) {
        _activeTaskId.value = id
    }

    fun markCancelled(id: String) {
        cancelledIds.add(id)
        val task = _tasks.value.firstOrNull { it.id == id }
        if (task?.status == TaskStatus.QUEUED) {
            updateTask(id) { it.copy(status = TaskStatus.CANCELLED, statusLine = "Cancelled") }
        } else if (task?.status == TaskStatus.DOWNLOADING || task?.status == TaskStatus.PROCESSING) {
            YtDlpEngine.cancel(id)
        }
    }

    fun isCancelled(id: String): Boolean = cancelledIds.contains(id)

    fun clearCancelledFlag(id: String) {
        cancelledIds.remove(id)
    }

    fun removeTask(id: String) {
        _tasks.update { list -> list.filterNot { it.id == id } }
    }
}

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var prefs: PreferencesStore
    private lateinit var notificationManager: NotificationManager
    private var isProcessingQueue = false

    companion object {
        const val CHANNEL_ID = "uniloader_downloads"
        const val NOTIF_ID = 1001
        const val ACTION_START_QUEUE = "com.uniloader.app.ACTION_START_QUEUE"
        const val ACTION_CANCEL_ACTIVE = "com.uniloader.app.ACTION_CANCEL_ACTIVE"
        const val EXTRA_CANCEL_ID = "cancel_id"

        fun startQueue(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_START_QUEUE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun cancelTask(context: Context, taskId: String) {
            DownloadQueueController.markCancelled(taskId)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = PreferencesStore(applicationContext)
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_ACTIVE -> {
                val id = intent.getStringExtra(EXTRA_CANCEL_ID)
                    ?: DownloadQueueController.activeTaskId.value
                id?.let { DownloadQueueController.markCancelled(it) }
                return START_NOT_STICKY
            }
            ACTION_START_QUEUE, null -> {
                startForegroundSafely("Preparing download...", 0, indeterminate = true, cancelId = null)
                if (!isProcessingQueue) {
                    isProcessingQueue = true
                    serviceScope.launch { processQueueLoop() }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundSafely(
        text: String,
        progress: Int,
        indeterminate: Boolean,
        cancelId: String?
    ) {
        val notification = buildNotification(text, progress, indeterminate, cancelId)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_ID, notification, type)
    }

    private fun processQueueLoop() {
        try {
            while (true) {
                val task = DownloadQueueController.nextQueued() ?: break
                if (DownloadQueueController.isCancelled(task.id)) {
                    DownloadQueueController.clearCancelledFlag(task.id)
                    DownloadQueueController.updateTask(task.id) {
                        it.copy(status = TaskStatus.CANCELLED, statusLine = "Cancelled")
                    }
                    continue
                }
                runSingleTask(task)
            }
        } finally {
            isProcessingQueue = false
            DownloadQueueController.setActive(null)
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun runSingleTask(task: DownloadTask) {
        DownloadQueueController.setActive(task.id)
        val workDir = File(cacheDir, "dl_${task.id}").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        val settings = prefs.loadSettings()
        val cookies = if (prefs.hasCookies()) prefs.cookiesFile else null
        val attempts = YtDlpEngine.buildAttempts(task.url, cookies)

        DownloadQueueController.updateTask(task.id) {
            it.copy(status = TaskStatus.DOWNLOADING, progress = 0f, statusLine = "Starting...")
        }
        updateNotification("Starting: ${task.title.ifBlank { task.url }}", 0, true, task.id)

        var lastError = ""
        var savedCount = 0
        var lastSavedPath = ""
        var lastSavedUri = ""
        var lastMime = ""
        var usedFallback = false

        try {
            for ((index, attempt) in attempts.withIndex()) {
                if (DownloadQueueController.isCancelled(task.id)) {
                    throw InterruptedException("Cancelled")
                }

                // Clean temp dir before each retry attempt
                workDir.listFiles()?.forEach { it.deleteRecursively() }
                usedFallback = attempt.isFallback

                if (index > 0) {
                    DownloadQueueController.updateTask(task.id) {
                        it.copy(statusLine = "Retrying (${attempt.label})...", usedFallback = true)
                    }
                }

                try {
                    val request = YtDlpEngine.buildDownloadRequest(task, workDir, settings, attempt)
                    YtDlpEngine.executeDownload(request, task.id) { progress, eta, line ->
                        val clamped = progress.coerceIn(0f, 100f)
                        val cleanLine = line.trim().take(120)
                        val isMerging = cleanLine.contains("[Merger]", true) ||
                            cleanLine.contains("[ExtractAudio]", true) ||
                            cleanLine.contains("[EmbedThumbnail]", true) ||
                            cleanLine.contains("[Metadata]", true)

                        DownloadQueueController.updateTask(task.id) {
                            it.copy(
                                status = if (isMerging) TaskStatus.PROCESSING else TaskStatus.DOWNLOADING,
                                progress = if (clamped > 0f) clamped else it.progress,
                                etaSeconds = eta,
                                statusLine = cleanLine.ifEmpty { it.statusLine },
                                usedFallback = usedFallback
                            )
                        }
                        updateNotification(
                            if (isMerging) "Processing media..." else "${task.title.ifBlank { "Downloading" }} (${clamped.toInt()}%)",
                            clamped.toInt(),
                            clamped <= 0f && !isMerging,
                            task.id
                        )
                    }

                    // Collect downloaded media files (exclude partial / temp thumbnails)
                    val ignoredExts = setOf("part", "ytdl", "temp", "webp", "jpg", "jpeg", "png", "vtt", "srt")
                    val outputFiles = workDir.walkTopDown()
                        .filter { it.isFile && it.length() > 0L && it.extension.lowercase() !in ignoredExts }
                        .toList()

                    if (outputFiles.isEmpty()) {
                        throw IllegalStateException("No output media file was created")
                    }

                    DownloadQueueController.updateTask(task.id) {
                        it.copy(status = TaskStatus.PROCESSING, progress = 99f, statusLine = "Saving to Gallery...")
                    }

                    val currentHistory = prefs.loadHistory().toMutableList()
                    for (file in outputFiles) {
                        val saved = MediaStoreSaver.saveToPublicMedia(
                            context = applicationContext,
                            sourceFile = file,
                            isAudio = task.mode.isAudio,
                            location = settings.saveLocation
                        )
                        savedCount++
                        lastSavedPath = saved.displayPath
                        lastSavedUri = saved.uri.toString()
                        lastMime = saved.mimeType

                        val title = file.nameWithoutExtension.ifBlank { task.title.ifBlank { "Media" } }
                        currentHistory.add(
                            0,
                            HistoryItem(
                                id = UUID.randomUUID().toString(),
                                title = title,
                                url = task.url,
                                modeLabel = task.mode.label,
                                uriString = saved.uri.toString(),
                                displayPath = saved.displayPath,
                                mimeType = saved.mimeType,
                                sizeBytes = saved.sizeBytes,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                    prefs.saveHistory(currentHistory)
                    break
                } catch (e: InterruptedException) {
                    throw e
                } catch (e: Exception) {
                    if (DownloadQueueController.isCancelled(task.id)) {
                        throw InterruptedException("Cancelled")
                    }
                    lastError = e.message ?: "Download failed"
                    if (index == attempts.lastIndex) break
                }
            }

            if (savedCount > 0) {
                DownloadQueueController.updateTask(task.id) {
                    it.copy(
                        status = TaskStatus.COMPLETED,
                        progress = 100f,
                        etaSeconds = 0L,
                        statusLine = if (savedCount > 1) "$savedCount files saved" else "Saved to $lastSavedPath",
                        savedUri = lastSavedUri,
                        displayPath = lastSavedPath,
                        mimeType = lastMime,
                        usedFallback = usedFallback
                    )
                }
                showCompletionNotification("Saved: ${task.title.ifBlank { lastSavedPath }}")
            } else {
                val hint = if (YtDlpEngine.isInstagramUrl(task.url) && cookies == null) {
                    "\nTip: Add Instagram cookies.txt in Settings."
                } else ""
                DownloadQueueController.updateTask(task.id) {
                    it.copy(
                        status = TaskStatus.FAILED,
                        statusLine = "Failed",
                        errorMessage = (lastError.ifBlank { "Download failed" }) + hint
                    )
                }
            }
        } catch (_: InterruptedException) {
            DownloadQueueController.updateTask(task.id) {
                it.copy(status = TaskStatus.CANCELLED, statusLine = "Cancelled")
            }
        } finally {
            DownloadQueueController.clearCancelledFlag(task.id)
            workDir.deleteRecursively()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active video and audio download progress"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        content: String,
        progress: Int,
        indeterminate: Boolean,
        cancelId: String?
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("UniLoader")
            .setContentText(content)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress.coerceIn(0, 100), indeterminate)

        if (cancelId != null) {
            val cancelIntent = PendingIntent.getService(
                this,
                1,
                Intent(this, DownloadService::class.java).apply {
                    action = ACTION_CANCEL_ACTIVE
                    putExtra(EXTRA_CANCEL_ID, cancelId)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, "Cancel", cancelIntent)
        }

        return builder.build()
    }

    private fun updateNotification(content: String, progress: Int, indeterminate: Boolean, cancelId: String?) {
        notificationManager.notify(NOTIF_ID, buildNotification(content, progress, indeterminate, cancelId))
    }

    private fun showCompletionNotification(content: String) {
        val openIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val done = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Download Complete")
            .setContentText(content)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(NOTIF_ID + 1, done)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
