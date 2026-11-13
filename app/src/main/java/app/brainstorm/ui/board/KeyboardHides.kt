package app.brainstorm.ui.board

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration

/** phase-1.md section 5, *seeing the keyboard go*; each hide carries [mark] as it was at the edge. */
internal fun <T> Flow<Boolean>.keyboardHides(
    window: Duration,
    mark: () -> T,
): Flow<T> =
    channelFlow {
        var wasVisible = false
        collectLatest { visible ->
            val hidden = wasVisible && !visible
            wasVisible = visible
            if (hidden) {
                val marked = mark()
                delay(window)
                send(marked)
            }
        }
    }
