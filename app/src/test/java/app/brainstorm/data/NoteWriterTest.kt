package app.brainstorm.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteWriterTest {
    @Test
    fun `writes are carried out one at a time in the order they were sent, however long each takes`() =
        runTest {
            val save = NoteWrite.Save("n1", "board", 0f, 0f, "Idea")
            val delete = NoteWrite.SoftDelete("n1")
            val carriedOut = mutableListOf<NoteWrite>()
            val writer =
                NoteWriter(backgroundScope) { write ->
                    if (write is NoteWrite.Save) delay(100)
                    carriedOut += write
                }

            writer.send(save)
            writer.send(delete)
            advanceTimeBy(1_000)
            runCurrent()

            assertEquals(listOf(save, delete), carriedOut)
        }
}
