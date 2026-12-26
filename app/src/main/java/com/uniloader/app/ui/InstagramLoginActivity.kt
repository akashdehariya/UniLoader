package com.uniloader.app.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.uniloader.app.data.PreferencesStore
import com.uniloader.app.ui.theme.AccentCyan
import com.uniloader.app.ui.theme.BgDark
import com.uniloader.app.ui.theme.SuccessGreen
import com.uniloader.app.ui.theme.SurfaceDark
import com.uniloader.app.ui.theme.TextPrimary
import com.uniloader.app.ui.theme.UniLoaderTheme

/**
 * Simple in-app WebView login screen so any user can sign into Instagram
 * on their own phone without manually exporting cookies.txt files.
 */
class InstagramLoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UniLoaderTheme {
                InstagramLoginScreen(
                    onClose = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    },
                    onSaveCookies = { saveCookiesAndFinish() }
                )
            }
        }
    }

    private fun saveCookiesAndFinish() {
        val cm = CookieManager.getInstance()
        cm.flush()
        val raw = listOf(
            cm.getCookie("https://www.instagram.com"),
            cm.getCookie("https://instagram.com")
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
                "Please sign in to Instagram first, then tap Save.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Convert to Netscape HTTP Cookie File format for yt-dlp
        val expires = (System.currentTimeMillis() / 1000L) + 365L * 24L * 3600L
        val sb = StringBuilder()
        sb.append("# Netscape HTTP Cookie File\n")
        cookieMap.forEach { (name, value) ->
            sb.append(".instagram.com\tTRUE\t/\tTRUE\t$expires\t$name\t$value\n")
        }

        val prefs = PreferencesStore(applicationContext)
        prefs.saveCookies(sb.toString())
        Toast.makeText(this, "Instagram connected! Ready to download Reels & Posts.", Toast.LENGTH_SHORT).show()
        setResult(Activity.RESULT_OK)
        finish()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InstagramLoginScreen(
    onClose: () -> Unit,
    onSaveCookies: () -> Unit
) {
    var progress by remember { mutableIntStateOf(0) }
    var hasSession by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextPrimary)
                }
                Column {
                    Text(
                        "Instagram Login",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        if (hasSession) "Logged in! Tap Save" else "Sign in once on this phone",
                        color = if (hasSession) SuccessGreen else AccentCyan,
                        fontSize = 11.sp
                    )
                }
            }
            Button(
                onClick = onSaveCookies,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasSession) SuccessGreen else AccentCyan
                )
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF042F2E))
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

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    val cm = CookieManager.getInstance()
                    cm.setAcceptCookie(true)
                    cm.setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val c = CookieManager.getInstance().getCookie("https://www.instagram.com") ?: ""
                            if (c.contains("sessionid=")) {
                                hasSession = true
                            }
                        }
                    }

                    loadUrl("https://www.instagram.com/accounts/login/")
                }
            }
        )
    }
}
