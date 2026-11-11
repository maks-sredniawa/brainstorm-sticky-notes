package app.brainstorm.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BoardDao {
    @Query("SELECT * FROM boards WHERE id = :id AND deletedAt IS NULL")
    fun observe(id: String): Flow<Board?>

    @Query("SELECT * FROM boards WHERE id = :id AND deletedAt IS NULL")
    suspend fun live(id: String): Board?

    @Query("SELECT * FROM boards WHERE deletedAt IS NULL ORDER BY createdAt LIMIT 1")
    suspend fun oldestLive(): Board?

    @Insert
    suspend fun insert(board: Board)

    @Query("DELETE FROM boards WHERE deletedAt IS NOT NULL")
    suspend fun purgeDeleted()
}
