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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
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
private val SHORT_WINDOW = 480.dp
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

    OnKeyboardHidden(viewModel::editedNoteId, viewModel::keyboardHidden)
    BackHandler(enabled = editing != null, onBack = viewModel::back)
    val snackbarHostState = remember { SnackbarHostState() }
    UndoSnackbar(state.undo, snackbarHostState, viewModel::undo, viewModel::undoWindowClosed)
    val window = boardWindow()
    LaunchedEffect(window) { viewModel.windowChanged(window) }
    val undoInRow = state.hideAppBar && snackbarHostState.currentSnackbarData != null
    val currentUndoInRow by rememberUpdatedState(undoInRow)
    val lastInRow = remember { mutableStateOf<SnackbarData?>(null) }
    SideEffect { if (undoInRow) lastInRow.value = snackbarHostState.currentSnackbarData }
    val undoFromRow: () -> Unit = { snackbarHostState.currentSnackbarData?.performAction() }

    Scaffold(
        modifier = modifier,
        topBar = {
            if (!state.hideAppBar) {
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
            }
        },
        contentWindowInsets =
            ScaffoldDefaults.contentWindowInsets.union(WindowInsets.displayCutout.only(WindowInsetsSides.Top)),
    ) { insets ->
        val density = LocalDensity.current
        val viewport = animatedViewport(state.viewport, state.appBarShift)
        val withoutAppBar = state.hideAppBar
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .clipToBounds()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .onSizeChanged {
                        val size = with(density) { BoardSize(it.width.toDp().value, it.height.toDp().value) }
                        viewModel.boardResized(size, withoutAppBar)
                    },
        ) {
            ImeProbe(Modifier.matchParentSize())
            if (board != null) {
                BoardTapTarget(viewport, viewModel::tapOnBoard, Modifier.matchParentSize())
                for (note in state.notes) {
                    NoteCard(
                        note,
                        viewport,
                        onTap = { viewModel.tapOnNote(note) },
                        onMeasured = { viewModel.noteMeasured(note.id, it) },
                    )
                }
                if (editing != null) {
                    NoteEditor(
                        field = viewModel.editorText,
                        note = editing,
                        viewport = viewport,
                        rowBeside = state.hideAppBar,
                        onUndo = if (undoInRow) undoFromRow else null,
                        onEnter = viewModel::enter,
                        onEnterTyped = viewModel::enterTyped,
                        onDelete = viewModel::delete,
                        onMeasured = viewModel::editorMeasured,
                        onRowMeasured = viewModel::editingRowMeasured,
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
                modifier = Modifier.align(Alignment.BottomEnd).fillMaxWidth().padding(Spacing.base),
            ) {
                // Kept composed while Undo is in the Editing row: the host owns the undo window's timer.
                SnackbarHost(
                    snackbarHostState,
                    Modifier.fillMaxWidth().onSizeChanged {
                        val height = with(density) { it.height.toDp().value }
                        viewModel.snackbarMeasured(if (height > 0f) height + Spacing.base.value else 0f)
                    },
                ) { data ->
                    // Undone or timed out from the row, it would otherwise flash in while it fades out.
                    val fadingFromRow = data != snackbarHostState.currentSnackbarData && data == lastInRow.value
                    if (!currentUndoInRow && !fadingFromRow) Snackbar(data)
                }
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
private fun OnKeyboardHidden(
    editedNoteId: () -> String?,
    onHidden: (whileEditing: String?) -> Unit,
) {
    val visible by rememberUpdatedState(WindowInsets.isImeVisible)
    val currentEditedNoteId by rememberUpdatedState(editedNoteId)
    val currentOnHidden by rememberUpdatedState(onHidden)
    LaunchedEffect(Unit) {
        snapshotFlow { visible }
            .keyboardHides(KEYBOARD_GONE_AFTER) { currentEditedNoteId() }
            .collect { currentOnHidden(it) }
    }
}

// A cancelled `showSnackbar` is not a dismissal: phase-1.md section 7.
@Composable
private fun UndoSnackbar(
    noteId: String?,
    snackbarHostState: SnackbarHostState,
    onUndo: (String) -> Unit,
    onClosed: (String) -> Unit,
) {
    val message = stringResource(R.string.note_deleted)
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(noteId, message, undo) {
        if (noteId == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) onUndo(noteId) else onClosed(noteId)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun boardWindow(): BoardWindow {
    val height =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    return BoardWindow(
        short = height < SHORT_WINDOW,
        appBarHeight = TopAppBarDefaults.TopAppBarExpandedHeight.value,
        besideRowWidth = (Spacing.tight + LocalMinimumInteractiveComponentSize.current).value,
    )
}

/** The app bar's shift is left out of the spring, so the Board under the finger does not move when it hides. */
@Composable
private fun animatedViewport(
    target: BoardViewport,
    appBarShift: Float,
): BoardViewport {
    val noOvershoot = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy)
    val panX by animateFloatAsState(target.panX, noOvershoot, label = "panX")
    val panY by animateFloatAsState(target.panY + appBarShift, noOvershoot, label = "panY")
    return BoardViewport(panX, panY - appBarShift, target.zoom)
}

/** Behind every Note, so a tap on a Note or on the tip's card never reaches the Board. */
@Composable
private fun BoardTapTarget(
    viewport: BoardViewport,
    onTap: (BoardPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val currentViewport by rememberUpdatedState(viewport)
    val currentOnTap by rememberUpdatedState(onTap)
    Box(
        modifier.tapsOnly { at ->
            with(density) { currentOnTap(currentViewport.toBoard(BoardPoint(at.x.toDp().value, at.y.toDp().value))) }
        },
    )
}

/** detectTapGestures would also take a drag for a tap, and a drag is phase 2's pan. */
private fun Modifier.tapsOnly(onTap: (Offset) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val up = waitForUpOrCancellation() ?: return@awaitEachGesture
            if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
            onTap(down.position)
        }
    }

@Composable
private fun NoteCard(
    note: Note,
    viewport: BoardViewport,
    onTap: () -> Unit,
    onMeasured: (Float) -> Unit,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    NoteSurface(
        note.colour,
        onMeasured,
        Modifier
            .onBoard(BoardPoint(note.x, note.y), viewport)
            .tapsOnly { currentOnTap() }
            .semantics(mergeDescendants = true) {
                onClick {
                    currentOnTap()
                    true
                }
            },
    ) {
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
    rowBeside: Boolean,
    onUndo: (() -> Unit)?,
    onEnter: () -> Unit,
    onEnterTyped: () -> Unit,
    onDelete: () -> Unit,
    onMeasured: (Float) -> Unit,
    onRowMeasured: (BoardSize) -> Unit,
) {
    val focus = remember { FocusRequester() }
    val currentOnEnterTyped by rememberUpdatedState(onEnterTyped)
    val newlineAsEnter = remember { NewlineAsEnter { currentOnEnterTyped() } }
    val label = stringResource(R.string.note_text)
    NoteAndRow(rowBeside, Modifier.onBoard(note.position, viewport)) {
        NoteSurface(note.colour, onMeasured) {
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
        EditingRow(onDelete, onUndo, onRowMeasured, if (rowBeside) rowGapBeside else rowGapUnder)
    }
    val keyboard = LocalSoftwareKeyboardController.current
    // A field that already has focus does not bring a hidden keyboard back by itself.
    LaunchedEffect(note.id) {
        focus.requestFocus()
        keyboard?.show()
    }
}

private val rowGapUnder = PaddingValues(top = Spacing.tight)
private val rowGapBeside = PaddingValues(start = Spacing.tight)

/** One layout for both places, so the text field keeps its focus if the row moves mid-edit. */
@Composable
private fun NoteAndRow(
    rowBeside: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val (note, row) = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val width = if (rowBeside) note.width + row.width else maxOf(note.width, row.width)
        val height = if (rowBeside) maxOf(note.height, row.height) else note.height + row.height
        layout(width, height) {
            note.placeRelative(0, 0)
            if (rowBeside) row.placeRelative(note.width, 0) else row.placeRelative(0, note.height)
        }
    }
}

@Composable
private fun EditingRow(
    onDelete: () -> Unit,
    onUndo: (() -> Unit)?,
    onMeasured: (BoardSize) -> Unit,
    gap: PaddingValues,
) {
    val density = LocalDensity.current
    Row(
        Modifier
            .onSizeChanged { with(density) { onMeasured(BoardSize(it.width.toDp().value, it.height.toDp().value)) } }
            .padding(gap),
        horizontalArrangement = Arrangement.spacedBy(Spacing.tight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.note_delete))
        }
        if (onUndo != null) UndoButton(onUndo)
    }
}

/** The undo snackbar's action, detached into the Editing row while the app bar is hidden (ADR-0010). */
@Composable
private fun UndoButton(onUndo: () -> Unit) {
    val undo = stringResource(R.string.action_undo)
    val announced = stringResource(R.string.note_deleted) + ", " + undo
    TextButton(
        onClick = onUndo,
        colors =
            ButtonDefaults.textButtonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inversePrimary,
            ),
        modifier =
            Modifier.semantics {
                contentDescription = announced
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        Text(undo)
    }
}

private fun Modifier.onBoard(
    position: BoardPoint,
    viewport: BoardViewport,
): Modifier {
    val onScreen = viewport.toScreen(position)
    return offset { IntOffset(onScreen.x.dp.roundToPx(), onScreen.y.dp.roundToPx()) }
        .graphicsLayer {
            scaleX = viewport.zoom
            scaleY = viewport.zoom
            transformOrigin = TransformOrigin(0f, 0f)
        }
}

@Composable
private fun NoteSurface(
    colour: NoteColour,
    onMeasured: (Float) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val container = colour.containerColor()
    Surface(
        color = container,
        contentColor = contentColorFor(container),
        shape = MaterialTheme.shapes.small,
        shadowElevation = 1.dp,
        modifier =
            modifier
                .width(NOTE_WIDTH.dp)
                .heightIn(max = NOTE_MAX_HEIGHT)
                .onSizeChanged { with(density) { onMeasured(it.height.toDp().value) } },
        content = content,
    )
}
