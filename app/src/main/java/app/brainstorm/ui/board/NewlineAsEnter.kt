package app.brainstorm.ui.board

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer

private val LINE_BREAKS = Regex("[\r\n]+")

/**
 * The newline fallback (phase-1.md section 4). [onEnterTyped] runs inside the field's own edit, so it
 * may only record the Enter: raising it there would clear the field mid-edit.
 */
class NewlineAsEnter(
    private val onEnterTyped: () -> Unit,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val before = originalText
        val after = asCharSequence()
        val start = before.commonPrefixWith(after).length
        val end = after.length - before.substring(start).commonSuffixWith(after.substring(start)).length
        val inserted = after.substring(start, end)
        if (inserted == "\n") {
            replace(start, end, "")
            onEnterTyped()
        } else if (LINE_BREAKS.containsMatchIn(inserted)) {
            replace(start, end, inserted.replace(LINE_BREAKS, " "))
        }
    }
}
