package app.brainstorm.ui.board

/** The window around the Board, in dp, as the screen reads it (ADR-0008, amendment 2026-11-13). */
data class BoardWindow(
    val short: Boolean = false,
    val appBarHeight: Float = 0f,
    val besideRowWidth: Float = 0f,
)

fun BoardWindow.hidesAppBar(editing: Boolean): Boolean = short && editing

/** How far up the Board's box reaches while the app bar is hidden, in board units. */
fun BoardWindow.appBarShift(
    editing: Boolean,
    zoom: Float,
): Float = if (hidesAppBar(editing)) appBarHeight / zoom else 0f

/**
 * The right edge a Chain's rows end at: the visible one, less the Editing row beside the Note, as
 * measured once it is drawn, since *Undo* can widen it (ADR-0010).
 */
fun BoardViewport.chainRowEnd(
    boxWidth: Float,
    window: BoardWindow,
    measuredRowWidth: Float = 0f,
): Float {
    val besideRow = if (window.short) maxOf(window.besideRowWidth, measuredRowWidth) else 0f
    return panX + (boxWidth - besideRow) / zoom
}

/** The Note and its Editing row, the area the auto-pan brings into view. */
fun BoardRect.withEditingRow(
    row: BoardSize,
    beside: Boolean,
): BoardRect =
    if (beside) {
        copy(right = right + row.width, bottom = maxOf(bottom, top + row.height))
    } else {
        copy(bottom = bottom + row.height)
    }
