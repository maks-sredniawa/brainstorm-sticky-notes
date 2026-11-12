package app.brainstorm.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val SQLITE_VARIABLE_LIMIT = 999

class BoardRepository(
    private val database: AppDatabase,
    private val preferences: AppPreferences,
) {
    private val boards = database.boardDao()
    internal val notes = database.noteDao()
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

    suspend fun carryOut(write: NoteWrite) {
        when (write) {
            is NoteWrite.Save -> save(write)
            is NoteWrite.SoftDelete -> notes.softDelete(write.id, storedNow())
            is NoteWrite.Restore -> notes.restore(write.id)
            is NoteWrite.HardDelete -> notes.hardDelete(listOf(write.id))
        }
    }

    private suspend fun save(write: NoteWrite.Save) =
        database.withTransaction {
            val now = storedNow()
            val note =
                notes.find(write.id)?.copy(text = write.text, updatedAt = now)
                    ?: Note(
                        id = write.id,
                        boardId = write.boardId,
                        text = write.text,
                        x = write.x,
                        y = write.y,
                        stackOrder = (notes.highestStackOrder(write.boardId) ?: -1) + 1,
                        createdAt = now,
                    )
            notes.upsert(note)
        }

    /** ADR-0010: a row still soft-deleted at the next start missed its undo window. */
    suspend fun purgeDeleted() =
        database.withTransaction {
            notes.purgeDeleted()
            boards.purgeDeleted()
        }

    /** A Note emptied and never left, because the process died first (ADR-0008: no blank Note). */
    suspend fun purgeBlank() =
        database.withTransaction {
            notes
                .liveTexts()
                // SQLite trim() keeps tabs and NBSP: phase-1.md section 6
                .filter { it.text.isEmptyNoteText() }
                .map { it.id }
                .chunked(SQLITE_VARIABLE_LIMIT)
                .forEach { notes.hardDelete(it) }
        }
}
