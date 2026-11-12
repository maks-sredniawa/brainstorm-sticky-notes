package app.brainstorm.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** phase-1.md section 6, *one writer*. */
class NoteWriter(
    scope: CoroutineScope,
    carryOut: suspend (NoteWrite) -> Unit,
) {
    private val queue = Channel<NoteWrite>(Channel.UNLIMITED)

    init {
        scope.launch { for (write in queue) carryOut(write) }
    }

    fun send(write: NoteWrite) {
        queue.trySend(write)
    }
}
