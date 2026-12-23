package dev.aliarslan.musvedde.ui.settings

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.ui.lock.BackupPinDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCategoryScreen(
    category: SettingsCategory,
    onBack: () -> Unit,
    onOpen: (SettingsCategory) -> Unit,
    item: SettingsItem? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val backupRunning by viewModel.backupRunning.collectAsStateWithLifecycle()
    val restoring by viewModel.restoring.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val context = LocalContext.current
    var showRestore by rememberSaveable { mutableStateOf(false) }
    var showDriveSetup by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        viewModel.onDriveConsentResult(it.data)
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.DriveConsent ->
                    consentLauncher.launch(IntentSenderRequest.Builder(event.pendingIntent.intentSender).build())
                SettingsEvent.DriveConnected -> snackbar.showSnackbar(resources.getString(R.string.drive_connected))
                is SettingsEvent.DriveFailed -> {
                    val result = snackbar.showSnackbar(
                        resources.getString(R.string.drive_failed, event.message),
                        actionLabel = resources.getString(R.string.drive_setup_how),
                        withDismissAction = true,
                    )
                    if (result == SnackbarResult.ActionPerformed) showDriveSetup = true
                }
                is SettingsEvent.Restored ->
                    snackbar.showSnackbar(resources.getQuantityString(R.plurals.restore_done, event.count, event.count))
                is SettingsEvent.RestoreFailed -> snackbar.showSnackbar(resources.getString(R.string.restore_failed, event.message))
                is SettingsEvent.KeepImported ->
                    snackbar.showSnackbar(resources.getQuantityString(R.plurals.keep_imported, event.count, event.count))
            }
        }
    }

    val title = stringResource(category.title)
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        val s = settings ?: return@Scaffold
        CompositionLocalProvider(LocalHighlightedSetting provides item?.let { stringResource(it.title) }) {
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                when (category) {
                    SettingsCategory.GENERAL -> GeneralSection(s, viewModel::update)
                    SettingsCategory.APPEARANCE -> AppearanceSection(s, viewModel::update, onMonet = { onOpen(SettingsCategory.MONET) })
                    SettingsCategory.MONET -> MonetSection(s, viewModel::update)
                    SettingsCategory.EDITOR -> EditorSection(s, viewModel::update)
                    SettingsCategory.SECURITY -> SecuritySection()
                    SettingsCategory.WEB_EDITOR -> WebEditorSection()
                    SettingsCategory.BACKUP -> BackupSection(
                        settings = s,
                        viewModel = viewModel,
                        backupRunning = backupRunning,
                        restoring = restoring,
                        onRestore = { showRestore = true },
                        onDriveSetup = { showDriveSetup = true },
                    )
                    SettingsCategory.ABOUT -> {
                        AboutSection()
                        DeveloperSection()
                    }
                    SettingsCategory.STORAGE, SettingsCategory.ERROR_LOG -> Unit
                }
                if (category.reset(s) != null) {
                    HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    ActionRow(stringResource(R.string.settings_reset_category), icon = Icons.Outlined.RestartAlt) { confirmReset = true }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            text = { Text(stringResource(R.string.settings_reset_category_confirm, title)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    viewModel.resetCategory(category)
                    if (category == SettingsCategory.GENERAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
                    }
                }) { Text(stringResource(R.string.settings_reset_category)) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
    if (showDriveSetup) {
        DriveSetupDialog(onConnect = viewModel::connectDrive, onDismiss = { showDriveSetup = false })
    }
    if (showRestore) {
        RestoreDialog(viewModel = viewModel, onDismiss = { showRestore = false })
    }
    val backupPinRequest by viewModel.backupPinRequest.collectAsStateWithLifecycle()
    backupPinRequest?.let { wrong ->
        BackupPinDialog(wrongPin = wrong, onPin = viewModel::restoreWithPin, onDismiss = viewModel::cancelBackupPin)
    }
}
