package dev.aliarslan.musvedde.ui.settings

import android.os.Build
import androidx.annotation.StringRes
import dev.aliarslan.musvedde.R

/** A setting the search can find. [title] is also how its page finds the row to scroll to. */
enum class SettingsItem(
    val category: SettingsCategory,
    @param:StringRes val title: Int,
    val keywords: String,
    val available: Boolean = true,
) {
    LANGUAGE(
        SettingsCategory.GENERAL, R.string.settings_language, "dil language türkçe turkish english ingilizce",
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
    ),
    RESTORE_DISMISSED(SettingsCategory.GENERAL, R.string.settings_restore_dismissed, "bildirim notification sabit pin kaydır swipe"),
    NOTIFICATION_PERMISSION(SettingsCategory.GENERAL, R.string.settings_notification_permission, "bildirim notification izin permission"),
    THEME(SettingsCategory.APPEARANCE, R.string.settings_theme, "tema theme dark light koyu açık karanlık gece siyah amoled"),
    PALETTE(
        SettingsCategory.APPEARANCE, R.string.settings_palette,
        "renk color palet palette vurgu accent duvar kağıdı wallpaper dinamik dynamic material you",
    ),
    LAYOUT(SettingsCategory.APPEARANCE, R.string.settings_layout, "ızgara liste grid list görünüm layout"),
    PREVIEW_SIZE(SettingsCategory.APPEARANCE, R.string.settings_preview_size, "önizleme preview uzunluk length satır kart card"),
    UI_TEXT_SIZE(SettingsCategory.APPEARANCE, R.string.settings_ui_text_size, "yazı metin boyutu text size font büyük küçük ölçek scale erişilebilirlik accessibility"),
    ANIMATION_SPEED(SettingsCategory.APPEARANCE, R.string.settings_animation_speed, "animasyon animation hız speed hareket motion"),
    REDUCE_MOTION(SettingsCategory.APPEARANCE, R.string.settings_reduce_motion, "animasyon animation hareket motion kapat erişilebilirlik accessibility"),
    HIGH_CONTRAST(SettingsCategory.APPEARANCE, R.string.settings_high_contrast, "kontrast contrast okunur kenarlık erişilebilirlik accessibility"),
    PALETTE_STYLE(SettingsCategory.MONET, R.string.settings_palette_style, "palet palette stil style canlı vibrant renk color"),
    CONTRAST(SettingsCategory.MONET, R.string.settings_contrast, "kontrast contrast"),
    BACKGROUND(SettingsCategory.MONET, R.string.monet_custom_background, "arka plan background özel renk custom color"),
    LUMINANCE(SettingsCategory.MONET, R.string.monet_luminance, "parlaklık brightness luminance"),
    CHROMA(SettingsCategory.MONET, R.string.monet_chroma, "berraklık doygunluk saturation chroma"),
    WHOLE_PALETTE(SettingsCategory.MONET, R.string.monet_whole_palette, "palet palette tüm whole arka plan background"),
    TINTED_BACKGROUND(SettingsCategory.MONET, R.string.monet_tinted_background, "arka plan background tint gri gray"),
    EDITOR_FONT(SettingsCategory.EDITOR, R.string.settings_editor_font, "yazı tipi font serif mono google sans literata"),
    EDITOR_FONT_SIZE(SettingsCategory.EDITOR, R.string.settings_editor_font_size, "yazı boyutu font text size büyük küçük"),
    LINE_HEIGHT(SettingsCategory.EDITOR, R.string.settings_editor_line_height, "satır aralığı line height spacing boşluk"),
    ALIGN(SettingsCategory.EDITOR, R.string.settings_editor_align, "hizalama align sola ortaya left center"),
    PINCH_ZOOM(SettingsCategory.EDITOR, R.string.settings_pinch_zoom, "yakınlaştır zoom pinch parmak finger"),
    ALWAYS_FOCUS(SettingsCategory.EDITOR, R.string.settings_always_focus, "odak focus tam ekran fullscreen çubuk bar"),
    PIN(SettingsCategory.SECURITY, R.string.lock_pin, "şifre parola password kilit lock parmak izi fingerprint gizli secret biyometrik biometric"),
    WEB_DEVICES(SettingsCategory.WEB_EDITOR, R.string.web_editor_devices, "cihaz device bilgisayar computer eşleştir pair wifi tarayıcı browser"),
    BACKUP_FOLDER(SettingsCategory.BACKUP, R.string.backup_folder, "klasör folder dosya file yedek backup"),
    BACKUP_DRIVE(SettingsCategory.BACKUP, R.string.backup_drive, "google drive bulut cloud yedek backup"),
    BACKUP_FREQUENCY(SettingsCategory.BACKUP, R.string.backup_frequency, "sıklık otomatik automatic günlük haftalık aylık daily weekly monthly yedek backup"),
    BACKUP_RETENTION(SettingsCategory.BACKUP, R.string.backup_retention, "saklanacak sayı keep count yedek backup"),
    RESTORE(SettingsCategory.BACKUP, R.string.backup_restore, "geri yükle restore yedek backup birleştir merge değiştir replace"),
    KEEP_IMPORT(SettingsCategory.BACKUP, R.string.keep_import, "google keep takeout içe aktar import"),
    UPDATES(SettingsCategory.ABOUT, R.string.about_update_check, "güncelleme update sürüm version yeni"),
    SOURCE(SettingsCategory.ABOUT, R.string.about_source, "kaynak kod source code github"),
    LICENSE(SettingsCategory.ABOUT, R.string.about_license, "lisans license"),
}

fun SettingsCategory.keywords(): String = when (this) {
    SettingsCategory.WEB_EDITOR -> "web editör editor bilgisayar computer wifi tarayıcı browser"
    SettingsCategory.STORAGE -> "depolama storage alan space boyut size sürüm geçmişi version history"
    SettingsCategory.ERROR_LOG -> "hata error log çökme crash günlük sorun giderme troubleshooting"
    else -> ""
}
