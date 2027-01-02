package app.beansontoast.pastille.ui

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import app.beansontoast.design.PanelSheet
import app.beansontoast.design.SheetTitle
import app.beansontoast.design.StateSwitch
import app.beansontoast.pastille.images.AnimatedSticker
import app.beansontoast.pastille.ime.LocalReduceMotion
import app.beansontoast.pastille.ime.PastilleMotion
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.beansontoast.pastille.model.CategoryRecord
import app.beansontoast.pastille.model.SnippetRecord

const val TOP_LEVEL_LABEL = "None (top level)"

/** The snackbar after a move from the Organise sheet: "Moved to Personal". */
fun movedMessage(folderName: String?): String = "Moved to ${folderName ?: "top level"}"

/**
 * Swipe right on a row opens this: where the snippet lives and what it is tagged. Tapping a folder
 * moves it at once and the tags apply as they change; there is no Save button. The sheet stays open
 * and closes on a swipe down or a tap outside.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrganiseSheet(
    snippet: SnippetRecord,
    folders: List<CategoryRecord>,
    allTags: List<String>,
    onMove: (Long?) -> Unit,
    onTagsChange: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onSetSticker: (Boolean) -> Unit = {},
    onRename: (String) -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val feel = rememberHaptics()
    PanelSheet(onDismiss) {
        SheetTitle(rowTitle(snippet.title, snippet.text).ifBlank { if (snippet.isImage) "Image" else "Snippet" }, maxLines = 2)
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            if (snippet.sticker) {
                StickerOrganise(snippet = snippet, onSetSticker = onSetSticker, onRename = onRename, onDelete = onDelete)
                return@Column
            }
            Text(
                text = "Folder",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FolderChip(TOP_LEVEL_LABEL, Icons.Rounded.FolderOff, snippet.categoryId == null, { feel.select(); onMove(null) }, role = Role.RadioButton)
                folders.forEach { folder ->
                    FolderChip(folder.name, Icons.Rounded.Folder, snippet.categoryId == folder.id, { feel.select(); onMove(folder.id) }, role = Role.RadioButton)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Tags",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            TagEditor(tags = snippet.tags, allTags = allTags, onTagsChange = onTagsChange)
            // Only images can be stickers.
            if (snippet.isImage) {
                Spacer(Modifier.height(8.dp))
                StickerSwitch(checked = false, onChange = onSetSticker)
            }
        }
    }
}

// A sticker has no folder or tags: a preview, its description, the switch back, and Delete.
@Composable
private fun StickerOrganise(
    snippet: SnippetRecord,
    onSetSticker: (Boolean) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val imageFile = snippet.imageFile ?: return
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    var description by remember(snippet.id) { mutableStateOf(snippet.title) }
    val latest by rememberUpdatedState(description)
    DisposableEffect(snippet.id) {
        onDispose { if (latest.trim() != snippet.title && latest.isNotBlank()) onRename(latest) }
    }
    AnimatedSticker(
        fileName = imageFile,
        contentDescription = snippet.title.ifBlank { "Sticker" },
        animate = !reduceMotion,
        targetPx = with(density) { 320.dp.roundToPx() },
        modifier = Modifier.fillMaxWidth().height(160.dp),
    )
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Description") },
        supportingText = { Text("Read aloud by TalkBack, and used by search") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    StickerSwitch(checked = true, onChange = onSetSticker)
    Spacer(Modifier.height(8.dp))
    TextButton(
        onClick = onDelete,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Delete")
    }
}

@Composable
private fun StickerSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val feel = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch) { feel.select(); onChange(it) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Sticker", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Show in the Stickers tab",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StateSwitch(checked = checked)
    }
}
