package app.beansontoast.pastille.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.beansontoast.pastille.PastilleApplication
import app.beansontoast.pastille.backup.AutoBackup
import app.beansontoast.pastille.backup.BackupArchive
import app.beansontoast.pastille.backup.BackupFiles
import app.beansontoast.pastille.backup.ImportConfirmDialog
import app.beansontoast.pastille.backup.SyncDiagnosis
import app.beansontoast.pastille.backup.SyncFolder
import app.beansontoast.pastille.backup.importInBackground
import app.beansontoast.pastille.ime.ImageSourceReader
import app.beansontoast.pastille.ime.KeyboardHeightPreview
import app.beansontoast.pastille.ime.KeyboardStylePreview
import app.beansontoast.pastille.ime.LocalReduceMotion
import app.beansontoast.pastille.ime.PastilleMotion
import app.beansontoast.pastille.ime.installedKeyboards
import app.beansontoast.pastille.ime.modeIcon
import app.beansontoast.pastille.ime.otherKeyboards
import app.beansontoast.pastille.settings.BackupProblem
import app.beansontoast.pastille.settings.ClipboardClearDelay
import app.beansontoast.pastille.settings.KeyboardMode
import app.beansontoast.pastille.settings.KeyboardStyle
import app.beansontoast.pastille.settings.PanelHeight
import app.beansontoast.pastille.settings.PastilleSettings
import app.beansontoast.pastille.settings.PhotoAccessAction
import app.beansontoast.pastille.settings.canSwitchOff
import app.beansontoast.pastille.settings.photoAccessAction
import app.beansontoast.pastille.settings.returnKeyboardChoices
import java.io.File
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { PastilleSettings.forContext(context) }
    // Style and Height are their own pages (Iris, 2026-10-28): the main list stays one line per
    // setting, like Sacha's, and each page has the room for its live preview.
    var page by rememberSaveable { mutableStateOf(SettingsPage.Main) }
    val reduceMotion = LocalReduceMotion.current
    BackHandler(enabled = page != SettingsPage.Main) { page = SettingsPage.Main }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(page.title) },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                navigationIcon = {
                    IconButton(onClick = { if (page == SettingsPage.Main) onBack() else page = SettingsPage.Main }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        AnimatedContent(
            targetState = page,
            transitionSpec = { PastilleMotion.screenTransition(forward = targetState != SettingsPage.Main, reduceMotion = reduceMotion) },
            label = "settingsPage",
            // One owner per inset: the bar's height (status bar included) sits above the scroll, so the
            // first group header always starts below it; the bottom inset goes inside the scroll, so
            // the last rows scroll clear of the navigation bar instead of being cut at it.
            modifier = Modifier.padding(
                top = padding.calculateTopPadding(),
                start = padding.calculateStartPadding(LocalLayoutDirection.current),
                end = padding.calculateEndPadding(LocalLayoutDirection.current),
            ),
        ) { shown ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = padding.calculateBottomPadding() + 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                when (shown) {
                    SettingsPage.Style -> StylePage(settings)
                    SettingsPage.Height -> HeightPage(settings)
                    SettingsPage.Main -> {
                        KeyboardGroup(settings, onOpen = { page = it })
                        ClipboardGroup(settings)
                        PhotosGroup(settings)
                        BackupGroup(settings)
                        AboutGroup()
                    }
                }
            }
        }
    }
}

private val TapToChooseProblems = setOf(
    BackupProblem.Access,
    BackupProblem.Write,
    BackupProblem.NotKept,
    BackupProblem.ReadOnly,
    BackupProblem.CantOverwrite,
)

internal const val CLIPBOARD_NOTE = "Clipboard: 10 clips, 1 hour, no passwords"

private enum class SettingsPage(val title: String) { Main("Settings"), Style("Style"), Height("Height") }

