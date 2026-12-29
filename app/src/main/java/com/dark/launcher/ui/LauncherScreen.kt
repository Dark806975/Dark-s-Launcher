package com.dark.launcher.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.dark.launcher.LauncherViewModel
import com.dark.launcher.data.AppInfo
import com.dark.launcher.data.Prefs
import com.dark.launcher.ui.theme.LocalVisuals
import com.dark.launcher.ui.theme.drawWallpaper

private data class DockContent(val pinned: List<AppInfo>, val recents: List<AppInfo>)

@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    apps: List<AppInfo>,
    prefs: Prefs,
    actions: LauncherActions,
) {
    val visuals = LocalVisuals.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var newsOpen by remember { mutableStateOf(false) }

    val byKey = remember(apps) { apps.associateBy { it.key } }
    val dock = remember(byKey, prefs.pinned, prefs.recents) {
        val pinnedKeys = prefs.pinned.orEmpty()
        DockContent(
            pinned = pinnedKeys.mapNotNull { byKey[it] },
            recents = prefs.recents.filter { it !in pinnedKeys }.mapNotNull { byKey[it] },
        )
    }
    val pinnedKeys = remember(prefs.pinned) { prefs.pinned.orEmpty().toSet() }
    val query = viewModel.query.trim()
    val visible = remember(apps, query) {
        if (query.isEmpty()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }
    val openFirst = { visible.firstOrNull()?.let(actions.open) ?: Unit }

    BackHandler {
        when {
            newsOpen -> newsOpen = false
            viewModel.panelOpen -> viewModel.panelOpen = false
            viewModel.query.isNotEmpty() -> viewModel.query = ""
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rootSize = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val screenWidth = maxWidth

        Canvas(Modifier.fillMaxSize()) { drawWallpaper(visuals.style, size) }

        CompositionLocalProvider(
            LocalRootSize provides rootSize,
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        ) {
            if (landscape) {
                Row(
                    Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Header(
                            viewModel = viewModel,
                            showPanelButton = false,
                            onOpenNews = { newsOpen = true },
                        )
                        AppGrid(visible, apps.isEmpty(), pinnedKeys, actions, 96, Modifier.weight(1f))
                        FloatingDock(dock, pinnedKeys, actions, Modifier.align(Alignment.CenterHorizontally))
                    }
                    UtilityPanel(
                        viewModel = viewModel,
                        modifier = Modifier.width(min(320.dp, screenWidth * 0.36f)).fillMaxHeight(),
                        topSlot = {
                            SearchField(viewModel.query, { viewModel.query = it }, openFirst)
                        },
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(12.dp)
                        .pointerInput(newsOpen, viewModel.panelOpen) {
                            var total = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = {
                                    when {
                                        total < -120f -> {
                                            newsOpen = false
                                            viewModel.panelOpen = true
                                        }
                                        total > 120f -> {
                                            viewModel.panelOpen = false
                                            newsOpen = true
                                        }
                                    }
                                },
                            ) { _, amount -> total += amount }
                        }
                ) {
                    Header(
                        viewModel = viewModel,
                        showPanelButton = true,
                        onOpenNews = { newsOpen = true },
                    )
                    SearchField(viewModel.query, { viewModel.query = it }, openFirst)
                    AppGrid(visible, apps.isEmpty(), pinnedKeys, actions, 76, Modifier.weight(1f))
                    BottomDock(dock, pinnedKeys, actions)
                }

                if (viewModel.panelOpen) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { viewModel.panelOpen = false }
                    )
                }
                AnimatedVisibility(
                    visible = viewModel.panelOpen,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    enter = slideInHorizontally { it },
                    exit = slideOutHorizontally { it },
                ) {
                    UtilityPanel(
                        viewModel = viewModel,
                        modifier = Modifier
                            .safeDrawingPadding()
                            .imePadding()
                            .padding(12.dp)
                            .width(min(340.dp, screenWidth * 0.85f))
                            .fillMaxHeight(),
                    )
                }

                if (newsOpen) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { newsOpen = false }
                    )
                }
                AnimatedVisibility(
                    visible = newsOpen,
                    modifier = Modifier.align(Alignment.CenterStart),
                    enter = slideInHorizontally { -it },
                    exit = slideOutHorizontally { -it },
                ) {
                    NewsFeedPanel(
                        onClose = { newsOpen = false },
                        modifier = Modifier
                            .safeDrawingPadding()
                            .padding(12.dp)
                            .width(min(360.dp, screenWidth * 0.90f))
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .liquidGlass(cornerRadius = 18.dp, alpha = 0.20f, borderAlpha = 0.22f)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                text = "Buscar apps...",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 14.sp,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(Color(0xFF7B61FF)),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onDone() }, onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Header(
    viewModel: LauncherViewModel,
    showPanelButton: Boolean,
    onOpenNews: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(LocalVisuals.current.style.names.apps, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onOpenNews) {
            Icon(Icons.Default.Info, "Noticias y redes")
        }
        if (showPanelButton) {
            IconButton(onClick = { viewModel.panelOpen = true }) {
                Icon(Icons.Default.Menu, "Utilidades")
            }
        }
        IconButton(onClick = { viewModel.settingsOpen = true }) {
            Icon(Icons.Default.Settings, "Ajustes")
        }
    }
}

@Composable
private fun AppGrid(
    apps: List<AppInfo>,
    loading: Boolean,
    pinnedKeys: Set<String>,
    actions: LauncherActions,
    cellDp: Int,
    modifier: Modifier,
) {
    if (loading) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(cellDp.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(apps, key = { it.key }, contentType = { "app" }) { app ->
            AppIcon(app, app.key in pinnedKeys, actions)
        }
    }
}

@Composable
private fun BottomDock(dock: DockContent, pinnedKeys: Set<String>, actions: LauncherActions) {
    GlassSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (dock.recents.isNotEmpty()) {
                Text(LocalVisuals.current.style.names.recents, style = MaterialTheme.typography.labelMedium)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    dock.recents.forEach {
                        AppIcon(it, it.key in pinnedKeys, actions, iconSize = 32.dp, showLabel = false)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                dock.pinned.forEach {
                    AppIcon(it, true, actions, iconSize = 48.dp, showLabel = false)
                }
            }
            if (dock.pinned.isEmpty()) Text("Mantén pulsada una app para fijarla")
        }
    }
}

@Composable
private fun FloatingDock(
    dock: DockContent,
    pinnedKeys: Set<String>,
    actions: LauncherActions,
    modifier: Modifier,
) {
    GlassSurface(modifier) {
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dock.pinned.forEach { AppIcon(it, true, actions, iconSize = 46.dp, showLabel = false) }
            if (dock.pinned.isEmpty()) Text("Mantén pulsada una app para fijarla")
            if (dock.recents.isNotEmpty()) {
                VerticalDivider(Modifier.height(36.dp).padding(horizontal = 8.dp))
                dock.recents.take(4).forEach {
                    AppIcon(it, it.key in pinnedKeys, actions, iconSize = 38.dp, showLabel = false)
                }
            }
        }
    }
}
