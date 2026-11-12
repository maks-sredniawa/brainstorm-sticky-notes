package app.brainstorm.ui.board

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoPanTest {
    private val viewport = BoardViewport(panX = 0f, panY = 0f, zoom = 1f)
    private val box = BoardSize(width = 400f, height = 300f)
    private val margin = 16f

    private fun note(
        left: Float,
        top: Float,
        height: Float = 40f,
    ) = BoardRect(left, top, left + NOTE_WIDTH, top + height)

    @Test
    fun `a Note already inside the box with its margin does not move the Board`() {
        assertEquals(viewport, viewport.panToShow(note(16f, 16f, height = 268f), box, margin))
    }

    @Test
    fun `a Note under the bottom edge pans up just far enough to show it with its margin`() {
        val panned = viewport.panToShow(note(40f, 280f), box, margin)

        assertEquals(BoardViewport(panX = 0f, panY = 36f, zoom = 1f), panned)
    }

    @Test
    fun `a Note above the top edge pans down just far enough to show it with its margin`() {
        val panned = BoardViewport(0f, 200f, 1f).panToShow(note(40f, 150f), box, margin)

        assertEquals(BoardViewport(panX = 0f, panY = 134f, zoom = 1f), panned)
    }

    @Test
    fun `a Note past the right edge pans sideways just far enough`() {
        val panned = viewport.panToShow(note(300f, 100f), box, margin)

        assertEquals(BoardViewport(panX = 76f, panY = 0f, zoom = 1f), panned)
    }

    @Test
    fun `a Note taller than the box keeps its bottom, where the typing is, in view`() {
        val panned = viewport.panToShow(note(40f, 100f, height = 400f), box, margin)

        assertEquals(BoardViewport(panX = 0f, panY = 216f, zoom = 1f), panned)
    }

    @Test
    fun `the margin is a screen distance, so it shrinks in board units as the Board zooms in`() {
        val panned = BoardViewport(0f, 0f, 2f).panToShow(note(10f, 140f), box, margin)

        assertEquals(BoardViewport(panX = 0f, panY = 38f, zoom = 2f), panned)
    }
}
