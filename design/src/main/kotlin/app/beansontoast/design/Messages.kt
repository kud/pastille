package app.beansontoast.design

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/** What a message says happened, told by its glyph as well as its words, never by colour alone. */
enum class MessageKind {
    /** It is done: a filled check circle. */
    DONE,

    /** News, nothing to fix: an i. */
    INFO,

    /** It didn't work: the warning triangle, and a word for TalkBack before the sentence. */
    PROBLEM,

    /** Under way: a spinner, or an hourglass under reduced motion: a stopped spinner is only a sliver. */
    WORKING,
}

private class MessageVisuals(
    override val message: String,
    val kind: MessageKind,
    override val actionLabel: String?,
    override val duration: SnackbarDuration,
) : SnackbarVisuals {
    override val withDismissAction = false
}

/** Shows one message and waits for it, as `showSnackbar` does; messages queue, so none is lost. */
suspend fun SnackbarHostState.showMessage(
    text: String,
    kind: MessageKind = MessageKind.DONE,
    actionLabel: String? = null,
    duration: SnackbarDuration = SnackbarDuration.Short,
): SnackbarResult = showSnackbar(MessageVisuals(text, kind, actionLabel, duration))

/**
 * Where a screen's messages appear: the `snackbarHost` of its Scaffold, which keeps them above the
 * floating button, the keyboard and the navigation bar. Material's host does the waiting, longer
 * for TalkBack, says each message as it comes and lets TalkBack dismiss it; this draws the card.
 * [problemLabel] is the word TalkBack hears before a problem.
 */
@Composable
fun MessageHost(state: SnackbarHostState, problemLabel: String, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { MessageCard(it, problemLabel) }
}

/**
 * A tonal card in the app's own theme, never the inverse colours, so no light bar flashes over a
 * dark screen. The action sits beside the words while they keep to two lines there, else under
 * them, so a long message or a large font never squeezes into a narrow column.
 */
@Composable
private fun MessageCard(data: SnackbarData, problemLabel: String) {
    val scheme = MaterialTheme.colorScheme
    val visuals = data.visuals
    val kind = (visuals as? MessageVisuals)?.kind ?: MessageKind.INFO
    val style = MaterialTheme.typography.bodyMedium
    val buttonStyle = MaterialTheme.typography.labelLarge
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = MESSAGE_SHAPE,
            color = scheme.surfaceContainerHighest,
            contentColor = scheme.onSurface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .border(TONAL_BORDER_WIDTH, scheme.outlineVariant, MESSAGE_SHAPE),
        ) {
            BoxWithConstraints {
                val measurer = rememberTextMeasurer()
                val density = LocalDensity.current
                val action = visuals.actionLabel
                val beside = action == null || remember(visuals.message, action, maxWidth, density, style, buttonStyle) {
                    with(density) {
                        // The card's padding, glyph and gap; then the button's own padding either side.
                        val room = maxWidth.roundToPx() - (16 + 20 + 12 + 24 + 8).dp.roundToPx() - measurer.measure(action, buttonStyle).size.width
                        room > 0 && measurer.measure(visuals.message, style, constraints = Constraints(maxWidth = room)).lineCount <= 2
                    }
                }
                Column(Modifier.padding(start = 16.dp, end = if (action == null) 16.dp else 8.dp, top = 4.dp, bottom = 4.dp)) {
                    Row(
                        Modifier.heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MessageGlyph(kind, problemLabel)
                        Text(visuals.message, style = style, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                        if (action != null && beside) MessageAction(action, data)
                    }
                    if (action != null && !beside) MessageAction(action, data, Modifier.align(Alignment.End))
                }
            }
        }
    }
}

@Composable
private fun MessageAction(label: String, data: SnackbarData, modifier: Modifier = Modifier) {
    TextButton(onClick = { data.performAction() }, modifier = modifier) { Text(label) }
}

@Composable
private fun MessageGlyph(kind: MessageKind, problemLabel: String) {
    val scheme = MaterialTheme.colorScheme
    val size = Modifier.size(20.dp)
    when (kind) {
        MessageKind.WORKING -> if (LocalReducedMotion.current) {
            Icon(painterResource(R.drawable.gamme_hourglass), null, size, scheme.onSurfaceVariant)
        } else {
            CircularProgressIndicator(size, strokeWidth = 2.dp)
        }
        MessageKind.PROBLEM -> Icon(painterResource(R.drawable.gamme_warning), problemLabel, size, scheme.error)
        MessageKind.DONE -> Icon(painterResource(R.drawable.gamme_check_circle), null, size, scheme.onSurfaceVariant)
        MessageKind.INFO -> Icon(painterResource(R.drawable.gamme_info), null, size, scheme.onSurfaceVariant)
    }
}

private val MESSAGE_SHAPE = RoundedCornerShape(16.dp)
