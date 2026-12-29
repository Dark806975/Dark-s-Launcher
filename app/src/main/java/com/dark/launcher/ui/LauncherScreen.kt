package com.dark.launcher.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dark.launcher.LauncherViewModel
import com.dark.launcher.R
import com.dark.launcher.audio.SoundHelper
import com.dark.launcher.data.AppInfo
import com.dark.launcher.data.Prefs
import com.dark.launcher.ui.theme.LauncherStyle
import com.dark.launcher.ui.theme.LocalVisuals
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class LauncherMode {
    NORMAL,
    POTATO,
    STUDY,
    KIDS,
    FOCUS,
}

@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    apps: List<AppInfo>,
    prefs: Prefs,
    actions: LauncherActions,
    onOpenSettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val visuals = LocalVisuals.current

    var activeMode by remember {
        mutableStateOf(if (viewModel.potatoMode) LauncherMode.POTATO else LauncherMode.NORMAL)
    }

    val isPotatoLike = viewModel.potatoMode || activeMode == LauncherMode.POTATO
    val hideMultitask = isPotatoLike || activeMode == LauncherMode.FOCUS

    var rootSize by remember { mutableStateOf(Size.Zero) }
    var menuFor by remember { mutableStateOf<AppInfo?>(null) }
    var utilityOpen by remember { mutableStateOf(false) }
    var newsOpen by remember { mutableStateOf(false) }
    var darkCodeOpen by remember { mutableStateOf(false) }
    var quickSearchOpen by remember { mutableStateOf(false) }
    var foldersOpen by remember { mutableStateOf(false) }

    var hDragAccum by remember { mutableFloatStateOf(0f) }
    var vDragAccum by remember { mutableFloatStateOf(0f) }

    val anyOverlayOpen = menuFor != null || utilityOpen || newsOpen || darkCodeOpen || quickSearchOpen || foldersOpen

    BackHandler(enabled = anyOverlayOpen || viewModel.query.isNotBlank()) {
        when {
            menuFor != null -> menuFor = null
            darkCodeOpen -> darkCodeOpen = false
            utilityOpen -> utilityOpen = false
            newsOpen -> newsOpen = false
            quickSearchOpen -> quickSearchOpen = false
            foldersOpen -> foldersOpen = false
            viewModel.query.isNotBlank() -> viewModel.query = ""
        }
    }

    val modeFilteredApps = remember(apps, activeMode) {
        filterAppsForMode(apps, activeMode)
    }

    val pinnedApps = remember(modeFilteredApps, prefs.pinned) {
        val order = prefs.pinned.orEmpty()
        val byKey = modeFilteredApps.associateBy { it.key }
        val result = mutableListOf<AppInfo>()
        order.forEach { k -> byKey[k]?.let { result.add(it) } }
        if (result.isEmpty()) {
            result.addAll(modeFilteredApps.take(4))
        }
        result.distinctBy { it.key }.take(5)
    }

    val recentApps = remember(modeFilteredApps, prefs.recents) {
        val order = prefs.recents.orEmpty()
        val byKey = modeFilteredApps.associateBy { it.key }
        order.mapNotNull { byKey[it] }.distinctBy { it.key }.take(5)
    }

    val visibleApps = remember(modeFilteredApps, viewModel.query) {
        val q = viewModel.query.trim().lowercase()
        if (q.isEmpty()) modeFilteredApps
        else modeFilteredApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    val openFirstMatch: () -> Unit = {
        val first = visibleApps.firstOrNull()
        if (first != null) {
            if (!isPotatoLike) SoundHelper.playOpen()
            keyboard?.hide()
            actions.open(first)
        }
    }

    CompositionLocalProvider(LocalRootSize provides rootSize) {
        val statusPad = WindowInsets.statusBars.asPaddingValues()
        val navPad = WindowInsets.navigationBars.asPaddingValues()
        val wpRes = if (visuals.style == LauncherStyle.MUSHOKU) R.drawable.bg_anime else R.drawable.bg_casual

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootSize = Size(it.width.toFloat(), it.height.toFloat()) }
                .pointerInput(anyOverlayOpen, activeMode) {
                    if (anyOverlayOpen) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { hDragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> hDragAccum += dragAmount },
                        onDragEnd = {
                            if (activeMode == LauncherMode.KIDS) {
                                hDragAccum = 0f
                                return@detectHorizontalDragGestures
                            }
                            if (hDragAccum < -120f) {
                                if (!isPotatoLike) SoundHelper.playOpen()
                                utilityOpen = true
                            } else if (hDragAccum > 120f) {
                                if (!isPotatoLike) SoundHelper.playOpen()
                                newsOpen = true
                            }
                            hDragAccum = 0f
                        },
                    )
                }
                .pointerInput(anyOverlayOpen, activeMode) {
                    if (anyOverlayOpen) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { vDragAccum = 0f },
                        onVerticalDrag = { _, dragAmount -> vDragAccum += dragAmount },
                        onDragEnd = {
                            if (activeMode == LauncherMode.KIDS) {
                                vDragAccum = 0f
                                return@detectVerticalDragGestures
                            }
                            if (vDragAccum > 130f) {
                                if (!isPotatoLike) SoundHelper.playOpen()
                                quickSearchOpen = true
                            }
                            vDragAccum = 0f
                        },
                    )
                },
        ) {
            Image(
                painter = painterResource(id = wpRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            if (!isPotatoLike) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.14f)),
                )
                if (visuals.style == LauncherStyle.MUSHOKU) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawMagicCircleSubtle(size)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = statusPad.calculateTopPadding() + 8.dp,
                        bottom = navPad.calculateBottomPadding() + 8.dp,
                        start = 12.dp,
                        end = 12.dp,
                    )
                    .imePadding(),
            ) {
                TopHeaderBar(
                    activeMode = activeMode,
                    potatoMode = isPotatoLike,
                    onCycleMode = {
                        val modes = LauncherMode.entries
                        val next = modes[(modes.indexOf(activeMode) + 1) % modes.size]
                        activeMode = next
                        viewModel.potatoMode = (next == LauncherMode.POTATO)
                        if (next != LauncherMode.POTATO) SoundHelper.playTap()
                    },
                    onOpenDarkCode = {
                        if (!isPotatoLike) SoundHelper.playOpen()
                        darkCodeOpen = true
                    },
                    onOpenFolders = {
                        if (!isPotatoLike) SoundHelper.playTap()
                        foldersOpen = true
                    },
                    onOpenSettings = {
                        if (!isPotatoLike) SoundHelper.playTap()
                        onOpenSettings()
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (!hideMultitask) {
                    IPadMultitaskStrip(
                        apps = visibleApps.take(6),
                        potato = isPotatoLike,
                        onOpenApp = { app ->
                            if (!isPotatoLike) SoundHelper.playOpen()
                            actions.open(app)
                        },
                        onOpenDarkCode = {
                            if (!isPotatoLike) SoundHelper.playOpen()
                            darkCodeOpen = true
                        },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                SearchBarBox(
                    query = viewModel.query,
                    potato = isPotatoLike,
                    onQueryChange = { viewModel.query = it },
                    onDone = openFirstMatch,
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visibleApps, key = { it.key }) { app ->
                        AppGridTile(
                            app = app,
                            potato = isPotatoLike,
                            onClick = {
                                if (!isPotatoLike) SoundHelper.playOpen()
                                actions.open(app)
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (!isPotatoLike) SoundHelper.playTap()
                                menuFor = app
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                IPadDockRow(
                    pinned = pinnedApps,
                    recent = recentApps,
                    potato = isPotatoLike,
                    onOpenApp = { app ->
                        if (!isPotatoLike) SoundHelper.playOpen()
                        actions.open(app)
                    },
                    onLongClickApp = { app ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuFor = app
                    },
                )
            }

            if (quickSearchOpen) {
                QuickSuggestionsOverlay(
                    apps = modeFilteredApps,
                    recentKeys = prefs.recents.orEmpty(),
                    potato = isPotatoLike,
                    onOpenApp = { app ->
                        quickSearchOpen = false
                        if (!isPotatoLike) SoundHelper.playOpen()
                        actions.open(app)
                    },
                    onOpenDarkCode = {
                        quickSearchOpen = false
                        if (!isPotatoLike) SoundHelper.playOpen()
                        darkCodeOpen = true
                    },
                    onClose = { quickSearchOpen = false },
                )
            }

            if (foldersOpen) {
                CategoryFoldersOverlay(
                    apps = modeFilteredApps,
                    potato = isPotatoLike,
                    onOpenApp = { app ->
                        foldersOpen = false
                        if (!isPotatoLike) SoundHelper.playOpen()
                        actions.open(app)
                    },
                    onClose = { foldersOpen = false },
                )
            }

            if (utilityOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.22f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { utilityOpen = false },
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(260.dp)
                            .safeDrawingPadding()
                            .padding(12.dp)
                            .liquidGlass(cornerRadius = 22.dp, alpha = 0.18f, borderAlpha = 0.38f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Utilidades", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            IconButton(onClick = { utilityOpen = false }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Color.White)
                            }
                        }
                        Button(onClick = { utilityOpen = false; darkCodeOpen = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Abrir DarkCode IA")
                        }
                        Button(onClick = { utilityOpen = false; onOpenSettings() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Ajustes del Launcher")
                        }
                    }
                }
            }

            if (newsOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.22f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { newsOpen = false },
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(260.dp)
                            .safeDrawingPadding()
                            .padding(12.dp)
                            .liquidGlass(cornerRadius = 22.dp, alpha = 0.18f, borderAlpha = 0.38f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("DarkComunity Hub", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            IconButton(onClick = { newsOpen = false }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Color.White)
                            }
                        }
                        Text("Accesos rápidos de Dark.", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        Button(
                            onClick = {
                                val i = Intent

@Composable
private fun TopHeaderBar(
    activeMode: LauncherMode,
    potatoMode: Boolean,
    onCycleMode: () -> Unit,
    onOpenDarkCode: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val (modeIcon, modeLabel) = when (activeMode) {
        LauncherMode.NORMAL -> "⚡" to "Normal"
        LauncherMode.POTATO -> "🥔" to "Potato"
        LauncherMode.STUDY -> "📚" to "Estudio"
        LauncherMode.KIDS -> "🧸" to "Niños"
        LauncherMode.FOCUS -> "🔕" to "Enfoque"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 18.dp, alpha = 0.14f, borderAlpha = 0.35f)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text("Darks Launcher", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("Modo: $modeLabel", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable { onCycleMode() }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text("$modeIcon $modeLabel", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            if (activeMode != LauncherMode.KIDS) {
                IconButton(onClick = onOpenFolders, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = "Carpetas", tint = Color.White)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF7B61FF).copy(alpha = 0.35f))
                        .clickable { onOpenDarkCode() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Text("IA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Ajustes", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun IPadMultitaskStrip(
    apps: List<AppInfo>,
    potato: Boolean,
    onOpenApp: (AppInfo) -> Unit,
    onOpenDarkCode: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 20.dp, alpha = 0.14f, borderAlpha = 0.36f)
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Multitarea iPadOS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF7B61FF).copy(alpha = 0.35f))
                    .clickable { onOpenDarkCode() }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text("DarkCode IA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            apps.forEach { app ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable { onOpenApp(app) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppIcon(app = app, pinned = pinned.any { it.key == app.key }, actions = actions, iconSize = 24.dp, showLabel = false)
                    Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SearchBarBox(
    query: String,
    potato: Boolean,
    onQueryChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text("Buscar app...", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Limpiar", tint = Color.White)
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onDone() }, onDone = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color(0xFF8AB4F8),
            focusedContainerColor = Color.Black.copy(alpha = if (potato) 0.45f else 0.18f),
            unfocusedContainerColor = Color.Black.copy(alpha = if (potato) 0.40f else 0.14f),
            focusedBorderColor = Color.White.copy(alpha = 0.35f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AppGridTile(
    app: AppInfo,
    potato: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = if (potato) 0.08f else 0.12f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(app = app, pinned = pinned.any { it.key == app.key }, actions = actions, iconSize = 40.dp, showLabel = false)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        )
        Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onLongClick).padding(horizontal = 6.dp, vertical = 1.dp)) {
            Text("•••", color = Color.White.copy(alpha = 0.55f), fontSize = 9.sp)
        }
    }
}

@Composable
private fun IPadDockRow(
    pinned: List<AppInfo>,
    recent: List<AppInfo>,
    potato: Boolean,
    onOpenApp: (AppInfo) -> Unit,
    onLongClickApp: (AppInfo) -> Unit,
) {
    val extraRecents = recent.filterNot { r -> pinned.any { it.key == r.key } }.take(3)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 22.dp, alpha = 0.16f, borderAlpha = 0.38f)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pinned.forEach { app ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpenApp(app) }.padding(4.dp)) {
                AppIcon(app = app, pinned = pinned.any { it.key == app.key }, actions = actions, iconSize = 38.dp, showLabel = false)
                Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { onLongClickApp(app) })
            }
        }
        if (pinned.isNotEmpty() && extraRecents.isNotEmpty()) {
            Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color.White.copy(alpha = 0.25f)))
        }
        extraRecents.forEach { app ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpenApp(app) }.padding(4.dp)) {
                AppIcon(app = app, pinned = pinned.any { it.key == app.key }, actions = actions, iconSize = 38.dp, showLabel = false)
                Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { onLongClickApp(app) })
            }
        }
    }
}

@Composable
private fun QuickSuggestionsOverlay(
    apps: List<AppInfo>,
    recentKeys: List<String>,
    potato: Boolean,
    onOpenApp: (AppInfo) -> Unit,
    onOpenDarkCode: () -> Unit,
    onClose: () -> Unit,
) {
    var localQuery by remember { mutableStateOf("") }
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val recents = remember(recentKeys, byKey) { recentKeys.mapNotNull { byKey[it] }.take(8) }
    val list = remember(localQuery, apps, recents) {
        val q = localQuery.trim().lowercase()
        if (q.isEmpty()) recents.ifEmpty { apps.take(8) }
        else apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }.take(12)
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(14.dp).fillMaxWidth()
                .liquidGlass(cornerRadius = 22.dp, alpha = 0.18f, borderAlpha = 0.40f).padding(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Acceso rápido", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Color.White)
                }
            }
            OutlinedTextField(
                value = localQuery,
                onValueChange = { localQuery = it },
                singleLine = true,
                placeholder = { Text("Buscar al instante...", color = Color.White.copy(alpha = 0.65f)) },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Color(0xFF8AB4F8)),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF7B61FF).copy(alpha = 0.38f))
                    .clickable { onOpenDarkCode() }.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Abrir DarkCode IA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(if (localQuery.isBlank()) "Apps frecuentes y recomendadas" else "Resultados", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(list, key = { it.key }) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f))
                            .clickable { onOpenApp(app) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppIcon(app = app, pinned = pinned.any { it.key == app.key }, actions = actions, iconSize = 32.dp, showLabel = false)
                        Text(app.label, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryFoldersOverlay(
    apps: List<AppInfo>,
    potato: Boolean,
    onOpenApp: (AppInfo) -> Unit,
    onClose: () -> Unit,
) {
    val categorized = remember(apps) { classifyApps(apps) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    val activeEntries = if (selectedFolder == null) categorized.entries.toList() else categorized.entries.filter { it.key == selectedFolder }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center).safeDrawingPadding().padding(16.dp).fillMaxWidth()
                .liquidGlass(cornerRadius = 24.dp, alpha = 0.18f, borderAlpha = 0.40f).padding(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Carpetas", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Color.White)
                }
            }
            if (selectedFolder != null) {
                Box(
                    modifier = Modifier.padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.14f))
                        .clickable { selectedFolder = null }.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("← Todas las carpetas", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(activeEntries, key = { it.key }) { (folderName, folderApps) ->
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f)).padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { selectedFolder = if (selectedFolder == folderName) null else folderName },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFF8AB4F8))
                            Text("$folderName (${folderApps.size})", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val shown = if (selectedFolder == null) folderApps.take(8) else folderApps
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            shown.forEach { app ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp).clickable { onOpenApp(app) }) {
                                    AppIcon(app = app, pinned = pinned.any { it.key == app.key }, actions = actions, iconSize = 34.dp, showLabel = false)
                                    Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun classifyApps(apps: List<AppInfo>): Map<String, List<AppInfo>> {
    val games = mutableListOf<AppInfo>()
    val google = mutableListOf<AppInfo>()
    val utils = mutableListOf<AppInfo>()
    val social = mutableListOf<AppInfo>()
    val other = mutableListOf<AppInfo>()
    apps.forEach { app ->
        val p = app.packageName.lowercase()
        val n = app.label.lowercase()
        when {
            listOf("game", "juego", "roblox", "minecraft", "fortnite", "warzone", "gta").any { it in n || it in p } -> games.add(app)
            "com.google" in p || "google" in n || "youtube" in n -> google.add(app)
            listOf("clock", "reloj", "calc", "camera", "cámara", "file", "archivo", "setting", "ajuste", "termux").any { it in n || it in p } -> utils.add(app)
            listOf("whatsapp", "tiktok", "instagram", "discord", "spotify", "bandlab", "music", "música", "telegram").any { it in n || it in p } -> social.add(app)
            else -> other.add(app)
        }
    }
    return linkedMapOf("Juegos" to games, "Google" to google, "Utilidades" to utils, "Social & Música" to social, "Otras Apps" to other).filterValues { it.isNotEmpty() }
}

private fun filterAppsForMode(apps: List<AppInfo>, mode: LauncherMode): List<AppInfo> {
    val distractors = listOf("game", "juego", "roblox", "minecraft", "fortnite", "tiktok", "instagram", "youtube", "netflix", "twitch", "discord", "bandlab", "warzone", "gta")
    val kidsAllowed = listOf("camera", "cámara", "gallery", "galería", "photos", "fotos", "music", "música", "clock", "reloj", "calculator", "calculadora", "paint", "dibujo", "game", "juego")
    return when (mode) {
        LauncherMode.STUDY, LauncherMode.FOCUS -> apps.filterNot { app -> val n = app.label.lowercase(); distractors.any { it in n } }
        LauncherMode.KIDS -> apps.filter { app -> val n = app.label.lowercase(); kidsAllowed.any { it in n } }.ifEmpty { apps.take(8) }
        else -> apps
    }
}

private fun DrawScope.drawMagicCircleSubtle(size: Size) {
    val center = Offset(size.width * 0.5f, size.height * 0.42f)
    val radius = minOf(size.width, size.height) * 0.30f
    val strokeColor = Color(0xFF9EC5FF).copy(alpha = 0.22f)
    drawCircle(color = strokeColor, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
    drawCircle(color = strokeColor, radius = radius * 0.78f, center = center, style = Stroke(width = 1.5.dp.toPx()))
    for (i in 0 until 6) {
        val a1 = (i * 60.0) * PI / 180.0
        val a2 = ((i + 2) * 60.0) * PI / 180.0
        val p1 = Offset(center.x + (radius * 0.78f * cos(a1)).toFloat(), center.y + (radius * 0.78f * sin(a1)).toFloat())
        val p2 = Offset(center.x + (radius * 0.78f * cos(a2)).toFloat(), center.y + (radius * 0.78f * sin(a2)).toFloat())
        drawLine(color = strokeColor, start = p1, end = p2, strokeWidth = 1.5.dp.toPx())
    }
}
