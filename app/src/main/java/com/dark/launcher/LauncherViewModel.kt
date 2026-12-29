package com.dark.launcher

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dark.launcher.data.AppInfo
import com.dark.launcher.data.AppRepository
import com.dark.launcher.data.Prefs
import com.dark.launcher.data.SettingsStore
import com.dark.launcher.ui.theme.LauncherStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val store = SettingsStore(application)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    val prefs: StateFlow<Prefs?> = store.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var query by mutableStateOf("")
    var panelOpen by mutableStateOf(false)
    var potatoMode by mutableStateOf(false)
    var settingsOpen by mutableStateOf(false)
    var powerSave by mutableStateOf(false)
    var notes by mutableStateOf("")
        private set

    private var reloadJob: Job? = null
    private var notesJob: Job? = null
    private val stopObserving = repository.observeChanges { reload() }

    init {
        viewModelScope.launch { notes = store.prefs.first().notes }
        reload()
    }

    private fun reload() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            val loaded = repository.loadApps()
            _apps.value = loaded
            if (store.prefs.first().pinned == null) store.setPinned(repository.defaultPinned(loaded))
        }
    }

    fun updateNotes(text: String) {
        notes = text
        notesJob?.cancel()
        // Espera a que dejes de escribir antes de guardar en disco.
        notesJob = viewModelScope.launch {
            delay(400)
            store.setNotes(text)
        }
    }

    fun flushNotes() {
        if (notesJob?.isActive == true) {
            notesJob?.cancel()
            val text = notes
            viewModelScope.launch { store.setNotes(text) }
        }
    }

    fun setLiquidGlass(enabled: Boolean) {
        viewModelScope.launch { store.setLiquidGlass(enabled) }
    }

    fun setStyle(style: LauncherStyle) {
        viewModelScope.launch { store.setStyle(style.name) }
    }

    fun togglePinned(app: AppInfo) {
        viewModelScope.launch { store.togglePinned(app.key) }
    }

    fun addRecent(app: AppInfo) {
        viewModelScope.launch { store.addRecent(app.key) }
    }

    /** Al pulsar Inicio estando ya en el launcher. */
    fun resetUi() {
        query = ""
        panelOpen = false
        settingsOpen = false
    }

    override fun onCleared() {
        stopObserving()
    }
}
