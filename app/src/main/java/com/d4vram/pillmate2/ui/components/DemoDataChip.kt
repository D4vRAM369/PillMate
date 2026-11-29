package com.d4vram.pillmate2.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.d4vram.pillmate2.R

/** One-tap removal of the sample data; shown only while demo rows exist. */
@Composable
fun DemoDataChip(onRemove: () -> Unit, modifier: Modifier = Modifier) {
    AssistChip(
        onClick = onRemove,
        label = { Text(stringResource(R.string.demo_chip_remove)) },
        leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
        modifier = modifier
    )
}
