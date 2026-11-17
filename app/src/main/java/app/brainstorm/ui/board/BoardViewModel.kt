package app.brainstorm.ui.board

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.eventFlow
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brainstorm.MainApplication
import app.brainstorm.data.AppPreferences
import app.brainstorm.data.Board
import app.brainstorm.data.BoardRepository
import app.brainstorm.data.Note
import app.brainstorm.data.NoteColour
import app.brainstorm.data.NoteWriter
import app.brainstorm.theme.Spacing
import app.brainstorm.tip.TipJar
import app.brainstorm.tip.tipAskDue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

private fun viewportOf(
    board: Board?,
    pan: BoardPoint?,
) = BoardViewport(pan?.x ?: board?.panX ?: 0f, pan?.y ?: board?.panY ?: 0f, board?.zoom ?: 1f)

/** [pan] is held as if the app bar were shown, so the bar hiding moves nothing on screen. */
private fun drawnViewport(
    board: Board?,
    pan: BoardPoint?,
    window: BoardWindow,
    editing: Boolean,
): BoardViewport {
    val anchor = viewportOf(board, pan)
    return anchor.copy(panY = anchor.panY - window.appBarShift(editing, anchor.zoom))
}

data class BoardUiState(
    val board: Board? = null,
    val notes: List<Note> = emptyList(),
    val viewport: BoardViewport = BoardViewport(0f, 0f, 1f),
    val appBarShift: Float = 0f,
    val editing: NoteInEdit? = null,
    val hideAppBar: Boolean = false,
    val showTipAsk: Boolean = false,
    val showAddNote: Boolean = false,
    val showEmptyHint: Boolean = false,
    val undo: String? = null,
)

data class NoteInEdit(
    val id: String,
    val position: BoardPoint,
    val colour: NoteColour,
)

