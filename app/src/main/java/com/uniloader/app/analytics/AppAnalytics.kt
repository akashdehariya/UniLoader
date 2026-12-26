package com.uniloader.app.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import java.net.URI

/**
 * Privacy-safe Firebase Analytics helper.
 * Tracks only anonymous counts (platform name, mode, status) — NEVER full URLs,
 * cookies, passwords, or personal user data.
 */
object AppAnalytics {

    @Volatile
    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        try {
            analytics = FirebaseAnalytics.getInstance(context.applicationContext)
        } catch (_: Exception) {
            analytics = null
        }
    }

    fun platformOf(url: String): String {
        return try {
            val host = (URI(url).host ?: "").lowercase()
            when {
                host.contains("youtube") || host.contains("youtu.be") -> "youtube"
                host.contains("instagram") || host.contains("instagr.am") -> "instagram"
                host.contains("tiktok") -> "tiktok"
                host.contains("facebook") || host.contains("fb.watch") -> "facebook"
                host.contains("twitter") || host.contains("x.com") -> "x_twitter"
                host.contains("pinterest") || host.contains("pin.it") -> "pinterest"
                host.contains("reddit") -> "reddit"
                host.contains("soundcloud") -> "soundcloud"
                else -> "other"
            }
        } catch (_: Exception) {
            "other"
        }
    }

    fun logDownloadStarted(modeId: String, url: String) {
        try {
            analytics?.logEvent("download_started", Bundle().apply {
                putString("mode", modeId)
                putString("platform", platformOf(url))
            })
        } catch (_: Exception) {
        }
    }

    fun logDownloadCompleted(modeId: String, kind: String, count: Int) {
        try {
            analytics?.logEvent("download_completed", Bundle().apply {
                putString("mode", modeId)
                putString("media_kind", kind)
                putInt("file_count", count)
            })
        } catch (_: Exception) {
        }
    }

    fun logDownloadFailed(modeId: String, url: String) {
        try {
            analytics?.logEvent("download_failed", Bundle().apply {
                putString("mode", modeId)
                putString("platform", platformOf(url))
            })
        } catch (_: Exception) {
        }
    }

    fun logEvent(name: String) {
        try {
            analytics?.logEvent(name, null)
        } catch (_: Exception) {
        }
    }
}
