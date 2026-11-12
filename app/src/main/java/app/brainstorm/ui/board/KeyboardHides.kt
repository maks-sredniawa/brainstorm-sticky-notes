package app.brainstorm.ui.board

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration

/** phase-1.md section 5, *seeing the keyboard go*. */
fun Flow<Boolean>.keyboardHides(window: Duration): Flow<Unit> =
    channelFlow {
        var wasVisible = false
        collectLatest { visible ->
            val hidden = wasVisible && !visible
            wasVisible = visible
            if (hidden) {
                delay(window)
                send(Unit)
            }
        }
    }
