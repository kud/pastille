package app.beansontoast.pastille.ui

import androidx.compose.runtime.Composable

/** The shared haptic vocabulary, under the name Pastille's screens and keyboard have always used. */
typealias Haptics = app.beansontoast.design.Haptics

@Composable
fun rememberHaptics(): Haptics = app.beansontoast.design.rememberHaptics()
