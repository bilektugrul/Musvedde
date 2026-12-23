package dev.aliarslan.musvedde.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.google.common.truth.Truth.assertThat
import dev.aliarslan.musvedde.domain.Settings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsHomeTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<Pair<SettingsCategory, SettingsItem?>>()

    private fun show() = compose.setContent {
        SettingsHomeContent(Settings(), webEditorOn = true, onBack = {}, onOpen = { category, item -> opened += category to item })
    }

    private fun search(text: String) = compose.onNode(hasSetTextAction()).performTextInput(text)

    @Test
    fun rowsShowTheirStateAndOpenTheirPage() {
        show()
        compose.onNodeWithText("On").assertExists()
        compose.onNodeWithText("Notes are only on this phone").assertExists()
        compose.onNodeWithText("Monet fine tuning").assertDoesNotExist()

        compose.onNodeWithText("General").performClick()
        assertThat(opened).containsExactly(SettingsCategory.GENERAL to null)
    }

    @Test
    fun aResultShowsItsPlaceAndOpensThere() {
        show()
        search("brightness")
        compose.onNodeWithText("Appearance › Monet fine tuning").assertIsDisplayed().performClick()
        assertThat(opened).containsExactly(SettingsCategory.MONET to SettingsItem.LUMINANCE)
    }

    @Test
    fun noResultSaysSo() {
        show()
        search("qwerty")
        compose.onNodeWithText("No setting matches").assertIsDisplayed()
    }
}
