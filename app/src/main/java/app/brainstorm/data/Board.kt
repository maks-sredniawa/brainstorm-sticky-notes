package app.brainstorm.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.util.UUID

/**
 * An empty [name] is a Board nobody has named yet; the UI shows the default name in the current
 * language rather than storing one. [panX] and [panY] are the board-unit point at the top-left of
 * the visible area (ADR-0009).
 */
@Entity(tableName = "boards")
data class Board(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f,
    val createdAt: Instant = storedNow(),
    val deletedAt: Instant? = null,
)
