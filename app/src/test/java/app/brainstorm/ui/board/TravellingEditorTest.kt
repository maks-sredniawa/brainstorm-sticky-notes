package app.brainstorm.ui.board

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import app.brainstorm.data.Note
import app.brainstorm.data.NoteWrite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TravellingEditorTest {
    private val board = "board"
    private val tap = BoardPoint(40f, 60f)
    private val writes = mutableListOf<NoteWrite>()
    private val editor = TravellingEditor { writes += it }

    private fun startChain() = editor.carry(ChainEvent.TapOnBoard(board, tap, visibleRight = 10_000f, newNoteId = "n1"))

    private fun editing() = editor.state.value.editing

    private fun type(text: String) = editor.field.setTextAndPlaceCursorAtEnd(text)

    private fun enter(newNoteId: String = "n2") =
        editor.carry(ChainEvent.Enter(occupied = emptyList(), visibleRight = 10_000f, newNoteId = newNoteId))

    @Test
    fun `Enter saves what was typed even before the keystroke was reported, then clears the field for the next Note`() {
        startChain()
        type("Idea")

        enter()

        assertEquals(listOf(NoteWrite.Save("n1", board, tap.x, tap.y, "Idea")), writes)
        assertEquals("n2", editing()?.id)
        assertEquals("", editor.field.text.toString())
    }

    @Test
    fun `Enter on an empty field does nothing`() {
        startChain()

        enter()

        assertEquals("n1", editing()?.id)
        assertEquals(emptyList<NoteWrite>(), writes)
    }

    @Test
    fun `every keystroke reported is saved in the order it was typed, and the drop comes after them`() {
        startChain()
        type("I")
        editor.saveTyped()
        type("Id")
        editor.saveTyped()
        type("")

        editor.carry(ChainEvent.KeyboardHidden(whileEditing = "n1"))

        assertEquals(
            listOf(
                NoteWrite.Save("n1", board, tap.x, tap.y, "I"),
                NoteWrite.Save("n1", board, tap.x, tap.y, "Id"),
                NoteWrite.Save("n1", board, tap.x, tap.y, ""),
                NoteWrite.HardDelete("n1"),
            ),
            writes,
        )
        assertNull(editing())
    }

    @Test
    fun `a keystroke reported twice is saved once`() {
        startChain()
        type("Idea")

        editor.saveTyped()
        editor.saveTyped()

        assertEquals(1, writes.size)
    }

    @Test
    fun `a tap elsewhere keeps the typed Note and moves the field to a blank one at the tap`() {
        startChain()
        type("Idea")
        val elsewhere = BoardPoint(500f, 500f)

        editor.carry(ChainEvent.TapOnBoard(board, elsewhere, visibleRight = 10_000f, newNoteId = "n3"))

        assertEquals(elsewhere, editing()?.position)
        assertEquals("", editor.field.text.toString())
        assertEquals(listOf(NoteWrite.Save("n1", board, tap.x, tap.y, "Idea")), writes)
    }

    @Test
    fun `closing the undo window hard-deletes the Note waiting for Undo, once`() {
        editor.carry(
            ChainEvent.TapOnNote(Note(id = "old", boardId = board, text = "Idea", x = 0f, y = 0f, stackOrder = 1)),
        )
        editor.carry(ChainEvent.Delete)
        writes.clear()

        editor.closeUndoWindow()
        editor.closeUndoWindow()

        assertEquals(listOf(NoteWrite.HardDelete("old")), writes)
        assertNull(editor.state.value.pendingUndo)
    }

    @Test
    fun `closing the undo window with nothing waiting writes nothing`() {
        startChain()
        type("Idea")

        editor.closeUndoWindow()

        assertEquals(emptyList<NoteWrite>(), writes)
        assertEquals("n1", editing()?.id)
    }
}
