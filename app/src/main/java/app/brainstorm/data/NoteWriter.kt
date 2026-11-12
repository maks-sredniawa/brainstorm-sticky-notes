package app.brainstorm.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * The one writer of Notes (phase-1.md section 6): a save can never land after the deletion that
 * followed it. In the application's scope, so writes queued as a screen goes are still carried out.
 */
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
