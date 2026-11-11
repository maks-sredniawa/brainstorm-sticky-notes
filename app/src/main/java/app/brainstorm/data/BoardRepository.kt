package app.brainstorm.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class BoardRepository(
    private val database: AppDatabase,
    private val preferences: AppPreferences,
) {
    private val boards = database.boardDao()
    private val notes = database.noteDao()
    private val opening = Mutex()

    /**
     * The last Board used if it is still there, else the oldest one, else a new default Board. The
     * mutex keeps two callers at first start from creating two defaults.
     */
    suspend fun boardToOpen(): Board =
        opening.withLock {
            val lastUsed = preferences.lastBoardId.first()?.let { boards.live(it) }
            val board =
                lastUsed ?: boards.oldestLive() ?: Board().also { boards.insert(it) }
            if (board.id != lastUsed?.id) preferences.setLastBoardId(board.id)
            board
        }

    fun observeBoard(id: String): Flow<Board?> = boards.observe(id)

    fun observeNotes(boardId: String): Flow<List<Note>> = notes.observeOnBoard(boardId)

    fun observeLiveNoteCount(): Flow<Int> = notes.observeLiveCount()

    suspend fun addNotes(added: List<Note>) = notes.insert(added)

    suspend fun clearBoard(boardId: String) = notes.deleteAllOnBoard(boardId)

    /** ADR-0010: a row still soft-deleted at the next start missed its undo window. */
    suspend fun purgeDeleted() =
        database.withTransaction {
            notes.purgeDeleted()
            boards.purgeDeleted()
        }
}
