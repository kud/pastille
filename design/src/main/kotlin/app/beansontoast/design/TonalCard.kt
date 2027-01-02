package app.beansontoast.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/** The card of a sheet: one quiet rounded container with a hairline border and no shadow. */
@Composable
internal fun TonalCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(TONAL_CARD_SHAPE)
            .background(scheme.surfaceContainerHigh)
            .border(TONAL_BORDER_WIDTH, scheme.outlineVariant.copy(alpha = TONAL_BORDER_ALPHA), TONAL_CARD_SHAPE),
        content = content,
    )
}

/** A quiet hairline between the rows of a [TonalCard]. */
@Composable
internal fun TonalDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = TONAL_BORDER_WIDTH,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = TONAL_DIVIDER_ALPHA),
    )
}

internal val TONAL_CARD_SHAPE = RoundedCornerShape(20.dp)
internal val TONAL_BORDER_WIDTH = 0.5.dp
internal const val TONAL_BORDER_ALPHA = 0.35f
internal const val TONAL_DIVIDER_ALPHA = 0.4f
