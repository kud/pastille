package app.beansontoast.pastille.ui

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import app.beansontoast.pastille.settings.PastilleSettings

/**
 * The picture beside a keyboard in Settings › Switch back to: the one Android shows for it, so it is
 * recognised before its name is read. Previous keyboard is no keyboard in particular, so it takes an
 * undo arrow (a clock would read as Restore, further down the screen). With no icon of its own, voice
 * input is a microphone and the rest a keyboard.
 */
@Composable
internal fun KeyboardIcon(id: String?, typing: Boolean) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { 24.dp.roundToPx() }
    val own = remember(id, px) { if (id == null || id == PastilleSettings.PREVIOUS_KEYBOARD) null else ownIcon(context, id, px) }
    if (own != null) {
        Image(own, contentDescription = null, modifier = Modifier.size(24.dp))
    } else {
        Icon(
            when {
                id == PastilleSettings.PREVIOUS_KEYBOARD -> Icons.AutoMirrored.Rounded.Undo
                typing -> Icons.Rounded.Keyboard
                else -> Icons.Rounded.Mic
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * The input method's own icon, else its app's. Null when neither has one: Android would answer with
 * its stock robot, which says nothing. Needs no permission: the manifest's `<queries>` already
 * makes input methods visible, which is how their names are read.
 */
internal fun ownIcon(context: Context, id: String, px: Int): ImageBitmap? = runCatching {
    val info = context.getSystemService(InputMethodManager::class.java)?.inputMethodList?.firstOrNull { it.id == id }
    info?.takeIf { it.serviceInfo.iconResource != 0 }?.loadIcon(context.packageManager)?.toBitmap(px, px)?.asImageBitmap()
}.getOrNull()
