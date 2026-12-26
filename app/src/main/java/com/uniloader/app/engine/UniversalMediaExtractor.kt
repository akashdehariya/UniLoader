package com.uniloader.app.engine

import com.uniloader.app.model.MediaKind
import com.uniloader.app.model.MediaPreview
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class DiscoveredMediaItem(
    val url: String,
    val kind: MediaKind
)

data class WebExtractionResult(
    val title: String,
    val items: List<DiscoveredMediaItem>
)

data class DownloadedMediaFile(
    val file: File,
    val kind: MediaKind
)

object UniversalMediaExtractor {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private val DIRECT_IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
    private val DIRECT_VIDEO_EXTS = setOf("mp4", "webm", "mov", "mkv", "m4v", "3gp")
    private val DIRECT_AUDIO_EXTS = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac")
    private val DIRECT_FILE_EXTS = setOf("pdf", "zip", "rar", "7z")

    private val IGNORE_URL_TOKENS = listOf(
        "avatar", "profile_pic", "s150x150", "s100x100", "s320x320",
        "favicon", "logo", "sprite", "emoji", "pixel", "tracking",
        "1x1", "spacer", "badge", "icon", ".svg", "data:image"
    )

    fun guessDirectKindFromUrl(url: String): MediaKind? {
        val clean = url.substringBefore('?').substringBefore('#')
        val ext = clean.substringAfterLast('.', "").lowercase()
        return when (ext) {
            in DIRECT_IMAGE_EXTS -> MediaKind.IMAGE
            in DIRECT_VIDEO_EXTS -> MediaKind.VIDEO
            in DIRECT_AUDIO_EXTS -> MediaKind.AUDIO
            in DIRECT_FILE_EXTS -> MediaKind.FILE
            else -> null
        }
    }

    fun loadCookieHeader(cookiesFile: File?, targetUrl: String): String? {
        if (cookiesFile == null || !cookiesFile.exists() || cookiesFile.length() == 0L) return null
        val host = try {
            (URI(targetUrl).host ?: "").lowercase()
        } catch (_: Exception) {
            return null
        }
        val pairs = mutableListOf<String>()
        try {
            cookiesFile.forEachLine(Charsets.UTF_8) { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val cols = line.split('\t')
                if (cols.size >= 7) {
                    val domain = cols[0].trimStart('.').lowercase()
                    if (host == domain || host.endsWith(".$domain")) {
                        val name = cols[5].trim()
                        val value = cols[6].trim()
                        if (name.isNotEmpty()) pairs.add("$name=$value")
                    }
                }
            }
        } catch (_: Exception) {
            return null
        }
        return if (pairs.isEmpty()) null else pairs.joinToString("; ")
    }

