package dev.aliarslan.musvedde.ui.file

import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SaveAs
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.aliarslan.musvedde.MainActivity
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.domain.Settings
import dev.aliarslan.musvedde.ui.theme.fontFamily
import kotlinx.coroutines.launch

private const val SHARE_TEXT_LIMIT = 100_000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileEditorScreen(viewModel: FileEditorViewModel, settings: Settings, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var askToSave by remember { mutableStateOf(false) }
    var closeAfterSave by remember { mutableStateOf(false) }
    val ready = state as? FileEditorState.Ready

    val savedMessage = stringResource(R.string.file_saved)
    val failedMessage = stringResource(R.string.file_save_failed)
    val noPermissionMessage = stringResource(R.string.file_no_write_permission)
    val savedToNotesMessage = stringResource(R.string.file_saved_to_notes)
    val openNoteAction = stringResource(R.string.file_open_note)

    fun afterSave(result: SaveResult, close: Boolean, saveAs: () -> Unit) {
        when (result) {
            SaveResult.Saved -> if (close) onClose() else scope.launch { snackbar.showSnackbar(savedMessage) }
            SaveResult.NeedsSaveAs -> {
                closeAfterSave = close
                scope.launch { snackbar.showSnackbar(noPermissionMessage) }
                saveAs()
            }
            SaveResult.Failed -> scope.launch { snackbar.showSnackbar(failedMessage) }
        }
    }

    val createDocument = rememberLauncherForActivityResult(
        object : ActivityResultContracts.CreateDocument("*/*") {
            override fun createIntent(context: Context, input: String): Intent =
                super.createIntent(context, input).setType(mimeTypeOf(input))
        },
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (viewModel.saveAs(uri)) {
                SaveResult.Saved -> if (closeAfterSave) onClose() else snackbar.showSnackbar(savedMessage)
                else -> snackbar.showSnackbar(failedMessage)
            }
            closeAfterSave = false
        }
    }
    val launchSaveAs: () -> Unit = { ready?.let { createDocument.launch(it.name) } }

    fun save(close: Boolean) = scope.launch { afterSave(viewModel.save(), close, launchSaveAs) }

    val back = { if (ready?.dirty == true) askToSave = true else onClose() }
    BackHandler(enabled = ready?.dirty == true) { askToSave = true }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    if (ready != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                ready.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (ready.dirty) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (ready != null) {
                        FileEditorActions(
                            text = viewModel.text,
                            ready = ready,
                            onSave = { save(close = false) },
                            onSaveAs = launchSaveAs,
                            onSaveToNotes = {
                                scope.launch {
                                    val id = viewModel.saveToNotes()
                                    val result = snackbar.showSnackbar(savedToNotesMessage, openNoteAction, withDismissAction = true)
                                    if (result == SnackbarResult.ActionPerformed) {
                                        context.startActivity(MainActivity.openNoteIntent(context, id))
                                    }
                                }
                            },
                            onShare = {
                                val text = viewModel.text.text.toString()
                                val send = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_SUBJECT, ready.name)
                                if (text.length <= SHARE_TEXT_LIMIT) {
                                    send.setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                                } else {
                                    send.setType(mimeTypeOf(ready.name))
                                        .putExtra(Intent.EXTRA_STREAM, activity?.intent?.data)
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(send, null))
                            },
                            onToggleMonospace = viewModel::toggleMonospace,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            when (val current = state) {
                FileEditorState.Loading -> Unit
                is FileEditorState.Failed -> Text(
                    stringResource(
                        when (current.reason) {
                            FileEditorState.Reason.NOT_TEXT -> R.string.file_not_text
                            FileEditorState.Reason.TOO_LARGE -> R.string.file_too_large
                            FileEditorState.Reason.UNREADABLE -> R.string.file_unreadable
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                )
                is FileEditorState.Ready -> FileBody(viewModel.text, settings, current.monospace)
            }
        }
    }

    if (askToSave) {
        AlertDialog(
            onDismissRequest = { askToSave = false },
            title = { Text(stringResource(R.string.file_discard_title)) },
            confirmButton = {
                TextButton(onClick = {
                    askToSave = false
                    save(close = true)
                }) { Text(stringResource(R.string.file_discard_save)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { askToSave = false }) { Text(stringResource(R.string.file_discard_cancel)) }
                    TextButton(onClick = {
                        askToSave = false
                        onClose()
                    }) { Text(stringResource(R.string.file_discard_dont_save)) }
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileEditorActions(
    text: TextFieldState,
    ready: FileEditorState.Ready,
    onSave: () -> Unit,
    onSaveAs: () -> Unit,
    onSaveToNotes: () -> Unit,
    onShare: () -> Unit,
    onToggleMonospace: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    IconButton(onClick = { text.undoState.undo() }, enabled = text.undoState.canUndo) {
        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = stringResource(R.string.action_undo))
    }
    IconButton(onClick = { text.undoState.redo() }, enabled = text.undoState.canRedo) {
        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = stringResource(R.string.action_redo))
    }
    IconButton(onClick = onSave, enabled = ready.dirty && !ready.saving) {
        Icon(Icons.Outlined.Save, contentDescription = stringResource(R.string.file_save))
    }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.file_save_as)) },
                leadingIcon = { Icon(Icons.Outlined.SaveAs, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onSaveAs()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.file_save_to_notes)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onSaveToNotes()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.file_share)) },
                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onShare()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.file_monospace)) },
                trailingIcon = { if (ready.monospace) Icon(Icons.Outlined.Check, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onToggleMonospace()
                },
            )
        }
    }
}

@Composable
private fun FileBody(text: TextFieldState, settings: Settings, monospace: Boolean) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val style = remember(settings, monospace, onSurface) {
        TextStyle(
            color = onSurface,
            fontFamily = if (monospace) FontFamily.Monospace else settings.editorFont.fontFamily(),
            fontSize = settings.editorFontSizeSp.sp,
            lineHeight = settings.editorLineHeight.em,
        )
    }
    BasicTextField(
        state = text,
        textStyle = style,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        lineLimits = TextFieldLineLimits.MultiLine(),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

private fun mimeTypeOf(name: String): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
        ?: "application/octet-stream"
