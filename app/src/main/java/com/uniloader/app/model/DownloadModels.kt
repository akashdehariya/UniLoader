package com.uniloader.app.model

enum class DownloadMode(
    val id: String,
    val label: String,
    val subtitle: String,
    val isAudio: Boolean = false
) {
    VIDEO_720("video_720", "720p MP4", "Single stream • Low RAM & Fast"),
    VIDEO_1080("video_1080", "1080p MP4", "Full HD video"),
    VIDEO_BEST("video_best", "Best / 4K", "Highest available quality"),
    VIDEO_480("video_480", "480p MP4", "Data saver"),
    VIDEO_360("video_360", "360p MP4", "Smallest video size"),
    AUDIO_MP3_320("mp3_320", "MP3 320k", "High quality + Thumbnail", isAudio = true),
    AUDIO_MP3_192("mp3_192", "MP3 192k", "Balanced audio + Thumbnail", isAudio = true),
    AUDIO_M4A("m4a", "M4A Audio", "Original AAC/M4A + Thumbnail", isAudio = true),
    CLIP("clip", "Video Clip", "Start–End (-c copy, no re-encode)");

    companion object {
        fun fromId(id: String): DownloadMode = entries.firstOrNull { it.id == id } ?: VIDEO_720
    }
}

enum class SaveLocation(val id: String, val label: String) {
    GALLERY("gallery", "Gallery (Movies / Music)"),
    DOWNLOADS("downloads", "Download / UniLoader");

    companion object {
        fun fromId(id: String): SaveLocation = entries.firstOrNull { it.id == id } ?: GALLERY
    }
}

enum class TaskStatus {
    QUEUED,
    DOWNLOADING,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class MediaPreview(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSec: Long,
    val thumbnailUrl: String?,
    val extractor: String
)

data class DownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val mode: DownloadMode,
    val clipStart: String = "",
    val clipEnd: String = "",
    val downloadSubtitles: Boolean = false,
    val embedThumbnail: Boolean = true,
    val downloadPlaylist: Boolean = false,
    val status: TaskStatus = TaskStatus.QUEUED,
    val progress: Float = 0f,
    val etaSeconds: Long = -1L,
    val statusLine: String = "Queued",
    val errorMessage: String = "",
    val savedUri: String = "",
    val displayPath: String = "",
    val mimeType: String = "",
    val usedFallback: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class HistoryItem(
    val id: String,
    val title: String,
    val url: String,
    val modeLabel: String,
    val uriString: String,
    val displayPath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val timestamp: Long
)

data class AppSettings(
    val defaultMode: DownloadMode = DownloadMode.VIDEO_720,
    val saveLocation: SaveLocation = SaveLocation.GALLERY,
    val lowRamMode: Boolean = true,
    val embedThumbnail: Boolean = true,
    val defaultSubtitles: Boolean = false,
    val subtitleLangs: String = "en,hi"
)
