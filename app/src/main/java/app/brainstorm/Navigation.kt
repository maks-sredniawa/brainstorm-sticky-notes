package app.brainstorm

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.brainstorm.ui.board.BoardScreen
import app.brainstorm.ui.settings.SettingsScreen
import app.brainstorm.ui.support.LicenceTextScreen
import app.brainstorm.ui.support.LicencesScreen
import app.brainstorm.ui.support.SupportScreen
import app.brainstorm.ui.support.TipSection

/**
 * What every back-stack entry is wrapped in — above all, **one `ViewModelStore` per entry**.
 *
 * Nav3 does not do this on its own. The ViewModel decorator ships in a separate artifact
 * (`lifecycle-viewmodel-navigation3`), which `navigation3-ui` does not depend on, so `NavDisplay`'s
 * default list cannot contain it. Without it every `viewModel()` resolves to the **Activity's**
 * store and outlives the screen that created it, so a screen opened a second time comes back with
 * the first visit's state.
 *
 * `rememberSaveableStateHolderNavEntryDecorator` is Nav3's own default, restated because passing a list
 * replaces the defaults rather than adding to them.
 *
 * Extracted from [MainNavigation] so a test can assert the scoping directly.
 */
@Composable
internal fun appEntryDecorators(): List<NavEntryDecorator<NavKey>> =
    listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
    )

/** The back stack is rooted at the [Board]; Back from there leaves the app. */
@Composable
fun MainNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Board)
    val activity = LocalActivity.current

    NavDisplay(
        backStack = backStack,
        modifier = modifier.imePadding(),
        entryDecorators = appEntryDecorators(),
        onBack = {
            if (backStack.size > 1) backStack.removeLastOrNull() else activity?.finish()
        },
        entryProvider =
            entryProvider {
                entry<Board> {
                    BoardScreen(
                        onOpenSettings = { backStack.add(Settings) },
                        onOpenSupport = { backStack.add(Support) },
                    )
                }
                entry<Settings> {
                    SettingsScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenLicences = { backStack.add(Licences) },
                        onOpenSupport = { backStack.add(Support) },
                    )
                }
                entry<Support> {
                    SupportScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenCredits = { backStack.add(Licences) },
                        tip = { TipSection() },
                    )
                }
                entry<Licences> {
                    LicencesScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenLicenceText = { spdxId, title -> backStack.add(LicenceText(spdxId, title)) },
                    )
                }
                entry<LicenceText> { key ->
                    LicenceTextScreen(
                        spdxId = key.spdxId,
                        title = key.title,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
            },
    )
}
