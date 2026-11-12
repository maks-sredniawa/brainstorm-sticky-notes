package app.brainstorm.data

sealed interface NoteWrite {
    data class Save(
        val id: String,
        val boardId: String,
        val x: Float,
        val y: Float,
        val text: String,
    ) : NoteWrite

    data class SoftDelete(
        val id: String,
    ) : NoteWrite

    data class Restore(
        val id: String,
    ) : NoteWrite

    data class HardDelete(
        val id: String,
    ) : NoteWrite
}
