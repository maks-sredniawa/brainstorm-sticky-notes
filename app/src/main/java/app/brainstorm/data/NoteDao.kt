package app.brainstorm.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.Instant

data class NoteText(
    val id: String,
    val text: String,
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE boardId = :boardId AND deletedAt IS NULL ORDER BY stackOrder")
    fun observeOnBoard(boardId: String): Flow<List<Note>>

    @Query("SELECT COUNT(*) FROM notes WHERE deletedAt IS NULL")
    fun observeLiveCount(): Flow<Int>

    @Insert
    suspend fun insert(notes: List<Note>)

    @Upsert
    suspend fun upsert(note: Note)

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun find(id: String): Note?

    /** Counts a soft-deleted Note, so a Note placed while it waits for Undo never shares its order. */
    @Query("SELECT MAX(stackOrder) FROM notes WHERE boardId = :boardId")
    suspend fun highestStackOrder(boardId: String): Long?

    @Query("UPDATE notes SET deletedAt = :at WHERE id = :id")
    suspend fun softDelete(
        id: String,
        at: Instant,
    )

    @Query("UPDATE notes SET deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: String)

    @Query("DELETE FROM notes WHERE id IN (:ids)")
    suspend fun hardDelete(ids: List<String>)

    @Query("SELECT id, text FROM notes WHERE deletedAt IS NULL")
    suspend fun liveTexts(): List<NoteText>

    @Query("DELETE FROM notes WHERE boardId = :boardId")
    suspend fun deleteAllOnBoard(boardId: String)

    @Query(
        "DELETE FROM notes WHERE deletedAt IS NOT NULL " +
            "OR boardId IN (SELECT id FROM boards WHERE deletedAt IS NOT NULL)",
    )
    suspend fun purgeDeleted()
}
