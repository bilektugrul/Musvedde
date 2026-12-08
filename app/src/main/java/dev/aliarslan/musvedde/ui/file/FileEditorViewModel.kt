package dev.aliarslan.musvedde.ui.file

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.aliarslan.musvedde.data.file.FileTooLargeException
import dev.aliarslan.musvedde.data.file.NoWritePermissionException
import dev.aliarslan.musvedde.data.file.NotPlainTextException
import dev.aliarslan.musvedde.data.file.TextFileStore
import dev.aliarslan.musvedde.data.file.TextFormat
import dev.aliarslan.musvedde.data.note.NoteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FileEditorState {
    data object Loading : FileEditorState
    data class Failed(val reason: Reason) : FileEditorState
    data class Ready(val name: String, val dirty: Boolean, val monospace: Boolean, val saving: Boolean) : FileEditorState

    enum class Reason { NOT_TEXT, TOO_LARGE, UNREADABLE }
}

enum class SaveResult { Saved, NeedsSaveAs, Failed }

@HiltViewModel
class FileEditorViewModel @Inject constructor(
    private val store: TextFileStore,
    private val notes: NoteRepository,
) : ViewModel() {

    val text = TextFieldState()

    private data class Opened(val uri: Uri, val name: String, val format: TextFormat, val saved: String)

    private var requested: Uri? = null
    private val opened = MutableStateFlow<Opened?>(null)
    private val failure = MutableStateFlow<FileEditorState.Reason?>(null)
    private val monospace = MutableStateFlow(true)
    private val saving = MutableStateFlow(false)

    val state: StateFlow<FileEditorState> = combine(
        opened, failure, monospace, saving, snapshotFlow { text.text.toString() },
    ) { file, reason, mono, busy, current ->
        when {
            reason != null -> FileEditorState.Failed(reason)
            file == null -> FileEditorState.Loading
            else -> FileEditorState.Ready(file.name, current != file.saved, mono, busy)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FileEditorState.Loading)

    @OptIn(ExperimentalFoundationApi::class)
    fun load(uri: Uri) {
        if (requested == uri) return
        requested = uri
        viewModelScope.launch {
            try {
                val file = store.open(uri)
                text.setTextAndPlaceCursorAtEnd(file.text)
                text.undoState.clearHistory()
                monospace.value = !file.name.endsWith(".txt", ignoreCase = true)
                opened.value = Opened(uri, file.name, file.format, file.text)
            } catch (e: CancellationException) {
                throw e
            } catch (_: NotPlainTextException) {
                failure.value = FileEditorState.Reason.NOT_TEXT
            } catch (_: FileTooLargeException) {
                failure.value = FileEditorState.Reason.TOO_LARGE
            } catch (_: Exception) {
                failure.value = FileEditorState.Reason.UNREADABLE
            }
        }
    }

    suspend fun save(): SaveResult = opened.value?.let { write(it.uri, it.name) } ?: SaveResult.Failed

    suspend fun saveAs(uri: Uri): SaveResult = write(uri, store.name(uri))

    private suspend fun write(uri: Uri, name: String): SaveResult {
        val file = opened.value ?: return SaveResult.Failed
        val content = text.text.toString()
        saving.value = true
        return try {
            store.write(uri, content, file.format)
            opened.update { it?.copy(uri = uri, name = name, saved = content) }
            SaveResult.Saved
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoWritePermissionException) {
            SaveResult.NeedsSaveAs
        } catch (_: Exception) {
            SaveResult.Failed
        } finally {
            saving.value = false
        }
    }

    suspend fun saveToNotes(): Long = notes.create(opened.value?.name.orEmpty(), text.text.toString())

    fun toggleMonospace() = monospace.update { !it }
}
