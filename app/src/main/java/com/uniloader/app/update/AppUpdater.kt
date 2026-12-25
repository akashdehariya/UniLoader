package com.uniloader.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val assetName: String,
    val sizeBytes: Long,
    val releasePageUrl: String
)

enum class InstallResult {
    LAUNCHED_INSTALLER,
    NEEDS_PERMISSION
}

object AppUpdater {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/akashdehariya/UniLoader/releases/latest"

    /**
     * Checks GitHub Releases for a newer UniLoader APK.
     * Returns UpdateInfo if a newer version exists, otherwise null.
     */
    fun checkForUpdate(currentVersion: String): UpdateInfo? {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "UniLoader-Android/$currentVersion")
            }
            if (conn.responseCode !in 200..299) return null

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v").removePrefix("V").trim()
            if (tag.isBlank() || compareVersions(tag, currentVersion) <= 0) {
                return null
            }

            val assets = json.optJSONArray("assets") ?: return null
            val apkAssets = mutableListOf<Triple<String, String, Long>>()
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name")
                val url = a.optString("browser_download_url")
                val size = a.optLong("size", 0L)
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    apkAssets.add(Triple(name, url, size))
                }
            }
            if (apkAssets.isEmpty()) return null

            val best = pickBestAsset(apkAssets)
            return UpdateInfo(
                latestVersion = tag,
                releaseNotes = json.optString("body").ifBlank { "Bug fixes and improvements." },
                downloadUrl = best.second,
                assetName = best.first,
                sizeBytes = best.third,
                releasePageUrl = json.optString("html_url")
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun pickBestAsset(assets: List<Triple<String, String, Long>>): Triple<String, String, Long> {
        val abis = Build.SUPPORTED_ABIS.toList()
        if (abis.contains("arm64-v8a")) {
            assets.firstOrNull { it.first.contains("arm64-v8a", ignoreCase = true) }?.let { return it }
        }
        if (abis.contains("armeabi-v7a")) {
            assets.firstOrNull { it.first.contains("armeabi-v7a", ignoreCase = true) }?.let { return it }
        }
        return assets.firstOrNull { it.first.contains("universal", ignoreCase = true) } ?: assets.first()
    }

    fun compareVersions(remote: String, local: String): Int {
        val r = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val l = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val max = maxOf(r.size, l.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    fun downloadUpdateApk(
        context: Context,
        update: UpdateInfo,
        onProgress: (Float, String) -> Unit
    ): File {
        val dir = File(context.cacheDir, "updates").apply {
            if (exists()) listFiles()?.forEach { it.delete() } else mkdirs()
        }
        val outFile = File(dir, update.assetName)

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "UniLoader-Android")
            }
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Download failed (HTTP ${conn.responseCode})")
            }

            val total = if (conn.contentLengthLong > 0L) conn.contentLengthLong else update.sizeBytes
            var downloaded = 0L
            val buf = ByteArray(64 * 1024)

            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        downloaded += n
                        val pct = if (total > 0L) (downloaded * 100f / total).coerceIn(0f, 100f) else 50f
                        val label = if (total > 0L) {
                            String.format("%.1f / %.1f MB", downloaded / 1_048_576.0, total / 1_048_576.0)
                        } else {
                            String.format("%.1f MB", downloaded / 1_048_576.0)
                        }
                        onProgress(pct, label)
                    }
                }
            }
            if (!outFile.exists() || outFile.length() == 0L) {
                throw IllegalStateException("Downloaded APK is empty")
            }
            return outFile
        } finally {
            conn?.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): InstallResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return InstallResult.NEEDS_PERMISSION
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return InstallResult.LAUNCHED_INSTALLER
    }
}