@Composable
private fun StylePage(settings: PastilleSettings) {
    var selectedStyle by remember { mutableStateOf(settings.keyboardStyle) }
    SettingsGroup(title = null) {
        SettingsRowDetail(modifier = Modifier.padding(top = 16.dp)) {
            Crossfade(targetState = selectedStyle, animationSpec = tween(150)) { style ->
                KeyboardStylePreview(style = style, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    SettingsGroup(title = "Keyboard style") {
        StyleOptions(
            selected = selectedStyle,
            onSelect = { style ->
                selectedStyle = style
                settings.keyboardStyle = style
                settings.keyboardStyleChosen = true
            },
        )
    }
}

@Composable
private fun HeightPage(settings: PastilleSettings) {
    var panelPortrait by remember { mutableStateOf(settings.panelHeightPortrait) }
    var panelLandscape by remember { mutableStateOf(settings.panelHeightLandscape) }
    var previewLandscape by remember { mutableStateOf(false) }
    SettingsGroup(title = null) {
        SettingsRowDetail(modifier = Modifier.padding(top = 16.dp)) {
            // One preview, following the orientation last changed, and saying in words which it shows.
            KeyboardHeightPreview(
                style = settings.keyboardStyle,
                height = if (previewLandscape) panelLandscape else panelPortrait,
                landscape = previewLandscape,
                modifier = Modifier.fillMaxWidth().height(200.dp),
            )
            Text(
                text = if (previewLandscape) "Landscape preview" else "Portrait preview",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
            )
            HeightRow(
                label = "Portrait",
                selected = panelPortrait,
                onSelect = { height ->
                    panelPortrait = height
                    settings.panelHeightPortrait = height
                    previewLandscape = false
                },
            )
            HeightRow(
                label = "Landscape",
                selected = panelLandscape,
                onSelect = { height ->
                    panelLandscape = height
                    settings.panelHeightLandscape = height
                    previewLandscape = true
                },
            )
        }
    }
}

@Composable
private fun KeyboardGroup(settings: PastilleSettings, onOpen: (SettingsPage) -> Unit) {
    var selectedStyle by remember { mutableStateOf(settings.keyboardStyle) }
    var panelPortrait by remember { mutableStateOf(settings.panelHeightPortrait) }
    var panelLandscape by remember { mutableStateOf(settings.panelHeightLandscape) }
    var enabledModes by remember { mutableStateOf(settings.enabledModes()) }
    var returnAfterSnippet by remember { mutableStateOf(settings.returnAfterSnippet) }
    val context = LocalContext.current
    SettingsGroup(title = "Keyboard") {
        SettingsRow(
            title = "Style",
            subtitle = selectedStyle.label,
            icon = Icons.Rounded.Palette,
            modifier = Modifier.clickable(role = Role.Button, onClick = { onOpen(SettingsPage.Style) }),
            trailing = { SettingsChevron() },
        )
        SettingsHairline()
        SettingsRow(
            title = "Height",
            subtitle = if (panelPortrait == panelLandscape) panelPortrait.label
            else "${panelPortrait.label} upright · ${panelLandscape.label} sideways",
            icon = Icons.Rounded.Height,
            modifier = Modifier.clickable(role = Role.Button, onClick = { onOpen(SettingsPage.Height) }),
            trailing = { SettingsChevron() },
        )
        SettingsHairline()
        SettingsRow(
            title = "Show in the keyboard",
            subtitle = "One of Snippets, Stickers and Images always stays on",
            icon = Icons.Rounded.Dashboard,
        )
        SettingsRowDetail(atText = true) {
            ModesRow(
                enabled = enabledModes,
                onChange = { mode, on ->
                    settings.setModeEnabled(mode, on)
                    // Off means nothing kept: clips are memory only, so clearing them is all there is to delete.
                    if (mode == KeyboardMode.Clipboard && !on) {
                        (context.applicationContext as? app.beansontoast.pastille.PastilleApplication)?.recentClipboard?.clear()
                    }
                    enabledModes = settings.enabledModes()
                },
            )
            // The note explains the Clipboard chip, so it sits on one line under the chips (Gamme spec §4).
            Text(
                text = CLIPBOARD_NOTE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        SettingsHairline()
        ToggleRow(
            title = "Return after a snippet",
            subtitle = "Switch back to the keyboard you were using",
            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
            checked = returnAfterSnippet,
            onChange = {
                returnAfterSnippet = it
                settings.returnAfterSnippet = it
            },
        )
        SettingsHairline()
        ReturnKeyboardRow(settings)
    }
}

@Composable
private fun ClipboardGroup(settings: PastilleSettings) {
    var delay by remember { mutableStateOf(settings.clipboardClearDelay) }
    var open by remember { mutableStateOf(false) }
    SettingsGroup(title = "Clipboard") {
        SettingsRow(
            title = "Clear after copying",
            subtitle = delay.label,
            icon = Icons.Rounded.ContentPaste,
            modifier = Modifier.clickable { open = true },
            trailing = { SettingsChevron() },
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Clear clipboard after copying") },
            text = {
                Column(Modifier.selectableGroup()) {
                    Text(
                        text = "Only clears when Pastille can confirm the clipboard still holds its own copy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    ClipboardClearDelay.entries.forEach { choice ->
                        StyleRow(
                            headline = choice.label,
                            supporting = null,
                            selected = choice == delay,
                            enabled = true,
                            onClick = {
                                delay = choice
                                settings.clipboardClearDelay = choice
                                open = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PhotosGroup(settings: PastilleSettings) {
    var returnAfterImage by remember { mutableStateOf(settings.returnAfterImage) }
    // Follows Settings › Show in the keyboard › Images live, which another group writes.
    val version by remember { settings.changes() }.collectAsStateWithLifecycle(initialValue = 0)
    val imagesShown = remember(version) { settings.imagesEnabled }
    SettingsGroup(title = "Photos") {
        PhotoAccessRow(imagesShown)
        SettingsHairline()
        ToggleRow(
            title = "Return after an image",
            subtitle = "Leave it off to paste several images in a row",
            icon = Icons.Rounded.Image,
            checked = returnAfterImage,
            onChange = {
                returnAfterImage = it
                settings.returnAfterImage = it
            },
        )
    }
}

private val KeyboardStyle.label: String
    get() = when (this) {
        KeyboardStyle.Auto -> "Auto"
        KeyboardStyle.GboardDark -> "Match Gboard: Dark"
        KeyboardStyle.GboardLight -> "Match Gboard: Light"
        KeyboardStyle.MaterialYou -> "Match Gboard: Material You"
    }

@Composable
private fun StyleOptions(selected: KeyboardStyle, onSelect: (KeyboardStyle) -> Unit) {
    val materialYouSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Column(Modifier.selectableGroup()) {
        KeyboardStyle.entries.forEach { style ->
            val enabled = style != KeyboardStyle.MaterialYou || materialYouSupported
            val supporting = when (style) {
                KeyboardStyle.Auto -> "Gboard's default for this Android version"
                KeyboardStyle.MaterialYou -> if (materialYouSupported) "Your wallpaper's colours" else "Needs Android 12 or later"
                else -> null
            }
            StyleRow(
                headline = style.label,
                supporting = supporting,
                selected = selected == style,
                enabled = enabled,
                onClick = { onSelect(style) },
            )
        }
    }
}

@Composable
private fun StyleRow(
    headline: String,
    supporting: String?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    SettingsRow(
        title = headline,
        subtitle = supporting,
        enabled = enabled,
        leading = { RadioButton(selected = selected, onClick = null, enabled = enabled) },
        modifier = Modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick,
        ),
    )
}

// Four heights don't breathe as one segmented row at 360dp, so they are chips that wrap, with no
// per-option glyph: the selected chip's check and heavier label are enough, and its width never
// changes (Gamme spec §4, from Erwann's review of this page, 2026-10-28).
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeightRow(
    label: String,
    selected: PanelHeight,
    onSelect: (PanelHeight) -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() },
    )
    // The same segment square as Show in the keyboard, one choice: each glyph is a phone with the
    // panel's share of it filled, so the four heights differ by shape before the label is read.
    SegmentSquare(
        segments = PanelHeight.entries.map { height ->
            Segment(height, height.label) { HeightGlyph(height) }
        },
        isOn = { it == selected },
        onPress = onSelect,
    )
}

@Composable
private fun HeightGlyph(height: PanelHeight) {
    val ink = LocalContentColor.current
    // Spread wider than the real 272–432dp, so four steps read as four at 24dp.
    val share = 0.3f + 0.55f * height.ordinal / (PanelHeight.entries.size - 1)
    Canvas(Modifier.size(width = 16.dp, height = 24.dp)) {
        val stroke = 1.5.dp.toPx()
        val radius = CornerRadius(3.dp.toPx())
        drawRoundRect(ink, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), cornerRadius = radius, style = Stroke(stroke))
        val inset = stroke * 2
        val panel = (size.height - inset * 2) * share
        drawRoundRect(ink, topLeft = Offset(inset, size.height - inset - panel), size = Size(size.width - inset * 2, panel), cornerRadius = CornerRadius(1.5.dp.toPx()))
    }
}

@Composable
private fun PhotoAccessRow(imagesShown: Boolean) {
    val context = LocalContext.current
    val settings = remember { PastilleSettings.forContext(context) }
    var granted by remember { mutableStateOf(ImageSourceReader.hasPermission(context)) }
    var partialOnly by remember { mutableStateOf(ImageSourceReader.hasOnlyPartialAccess(context)) }
    var answered by remember { mutableStateOf(settings.photoPromptAnswered) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        settings.photoPromptAnswered = true
        answered = true
        granted = ImageSourceReader.hasPermission(context)
        partialOnly = ImageSourceReader.hasOnlyPartialAccess(context)
    }
    LifecycleResumeEffect(Unit) {
        granted = ImageSourceReader.hasPermission(context)
        partialOnly = ImageSourceReader.hasOnlyPartialAccess(context)
        onPauseOrDispose { }
    }
    // Not a switch: an app can't grant itself a permission, only ask, and the Images tab already
    // has its own on/off under "Show in the keyboard". The row says where access stands and opens
    // the one place that changes it.
    val status = when {
        partialOnly -> "Selected photos only, so the keyboard can't see your latest screenshot. Tap to allow all."
        granted -> "Allowed. Your recent images appear in the keyboard."
        answered -> "Not allowed. Tap to change it in system settings."
        else -> "Tap to show your recent screenshots in the keyboard."
    }
    SettingsRow(
        title = "Photo access",
        subtitle = if (imagesShown) status else "Only used by the Images tab, which is hidden.",
        icon = Icons.Rounded.PhotoLibrary,
        modifier = Modifier.clickable {
            when (photoAccessAction(granted, partialOnly, answered)) {
                PhotoAccessAction.Ask -> launcher.launch(photoPermission())
                PhotoAccessAction.OpenSystemSettings -> context.startActivity(
                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }
        },
        trailing = { SettingsChevron() },
    )
}

internal fun photoPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingsRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        trailing = { PastilleSwitch(checked = checked) },
    )
}

// Each cell carries its keyboard tab's glyph; on adds the fill, a heavier label and a check badge,
// so the state is a shape as well as a colour. The last content tab refuses to go, with a bump.
@Composable
private fun ModesRow(
    enabled: Set<KeyboardMode>,
    onChange: (KeyboardMode, Boolean) -> Unit,
) {
    // The 2×2 segment square (Erwann, 2026-10-28): four tabs, four cells, several on.
    SegmentSquare(
        segments = KeyboardMode.entries.map { mode ->
            Segment(mode, mode.label) { Icon(modeIcon(mode), contentDescription = null) }
        },
        isOn = { it in enabled },
        onPress = { mode -> onChange(mode, mode !in enabled) },
        multi = true,
        refuse = { mode -> mode in enabled && !canSwitchOff(mode, enabled) },
    )
}

@Composable
private fun ReturnKeyboardRow(settings: PastilleSettings) {
    val context = LocalContext.current
    // Read again on resume: the way back from Android's keyboard settings is the usual reason it changed.
    var enabled by remember { mutableStateOf(otherKeyboards(context)) }
    var installed by remember { mutableStateOf(installedKeyboards(context)) }
    LifecycleResumeEffect(Unit) {
        enabled = otherKeyboards(context)
        installed = installedKeyboards(context)
        onPauseOrDispose { }
    }
    var chosen by remember { mutableStateOf(settings.returnKeyboardId to settings.returnKeyboardSubtype) }
    val choices = returnKeyboardChoices(chosen.first, chosen.second, enabled, installed)
    SettingsRow(
        title = "Switch back to",
        subtitle = "After a snippet or image goes in",
        icon = Icons.Rounded.Keyboard,
    )
    // The radios start at the text column, under the row's title, never in its glyph column.
    Column(Modifier.selectableGroup().padding(bottom = 6.dp)) {
        choices.forEach { choice ->
            // A language row nests under its keyboard and shows its name alone; the keyboard it
            // belongs to is the row above, and TalkBack still hears it ("French, FR · Gboard").
            val language = choice.subtype != null
            SettingsChoiceRow(
                title = choice.label,
                subtitle = if (language) null else choice.note,
                selected = choice.selected,
                enabled = choice.available,
                nested = language,
                modifier = if (language && choice.note != null) {
                    Modifier.semantics(mergeDescendants = true) { contentDescription = "${choice.label}, ${choice.note}" }
                } else {
                    Modifier
                },
                onClick = {
                    chosen = choice.value to choice.subtype
                    settings.setReturnKeyboard(choice.value, choice.subtype)
                },
            )
        }
    }
    if (choices.any { !it.available }) {
        SettingsRowDetail(atText = true) {
            TextButton(
                onClick = { context.startActivity(Intent(AndroidSettings.ACTION_INPUT_METHOD_SETTINGS)) },
                modifier = Modifier.align(Alignment.End),
            ) { Text("Enable keyboards") }
        }
    }
}

@Composable
private fun BackupGroup(settings: PastilleSettings) {
    val context = LocalContext.current
    val autoBackup = (context.applicationContext as PastilleApplication).autoBackup
    val scope = rememberCoroutineScope()
    // Follows writes made in the background (the status line changes after every backup).
    val version by remember { settings.changes() }.collectAsStateWithLifecycle(initialValue = 0)
    val uri = remember(version) { settings.backupUri }
    val name = remember(version) { settings.backupName ?: BackupArchive.SUGGESTED_NAME }
    val lastAt = remember(version) { settings.backupLastAt }
    val problem = remember(version) { settings.backupProblem }
    var busy by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf<Pair<File, BackupArchive.Counts>?>(null) }

    fun say(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    val folderUri = remember(version) { settings.syncFolderUri }
    val folderName = remember(version) { settings.syncFolderName }
    val matches = remember(version) { settings.syncFolderMatches }
    val picked = remember(version) { settings.syncFolderPicked }

    // Sync with a folder (Erwann, 2026-10-29): one pick, and Pastille merges with the file it finds
    // there by name or creates it, never a second one. The switch only shows on once a folder is
    // actually chosen; cancelling the picker leaves it off (Iris).
    val folderChooser = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            scope.launch {
                busy = true
                val outcome = autoBackup.chooseFolder(tree)
                busy = false
                when (outcome) {
                    null -> say(FOLDER_UNREADABLE)
                    AutoBackup.Outcome.Written, AutoBackup.Outcome.Unchanged -> say("Synced")
                    else -> Unit
                }
            }
        }
    }
    // The fallback for storage apps whose provider offers no folders: one existing file, the same
    // one on both phones.
    // Erwann, 2026-10-29: where no folder can be picked, the same Sync flow offers both choosing the
    // existing file and creating one. A created file is written at once, through the verified path.
    var placeChoice by remember { mutableStateOf(false) }
    val created = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BackupArchive.MIME)) { picked ->
        if (picked != null) {
            scope.launch {
                busy = true
                val outcome = autoBackup.choose(picked, justCreated = true)
                busy = false
                if (outcome == AutoBackup.Outcome.Written) say("Synced")
            }
        }
    }
    val existing = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            scope.launch {
                busy = true
                val outcome = autoBackup.choose(picked)
                busy = false
                if (outcome == AutoBackup.Outcome.Written || outcome == AutoBackup.Outcome.Unchanged) say("Synced")
            }
        }
    }
    val zipTypes = arrayOf(BackupArchive.MIME, "application/x-zip-compressed", "application/x-zip", "application/octet-stream")

    // One-off copies, apart from syncing (moved from the list's menu, Iris, 2026-10-28): the same zip
    // archive with images and stickers; Import still reads the old JSON exports.
    val exportOnce = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BackupArchive.MIME)) { picked ->
        if (picked != null) scope.launch {
            runCatching {
                val (file, written) = BackupFiles.build(context)
                try { BackupFiles.writeTo(context, picked, file) } finally { file.delete() }
                exportMessage(written)
            }.onSuccess { say(it) }.onFailure { say(EXPORT_FAILED) }
        }
    }
    val importOnce = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) scope.launch {
            val file = runCatching { BackupFiles.copyIn(context, picked) }.getOrNull()
            if (file == null) say(IMPORT_UNREADABLE)
            else runCatching { BackupFiles.importFile(context, file) }
                .onSuccess { say(importMessage(it)) }.onFailure { say(IMPORT_NOT_A_BACKUP) }
        }
    }
    SettingsGroup(title = "Backup") {
        // Sacha's switch, with a check on its thumb (Iris, 2026-10-28). On opens the file chooser,
        // since there is nothing to sync until a file exists; off forgets the file and leaves it be.
        val on = uri != null
        val inFolder = folderUri != null
        val place = syncPlaceName(folderName, name, inFolder)
        val choose = if (inFolder) "a folder" else "a file"
        val status = uri?.let { backupStatus(place, lastAt, problem, System.currentTimeMillis(), SyncDiagnosis.providerLabel(Uri.parse(it).authority), choose) }
        // A problem whose message says "Tap to choose…" lives on the row that does that, never on the
        // switch, where a tap would turn syncing off instead.
        val actionable = on && problem in TapToChooseProblems
        SettingsRow(
            title = "Sync automatically",
            subtitle = when {
                !on -> "Off"
                actionable -> "$place · Not syncing"
                else -> status
            },
            icon = if (on && problem != null) Icons.Rounded.ErrorOutline else Icons.Rounded.Sync,
            destructive = on && problem != null,
            modifier = Modifier.toggleable(value = on, enabled = !busy, role = Role.Switch) { want ->
                if (want) placeChoice = true else autoBackup.stop()
            },
            trailing = { PastilleSwitch(checked = on) },
        )
        SettingsHairline()
        if (uri != null) {
            SettingsRow(
                title = "Sync now",
                icon = Icons.Rounded.Refresh,
                enabled = !busy,
                unavailable = if (busy) "Working on it…" else null,
                modifier = Modifier.clickable(enabled = !busy) {
                    scope.launch {
                        busy = true
                        val outcome = autoBackup.backUp(force = false)
                        busy = false
                        if (outcome == AutoBackup.Outcome.Written || outcome == AutoBackup.Outcome.Unchanged) say("Synced")
                    }
                },
            )
            SettingsHairline()
            SettingsRow(
                title = "Restore from the synced file",
                subtitle = "Adds what isn't already in Pastille",
                icon = Icons.Rounded.Restore,
                enabled = !busy && problem != BackupProblem.Access,
                unavailable = when {
                    busy -> "Working on it…"
                    problem == BackupProblem.Access -> "Pastille lost access to this file"
                    else -> null
                },
                modifier = Modifier.clickable(enabled = !busy && problem != BackupProblem.Access) {
                    scope.launch {
                        val file = runCatching { BackupFiles.copyIn(context, Uri.parse(uri)) }.getOrNull()
                        val counts = file?.let { runCatching { BackupFiles.peek(it) }.getOrNull() }
                        when {
                            file == null -> say(IMPORT_UNREADABLE)
                            counts == null -> {
                                file.delete()
                                say(IMPORT_NOT_A_BACKUP)
                            }
                            else -> restoring = file to counts
                        }
                    }
                },
            )
            SettingsHairline()
            val duplicates = if (inFolder) duplicatesNote(matches, picked) else null
            SettingsRow(
                title = "Change where it syncs",
                subtitle = when {
                    actionable -> status
                    duplicates != null -> duplicates
                    else -> "Another file or folder, or fix access to this one"
                },
                icon = if (actionable || duplicates != null) Icons.Rounded.ErrorOutline else Icons.Rounded.Backup,
                destructive = actionable,
                enabled = !busy,
                unavailable = if (busy) "Working on it…" else null,
                modifier = Modifier.clickable(enabled = !busy) { placeChoice = true },
                trailing = { SettingsChevron() },
            )
        }
        SettingsHairline()
        SettingsRow(
            title = "Import a backup",
            subtitle = "Adds what isn't already in Pastille",
            icon = Icons.Rounded.FileDownload,
            // Any type: Drive and file managers label zips and old JSON exports inconsistently.
            modifier = Modifier.clickable { importOnce.launch(arrayOf("*/*")) },
            trailing = { SettingsChevron() },
        )
        SettingsHairline()
        SettingsRow(
            title = "Export a backup",
            icon = Icons.Rounded.FileUpload,
            modifier = Modifier.clickable { exportOnce.launch(BackupArchive.SUGGESTED_NAME) },
            trailing = { SettingsChevron() },
        )
        SettingsHairline()
        SettingsRow(
            title = "Share a backup",
            icon = Icons.Rounded.Share,
            modifier = Modifier.clickable {
                scope.launch {
                    runCatching { BackupFiles.buildForSharing(context).first }
                        .onSuccess { app.beansontoast.pastille.share.shareBackup(context, it) }
                        .onFailure { say(SHARE_FAILED) }
                }
            },
        )
    }
    Text(
        text = SYNC_NOTE,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 32.dp),
    )
    Text(
        text = PRIVACY_NOTE,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 32.dp),
    )
    if (placeChoice) {
        SyncPlaceDialog(
            onExisting = {
                placeChoice = false
                existing.launch(zipTypes)
            },
            onCreate = {
                placeChoice = false
                created.launch(SyncFolder.FILE_NAME)
            },
            onFolder = {
                placeChoice = false
                folderChooser.launch(null)
            },
            onCancel = { placeChoice = false },
        )
    }
    restoring?.let { (file, counts) ->
        ImportConfirmDialog(
            counts = counts,
            onImport = {
                restoring = null
                importInBackground(context, file)
            },
            onCancel = {
                restoring = null
                file.delete()
            },
        )
    }
}

/**
 * Where to sync, asked once when Sync turns on (Erwann, 2026-10-29: one tap, one choice, one picker).
 * Android has no picker that both opens an existing file and creates one, and Drive can't say
 * whether a file already exists, so the choice is the user's. The folder leads: it finds or creates
 * the file by itself, and Google Drive offers folders after all (Erwann, 2026-10-29). The existing
 * file comes before creating one, so a second file where one exists takes a deliberate tap.
 */
@Composable
private fun SyncPlaceDialog(onExisting: () -> Unit, onCreate: () -> Unit, onFolder: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(SYNC_PLACE_TITLE) },
        text = {
            Column {
                SyncPlaceOption(SYNC_FOLDER_TITLE, SYNC_FOLDER_SUBTITLE, onFolder)
                SyncPlaceOption(SYNC_EXISTING_TITLE, SYNC_EXISTING_SUBTITLE, onExisting)
                SyncPlaceOption(SYNC_CREATE_TITLE, SYNC_CREATE_SUBTITLE, onCreate)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

@Composable
private fun SyncPlaceOption(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
