package app.brainstorm.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE boardId = :boardId AND deletedAt IS NULL ORDER BY stackOrder")
    fun observeOnBoard(boardId: String): Flow<List<Note>>

    @Query("SELECT COUNT(*) FROM notes WHERE deletedAt IS NULL")
    fun observeLiveCount(): Flow<Int>

    @Insert
    suspend fun insert(notes: List<Note>)

    @Query("DELETE FROM notes WHERE boardId = :boardId")
    suspend fun deleteAllOnBoard(boardId: String)

    @Query(
        "DELETE FROM notes WHERE deletedAt IS NOT NULL " +
            "OR boardId IN (SELECT id FROM boards WHERE deletedAt IS NOT NULL)",
    )
    suspend fun purgeDeleted()
}
