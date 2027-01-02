package app.beansontoast.pastille.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.height
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.beansontoast.design.Choice
import app.beansontoast.design.ChoiceDivider
import app.beansontoast.design.ChoiceOption
import app.beansontoast.design.ChoiceRow
import app.beansontoast.design.ChoiceSheet
import app.beansontoast.design.ChoiceStep
import app.beansontoast.design.LocalRowSurface
import app.beansontoast.design.MessageKind
import app.beansontoast.design.OpensChevron
import app.beansontoast.design.OptionsRow
import app.beansontoast.design.SettingsGroup
import app.beansontoast.design.SettingsRow
import app.beansontoast.design.SwitchRow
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
import app.beansontoast.pastille.settings.ReturnChoice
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
    val messages = remember { SnackbarHostState() }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { PastilleMessages(messages) },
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
                    .padding(bottom = padding.calculateBottomPadding() + 24.dp),
            ) {
                SaysOn(messages) { when (shown) {
                    SettingsPage.Style -> StylePage(settings)
                    SettingsPage.Height -> HeightPage(settings)
                    SettingsPage.Main -> {
                        KeyboardGroup(settings, onOpen = { page = it })
                        TabsGroup(settings)
                        ClipboardGroup(settings)
                        PhotosGroup(settings)
                        BackupGroup(settings)
                        AboutGroup()
                    }
                } }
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

internal const val CLIPBOARD_NOTE = "10 clips, 1 hour, no passwords"
internal const val LAST_TAB_REASON = "One of Snippets, Stickers and Images always stays on"
internal const val BUSY_REASON = "Working on it…"

private enum class SettingsPage(val title: String) { Main("Settings"), Style("Style"), Height("Height") }

@Composable
private fun StylePage(settings: PastilleSettings) {
    var selectedStyle by remember { mutableStateOf(settings.keyboardStyle) }
    SettingsGroup(title = null, modifier = Modifier.padding(top = 8.dp)) {
        GroupPanel {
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
    SettingsGroup(title = null, modifier = Modifier.padding(top = 8.dp)) {
        GroupPanel {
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
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        OptionsRow(
            title = "Portrait",
            options = heightChoices(landscape = false),
            selected = panelPortrait,
            onSelect = { height ->
                panelPortrait = height
                settings.panelHeightPortrait = height
                previewLandscape = false
            },
        )
        OptionsRow(
            title = "Landscape",
            options = heightChoices(landscape = true),
            selected = panelLandscape,
            onSelect = { height ->
                panelLandscape = height
                settings.panelHeightLandscape = height
                previewLandscape = true
            },
        )
    }
}

private fun heightChoices(landscape: Boolean) =
    PanelHeight.entries.map { Choice(it, it.label, icon = HeightPainter(it, landscape)) }

/** Anything in a group that isn't a row (a preview, a button): on the card's own surface, at its full width. */
@Composable
private fun GroupPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(LocalRowSurface.current).padding(16.dp), content = content)
}

@Composable
private fun KeyboardGroup(settings: PastilleSettings, onOpen: (SettingsPage) -> Unit) {
    var selectedStyle by remember { mutableStateOf(settings.keyboardStyle) }
    var panelPortrait by remember { mutableStateOf(settings.panelHeightPortrait) }
    var panelLandscape by remember { mutableStateOf(settings.panelHeightLandscape) }
    var returnAfterSnippet by remember { mutableStateOf(settings.returnAfterSnippet) }
    SettingsGroup(title = "Keyboard") {
        SettingsRow(
            title = "Style",
            detail = selectedStyle.label,
            icon = rememberVectorPainter(Icons.Rounded.Palette),
            onClick = { onOpen(SettingsPage.Style) },
            trailing = { OpensChevron() },
        )
        SettingsRow(
            title = "Height",
            detail = if (panelPortrait == panelLandscape) panelPortrait.label
            else "${panelPortrait.label} upright · ${panelLandscape.label} sideways",
            icon = rememberVectorPainter(Icons.Rounded.Height),
            onClick = { onOpen(SettingsPage.Height) },
            trailing = { OpensChevron() },
        )
        SwitchRow(
            title = "Return after a snippet",
            detail = "Switch back to the keyboard you were using",
            icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.KeyboardReturn),
            checked = returnAfterSnippet,
            onCheckedChange = {
                returnAfterSnippet = it
                settings.returnAfterSnippet = it
            },
        )
        ReturnKeyboardRow(settings)
    }
}

/** The keyboard's tabs, one switch each. The last content tab can't go, and its row says so. */
@Composable
private fun TabsGroup(settings: PastilleSettings) {
    var enabledModes by remember { mutableStateOf(settings.enabledModes()) }
    val context = LocalContext.current
    SettingsGroup(title = "Show in the keyboard") {
        KeyboardMode.entries.forEach { mode ->
            val on = mode in enabledModes
            SwitchRow(
                title = mode.label,
                detail = if (mode == KeyboardMode.Clipboard) CLIPBOARD_NOTE else null,
                icon = rememberVectorPainter(modeIcon(mode)),
                checked = on,
                reason = if (on && !canSwitchOff(mode, enabledModes)) LAST_TAB_REASON else null,
                onCheckedChange = { want ->
                    settings.setModeEnabled(mode, want)
                    // Off means nothing kept: clips are memory only, so clearing them is all there is to delete.
                    if (mode == KeyboardMode.Clipboard && !want) {
                        (context.applicationContext as? PastilleApplication)?.recentClipboard?.clear()
                    }
                    enabledModes = settings.enabledModes()
                },
            )
        }
    }
}

@Composable
private fun ClipboardGroup(settings: PastilleSettings) {
    var delay by remember { mutableStateOf(settings.clipboardClearDelay) }
    SettingsGroup(title = "Clipboard") {
        ChoiceRow(
            title = "Clear after copying",
            options = ClearDelayChoices,
            selected = delay,
            onSelect = {
                delay = it
                settings.clipboardClearDelay = it
            },
            icon = rememberVectorPainter(Icons.Rounded.AutoDelete),
            note = "Only clears when Pastille can confirm the clipboard still holds its own copy.",
        )
    }
}

private val ClearDelayChoices = ClipboardClearDelay.entries.map { Choice(it, it.label) }

@Composable
private fun PhotosGroup(settings: PastilleSettings) {
    var returnAfterImage by remember { mutableStateOf(settings.returnAfterImage) }
    // Follows Settings › Show in the keyboard › Images live, which another group writes.
    val version by remember { settings.changes() }.collectAsStateWithLifecycle(initialValue = 0)
    val imagesShown = remember(version) { settings.imagesEnabled }
    SettingsGroup(title = "Photos") {
        PhotoAccessRow(imagesShown)
        SwitchRow(
            title = "Return after an image",
            detail = "Leave it off to paste several images in a row",
            icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.KeyboardReturn),
            checked = returnAfterImage,
            onCheckedChange = {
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
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        KeyboardStyle.entries.forEach { style ->
            ChoiceOption(
                label = style.label,
                detail = when (style) {
                    KeyboardStyle.Auto -> "Gboard's default for this Android version"
                    KeyboardStyle.MaterialYou -> "Your wallpaper's colours"
                    else -> null
                },
                reason = if (style == KeyboardStyle.MaterialYou && !materialYouSupported) "Needs Android 12 or later" else null,
                selected = selected == style,
                onClick = { onSelect(style) },
            )
        }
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
        detail = if (imagesShown) status else "Only used by the Images tab, which is hidden.",
        notice = status.takeIf { imagesShown && partialOnly },
        mark = granted.takeIf { imagesShown },
        icon = rememberVectorPainter(Icons.Rounded.PhotoLibrary),
        onClick = {
            when (photoAccessAction(granted, partialOnly, answered)) {
                PhotoAccessAction.Ask -> launcher.launch(photoPermission())
                PhotoAccessAction.OpenSystemSettings -> context.startActivity(
                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }
        },
        trailing = { OpensChevron() },
    )
}

internal fun photoPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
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
    val isTyping = { id: String? -> (enabled + installed).firstOrNull { it.id == id }?.typing ?: true }
    var open by rememberSaveable { mutableStateOf(false) }
    // The row answers by itself: the keyboard it will really go to, with that keyboard's own icon. One
    // since uninstalled or disabled shows what takes its place (returnKeyboardChoices).
    val current = choices.first { it.selected }
    SettingsRow(
        title = "Switch back to",
        detail = if (current.subtype == null) {
            current.label
        } else {
            "${choices.first { it.value == current.value && it.subtype == null }.label} · ${current.label}"
        },
        leading = { KeyboardIcon(current.value, isTyping(current.value)) },
        onClick = { open = true },
    )
    if (open) {
        ChoiceSheet(
            title = "Switch back to",
            onDismiss = { open = false },
            // Never disabled with the two Return switches off: the keyboard button goes there too.
            note = "After a snippet or image goes in, and from the keyboard button",
            footer = if (choices.all { it.available }) {
                null
            } else {
                {
                    TextButton(
                        onClick = {
                            open = false
                            context.startActivity(Intent(AndroidSettings.ACTION_INPUT_METHOD_SETTINGS))
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) { Text("Enable keyboards") }
                }
            },
        ) {
            KeyboardChoices(choices, isTyping) { choice ->
                open = false
                chosen = choice.value to choice.subtype
                settings.setReturnKeyboard(choice.value, choice.subtype)
            }
        }
    }
}

/** Every keyboard with its own icon, its languages stepped in under it. */
@Composable
internal fun KeyboardChoices(choices: List<ReturnChoice>, isTyping: (String?) -> Boolean, onChoose: (ReturnChoice) -> Unit) {
    choices.forEachIndexed { index, choice ->
        // A language row nests under its keyboard and shows its name alone; the keyboard it belongs
        // to is the row above, and TalkBack still hears it ("French, FR · Gboard").
        val language = choice.subtype != null
        if (index > 0 && !language) ChoiceDivider()
        ChoiceOption(
            label = choice.label,
            detail = if (language) null else choice.note,
            reason = if (choice.available) null else choice.note,
            selected = choice.selected,
            indent = if (language) ChoiceStep else 0.dp,
            modifier = if (language && choice.note != null) {
                Modifier.semantics { contentDescription = "${choice.label}, ${choice.note}" }
            } else {
                Modifier
            },
            onClick = { onChoose(choice) },
            picture = if (language) null else ({ KeyboardIcon(choice.value, isTyping(choice.value)) }),
        )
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

    val tell = rememberSay()
    fun say(message: String) = tell(message, MessageKind.DONE)
    fun fail(message: String) = tell(message, MessageKind.PROBLEM)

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
                    null -> fail(FOLDER_UNREADABLE)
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
            }.onSuccess { say(it) }.onFailure { fail(EXPORT_FAILED) }
        }
    }
    val importOnce = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) scope.launch {
            val file = runCatching { BackupFiles.copyIn(context, picked) }.getOrNull()
            if (file == null) fail(IMPORT_UNREADABLE)
            else runCatching { BackupFiles.importFile(context, file) }
                .onSuccess { say(importMessage(it)) }.onFailure { fail(IMPORT_NOT_A_BACKUP) }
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
        SwitchRow(
            title = "Sync automatically",
            detail = if (on) status else "Off",
            notice = when {
                !on || problem == null -> null
                actionable -> "$place · Not syncing"
                else -> status
            },
            icon = rememberVectorPainter(Icons.Rounded.Sync),
            checked = on,
            reason = if (busy) BUSY_REASON else null,
            onCheckedChange = { want -> if (want) placeChoice = true else autoBackup.stop() },
        )
        if (uri != null) {
            SettingsRow(
                title = "Sync now",
                icon = rememberVectorPainter(Icons.Rounded.Refresh),
                reason = if (busy) BUSY_REASON else null,
                onClick = {
                    scope.launch {
                        busy = true
                        val outcome = autoBackup.backUp(force = false)
                        busy = false
                        if (outcome == AutoBackup.Outcome.Written || outcome == AutoBackup.Outcome.Unchanged) say("Synced")
                    }
                },
            )
            SettingsRow(
                title = "Restore from the synced file",
                detail = "Adds what isn't already in Pastille",
                icon = rememberVectorPainter(Icons.Rounded.Restore),
                reason = when {
                    busy -> BUSY_REASON
                    problem == BackupProblem.Access -> "Pastille lost access to this file"
                    else -> null
                },
                onClick = {
                    scope.launch {
                        val file = runCatching { BackupFiles.copyIn(context, Uri.parse(uri)) }.getOrNull()
                        val counts = file?.let { runCatching { BackupFiles.peek(it) }.getOrNull() }
                        when {
                            file == null -> fail(IMPORT_UNREADABLE)
                            counts == null -> {
                                file.delete()
                                fail(IMPORT_NOT_A_BACKUP)
                            }
                            else -> restoring = file to counts
                        }
                    }
                },
            )
            val duplicates = if (inFolder) duplicatesNote(matches, picked) else null
            SettingsRow(
                title = "Change where it syncs",
                detail = "Another file or folder, or fix access to this one",
                notice = if (actionable) status else duplicates,
                icon = rememberVectorPainter(Icons.Rounded.Backup),
                reason = if (busy) BUSY_REASON else null,
                onClick = { placeChoice = true },
                trailing = { OpensChevron() },
            )
        }
        SettingsRow(
            title = "Import a backup",
            detail = "Adds what isn't already in Pastille",
            icon = rememberVectorPainter(Icons.Rounded.FileDownload),
            // Any type: Drive and file managers label zips and old JSON exports inconsistently.
            onClick = { importOnce.launch(arrayOf("*/*")) },
            trailing = { OpensChevron() },
        )
        SettingsRow(
            title = "Export a backup",
            icon = rememberVectorPainter(Icons.Rounded.FileUpload),
            onClick = { exportOnce.launch(BackupArchive.SUGGESTED_NAME) },
            trailing = { OpensChevron() },
        )
        SettingsRow(
            title = "Share a backup",
            icon = rememberVectorPainter(Icons.Rounded.Share),
            onClick = {
                scope.launch {
                    runCatching { BackupFiles.buildForSharing(context).first }
                        .onSuccess { app.beansontoast.pastille.share.shareBackup(context, it) }
                        .onFailure { fail(SHARE_FAILED) }
                }
            },
        )
    }
    Text(
        text = SYNC_NOTE,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 12.dp),
    )
    Text(
        text = PRIVACY_NOTE,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 12.dp),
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
