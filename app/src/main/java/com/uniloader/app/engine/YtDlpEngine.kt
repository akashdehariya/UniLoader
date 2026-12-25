package com.uniloader.app.engine

import android.content.Context
import com.uniloader.app.model.AppSettings
import com.uniloader.app.model.DownloadMode
import com.uniloader.app.model.DownloadTask
import com.uniloader.app.model.MediaKind
import com.uniloader.app.model.MediaPreview
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.net.URI

data class AttemptConfig(
    val label: String,
    val cookiesFile: File?,
    val userAgent: String,
    val isFallback: Boolean
)

object YtDlpEngine {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    private const val MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    fun isInstagramUrl(url: String): Boolean {
        return try {
            val host = (URI(url).host ?: "").lowercase()
            host.contains("instagram.com") || host.endsWith("instagr.am")
        } catch (_: Exception) {
            false
        }
    }

    fun buildAttempts(url: String, cookiesFile: File?): List<AttemptConfig> {
        val hasCookies = cookiesFile != null && cookiesFile.exists() && cookiesFile.length() > 0L
        val attempts = mutableListOf<AttemptConfig>()
        if (isInstagramUrl(url)) {
            if (hasCookies) {
                attempts.add(AttemptConfig("Instagram Cookies", cookiesFile, DESKTOP_UA, false))
            }
            attempts.add(AttemptConfig("Instagram Public", null, DESKTOP_UA, hasCookies))
            attempts.add(AttemptConfig("Instagram Mobile UA", null, MOBILE_UA, true))
        } else {
            if (hasCookies) {
                attempts.add(AttemptConfig("Cookies", cookiesFile, DESKTOP_UA, false))
            }
            attempts.add(AttemptConfig("Default", null, DESKTOP_UA, hasCookies))
        }
        return attempts
    }

    fun fetchPreview(url: String, cookiesFile: File?): MediaPreview {
        // 1. Fast path for direct image/video/audio/file URLs
        val directKind = UniversalMediaExtractor.guessDirectKindFromUrl(url)
        if (directKind != null) {
            UniversalMediaExtractor.fetchPreview(url, cookiesFile)?.let { return it }
        }

        // 2. Try yt-dlp for 1000+ video/audio sites
        var lastError: Exception? = null
        val attempts = buildAttempts(url, cookiesFile)
        for (attempt in attempts) {
            try {
                val request = YoutubeDLRequest(url)
                request.addOption("--dump-single-json")
                request.addOption("--no-playlist")
                request.addOption("--no-warnings")
                request.addOption("--socket-timeout", "20")
                request.addOption("--user-agent", attempt.userAgent)
                if (isInstagramUrl(url)) {
                    request.addOption("--referer", "https://www.instagram.com/")
                }
                attempt.cookiesFile?.let {
                    request.addOption("--cookies", it.absolutePath)
                }
                val info = YoutubeDL.getInstance().getInfo(request)
                val maxHeight = info.formats
                    ?.mapNotNull { f -> if (f.height > 0) f.height else null }
                    ?.maxOrNull() ?: 0
                val qualityLabel = when {
                    maxHeight >= 2160 -> "4K (${maxHeight}p)"
                    maxHeight >= 1440 -> "2K (${maxHeight}p)"
                    maxHeight >= 1080 -> "Full HD (${maxHeight}p)"
                    maxHeight >= 720 -> "HD (${maxHeight}p)"
                    maxHeight > 0 -> "${maxHeight}p"
                    else -> ""
                }
                return MediaPreview(
                    url = url,
                    title = info.title ?: "Untitled Media",
                    uploader = info.uploader ?: info.extractorKey ?: "",
                    durationSec = info.duration.toLong(),
                    thumbnailUrl = info.thumbnail,
                    extractor = info.extractorKey ?: "",
                    maxQualityLabel = qualityLabel
                )
            } catch (e: Exception) {
                lastError = e
            }
        }

        // 3. Fallback: universal webpage photo/video extractor preview
        try {
            UniversalMediaExtractor.fetchPreview(url, cookiesFile)?.let { return it }
        } catch (_: Exception) {
        }

        throw lastError ?: IllegalStateException("Could not find downloadable media on this link")
    }

