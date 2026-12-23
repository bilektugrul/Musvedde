# Settings redesign and predictive back

**Why:** eleven flat categories are hard to scan and settings can't be searched. Çetele and Sağanak already solved this; Müsvedde should feel like them. Back gestures should look like Android's own predictive back, as in Çetele, instead of our sideways slide.

## Approaches

- **Çetele's structure (picked):** grouped home, search, plain rows with the value on the right. Same Compose and Hilt stack.
- Sağanak's structure: shared multiplatform code around a long scrolling page; only its result path ("Notlar › Editör") is taken.
- Restyling the eleven categories in place: leaves the scanning problem.

## Settings

| Group | Category | Holds |
|---|---|---|
| Uygulama | Genel | language, restoring dismissed pins, notification permission |
| | Görünüm | theme, palette, accent, list layout, preview length, UI text size, animation speed, reduce motion, high contrast, link to Monet |
| Notlar | Editör | font, size, line height, alignment, pinch zoom, focus mode |
| | Kilit ve gizlilik | PIN, fingerprint |
| | Web editörü | as today |
| Veriler | Yedekleme | folder, Drive, frequency, retention, restore, Keep import |
| | Depolama | existing screen |
| (divider) | Hata günlüğü | existing screen |
| | Hakkında | version, updates, license |

- Monet ince ayarı is a page under Görünüm, not on the home list: palette style, contrast, background, luminance, chroma, whole palette, tinted background.
- Home rows show live state for the web editor, the last backup and the version.
- Short choices are chips; longer ones open a dialog and show their value on the right.
- Search matches Turkish and English words, ignores Turkish letters' marks, and tolerates one typo only when nothing matches exactly. A result opens the page, scrolls to the setting and lights it briefly.
- Each page keeps its reset to defaults. Monet's reset leaves the accent color, which is Görünüm's.
- Stored settings and backups keep their format.

## Back

- Pages shrink to 90 %, shift 4 % toward the swipe, round their corners to 28 dp and reveal the page below, dimmed. Forward is a short fade.
- The swipe from anywhere on the page stays and drives the same animation.
- Version detail, focus mode and note selection follow the gesture too.
- Durations follow the animation speed. Reduce motion turns all of it off.
- Dialogs, sheets and the drawer keep Material's own handling.
