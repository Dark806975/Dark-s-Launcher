package com.dark.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dark.launcher.data.AppInfo

class LauncherActions(
    val open: (AppInfo) -> Unit,
    val info: (AppInfo) -> Unit,
    val openAdjacent: (AppInfo) -> Unit,
    val togglePinned: (AppInfo) -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(
    app: AppInfo,
    pinned: Boolean,
    actions: LauncherActions,
    modifier: Modifier = Modifier,
    iconSize: Dp = 52.dp,
    showLabel: Boolean = true,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var guideOpen by remember { mutableStateOf(false) }

    Box(modifier) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    onClick = { actions.open(app) },
                    onLongClick = { menuOpen = true },
                )
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(app.icon, contentDescription = app.label, modifier = Modifier.size(iconSize))
            if (showLabel) {
                Spacer(Modifier.height(4.dp))
                Text(
                    app.label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (menuOpen) {
            DropdownMenu(expanded = true, onDismissRequest = { menuOpen = false }) {
                @Composable
                fun Item(text: String, onClick: () -> Unit) {
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            menuOpen = false
                            onClick()
                        },
                    )
                }
                Item("Abrir") { actions.open(app) }
                Item("Información de la app") { actions.info(app) }
                Item("Pantalla dividida") { guideOpen = true }
                Item(if (pinned) "Quitar del Dock" else "Fijar en el Dock") { actions.togglePinned(app) }
            }
        }
    }

    if (guideOpen) {
        AlertDialog(
            onDismissRequest = { guideOpen = false },
            title = { Text("Pantalla dividida") },
            text = {
                Text(
                    "1. Abre ${app.label}.\n" +
                        "2. Abre la vista de Recientes.\n" +
                        "3. Toca el icono sobre la tarjeta de la app.\n" +
                        "4. Elige «Pantalla dividida» y la segunda app.\n\n" +
                        "Los nombres cambian un poco según la marca del equipo."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    guideOpen = false
                    actions.openAdjacent(app)
                }) { Text("Abrir en multiventana") }
            },
            dismissButton = { TextButton(onClick = { guideOpen = false }) { Text("Cerrar") } },
        )
    }
}
