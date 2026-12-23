# Settings redesign and predictive back Implementation Plan

**Goal:** Çetele-style settings and predictive back in Müsvedde.
**Spec:** docs/superpowers/specs/2026-12-23-settings-and-back-design.md
**Constraints:** done inline; strings in EN and TR; no stored setting changes; a commit per task.

## Review Focus

- Cancelled back gesture leaves the page exactly as it was.
- Three-button back (no gesture events) still leaves version detail, focus mode and selection.
- Reduce motion: no page movement during the gesture.
- Search for "ISIK", "İzin", "yedk" folds Turkish letters and typos.
- A search result inside Monet opens Monet, not Görünüm.

### Task 1: Page back animation
`ui/BackMotion.kt` (`BackMotion`, `Modifier.leavingPage`, `pageLeaving`, `BackPeek`, `rememberBackTransition(active, onBack): Transition<Boolean>`), `ui/MusveddeNavHost.kt`.
- [ ] `BackMotionTest`: a held gesture shows the page below and moves the top one; cancel restores it; release leaves; reduce motion doesn't move it.
- [ ] Commit "Use Android's predictive back animation between pages".

### Task 2: Back inside screens
`HistoryScreen` (BackPeek), `EditorScreen` and `NotesScreen` (rememberBackTransition).
- [ ] Commit "Follow the back gesture in version history, focus mode and selection".

### Task 3: Categories and rows
`SettingsCategory` (groups, icons, titles, reset), `SettingsComponents`, one file per section, `SettingsScreen`.
- [ ] `SettingsCategoryTest`: every resettable setting is reset by exactly one category.
- [ ] Commit "Group settings into fewer categories".

### Task 4: Search
`SettingsItem`, `SettingsSearch.kt` (`searchSettings(query, entries): List<SettingsHit>`), `SettingHighlight.kt`, home screen, route `item`.
- [ ] `SettingsSearchTest`, `SettingsHomeTest`.
- [ ] Commit "Add search to settings".

### Task 5: Verify
- [ ] All unit tests, release build, phone check if connected.
