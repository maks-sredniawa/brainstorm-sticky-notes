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
}
