package dev.aliarslan.musvedde.ui.settings

import com.google.common.truth.Truth.assertThat
import dev.aliarslan.musvedde.domain.AnimationSpeed
import dev.aliarslan.musvedde.domain.BackupFrequency
import dev.aliarslan.musvedde.domain.ContrastLevel
import dev.aliarslan.musvedde.domain.PaletteStyleOption
import dev.aliarslan.musvedde.domain.ThemePalette
import dev.aliarslan.musvedde.domain.EditorAlign
import dev.aliarslan.musvedde.domain.EditorFont
import dev.aliarslan.musvedde.domain.ListLayout
import dev.aliarslan.musvedde.domain.MonetTuning
import dev.aliarslan.musvedde.domain.PreviewSize
import dev.aliarslan.musvedde.domain.Settings
import dev.aliarslan.musvedde.domain.ThemeMode
import org.junit.Test

class SettingsCategoryTest {
    private val changed = Settings(
        themeMode = ThemeMode.AMOLED,
        themePalette = ThemePalette.OCEAN,
        paletteStyle = PaletteStyleOption.VIBRANT,
        contrast = ContrastLevel.HIGH,
        monet = MonetTuning(accentColor = 0xFF112233.toInt(), luminance = 40, tintedBackground = false),
        listLayout = ListLayout.LIST,
        previewSize = PreviewSize.LARGE,
        reduceMotion = true,
        editorLineHeight = 1.9f,
        editorAlign = EditorAlign.CENTER,
        pinchZoom = false,
        uiTextScale = 1.3f,
        editorFontSizeSp = 26f,
        editorFont = EditorFont.MONO,
        animationSpeed = AnimationSpeed.FAST,
        highContrast = true,
        alwaysFocusMode = true,
        restoreDismissedPins = false,
        backupFolderUri = "content://tree/x",
        driveEnabled = true,
        backupFrequency = BackupFrequency.WEEKLY,
        backupRetention = 3,
        lastFolderBackupAt = 42,
    )

    @Test
    fun editorResetLeavesOtherCategoriesAlone() {
        val reset = SettingsCategory.EDITOR.reset(changed)!!

        assertThat(reset.editorFontSizeSp).isEqualTo(18f)
        assertThat(reset.editorFont).isEqualTo(EditorFont.SERIF)
        assertThat(reset.alwaysFocusMode).isFalse()
        assertThat(reset.uiTextScale).isEqualTo(1.3f)
        assertThat(reset.themeMode).isEqualTo(ThemeMode.AMOLED)
    }

    @Test
    fun appearanceAndMonetResetsDoNotTouchEachOther() {
        val appearance = SettingsCategory.APPEARANCE.reset(changed)!!
        assertThat(appearance.themePalette).isEqualTo(ThemePalette.WALLPAPER)
        assertThat(appearance.monet).isEqualTo(changed.monet.copy(accentColor = MonetTuning.DEFAULT_ACCENT))
        assertThat(appearance.paletteStyle).isEqualTo(PaletteStyleOption.VIBRANT)

        val monet = SettingsCategory.MONET.reset(changed)!!
        assertThat(monet.monet).isEqualTo(MonetTuning(accentColor = changed.monet.accentColor))
        assertThat(monet.contrast).isEqualTo(ContrastLevel.STANDARD)
        assertThat(monet.themePalette).isEqualTo(ThemePalette.OCEAN)
    }

    @Test
    fun resettingEveryCategoryRestoresEverySettingButTheBackupTargets() {
        val reset = SettingsCategory.entries.fold(changed) { settings, category -> category.reset(settings) ?: settings }

        assertThat(reset).isEqualTo(Settings(backupFolderUri = "content://tree/x", driveEnabled = true, lastFolderBackupAt = 42))
    }

    @Test
    fun backupResetKeepsTheFolderDriveAndHistory() {
        val reset = SettingsCategory.BACKUP.reset(changed)!!

        assertThat(reset.backupFrequency).isEqualTo(BackupFrequency.OFF)
        assertThat(reset.backupRetention).isEqualTo(10)
        assertThat(reset.backupFolderUri).isEqualTo("content://tree/x")
        assertThat(reset.driveEnabled).isTrue()
        assertThat(reset.lastFolderBackupAt).isEqualTo(42)
    }

    @Test
    fun categoriesWithoutSettingsCannotBeReset() {
        assertThat(SettingsCategory.SECURITY.reset(changed)).isNull()
        assertThat(SettingsCategory.STORAGE.reset(changed)).isNull()
        assertThat(SettingsCategory.ERROR_LOG.reset(changed)).isNull()
        assertThat(SettingsCategory.ABOUT.reset(changed)).isNull()
    }
}
