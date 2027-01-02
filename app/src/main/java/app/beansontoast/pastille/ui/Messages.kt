package app.beansontoast.pastille.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.beansontoast.design.MessageHost
import app.beansontoast.design.MessageKind
import app.beansontoast.design.showMessage
import kotlinx.coroutines.launch

internal const val PROBLEM = "Problem"
internal const val IMAGE_GONE = "That image is gone"
internal const val NO_BROWSER = "No app here can open links"

/** Says one message on the screen that is up, without waiting for it. */
internal typealias Say = (String, MessageKind) -> Unit

private val LocalSay = staticCompositionLocalOf<Say?> { null }

/** Gives [content] the screen's own messages ([rememberSay]), queued on [state]. */
@Composable
internal fun SaysOn(state: SnackbarHostState, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val say: Say = remember(state, scope) { { text, kind -> scope.launch { state.showMessage(text, kind) } } }
    CompositionLocalProvider(LocalSay provides say, content = content)
}

/** The screen's own messages, or a toast where no screen offers any. */
@Composable
internal fun rememberSay(): Say {
    val context = LocalContext.current
    val say = LocalSay.current
    return remember(say, context) { say ?: { text, _ -> toast(context, text) } }
}

/** The message host of every Pastille screen. */
@Composable
internal fun PastilleMessages(state: SnackbarHostState, modifier: Modifier = Modifier) =
    MessageHost(state, problemLabel = PROBLEM, modifier = modifier)

/**
 * For the few moments with no Pastille screen left to hold a message: the tile's picker and the
 * import dialog close as they speak, and a sheet would cover the screen's own host.
 */
internal fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
