package app.brainstorm.ui.board

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.brainstorm.data.NoteColour

/** Stand-ins from the scheme until phase 2 gives each Colour its own values (ADR-0009). */
@Composable
fun NoteColour.containerColor(): Color =
    with(MaterialTheme.colorScheme) {
        when (this@containerColor) {
            NoteColour.YELLOW -> tertiaryContainer
            NoteColour.ORANGE -> errorContainer
            NoteColour.PINK -> secondaryContainer
            NoteColour.GREEN -> primaryContainer
            NoteColour.BLUE -> surfaceVariant
            NoteColour.GREY -> surfaceContainerHighest
        }
    }
