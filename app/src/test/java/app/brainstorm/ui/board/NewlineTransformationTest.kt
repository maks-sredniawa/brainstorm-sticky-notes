package app.brainstorm.ui.board

import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import org.junit.Assert.assertEquals
import org.junit.Test

class NewlineTransformationTest {
    private var enters = 0
    private val transformation = NewlineAsEnter { enters++ }

    private fun typed(
        before: String,
        input: TextFieldBuffer.() -> Unit,
    ): String {
        val state = TextFieldState(before)
        state.edit {
            placeCursorAtEnd()
            input()
            with(transformation) { transformInput() }
        }
        return state.text.toString()
    }

    @Test
    fun `a lone newline typed at the cursor is not inserted and raises Enter`() {
        val text = typed("Idea") { append("\n") }

        assertEquals("Idea", text)
        assertEquals(1, enters)
    }

    @Test
    fun `a lone newline typed in the middle of the text is not inserted and raises Enter`() {
        val text = typed("Idea") { replace(2, 2, "\n") }

        assertEquals("Idea", text)
        assertEquals(1, enters)
    }

    @Test
    fun `a pasted run with line breaks becomes one line with spaces and does not chain`() {
        val text = typed("List: ") { append("milk\neggs\r\nbread\n\nbutter") }

        assertEquals("List: milk eggs bread butter", text)
        assertEquals(0, enters)
    }

    @Test
    fun `typing without a line break passes through untouched`() {
        val text = typed("Ide") { append("a") }

        assertEquals("Idea", text)
        assertEquals(0, enters)
    }
}
