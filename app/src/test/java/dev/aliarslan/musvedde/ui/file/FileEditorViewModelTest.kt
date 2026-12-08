package dev.aliarslan.musvedde.ui.file

import android.net.Uri
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import dev.aliarslan.musvedde.data.db.MusveddeDatabase
import dev.aliarslan.musvedde.data.db.inMemoryDatabase
import dev.aliarslan.musvedde.data.file.TextFileStore
import dev.aliarslan.musvedde.data.note.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FileEditorViewModelTest {
    @get:Rule val tmp = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()
    private lateinit var db: MusveddeDatabase
    private lateinit var notes: NoteRepository
    private lateinit var store: TextFileStore

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        db = inMemoryDatabase(dispatcher)
        notes = NoteRepository(db, clock = { 1L }, io = dispatcher)
        store = TextFileStore(ApplicationProvider.getApplicationContext(), dispatcher)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun file(name: String, content: String) = tmp.newFile(name).apply { writeText(content) }

    private fun FileEditorViewModel.edit(text: String) {
        this.text.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    private fun uri(file: File) = Uri.parse(file.toURI().toString())

    private fun TestScope.settle() {
        advanceUntilIdle()
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
    }

    private fun FileEditorViewModel.ready() = state.value as FileEditorState.Ready

    @Test
    fun savingWritesTheEditedText() = runTest(dispatcher) {
        val f = file("config.json", "{\r\n  \"a\": 1\r\n}\r\n")
        val vm = FileEditorViewModel(store, notes)
        vm.load(uri(f))
        settle()
        assertThat(vm.text.text.toString()).isEqualTo("{\n  \"a\": 1\n}\n")

        vm.edit("{\n  \"a\": 2\n}\n")
        assertThat(vm.save()).isEqualTo(SaveResult.Saved)
        settle()

        assertThat(f.readText()).isEqualTo("{\r\n  \"a\": 2\r\n}\r\n")
        assertThat(vm.ready().dirty).isFalse()
    }

    @Test
    fun dirtyFollowsTheText() = runTest(dispatcher) {
        val vm = FileEditorViewModel(store, notes)
        vm.load(uri(file("a.js", "let x = 1\n")))
        settle()
        assertThat(vm.ready().dirty).isFalse()

        vm.edit("let x = 2\n")
        settle()
        assertThat(vm.ready().dirty).isTrue()

        vm.edit("let x = 1\n")
        settle()
        assertThat(vm.ready().dirty).isFalse()
    }

    @Test
    fun saveFailureAsksForSaveAs() = runTest(dispatcher) {
        val f = file("locked.yaml", "a: 1\n")
        val vm = FileEditorViewModel(store, notes)
        vm.load(uri(f))
        settle()
        f.setReadOnly()

        vm.edit("a: 2\n")
        assertThat(vm.save()).isEqualTo(SaveResult.NeedsSaveAs)
        settle()

        assertThat(f.readText()).isEqualTo("a: 1\n")
        assertThat(vm.ready().dirty).isTrue()

        val copy = File(tmp.root, "copy.yaml")
        assertThat(vm.saveAs(uri(copy))).isEqualTo(SaveResult.Saved)
        settle()
        assertThat(copy.readText()).isEqualTo("a: 2\n")
        assertThat(vm.ready().name).isEqualTo("copy.yaml")
        assertThat(vm.ready().dirty).isFalse()
    }

    @Test
    fun saveToNotesCreatesANoteNamedAfterTheFile() = runTest(dispatcher) {
        val f = file("notes.txt", "hello\n")
        val vm = FileEditorViewModel(store, notes)
        vm.load(uri(f))
        settle()
        vm.edit("hello there\n")

        val id = vm.saveToNotes()
        val note = notes.get(id)!!

        assertThat(note.title).isEqualTo("notes.txt")
        assertThat(note.body).isEqualTo("hello there\n")
        assertThat(f.readText()).isEqualTo("hello\n")
    }

    @Test
    fun monospaceIsOffForTxtOnly() = runTest(dispatcher) {
        val txt = FileEditorViewModel(store, notes).apply { load(uri(file("a.TXT", "x"))) }
        val json = FileEditorViewModel(store, notes).apply { load(uri(file("a.json", "{}"))) }
        settle()

        assertThat(txt.ready().monospace).isFalse()
        assertThat(json.ready().monospace).isTrue()
        json.toggleMonospace()
        settle()
        assertThat(json.ready().monospace).isFalse()
    }

    @Test
    fun binaryFilesAreRefused() = runTest(dispatcher) {
        val f = tmp.newFile("image.png").apply { writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0, 0)) }
        val vm = FileEditorViewModel(store, notes)
        vm.load(uri(f))
        settle()

        assertThat(vm.state.value).isEqualTo(FileEditorState.Failed(FileEditorState.Reason.NOT_TEXT))
    }
}
