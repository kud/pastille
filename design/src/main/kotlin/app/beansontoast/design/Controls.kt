package app.beansontoast.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A settings row with a switch. The whole row is the one target, for a finger and for TalkBack: the
 * switch only draws the state. Same lines and [reason] rule as [SettingsRow].
 */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: Painter? = null,
    notice: String? = null,
    reason: String? = null,
) {
    val select = rememberSelectHaptic()
    RowFrame(
        title = title,
        modifier = modifier,
        action = Modifier.toggleable(value = checked, enabled = reason == null, role = Role.Switch) {
            select()
            onCheckedChange(it)
        },
        icon = icon,
        reason = reason,
        notice = notice,
        detail = detail,
        // Material's own disabled colours are its one fade: faded twice, a switch locked on can't be read.
        trailing = { StateSwitch(checked, enabled = reason == null) },
    )
}

/** A switch that only draws its state, a check on its thumb when on; the row around it takes the tap. */
@Composable
fun StateSwitch(checked: Boolean, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        enabled = enabled,
        thumbContent = if (checked) {
            { Icon(painterResource(R.drawable.gamme_check), contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
        } else {
            null
        },
    )
}

/**
 * A choice among a short list, as a settings row: segments under its name when [SegmentFit] says
 * every label fits at this width and font size, else a [ChoiceRow] and its sheet. Options with an
 * icon draw it over their label, chosen or not, and four of them go two by two before the sheet.
 */
@Composable
fun <T> OptionsRow(
    title: String,
    options: List<Choice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    reason: String? = null,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val style = MaterialTheme.typography.labelMedium
        val pictured = options.isNotEmpty() && options.all { it.icon != null }
        val labels = options.map { it.label }
        val inRow = measureLabels(labels, maxWidth - ROW_PADDING * 2, style, glyph = glyphWidth(options))
        val inSquare = measureLabels(labels, maxWidth - ROW_PADDING * 2, style, glyph = glyphWidth(options), columns = 2)
        // A wrapped label under a picture reads worse than a square, so pictures ask for one line in the row.
        val square = pictured && options.size == 4 && SegmentFit.lines(inRow.labels) != 1
        val fit = if (square) inSquare else inRow
        val lines = SegmentFit.lines(fit.labels)
        if (lines == null) {
            ChoiceRow(title, options, selected, onSelect, icon = icon, reason = reason)
            return@BoxWithConstraints
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(LocalRowSurface.current)
                .padding(horizontal = ROW_PADDING, vertical = 12.dp),
        ) {
            // The name and its line are said once, as the track's description, not again as loose text.
            Row(Modifier.clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    RowIcon(icon, rowFade(reason))
                    Spacer(Modifier.width(16.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = rowFade(reason))
                    RowLine(reason, notice = null, detail = null)
                }
            }
            SegmentedTrack(
                title, options, selected, onSelect, reason, style,
                layout = if (pictured) SegmentLayout.Pictured else if (fit.inline) SegmentLayout.Inline else SegmentLayout.Stacked,
                lines = lines,
                modifier = Modifier.padding(top = 10.dp),
                columns = if (square) 2 else options.size,
            )
        }
    }
}

/**
 * A settings row whose options are too many or too long for segments: it shows the current one, and
 * a tap opens a [ChoiceSheet], never a floating menu. [note] is a sentence the sheet says above them.
 */
@Composable
fun <T> ChoiceRow(
    title: String,
    options: List<Choice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    reason: String? = null,
    note: String? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    SettingsRow(
        title = title,
        modifier = modifier,
        detail = options.firstOrNull { it.value == selected }?.label,
        icon = icon,
        reason = reason,
        onClick = { open = true },
    )
    if (open) {
        ChoiceSheet(
            title = title,
            options = options,
            selected = selected,
            onSelect = {
                open = false
                onSelect(it)
            },
            onDismiss = { open = false },
            note = note,
        )
    }
}

/** A list of choices in a sheet titled with the setting, one [ChoiceOption] each; choosing closes it. */
@Composable
fun <T> ChoiceSheet(
    title: String,
    options: List<Choice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    note: String? = null,
) {
    ChoiceSheet(title, onDismiss, note) {
        options.forEachIndexed { index, option ->
            if (index > 0) ChoiceDivider()
            ChoiceOption(
                label = option.label,
                selected = option.value == selected,
                onClick = { onSelect(option.value) },
                detail = option.detail,
                reason = option.reason,
            )
        }
    }
}

/**
 * The same sheet for a list the app lays out itself: [ChoiceOption]s with pictures or steps, and
 * [ChoiceDivider]s between them. [footer] goes under the card: the way to get more choices, say.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChoiceSheet(
    title: String,
    onDismiss: () -> Unit,
    note: String? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    choices: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        // The page goes clearly behind: under Material's 32 % a control there still reads as live.
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = SHEET_SCRIM_ALPHA),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            if (note != null) Box(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 16.dp)) { QuietText(note) }
            TonalCard(Modifier.selectableGroup(), content = choices)
            footer?.invoke(this)
        }
    }
}

/** The hairline between two choices of a [ChoiceSheet], from the names on. */
@Composable
fun ChoiceDivider() = TonalDivider(Modifier.padding(start = 52.dp, end = 16.dp))

/**
 * One choice as a full-width row, in a [ChoiceSheet] or listed openly in a [SettingsGroup] (inside a
 * `selectableGroup`). The chosen one carries a check and a semibold name, so it never rests on
 * colour; TalkBack hears a radio button. [indent] moves it right, to a row's text column or one step
 * under the choice it belongs to ([ChoiceStep]). [picture] is the option's own, 24 dp after the check
 * and decorative to TalkBack; an option one step in lines its name up with the pictured one above.
 */
@Composable
fun ChoiceOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    reason: String? = null,
    indent: Dp = 0.dp,
    picture: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val select = rememberSelectHaptic()
    Row(
        modifier
            .fillMaxWidth()
            .background(LocalRowSurface.current)
            .selectable(
                selected = selected,
                enabled = reason == null,
                role = Role.RadioButton,
                onClick = {
                    if (!selected) select()
                    onClick()
                },
            )
            .heightIn(min = 56.dp)
            .padding(start = ROW_PADDING + indent, end = ROW_PADDING, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(painterResource(R.drawable.gamme_check), contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        if (picture != null) {
            Box(rowFade(reason).size(24.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) { picture() }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                modifier = rowFade(reason),
            )
            RowLine(reason, notice = null, detail = detail)
        }
    }
}

/** A [ChoiceOption]'s check and the gap after it: one step of indent lines a check up under the name above. */
val ChoiceStep = 36.dp

private val ROW_PADDING = 16.dp
private const val SHEET_SCRIM_ALPHA = 0.6f
