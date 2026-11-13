package app.brainstorm.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brainstorm.R
import app.brainstorm.data.ThemeMode
import app.brainstorm.theme.Spacing
import app.brainstorm.ui.appViewModelExtras
import app.brainstorm.ui.common.DetailScaffold
import app.brainstorm.ui.common.LinkRow
import app.brainstorm.ui.common.LinkTarget
import app.brainstorm.ui.common.SectionHeader
import app.brainstorm.ui.common.SwitchRow
import app.brainstorm.ui.support.AboutSection
import app.brainstorm.ui.support.LanguageReportRow

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenLicences: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel =
        viewModel(factory = SettingsViewModel.Factory, extras = appViewModelExtras()),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    RestoreUndoSnackbar(
        undoable = state.restoreUndoable,
        snackbarHostState = snackbarHostState,
        onUndo = viewModel::undoRestoreDefaults,
        onKeep = viewModel::keepRestoredDefaults,
    )

    DetailScaffold(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { contentModifier ->
        Column(modifier = contentModifier.verticalScroll(rememberScrollState())) {
            SectionHeader(stringResource(R.string.settings_appearance))

            Row(modifier = Modifier.padding(horizontal = Spacing.base)) {
                for (mode in ThemeMode.entries) {
                    FilterChip(
                        selected = state.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(stringResource(mode.labelRes())) },
                        modifier = Modifier.padding(end = Spacing.tight),
                    )
                }
            }

            SwitchRow(
                title = stringResource(R.string.settings_material_you),
                subtitle = stringResource(R.string.settings_material_you_hint),
                checked = state.materialYou,
                onChange = viewModel::setMaterialYou,
            )

            SectionHeader(stringResource(R.string.settings_language))
            LanguageRow()
            LanguageReportRow()

            SectionHeader(stringResource(R.string.settings_data))
            LinkRow(
                title = stringResource(R.string.settings_restore),
                subtitle = stringResource(R.string.settings_restore_hint),
                target = LinkTarget.Here,
                onClick = viewModel::restoreDefaults,
            )

            AboutSection(onOpenSupport, onOpenLicences)

            // A source-set seam, not `if (BuildConfig.DEBUG)`: a release build compiles a no-op.
            DebugSettings()
        }
    }
}

@Composable
private fun LanguageRow() {
    // Read on every composition rather than held in state: `setAppLanguage` recreates the Activity,
    // so this composable is rebuilt from scratch and the fresh read is always correct.
    val current = currentAppLanguage()
    Row(modifier = Modifier.padding(horizontal = Spacing.base)) {
        FilterChip(
            selected = current == null,
            onClick = { setAppLanguage(null) },
            label = { Text(stringResource(R.string.settings_language_system)) },
            modifier = Modifier.padding(end = Spacing.tight),
        )
        for (language in AppLanguage.entries) {
            FilterChip(
                selected = current == language,
                onClick = { setAppLanguage(language) },
                label = { Text(stringResource(language.labelRes)) },
                modifier = Modifier.padding(end = Spacing.tight),
            )
        }
    }
}

/**
 * Keyed on the message as well, so the snackbar is shown again in the language the reset has just
 * switched to.
 */
@Composable
private fun RestoreUndoSnackbar(
    undoable: Boolean,
    snackbarHostState: SnackbarHostState,
    onUndo: () -> Unit,
    onKeep: () -> Unit,
) {
    val message = stringResource(R.string.settings_restored)
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(undoable, message, undo) {
        if (!undoable) return@LaunchedEffect
        val result =
            snackbarHostState.showSnackbar(
                message = message,
                actionLabel = undo,
                duration = SnackbarDuration.Long,
            )
        if (result == SnackbarResult.ActionPerformed) onUndo() else onKeep()
    }
}

private fun ThemeMode.labelRes(): Int =
    when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }
