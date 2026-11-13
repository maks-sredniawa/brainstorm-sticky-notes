package app.brainstorm.ui.board

import app.brainstorm.data.Note
import app.brainstorm.data.NoteWrite
import app.brainstorm.data.isEmptyNoteText
import java.util.UUID

data class EditedNote(
    val id: String,
    val boardId: String,
    val position: BoardPoint,
    val text: String,
    val isNew: Boolean,
    val written: Boolean,
    val textBefore: String = text,
)

data class Chain(
    val start: BoardPoint,
    val rowSlots: Int,
    val slot: Slot,
)

data class ChainStep(
    val state: ChainState,
    val writes: List<NoteWrite>,
)

sealed interface ChainEvent {
    data class TapOnBoard(
        val boardId: String,
        val point: BoardPoint,
        val visibleRight: Float,
        val newNoteId: String = newNoteId(),
    ) : ChainEvent

    data class Plus(
        val boardId: String,
        val centre: BoardPoint,
        val occupied: List<BoardRect>,
        val visibleRight: Float,
        val newNoteId: String = newNoteId(),
    ) : ChainEvent

    data class TapOnNote(
        val note: Note,
    ) : ChainEvent

    data class TextChanged(
        val text: String,
    ) : ChainEvent

    data class Enter(
        val occupied: List<BoardRect>,
        val visibleRight: Float,
        val newNoteId: String = newNoteId(),
    ) : ChainEvent

    data object Back : ChainEvent

    data class KeyboardHidden(
        val whileEditing: String?,
    ) : ChainEvent

    data object Delete : ChainEvent

    data class Undo(
        val noteId: String,
    ) : ChainEvent

    data class UndoWindowClosed(
        val noteId: String,
    ) : ChainEvent
}

private fun newNoteId() = UUID.randomUUID().toString()

data class ChainState(
    val editing: EditedNote? = null,
    val chain: Chain? = null,
    val pendingUndo: String? = null,
) {
    fun reduce(event: ChainEvent): ChainStep =
        when (event) {
            is ChainEvent.TapOnBoard ->
                leave().startChain(event.boardId, event.point, event.visibleRight, event.newNoteId)

            is ChainEvent.Plus ->
                if (editing != null) {
                    unchanged()
                } else {
                    val start = nearestFreeSlot(event.occupied, event.centre).topLeft()
                    unchanged().startChain(event.boardId, start, event.visibleRight, event.newNoteId)
                }

            is ChainEvent.TapOnNote ->
                if (event.note.id == editing?.id) unchanged() else leave().edit(event.note)

            is ChainEvent.TextChanged -> changeText(event.text)

            is ChainEvent.Enter -> enter(event)

            ChainEvent.Back -> leave()

            is ChainEvent.KeyboardHidden ->
                if (event.whileEditing == editing?.id) leave() else unchanged()

            ChainEvent.Delete -> delete()

            is ChainEvent.Undo ->
                if (event.noteId == pendingUndo) {
                    ChainStep(copy(pendingUndo = null), listOf(NoteWrite.Restore(event.noteId)))
                } else {
                    unchanged()
                }

            is ChainEvent.UndoWindowClosed ->
                if (event.noteId == pendingUndo) {
                    ChainStep(copy(pendingUndo = null), listOf(NoteWrite.HardDelete(event.noteId)))
                } else {
                    unchanged()
                }
        }

    private fun unchanged() = ChainStep(this, emptyList())

    private fun changeText(text: String): ChainStep {
        val note = editing ?: return unchanged()
        if (text == note.text) return unchanged()
        val save = note.written || !text.isEmptyNoteText()
        val changed = note.copy(text = text, written = save)
        return ChainStep(copy(editing = changed), listOfNotNull(changed.saveOf(text).takeIf { save }))
    }

    private fun enter(event: ChainEvent.Enter): ChainStep {
        val note = editing ?: return unchanged()
        if (note.text.isEmptyNoteText()) return unchanged()
        val current = chain ?: Chain(note.position, rowSlots(note.position, event.visibleRight), Slot(0, 0))
        val next = nextChainSlot(event.occupied, current.start, current.rowSlots, current.slot)
        val opened = blankNote(event.newNoteId, note.boardId, next.topLeft(current.start))
        return ChainStep(copy(editing = opened, chain = current.copy(slot = next)), emptyList())
    }

    private fun leave(): ChainStep {
        val note = editing ?: return unchanged()
        val left = copy(editing = null, chain = null)
        return when {
            !note.text.isEmptyNoteText() -> ChainStep(left, emptyList())

            note.isNew -> ChainStep(left, listOfNotNull(NoteWrite.HardDelete(note.id).takeIf { note.written }))

            else -> left.softDelete(note.id, listOf(note.saveOf(note.textBefore)))
        }
    }

    private fun delete(): ChainStep {
        val note = editing ?: return unchanged()
        if (note.text.isEmptyNoteText()) return leave()
        return copy(editing = null, chain = null).softDelete(note.id)
    }

    private fun softDelete(
        id: String,
        before: List<NoteWrite> = emptyList(),
    ): ChainStep {
        val closed = listOfNotNull(pendingUndo?.let(NoteWrite::HardDelete))
        return ChainStep(copy(pendingUndo = id), closed + before + NoteWrite.SoftDelete(id))
    }
}

private fun EditedNote.saveOf(text: String) = NoteWrite.Save(id, boardId, position.x, position.y, text)

private fun blankNote(
    id: String,
    boardId: String,
    position: BoardPoint,
) = EditedNote(id, boardId, position, text = "", isNew = true, written = false)

private fun ChainStep.startChain(
    boardId: String,
    start: BoardPoint,
    visibleRight: Float,
    newNoteId: String,
): ChainStep {
    val chain = Chain(start, rowSlots(start, visibleRight), Slot(0, 0))
    return copy(state = state.copy(editing = blankNote(newNoteId, boardId, start), chain = chain))
}

private fun ChainStep.edit(note: Note): ChainStep {
    val position = BoardPoint(note.x, note.y)
    val edited = EditedNote(note.id, note.boardId, position, note.text, isNew = false, written = true)
    return copy(state = state.copy(editing = edited, chain = null))
}
