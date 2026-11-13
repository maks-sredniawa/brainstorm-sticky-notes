package app.brainstorm.ui.board

data class BoardPoint(
    val x: Float,
    val y: Float,
)

/** Board units to screen dp and back, for a Board's pan and zoom (ADR-0009). */
data class BoardViewport(
    val panX: Float,
    val panY: Float,
    val zoom: Float,
) {
    fun toScreen(point: BoardPoint): BoardPoint = BoardPoint((point.x - panX) * zoom, (point.y - panY) * zoom)

    fun toBoard(point: BoardPoint): BoardPoint = BoardPoint(point.x / zoom + panX, point.y / zoom + panY)

    fun visibleCentre(box: BoardSize): BoardPoint = toBoard(BoardPoint(box.width / 2, box.height / 2))
}
