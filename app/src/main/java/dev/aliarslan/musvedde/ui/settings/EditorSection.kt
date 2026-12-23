package dev.aliarslan.musvedde.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.domain.EditorAlign
import dev.aliarslan.musvedde.domain.EditorFont
import dev.aliarslan.musvedde.domain.Settings
import kotlin.math.roundToInt

@Composable
fun EditorSection(s: Settings, update: ((Settings) -> Settings) -> Unit) {
    ChoiceRow(
        title = stringResource(R.string.settings_editor_font),
        options = EditorFont.entries,
        selected = s.editorFont,
        label = {
            stringResource(
                when (it) {
                    EditorFont.SERIF -> R.string.font_serif
                    EditorFont.SYSTEM -> R.string.font_system
                    EditorFont.GOOGLE_SANS -> R.string.font_google_sans
                    EditorFont.MONO -> R.string.font_mono
                },
            )
        },
        onSelect = { font -> update { it.copy(editorFont = font) } },
    )
    SliderRow(
        title = stringResource(R.string.settings_editor_font_size),
        value = s.editorFontSizeSp,
        range = Settings.EDITOR_FONT_SIZE_RANGE,
        step = 1f,
        format = { "${it.roundToInt()} sp" },
        defaultValue = SettingsCategory.DEFAULTS.editorFontSizeSp,
        onValueChangeFinished = { v -> update { it.copy(editorFontSizeSp = v) } },
    )
    SliderRow(
        title = stringResource(R.string.settings_editor_line_height),
        value = s.editorLineHeight,
        range = Settings.EDITOR_LINE_HEIGHT_RANGE,
        step = 0.1f,
        format = { "%.1f×".format(it) },
        defaultValue = SettingsCategory.DEFAULTS.editorLineHeight,
        onValueChangeFinished = { v -> update { it.copy(editorLineHeight = v) } },
    )
    ChipsRow(
        title = stringResource(R.string.settings_editor_align),
        options = EditorAlign.entries,
        selected = s.editorAlign,
        label = { stringResource(if (it == EditorAlign.START) R.string.align_start else R.string.align_center) },
        onSelect = { align -> update { it.copy(editorAlign = align) } },
    )
    SwitchRow(stringResource(R.string.settings_pinch_zoom), s.pinchZoom, stringResource(R.string.settings_pinch_zoom_summary)) { v ->
        update { it.copy(pinchZoom = v) }
    }
    SwitchRow(stringResource(R.string.settings_always_focus), s.alwaysFocusMode, stringResource(R.string.settings_always_focus_summary)) { v ->
        update { it.copy(alwaysFocusMode = v) }
    }
}
