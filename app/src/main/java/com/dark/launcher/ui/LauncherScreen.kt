package com.dark.launcher.ui

import android.content.Context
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewAgenda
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
import com.dark.launcher.LauncherMode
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

data class LauncherActions(
    val open: (AppInfo) -> Unit,
    val openInfo: (AppInfo) -> Unit,
    val togglePin: (AppInfo) -> Unit,
    val setStyle: (LauncherStyle) -> Unit,
)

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

    val isPotatoLike = viewModel.potatoMode || viewModel.activeMode == LauncherMode.POTATO
    val hideMultitask = isPotatoLike || viewModel.activeMode == LauncherMode.FOCUS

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

    val modeFilteredApps = remember(apps, viewModel.activeMode) {
        filterAppsForMode(apps, viewModel.activeMode)
    }

    val pinnedApps = remember(modeFilteredApps, prefs.pinned) {
        val order = prefs.pinned.orEmpty()
        val byKey = modeFilteredApps.associateBy { it.key }
        val result = mutableListOf<AppInfo>()
        order.forEach { k -> byKey[k]?.let { result.add(it) } }
        if (result.isEmpty()) {
            modeFilteredApps.take(4).forEach { result.add(it) }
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
                .pointerInput(anyOverlayOpen, viewModel.activeMode) {
                    if (anyOverlayOpen) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { hDragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> hDragAccum += dragAmount },
                        onDragEnd = {
                            if (viewModel.activeMode == LauncherMode.KIDS) {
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
                .pointerInput(anyOverlayOpen, viewModel.activeMode) {
                    if (anyOverlayOpen) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { vDragAccum = 0f },
                        onVerticalDrag = { _, dragAmount -> vDragAccum += dragAmount },
                        onDragEnd = {
                            if (viewModel.activeMode == LauncherMode.KIDS) {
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
                    activeMode = viewModel.activeMode,
                    potatoMode = isPotatoLike,
                    onCycleMode = {
                        val modes = LauncherMode.entries
                        val next = modes[(modes.indexOf(viewModel.activeMode) + 1) % modes.size]
                        viewModel.activeMode = next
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
                SideUtilityOverlay(
                    potato = isPotatoLike,
                    onOpenDarkCode = {
                        utilityOpen = false
                        darkCodeOpen = true
                    },
                    onOpenSettings = {
                        utilityOpen = false
                        onOpenSettings()
                    },
                    onClose = { utilityOpen = false },
                )
            }

            if (newsOpen) {
                SideHubOverlay(
                    context = context,
                    potato = isPotatoLike,
                    onClose = { newsOpen = false },
                )
            }

            if (darkCodeOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (isPotatoLike) 0.55f else 0.25f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { darkCodeOpen = false },
                ) {
                    DarkCodePanel(
                        onClose = { darkCodeOpen = false },
                        modifier = Modifier
                            .safeDrawingPadding()
                            .imePadding()
                            .padding(12.dp)
                            .fillMaxSize(),
                    )
                }
            }

            val selectedApp = menuFor
            if (selectedApp != null) {
                AppContextMenuDialog(
                    app = selectedApp,
                    isPinned = prefs.pinned.orEmpty().contains(selectedApp.key),
                    potato = isPotatoLike,
                    onDismiss = { menuFor = null },
                    onOpen = {
                        menuFor = null
                        actions.open(selectedApp)
                    },
                    onTogglePin = {
                        menuFor = null
                        actions.togglePin(selectedApp)
                    },
                    onAppInfo = {
                        menuFor = null
                        actions.openInfo(selectedApp)
                    },
                )
            }
        }
    }
}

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
            .liquidGlass(cornerRadius = 18.dp, alpha = 0.14f, borderAlpha = 0.35f, potato = potatoMode)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "Darks Launcher",
      EOF
