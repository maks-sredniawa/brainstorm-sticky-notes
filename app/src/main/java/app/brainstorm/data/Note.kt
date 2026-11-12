package app.brainstorm.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.util.UUID

/** [x] and [y] are in board units: dp at zoom 1 (ADR-0009). */
@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = Board::class,
            parentColumns = ["id"],
            childColumns = ["boardId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("boardId")],
)
data class Note(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val boardId: String,
    val text: String = "",
    val x: Float,
    val y: Float,
    val stackOrder: Long,
    val colour: NoteColour = NoteColour.DEFAULT,
    val createdAt: Instant = storedNow(),
    val updatedAt: Instant = createdAt,
    val deletedAt: Instant? = null,
)

/**
 * The one test for an empty Note, shared by leaving a Note and by the purge at start. Kotlin's
 * whitespace counts tab and no-break space, which SQLite's `trim()` does not.
 */
fun String.isEmptyNoteText(): Boolean = isBlank()
