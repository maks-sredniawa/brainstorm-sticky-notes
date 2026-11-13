package app.brainstorm.ui.board

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brainstorm.R
import app.brainstorm.data.Note
import app.brainstorm.data.NoteColour
import app.brainstorm.theme.Spacing
import app.brainstorm.ui.appViewModelExtras
import kotlin.time.Duration.Companion.milliseconds

private val NOTE_MAX_HEIGHT = 240.dp
private val KEYBOARD_GONE_AFTER = 500.milliseconds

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
    val editing = state.editing

    OnKeyboardHidden(viewModel::keyboardHidden)
    BackHandler(enabled = editing != null, onBack = viewModel::back)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    if (board != null) Text(board.name.ifEmpty { stringResource(R.string.board_name_default) })
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.back()
                            onOpenSettings()
                        },
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                },
            )
        },
    ) { insets ->
        val density = LocalDensity.current
        val viewport = animatedViewport(state.viewport)
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .clipToBounds()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .onSizeChanged {
                        with(
                            density,
                        ) { viewModel.boardResized(BoardSize(it.width.toDp().value, it.height.toDp().value)) }
                    },
        ) {
            ImeProbe(Modifier.matchParentSize())
            if (board != null) {
                BoardTapTarget(viewport, viewModel::tapOnBoard, Modifier.matchParentSize())
                for (note in state.notes) {
                    NoteCard(note, viewport, onMeasured = { viewModel.noteMeasured(note.id, it) })
                }
                if (editing != null) {
                    NoteEditor(
                        field = viewModel.editorText,
                        note = editing,
                        viewport = viewport,
                        onEnter = viewModel::enter,
                        onEnterTyped = viewModel::enterTyped,
                        onMeasured = viewModel::editorMeasured,
                    )
                }
            }
            if (state.showEmptyHint) {
                Text(
                    text = stringResource(R.string.board_empty_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = Spacing.block),
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(Spacing.base),
                modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.base),
            ) {
                if (state.showTipAsk) {
                    TipAskCard(
                        onTip = {
                            viewModel.answerTipAsk()
                            onOpenSupport()
                        },
                        onDecline = viewModel::answerTipAsk,
                    )
                }
                if (state.showAddNote) {
                    FloatingActionButton(onClick = viewModel::plus) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.board_add_note))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnKeyboardHidden(onHidden: () -> Unit) {
    val visible by rememberUpdatedState(WindowInsets.isImeVisible)
    val currentOnHidden by rememberUpdatedState(onHidden)
    LaunchedEffect(Unit) {
        snapshotFlow { visible }.keyboardHides(KEYBOARD_GONE_AFTER).collect { currentOnHidden() }
    }
}

@Composable
private fun animatedViewport(target: BoardViewport): BoardViewport {
    val noOvershoot = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy)
    val panX by animateFloatAsState(target.panX, noOvershoot, label = "panX")
    val panY by animateFloatAsState(target.panY, noOvershoot, label = "panY")
    return BoardViewport(panX, panY, target.zoom)
}

/** Behind every Note, so a tap on a Note or on the tip's card never reaches the Board. */
@Composable
private fun BoardTapTarget(
    viewport: BoardViewport,
    onTap: (BoardPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentViewport by rememberUpdatedState(viewport)
    Box(
        modifier.pointerInput(onTap) {
            // detectTapGestures would also take a drag for a tap, and a drag is phase 2's pan.
            awaitEachGesture {
                val down = awaitFirstDown()
                val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
                onTap(
                    currentViewport.toBoard(
                        BoardPoint(
                            down.position.x
                                .toDp()
                                .value,
                            down.position.y
                                .toDp()
                                .value,
                        ),
                    ),
                )
            }
        },
    )
}

@Composable
private fun NoteCard(
    note: Note,
    viewport: BoardViewport,
    onMeasured: (Float) -> Unit,
) {
    NoteSurface(BoardPoint(note.x, note.y), note.colour, viewport, onMeasured) {
        Text(
            text = note.text,
            style = MaterialTheme.typography.bodyLarge,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(Spacing.tight),
        )
    }
}

@Composable
private fun NoteEditor(
    field: TextFieldState,
    note: NoteInEdit,
    viewport: BoardViewport,
    onEnter: () -> Unit,
    onEnterTyped: () -> Unit,
    onMeasured: (Float) -> Unit,
) {
    val focus = remember { FocusRequester() }
    val currentOnEnterTyped by rememberUpdatedState(onEnterTyped)
    val newlineAsEnter = remember { NewlineAsEnter { currentOnEnterTyped() } }
    val label = stringResource(R.string.note_text)
    NoteSurface(note.position, note.colour, viewport, onMeasured) {
        val textColour = LocalContentColor.current
        BasicTextField(
            state = field,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(Spacing.tight)
                    .focusRequester(focus)
                    .semantics { contentDescription = label },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColour),
            cursorBrush = SolidColor(textColour),
            inputTransformation = newlineAsEnter,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    autoCorrectEnabled = true,
                    imeAction = ImeAction.Next,
                ),
            onKeyboardAction = { onEnter() },
        )
    }
    val keyboard = LocalSoftwareKeyboardController.current
    // A field that already has focus does not bring a hidden keyboard back by itself.
    LaunchedEffect(note.id) {
        focus.requestFocus()
        keyboard?.show()
    }
}

@Composable
private fun NoteSurface(
    position: BoardPoint,
    colour: NoteColour,
    viewport: BoardViewport,
    onMeasured: (Float) -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val onScreen = viewport.toScreen(position)
    val container = colour.containerColor()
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
                }.width(NOTE_WIDTH.dp)
                .heightIn(max = NOTE_MAX_HEIGHT)
                .onSizeChanged { with(density) { onMeasured(it.height.toDp().value) } },
        content = content,
    )
}
