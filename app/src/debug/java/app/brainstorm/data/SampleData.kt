package app.brainstorm.data

import java.time.Instant

/** Notes to develop and screenshot against. Deterministic, so screenshots can be compared. */
object SampleData {
    private val notes =
        listOf(
            Triple("Morning standup notes on paper", 24f, 24f) to NoteColour.YELLOW,
            Triple("Ask the team", 208f, 40f) to NoteColour.ORANGE,
            Triple("A longer idea, to see how the text wraps inside a Note of fixed width", 32f, 200f) to
                NoteColour.PINK,
            Triple("Try it outdoors", 216f, 232f) to NoteColour.GREEN,
            Triple("Budget", 40f, 420f) to NoteColour.BLUE,
            Triple("Later", 220f, 440f) to NoteColour.GREY,
        )

    suspend fun seed(repository: BoardRepository) {
        val board = repository.boardToOpen()
        repository.clearBoard(board.id)
        val now = Instant.parse("2026-11-01T09:00:00Z")
        repository.addNotes(
            notes.mapIndexed { index, (note, colour) ->
                val (text, x, y) = note
                Note(
                    boardId = board.id,
                    text = text,
                    x = x,
                    y = y,
                    stackOrder = index.toLong(),
                    colour = colour,
                    createdAt = now.plusSeconds(index.toLong()),
                )
            },
        )
    }

    suspend fun wipe(repository: BoardRepository) {
        repository.clearBoard(repository.boardToOpen().id)
    }

    private suspend fun BoardRepository.clearBoard(boardId: String) = notes.deleteAllOnBoard(boardId)
}