/** [notes] is null until loaded: phase-1.md section 8, *Built in D*. */
internal fun boardUiState(
    board: Board?,
    notes: List<Note>?,
    chain: ChainState,
    pan: BoardPoint?,
    tipAsk: Boolean,
    window: BoardWindow = BoardWindow(),
): BoardUiState {
    val edited = chain.editing
    val offered = board != null && notes != null && edited == null
    val viewport = drawnViewport(board, pan, window, edited != null)
    return BoardUiState(
        board = board,
        notes = notes.orEmpty().filter { it.id != edited?.id },
        viewport = viewport,
        appBarShift = window.appBarShift(edited != null, viewport.zoom),
        editing =
            edited?.let { note ->
                NoteInEdit(
                    note.id,
                    note.position,
                    notes?.find { it.id == note.id }?.colour ?: NoteColour.DEFAULT,
                )
            },
        hideAppBar = window.hidesAppBar(edited != null),
        showTipAsk = tipAsk && edited == null,
        showAddNote = offered,
        showEmptyHint = offered && notes?.isEmpty() == true,
        undo = chain.pendingUndo,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class BoardViewModel(
    private val repository: BoardRepository,
    private val preferences: AppPreferences,
    private val tipJar: TipJar,
    private val installedAt: Instant,
    noteWriter: NoteWriter,
    appLifecycle: Lifecycle,
) : ViewModel() {
    private val openBoardId = MutableStateFlow<String?>(null)
    private val editor = TravellingEditor(noteWriter::send)
    val editorText: TextFieldState get() = editor.field

    private val board =
        openBoardId
            .filterNotNull()
            .flatMapLatest(repository::observeBoard)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val notes =
        openBoardId
            .filterNotNull()
            .flatMapLatest(repository::observeNotes)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // In memory only: phase-1.md, "What is in, and what is deliberately not".
    private val pan = MutableStateFlow<BoardPoint?>(null)
    private val window = MutableStateFlow(BoardWindow())
    private var boardSize: BoardSize? = null
    private var boardSizeWithoutAppBar = false
    private var editorHeight: Float? = null
    private var editingRow = BoardSize(0f, 0f)
    private var snackbarHeight = 0f
    private val measuredHeights = mutableMapOf<String, Float>()

    private val tipAskDueNow =
        combine(preferences.tipAsked, repository.observeLiveNoteCount()) { asked, notes ->
            tipAskDue(asked, notes, installedAt, Instant.now())
        }

    // Nothing is asked for that Play will not sell.
    private val tipAskAnswerable = combine(tipAskDueNow, tipJar.offers) { due, offers -> due && offers.isNotEmpty() }

    val state: StateFlow<BoardUiState> =
        combine(board, notes, editor.state, combine(pan, window, ::Pair), tipAskAnswerable) {
            board,
            notes,
            chain,
            (pan, window),
            tipAsk,
            ->
            boardUiState(board, notes, chain, pan, tipAsk, window)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BoardUiState())

    init {
        viewModelScope.launch { openBoardId.value = repository.boardToOpen().id }
        // Prices are fetched only once the ask could be shown; settling tips binds Play anyway.
        viewModelScope.launch { if (tipAskDueNow.first()) tipJar.refresh() }
        viewModelScope.launch { snapshotFlow { editor.field.text.toString() }.collect { editor.saveTyped() } }
        // The app's ON_STOP, not the screen's: phase-1.md section 7.
        viewModelScope.launch {
            appLifecycle.eventFlow.filter { it == Lifecycle.Event.ON_STOP }.collect { editor.closeUndoWindow() }
        }
    }

    // Back finishes the Activity before the app's ON_STOP arrives; a rotation never clears the ViewModel.
    override fun onCleared() = editor.closeUndoWindow()

    fun answerTipAsk() {
        viewModelScope.launch { preferences.markTipAsked() }
    }

    fun tapOnBoard(point: BoardPoint) {
        val boardId = board.value?.id ?: return
        carry(ChainEvent.TapOnBoard(boardId, point, visibleRight()))
    }

    fun plus() {
        val boardId = board.value?.id ?: return
        val size = box() ?: return
        carry(ChainEvent.Plus(boardId, viewport().visibleCentre(size), occupied(), visibleRight()))
    }

    fun enter() = carry(ChainEvent.Enter(occupied(), visibleRight()))

    /** Posted, never immediate: the newline fallback reports from inside the field's edit. */
    fun enterTyped() {
        viewModelScope.launch(Dispatchers.Main) { enter() }
    }

    fun back() = carry(ChainEvent.Back)

    fun tapOnNote(note: Note) = carry(ChainEvent.TapOnNote(note))

    fun delete() = carry(ChainEvent.Delete)

    fun undo(noteId: String) = carry(ChainEvent.Undo(noteId))

    fun undoWindowClosed(noteId: String) = carry(ChainEvent.UndoWindowClosed(noteId))

    fun editedNoteId(): String? =
        editor.state.value.editing
            ?.id

    fun keyboardHidden(whileEditing: String?) = carry(ChainEvent.KeyboardHidden(whileEditing))

    fun windowChanged(changed: BoardWindow) {
        window.value = changed
        panToEdited()
    }

    fun boardResized(
        size: BoardSize,
        withoutAppBar: Boolean,
    ) {
        boardSize = size
        boardSizeWithoutAppBar = withoutAppBar
        panToEdited()
    }

    fun noteMeasured(
        id: String,
        height: Float,
    ) {
        measuredHeights[id] = height
    }

    fun editorMeasured(height: Float) {
        editorHeight = height
        editor.state.value.editing
            ?.let { measuredHeights[it.id] = height }
        panToEdited()
    }

    fun editingRowMeasured(size: BoardSize) {
        editingRow = size
        panToEdited()
    }

    fun snackbarMeasured(height: Float) {
        snackbarHeight = height
        panToEdited()
    }

    private fun carry(event: ChainEvent) {
        editor.carry(event)
        panToEdited()
    }

    private fun editing() = editor.state.value.editing != null

    private fun viewport() = drawnViewport(board.value, pan.value, window.value, editing())

    /** The box as it is now: a resize can arrive a frame after the app bar shows or hides. */
    private fun box(): BoardSize? {
        val measured = boardSize ?: return null
        val bar = window.value.appBarHeight
        val hidden = window.value.hidesAppBar(editing())
        val growth = (if (hidden) bar else 0f) - (if (boardSizeWithoutAppBar) bar else 0f)
        return measured.copy(height = measured.height + growth)
    }

    private fun visibleRight(): Float {
        val measuredRow = if (editing()) editingRow.width else 0f
        return viewport().chainRowEnd(boardSize?.width ?: 0f, window.value, measuredRow)
    }

    private fun editedRect(note: EditedNote): BoardRect {
        val (x, y) = note.position
        return BoardRect(x, y, x + NOTE_WIDTH, y + (editorHeight ?: SLOT_HEIGHT))
    }

    private fun occupied(): List<BoardRect> {
        val edited = editor.state.value.editing
        val others =
            notes.value
                .orEmpty()
                .filter { it.id != edited?.id }
                .map { noteRect(it, measuredHeights) }
        return others + listOfNotNull(edited?.let(::editedRect))
    }

    private fun panToEdited() {
        val edited = editor.state.value.editing ?: return
        val size = box() ?: return
        val beside = window.value.hidesAppBar(editing = true)
        val withRow = editedRect(edited).withEditingRow(editingRow, beside)
        val uncovered = size.copy(height = size.height - snackbarHeight)
        val margin = if (beside) Spacing.tight else Spacing.base
        val viewport = viewport()
        val shown = viewport.panToShow(withRow, uncovered, margin.value)
        val shift = window.value.appBarShift(editing = true, viewport.zoom)
        pan.value = BoardPoint(shown.panX, shown.panY + shift)
    }

    companion object {
        val Factory: ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app = this[APPLICATION_KEY] as MainApplication
                    BoardViewModel(
                        app.container.boards,
                        app.container.preferences,
                        app.container.tipJar,
                        app.container.installedAt,
                        app.container.noteWriter,
                        ProcessLifecycleOwner.get().lifecycle,
                    )
                }
            }
    }
}
