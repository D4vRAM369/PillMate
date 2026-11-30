package com.d4vram.pillmate2.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.d4vram.pillmate2.data.stock.StockStore
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.d4vram.pillmate2.R
import com.d4vram.pillmate2.data.stock.StockItem
import com.d4vram.pillmate2.data.stock.StockMath
import com.d4vram.pillmate2.utils.formatQuantity

/** What the stock label should say, separated from Compose so it can be unit tested. */
sealed interface StockLabelState {
    data class Normal(val units: Double) : StockLabelState
    data class Low(val units: Double) : StockLabelState
    data object Empty : StockLabelState
}

fun stockLabelState(item: StockItem): StockLabelState = when {
    item.units <= 0.0 -> StockLabelState.Empty
    StockMath.isLow(item) -> StockLabelState.Low(item.units)
    else -> StockLabelState.Normal(item.units)
}

/** «Quedan 12», «Quedan 5 ⚠️» or «Sin stock». Draws nothing when [item] is null. */
@Composable
fun StockLabel(item: StockItem?, modifier: Modifier = Modifier) {
    if (item == null) return
    val state = stockLabelState(item)
    val text = when (state) {
        is StockLabelState.Normal -> stringResource(R.string.stock_left, formatQuantity(state.units))
        is StockLabelState.Low -> stringResource(R.string.stock_left, formatQuantity(state.units)) + " ⚠️"
        StockLabelState.Empty -> stringResource(R.string.stock_empty)
    }
    val color = if (state is StockLabelState.Normal) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.error
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = color,
        modifier = modifier
    )
}

/**
 * Stock per medication id for the cards, collected once per screen. Empty while the
 * "Track stock" switch is off, so no label appears anywhere (stored numbers are kept).
 */
@Composable
fun rememberVisibleStock(): Map<String, StockItem> {
    val context = LocalContext.current
    val store = remember { StockStore(context) }
    val enabled by store.enabled.collectAsState(initial = false)
    val items by store.items.collectAsState(initial = emptyMap())
    return if (enabled) items else emptyMap()
}
