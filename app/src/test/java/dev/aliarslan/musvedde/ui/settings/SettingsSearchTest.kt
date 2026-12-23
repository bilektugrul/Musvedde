package dev.aliarslan.musvedde.ui.settings

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SettingsSearchTest {
    private val settings = listOf(
        setting(SettingsItem.THEME, "Tema"),
        setting(SettingsItem.NOTIFICATION_PERMISSION, "Bildirim izni"),
        setting(SettingsItem.LUMINANCE, "Parlaklık"),
        setting(SettingsItem.BACKUP_FOLDER, "Yedek klasörü"),
        setting(SettingsItem.BACKUP_DRIVE, "Google Drive"),
        setting(SettingsItem.PIN, "PIN"),
    )

    private fun setting(item: SettingsItem, title: String) = SearchableSetting(SettingsHit(item.category, item, title), item.keywords)

    private fun find(query: String) = searchSettings(query, settings).map { it.item }

    @Test
    fun titlesComeBeforeKeywords() {
        assertThat(find("yedek")).containsExactly(SettingsItem.BACKUP_FOLDER, SettingsItem.BACKUP_DRIVE).inOrder()
    }

    @Test
    fun turkishLettersAndCaseDoNotMatter() {
        assertThat(find("İZİN")).containsExactly(SettingsItem.NOTIFICATION_PERMISSION)
        assertThat(find("PARLAKLIK")).containsExactly(SettingsItem.LUMINANCE)
        assertThat(find("klasoru")).containsExactly(SettingsItem.BACKUP_FOLDER)
    }

    @Test
    fun englishWordsFindSettings() {
        assertThat(find("dark")).containsExactly(SettingsItem.THEME)
        assertThat(find("fingerprint")).containsExactly(SettingsItem.PIN)
    }

    @Test
    fun everyWordHasToMatch() {
        assertThat(find("yedek drive")).containsExactly(SettingsItem.BACKUP_DRIVE)
        assertThat(find("yedek tema")).isEmpty()
    }

    @Test
    fun oneTypoIsForgivenOnlyInLongerWords() {
        assertThat(find("parlalık")).containsExactly(SettingsItem.LUMINANCE)
        assertThat(find("yedke")).contains(SettingsItem.BACKUP_FOLDER)
        assertThat(find("pum")).isEmpty()
    }

    @Test
    fun blankAndUnknownQueriesFindNothing() {
        assertThat(find("  ")).isEmpty()
        assertThat(find("qwerty")).isEmpty()
    }

    @Test
    fun matchesPointIntoTheOriginalTitle() {
        assertThat(matchedRanges("Bildirim izni", "İZ")).containsExactly(9..10)
        assertThat(matchedRanges("Parlaklık", "xyz")).isEmpty()
    }
}
