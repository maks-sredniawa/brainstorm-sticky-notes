package app.brainstorm.ui.board

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortWindowTest {
    private val short = BoardWindow(short = true, appBarHeight = 64f, besideRowWidth = 56f)
    private val tall = short.copy(short = false)
    private val row = BoardSize(width = 56f, height = 48f)
    private val viewport = BoardViewport(panX = 0f, panY = 0f, zoom = 1f)

    @Test
    fun `the app bar hides only while a Note is edited on a short window`() {
        assertTrue(short.hidesAppBar(editing = true))
        assertFalse(short.hidesAppBar(editing = false))
        assertFalse(tall.hidesAppBar(editing = true))
    }

    @Test
    fun `the Board reaches up by the app bar's height, in board units, only while it is hidden`() {
        assertEquals(64f, short.appBarShift(editing = true, zoom = 1f))
        assertEquals(32f, short.appBarShift(editing = true, zoom = 2f))
        assertEquals(0f, short.appBarShift(editing = false, zoom = 1f))
        assertEquals(0f, tall.appBarShift(editing = true, zoom = 1f))
    }

    @Test
    fun `under the Note the row adds its height`() {
        val note = BoardRect(0f, 100f, NOTE_WIDTH, 140f)

        assertEquals(BoardRect(0f, 100f, NOTE_WIDTH, 188f), note.withEditingRow(row, beside = false))
    }

    @Test
    fun `beside the Note the row adds its width, and the taller of the two sets the height`() {
        val oneLine = BoardRect(0f, 100f, NOTE_WIDTH, 140f)
        val threeLines = BoardRect(0f, 100f, NOTE_WIDTH, 188f)

        assertEquals(BoardRect(0f, 100f, 216f, 148f), oneLine.withEditingRow(row, beside = true))
        assertEquals(BoardRect(0f, 100f, 216f, 188f), threeLines.withEditingRow(row, beside = true))
    }

    @Test
    fun `a Note whose row beside it would leave the Board pans sideways to bring the row in`() {
        val box = BoardSize(width = 900f, height = 200f)
        val note = BoardRect(700f, 40f, 700f + NOTE_WIDTH, 80f)

        val panned = viewport.panToShow(note.withEditingRow(row, beside = true), box, margin = 8f)

        assertEquals(24f, panned.panX)
    }

    @Test
    fun `on a short window a Chain's row leaves room for the Editing row beside its last Note`() {
        val boxWidth = 900f
        val start = BoardPoint(0f, 0f)

        val slots = rowSlots(start, viewport.chainRowEnd(boxWidth, short))
        val lastNote = Slot(slots - 1, 0).topLeft(start)
        val lastWithRow = BoardRect(lastNote.x, 0f, lastNote.x + NOTE_WIDTH, 40f).withEditingRow(row, beside = true)

        assertEquals(4, slots)
        assertTrue(lastWithRow.right <= boxWidth)
        assertEquals(5, rowSlots(start, viewport.chainRowEnd(boxWidth, tall)))
    }

    @Test
    fun `the row's room is taken off in screen units, so it counts for less as the Board zooms in`() {
        assertEquals(422f, BoardViewport(panX = 0f, panY = 0f, zoom = 2f).chainRowEnd(900f, short))
    }

    @Test
    fun `once the row is drawn wider, with Undo in it, a Chain's rows end at its measured width`() {
        assertEquals(780f, viewport.chainRowEnd(900f, short, measuredRowWidth = 120f))
        assertEquals(844f, viewport.chainRowEnd(900f, short, measuredRowWidth = 48f))
        assertEquals(900f, viewport.chainRowEnd(900f, tall, measuredRowWidth = 120f))
    }
}
