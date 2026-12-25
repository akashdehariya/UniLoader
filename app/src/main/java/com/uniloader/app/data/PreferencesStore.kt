package com.uniloader.app.data

import android.content.Context
import com.uniloader.app.model.AppSettings
import com.uniloader.app.model.DownloadMode
import com.uniloader.app.model.HistoryItem
import com.uniloader.app.model.SaveLocation
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class PreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences("uniloader_prefs", Context.MODE_PRIVATE)
    val cookiesFile: File = File(context.filesDir, "cookies.txt")

    fun loadSettings(): AppSettings {
        return AppSettings(
            defaultMode = DownloadMode.fromId(
                prefs.getString("default_mode", DownloadMode.AUTO_HIGH_QUALITY.id)
                    ?: DownloadMode.AUTO_HIGH_QUALITY.id
            ),
            saveLocation = SaveLocation.fromId(
                prefs.getString("save_location", SaveLocation.GALLERY.id) ?: SaveLocation.GALLERY.id
            ),
            lowRamMode = prefs.getBoolean("low_ram_mode", true),
            embedThumbnail = prefs.getBoolean("embed_thumbnail", true),
            defaultSubtitles = prefs.getBoolean("default_subtitles", false),
            subtitleLangs = prefs.getString("subtitle_langs", "en,hi") ?: "en,hi",
            cookiesSourceUrl = prefs.getString("cookies_source_url", "") ?: ""
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("default_mode", settings.defaultMode.id)
            .putString("save_location", settings.saveLocation.id)
            .putBoolean("low_ram_mode", settings.lowRamMode)
            .putBoolean("embed_thumbnail", settings.embedThumbnail)
            .putBoolean("default_subtitles", settings.defaultSubtitles)
            .putString("subtitle_langs", settings.subtitleLangs)
            .putString("cookies_source_url", settings.cookiesSourceUrl)
            .apply()
    }

    fun hasCookies(): Boolean = cookiesFile.exists() && cookiesFile.length() > 0L

    fun saveCookies(content: String): Boolean {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return false
        cookiesFile.writeText(trimmed + "\n", Charsets.UTF_8)
        return true
    }

    fun clearCookies() {
        if (cookiesFile.exists()) {
            cookiesFile.delete()
        }
    }

    fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString("history_json", "[]") ?: "[]"
        val list = mutableListOf<HistoryItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    HistoryItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        url = o.optString("url"),
                        modeLabel = o.optString("modeLabel"),
                        uriString = o.optString("uriString"),
                        displayPath = o.optString("displayPath"),
                        mimeType = o.optString("mimeType"),
                        sizeBytes = o.optLong("sizeBytes", 0L),
                        timestamp = o.optLong("timestamp", 0L)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun saveHistory(items: List<HistoryItem>) {
        val arr = JSONArray()
        items.take(150).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("url", item.url)
                    put("modeLabel", item.modeLabel)
                    put("uriString", item.uriString)
                    put("displayPath", item.displayPath)
                    put("mimeType", item.mimeType)
                    put("sizeBytes", item.sizeBytes)
                    put("timestamp", item.timestamp)
                }
            )
        }
        prefs.edit().putString("history_json", arr.toString()).apply()
    }
}