    /**
     * Checks Content-Type via HEAD (falling back safely if server blocks HEAD)
     * to detect direct image / video / audio / file URLs without extensions.
     */
    fun probeDirectMediaKind(url: String, cookiesFile: File?): MediaKind? {
        guessDirectKindFromUrl(url)?.let { return it }
        var conn: HttpURLConnection? = null
        return try {
            conn = openConnection(url, "HEAD", url, loadCookieHeader(cookiesFile, url))
            conn.instanceFollowRedirects = true
            val code = conn.responseCode
            if (code in 200..299) {
                contentTypeToKind(conn.contentType)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun contentTypeToKind(raw: String?): MediaKind? {
        val ct = (raw ?: "").lowercase()
        return when {
            ct.startsWith("image/") && !ct.contains("svg") -> MediaKind.IMAGE
            ct.startsWith("video/") -> MediaKind.VIDEO
            ct.startsWith("audio/") -> MediaKind.AUDIO
            ct.contains("application/pdf") || ct.contains("application/zip") -> MediaKind.FILE
            else -> null
        }
    }

    private fun extFromMime(raw: String?, fallbackUrl: String, kind: MediaKind): String {
        val ct = (raw ?: "").substringBefore(';').trim().lowercase()
        val fromCt = when (ct) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "video/mp4" -> "mp4"
            "video/webm" -> "webm"
            "video/quicktime" -> "mov"
            "audio/mpeg" -> "mp3"
            "audio/mp4", "audio/x-m4a" -> "m4a"
            "audio/ogg" -> "ogg"
            "audio/opus" -> "opus"
            "audio/wav" -> "wav"
            "application/pdf" -> "pdf"
            "application/zip" -> "zip"
            else -> null
        }
        if (fromCt != null) return fromCt

        val urlExt = fallbackUrl.substringBefore('?').substringBefore('#')
            .substringAfterLast('.', "").lowercase()
        if (urlExt.length in 2..5 && urlExt.all { it.isLetterOrDigit() }) return urlExt

        return when (kind) {
            MediaKind.IMAGE -> "jpg"
            MediaKind.VIDEO -> "mp4"
            MediaKind.AUDIO -> "mp3"
            MediaKind.FILE -> "bin"
        }
    }

    fun fetchPreview(pageUrl: String, cookiesFile: File?): MediaPreview? {
        val directKind = probeDirectMediaKind(pageUrl, cookiesFile)
        if (directKind != null) {
            val name = pageUrl.substringBefore('?').substringAfterLast('/').ifBlank { "Direct Media" }
            return MediaPreview(
                url = pageUrl,
                title = name,
                uploader = hostOf(pageUrl),
                durationSec = 0L,
                thumbnailUrl = if (directKind == MediaKind.IMAGE) pageUrl else null,
                extractor = directKind.label,
                photoCount = if (directKind == MediaKind.IMAGE) 1 else 0
            )
        }

        val extracted = extractWebMedia(pageUrl, cookiesFile, photosOnly = false)
        if (extracted.items.isEmpty()) return null
        val firstImage = extracted.items.firstOrNull { it.kind == MediaKind.IMAGE }?.url
        val photos = extracted.items.count { it.kind == MediaKind.IMAGE }
        return MediaPreview(
            url = pageUrl,
            title = extracted.title.ifBlank { hostOf(pageUrl) },
            uploader = hostOf(pageUrl),
            durationSec = 0L,
            thumbnailUrl = firstImage,
            extractor = if (photos > 0) "Web ($photos photos)" else "Web Media",
            photoCount = photos
        )
    }

    /**
     * Resolves Instagram /share/... links and tries public /embed/captioned/ pages
     * which often return direct video_url or display_url without login cookies.
     */
    fun extractInstagramEmbed(pageUrl: String, cookiesFile: File?): WebExtractionResult? {
        val lower = pageUrl.lowercase()
        if (!lower.contains("instagram.com") && !lower.contains("instagr.am")) return null

        val resolvedUrl = resolveRedirects(pageUrl)
        val shortcode = Regex("/(?:reel|reels|p|tv)/([A-Za-z0-9_-]+)").find(resolvedUrl)?.groupValues?.get(1)
            ?: return null

        val embedUrls = listOf(
            "https://www.instagram.com/reel/$shortcode/embed/captioned/",
            "https://www.instagram.com/p/$shortcode/embed/captioned/"
        )
        val cookieHeader = loadCookieHeader(cookiesFile, resolvedUrl)

        for (embedUrl in embedUrls) {
            try {
                val html = fetchHtml(embedUrl, cookieHeader)
                val videos = linkedSetOf<String>()
                val images = linkedSetOf<String>()

                Regex("\"video_url\"\\s*:\\s*\"(https?:\\\\?/\\\\?/[^\"]+)\"").findAll(html).forEach {
                    cleanExtractedUrl(unescapeJsonUrl(it.groupValues[1]), embedUrl)?.let { u -> videos.add(u) }
                }
                Regex("src=\"(https://[^\"]+\\.mp4[^\"]*)\"", RegexOption.IGNORE_CASE).findAll(html).forEach {
                    cleanExtractedUrl(it.groupValues[1], embedUrl)?.let { u -> videos.add(u) }
                }
                Regex("\"display_url\"\\s*:\\s*\"(https?:\\\\?/\\\\?/[^\"]+)\"").findAll(html).forEach {
                    cleanExtractedUrl(unescapeJsonUrl(it.groupValues[1]), embedUrl)?.let { u ->
                        if (!shouldIgnore(u)) images.add(u)
                    }
                }
                Regex("class=\"EmbeddedMediaImage\"[^>]+src=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                    .findAll(html).forEach {
                        cleanExtractedUrl(it.groupValues[1], embedUrl)?.let { u ->
                            if (!shouldIgnore(u)) images.add(u)
                        }
                    }

                val items = mutableListOf<DiscoveredMediaItem>()
                videos.forEach { items.add(DiscoveredMediaItem(it, MediaKind.VIDEO)) }
                if (items.isEmpty()) {
                    images.forEach { items.add(DiscoveredMediaItem(it, MediaKind.IMAGE)) }
                }
                if (items.isNotEmpty()) {
                    return WebExtractionResult(title = "Instagram_$shortcode", items = items.take(15))
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun resolveRedirects(startUrl: String): String {
        var current = startUrl
        repeat(5) {
            var conn: HttpURLConnection? = null
            try {
                conn = openConnection(current, "GET", current, null)
                conn.instanceFollowRedirects = false
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return current
                    current = cleanExtractedUrl(loc, current) ?: return current
                } else {
                    return current
                }
            } catch (_: Exception) {
                return current
            } finally {
                conn?.disconnect()
            }
        }
        return current
    }

    /**
     * Parses OpenGraph, Twitter Card, JSON-LD, Instagram/Pinterest/X/Reddit embedded URLs,
     * and HTML <img>/<video> tags from any webpage.
     */
    fun extractWebMedia(
        pageUrl: String,
        cookiesFile: File?,
        photosOnly: Boolean,
        maxItems: Int = 25
    ): WebExtractionResult {
        val html = fetchHtml(pageUrl, loadCookieHeader(cookiesFile, pageUrl))
        val title = extractTitle(html).ifBlank { "Media from ${hostOf(pageUrl)}" }

        val videos = linkedSetOf<String>()
        val images = linkedSetOf<String>()

        fun addCandidate(raw: String?, isVideo: Boolean) {
            val cleaned = cleanExtractedUrl(raw, pageUrl) ?: return
            if (shouldIgnore(cleaned)) return
            if (isVideo) {
                videos.add(cleaned)
            } else {
                images.add(cleaned)
            }
        }

        // 1. OpenGraph & Twitter meta tags (highest quality)
        val metaRegex = Regex("<meta\\s+[^>]*>", RegexOption.IGNORE_CASE)
        metaRegex.findAll(html).forEach { match ->
            val tag = match.value
            val key = attrValue(tag, "property") ?: attrValue(tag, "name") ?: return@forEach
            val content = attrValue(tag, "content") ?: return@forEach
            when (key.lowercase()) {
                "og:video", "og:video:secure_url", "og:video:url", "twitter:player:stream" ->
                    addCandidate(content, isVideo = true)
                "og:image", "og:image:secure_url", "og:image:url",
                "twitter:image", "twitter:image:src" ->
                    addCandidate(content, isVideo = false)
            }
        }

        // 2. JSON embedded URLs (Instagram display_url, video_url, Pinterest originals, etc.)
        Regex("\"(video_url|contentUrl)\"\\s*:\\s*\"(https?:\\\\?/\\\\?/[^\"\\\\]+)\"").findAll(html).forEach {
            addCandidate(unescapeJsonUrl(it.groupValues[2]), isVideo = true)
        }
        Regex("\"(display_url|url|contentUrl|thumbnailUrl)\"\\s*:\\s*\"(https?:\\\\?/\\\\?/[^\"]+?\\.(?:jpg|jpeg|png|webp|gif)[^\"]*)\"", RegexOption.IGNORE_CASE)
            .findAll(html).forEach {
                addCandidate(unescapeJsonUrl(it.groupValues[2]), isVideo = false)
            }

        // 3. Direct HTML <video>/<source> and <img> tags
        if (!photosOnly) {
            Regex("<(?:video|source)[^>]+src=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                .findAll(html).forEach { addCandidate(it.groupValues[1], isVideo = true) }
        }
        Regex("<img[^>]+(?:data-src|src)=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
            .findAll(html).forEach { addCandidate(it.groupValues[1], isVideo = false) }

        val items = mutableListOf<DiscoveredMediaItem>()
        if (!photosOnly) {
            videos.forEach { items.add(DiscoveredMediaItem(it, MediaKind.VIDEO)) }
        }
        // Prefer high-res images first (Pinterest originals, Twitter orig, etc.)
        val rankedImages = images.map { upgradeCommonImageUrl(it) }.distinct()
            .sortedByDescending { scoreImageUrl(it) }
        rankedImages.forEach { items.add(DiscoveredMediaItem(it, MediaKind.IMAGE)) }

        return WebExtractionResult(title = title, items = items.take(maxItems))
    }

    fun downloadDirectFile(
        mediaUrl: String,
        outputDir: File,
        referer: String,
        cookiesFile: File?,
        preferredName: String,
        hintKind: MediaKind,
        onProgress: (Float, String) -> Unit,
        isCancelled: () -> Boolean
    ): DownloadedMediaFile {
        if (!outputDir.exists()) outputDir.mkdirs()
        var conn: HttpURLConnection? = null
        try {
            conn = openConnection(mediaUrl, "GET", referer, loadCookieHeader(cookiesFile, mediaUrl))
            conn.instanceFollowRedirects = true
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code while downloading media")
            }

            val detectedKind = contentTypeToKind(conn.contentType) ?: hintKind
            val ext = extFromMime(conn.contentType, mediaUrl, detectedKind)
            val safeBase = preferredName
                .replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]+"), "_")
                .trim(' ', '.')
                .ifEmpty { "media_${System.currentTimeMillis()}" }
                .take(75)

            var outFile = File(outputDir, "$safeBase.$ext")
            var idx = 1
            while (outFile.exists()) {
                outFile = File(outputDir, "${safeBase}_$idx.$ext")
                idx++
            }

            val totalBytes = conn.contentLengthLong
            var readTotal = 0L
            val buf = ByteArray(64 * 1024)

            conn.inputStream.use { input ->
                outFile.outputStream().use { out ->
                    while (true) {
                        if (isCancelled()) {
                            outFile.delete()
                            throw InterruptedException("Cancelled")
                        }
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        readTotal += n
                        val pct = if (totalBytes > 0L) (readTotal * 100f / totalBytes).coerceIn(0f, 99f) else 50f
                        val mb = String.format("%.1f MB", readTotal / 1_048_576.0)
                        onProgress(pct, "Downloading ${detectedKind.label} ($mb)")
                    }
                }
            }

            if (!outFile.exists() || outFile.length() == 0L) {
                outFile.delete()
                throw IllegalStateException("Downloaded file is empty")
            }
            return DownloadedMediaFile(outFile, detectedKind)
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchHtml(url: String, cookieHeader: String?): String {
        var conn: HttpURLConnection? = null
        return try {
            conn = openConnection(url, "GET", url, cookieHeader)
            conn.instanceFollowRedirects = true
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code while opening page")
            }
            // Limit HTML read to 2MB for 4GB RAM safety
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(8192)
                while (sb.length < 2 * 1024 * 1024) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    sb.append(buf, 0, read)
                }
                sb.toString()
            }
        } finally {
            conn?.disconnect()
        }
    }

    private fun openConnection(
        url: String,
        method: String,
        referer: String,
        cookieHeader: String?
    ): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 20_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("User-Agent", DESKTOP_UA)
        conn.setRequestProperty("Accept", "*/*")
        if (referer.isNotBlank()) conn.setRequestProperty("Referer", referer)
        if (!cookieHeader.isNullOrBlank()) conn.setRequestProperty("Cookie", cookieHeader)
        return conn
    }

    private fun attrValue(tag: String, attr: String): String? {
        val regex = Regex("$attr\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        return regex.find(tag)?.groupValues?.get(1)?.replace("&amp;", "&")?.trim()
    }

    private fun extractTitle(html: String): String {
        val ogTitle = Regex(
            "<meta[^>]+(?:property|name)=[\"']og:title[\"'][^>]+content=[\"']([^\"']+)[\"']",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.get(1)
        val raw = ogTitle ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1) ?: ""
        return raw.replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"").trim()
    }

    private fun unescapeJsonUrl(raw: String): String {
        return raw
            .replace("\\/", "/")
            .replace("\\u0026", "&")
            .replace("\\u0025", "%")
            .replace("&amp;", "&")
    }

    private fun cleanExtractedUrl(raw: String?, baseUrl: String): String? {
        if (raw.isNullOrBlank()) return null
        val t = raw.trim().replace("&amp;", "&")
        return try {
            when {
                t.startsWith("http://") || t.startsWith("https://") -> t
                t.startsWith("//") -> "https:$t"
                t.startsWith("/") -> URI(baseUrl).resolve(t).toString()
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun shouldIgnore(url: String): Boolean {
        val lower = url.lowercase()
        return IGNORE_URL_TOKENS.any { lower.contains(it) }
    }

    private fun upgradeCommonImageUrl(url: String): String {
        // Twitter / X images: ask for original quality
        if (url.contains("pbs.twimg.com/media/") && url.contains("name=")) {
            return url.replace(Regex("name=[a-zA-Z0-9_]+"), "name=orig")
        }
        return url
    }

    private fun scoreImageUrl(url: String): Int {
        val lower = url.lowercase()
        var score = 0
        if (lower.contains("originals") || lower.contains("name=orig")) score += 40
        if (lower.contains("cdninstagram") || lower.contains("fbcdn.net")) score += 30
        if (lower.contains("i.redd.it") || lower.contains("pbs.twimg.com")) score += 30
        if (lower.contains("1080") || lower.contains("1280") || lower.contains("large")) score += 15
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")) score += 10
        if (lower.contains("thumb") || lower.contains("small")) score -= 20
        return score
    }

    private fun hostOf(url: String): String {
        return try {
            (URI(url).host ?: "Web").removePrefix("www.")
        } catch (_: Exception) {
            "Web"
        }
    }
}
