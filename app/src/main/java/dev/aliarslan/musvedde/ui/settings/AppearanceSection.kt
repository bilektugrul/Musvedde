package dev.aliarslan.musvedde.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.aliarslan.musvedde.R
import dev.aliarslan.musvedde.domain.AnimationSpeed
import dev.aliarslan.musvedde.domain.ContrastLevel
import dev.aliarslan.musvedde.domain.ListLayout
import dev.aliarslan.musvedde.domain.MonetTuning
import dev.aliarslan.musvedde.domain.PaletteStyleOption
import dev.aliarslan.musvedde.domain.PreviewSize
import dev.aliarslan.musvedde.domain.Settings
import dev.aliarslan.musvedde.domain.ThemeMode
import dev.aliarslan.musvedde.domain.ThemePalette
import kotlin.math.roundToInt

@Composable
fun AppearanceSection(s: Settings, update: ((Settings) -> Settings) -> Unit, onMonet: () -> Unit) {
    ChipsRow(
        title = stringResource(R.string.settings_theme),
        options = ThemeMode.entries,
        selected = s.themeMode,
        label = {
            stringResource(
                when (it) {
                    ThemeMode.SYSTEM -> R.string.theme_system
                    ThemeMode.LIGHT -> R.string.theme_light
                    ThemeMode.DARK -> R.string.theme_dark
                    ThemeMode.AMOLED -> R.string.theme_amoled
                },
            )
        },
        onSelect = { mode -> update { it.copy(themeMode = mode) } },
    )
    PalettePicker(s.themePalette, s.monet.accentColor) { palette -> update { it.copy(themePalette = palette) } }
    if (s.themePalette == ThemePalette.CUSTOM) {
        ColorSettingRow(stringResource(R.string.monet_accent), s.monet.accentColor, MonetTuning.DEFAULT_ACCENT) { color ->
            update { it.copy(monet = it.monet.copy(accentColor = color)) }
        }
    }
    ActionRow(stringResource(R.string.settings_section_monet), stringResource(R.string.settings_summary_monet), onClick = onMonet)

    SectionHeader(stringResource(R.string.settings_header_list))
    ChipsRow(
        title = stringResource(R.string.settings_layout),
        options = ListLayout.entries,
        selected = s.listLayout,
        label = { stringResource(if (it == ListLayout.GRID) R.string.layout_grid else R.string.layout_list) },
        onSelect = { layout -> update { it.copy(listLayout = layout) } },
    )
    ChipsRow(
        title = stringResource(R.string.settings_preview_size),
        options = PreviewSize.entries,
        selected = s.previewSize,
        label = {
            stringResource(
                when (it) {
                    PreviewSize.SMALL -> R.string.size_small
                    PreviewSize.MEDIUM -> R.string.size_medium
                    PreviewSize.LARGE -> R.string.size_large
                },
            )
        },
        onSelect = { size -> update { it.copy(previewSize = size) } },
    )

    SectionHeader(stringResource(R.string.settings_header_accessibility))
    SliderRow(
        title = stringResource(R.string.settings_ui_text_size),
        value = s.uiTextScale,
        range = Settings.UI_TEXT_SCALE_RANGE,
        step = 0.05f,
        format = { "${(it * 100).roundToInt()}%" },
        defaultValue = SettingsCategory.DEFAULTS.uiTextScale,
        onValueChangeFinished = { v -> update { it.copy(uiTextScale = v) } },
    )
    ChipsRow(
        title = stringResource(R.string.settings_animation_speed),
        options = AnimationSpeed.entries,
        selected = s.animationSpeed,
        label = {
            stringResource(
                when (it) {
                    AnimationSpeed.SLOW -> R.string.speed_slow
                    AnimationSpeed.NORMAL -> R.string.speed_normal
                    AnimationSpeed.FAST -> R.string.speed_fast
                },
            )
        },
        onSelect = { speed -> update { it.copy(animationSpeed = speed) } },
    )
    SwitchRow(stringResource(R.string.settings_reduce_motion), s.reduceMotion, stringResource(R.string.settings_reduce_motion_summary)) { v ->
        update { it.copy(reduceMotion = v) }
    }
    SwitchRow(stringResource(R.string.settings_high_contrast), s.highContrast, stringResource(R.string.settings_high_contrast_summary)) { v ->
        update { it.copy(highContrast = v) }
    }
}

@Composable
fun MonetSection(s: Settings, update: ((Settings) -> Settings) -> Unit) {
    val monet = s.monet
    fun tune(transform: (MonetTuning) -> MonetTuning) = update { it.copy(monet = transform(it.monet)) }
    ChoiceRow(
        title = stringResource(R.string.settings_palette_style),
        options = PaletteStyleOption.entries,
        selected = s.paletteStyle,
        label = { paletteStyleLabel(it) },
        onSelect = { style -> update { it.copy(paletteStyle = style) } },
    )
    ChipsRow(
        title = stringResource(R.string.settings_contrast),
        options = ContrastLevel.entries,
        selected = s.contrast,
        label = { contrastLabel(it) },
        onSelect = { contrast -> update { it.copy(contrast = contrast) } },
    )
    SwitchRow(stringResource(R.string.monet_custom_background), monet.customBackground, stringResource(R.string.monet_custom_background_summary)) { v ->
        tune { it.copy(customBackground = v) }
    }
    if (monet.customBackground) {
        ColorSettingRow(stringResource(R.string.monet_background), monet.backgroundColor, MonetTuning.DEFAULT_BACKGROUND) { color ->
            tune { it.copy(backgroundColor = color) }
        }
    }
    PercentRow(stringResource(R.string.monet_luminance), monet.luminance, stringResource(R.string.monet_luminance_summary)) { v ->
        tune { it.copy(luminance = v) }
    }
    PercentRow(stringResource(R.string.monet_chroma), monet.chroma, stringResource(R.string.monet_chroma_summary)) { v ->
        tune { it.copy(chroma = v) }
    }
    SwitchRow(stringResource(R.string.monet_whole_palette), monet.wholePalette, stringResource(R.string.monet_whole_palette_summary)) { v ->
        tune { it.copy(wholePalette = v) }
    }
    SwitchRow(stringResource(R.string.monet_tinted_background), monet.tintedBackground, stringResource(R.string.monet_tinted_background_summary)) { v ->
        tune { it.copy(tintedBackground = v) }
    }
}

@Composable
private fun PercentRow(title: String, value: Int, summary: String, onChange: (Int) -> Unit) = SliderRow(
    title = title,
    value = value.toFloat(),
    range = MonetTuning.RANGE.first.toFloat()..MonetTuning.RANGE.last.toFloat(),
    step = 5f,
    format = { "%+d %%".format(it.roundToInt()) },
    defaultValue = 0f,
    summary = summary,
    onValueChangeFinished = { onChange(it.roundToInt()) },
)
