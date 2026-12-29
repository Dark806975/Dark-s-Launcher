package com.dark.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dark.launcher.ui.theme.LauncherStyle

@Composable
fun SettingsDialog(
    liquidGlass: Boolean,
    style: LauncherStyle,
    onLiquidGlass: (Boolean) -> Unit,
    onStyle: (LauncherStyle) -> Unit,
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes de Darks Launcher") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(value = liquidGlass, role = Role.Switch, onValueChange = onLiquidGlass),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Liquid Glass", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (liquidGlass) "Translúcido y con desenfoque" else "Sólido: ahorra batería",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(checked = liquidGlass, onCheckedChange = null)
                }
                HorizontalDivider()
                Text("Estilo", style = MaterialTheme.typography.titleMedium)
                LauncherStyle.entries.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = option == style, role = Role.RadioButton) { onStyle(option) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == style, onClick = null)
                        Text(option.title, Modifier.padding(start = 12.dp))
                    }
                }
                HorizontalDivider()
                OutlinedButton(onClick = onSetDefault, modifier = Modifier.fillMaxWidth()) {
                    Text("Usar como launcher predeterminado")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } },
    )
}
