package app.brainstorm.ui.board

import app.brainstorm.data.Board
import app.brainstorm.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardUiStateTest {
    private val board = Board(id = "board")
    private val note = Note(id = "n", boardId = "board", text = "Idea", x = 0f, y = 0f, stackOrder = 0)
    private val editingNew =
        ChainState().reduce(ChainEvent.TapOnBoard("board", BoardPoint(0f, 0f), visibleRight = 400f)).state

    @Test
    fun `an empty Board with nothing edited shows the hint and +`() {
        val state = boardUiState(board, notes = emptyList(), chain = ChainState(), pan = null, tipAsk = false)

        assertTrue(state.showEmptyHint)
        assertTrue(state.showAddNote)
    }

    @Test
    fun `the hint goes once a Note exists, and + stays`() {
        val state = boardUiState(board, notes = listOf(note), chain = ChainState(), pan = null, tipAsk = false)

        assertFalse(state.showEmptyHint)
        assertTrue(state.showAddNote)
    }

    @Test
    fun `neither the hint nor + shows while a Note is edited, even on an empty Board`() {
        val state = boardUiState(board, notes = emptyList(), chain = editingNew, pan = null, tipAsk = false)

        assertFalse(state.showEmptyHint)
        assertFalse(state.showAddNote)
    }

    @Test
    fun `the hint and + wait for the Notes to load`() {
        val state = boardUiState(board, notes = null, chain = ChainState(), pan = null, tipAsk = false)

        assertFalse(state.showEmptyHint)
        assertFalse(state.showAddNote)
    }

    @Test
    fun `nothing is offered before the Board loads`() {
        val state = boardUiState(board = null, notes = emptyList(), chain = ChainState(), pan = null, tipAsk = false)

        assertFalse(state.showEmptyHint)
        assertFalse(state.showAddNote)
    }

    @Test
    fun `a deletion waiting for Undo is offered, while a Note is edited too`() {
        val deleted = ChainState(pendingUndo = "gone")

        assertEquals("gone", boardUiState(board, listOf(note), deleted, pan = null, tipAsk = false).undo)
        assertEquals("gone", boardUiState(board, listOf(note), editingNew.copy(pendingUndo = "gone"), null, false).undo)
        assertNull(boardUiState(board, listOf(note), ChainState(), pan = null, tipAsk = false).undo)
    }

    @Test
    fun `on a short window the app bar hides while a Note is edited, and the Board keeps its place on screen`() {
        val window = BoardWindow(short = true, appBarHeight = 64f, besideRowWidth = 56f)
        val pan = BoardPoint(10f, 100f)

        val editing = boardUiState(board, listOf(note), editingNew, pan, tipAsk = false, window = window)
        val idle = boardUiState(board, listOf(note), ChainState(), pan, tipAsk = false, window = window)

        assertTrue(editing.hideAppBar)
        assertEquals(BoardViewport(10f, 36f, 1f), editing.viewport)
        assertEquals(64f, editing.appBarShift)
        assertFalse(idle.hideAppBar)
        assertEquals(BoardViewport(10f, 100f, 1f), idle.viewport)
        assertEquals(0f, idle.appBarShift)
    }

    @Test
    fun `a tall window keeps the app bar while a Note is edited`() {
        val window = BoardWindow(short = false, appBarHeight = 64f, besideRowWidth = 56f)

        val state = boardUiState(board, listOf(note), editingNew, pan = null, tipAsk = false, window = window)

        assertFalse(state.hideAppBar)
        assertEquals(0f, state.appBarShift)
    }
}