    fun buildDownloadRequest(
        task: DownloadTask,
        outputDir: File,
        settings: AppSettings,
        attempt: AttemptConfig
    ): YoutubeDLRequest {
        val request = YoutubeDLRequest(task.url)

        request.addOption("-o", "${outputDir.absolutePath}/%(title).75s [%(id)s].%(ext)s")
        request.addOption("--windows-filenames")
        request.addOption("--no-mtime")
        request.addOption("--no-warnings")
        request.addOption("--newline")
        request.addOption("--retries", "3")
        request.addOption("--fragment-retries", "3")
        request.addOption("--socket-timeout", "30")
        request.addOption("--geo-bypass")
        request.addOption("--user-agent", attempt.userAgent)

        if (isInstagramUrl(task.url)) {
            request.addOption("--referer", "https://www.instagram.com/")
        }

        attempt.cookiesFile?.let {
            request.addOption("--cookies", it.absolutePath)
        }

        if (settings.lowRamMode) {
            request.addOption("--concurrent-fragments", "1")
            request.addOption("--buffer-size", "64K")
            request.addOption("--http-chunk-size", "1M")
        } else {
            request.addOption("--concurrent-fragments", "3")
        }

        if (task.downloadPlaylist) {
            request.addOption("--yes-playlist")
        } else {
            request.addOption("--no-playlist")
        }

        when (task.mode) {
            DownloadMode.AUTO_HIGH_QUALITY -> {
                // Always fetch the highest available video resolution + best audio, merge to MP4
                request.addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best[ext=mp4]/best")
                request.addOption("--format-sort", "res,fps,ext:mp4:m4a")
                request.addOption("--merge-output-format", "mp4")
            }
            DownloadMode.AUTO_MEDIA -> {
                // Best single-stream MP4 up to 720p on low-RAM phones, else best available media
                if (settings.lowRamMode) {
                    request.addOption("-f", "best[ext=mp4][height<=720]/best[height<=720]/best")
                } else {
                    request.addOption("-f", "best[ext=mp4]/bestvideo[ext=mp4]+bestaudio[ext=m4a]/best")
                    request.addOption("--merge-output-format", "mp4")
                }
            }
            DownloadMode.PHOTOS_ALL -> {
                // Handled directly by UniversalMediaExtractor in DownloadService
                request.addOption("--skip-download")
            }
            DownloadMode.VIDEO_360 -> {
                request.addOption("-f", "best[ext=mp4][height<=360]/bestvideo[height<=360]+bestaudio/best[height<=360]/best")
                request.addOption("--merge-output-format", "mp4")
            }
            DownloadMode.VIDEO_480 -> {
                request.addOption("-f", "best[ext=mp4][height<=480]/bestvideo[height<=480]+bestaudio/best[height<=480]/best")
                request.addOption("--merge-output-format", "mp4")
            }
            DownloadMode.VIDEO_720 -> {
                request.addOption("-f", "best[ext=mp4][height<=720]/best[height<=720]/best")
            }
            DownloadMode.VIDEO_1080 -> {
                request.addOption("-f", "best[ext=mp4][height<=1080]/bestvideo[ext=mp4][height<=1080]+bestaudio[ext=m4a]/best[height<=1080]/best")
                request.addOption("--merge-output-format", "mp4")
            }
            DownloadMode.VIDEO_BEST -> {
                request.addOption("-f", "best[ext=mp4]/bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best")
                request.addOption("--merge-output-format", "mp4")
            }
            DownloadMode.AUDIO_MP3_320 -> {
                request.addOption("-f", "bestaudio/best")
                request.addOption("-x")
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "320K")
                if (task.embedThumbnail) {
                    request.addOption("--embed-thumbnail")
                    request.addOption("--convert-thumbnails", "jpg")
                }
                request.addOption("--embed-metadata")
            }
            DownloadMode.AUDIO_MP3_192 -> {
                request.addOption("-f", "bestaudio/best")
                request.addOption("-x")
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "192K")
                if (task.embedThumbnail) {
                    request.addOption("--embed-thumbnail")
                    request.addOption("--convert-thumbnails", "jpg")
                }
                request.addOption("--embed-metadata")
            }
            DownloadMode.AUDIO_M4A -> {
                request.addOption("-f", "bestaudio[ext=m4a]/bestaudio/best")
                request.addOption("-x")
                request.addOption("--audio-format", "m4a")
                if (task.embedThumbnail) {
                    request.addOption("--embed-thumbnail")
                    request.addOption("--convert-thumbnails", "jpg")
                }
                request.addOption("--embed-metadata")
            }
            DownloadMode.CLIP -> {
                val startSec = parseTimestamp(task.clipStart)
                    ?: throw IllegalArgumentException("Invalid start time")
                val endSec = parseTimestamp(task.clipEnd)
                    ?: throw IllegalArgumentException("Invalid end time")
                if (endSec <= startSec) {
                    throw IllegalArgumentException("End time must be greater than start time")
                }
                request.addOption("-f", "best[ext=mp4][height<=720]/best[ext=mp4]/best[height<=720]/best")
                request.addOption("--download-sections", "*${startSec.toInt()}-${endSec.toInt()}")
                request.addOption("--downloader-args", "ffmpeg_o:-c copy -avoid_negative_ts make_zero")
            }
        }

        if (task.downloadSubtitles && !task.mode.isAudio &&
            task.mode != DownloadMode.CLIP && task.mode != DownloadMode.PHOTOS_ALL
        ) {
            request.addOption("--write-subs")
            request.addOption("--write-auto-subs")
            request.addOption("--sub-langs", settings.subtitleLangs.ifBlank { "en,hi" })
            request.addOption("--embed-subs")
        }

        return request
    }

    fun executeDownload(
        request: YoutubeDLRequest,
        processId: String,
        onProgress: (Float, Long, String) -> Unit
    ) {
        YoutubeDL.getInstance().execute(request, processId) { progress, etaInSeconds, line ->
            onProgress(progress, etaInSeconds, line)
        }
    }

    fun cancel(processId: String) {
        try {
            YoutubeDL.getInstance().destroyProcessById(processId)
        } catch (_: Exception) {
        }
    }

    fun updateYtDlp(context: Context, nightly: Boolean): String {
        val channel = if (nightly) YoutubeDL.UpdateChannel.NIGHTLY else YoutubeDL.UpdateChannel.STABLE
        val status = YoutubeDL.getInstance().updateYoutubeDL(context, channel)
        return status?.name ?: "DONE"
    }

    fun parseTimestamp(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.matches(Regex("^\\d+(\\.\\d+)?$"))) {
            return trimmed.toDouble()
        }
        val parts = trimmed.split(":")
        if (parts.size !in 2..3) return null
        val nums = parts.map { it.toDoubleOrNull() ?: return null }
        if (nums.any { it < 0 }) return null
        return if (nums.size == 2) {
            if (nums[1] >= 60) return null
            nums[0] * 60 + nums[1]
        } else {
            if (nums[1] >= 60 || nums[2] >= 60) return null
            nums[0] * 3600 + nums[1] * 60 + nums[2]
        }
    }

    fun formatDuration(sec: Long): String {
        if (sec <= 0L) return ""
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
        else String.format("%02d:%02d", m, s)
    }

    @Suppress("unused")
    fun fallbackKindForMode(mode: DownloadMode): MediaKind {
        return when {
            mode == DownloadMode.PHOTOS_ALL -> MediaKind.IMAGE
            mode.isAudio -> MediaKind.AUDIO
            else -> MediaKind.VIDEO
        }
    }
}
