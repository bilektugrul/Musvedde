package dev.aliarslan.musvedde.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Title of the setting a search result opened. */
val LocalHighlightedSetting = staticCompositionLocalOf<String?> { null }

private const val GLOW_ALPHA = 0.16f
private const val FADE_MILLIS = 300
private const val STAY_MILLIS = 1_400L

@Composable
fun Modifier.settingAnchor(title: String): Modifier {
    if (LocalHighlightedSetting.current != title) return this
    val requester = remember { BringIntoViewRequester() }
    val glow = remember { Animatable(0f) }
    var shown by rememberSaveable { mutableStateOf(false) }
    val color = MaterialTheme.colorScheme.primary
    LaunchedEffect(requester) {
        if (shown) return@LaunchedEffect
        withFrameNanos {}
        requester.bringIntoView()
        shown = true
        glow.animateTo(GLOW_ALPHA, tween(FADE_MILLIS))
        delay(STAY_MILLIS)
        glow.animateTo(0f, tween(FADE_MILLIS))
    }
    return bringIntoViewRequester(requester).drawBehind {
        val inset = 8.dp.toPx()
        drawRoundRect(color, Offset(inset, 0f), Size(size.width - 2 * inset, size.height), CornerRadius(16.dp.toPx()), alpha = glow.value)
    }
}
