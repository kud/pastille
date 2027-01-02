package app.beansontoast.design

import androidx.compose.foundation.border
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign

/** A dialog's main button: [label] names what it does, never "OK". A [destructive] one says so by colour too. */
class DialogAction(
    val label: String,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * A question or a short read, on the sheets' surface with a hairline edge. [icon] heads it: a bin or
 * a warning on a destructive question, so what is at stake is a shape before it is a colour.
 * [confirm] is the filled button, and answers with a haptic: a bump when it destroys, else a
 * confirmation. [dismissLabel] is the quiet way out.
 */
@Composable
fun MessageDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: DialogAction?,
    dismissLabel: String,
    icon: Painter? = null,
    mark: (@Composable () -> Unit)? = null,
    body: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.border(TONAL_BORDER_WIDTH, scheme.outlineVariant, AlertDialogDefaults.shape),
        containerColor = scheme.surfaceContainerLow,
        icon = mark ?: icon?.let { { Icon(it, contentDescription = null, tint = if (confirm?.destructive == true) scheme.error else scheme.onSurfaceVariant) } },
        // Under a glyph or a mark the title is centred with it, on two lines as on one.
        title = { Text(title, textAlign = if (mark != null || icon != null) TextAlign.Center else null) },
        text = body,
        confirmButton = {
            if (confirm != null) {
                FilledTonalButton(
                    onClick = {
                        if (confirm.destructive) haptics.bump() else haptics.confirm()
                        confirm.onClick()
                    },
                    enabled = confirm.enabled,
                    colors = if (confirm.destructive) {
                        ButtonDefaults.filledTonalButtonColors(containerColor = scheme.errorContainer, contentColor = scheme.onErrorContainer)
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    },
                ) { Text(confirm.label) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}
