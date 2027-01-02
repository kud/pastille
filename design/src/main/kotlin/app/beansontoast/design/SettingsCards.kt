package app.beansontoast.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The shared settings language: a titled group is one calm tonal card with a hairline border and
 * 1 dp tinted seams between rows. Every row shares the same flat anatomy: an optional glyph, a
 * title, one detail line, an optional footer, and one trailing control.
 *
 * Rhythm: 16 dp page margin, 16 dp inside a row, 1 dp between rows, 22 dp above a group title. The
 * groups bring their own space above, so a page stacks them with none of its own.
 */
@Composable
fun SettingsGroup(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 8.dp).semantics { heading() },
            )
        }
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(TONAL_CARD_SHAPE)
                .background(scheme.outlineVariant.copy(alpha = TONAL_DIVIDER_ALPHA))
                .border(TONAL_BORDER_WIDTH, scheme.outlineVariant.copy(alpha = TONAL_BORDER_ALPHA), TONAL_CARD_SHAPE),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            CompositionLocalProvider(LocalRowSurface provides scheme.surfaceContainer) {
                content()
            }
        }
    }
}

/**
 * The fill a row paints: the card's surface inside a [SettingsGroup], nothing elsewhere. Anything
 * else an app puts in a group (a preview, a button under a row) paints it too.
 */
val LocalRowSurface = staticCompositionLocalOf { Color.Transparent }

/**
 * One settings row, the whole of it one target. At most one line under the title, in this order:
 * [reason], [notice], [detail].
 *
 * [reason] is the only way to disable a row, so a dead control can't be silent: the title and glyph
 * fade, the reason never does. [notice] is for a setting that is inactive or failing for a reason
 * outside it: a warning glyph leads it, so the state reads in shape and words, never colour alone.
 * [mark] leads the detail with a [StateMark]. With no [onClick] the row is information, not
 * disabled: full contrast, no ripple, read by TalkBack as one item. [detailMinLines] holds room
 * for a live line, so the row keeps its height. [leading] is drawn in the icon's place when there is
 * no [icon]: an app's own, in its own colours.
 */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    detailMinLines: Int = 1,
    icon: Painter? = null,
    leading: (@Composable () -> Unit)? = null,
    notice: String? = null,
    mark: Boolean? = null,
    reason: String? = null,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    footer: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val action = if (onClick != null) {
        Modifier.clickable(enabled = reason == null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    val fade = rowFade(reason)
    RowFrame(
        title, modifier, action, icon, reason, notice, detail, detailMinLines, mark, footer, leading,
        trailing = trailing?.let { control -> { Box(fade) { control() } } },
    )
}

/** What [SettingsRow] and [SwitchRow] share; [action] is the row's one behaviour. */
@Composable
internal fun RowFrame(
    title: String,
    modifier: Modifier,
    action: Modifier,
    icon: Painter?,
    reason: String?,
    notice: String?,
    detail: String?,
    detailMinLines: Int = 1,
    mark: Boolean? = null,
    footer: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val fade = rowFade(reason)
    Row(
        modifier
            .fillMaxWidth()
            .background(LocalRowSurface.current)
            .then(action)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            RowIcon(icon, fade)
            Spacer(Modifier.width(16.dp))
        } else if (leading != null) {
            Box(fade.size(24.dp), contentAlignment = Alignment.Center) { leading() }
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = fade)
            RowLine(reason, notice, detail, detailMinLines, mark)
            footer?.invoke()
        }
        if (trailing != null) {
            Spacer(Modifier.width(16.dp))
            trailing()
        }
    }
}

/** The one line under a title: the reason, else the notice, else the detail. */
@Composable
internal fun RowLine(reason: String?, notice: String?, detail: String?, minLines: Int = 1, mark: Boolean? = null) {
    when {
        reason != null -> QuietText(reason, minLines)
        notice != null -> Notice(notice)
        detail != null && mark != null -> Row(verticalAlignment = Alignment.Top) {
            StateMark(mark, Modifier.padding(top = 1.dp))
            Spacer(Modifier.width(6.dp))
            QuietText(detail, minLines)
        }
        detail != null -> QuietText(detail, minLines)
    }
}

@Composable
internal fun QuietText(text: String, minLines: Int = 1) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = minLines)
}

/**
 * An on/off or link state told by shape: a filled check circle, or an empty ring. The words always
 * sit beside it; it is decorative to TalkBack, which reads them.
 */
@Composable
fun StateMark(on: Boolean, modifier: Modifier = Modifier) {
    Icon(
        painterResource(if (on) R.drawable.gamme_check_circle else R.drawable.gamme_ring),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(18.dp),
    )
}

/** A trailing chevron for a row that opens something. */
@Composable
fun OpensChevron() {
    Icon(painterResource(R.drawable.gamme_chevron_end), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A flat leading glyph, 20 dp in a 24 dp slot. */
@Composable
internal fun RowIcon(icon: Painter, modifier: Modifier) {
    Box(modifier.size(24.dp), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun Notice(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            painterResource(R.drawable.gamme_warning),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        QuietText(text)
    }
}

internal fun rowFade(reason: String?): Modifier = Modifier.alpha(if (reason == null) 1f else DISABLED_ALPHA)

internal const val DISABLED_ALPHA = 0.6f
