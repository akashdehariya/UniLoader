package com.uniloader.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import android.app.Activity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.uniloader.app.BuildConfig
import com.uniloader.app.EngineInitState
import com.uniloader.app.engine.YtDlpEngine
import com.uniloader.app.model.DeveloperLinks
import com.uniloader.app.model.DownloadMode
import com.uniloader.app.model.DownloadTask
import com.uniloader.app.model.HistoryItem
import com.uniloader.app.model.SaveLocation
import com.uniloader.app.model.TaskStatus
import com.uniloader.app.ui.theme.AccentCyan
import com.uniloader.app.ui.theme.AccentIndigo
import com.uniloader.app.ui.theme.AccentPurple
import com.uniloader.app.ui.theme.BgDark
import com.uniloader.app.ui.theme.BorderDark
import com.uniloader.app.ui.theme.ErrorRed
import com.uniloader.app.ui.theme.InstagramPink
import com.uniloader.app.ui.theme.SuccessGreen
import com.uniloader.app.ui.theme.SurfaceDark
import com.uniloader.app.ui.theme.SurfaceVariantDark
import com.uniloader.app.ui.theme.TelegramBlue
import com.uniloader.app.ui.theme.TextMuted
import com.uniloader.app.ui.theme.TextPrimary
import com.uniloader.app.ui.theme.WarningAmber
import com.uniloader.app.ui.theme.WebsiteTeal
import com.uniloader.app.ui.theme.YouTubeRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(viewModel: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tasks by viewModel.tasks.collectAsState()
    val engineState by viewModel.engineState.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsState()
    val isDownloadingUpdate by viewModel.isDownloadingUpdate.collectAsState()
    val updateProgress by viewModel.updateProgress.collectAsState()
    val updateStatusText by viewModel.updateStatusText.collectAsState()
    val downloadedUpdateFile by viewModel.downloadedUpdateFile.collectAsState()

    LaunchedEffect(tasks) {
        if (tasks.any { it.status == TaskStatus.COMPLETED }) {
            viewModel.refreshHistory()
        }
    }

    if (showUpdateDialog && availableUpdate != null) {
        val update = availableUpdate!!
        val sizeMb = if (update.sizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", update.sizeBytes / 1_048_576.0)
        } else ""
        AlertDialog(
            onDismissRequest = { if (!isDownloadingUpdate) viewModel.dismissUpdateDialog() },
            containerColor = SurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextMuted,
            icon = {
                Icon(
                    Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    "Update Available • v${update.latestVersion}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Current: v${BuildConfig.VERSION_NAME}  →  New: v${update.latestVersion}" +
                            if (sizeMb.isNotBlank()) "  ($sizeMb)" else "",
                        color = AccentCyan,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        update.releaseNotes,
                        fontSize = 12.5.sp,
                        color = TextPrimary,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isDownloadingUpdate || updateStatusText.isNotBlank()) {
                        LinearProgressIndicator(
                            progress = { (updateProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = AccentCyan,
                            trackColor = BgDark
                        )
                        Text(
                            if (isDownloadingUpdate) "${updateProgress.toInt()}% • $updateStatusText" else updateStatusText,
                            fontSize = 11.5.sp,
                            color = AccentCyan
                        )
                    }
                }
            },
            confirmButton = {
                if (downloadedUpdateFile != null && !isDownloadingUpdate) {
                    Button(
                        onClick = { viewModel.retryInstallDownloadedUpdate() },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) {
                        Text("Install Now", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { viewModel.downloadAndInstallUpdate() },
                        enabled = !isDownloadingUpdate,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo)
                    ) {
                        Text(if (isDownloadingUpdate) "Downloading..." else "Update Now", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (!isDownloadingUpdate) {
                    TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                        Text("Later", color = TextMuted)
                    }
                }
            }
        )
    }

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                tonalElevation = 0.dp,
                modifier = Modifier.border(width = 1.dp, color = BorderDark)
            ) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = AccentCyan,
                    indicatorColor = AccentIndigo.copy(alpha = 0.35f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    colors = navColors,
                    icon = { Icon(Icons.Rounded.Download, contentDescription = "Download") },
                    label = { Text("Download", fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = {
                        viewModel.refreshHistory()
                        selectedTab = 1
                    },
                    colors = navColors,
                    icon = { Icon(Icons.Rounded.History, contentDescription = "Library") },
                    label = { Text("Library", fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    colors = navColors,
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings", fontWeight = FontWeight.SemiBold) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            EngineBanner(
                state = engineState,
                onRetry = { viewModel.retryEngineInit() }
            )
            when (selectedTab) {
                0 -> DownloadTab(
                    viewModel = viewModel,
                    engineReady = engineState is EngineInitState.Ready,
                    onOpenQueue = { selectedTab = 1 }
                )
                1 -> LibraryTab(viewModel = viewModel)
                2 -> SettingsTab(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun EngineBanner(state: EngineInitState, onRetry: () -> Unit) {
    when (state) {
        EngineInitState.Ready -> Unit
        EngineInitState.Initializing -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(AccentIndigo.copy(alpha = 0.28f), AccentCyan.copy(alpha = 0.16f))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = AccentCyan
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Initializing yt-dlp & FFmpeg engine...",
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        is EngineInitState.Error -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ErrorRed.copy(alpha = 0.2f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Engine error: ${state.message}",
                    color = Color(0xFFFECACA),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(onClick = onRetry) { Text("Retry") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadTab(
    viewModel: MainViewModel,
    engineReady: Boolean,
    onOpenQueue: () -> Unit
) {
    val url by viewModel.url.collectAsState()
    val selectedMode by viewModel.selectedMode.collectAsState()
    val clipStart by viewModel.clipStart.collectAsState()
    val clipEnd by viewModel.clipEnd.collectAsState()
    val downloadSubtitles by viewModel.downloadSubtitles.collectAsState()
    val embedThumbnail by viewModel.embedThumbnail.collectAsState()
    val downloadPlaylist by viewModel.downloadPlaylist.collectAsState()
    val preview by viewModel.preview.collectAsState()
    val isFetching by viewModel.isFetchingPreview.collectAsState()
    val message by viewModel.message.collectAsState()
    val isError by viewModel.isErrorMessage.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val hasCookies by viewModel.hasCookies.collectAsState()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val activeTask = tasks.firstOrNull {
        it.status == TaskStatus.DOWNLOADING || it.status == TaskStatus.PROCESSING
    }

    val modeGroups = remember {
        listOf(
            "Smart" to Icons.Rounded.AutoAwesome,
            "Video" to Icons.Rounded.Movie,
            "Audio" to Icons.Rounded.MusicNote,
            "Tools" to Icons.Rounded.ContentCut
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Gradient Hero Header Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF1E1B4B),
                            Color(0xFF172554),
                            Color(0xFF0C4A6E)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(AccentIndigo.copy(alpha = 0.7f), AccentCyan.copy(alpha = 0.5f))
                    ),
                    RoundedCornerShape(22.dp)
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(AccentIndigo, AccentPurple, AccentCyan))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "UniLoader",
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(AccentCyan.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("v${BuildConfig.VERSION_NAME}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
                                }
                            }
                            Text(
                                "Any Link • Photos, Videos & Audio",
                                fontSize = 12.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                    IconButton(
                        onClick = { shareAppLink(context) },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share App",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(if (engineReady) "Engine Ready" else "Loading...", engineReady)
                    StatusBadge("Auto HQ", true)
                    StatusBadge(if (hasCookies) "Cookies On" else "No Cookies", hasCookies)
                }
                val updateBanner by viewModel.availableUpdate.collectAsState()
                updateBanner?.let { upd ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SuccessGreen.copy(alpha = 0.2f))
                            .border(1.dp, SuccessGreen.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .clickable { viewModel.openUpdateDialog() }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "New update v${upd.latestVersion} ready!",
                                color = Color(0xFFA7F3D0),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("Tap to update", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // URL Input Card
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Paste any link (Video, Reel, Photo, Post or File)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFCBD5E1)
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { viewModel.setUrl(it) },
                    placeholder = { Text("https://youtube.com/... instagram.com/... or any URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = BorderDark,
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark
                    ),
                    trailingIcon = {
                        if (url.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setUrl("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = TextMuted)
                            }
                        }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.getText()?.text?.trim()?.let { viewModel.setUrl(it) }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.fetchPreview() },
                        enabled = !isFetching && url.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AccentCyan)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Preview", fontWeight = FontWeight.SemiBold)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("YouTube", "Instagram", "TikTok", "Facebook", "X", "Pinterest", "Reddit", "SoundCloud", "Web Photos")
                        .forEach { site ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(site, fontSize = 10.5.sp, color = TextMuted)
                            }
                        }
                }
            }
        }

        // Preview Card
        AnimatedVisibility(visible = preview != null) {
            preview?.let { info ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!info.thumbnailUrl.isNullOrBlank()) {
                            Box {
                                AsyncImage(
                                    model = info.thumbnailUrl,
                                    contentDescription = info.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 106.dp, height = 72.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BgDark)
                                )
                                val badge = when {
                                    info.durationSec > 0 -> YtDlpEngine.formatDuration(info.durationSec)
                                    info.photoCount > 0 -> "${info.photoCount} Photo"
                                    else -> ""
                                }
                                if (badge.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(badge, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                info.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                listOf(info.uploader, info.extractor).filter { it.isNotBlank() }.joinToString(" • "),
                                fontSize = 11.5.sp,
                                color = AccentCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (info.maxQualityLabel.isNotBlank()) {
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SuccessGreen.copy(alpha = 0.2f))
                                        .border(1.dp, SuccessGreen.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "Max Quality: ${info.maxQualityLabel}",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFFA7F3D0),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Grouped Mode & Quality Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Format / Mode", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)

                modeGroups.forEach { (groupName, groupIcon) ->
                    val itemsInGroup = DownloadMode.entries.filter { it.group == groupName }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(groupIcon, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(groupName, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsInGroup.forEach { mode ->
                                FilterChip(
                                    selected = selectedMode == mode,
                                    onClick = { viewModel.setMode(mode) },
                                    label = {
                                        Text(
                                            mode.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selectedMode == mode) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(11.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = SurfaceVariantDark,
                                        selectedContainerColor = AccentIndigo.copy(alpha = 0.36f),
                                        selectedLabelColor = Color.White,
                                        labelColor = TextMuted
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedMode == mode,
                                        borderColor = BorderDark,
                                        selectedBorderColor = AccentCyan
                                    )
                                )
                            }
                        }
                    }
                }

                // Selected mode hint pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentCyan.copy(alpha = 0.1f))
                        .border(1.dp, AccentCyan.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(selectedMode.subtitle, fontSize = 12.sp, color = AccentCyan, fontWeight = FontWeight.Medium)
                }

                // Clip inputs
                AnimatedVisibility(visible = selectedMode == DownloadMode.CLIP) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = clipStart,
                            onValueChange = { viewModel.setClipStart(it) },
                            label = { Text("Start (00:10)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = clipEnd,
                            onValueChange = { viewModel.setClipEnd(it) },
                            label = { Text("End (00:45)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                if (selectedMode.isAudio) {
                    ToggleRow("Embed Thumbnail & Metadata", embedThumbnail) {
                        viewModel.setEmbedThumbnail(it)
                    }
                } else if (selectedMode != DownloadMode.CLIP && selectedMode != DownloadMode.PHOTOS_ALL) {
                    ToggleRow("Embed Subtitles (en, hi)", downloadSubtitles) {
                        viewModel.setDownloadSubtitles(it)
                    }
                }
                if (selectedMode != DownloadMode.PHOTOS_ALL) {
                    ToggleRow("Download Full Playlist", downloadPlaylist) {
                        viewModel.setDownloadPlaylist(it)
                    }
                }
            }
        }

        // Gradient Download CTA
        val canDownload = engineReady ||
            selectedMode == DownloadMode.PHOTOS_ALL ||
            selectedMode == DownloadMode.AUTO_MEDIA ||
            selectedMode == DownloadMode.AUTO_HIGH_QUALITY
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (canDownload) {
                        Brush.horizontalGradient(listOf(AccentIndigo, AccentPurple, AccentCyan))
                    } else {
                        Brush.horizontalGradient(listOf(SurfaceVariantDark, SurfaceVariantDark))
                    }
                )
                .clickable(enabled = canDownload) { viewModel.enqueueDownload() },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (selectedMode) {
                        DownloadMode.PHOTOS_ALL -> "Save Photos to Gallery"
                        DownloadMode.AUTO_HIGH_QUALITY -> "Download Auto High Quality"
                        else -> "Download to Gallery"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        // Inline Message Banner
        AnimatedVisibility(visible = message != null) {
            message?.let { msg ->
                val bg = if (isError) ErrorRed.copy(alpha = 0.16f) else SuccessGreen.copy(alpha = 0.16f)
                val fg = if (isError) Color(0xFFFECACA) else Color(0xFFA7F3D0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(1.dp, (if (isError) ErrorRed else SuccessGreen).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = fg, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.clearMessage() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = fg, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Active Download Card
        activeTask?.let { task ->
            TaskProgressCard(
                task = task,
                onCancel = { viewModel.cancelTask(task.id) },
                onClick = onOpenQueue
            )
        }

        // Quick Developer Social Strip on Home
        DeveloperConnectCard(context = context, compact = true)

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun LibraryTab(viewModel: MainViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val history by viewModel.history.collectAsState()
    val context = LocalContext.current
    val igLoginLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            viewModel.refreshCookiesState()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tasks.isNotEmpty()) {
            item {
                Text("Queue & Active", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = TextPrimary)
            }
            items(tasks, key = { "task_${it.id}" }) { task ->
                TaskProgressCard(
                    task = task,
                    onCancel = { viewModel.cancelTask(task.id) },
                    onDismiss = { viewModel.removeTask(task.id) },
                    onLoginInstagram = if (task.status == TaskStatus.FAILED && YtDlpEngine.isInstagramUrl(task.url)) {
                        { igLoginLauncher.launch(Intent(context, InstagramLoginActivity::class.java)) }
                    } else null
                )
            }
        }

        item {
            if (history.isNotEmpty()) {
                val vidCount = history.count { it.modeLabel.equals("VIDEO", true) }
                val photoCount = history.count { it.modeLabel.equals("PHOTO", true) }
                val audioCount = history.count { it.modeLabel.equals("AUDIO", true) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryStatChip("All", history.size.toString(), AccentIndigo, Modifier.weight(1f))
                    LibraryStatChip("Videos", vidCount.toString(), AccentCyan, Modifier.weight(1f))
                    LibraryStatChip("Photos", photoCount.toString(), InstagramPink, Modifier.weight(1f))
                    LibraryStatChip("Audio", audioCount.toString(), AccentPurple, Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Saved Media (${history.size})",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )
                if (history.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearHistoryListOnly() }) {
                        Text("Clear list", fontSize = 12.sp, color = AccentCyan)
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderDark, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            tint = AccentCyan,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("No downloads yet", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 15.sp)
                        Text(
                            "Paste any video, photo, or audio link in the Download tab — or share directly from YouTube, Instagram, X, or Pinterest!",
                            color = TextMuted,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        } else {
            items(history, key = { it.id }) { item ->
                HistoryCard(
                    item = item,
                    onOpen = { openMedia(context, item) },
                    onShare = { shareMedia(context, item) },
                    onDelete = { viewModel.deleteHistoryItem(item) }
                )
            }
        }
    }
}

@Composable
private fun SettingsTab(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsState()
    val hasCookies by viewModel.hasCookies.collectAsState()
    val isUpdating by viewModel.isUpdatingEngine.collectAsState()
    val isSyncingCookies by viewModel.isSyncingCookies.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val message by viewModel.message.collectAsState()
    var cookiesInput by remember { mutableStateOf("") }
    var cookiesUrlInput by remember(settings.cookiesSourceUrl) { mutableStateOf(settings.cookiesSourceUrl) }
    val context = LocalContext.current

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importCookiesUri(it) }
    }
    val igLoginLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            viewModel.refreshCookiesState()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings & About", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)

        // Dedicated About App & Share Card
        AboutAppCard(context = context)

        // Developer Connect Card (Prominent!)
        DeveloperConnectCard(context = context, compact = false)

        // Save Location
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Save Location", fontWeight = FontWeight.Bold, color = TextPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SaveLocation.entries.forEach { loc ->
                        FilterChip(
                            selected = settings.saveLocation == loc,
                            onClick = { viewModel.updateSettings { it.copy(saveLocation = loc) } },
                            label = { Text(loc.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentIndigo.copy(alpha = 0.35f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Text(
                    "Gallery mode saves Photos → Pictures/UniLoader, Videos → Movies/UniLoader, and Audio → Music/UniLoader so everything appears immediately in Gallery.",
                    fontSize = 11.5.sp,
                    color = TextMuted
                )
            }
        }

        // Performance & Subtitles
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Performance & Subtitles", fontWeight = FontWeight.Bold, color = TextPrimary)
                ToggleRow("Low-RAM Mode (best for 4GB phones)", settings.lowRamMode) { enabled ->
                    viewModel.updateSettings { it.copy(lowRamMode = enabled) }
                }
                OutlinedTextField(
                    value = settings.subtitleLangs,
                    onValueChange = { langs -> viewModel.updateSettings { it.copy(subtitleLangs = langs) } },
                    label = { Text("Subtitle Languages (e.g. en,hi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Cookies Manager
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Instagram / X Cookies", fontWeight = FontWeight.Bold, color = TextPrimary)
                    StatusBadge(if (hasCookies) "Saved" else "Not set", hasCookies)
                }
                Text(
                    "Easiest way: sign into Instagram once inside the app (no cookies.txt export needed!). Your login stays private on this phone only.",
                    fontSize = 11.5.sp,
                    color = TextMuted
                )
                Button(
                    onClick = {
                        igLoginLauncher.launch(Intent(context, InstagramLoginActivity::class.java))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = InstagramPink)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (hasCookies) "Reconnect Instagram Login" else "Login to Instagram (Easy)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedTextField(
                    value = cookiesUrlInput,
                    onValueChange = { cookiesUrlInput = it },
                    label = { Text("Private cookies.txt URL (optional https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedButton(
                    onClick = { viewModel.syncCookiesFromUrl(cookiesUrlInput) },
                    enabled = !isSyncingCookies && cookiesUrlInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSyncingCookies) "Syncing..." else "Sync from Private URL", fontSize = 12.sp)
                }
                OutlinedTextField(
                    value = cookiesInput,
                    onValueChange = { cookiesInput = it },
                    placeholder = { Text("# Netscape HTTP Cookie File...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("text/plain", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import File", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            viewModel.saveCookiesText(cookiesInput)
                            cookiesInput = ""
                        },
                        enabled = cookiesInput.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Save Text", fontSize = 12.sp)
                    }
                }
                if (hasCookies) {
                    TextButton(onClick = { viewModel.clearCookies() }) {
                        Text("Remove saved cookies", color = ErrorRed)
                    }
                }
            }
        }

        // In-app App Updater
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("App Updates", fontWeight = FontWeight.Bold, color = TextPrimary)
                    StatusBadge(
                        if (availableUpdate != null) "v${availableUpdate!!.latestVersion} available"
                        else "v${BuildConfig.VERSION_NAME}",
                        availableUpdate == null
                    )
                }
                Text(
                    "Checks GitHub Releases and installs new versions right inside the app without visiting a browser.",
                    fontSize = 11.5.sp,
                    color = TextMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.checkForAppUpdate(manual = true) },
                        enabled = !isCheckingUpdate,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isCheckingUpdate) "Checking..." else "Check for Updates", fontSize = 12.5.sp)
                    }
                    if (availableUpdate != null) {
                        OutlinedButton(
                            onClick = { viewModel.openUpdateDialog() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Update", fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        // In-app yt-dlp Updater
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Update yt-dlp Engine", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    "If a site changes, update the built-in yt-dlp engine right here without reinstalling the app.",
                    fontSize = 11.5.sp,
                    color = TextMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.updateEngine(nightly = false) },
                        enabled = !isUpdating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stable", fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.updateEngine(nightly = true) },
                        enabled = !isUpdating,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Nightly", fontSize = 12.5.sp)
                    }
                }
            }
        }

        message?.let {
            Text(it, color = AccentCyan, fontSize = 12.5.sp)
        }

        Text(
            "UniLoader v${BuildConfig.VERSION_NAME} • Made with ❤️ by ${DeveloperLinks.NAME}\nShare any link from another app → UniLoader",
            color = TextMuted,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun AboutAppCard(context: Context) {
    val clipboard = LocalClipboardManager.current
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("About App", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                }
                StatusBadge("v${BuildConfig.VERSION_NAME}", true)
            }
            Text(
                "UniLoader is a free universal downloader for photos, videos, audio, playlists & direct files from any link — no Termux required. Share the link below with friends!",
                fontSize = 12.sp,
                color = TextMuted
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceVariantDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    DeveloperLinks.RELEASES_LATEST,
                    fontSize = 11.5.sp,
                    color = AccentCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { shareAppLink(context) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share App", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(DeveloperLinks.RELEASES_LATEST))
                        Toast.makeText(context, "App download link copied!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Link", fontSize = 12.5.sp)
                }
            }
            SocialButton(
                label = "Open on GitHub (Source & Releases)",
                icon = Icons.Rounded.Code,
                accent = AccentCyan,
                modifier = Modifier.fillMaxWidth()
            ) { openExternalUrl(context, DeveloperLinks.GITHUB_REPO) }
        }
    }
}

@Composable
private fun DeveloperConnectCard(context: Context, compact: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(AccentIndigo.copy(alpha = 0.55f), AccentCyan.copy(alpha = 0.4f))
                ),
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 34.dp else 42.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(AccentIndigo, AccentCyan))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "AD",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = if (compact) 12.sp else 15.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Created by ${DeveloperLinks.NAME}",
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 13.sp else 15.sp,
                        color = TextPrimary
                    )
                    Text(
                        "Follow for updates, tools & new releases",
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SocialButton(
                    label = "Telegram",
                    icon = Icons.Rounded.Send,
                    accent = TelegramBlue,
                    modifier = Modifier.weight(1f)
                ) { openExternalUrl(context, DeveloperLinks.TELEGRAM) }
                SocialButton(
                    label = "Instagram",
                    icon = Icons.Rounded.CameraAlt,
                    accent = InstagramPink,
                    modifier = Modifier.weight(1f)
                ) { openExternalUrl(context, DeveloperLinks.INSTAGRAM) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SocialButton(
                    label = "YouTube",
                    icon = Icons.Rounded.SmartDisplay,
                    accent = YouTubeRed,
                    modifier = Modifier.weight(1f)
                ) { openExternalUrl(context, DeveloperLinks.YOUTUBE) }
                SocialButton(
                    label = "Website",
                    icon = Icons.Rounded.Language,
                    accent = WebsiteTeal,
                    modifier = Modifier.weight(1f)
                ) { openExternalUrl(context, DeveloperLinks.WEBSITE) }
            }
            SocialButton(
                label = "GitHub (Share App / Source)",
                icon = Icons.Rounded.Code,
                accent = AccentCyan,
                modifier = Modifier.fillMaxWidth()
            ) { openExternalUrl(context, DeveloperLinks.GITHUB_REPO) }
        }
    }
}

@Composable
private fun SocialButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun TaskProgressCard(
    task: DownloadTask,
    onCancel: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLoginInstagram: (() -> Unit)? = null
) {
    val accentColor = when (task.status) {
        TaskStatus.COMPLETED -> SuccessGreen
        TaskStatus.FAILED -> ErrorRed
        TaskStatus.CANCELLED -> WarningAmber
        else -> AccentCyan
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${task.progress.toInt()}%",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = accentColor
                )
            }
            LinearProgressIndicator(
                progress = { (task.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accentColor,
                trackColor = BgDark
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val extra = buildString {
                    append(task.mode.label)
                    if (task.etaSeconds > 0 && task.status == TaskStatus.DOWNLOADING) {
                        append(" • ETA ${YtDlpEngine.formatDuration(task.etaSeconds)}")
                    }
                    if (task.usedFallback) append(" • Smart Fallback")
                }
                Text(extra, fontSize = 11.sp, color = TextMuted)
                when (task.status) {
                    TaskStatus.QUEUED, TaskStatus.DOWNLOADING, TaskStatus.PROCESSING -> {
                        TextButton(onClick = onCancel, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Cancel", color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        if (onDismiss != null) {
                            TextButton(onClick = onDismiss, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text("Dismiss", color = TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            if (task.errorMessage.isNotBlank()) {
                Text(task.errorMessage, color = Color(0xFFFECACA), fontSize = 11.5.sp, maxLines = 4)
                if (onLoginInstagram != null) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onLoginInstagram,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InstagramPink)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Login Instagram to Unlock", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (task.statusLine.isNotBlank()) {
                Text(task.statusLine, color = TextMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun HistoryCard(
    item: HistoryItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val dateText = remember(item.timestamp) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(item.timestamp))
    }
    val sizeMb = if (item.sizeBytes > 0) String.format(Locale.US, "%.1f MB", item.sizeBytes / 1_048_576.0) else ""
    val badgeColor = when (item.modeLabel.uppercase()) {
        "PHOTO" -> InstagramPink
        "AUDIO" -> AccentPurple
        "FILE" -> WarningAmber
        else -> AccentCyan
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderDark, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.2f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(item.modeLabel, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = badgeColor)
                }
                Text(
                    listOf(sizeMb, dateText).filter { it.isNotBlank() }.joinToString(" • "),
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
            Text(
                item.title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(item.displayPath, fontSize = 11.sp, color = AccentCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpen) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
                TextButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ErrorRed)
                }
            }
        }
    }
}

@Composable
private fun LibraryStatChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = accent)
        Text(label, fontSize = 10.5.sp, color = TextMuted)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StatusBadge(text: String, ok: Boolean) {
    val color = if (ok) SuccessGreen else WarningAmber
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 10.5.sp, color = Color(0xFFE2E8F0), fontWeight = FontWeight.SemiBold)
    }
}

private fun shareAppLink(context: Context) {
    val text = "Download UniLoader — Universal Photo, Video & Audio Downloader (No Termux needed!)\n\n" +
        "Latest APK: ${DeveloperLinks.RELEASES_LATEST}\n" +
        "GitHub: ${DeveloperLinks.GITHUB_REPO}\n" +
        "Telegram: ${DeveloperLinks.TELEGRAM}"
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "UniLoader App")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share UniLoader App"))
    } catch (_: Exception) {
        Toast.makeText(context, "Could not share app link", Toast.LENGTH_SHORT).show()
    }
}

private fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
    }
}

private fun openMedia(context: Context, item: HistoryItem) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(item.uriString), item.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
    }
}

private fun shareMedia(context: Context, item: HistoryItem) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(item.uriString))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share media"))
    } catch (_: Exception) {
        Toast.makeText(context, "Could not share file", Toast.LENGTH_SHORT).show()
    }
}
