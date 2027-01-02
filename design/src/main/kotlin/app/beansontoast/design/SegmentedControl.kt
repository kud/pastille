package app.beansontoast.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One option of a choice. [icon] shows in a [SegmentedControl], where the check takes its place once
 * chosen, and in an [OptionsRow], where it stays: there it pictures what the option does. [detail]
 * and [reason] show where the option is a row. [reason] is the only way to make an
 * option unavailable, so it always says why.
 */
@Immutable
class Choice<T>(
    val value: T,
    val label: String,
    val detail: String? = null,
    val reason: String? = null,
    val icon: Painter? = null,
)

/**
 * A choice that stands on its own, outside a settings row (a screen's two views, a sheet's "save
 * as"): a calm recessed track with a softly tinted pill on the chosen option, never colour alone: the
 * pill's edge, a check and a heavier label say it too. The labels sit beside their check while they
 * all fit, else under it, wrapping; none is ever cut, whatever the language or font size.
 *
 * [label] names the choice to TalkBack, which then reads each option as a radio button. [reason]
 * disables it: TalkBack hears it with the name, and the caller shows it in words nearby.
 */
@Composable
fun <T> SegmentedControl(
    label: String,
    options: List<Choice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    reason: String? = null,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val style = MaterialTheme.typography.labelLarge
        val fit = measureLabels(options.map { it.label }, maxWidth, style, glyph = glyphWidth(options))
        SegmentedTrack(label, options, selected, onSelect, reason, style, if (fit.inline) SegmentLayout.Inline else SegmentLayout.Stacked, fit.lines)
    }
}

/** Where a segment's glyph goes: beside the label, above it, or above it as a picture that stays once chosen. */
internal enum class SegmentLayout { Inline, Stacked, Pictured }

/** How a list of labels sits in equal segments: [inline] beside the check, else on [lines] under it. */
internal class LabelFit(val labels: List<SegmentFit.Label>, val inline: Boolean) {
    val lines: Int get() = labels.maxOfOrNull { it.lines } ?: 1
}

/** Measures every label, in its heavier (chosen) weight, at the width one segment of [trackWidth] leaves it. */
@Composable
internal fun measureLabels(labels: List<String>, trackWidth: Dp, style: TextStyle, glyph: Dp, columns: Int = labels.size): LabelFit {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val bold = style.copy(fontWeight = FontWeight.SemiBold)
    return remember(labels, trackWidth, bold, glyph, columns, density, measurer) {
        val count = columns.coerceAtLeast(1)
        val textWidth = (trackWidth - TRACK_PADDING * 2 - TRACK_GAP * (count - 1)) / count - SEGMENT_INSET * 2
        val (px, inlinePx) = with(density) { textWidth.roundToPx().coerceAtLeast(1) to (textWidth - glyph).roundToPx() }
        fun width(text: String) = measurer.measure(text, bold, softWrap = false, maxLines = 1).size.width
        LabelFit(
            labels = labels.map { text ->
                SegmentFit.Label(
                    longestWordFits = text.split(' ').filter { it.isNotEmpty() }.all { width(it) <= px },
                    lines = measurer.measure(text, bold, constraints = Constraints(maxWidth = px)).lineCount,
                )
            },
            inline = labels.all { width(it) <= inlinePx },
        )
    }
}

internal fun glyphWidth(options: List<Choice<*>>): Dp =
    if (options.any { it.icon != null }) ICON_SIZE + ICON_GAP else CHECK_SIZE + CHECK_GAP

