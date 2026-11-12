package app.brainstorm.ui.board

import app.brainstorm.data.Note
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

const val NOTE_WIDTH = 160f
const val SLOT_WIDTH = 176f
const val SLOT_HEIGHT = 112f

data class BoardRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun overlaps(other: BoardRect): Boolean =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom
}

data class Slot(
    val column: Int,
    val row: Int,
) {
    fun topLeft(origin: BoardPoint = BoardPoint(0f, 0f)): BoardPoint =
        BoardPoint(origin.x + column * SLOT_WIDTH, origin.y + row * SLOT_HEIGHT)

    fun rect(origin: BoardPoint = BoardPoint(0f, 0f)): BoardRect {
        val corner = topLeft(origin)
        return BoardRect(corner.x, corner.y, corner.x + SLOT_WIDTH, corner.y + SLOT_HEIGHT)
    }
}

fun noteRect(
    note: Note,
    measuredHeights: Map<String, Float>,
): BoardRect = BoardRect(note.x, note.y, note.x + NOTE_WIDTH, note.y + (measuredHeights[note.id] ?: SLOT_HEIGHT))

fun rowSlots(
    chainStart: BoardPoint,
    visibleRight: Float,
): Int = ((visibleRight - chainStart.x) / SLOT_WIDTH).toInt().coerceAtLeast(1)

fun nextChainSlot(
    occupied: List<BoardRect>,
    chainStart: BoardPoint,
    rowSlots: Int,
    after: Slot,
): Slot {
    val perRow = rowSlots.coerceAtLeast(1)
    return generateSequence(after) { if (it.column + 1 < perRow) Slot(it.column + 1, it.row) else Slot(0, it.row + 1) }
        .drop(1)
        .first { it.rect(chainStart).isFree(occupied) }
}

fun nearestFreeSlot(
    occupied: List<BoardRect>,
    centre: BoardPoint,
): Slot {
    val home = Slot(floor(centre.x / SLOT_WIDTH).toInt(), floor(centre.y / SLOT_HEIGHT).toInt())
    val nearestFirst = compareBy<Slot>({ it.distanceTo(centre) }, { it.row }, { it.column })
    var best: Slot? = null
    var ring = 0
    // Every Slot in ring k is at least (k - ½) Slot heights away, so a ring that starts beyond the
    // best distance found cannot hold a nearer one.
    while (best == null || (ring - 0.5) * SLOT_HEIGHT <= best.distanceTo(centre)) {
        for (slot in home.ring(ring)) {
            if (slot.rect().isFree(occupied) && (best == null || nearestFirst.compare(slot, best) < 0)) best = slot
        }
        ring++
    }
    return checkNotNull(best)
}

private fun BoardRect.isFree(occupied: List<BoardRect>) = occupied.none { it.overlaps(this) }

private fun Slot.distanceTo(point: BoardPoint): Double {
    val corner = topLeft()
    return hypot(corner.x + SLOT_WIDTH / 2.0 - point.x, corner.y + SLOT_HEIGHT / 2.0 - point.y)
}

private fun Slot.ring(radius: Int): List<Slot> =
    (-radius..radius).flatMap { dr ->
        (-radius..radius)
            .filter { dc -> maxOf(abs(dc), abs(dr)) == radius }
            .map { dc -> Slot(column + dc, row + dr) }
    }
