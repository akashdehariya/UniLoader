package com.uniloader.app.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color as AndroidColor
import android.net.http.SslError
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.uniloader.app.analytics.AppAnalytics
import com.uniloader.app.data.PreferencesStore
import com.uniloader.app.ui.theme.AccentCyan
import com.uniloader.app.ui.theme.BgDark
import com.uniloader.app.ui.theme.ErrorRed
import com.uniloader.app.ui.theme.SuccessGreen
import com.uniloader.app.ui.theme.SurfaceDark
import com.uniloader.app.ui.theme.TextPrimary
import com.uniloader.app.ui.theme.UniLoaderTheme

/**
 * Built-in Instagram WebView login screen.
 * Saves session locally on the device so yt-dlp can download Reels/Posts
 * without ever asking users to manually export cookies.txt.
 */
class InstagramLoginActivity : ComponentActivity() {

    private var webViewRef: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UniLoaderTheme {
                InstagramLoginScreen(
                    onClose = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    },
                    onSave = { saveSessionAndFinish() },
                    onWebViewReady = { webViewRef = it }
                )
            }
        }
    }

    override fun onDestroy() {
        webViewRef?.destroy()
        webViewRef = null
        super.onDestroy()
    }

    private fun saveSessionAndFinish() {
        val cm = CookieManager.getInstance()
        cm.flush()
        val raw = listOf(
            cm.getCookie("https://www.instagram.com"),
            cm.getCookie("https://instagram.com"),
            cm.getCookie("https://m.instagram.com")
        ).filterNotNull().joinToString("; ")

        val cookieMap = linkedMapOf<String, String>()
        raw.split(";").forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val key = part.substring(0, idx).trim()
                val value = part.substring(idx + 1).trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    cookieMap[key] = value
                }
            }
        }

        if (!cookieMap.containsKey("sessionid")) {
            Toast.makeText(
                this,
                "First login inside the page below, then tap Save.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val expires = (System.currentTimeMillis() / 1000L) + 365L * 24L * 3600L
        val sb = StringBuilder("# Netscape HTTP Cookie File\n")
        cookieMap.forEach { (name, value) ->
            sb.append(".instagram.com\tTRUE\t/\tTRUE\t$expires\t$name\t$value\n")
        }

        PreferencesStore(applicationContext).saveCookies(sb.toString())
        AppAnalytics.logEvent("instagram_login_saved")
        Toast.makeText(this, "Instagram connected!", Toast.LENGTH_SHORT).show()
        setResult(Activity.RESULT_OK)
        finish()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InstagramLoginScreen(
    onClose: () -> Unit,
    onSave: () -> Unit,
    onWebViewReady: (WebView) -> Unit
) {
    val loginUrl = "https://www.instagram.com/accounts/login/?next=/"
    var progress by remember { mutableIntStateOf(0) }
    var hasSession by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Loading Instagram...") }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .statusBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Instagram Login",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        if (hasSession) "Logged in! Tap Save" else statusText,
                        color = if (hasSession) SuccessGreen else AccentCyan,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = {
                    loadError = null
                    statusText = "Reloading..."
                    webViewInstance?.loadUrl(loginUrl)
                }
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = TextPrimary, modifier = Modifier.size(20.dp))
            }
            Button(
                onClick = onSave,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasSession) SuccessGreen else AccentCyan
                )
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF042F2E), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    "Save",
                    color = Color(0xFF042F2E),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = AccentCyan,
                trackColor = SurfaceDark
            )
        }

        loadError?.let { err ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ErrorRed.copy(alpha = 0.22f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Page error: $err",
                    color = Color(0xFFFECACA),
                    fontSize = 11.5.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 2
                )
            }
        }

        // Properly weighted full-height WebView container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.WHITE)

                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        @Suppress("DEPRECATION")
                        settings.databaseEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.loadsImagesAutomatically = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        // Standard mobile Chrome UA without "wv" so Instagram serves the real login UI
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                if (newProgress == 100 && !hasSession && loadError == null) {
                                    statusText = "Sign in below, then tap Save"
                                }
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val u = request?.url ?: return false
                                val scheme = u.scheme?.lowercase() ?: ""
                                // Keep http/https inside WebView; block instagram:// or intent:// redirects
                                return if (scheme == "http" || scheme == "https") {
                                    false
                                } else {
                                    true
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val c = CookieManager.getInstance().getCookie("https://www.instagram.com") ?: ""
                                if (c.contains("sessionid=")) {
                                    hasSession = true
                                    statusText = "Logged in! Tap Save"
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    loadError = error?.description?.toString() ?: "Check internet connection"
                                    statusText = "Failed to load"
                                }
                            }

                            @Suppress("DEPRECATION")
                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.cancel()
                                loadError = "SSL error"
                            }
                        }

                        webViewInstance = this
                        onWebViewReady(this)
                        loadUrl(loginUrl)
                    }
                }
            )
        }
    }
}
