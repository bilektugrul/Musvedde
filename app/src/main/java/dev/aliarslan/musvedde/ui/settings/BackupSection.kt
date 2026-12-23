package dev.aliarslan.musvedde.ui.settings

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.domain.BackupFrequency
import dev.aliarslan.musvedde.domain.Settings

@Composable
fun BackupSection(
    settings: Settings,
    viewModel: SettingsViewModel,
    backupRunning: Boolean,
    restoring: Boolean,
    onRestore: () -> Unit,
    onDriveSetup: () -> Unit,
) {
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.setBackupFolder(uri)
    }
    val folderName = remember(settings.backupFolderUri) { viewModel.folderName(settings.backupFolderUri) }
    val folderSet = settings.backupFolderUri != null
    ActionRow(
        stringResource(R.string.backup_folder),
        if (folderSet) {
            listOfNotNull(folderName, backupStatus(settings.lastFolderBackupAt, settings.lastFolderBackupError)).joinToString("\n")
        } else {
            stringResource(R.string.backup_folder_none)
        },
        icon = Icons.Outlined.Folder,
        value = stringResource(if (folderSet) R.string.backup_folder_change else R.string.backup_folder_pick),
        failed = folderSet && settings.lastFolderBackupError != null,
    ) { folderPicker.launch(null) }

    var confirmDisconnect by rememberSaveable { mutableStateOf(false) }
    ActionRow(
        stringResource(R.string.backup_drive),
        if (settings.driveEnabled) {
            backupStatus(settings.lastDriveBackupAt, settings.lastDriveBackupError)
        } else {
            stringResource(R.string.backup_drive_none)
        },
        icon = Icons.Outlined.CloudQueue,
        value = stringResource(if (settings.driveEnabled) R.string.drive_disconnect else R.string.drive_setup_connect),
        failed = settings.driveEnabled && settings.lastDriveBackupError != null,
    ) { if (settings.driveEnabled) confirmDisconnect = true else viewModel.connectDrive() }
    if (!settings.driveEnabled) {
        ActionRow(stringResource(R.string.drive_setup_title), stringResource(R.string.drive_setup_summary), onClick = onDriveSetup)
    }
    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text(stringResource(R.string.drive_disconnect_title)) },
            text = { Text(stringResource(R.string.drive_disconnect_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDisconnect = false
                    viewModel.disconnectDrive()
                }) { Text(stringResource(R.string.drive_disconnect)) }
            },
            dismissButton = { TextButton(onClick = { confirmDisconnect = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
    if (folderSet || settings.driveEnabled) {
        Button(
            onClick = viewModel::backupNow,
            enabled = !backupRunning,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp).heightIn(min = 52.dp),
        ) {
            if (backupRunning) CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
            Text(stringResource(R.string.backup_now))
        }
    }

    ChoiceRow(
        title = stringResource(R.string.backup_frequency),
        options = BackupFrequency.entries,
        selected = settings.backupFrequency,
        label = {
            stringResource(
                when (it) {
                    BackupFrequency.OFF -> R.string.frequency_off
                    BackupFrequency.DAILY -> R.string.frequency_daily
                    BackupFrequency.WEEKLY -> R.string.frequency_weekly
                    BackupFrequency.MONTHLY -> R.string.frequency_monthly
                },
            )
        },
        onSelect = { f -> viewModel.update { it.copy(backupFrequency = f) } },
    )
    ChoiceRow(
        title = stringResource(R.string.backup_retention),
        options = viewModel.retentionOptions,
        selected = settings.backupRetention,
        label = { pluralStringResource(R.plurals.backup_retention_value, it, it) },
        onSelect = { n -> viewModel.update { it.copy(backupRetention = n) } },
    )

    SectionHeader(stringResource(R.string.settings_header_restore))
    ActionRow(
        stringResource(R.string.backup_restore),
        stringResource(R.string.backup_restore_summary),
        enabled = !restoring,
        onClick = onRestore,
    )
    val keepPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importKeep(uri)
    }
    ActionRow(stringResource(R.string.keep_import), stringResource(R.string.keep_import_summary), enabled = !restoring) {
        keepPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
    }
}

@Composable
private fun backupStatus(lastAt: Long?, error: String?): String = when {
    error != null -> stringResource(R.string.backup_status_error, error)
    lastAt != null -> stringResource(
        R.string.backup_status_last,
        DateUtils.getRelativeTimeSpanString(lastAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
    )
    else -> stringResource(R.string.backup_status_never)
}

/** One line for the settings home: the newest backup, or what keeps the notes from being backed up. */
@Composable
fun backupSummary(s: Settings): String {
    val folderSet = s.backupFolderUri != null
    if (!folderSet && !s.driveEnabled) return stringResource(R.string.backup_summary_none)
    val failed = (folderSet && s.lastFolderBackupError != null) || (s.driveEnabled && s.lastDriveBackupError != null)
    if (failed) return stringResource(R.string.backup_summary_failed)
    return backupStatus(
        listOfNotNull(s.lastFolderBackupAt.takeIf { folderSet }, s.lastDriveBackupAt.takeIf { s.driveEnabled }).maxOrNull(),
        error = null,
    )
}
