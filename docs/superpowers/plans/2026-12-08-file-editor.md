# File Editor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Open plain-text files from other apps (and from inside the app), edit them, save back to the file, save as, or save into notes.

**Architecture:** A separate exported `FileEditorActivity` hosts a small Compose screen with its own ViewModel. File bytes go through a pure `TextCodec` (UTF-8, BOM, CRLF, size limit) and a `TextFileStore` that wraps `ContentResolver`. Notes are only touched through `NoteRepository.create`.

**Tech Stack:** Kotlin, Compose `BasicTextField` + `TextFieldState` (undo/redo), Hilt, Robolectric.

**Spec:** `docs/superpowers/specs/2026-12-08-file-editor-design.md`

## Global Constraints

- Only `content://` URIs; `ACTION_VIEW` and `ACTION_EDIT`.
- MIME types: `text/*`, `application/json`, `application/javascript`, `application/x-javascript`, `application/typescript`, `application/x-typescript`, `application/xml`, `application/yaml`, `application/x-yaml`, `application/toml`, `application/x-sh`. Never `video/mp2t`.
- Size limit 2 MB (`2 * 1024 * 1024` bytes).
- No autosave; saving only on Kaydet. Leaving with changes asks Kaydet / Kaydetme / Vazgeç.
- Monospace on by default unless the name ends in `.txt`; per session.
- Strings in both `values/strings.xml` and `values-tr/strings.xml`.

## Review Focus

- A file opened read-only (VIEW without write grant): Kaydet must fall back to Farklı kaydet, never lose the text.
- A CRLF file with a BOM edited and saved: bytes must keep BOM and CRLF, and only the edited line changes.
- Process death / rotation mid-edit: the edited text must survive (TextFieldState lives in the ViewModel; dirty flag recomputed from the saved text).
- Opening the same activity again from another file while one is open: the new file must not overwrite the open one silently (each launch is its own document task: `documentLaunchMode="intoExisting"` keyed by URI).
- An empty file: opens as empty text, saves back as 0 bytes (no BOM added).

---

### Task 1: TextCodec

**Files:** Create `app/src/main/java/dev/aliarslan/musvedde/data/file/TextCodec.kt`; Test `app/src/test/java/dev/aliarslan/musvedde/data/file/TextCodecTest.kt`

**Produces:** `data class TextFormat(val bom: Boolean, val crlf: Boolean)`; `object TextCodec { const val MAX_BYTES: Int; fun decode(bytes: ByteArray): Pair<String, TextFormat>; fun encode(text: String, format: TextFormat): ByteArray }`; `class NotPlainTextException`, `class FileTooLargeException`.

- [ ] Tests: `plainUtf8RoundTrips`, `bomIsKeptAndHidden` (decoded text has no `﻿`, encode restores EF BB BF), `crlfBecomesLfAndComesBack`, `trailingNewlinePresenceIsKept`, `invalidUtf8IsRejected` (bytes `0xC3 0x28` → NotPlainTextException), `nulBytesAreRejected`, `tooLargeIsRejected` (MAX_BYTES + 1), `emptyFileRoundTripsToZeroBytes`.
- [ ] Implement with a `CharsetDecoder` set to `REPORT`; treat any `\u0000` as binary; CRLF detected when the text contains `\r\n`.
- [ ] Run `:app:testDebugUnitTest --tests *TextCodecTest`, expect PASS; commit "Add text file decoding and encoding".

### Task 2: TextFileStore + FileEditorViewModel

**Files:** Create `data/file/TextFileStore.kt`, `ui/file/FileEditorViewModel.kt`; Test `ui/file/FileEditorViewModelTest.kt`

**Consumes:** Task 1. **Produces:** `TextFileStore.open(uri): OpenedFile(name: String, text: String, format: TextFormat)`, `TextFileStore.write(uri, text, format)` (throws on no permission), `FileEditorViewModel(store, notes)` with `text: TextFieldState`, `state: StateFlow<FileEditorState>` (`Loading | Failed(reason) | Ready(name, dirty, monospace, saving)`), `load(uri)`, `save(): SaveResult (Saved | NeedsSaveAs | Failed)`, `saveAs(uri)`, `saveToNotes(): Long`, `toggleMonospace()`.

- [ ] Tests (Robolectric, `Uri.fromFile` temp files): `savingWritesTheEditedText`, `dirtyFollowsTheText` (edit → dirty; edit back → clean), `saveFailureAsksForSaveAs` (store whose write throws SecurityException → NeedsSaveAs, text unchanged), `saveToNotesCreatesANoteNamedAfterTheFile`, `monospaceIsOffForTxtOnly`.
- [ ] Implement; run tests; commit "Add the file editor's state and saving".

### Task 3: Screen, activity, manifest, drawer entry

**Files:** Create `ui/file/FileEditorScreen.kt`, `FileEditorActivity.kt`; Modify `AndroidManifest.xml`, `ui/AppDrawer.kt`, `ui/MusveddeNavHost.kt`, strings.

- [ ] Activity: `@AndroidEntryPoint`, reads `intent.data`, uses `MusveddeTheme`; `documentLaunchMode="intoExisting"`; exported with the Global Constraints filters for VIEW and EDIT (category DEFAULT, scheme content).
- [ ] Screen: top bar (back, name + dirty dot, undo, redo, save), overflow (Farklı kaydet, Notlara kaydet, Paylaş, Eşit genişlikli yazı tipi), body `BasicTextField` with editor font size and line height; back with changes shows the three-button dialog; `CreateDocument` launcher for save as; snackbar for "Not olarak kaydedildi" with Aç (opens `MainActivity.openNoteIntent`).
- [ ] Drawer: "Dosya aç" item launches `OpenDocument(arrayOf("*/*"))` and starts `FileEditorActivity` with the result and read+write grant.
- [ ] Build release, install on the connected phone, verify: open `.json` from a file manager, edit, save; open `.ts` via Dosya aç; read-only file falls back to save as; notes save. Commit "Open and edit plain-text files".
