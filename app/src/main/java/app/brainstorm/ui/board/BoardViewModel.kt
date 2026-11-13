package app.brainstorm.ui.board

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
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

data class BoardUiState(
    val board: Board? = null,
    val notes: List<Note> = emptyList(),
    val viewport: BoardViewport = BoardViewport(0f, 0f, 1f),
    val editing: NoteInEdit? = null,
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
): BoardUiState {
    val edited = chain.editing
    val offered = board != null && notes != null && edited == null
    return BoardUiState(
        board = board,
        notes = notes.orEmpty().filter { it.id != edited?.id },
        viewport = viewportOf(board, pan),
        editing =
            edited?.let { note ->
                NoteInEdit(
                    note.id,
                    note.position,
                    notes?.find { it.id == note.id }?.colour ?: NoteColour.DEFAULT,
                )
            },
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
    private val appLifecycle: Lifecycle,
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
    private var boardSize: BoardSize? = null
    private var editorHeight: Float? = null
    private var editingRowHeight = 0f
    private var snackbarHeight = 0f
    private val measuredHeights = mutableMapOf<String, Float>()

    private val tipAskDueNow =
        combine(preferences.tipAsked, repository.observeLiveNoteCount()) { asked, notes ->
            tipAskDue(asked, notes, installedAt, Instant.now())
        }

    // Nothing is asked for that Play will not sell.
    private val tipAskAnswerable = combine(tipAskDueNow, tipJar.offers) { due, offers -> due && offers.isNotEmpty() }

    val state: StateFlow<BoardUiState> =
        combine(board, notes, editor.state, pan, tipAskAnswerable, ::boardUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BoardUiState())

    // The app's ON_STOP, not the screen's: a rotation stops the Activity without leaving the app (ADR-0010).
    private val closeUndoWindowInBackground =
        object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                editor.state.value.pendingUndo
                    ?.let(::undoWindowClosed)
            }
        }

    init {
        viewModelScope.launch { openBoardId.value = repository.boardToOpen().id }
        // Prices are fetched only once the ask could be shown; settling tips binds Play anyway.
        viewModelScope.launch { if (tipAskDueNow.first()) tipJar.refresh() }
        viewModelScope.launch { snapshotFlow { editor.field.text.toString() }.collect { editor.saveTyped() } }
        appLifecycle.addObserver(closeUndoWindowInBackground)
    }

    override fun onCleared() {
        appLifecycle.removeObserver(closeUndoWindowInBackground)
    }

    fun answerTipAsk() {
        viewModelScope.launch { preferences.markTipAsked() }
    }

    fun tapOnBoard(point: BoardPoint) {
        val boardId = board.value?.id ?: return
        carry(ChainEvent.TapOnBoard(boardId, point, visibleRight()))
    }

    fun plus() {
        val boardId = board.value?.id ?: return
        val size = boardSize ?: return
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

    fun boardResized(size: BoardSize) {
        boardSize = size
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

    fun editingRowMeasured(height: Float) {
        editingRowHeight = height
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

    private fun viewport() = viewportOf(board.value, pan.value)

    private fun visibleRight(): Float {
        val viewport = viewport()
        return viewport.panX + (boardSize?.width ?: 0f) / viewport.zoom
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
        val size = boardSize ?: return
        val withRow = editedRect(edited).let { it.copy(bottom = it.bottom + editingRowHeight) }
        val uncovered = size.copy(height = size.height - snackbarHeight)
        val shown = viewport().panToShow(withRow, uncovered, Spacing.base.value)
        pan.value = BoardPoint(shown.panX, shown.panY)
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
