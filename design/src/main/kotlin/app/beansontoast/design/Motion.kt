package app.beansontoast.design

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The system's "Remove animations" signal. The app's theme provides it, followed live; with it on,
 * every movement here becomes a short fade and the haptics stay, since they carry the state.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

internal object Motion {
    /** A state fade. */
    const val SHORT = 150

    /** The pressed layer landing, in step with [pressIn]. */
    const val PRESS_IN = 60

    /** Layers and rings leaving, and arriving when motion is reduced. */
    const val FADE_OUT = 120

    /** A control changing its own shape or fill: a slight overshoot reads as alive. */
    fun <T> snappy(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 600f)

    /** A press landing: critically damped, no overshoot, about 60 ms. */
    fun <T> pressIn(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = Spring.StiffnessHigh)

    fun <T> fade(): FiniteAnimationSpec<T> = tween(SHORT)
}

/** [Motion.snappy], or a [Motion.SHORT] fade when motion is reduced. */
@Composable
internal fun <T> snappyOrFade(): FiniteAnimationSpec<T> = if (LocalReducedMotion.current) Motion.fade() else Motion.snappy()
