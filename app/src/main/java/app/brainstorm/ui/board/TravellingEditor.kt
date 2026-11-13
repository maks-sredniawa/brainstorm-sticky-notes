package app.brainstorm.ui.board

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import app.brainstorm.data.NoteWrite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** phase-1.md section 4, *the travelling editor*. */
class TravellingEditor(
    private val write: (NoteWrite) -> Unit,
) {
    val field = TextFieldState()

    private val chain = MutableStateFlow(ChainState())
    val state: StateFlow<ChainState> = chain.asStateFlow()

    fun saveTyped() = step(ChainEvent.TextChanged(field.text.toString()))

    fun carry(event: ChainEvent) {
        saveTyped()
        step(event)
    }

    fun closeUndoWindow() {
        chain.value.pendingUndo?.let { carry(ChainEvent.UndoWindowClosed(it)) }
    }

    private fun step(event: ChainEvent) {
        val before = chain.value.editing?.id
        val step = chain.value.reduce(event)
        chain.value = step.state
        step.writes.forEach(write)
        val editing = step.state.editing
        if (editing?.id != before) {
            field.setTextAndPlaceCursorAtEnd(editing?.text.orEmpty())
        }
    }
}
