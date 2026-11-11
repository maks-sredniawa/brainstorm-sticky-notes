package app.brainstorm.ui.board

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
import app.brainstorm.tip.TipJar
import app.brainstorm.tip.tipAskDue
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

data class BoardUiState(
    val board: Board? = null,
    val notes: List<Note> = emptyList(),
    val showTipAsk: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BoardViewModel(
    private val repository: BoardRepository,
    private val preferences: AppPreferences,
    private val tipJar: TipJar,
    private val installedAt: Instant,
) : ViewModel() {
    private val openBoardId = MutableStateFlow<String?>(null)

    private val tipAskDueNow =
        combine(preferences.tipAsked, repository.observeLiveNoteCount()) { asked, notes ->
            tipAskDue(asked, notes, installedAt, Instant.now())
        }

    val state: StateFlow<BoardUiState> =
        openBoardId
            .filterNotNull()
            .flatMapLatest { id ->
                combine(
                    repository.observeBoard(id),
                    repository.observeNotes(id),
                    tipAskDueNow,
                    tipJar.offers,
                ) { board, notes, tipDue, offers ->
                    // Nothing is asked for that Play will not sell.
                    BoardUiState(board, notes, showTipAsk = tipDue && offers.isNotEmpty())
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BoardUiState())

    init {
        viewModelScope.launch { openBoardId.value = repository.boardToOpen().id }
        // Prices are fetched only once the ask could be shown; settling tips binds Play anyway.
        viewModelScope.launch { if (tipAskDueNow.first()) tipJar.refresh() }
    }

    fun answerTipAsk() {
        viewModelScope.launch { preferences.markTipAsked() }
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
                    )
                }
            }
    }
}
