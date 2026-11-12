package app.brainstorm.ui.board

import app.brainstorm.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SlotsTest {
    private val start = BoardPoint(100f, 50f)

    private fun noteAt(
        point: BoardPoint,
        height: Float = SLOT_HEIGHT,
    ) = BoardRect(point.x, point.y, point.x + NOTE_WIDTH, point.y + height)

    private fun chainNote(slot: Slot) = noteAt(slot.topLeft(start))

    @Test
    fun `the next Slot is the one to the right`() {
        val occupied = listOf(chainNote(Slot(0, 0)))

        assertEquals(Slot(1, 0), nextChainSlot(occupied, start, rowSlots = 3, after = Slot(0, 0)))
    }

    @Test
    fun `after rowSlots the Chain wraps under its first Note`() {
        val occupied = listOf(Slot(0, 0), Slot(1, 0), Slot(2, 0)).map(::chainNote)

        assertEquals(Slot(0, 1), nextChainSlot(occupied, start, rowSlots = 3, after = Slot(2, 0)))
        assertEquals(BoardPoint(100f, 50f + SLOT_HEIGHT), Slot(0, 1).topLeft(start))
    }

    @Test
    fun `a row of one Slot still advances, one row at a time`() {
        val occupied = listOf(chainNote(Slot(0, 0)))

        assertEquals(Slot(0, 1), nextChainSlot(occupied, start, rowSlots = 1, after = Slot(0, 0)))
        assertEquals(Slot(0, 1), nextChainSlot(occupied, start, rowSlots = 0, after = Slot(0, 0)))
    }

    @Test
    fun `a tall Note above takes the Slots it hangs into`() {
        val tallFirst = noteAt(start, height = 240f)
        val occupied = listOf(tallFirst, chainNote(Slot(1, 0)))

        assertEquals(Slot(1, 1), nextChainSlot(occupied, start, rowSlots = 2, after = Slot(1, 0)))
    }

    @Test
    fun `a seeded Note in the way is stepped over`() {
        val seeded = noteAt(BoardPoint(start.x + SLOT_WIDTH + 40f, start.y + 10f))
        val occupied = listOf(chainNote(Slot(0, 0)), seeded)

        assertEquals(Slot(3, 0), nextChainSlot(occupied, start, rowSlots = 4, after = Slot(0, 0)))
    }

    @Test
    fun `the next Slot is never occupied`() {
        val occupied =
            listOf(Slot(0, 0), Slot(1, 0), Slot(0, 1), Slot(1, 1), Slot(0, 2)).map(::chainNote) +
                noteAt(BoardPoint(start.x + SLOT_WIDTH + 1f, start.y + 2 * SLOT_HEIGHT + 1f))

        val next = nextChainSlot(occupied, start, rowSlots = 2, after = Slot(1, 0))

        assertEquals(Slot(0, 3), next)
        assertFalse(occupied.any { it.overlaps(next.rect(start)) })
    }

    @Test
    fun `rowSlots counts whole Slots right of the Chain's first Note, and never fewer than one`() {
        assertEquals(2, rowSlots(chainStart = BoardPoint(0f, 0f), visibleRight = 2 * SLOT_WIDTH + 10f))
        assertEquals(1, rowSlots(chainStart = BoardPoint(300f, 0f), visibleRight = 360f))
        assertEquals(1, rowSlots(chainStart = BoardPoint(400f, 0f), visibleRight = 360f))
    }

    @Test
    fun `a Note not yet measured counts as one Slot tall`() {
        val note = Note(id = "n", boardId = "b", x = 10f, y = 20f, stackOrder = 0)

        assertEquals(
            BoardRect(10f, 20f, 10f + NOTE_WIDTH, 20f + SLOT_HEIGHT),
            noteRect(note, measuredHeights = emptyMap()),
        )
        assertEquals(BoardRect(10f, 20f, 10f + NOTE_WIDTH, 220f), noteRect(note, measuredHeights = mapOf("n" to 200f)))
    }

    @Test
    fun `on an empty Board the nearest free Slot is the one under the centre`() {
        val centre = BoardPoint(5 * SLOT_WIDTH + 30f, 3 * SLOT_HEIGHT + 90f)

        assertEquals(Slot(5, 3), nearestFreeSlot(emptyList(), centre))
    }

    @Test
    fun `a full centre gives the nearest free Slot`() {
        val centre = Slot(2, 2).centre()
        val occupied = listOf(Slot(2, 2), Slot(2, 1), Slot(2, 3), Slot(3, 2)).map { noteAt(it.topLeft()) }

        assertEquals(Slot(1, 2), nearestFreeSlot(occupied, centre))
    }

    @Test
    fun `nearest is measured, not counted in rings`() {
        val home = Slot(4, 4)
        val block = (-1..1).flatMap { dc -> (-1..1).map { dr -> Slot(home.column + dc, home.row + dr) } }
        val occupied = (block - Slot(5, 5)).map { noteAt(it.topLeft()) }
        val centre = BoardPoint(home.centre().x, home.centre().y + 40f)

        assertEquals(Slot(4, 6), nearestFreeSlot(occupied, centre))
    }

    @Test
    fun `ties go to the upper Slot, then the left one, whatever the list order`() {
        val centre = BoardPoint(2 * SLOT_WIDTH, 2 * SLOT_HEIGHT)
        val occupied = listOf(Slot(0, 0), Slot(3, 0)).map { noteAt(it.topLeft()) }

        assertEquals(Slot(1, 1), nearestFreeSlot(occupied, centre))
        assertEquals(Slot(1, 1), nearestFreeSlot(occupied.reversed(), centre))

        val upperFull = listOf(Slot(1, 1), Slot(2, 1)).map { noteAt(it.topLeft()) }
        assertEquals(Slot(1, 2), nearestFreeSlot(upperFull, centre))
        assertEquals(Slot(1, 2), nearestFreeSlot(upperFull.reversed(), centre))
    }

    private fun Slot.centre() = BoardPoint(topLeft().x + SLOT_WIDTH / 2, topLeft().y + SLOT_HEIGHT / 2)
}
