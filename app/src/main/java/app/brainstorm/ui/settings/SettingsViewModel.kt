package app.brainstorm.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brainstorm.MainApplication
import app.brainstorm.data.AppPreferences
import app.brainstorm.data.SettingsSnapshot
import app.brainstorm.data.ThemeMode
import app.brainstorm.theme.applyThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val materialYou: Boolean = false,
    val restoreUndoable: Boolean = false,
)

/** What *Restore to default* replaced, held until its snackbar is answered (ADR-0010). */
private class ReplacedSettings(
    val settings: SettingsSnapshot,
    val language: AppLanguage?,
)

class SettingsViewModel(
    private val preferences: AppPreferences,
    private val applyTheme: (ThemeMode) -> Unit = ::applyThemeMode,
    private val readLanguage: () -> AppLanguage? = ::currentAppLanguage,
    private val applyLanguage: (AppLanguage?) -> Unit = ::setAppLanguage,
) : ViewModel() {
    // In the ViewModel rather than the composition: restoring the language recreates the Activity,
    // and the ViewModel is what survives that.
    private val replaced = MutableStateFlow<ReplacedSettings?>(null)

    val state: StateFlow<SettingsUiState> =
        combine(preferences.themeMode, preferences.materialYou, replaced) { theme, materialYou, undo ->
            SettingsUiState(theme, materialYou, restoreUndoable = undo != null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /** Preference and window both: see `theme/NightMode.kt`. */
    fun setThemeMode(mode: ThemeMode) {
        applyTheme(mode)
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setMaterialYou(enabled: Boolean) {
        viewModelScope.launch { preferences.setMaterialYou(enabled) }
    }

    /**
     * The old values are read before anything is reset, because the store's reset removes keys
     * without reading them and the language reset recreates the Activity. Language last for that
     * reason. A second restore while the first's undo is pending keeps the first snapshot: the
     * second one would be of the defaults.
     */
    fun restoreDefaults() {
        viewModelScope.launch {
            val settings = preferences.settingsSnapshot()
            replaced.compareAndSet(null, ReplacedSettings(settings, readLanguage()))
            preferences.restoreDefaults()
            applyTheme(preferences.themeModeNow())
            applyLanguage(null)
        }
    }

    fun undoRestoreDefaults() {
        val previous = replaced.value ?: return
        replaced.value = null
        viewModelScope.launch {
            preferences.restoreSettings(previous.settings)
            applyTheme(preferences.themeModeNow())
            applyLanguage(previous.language)
        }
    }

    fun keepRestoredDefaults() {
        replaced.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app = this[APPLICATION_KEY] as MainApplication
                    // Preferences, not the container: forcing the container would open Room.
                    SettingsViewModel(app.preferences)
                }
            }
    }
}
