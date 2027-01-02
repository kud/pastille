package app.beansontoast.design

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** How far a segment tightens under the finger. Full-width rows don't scale: one that shrinks looks cheap. */
private const val PRESSED_SCALE = 0.97f

@Stable
internal class PressState(private val anim: Animatable<Float, AnimationVector1D>) {
    val scale: Float get() = 1f - (1f - PRESSED_SCALE) * anim.value
}

/**
 * The press-in is critically damped; the release is [Motion.snappy] and waits for the press-in to
 * land, so even a quick tap shows. With reduced motion nothing travels: only the layer answers.
 */
@Composable
internal fun rememberPress(interaction: InteractionSource): PressState {
    val anim = remember { Animatable(0f) }
    val reduced = LocalReducedMotion.current
    LaunchedEffect(interaction, reduced) {
        if (reduced) {
            anim.snapTo(0f)
            return@LaunchedEffect
        }
        var pressIn: Job? = null
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> pressIn = launch { anim.animateTo(1f, Motion.pressIn()) }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val landing = pressIn
                    launch {
                        landing?.join()
                        anim.animateTo(0f, Motion.snappy())
                    }
                }
            }
        }
    }
    return remember(anim) { PressState(anim) }
}

/** Scales by the press, read at draw time so a press never recomposes. */
internal fun Modifier.pressScale(press: PressState): Modifier = graphicsLayer {
    scaleX = press.scale
    scaleY = press.scale
}

/**
 * The one haptic of these controls: a switch or a choice changed. Through the View, so Android's
 * touch-vibration switch and intensity apply.
 */
@Composable
internal fun rememberSelectHaptic(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) } }
}
