package com.dark.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dark.launcher.LauncherViewModel
import com.dark.launcher.data.deviceStats
import com.dark.launcher.ui.theme.LocalVisuals
import java.util.Locale

@Composable
fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(LocalVisuals.current.style.names.search) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Default.Clear, "Borrar") }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onSubmit() }),
    )
}

@Composable
fun UtilityPanel(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val names = LocalVisuals.current.style.names
    GlassSurface(modifier) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(names.panel, style = MaterialTheme.typography.titleLarge)
            header()
            DeviceMeters()
            Text(names.notes, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = viewModel.notes,
                onValueChange = viewModel::updateNotes,
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp),
                placeholder = { Text("Escribe algo…") },
            )
        }
    }
}

@Composable
private fun DeviceMeters() {
    val context = LocalContext.current.applicationContext
    val flow = remember(context) { deviceStats(context) }
    val stats by flow.collectAsStateWithLifecycle(initialValue = null)
    val names = LocalVisuals.current.style.names
    val current = stats ?: return

    fun gb(bytes: Long) = String.format(Locale.getDefault(), "%.1f", bytes / 1_073_741_824.0)

    Meter(
        label = "${names.ram}: ${gb(current.usedRamBytes)} / ${gb(current.totalRamBytes)} GB",
        fraction = current.usedRamBytes.toFloat() / current.totalRamBytes,
    )
    Meter(
        label = "${names.battery}: ${current.batteryPercent}%" + if (current.charging) " · cargando" else "",
        fraction = current.batteryPercent / 100f,
    )
}

@Composable
private fun Meter(label: String, fraction: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
