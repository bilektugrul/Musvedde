package dev.aliarslan.musvedde.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.aliarslan.musvedde.ui.theme.Appearance
import dev.aliarslan.musvedde.ui.theme.LocalAppearance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val SCALE = 0.9f
private const val SHIFT = 0.04f
private const val BACK_MILLIS = 220
private const val LEAVE_MILLIS = 75
private const val DARK_SHADE = 0.6f
private const val LIGHT_SHADE = 0.2f
private val Corner = 28.dp
private val BackEasing: Easing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

private fun direction(swipeEdge: Int): Int = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1 else 1

internal inline fun <reified T : Any> NavGraphBuilder.page(
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) = composable<T> { entry -> Page { content(entry) } }

@Composable
internal fun AnimatedContentScope.Page(content: @Composable () -> Unit) {
    val appearance = LocalAppearance.current
    val corner by transition.animateDp({ tween(appearance.motionMillis(BACK_MILLIS), easing = BackEasing) }, label = "corner") {
        if (it == EnterExitState.PostExit && !appearance.reduceMotion) Corner else 0.dp
    }
    Box(Modifier.fillMaxSize().leavingPage { corner }) { content() }
}

internal fun Appearance.pageLeaving(swipeEdge: Int): ExitTransition {
    if (reduceMotion) return ExitTransition.None
    val back = motionMillis(BACK_MILLIS)
    val leave = motionMillis(LEAVE_MILLIS)
    val shift = direction(swipeEdge) * SHIFT
    return scaleOut(tween(back, easing = BackEasing), SCALE) +
        slideOutHorizontally(tween(back, easing = BackEasing)) { (it * shift).roundToInt() } +
        fadeOut(tween(leave, delayMillis = back - leave))
}

@Composable
private fun Modifier.leavingPage(corner: () -> Dp): Modifier {
    val shade = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) DARK_SHADE else LIGHT_SHADE
    return drawBehind {
        val progress = corner() / Corner
        if (progress > 0f) drawRect(Color.Black, Offset(-size.width, -size.height), size * 3f, alpha = shade * progress)
    }.graphicsLayer {
        shape = RoundedCornerShape(corner())
        clip = corner() > 0.dp
    }
}

/** A page inside a screen: a back gesture shrinks [content] over [behind], like the pages of the navigation host. */
@Composable
fun BackPeek(onBack: () -> Unit, behind: @Composable () -> Unit, content: @Composable () -> Unit) {
    val back by rememberUpdatedState(onBack)
    val appearance by rememberUpdatedState(LocalAppearance.current)
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val alpha = remember { Animatable(1f) }
    var direction by remember { mutableIntStateOf(1) }
    var peeking by remember { mutableStateOf(false) }

    PredictiveBackHandler { events ->
        try {
            events.collect {
                if (appearance.reduceMotion) return@collect
                direction = direction(it.swipeEdge)
                peeking = true
                progress.snapTo(BackEasing.transform(it.progress))
            }
            if (peeking) alpha.animateTo(0f, tween(appearance.motionMillis(LEAVE_MILLIS)))
            back()
        } catch (cancelled: CancellationException) {
            scope.launch {
                progress.animateTo(0f)
                peeking = false
            }
            throw cancelled
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (peeking) behind()
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = 1f - (1f - SCALE) * progress.value
                    scaleX = scale
                    scaleY = scale
                    translationX = direction * SHIFT * size.width * progress.value
                    this.alpha = alpha.value
                }
                .leavingPage { Corner * progress.value },
        ) { content() }
    }
}

/** A transition to [active] that a back gesture plays backwards with the finger before [onBack] turns it off. */
@Composable
fun rememberBackTransition(active: Boolean, onBack: () -> Unit): Transition<Boolean> {
    val back by rememberUpdatedState(onBack)
    val appearance by rememberUpdatedState(LocalAppearance.current)
    val scope = rememberCoroutineScope()
    val state = remember { SeekableTransitionState(active) }
    LaunchedEffect(active) { state.animateTo(active) }
    PredictiveBackHandler(enabled = active) { events ->
        try {
            events.collect { if (!appearance.reduceMotion) state.seekTo(it.progress, targetState = false) }
            back()
        } catch (cancelled: CancellationException) {
            scope.launch { state.animateTo(state.currentState) }
            throw cancelled
        }
    }
    return rememberTransition(state)
}
