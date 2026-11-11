package app.brainstorm.data

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import java.io.File

/**
 * Folds the write-ahead log into [databaseFile], so the file alone holds every committed write
 * (ADR-0005). `TRUNCATE`, because a `PASSIVE` checkpoint gives up quietly when a reader is in the
 * way. Its own connection, because the backup agent runs without Room.
 */
fun checkpointWal(databaseFile: File) {
    if (!databaseFile.isFile) return
    try {
        SQLiteDatabase
            .openDatabase(databaseFile.path, null, SQLiteDatabase.OPEN_READWRITE)
            .use { database ->
                database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            }
    } catch (_: SQLiteException) {
        // The backup still carries everything committed before the last checkpoint.
    }
}
