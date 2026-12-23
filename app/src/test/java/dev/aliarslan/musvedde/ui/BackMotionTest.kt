package dev.aliarslan.musvedde.ui

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.google.common.truth.Truth.assertThat
import dev.aliarslan.musvedde.ui.theme.Appearance
import dev.aliarslan.musvedde.ui.theme.LocalAppearance
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: NavHostController
    private var active by mutableStateOf(true)

    private fun showPages(appearance: Appearance = Appearance()) {
        compose.setContent {
            CompositionLocalProvider(LocalAppearance provides appearance) {
                nav = rememberNavController()
                PageHost(nav, SettingsRoute) {
                    page<SettingsRoute> { Box(Modifier.fillMaxSize().testTag("below")) }
                    page<StorageRoute> { Box(Modifier.fillMaxSize().testTag("top")) }
                }
            }
        }
        compose.runOnUiThread { nav.navigate(StorageRoute) }
        compose.waitForIdle()
    }

    private fun showPeek() = compose.setContent {
        if (active) {
            BackPeek(onBack = { active = false }, behind = { Box(Modifier.fillMaxSize().testTag("below")) }) {
                Box(Modifier.fillMaxSize().testTag("top"))
            }
        }
    }

    private fun showBar() = compose.setContent {
        rememberBackTransition(active, onBack = { active = false }).AnimatedVisibility({ !it }) {
            Box(Modifier.fillMaxSize().testTag("bar"))
        }
    }

    private fun swipe() {
        compose.runOnUiThread {
            compose.activity.onBackPressedDispatcher.dispatchOnBackStarted(BackEventCompat(0f, 400f, 0f, BackEventCompat.EDGE_LEFT))
            compose.activity.onBackPressedDispatcher.dispatchOnBackProgressed(BackEventCompat(200f, 400f, 0.5f, BackEventCompat.EDGE_LEFT))
        }
        compose.waitForIdle()
    }

    private fun release() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun cancel() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.dispatchOnBackCancelled() }
        compose.waitForIdle()
    }

    private fun leftOfTop() = compose.onNodeWithTag("top").fetchSemanticsNode().boundsInRoot.left

    @Test
    fun aHeldGestureShrinksThePageOverTheOneBelow() {
        showPages()
        swipe()
        compose.onNodeWithTag("below").assertIsDisplayed()
        assertThat(leftOfTop()).isGreaterThan(0f)
    }

    @Test
    fun releasingTheGestureGoesBack() {
        showPages()
        swipe()
        release()
        compose.onNodeWithTag("top").assertDoesNotExist()
        compose.onNodeWithTag("below").assertIsDisplayed()
    }

    @Test
    fun cancellingTheGestureStays() {
        showPages()
        swipe()
        cancel()
        compose.onNodeWithTag("below").assertDoesNotExist()
        assertThat(leftOfTop()).isEqualTo(0f)
    }

    @Test
    fun reducedMotionKeepsThePageStill() {
        showPages(Appearance(animationScale = 0f))
        swipe()
        assertThat(leftOfTop()).isEqualTo(0f)
        release()
        compose.onNodeWithTag("top").assertDoesNotExist()
    }

    @Test
    fun aPageInsideAScreenPeeksAndCancels() {
        showPeek()
        swipe()
        compose.onNodeWithTag("below").assertIsDisplayed()
        assertThat(leftOfTop()).isGreaterThan(0f)
        cancel()
        compose.onNodeWithTag("below").assertDoesNotExist()
        assertThat(leftOfTop()).isEqualTo(0f)
        assertThat(active).isTrue()
    }

    @Test
    fun aPageInsideAScreenLeavesWithoutAGesture() {
        showPeek()
        release()
        assertThat(active).isFalse()
    }

    @Test
    fun aBackTransitionFollowsTheGestureAndCancels() {
        showBar()
        compose.onNodeWithTag("bar").assertDoesNotExist()
        swipe()
        compose.onNodeWithTag("bar").assertExists()
        cancel()
        compose.onNodeWithTag("bar").assertDoesNotExist()
        assertThat(active).isTrue()
    }

    @Test
    fun aBackTransitionFinishesOnRelease() {
        showBar()
        swipe()
        release()
        assertThat(active).isFalse()
        compose.onNodeWithTag("bar").assertIsDisplayed()
    }

    @Test
    fun aBackTransitionFinishesWithoutAGesture() {
        showBar()
        release()
        assertThat(active).isFalse()
        compose.onNodeWithTag("bar").assertIsDisplayed()
    }
}
