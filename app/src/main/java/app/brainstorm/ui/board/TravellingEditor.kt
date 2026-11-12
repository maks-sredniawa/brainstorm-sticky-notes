package app.brainstorm.ui.board

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import app.brainstorm.data.NoteWrite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * One text field for the whole Board, moved from Note to Note as the [ChainState] says (phase-1.md
 * section 1, verdict 1). Every event first saves what the field holds, so an Enter that arrives
 * before its last keystroke was reported neither loses that keystroke nor finds the Note empty.
 */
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
