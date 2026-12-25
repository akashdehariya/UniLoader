package com.uniloader.app.model

object DeveloperLinks {
    const val NAME = "Akash Dehariya"
    const val GITHUB_REPO = "https://github.com/akashdehariya/UniLoader"
    const val RELEASES_LATEST = "https://github.com/akashdehariya/UniLoader/releases/latest"
    const val TELEGRAM = "https://t.me/Starrrr_Link"
    const val INSTAGRAM = "https://www.instagram.com/ig.akash_dehariya"
    const val WEBSITE = "https://akashdehariya.github.io/Akash-Dehariya/"
    const val YOUTUBE = "https://yt.openinapp.co/d9mt0"
}

enum class MediaKind(val label: String) {
    VIDEO("VIDEO"),
    AUDIO("AUDIO"),
    IMAGE("PHOTO"),
    FILE("FILE")
}

enum class DownloadMode(
    val id: String,
    val label: String,
    val subtitle: String,
    val group: String,
    val isAudio: Boolean = false
) {
    AUTO_HIGH_QUALITY(
        "auto_hq",
        "Auto High Quality",
        "Auto-fetches highest available quality (up to 4K/1080p) + best audio, or full-res photos",
        "Smart"
    ),
    AUTO_MEDIA(
        "auto_media",
        "Auto (All)",
        "Smart detect • Low-RAM video, photo, audio or direct file",
        "Smart"
    ),
    PHOTOS_ALL(
        "photos_all",
        "Photos / Images",
        "Saves all photos & high-res images straight to Gallery",
        "Smart"
    ),
    VIDEO_720(
        "video_720",
        "720p MP4",
        "Single stream • Low RAM & fastest",
        "Video"
    ),
    VIDEO_1080(
        "video_1080",
        "1080p MP4",
        "Full HD video",
        "Video"
    ),
    VIDEO_BEST(
        "video_best",
        "Best / 4K",
        "Highest available quality",
        "Video"
    ),
    VIDEO_480(
        "video_480",
        "480p MP4",
        "Data saver video",
        "Video"
    ),
    VIDEO_360(
        "video_360",
        "360p MP4",
        "Smallest video size",
        "Video"
    ),
    AUDIO_MP3_320(
        "mp3_320",
        "MP3 320k",
        "Studio quality audio + Thumbnail",
        "Audio",
        isAudio = true
    ),
    AUDIO_MP3_192(
        "mp3_192",
        "MP3 192k",
        "Balanced audio + Thumbnail",
        "Audio",
        isAudio = true
    ),
    AUDIO_M4A(
        "m4a",
        "M4A Audio",
        "Original AAC/M4A + Thumbnail",
        "Audio",
        isAudio = true
    ),
    CLIP(
        "clip",
        "Video Clip",
        "Start–End time (-c copy, no re-encode)",
        "Tools"
    );

    companion object {
        fun fromId(id: String): DownloadMode = entries.firstOrNull { it.id == id } ?: AUTO_HIGH_QUALITY
    }
}

enum class SaveLocation(val id: String, val label: String) {
    GALLERY("gallery", "Gallery (Movies / Pictures / Music)"),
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
    val extractor: String,
    val photoCount: Int = 0,
    val maxQualityLabel: String = ""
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
    val defaultMode: DownloadMode = DownloadMode.AUTO_HIGH_QUALITY,
    val saveLocation: SaveLocation = SaveLocation.GALLERY,
    val lowRamMode: Boolean = true,
    val embedThumbnail: Boolean = true,
    val defaultSubtitles: Boolean = false,
    val subtitleLangs: String = "en,hi",
    val cookiesSourceUrl: String = ""
)
