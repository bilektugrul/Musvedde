package dev.aliarslan.musvedde.ui.settings

import androidx.annotation.Keep
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.domain.Settings
import kotlinx.serialization.Serializable

enum class SettingsGroup(@param:StringRes val title: Int?) {
    APP(R.string.settings_group_app),
    NOTES(R.string.settings_group_notes),
    DATA(R.string.settings_group_data),
    OTHER(null),
}

/** A page of settings. One with a [parent] is opened from that page instead of the settings home. */
@Keep
@Serializable
enum class SettingsCategory(
    val group: SettingsGroup,
    @param:StringRes val title: Int,
    val icon: ImageVector,
    val parent: SettingsCategory? = null,
) {
    GENERAL(SettingsGroup.APP, R.string.settings_section_general, Icons.Outlined.Tune),
    APPEARANCE(SettingsGroup.APP, R.string.settings_section_appearance, Icons.Outlined.Palette),
    MONET(SettingsGroup.APP, R.string.settings_section_monet, Icons.Outlined.Palette, APPEARANCE),
    EDITOR(SettingsGroup.NOTES, R.string.settings_section_editor, Icons.Outlined.EditNote),
    SECURITY(SettingsGroup.NOTES, R.string.settings_section_security, Icons.Outlined.Lock),
    WEB_EDITOR(SettingsGroup.NOTES, R.string.settings_section_web_editor, Icons.Outlined.Computer),
    BACKUP(SettingsGroup.DATA, R.string.settings_section_backup, Icons.Outlined.Backup),
    STORAGE(SettingsGroup.DATA, R.string.settings_section_storage, Icons.Outlined.Storage),
    ERROR_LOG(SettingsGroup.OTHER, R.string.nav_error_log, Icons.Outlined.BugReport),
    ABOUT(SettingsGroup.OTHER, R.string.settings_section_about, Icons.Outlined.Info),
    ;

    /** Returns [settings] with this category's values back at their defaults, or null if it has none. */
    fun reset(settings: Settings): Settings? {
        val d = DEFAULTS
        return when (this) {
            GENERAL -> settings.copy(restoreDismissedPins = d.restoreDismissedPins)
            APPEARANCE -> settings.copy(
                themeMode = d.themeMode,
                themePalette = d.themePalette,
                monet = settings.monet.copy(accentColor = d.monet.accentColor),
                listLayout = d.listLayout,
                previewSize = d.previewSize,
                uiTextScale = d.uiTextScale,
                animationSpeed = d.animationSpeed,
                reduceMotion = d.reduceMotion,
                highContrast = d.highContrast,
            )
            MONET -> settings.copy(
                paletteStyle = d.paletteStyle,
                contrast = d.contrast,
                monet = d.monet.copy(accentColor = settings.monet.accentColor),
            )
            EDITOR -> settings.copy(
                editorFont = d.editorFont,
                editorFontSizeSp = d.editorFontSizeSp,
                editorLineHeight = d.editorLineHeight,
                editorAlign = d.editorAlign,
                pinchZoom = d.pinchZoom,
                alwaysFocusMode = d.alwaysFocusMode,
            )
            BACKUP -> settings.copy(backupFrequency = d.backupFrequency, backupRetention = d.backupRetention)
            SECURITY, WEB_EDITOR, STORAGE, ERROR_LOG, ABOUT -> null
        }
    }

    companion object {
        val DEFAULTS = Settings()
    }
}
