package app.brainstorm

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The root: whichever Board the app opens on (`BoardRepository.boardToOpen`). */
@Serializable data object Board : NavKey

@Serializable data object Settings : NavKey

@Serializable data object Support : NavKey

@Serializable data object Licences : NavKey

@Serializable
data class LicenceText(
    val spdxId: String,
    val title: String,
) : NavKey
