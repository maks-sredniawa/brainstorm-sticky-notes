package app.brainstorm.ui.board

/** The Board's box on screen, in dp. */
data class BoardSize(
    val width: Float,
    val height: Float,
)

/** The smallest pan that shows [note] inside [box] with [margin] dp around it (phase-1.md section 5). */
fun BoardViewport.panToShow(
    note: BoardRect,
    box: BoardSize,
    margin: Float,
): BoardViewport {
    val inBoard = margin / zoom
    return copy(
        panX = smallestPan(panX, box.width / zoom, note.left - inBoard, note.right + inBoard, keepEnd = false),
        panY = smallestPan(panY, box.height / zoom, note.top - inBoard, note.bottom + inBoard, keepEnd = true),
    )
}

private fun smallestPan(
    pan: Float,
    visible: Float,
    start: Float,
    end: Float,
    keepEnd: Boolean,
): Float =
    when {
        end - start > visible -> if (keepEnd) end - visible else start
        start < pan -> start
        end > pan + visible -> end - visible
        else -> pan
    }
