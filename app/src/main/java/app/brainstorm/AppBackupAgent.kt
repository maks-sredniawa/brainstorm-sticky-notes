package app.brainstorm

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.ParcelFileDescriptor
import app.brainstorm.data.APP_DATABASE_FILE
import app.brainstorm.data.checkpointWal

/**
 * Platform Auto Backup, with the write-ahead log folded into the database first (ADR-0005). The
 * file set is the platform's, narrowed by `backup_rules.xml` and `data_extraction_rules.xml`.
 *
 * The system starts the process for a backup with the base `Application`, not [MainApplication],
 * so nothing here may reach for `app.container`.
 */
class AppBackupAgent : BackupAgent() {
    override fun onFullBackup(data: FullBackupDataOutput) {
        checkpointWal(getDatabasePath(APP_DATABASE_FILE))
        super.onFullBackup(data)
    }

    /** Never called while the manifest says `fullBackupOnly="true"`. */
    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?,
    ) = Unit
}
