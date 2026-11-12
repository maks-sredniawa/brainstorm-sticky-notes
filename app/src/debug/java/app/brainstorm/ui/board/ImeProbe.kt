package app.brainstorm.ui.board

import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationSource
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity

private const val TAG = "ImeProbe"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImeProbe(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val source = WindowInsets.imeAnimationSource
    val target = WindowInsets.imeAnimationTarget
    val visible = WindowInsets.isImeVisible

    LaunchedEffect(Unit) {
        val keyboard = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        Log.d(TAG, "start api=${Build.VERSION.SDK_INT} keyboard=$keyboard")
    }
    LaunchedEffect(visible) { Log.d(TAG, "visible=$visible") }
    LaunchedEffect(ime, density) {
        snapshotFlow { ime.getBottom(density) }.collect { Log.d(TAG, "ime.bottom=$it") }
    }
    LaunchedEffect(source, target, density) {
        snapshotFlow { source.getBottom(density) to target.getBottom(density) }
            .collect { (from, to) -> Log.d(TAG, "animation source=$from target=$to") }
    }
    Spacer(modifier.onSizeChanged { Log.d(TAG, "box=${it.width}x${it.height}") })
}
