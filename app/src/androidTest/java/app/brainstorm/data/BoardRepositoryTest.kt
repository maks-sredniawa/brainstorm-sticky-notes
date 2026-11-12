package app.brainstorm.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class BoardRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val preferencesFile = File(context.cacheDir, "board-repository-test-${UUID.randomUUID()}.preferences_pb")
    private lateinit var database: AppDatabase
    private lateinit var preferences: AppPreferences
    private lateinit var repository: BoardRepository

    @Before
    fun setUp() {
        preferencesFile.delete()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        preferences = AppPreferences(PreferenceDataStoreFactory.create(scope = scope) { preferencesFile })
        repository = BoardRepository(database, preferences)
    }

    @After
    fun tearDown() {
        database.close()
        scope.cancel()
        preferencesFile.delete()
    }

    @Test
    fun theFirstStartCreatesOneBoardAndEveryLaterStartReopensIt() =
        runBlocking {
            val first = repository.boardToOpen()
            val second = repository.boardToOpen()

            assertEquals(first.id, second.id)
            assertEquals(first.id, preferences.lastBoardId.first())
            assertEquals(first, repository.observeBoard(first.id).first())
        }

    @Test
    fun callersRacingAtTheFirstStartGetOneBoard() =
        runBlocking {
            val opened = List(8) { async(Dispatchers.IO) { repository.boardToOpen() } }.awaitAll()

            assertEquals(1, opened.map { it.id }.toSet().size)
            val boards =
                database.query("SELECT COUNT(*) FROM boards", null).use {
                    it.moveToFirst()
                    it.getInt(0)
                }
            assertEquals(1, boards)
        }

    @Test
    fun aStaleLastBoardFallsBackToTheOldestLiveBoard() =
        runBlocking {
            val oldest = Board(createdAt = Instant.ofEpochMilli(1))
            database.boardDao().insert(oldest)
            database.boardDao().insert(Board(createdAt = Instant.ofEpochMilli(2)))
            preferences.setLastBoardId("gone")

            assertEquals(oldest.id, repository.boardToOpen().id)
            assertEquals(oldest.id, preferences.lastBoardId.first())
        }

    @Test
    fun purgingRemovesSoftDeletedNotesAndBoardsAndKeepsTheRest() =
        runBlocking {
            val board = repository.boardToOpen()
            val deletedBoard = Board(deletedAt = Instant.now())
            database.boardDao().insert(deletedBoard)
            val kept = Note(boardId = board.id, text = "kept", x = 0f, y = 0f, stackOrder = 1)
            repository.addNotes(
                listOf(
                    kept,
                    Note(
                        boardId = board.id,
                        text = "undo missed",
                        x = 0f,
                        y = 0f,
                        stackOrder = 0,
                        deletedAt = Instant.now(),
                    ),
                    Note(boardId = deletedBoard.id, text = "on a deleted board", x = 0f, y = 0f, stackOrder = 0),
                ),
            )

            repository.purgeDeleted()

            assertEquals(listOf(kept), repository.observeNotes(board.id).first())
            assertEquals(1, repository.observeLiveNoteCount().first())
            assertEquals(null, database.boardDao().live(deletedBoard.id))
            assertEquals(board.id, repository.boardToOpen().id)
        }

    @Test
    fun notesComeBackInStackingOrderWithTheirColour() =
        runBlocking {
            val board = repository.boardToOpen()
            val top = Note(boardId = board.id, text = "top", x = 1f, y = 2f, stackOrder = 5, colour = NoteColour.BLUE)
            val bottom = Note(boardId = board.id, text = "bottom", x = 3f, y = 4f, stackOrder = 2)
            repository.addNotes(listOf(top, bottom))

            assertEquals(listOf(bottom, top), repository.observeNotes(board.id).first())
        }

    @Test
    fun aSaveInsertsANewNoteOnTopAndLaterSavesUpdateTheSameRow() =
        runBlocking {
            val board = repository.boardToOpen()
            val below = Note(boardId = board.id, text = "below", x = 0f, y = 0f, stackOrder = 4)
            repository.addNotes(listOf(below))

            repository.carryOut(NoteWrite.Save("new", board.id, 10f, 20f, "I"))
            val inserted = repository.observeNotes(board.id).first().last()
            repository.carryOut(NoteWrite.Save("new", board.id, 10f, 20f, "Idea"))
            val updated = repository.observeNotes(board.id).first()

            assertEquals(
                Note(
                    id = "new",
                    boardId = board.id,
                    text = "I",
                    x = 10f,
                    y = 20f,
                    stackOrder = 5,
                    createdAt = inserted.createdAt,
                ),
                inserted,
            )
            assertEquals(listOf(below, inserted.copy(text = "Idea", updatedAt = updated.last().updatedAt)), updated)
        }

    @Test
    fun softDeleteHidesANoteAndRestoreBringsItBackInPlace() =
        runBlocking {
            val board = repository.boardToOpen()
            val under = Note(boardId = board.id, text = "under", x = 5f, y = 6f, stackOrder = 1)
            val over = Note(boardId = board.id, text = "over", x = 5f, y = 6f, stackOrder = 2)
            repository.addNotes(listOf(under, over))

            repository.carryOut(NoteWrite.SoftDelete(under.id))
            assertEquals(listOf(over), repository.observeNotes(board.id).first())
            assertEquals(1, repository.observeLiveNoteCount().first())

            repository.carryOut(NoteWrite.Restore(under.id))
            assertEquals(listOf(under, over), repository.observeNotes(board.id).first())
        }

    @Test
    fun hardDeleteRemovesTheRow() =
        runBlocking {
            val board = repository.boardToOpen()
            val note = Note(boardId = board.id, text = "gone", x = 0f, y = 0f, stackOrder = 0)
            repository.addNotes(listOf(note))

            repository.carryOut(NoteWrite.HardDelete(note.id))
            repository.carryOut(NoteWrite.Restore(note.id))

            assertEquals(emptyList<Note>(), repository.observeNotes(board.id).first())
            assertNull(database.noteDao().find(note.id))
        }

    @Test
    fun aNotePlacedWhileAnotherWaitsForUndoGoesAboveIt() =
        runBlocking {
            val board = repository.boardToOpen()
            val top = Note(boardId = board.id, text = "top", x = 0f, y = 0f, stackOrder = 7)
            repository.addNotes(listOf(Note(boardId = board.id, text = "low", x = 0f, y = 0f, stackOrder = 3), top))

            repository.carryOut(NoteWrite.SoftDelete(top.id))
            repository.carryOut(NoteWrite.Save("new", board.id, 0f, 0f, "new"))
            repository.carryOut(NoteWrite.Restore(top.id))

            assertEquals(listOf("low", "top", "new"), repository.observeNotes(board.id).first().map { it.text })
        }

    @Test
    fun purgeBlankRemovesLiveNotesWithOnlyWhitespaceAndKeepsEveryOther() =
        runBlocking {
            val board = repository.boardToOpen()
            val blanks = listOf("", " ", "\t", "\u00A0", " \n\t\u00A0 ")
            val kept = Note(boardId = board.id, text = " a ", x = 0f, y = 0f, stackOrder = 0)
            val waitingForUndo =
                Note(boardId = board.id, text = "", x = 0f, y = 0f, stackOrder = 1, deletedAt = Instant.now())
            repository.addNotes(
                blanks.mapIndexed { index, text ->
                    Note(boardId = board.id, text = text, x = 0f, y = 0f, stackOrder = 2L + index)
                } + kept + waitingForUndo,
            )

            repository.purgeBlank()

            assertEquals(listOf(kept), repository.observeNotes(board.id).first())
            assertNotNull(database.noteDao().find(waitingForUndo.id))
        }
}
