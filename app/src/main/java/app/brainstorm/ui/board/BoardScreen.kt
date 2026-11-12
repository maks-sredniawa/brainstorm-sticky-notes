package app.brainstorm.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brainstorm.R
import app.brainstorm.data.Note
import app.brainstorm.theme.Spacing
import app.brainstorm.ui.appViewModelExtras

private val NOTE_WIDTH = 160.dp
private val NOTE_MAX_HEIGHT = 240.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardScreen(
    onOpenSettings: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BoardViewModel =
        viewModel(factory = BoardViewModel.Factory, extras = appViewModelExtras()),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val board = state.board

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    if (board != null) Text(board.name.ifEmpty { stringResource(R.string.board_name_default) })
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                },
            )
        },
    ) { insets ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .clipToBounds()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            ImeProbe(Modifier.matchParentSize())
            if (board != null) {
                val viewport = BoardViewport(board.panX, board.panY, board.zoom)
                for (note in state.notes) {
                    NoteCard(note, viewport)
                }
            }
            if (state.showTipAsk) {
                TipAskCard(
                    onTip = {
                        viewModel.answerTipAsk()
                        onOpenSupport()
                    },
                    onDecline = viewModel::answerTipAsk,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(Spacing.base),
                )
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    viewport: BoardViewport,
) {
    val onScreen = viewport.toScreen(BoardPoint(note.x, note.y))
    val container = note.colour.containerColor()
    Surface(
        color = container,
        contentColor = contentColorFor(container),
        shape = MaterialTheme.shapes.small,
        shadowElevation = 1.dp,
        modifier =
            Modifier
                .offset { IntOffset(onScreen.x.dp.roundToPx(), onScreen.y.dp.roundToPx()) }
                .graphicsLayer {
                    scaleX = viewport.zoom
                    scaleY = viewport.zoom
                    transformOrigin = TransformOrigin(0f, 0f)
                }.width(NOTE_WIDTH)
                .heightIn(max = NOTE_MAX_HEIGHT),
    ) {
        Text(
            text = note.text,
            style = MaterialTheme.typography.bodyLarge,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(Spacing.tight),
        )
    }
}
