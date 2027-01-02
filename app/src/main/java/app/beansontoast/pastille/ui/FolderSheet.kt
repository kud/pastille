package app.beansontoast.pastille.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.beansontoast.design.ChoiceDivider
import app.beansontoast.design.ChoiceOption
import app.beansontoast.design.ChoiceSheet
import app.beansontoast.pastille.model.CategoryRecord

/** Which folder a snippet is in: a value to choose, so a sheet with the current one checked, not a menu. */
@Composable
internal fun FolderSheet(
    title: String,
    folders: List<CategoryRecord>,
    selected: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
    onNew: (() -> Unit)? = null,
) {
    ChoiceSheet(
        title = title,
        onDismiss = onDismiss,
        footer = onNew?.let { new ->
            {
                TextButton(onClick = new) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("New folder…")
                }
            }
        },
    ) {
        FolderOption(TOP_LEVEL_LABEL, Icons.Rounded.FolderOff, selected == null) { onSelect(null) }
        folders.forEach { folder ->
            ChoiceDivider()
            FolderOption(folder.name, Icons.Rounded.Folder, selected == folder.id) { onSelect(folder.id) }
        }
    }
}

@Composable
private fun FolderOption(name: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    ChoiceOption(
        label = name,
        selected = selected,
        onClick = onClick,
        picture = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) },
    )
}
