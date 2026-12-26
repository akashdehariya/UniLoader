package com.uniloader.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.uniloader.app.BuildConfig
import com.uniloader.app.UniLoaderApp
import com.uniloader.app.data.PreferencesStore
import com.uniloader.app.engine.YtDlpEngine
import com.uniloader.app.model.AppSettings
import com.uniloader.app.model.DownloadMode
import com.uniloader.app.model.DownloadTask
import com.uniloader.app.model.HistoryItem
import com.uniloader.app.model.MediaPreview
import com.uniloader.app.service.DownloadQueueController
import com.uniloader.app.service.DownloadService
import com.uniloader.app.update.AppUpdater
import com.uniloader.app.update.InstallResult
import com.uniloader.app.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as UniLoaderApp
    private val prefs = PreferencesStore(application)

    val engineState = app.engineState
    val tasks = DownloadQueueController.tasks

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _settings = MutableStateFlow(prefs.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _selectedMode = MutableStateFlow(_settings.value.defaultMode)
    val selectedMode: StateFlow<DownloadMode> = _selectedMode.asStateFlow()

    private val _clipStart = MutableStateFlow("")
    val clipStart: StateFlow<String> = _clipStart.asStateFlow()

    private val _clipEnd = MutableStateFlow("")
    val clipEnd: StateFlow<String> = _clipEnd.asStateFlow()

    private val _downloadSubtitles = MutableStateFlow(_settings.value.defaultSubtitles)
    val downloadSubtitles: StateFlow<Boolean> = _downloadSubtitles.asStateFlow()

    private val _embedThumbnail = MutableStateFlow(_settings.value.embedThumbnail)
    val embedThumbnail: StateFlow<Boolean> = _embedThumbnail.asStateFlow()

    private val _downloadPlaylist = MutableStateFlow(false)
    val downloadPlaylist: StateFlow<Boolean> = _downloadPlaylist.asStateFlow()

    private val _preview = MutableStateFlow<MediaPreview?>(null)
    val preview: StateFlow<MediaPreview?> = _preview.asStateFlow()

    private val _isFetchingPreview = MutableStateFlow(false)
    val isFetchingPreview: StateFlow<Boolean> = _isFetchingPreview.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isErrorMessage = MutableStateFlow(false)
    val isErrorMessage: StateFlow<Boolean> = _isErrorMessage.asStateFlow()

    private val _history = MutableStateFlow(prefs.loadHistory())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    private val _hasCookies = MutableStateFlow(prefs.hasCookies())
    val hasCookies: StateFlow<Boolean> = _hasCookies.asStateFlow()

    private val _isUpdatingEngine = MutableStateFlow(false)
    val isUpdatingEngine: StateFlow<Boolean> = _isUpdatingEngine.asStateFlow()

    private val _isSyncingCookies = MutableStateFlow(false)
    val isSyncingCookies: StateFlow<Boolean> = _isSyncingCookies.asStateFlow()

    // In-app APK Auto-Updater state
    private val _availableUpdate = MutableStateFlow<UpdateInfo?>(null)
    val availableUpdate: StateFlow<UpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _isDownloadingUpdate = MutableStateFlow(false)
    val isDownloadingUpdate: StateFlow<Boolean> = _isDownloadingUpdate.asStateFlow()

    private val _updateProgress = MutableStateFlow(0f)
    val updateProgress: StateFlow<Float> = _updateProgress.asStateFlow()

    private val _updateStatusText = MutableStateFlow("")
    val updateStatusText: StateFlow<String> = _updateStatusText.asStateFlow()

    private val _downloadedUpdateFile = MutableStateFlow<File?>(null)
    val downloadedUpdateFile: StateFlow<File?> = _downloadedUpdateFile.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    init {
        checkForAppUpdate(manual = false)
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun openUpdateDialog() {
        if (_availableUpdate.value != null) _showUpdateDialog.value = true
    }

    fun checkForAppUpdate(manual: Boolean) {
        if (_isCheckingUpdate.value) return
        _isCheckingUpdate.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val update = AppUpdater.checkForUpdate(BuildConfig.VERSION_NAME)
                if (update != null) {
                    _availableUpdate.value = update
                    _showUpdateDialog.value = true
                    if (manual) showInfo("New version v${update.latestVersion} available!")
                } else if (manual) {
                    showInfo("You're on the latest version (v${BuildConfig.VERSION_NAME}).")
                }
            } catch (e: Exception) {
                if (manual) showError("Could not check updates: ${e.message}")
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val update = _availableUpdate.value ?: return
        if (_isDownloadingUpdate.value) return
        _isDownloadingUpdate.value = true
        _updateProgress.value = 0f
        _updateStatusText.value = "Starting download..."
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apkFile = AppUpdater.downloadUpdateApk(app, update) { pct, label ->
                    _updateProgress.value = pct
                    _updateStatusText.value = label
                }
                _downloadedUpdateFile.value = apkFile
                _updateProgress.value = 100f
                _updateStatusText.value = "Ready to install!"
                val res = AppUpdater.installApk(app, apkFile)
                if (res == InstallResult.NEEDS_PERMISSION) {
                    _updateStatusText.value = "Allow 'Install unknown apps' for UniLoader, then tap Install."
                }
            } catch (e: Exception) {
                _updateStatusText.value = "Update failed: ${e.message}"
                showError("Update download failed: ${e.message}")
            } finally {
                _isDownloadingUpdate.value = false
            }
        }
    }

    fun retryInstallDownloadedUpdate() {
        val apk = _downloadedUpdateFile.value ?: return
        try {
            val res = AppUpdater.installApk(app, apk)
            if (res == InstallResult.NEEDS_PERMISSION) {
                _updateStatusText.value = "Allow 'Install unknown apps' for UniLoader, then tap Install."
            }
        } catch (e: Exception) {
            showError("Could not launch installer: ${e.message}")
        }
    }

    fun setUrl(value: String) {
        _url.value = value
        if (_preview.value?.url != value.trim()) {
            _preview.value = null
        }
    }

    fun setMode(mode: DownloadMode) { _selectedMode.value = mode }
    fun setClipStart(value: String) { _clipStart.value = value }
    fun setClipEnd(value: String) { _clipEnd.value = value }
    fun setDownloadSubtitles(value: Boolean) { _downloadSubtitles.value = value }
    fun setEmbedThumbnail(value: Boolean) { _embedThumbnail.value = value }
    fun setDownloadPlaylist(value: Boolean) { _downloadPlaylist.value = value }

    fun clearMessage() { _message.value = null }

    fun retryEngineInit() { app.initEngines() }

    fun refreshHistory() {
        _history.value = prefs.loadHistory()
    }

    private fun showInfo(text: String) {
        _isErrorMessage.value = false
        _message.value = text
    }

    private fun showError(text: String) {
        _isErrorMessage.value = true
        _message.value = text
    }

    fun fetchPreview() {
        val rawUrl = _url.value.trim()
        if (!isValidHttpUrl(rawUrl)) {
            showError("Please paste a valid http/https link first.")
            return
        }
        _isFetchingPreview.value = true
        _message.value = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cookies = if (prefs.hasCookies()) prefs.cookiesFile else null
                val info = YtDlpEngine.fetchPreview(rawUrl, cookies)
                _preview.value = info
                showInfo("Preview loaded!")
            } catch (e: Exception) {
                _preview.value = null
                showError(e.message ?: "Could not fetch video info.")
            } finally {
                _isFetchingPreview.value = false
            }
        }
    }

    fun enqueueDownload() {
        val rawUrl = _url.value.trim()
        if (!isValidHttpUrl(rawUrl)) {
            showError("Please paste a valid http/https video or audio link.")
            return
        }

        val mode = _selectedMode.value
        val start = _clipStart.value.trim()
        val end = _clipEnd.value.trim()
        if (mode == DownloadMode.CLIP) {
            val s = YtDlpEngine.parseTimestamp(start)
            val e = YtDlpEngine.parseTimestamp(end)
            if (s == null || e == null) {
                showError("Enter valid Start and End times (e.g. 00:10 and 00:45).")
                return
            }
            if (e <= s) {
                showError("End time must be greater than Start time.")
                return
            }
        }

        val title = _preview.value?.takeIf { it.url == rawUrl }?.title ?: rawUrl
        val task = DownloadTask(
            id = UUID.randomUUID().toString(),
            url = rawUrl,
            title = title,
            mode = mode,
            clipStart = start,
            clipEnd = end,
            downloadSubtitles = _downloadSubtitles.value,
            embedThumbnail = _embedThumbnail.value,
            downloadPlaylist = _downloadPlaylist.value
        )

        DownloadQueueController.enqueue(task)
        DownloadService.startQueue(app)
        showInfo("Added to download queue (${mode.label})")
    }

    fun cancelTask(taskId: String) {
        DownloadService.cancelTask(app, taskId)
    }

    fun removeTask(taskId: String) {
        DownloadQueueController.removeTask(taskId)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.saveSettings(updated)
    }

    fun saveCookiesText(text: String) {
        if (prefs.saveCookies(text)) {
            _hasCookies.value = true
            showInfo("cookies.txt saved successfully.")
        } else {
            showError("Cookies text is empty.")
        }
    }

    fun importCookiesUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val content = app.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
                if (prefs.saveCookies(content)) {
                    _hasCookies.value = true
                    showInfo("cookies.txt imported successfully.")
                } else {
                    showError("Selected file is empty.")
                }
            } catch (e: Exception) {
                showError("Failed to import cookies: ${e.message}")
            }
        }
    }

    fun refreshCookiesState() {
        _hasCookies.value = prefs.hasCookies()
    }

    fun clearCookies() {
        prefs.clearCookies()
        _hasCookies.value = false
        showInfo("cookies.txt removed.")
    }

    fun syncCookiesFromUrl(rawUrl: String) {
        val url = rawUrl.trim()
        if (!url.startsWith("https://", true)) {
            showError("Enter a valid https:// raw cookies.txt URL.")
            return
        }
        if (_isSyncingCookies.value) return
        _isSyncingCookies.value = true
        updateSettings { it.copy(cookiesSourceUrl = url) }
        viewModelScope.launch(Dispatchers.IO) {
            var conn: java.net.HttpURLConnection? = null
            try {
                conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("User-Agent", "UniLoader-Android")
                }
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode}")
                }
                val content = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (content.length > 1024 * 1024) {
                    throw IllegalStateException("Cookies file is too large (>1MB)")
                }
                if (prefs.saveCookies(content)) {
                    _hasCookies.value = true
                    showInfo("Cookies synced from URL!")
                } else {
                    showError("Downloaded cookies file is empty.")
                }
            } catch (e: Exception) {
                showError("Cookie sync failed: ${e.message}")
            } finally {
                conn?.disconnect()
                _isSyncingCookies.value = false
            }
        }
    }

    fun updateEngine(nightly: Boolean) {
        if (_isUpdatingEngine.value) return
        _isUpdatingEngine.value = true
        showInfo("Updating yt-dlp engine...")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val status = YtDlpEngine.updateYtDlp(app, nightly)
                showInfo("yt-dlp update status: $status")
            } catch (e: Exception) {
                showError("Update failed: ${e.message}")
            } finally {
                _isUpdatingEngine.value = false
            }
        }
    }

    fun deleteHistoryItem(item: HistoryItem) {
        try {
            if (item.uriString.startsWith("content://")) {
                app.contentResolver.delete(Uri.parse(item.uriString), null, null)
            }
        } catch (_: Exception) {
        }
        val next = _history.value.filterNot { it.id == item.id }
        _history.value = next
        prefs.saveHistory(next)
    }

    fun clearHistoryListOnly() {
        _history.value = emptyList()
        prefs.saveHistory(emptyList())
        showInfo("History cleared (files kept on phone).")
    }

    private fun isValidHttpUrl(url: String): Boolean {
        return url.startsWith("http://", true) || url.startsWith("https://", true)
    }
}
