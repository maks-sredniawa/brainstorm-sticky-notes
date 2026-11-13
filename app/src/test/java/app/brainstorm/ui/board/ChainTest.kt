package app.brainstorm.ui.board

import app.brainstorm.data.Note
import app.brainstorm.data.NoteWrite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChainTest {
    private val board = "board"
    private val wide = 10_000f
    private val tap = BoardPoint(40f, 60f)
    private val existing = Note(id = "old", boardId = board, text = "Idea", x = 400f, y = 300f, stackOrder = 3)

    private fun typing(vararg texts: String): ChainStep {
        var step = ChainState().reduce(ChainEvent.TapOnBoard(board, tap, visibleRight = wide, newNoteId = "n1"))
        for (text in texts) step = step.state.reduce(ChainEvent.TextChanged(text))
        return step
    }

    private fun editingExisting(vararg texts: String): ChainStep {
        var step = ChainState().reduce(ChainEvent.TapOnNote(existing))
        for (text in texts) step = step.state.reduce(ChainEvent.TextChanged(text))
        return step
    }

    private fun ChainStep.then(event: ChainEvent) = state.reduce(event)

    private fun enter(newNoteId: String = "n2") =
        ChainEvent.Enter(occupied = emptyList(), visibleRight = wide, newNoteId = newNoteId)

    @Test
    fun `a tap on empty Board starts a Chain at the tap point with a blank Note and writes nothing`() {
        val step = typing()

        assertEquals(EditedNote("n1", board, tap, text = "", isNew = true, written = false), step.state.editing)
        assertEquals(Chain(start = tap, rowSlots = rowSlots(tap, wide), slot = Slot(0, 0)), step.state.chain)
        assertEquals(emptyList<NoteWrite>(), step.writes)
    }

    @Test
    fun `the first text of a new Note writes its row, and every later keystroke saves it`() {
        val first = typing("I")
        val second = first.then(ChainEvent.TextChanged("Id"))

        assertEquals(listOf(NoteWrite.Save("n1", board, tap.x, tap.y, "I")), first.writes)
        assertEquals(listOf(NoteWrite.Save("n1", board, tap.x, tap.y, "Id")), second.writes)
    }

    @Test
    fun `a new Note that has only whitespace never reaches the database`() {
        val step = typing(" ", " \t", " \t ")

        assertEquals(emptyList<NoteWrite>(), step.writes)
        assertEquals(false, step.state.editing?.written)
    }

    @Test
    fun `the keystroke that empties a written Note is saved like any other`() {
        val step = typing("I", "")

        assertEquals(listOf(NoteWrite.Save("n1", board, tap.x, tap.y, "")), step.writes)
    }

    @Test
    fun `Enter on text leaves the Note and opens a blank one in the next Slot`() {
        val step = typing("Idea").then(enter())

        assertEquals(
            EditedNote("n2", board, Slot(1, 0).topLeft(tap), text = "", isNew = true, written = false),
            step.state.editing,
        )
        assertEquals(Slot(1, 0), step.state.chain?.slot)
        assertEquals(emptyList<NoteWrite>(), step.writes)
    }

    @Test
    fun `Enter steps over what is occupied`() {
        val inTheWay = Slot(1, 0).rect(tap)
        val step =
            typing("Idea").then(ChainEvent.Enter(occupied = listOf(inTheWay), visibleRight = wide, newNoteId = "n2"))

        assertEquals(Slot(2, 0).topLeft(tap), step.state.editing?.position)
    }

    @Test
    fun `the row length is fixed when the Chain starts`() {
        val narrow = tap.x + 2 * SLOT_WIDTH
        val start = ChainState().reduce(ChainEvent.TapOnBoard(board, tap, visibleRight = narrow, newNoteId = "n1"))
        val second = start.then(ChainEvent.TextChanged("a")).then(enter("n2"))
        val third = second.then(ChainEvent.TextChanged("b")).then(enter("n3"))

        assertEquals(Slot(0, 1), third.state.chain?.slot)
    }

    @Test
    fun `Enter on an empty new Note does nothing`() {
        val blank = typing()
        val whitespace = typing("\t  ")

        assertEquals(ChainStep(blank.state, emptyList()), blank.then(enter()))
        assertEquals(ChainStep(whitespace.state, emptyList()), whitespace.then(enter()))
    }

    @Test
    fun `Enter on an existing Note the user emptied does nothing`() {
        val emptied = editingExisting("")

        assertEquals(ChainStep(emptied.state, emptyList()), emptied.then(enter()))
    }

    @Test
    fun `Enter while nothing is edited does nothing`() {
        assertEquals(ChainStep(ChainState(), emptyList()), ChainState().reduce(enter()))
    }

    @Test
    fun `a tap on a Note edits it, and its Enter starts a Chain anchored at it`() {
        val tapped = editingExisting()
        val position = BoardPoint(existing.x, existing.y)

        assertEquals(
            EditedNote("old", board, position, text = "Idea", isNew = false, written = true),
            tapped.state.editing,
        )
        assertNull(tapped.state.chain)

        val next = tapped.then(enter())

        assertEquals(Chain(start = position, rowSlots = rowSlots(position, wide), slot = Slot(1, 0)), next.state.chain)
        assertEquals(Slot(1, 0).topLeft(position), next.state.editing?.position)
    }

    @Test
    fun `typing on an existing Note saves each change`() {
        val step = editingExisting("Idea!")

        assertEquals(listOf(NoteWrite.Save("old", board, existing.x, existing.y, "Idea!")), step.writes)
    }

    @Test
    fun `a new Note left empty that never had text is dropped with no write and no undo`() {
        for (end in listOf(ChainEvent.Back, ChainEvent.KeyboardHidden(whileEditing = "n1"))) {
            val step = typing(" ").then(end)

            assertEquals(ChainStep(ChainState(), emptyList()), step)
        }
    }

    @Test
    fun `a new Note emptied after it was written is hard-deleted with no undo`() {
        val step = typing("I", "").then(ChainEvent.Back)

        assertEquals(listOf(NoteWrite.HardDelete("n1")), step.writes)
        assertNull(step.state.pendingUndo)
    }

    @Test
    fun `a Note left with text is kept as typed and the Chain ends`() {
        assertEquals(ChainStep(ChainState(), emptyList()), typing("Idea").then(ChainEvent.Back))
        assertEquals(ChainStep(ChainState(), emptyList()), typing("Idea").then(ChainEvent.KeyboardHidden("n1")))
        assertEquals(ChainStep(ChainState(), emptyList()), editingExisting("Idea, edited").then(ChainEvent.Back))
        assertEquals(
            ChainStep(ChainState(), emptyList()),
            editingExisting("Idea, edited").then(ChainEvent.KeyboardHidden("old")),
        )
    }

    @Test
    fun `an existing Note left empty is soft-deleted with its text kept for Undo`() {
        val step = editingExisting("Ide", "", "\t").then(ChainEvent.KeyboardHidden("old"))

        assertEquals(
            listOf(NoteWrite.Save("old", board, existing.x, existing.y, "Idea"), NoteWrite.SoftDelete("old")),
            step.writes,
        )
        assertEquals(ChainState(pendingUndo = "old"), step.state)
    }

    @Test
    fun `a second deletion closes the first one's undo window`() {
        val first = editingExisting("").then(ChainEvent.Back)
        val other = existing.copy(id = "other", text = "Other")
        val second =
            first
                .then(ChainEvent.TapOnNote(other))
                .then(ChainEvent.TextChanged(""))
                .then(ChainEvent.Back)

        assertEquals(
            listOf(
                NoteWrite.HardDelete("old"),
                NoteWrite.Save("other", board, other.x, other.y, "Other"),
                NoteWrite.SoftDelete("other"),
            ),
            second.writes,
        )
        assertEquals("other", second.state.pendingUndo)
    }

    @Test
    fun `Undo restores the Note without reopening it, and a closed window hard-deletes it`() {
        val deleted = editingExisting("").then(ChainEvent.Back)

        assertEquals(ChainStep(ChainState(), listOf(NoteWrite.Restore("old"))), deleted.then(ChainEvent.Undo("old")))
        assertEquals(
            ChainStep(ChainState(), listOf(NoteWrite.HardDelete("old"))),
            deleted.then(ChainEvent.UndoWindowClosed("old")),
        )
    }

    @Test
    fun `an Undo for a window already closed does nothing`() {
        val deleted = editingExisting("").then(ChainEvent.Back)

        assertEquals(ChainStep(deleted.state, emptyList()), deleted.then(ChainEvent.Undo("stale")))
        assertEquals(ChainStep(deleted.state, emptyList()), deleted.then(ChainEvent.UndoWindowClosed("stale")))
    }

    @Test
    fun `a tap on empty Board during a Chain leaves the current Note first`() {
        val elsewhere = BoardPoint(900f, 900f)
        val step =
            editingExisting("")
                .then(ChainEvent.TapOnBoard(board, elsewhere, visibleRight = wide, newNoteId = "n9"))

        assertEquals(
            listOf(NoteWrite.Save("old", board, existing.x, existing.y, "Idea"), NoteWrite.SoftDelete("old")),
            step.writes,
        )
        assertEquals(EditedNote("n9", board, elsewhere, text = "", isNew = true, written = false), step.state.editing)
        assertEquals(Chain(elsewhere, rowSlots(elsewhere, wide), Slot(0, 0)), step.state.chain)
        assertEquals("old", step.state.pendingUndo)
    }

    @Test
    fun `a tap on a Note during a Chain leaves the current Note, then edits the tapped one`() {
        val step = typing("I", "").then(ChainEvent.TapOnNote(existing))

        assertEquals(listOf(NoteWrite.HardDelete("n1")), step.writes)
        assertEquals("old", step.state.editing?.id)
        assertNull(step.state.chain)
    }

    @Test
    fun `a tap on the Note being edited changes nothing`() {
        val editing = editingExisting("")

        assertEquals(ChainStep(editing.state, emptyList()), editing.then(ChainEvent.TapOnNote(existing)))
    }

    @Test
    fun `plus starts a Chain at the nearest free Slot`() {
        val centre = Slot(3, 2).topLeft()
        val step =
            ChainState().reduce(
                ChainEvent.Plus(
                    board,
                    centre,
                    occupied = listOf(Slot(3, 2).rect()),
                    visibleRight = wide,
                    newNoteId = "n1",
                ),
            )
        val start = Slot(2, 1).topLeft()

        assertEquals(EditedNote("n1", board, start, text = "", isNew = true, written = false), step.state.editing)
        assertEquals(Chain(start, rowSlots(start, wide), Slot(0, 0)), step.state.chain)
    }

    @Test
    fun `plus while editing does nothing`() {
        val editing = typing("Idea")
        val plus =
            ChainEvent.Plus(
                board,
                BoardPoint(0f, 0f),
                occupied = emptyList(),
                visibleRight = wide,
                newNoteId = "n2",
            )

        assertEquals(ChainStep(editing.state, emptyList()), editing.then(plus))
    }

    @Test
    fun `a keyboard hide counted after the edited Note changed does nothing`() {
        val tappedInTheWindow =
            typing(
                "Idea",
            ).then(ChainEvent.TapOnBoard(board, BoardPoint(900f, 900f), visibleRight = wide, newNoteId = "n9"))

        val step = tappedInTheWindow.then(ChainEvent.KeyboardHidden(whileEditing = "n1"))

        assertEquals(ChainStep(tappedInTheWindow.state, emptyList()), step)
    }

    @Test
    fun `Delete soft-deletes the Note being edited as it stands, ends the Chain and offers Undo`() {
        assertEquals(
            ChainStep(ChainState(pendingUndo = "old"), listOf(NoteWrite.SoftDelete("old"))),
            editingExisting("Idea, edited").then(ChainEvent.Delete),
        )
    }

    @Test
    fun `Delete on a typed new Note soft-deletes it with Undo`() {
        assertEquals(
            ChainStep(ChainState(pendingUndo = "n1"), listOf(NoteWrite.SoftDelete("n1"))),
            typing("Idea").then(ChainEvent.Delete),
        )
    }

    @Test
    fun `Delete on an emptied existing Note keeps its text before the edit for Undo`() {
        val step = editingExisting("").then(ChainEvent.Delete)

        assertEquals(
            listOf(NoteWrite.Save("old", board, existing.x, existing.y, "Idea"), NoteWrite.SoftDelete("old")),
            step.writes,
        )
        assertEquals(ChainState(pendingUndo = "old"), step.state)
    }

    @Test
    fun `Delete on a blank new Note drops it with no undo`() {
        assertEquals(ChainStep(ChainState(), emptyList()), typing().then(ChainEvent.Delete))
        assertEquals(
            ChainStep(ChainState(), listOf(NoteWrite.HardDelete("n1"))),
            typing("I", "").then(ChainEvent.Delete),
        )
    }

    @Test
    fun `Delete closes the undo window already open`() {
        val first = editingExisting("").then(ChainEvent.Back)

        val second =
            first
                .then(ChainEvent.TapOnBoard(board, tap, visibleRight = wide, newNoteId = "n1"))
                .then(ChainEvent.TextChanged("Idea"))
                .then(ChainEvent.Delete)

        assertEquals(listOf(NoteWrite.HardDelete("old"), NoteWrite.SoftDelete("n1")), second.writes)
        assertEquals("n1", second.state.pendingUndo)
    }

    @Test
    fun `Delete while nothing is edited does nothing`() {
        assertEquals(ChainStep(ChainState(), emptyList()), ChainState().reduce(ChainEvent.Delete))
    }
}
