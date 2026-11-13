package app.brainstorm.ui.board

import org.junit.Assert.assertEquals
import org.junit.Test

class BoardViewportTest {
    private val zooms = listOf(0.25f, 0.5f, 1f, 1.5f, 2f)
    private val points = listOf(BoardPoint(0f, 0f), BoardPoint(-320f, 48f), BoardPoint(1234.5f, -987.25f))

    @Test
    fun `board to screen and back is the identity at every zoom`() {
        for (zoom in zooms) {
            val viewport = BoardViewport(panX = 120f, panY = -40f, zoom = zoom)
            for (point in points) {
                val back = viewport.toBoard(viewport.toScreen(point))
                assertEquals("x at $zoom", point.x, back.x, 0.001f)
                assertEquals("y at $zoom", point.y, back.y, 0.001f)
            }
        }
    }

    @Test
    fun `the pan point sits at the top-left of the screen`() {
        val viewport = BoardViewport(panX = 300f, panY = 200f, zoom = 2f)
        assertEquals(BoardPoint(0f, 0f), viewport.toScreen(BoardPoint(300f, 200f)))
        assertEquals(BoardPoint(20f, 40f), viewport.toScreen(BoardPoint(310f, 220f)))
    }

    @Test
    fun `the visible centre is the middle of the box in board units`() {
        val viewport = BoardViewport(panX = 300f, panY = 200f, zoom = 2f)
        assertEquals(BoardPoint(400f, 350f), viewport.visibleCentre(BoardSize(width = 400f, height = 600f)))
    }
}