@Composable
internal fun <T> SegmentedTrack(
    label: String,
    options: List<Choice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    reason: String?,
    style: TextStyle,
    layout: SegmentLayout,
    lines: Int,
    modifier: Modifier = Modifier,
    columns: Int = options.size,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val fill = if (LocalRowSurface.current != Color.Transparent) scheme.surfaceContainerLow else scheme.surfaceContainerHigh
    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (reason == null) 1f else DISABLED_TRACK_ALPHA)
            .clip(TRACK_SHAPE)
            .background(fill)
            .border(TONAL_BORDER_WIDTH, scheme.outlineVariant.copy(alpha = 0.4f), TRACK_SHAPE)
            .padding(TRACK_PADDING)
            .selectableGroup()
            .semantics { contentDescription = if (reason == null) label else "$label, $reason" },
        verticalArrangement = Arrangement.spacedBy(TRACK_GAP),
    ) {
        options.chunked(columns.coerceAtLeast(1)).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(TRACK_GAP), verticalAlignment = Alignment.CenterVertically) {
                line.forEach { option ->
                    val chosen = option.value == selected
                    Segment(option, chosen, enabled = reason == null, style, layout, lines) {
                        if (!chosen) {
                            haptics.select()
                            onSelect(option.value)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.Segment(
    option: Choice<*>,
    selected: Boolean,
    enabled: Boolean,
    style: TextStyle,
    layout: SegmentLayout,
    lines: Int,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val inline = layout == SegmentLayout.Inline
    val pictured = layout == SegmentLayout.Pictured
    val pillBase = if (LocalRowSurface.current != Color.Transparent) scheme.surfaceContainerHigh else scheme.surfaceContainerHighest
    val fill by animateColorAsState(
        if (selected) lerp(pillBase, scheme.primary, PILL_TINT) else Color.Transparent, snappyOrFade(), label = "segFill",
    )
    val border by animateColorAsState(
        if (selected) scheme.primary.copy(alpha = 0.52f) else Color.Transparent, snappyOrFade(), label = "segBorder",
    )
    val ink by animateColorAsState(if (selected || pictured) scheme.onSurface else scheme.onSurfaceVariant, snappyOrFade(), label = "segText")
    val interaction = remember { MutableInteractionSource() }
    val frame = Modifier
        .weight(1f)
        .heightIn(min = 44.dp)
        .pressScale(rememberPress(interaction))
        .clip(PILL_SHAPE)
        .background(fill)
        .border(1.dp, border, PILL_SHAPE)
        .selectable(
            selected = selected,
            enabled = enabled,
            interactionSource = interaction,
            indication = rememberFocusIndication(PILL_SHAPE, layerColor = ink),
            role = Role.RadioButton,
            onClick = onClick,
        )
        .padding(horizontal = 6.dp, vertical = if (inline) 10.dp else 8.dp)
    val text = @Composable {
        Text(
            text = option.label,
            style = style,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = ink,
            textAlign = TextAlign.Center,
            minLines = if (inline) 1 else lines,
        )
    }
    if (pictured) {
        // Every segment draws the same picture and label in the same place; only the corner check comes and goes.
        Box(frame) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                option.icon?.let { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(PICTURE_SIZE)) }
                Spacer(Modifier.height(6.dp))
                text()
            }
            if (selected) SegmentGlyph(null, true, CHECK_SIZE, Modifier.align(Alignment.TopEnd))
        }
    } else if (inline) {
        Row(frame, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (selected || option.icon != null) {
                SegmentGlyph(option.icon, selected, if (option.icon != null) ICON_SIZE else CHECK_SIZE)
                Spacer(Modifier.width(if (option.icon != null) ICON_GAP else CHECK_GAP))
            }
            text()
        }
    } else {
        // The glyph's place is kept on every segment, so choosing never moves a label.
        Column(frame, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(if (option.icon != null) ICON_SIZE else CHECK_SIZE)) {
                if (selected || option.icon != null) SegmentGlyph(option.icon, selected, if (option.icon != null) ICON_SIZE else CHECK_SIZE)
            }
            Spacer(Modifier.height(2.dp))
            text()
        }
    }
}

@Composable
private fun SegmentGlyph(icon: Painter?, selected: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Icon(
        if (selected || icon == null) painterResource(R.drawable.gamme_check) else icon,
        contentDescription = null,
        tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
        modifier = modifier.size(size),
    )
}

internal const val PILL_TINT = 0.16f
private const val DISABLED_TRACK_ALPHA = 0.55f
private val PILL_SHAPE = RoundedCornerShape(12.dp)
private val TRACK_SHAPE = RoundedCornerShape(16.dp)
private val TRACK_PADDING = 4.dp
private val TRACK_GAP = 4.dp

/** A segment's own padding plus its 1 dp edge. */
private val SEGMENT_INSET = 7.dp
private val CHECK_SIZE = 14.dp
private val CHECK_GAP = 3.dp
private val ICON_SIZE = 18.dp
private val ICON_GAP = 6.dp
private val PICTURE_SIZE = 24.dp
