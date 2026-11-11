package app.brainstorm.ui.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.brainstorm.data.AppPreferences
import app.brainstorm.data.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val preferences by lazy {
        AppPreferences(PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("app.preferences_pb") })
    }

    @Volatile private var language: AppLanguage? = AppLanguage.POLISH
    private val appliedLanguages = Channel<AppLanguage?>(Channel.UNLIMITED)

    private val viewModel by lazy {
        SettingsViewModel(
            preferences,
            applyTheme = {},
            readLanguage = { language },
            applyLanguage = {
                language = it
                appliedLanguages.trySend(it)
            },
        )
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        scope.cancel()
    }

    private suspend fun nextAppliedLanguage(): AppLanguage? = withTimeout(5_000) { appliedLanguages.receive() }

    @Test
    fun `restoring twice and undoing once brings back the settings from before the first restore`() =
        runBlocking {
            preferences.setThemeMode(ThemeMode.DARK)
            preferences.setMaterialYou(true)

            viewModel.restoreDefaults()
            assertNull(nextAppliedLanguage())
            viewModel.restoreDefaults()
            assertNull(nextAppliedLanguage())
            viewModel.undoRestoreDefaults()

            assertEquals(AppLanguage.POLISH, nextAppliedLanguage())
            assertEquals(ThemeMode.DARK, preferences.themeModeNow())
            assertTrue(preferences.materialYou.first())
        }
}
