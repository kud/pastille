package app.beansontoast.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Every pop-up menu of actions (⋮, a long press), never a list of values to choose from, which is a
 * [ChoiceSheet]: 12 dp corners on a raised tonal surface with a hairline edge, rather than
 * Material's 4 dp default. Hold [MenuAction]s, the destructive one last.
 */
@Composable
fun ActionMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 200.dp),
        offset = offset,
        shape = MENU_SHAPE,
        containerColor = scheme.surfaceContainerHigh,
        border = BorderStroke(TONAL_BORDER_WIDTH, scheme.outlineVariant),
        content = content,
    )
}

/**
 * One action: a glyph that says what it does, and its words. [reason] is the only way to disable
 * it, and stays at full contrast. A [destructive] one takes the error colour, and is told without
 * it by its place: last, under a [MenuDivider], with a glyph of its own.
 */
@Composable
fun MenuAction(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    reason: String? = null,
    destructive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val ink = if (destructive) scheme.error else scheme.onSurface
    DropdownMenuItem(
        text = {
            Column {
                Text(label, modifier = rowFade(reason))
                if (reason != null) Text(reason, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = rowFade(reason).size(20.dp)) },
        enabled = reason == null,
        colors = MenuDefaults.itemColors(
            textColor = ink,
            leadingIconColor = if (destructive) scheme.error else scheme.onSurfaceVariant,
            // The fade above is the one sign of disabled; Material's own would dim the reason too.
            disabledTextColor = ink,
            disabledLeadingIconColor = scheme.onSurfaceVariant,
        ),
        onClick = onClick,
    )
}

/** Sets an item apart from the ones above it: the destructive one, or news. */
@Composable
fun MenuDivider() = HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

private val MENU_SHAPE = RoundedCornerShape(12.dp)
