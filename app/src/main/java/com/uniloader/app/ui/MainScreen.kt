package com.uniloader.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.uniloader.app.EngineInitState
import com.uniloader.app.engine.YtDlpEngine
import com.uniloader.app.model.DownloadMode
import com.uniloader.app.model.DownloadTask
import com.uniloader.app.model.HistoryItem
import com.uniloader.app.model.SaveLocation
import com.uniloader.app.model.TaskStatus
import com.uniloader.app.ui.theme.AccentCyan
import com.uniloader.app.ui.theme.AccentIndigo
import com.uniloader.app.ui.theme.BgDark
import com.uniloader.app.ui.theme.BorderDark
import com.uniloader.app.ui.theme.ErrorRed
import com.uniloader.app.ui.theme.SuccessGreen
import com.uniloader.app.ui.theme.SurfaceDark
import com.uniloader.app.ui.theme.SurfaceVariantDark
import com.uniloader.app.ui.theme.TextMuted
import com.uniloader.app.ui.theme.TextPrimary
import com.uniloader.app.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(viewModel: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tasks by viewModel.tasks.collectAsState()
    val engineState by viewModel.engineState.collectAsState()

    LaunchedEffect(tasks) {
        if (tasks.any { it.status == TaskStatus.COMPLETED }) {
            viewModel.refreshHistory()
        }
    }

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark, tonalElevation = 0.dp) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Download, contentDescription = "Download") },
                    label = { Text("Download") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = {
                        viewModel.refreshHistory()
                        selectedTab = 1
                    },
                    icon = { Icon(Icons.Rounded.History, contentDescription = "Library") },
                    label = { Text("Queue & Files") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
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
                    .background(AccentIndigo.copy(alpha = 0.2f))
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
                    "Setting up built-in yt-dlp & FFmpeg engine...",
                    color = TextPrimary,
                    fontSize = 12.5.sp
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

    val clipboard = LocalClipboardManager.current
    val activeTask = tasks.firstOrNull {
        it.status == TaskStatus.DOWNLOADING || it.status == TaskStatus.PROCESSING
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column(modifier = Modifier.padding(top = 4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(AccentIndigo, AccentCyan))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        "UniLoader",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Text(
                        "Universal Video & Audio Downloader",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(if (engineReady) "Engine Ready" else "Loading...", engineReady)
                StatusBadge(if (hasCookies) "Cookies Saved" else "No Cookies", hasCookies)
            }
        }

        // URL Input Card
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Paste Link (YouTube, Instagram, TikTok, FB, X, SoundCloud...)", fontSize = 12.sp, color = TextMuted)
                OutlinedTextField(
                    value = url,
                    onValueChange = { viewModel.setUrl(it) },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        if (url.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setUrl("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear")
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
                        Text("Paste")
                    }
                    OutlinedButton(
                        onClick = { viewModel.fetchPreview() },
                        enabled = engineReady && !isFetching && url.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Preview")
                    }
                }
            }
        }

        // Preview Card
        AnimatedVisibility(visible = preview != null) {
            preview?.let { info ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AccentIndigo.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!info.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = info.thumbnailUrl,
                                contentDescription = info.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 96.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BgDark)
                            )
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
                            val meta = listOf(
                                info.uploader.takeIf { it.isNotBlank() },
                                YtDlpEngine.formatDuration(info.durationSec).takeIf { it.isNotBlank() },
                                info.extractor.takeIf { it.isNotBlank() }
                            ).filterNotNull().joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(meta, fontSize = 11.5.sp, color = TextMuted, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Mode & Quality Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Format & Quality", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DownloadMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { viewModel.setMode(mode) },
                            label = { Text(mode.label, fontSize = 12.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentIndigo.copy(alpha = 0.28f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Text(selectedMode.subtitle, fontSize = 12.sp, color = AccentCyan)

                // Video Clip Inputs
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

                // Toggles
                if (selectedMode.isAudio) {
                    ToggleRow("Embed Thumbnail & Metadata", embedThumbnail) {
                        viewModel.setEmbedThumbnail(it)
                    }
                } else if (selectedMode != DownloadMode.CLIP) {
                    ToggleRow("Embed Subtitles (en, hi)", downloadSubtitles) {
                        viewModel.setDownloadSubtitles(it)
                    }
                }
                ToggleRow("Download Full Playlist", downloadPlaylist) {
                    viewModel.setDownloadPlaylist(it)
                }
            }
        }

        // Download Button
        Button(
            onClick = { viewModel.enqueueDownload() },
            enabled = engineReady,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Download to Gallery", fontSize = 16.sp, fontWeight = FontWeight.Bold)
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

        // Active Download Live Card
        activeTask?.let { task ->
            TaskProgressCard(
                task = task,
                onCancel = { viewModel.cancelTask(task.id) },
                onClick = onOpenQueue
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LibraryTab(viewModel: MainViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val history by viewModel.history.collectAsState()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tasks.isNotEmpty()) {
            item {
                Text("Active & Recent Queue", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
            }
            items(tasks, key = { "task_${it.id}" }) { task ->
                TaskProgressCard(
                    task = task,
                    onCancel = { viewModel.cancelTask(task.id) },
                    onDismiss = { viewModel.removeTask(task.id) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Saved Files (${history.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimary
                )
                if (history.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearHistoryListOnly() }) {
                        Text("Clear list", fontSize = 12.sp)
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Text(
                    "No downloads yet. Paste any link in Download tab or share directly from YouTube / Instagram!",
                    color = TextMuted,
                    fontSize = 13.sp
                )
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
    val message by viewModel.message.collectAsState()
    var cookiesInput by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importCookiesUri(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)

        // Save Location
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Save Location", fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SaveLocation.entries.forEach { loc ->
                        FilterChip(
                            selected = settings.saveLocation == loc,
                            onClick = { viewModel.updateSettings { it.copy(saveLocation = loc) } },
                            label = { Text(loc.label, fontSize = 12.sp) }
                        )
                    }
                }
                Text(
                    "Gallery mode saves videos directly into Movies/UniLoader and audio into Music/UniLoader so they show up immediately in Photos / Gallery.",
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
                Text("Performance & Defaults", fontWeight = FontWeight.Bold, color = TextPrimary)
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
                    "Optional: Import Netscape cookies.txt for private/login-gated Reels, posts, or age-restricted videos.",
                    fontSize = 11.5.sp,
                    color = TextMuted
                )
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

        // In-app yt-dlp Updater
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Update yt-dlp Engine", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    "If a website stops downloading, update the built-in yt-dlp engine right here without reinstalling the app.",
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
            "UniLoader v1.0.0 • Powered by yt-dlp & FFmpeg (embedded)\nShare any link from another app → UniLoader",
            color = TextMuted,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun TaskProgressCard(
    task: DownloadTask,
    onCancel: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val accentColor = when (task.status) {
        TaskStatus.COMPLETED -> SuccessGreen
        TaskStatus.FAILED -> ErrorRed
        TaskStatus.CANCELLED -> WarningAmber
        else -> AccentCyan
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    fontSize = 13.sp,
                    color = accentColor
                )
            }
            LinearProgressIndicator(
                progress = { (task.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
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
                    if (task.usedFallback) append(" • Fallback")
                }
                Text(extra, fontSize = 11.sp, color = TextMuted)
                when (task.status) {
                    TaskStatus.QUEUED, TaskStatus.DOWNLOADING, TaskStatus.PROCESSING -> {
                        TextButton(onClick = onCancel, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Cancel", color = ErrorRed, fontSize = 12.sp)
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
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                item.title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOf(item.modeLabel, sizeMb, dateText).filter { it.isNotBlank() }.joinToString(" • "),
                fontSize = 11.5.sp,
                color = TextMuted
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
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.SemiBold)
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
