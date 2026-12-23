package com.yourapp.pdfreader.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.yourapp.pdfreader.ui.components.impact
import com.yourapp.pdfreader.ui.components.pressScale
import com.yourapp.pdfreader.ui.theme.IosTokens

@Composable
fun SelectionPopover(
    darkMode: Boolean,
    onSelectColor: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val palette = if (darkMode) IosTokens.HighlightDark else IosTokens.HighlightLight
    val bg = if (darkMode) Color(0xE82C2C2E) else Color(0xF0FFFFFF)
    val hairline = if (darkMode) Color(0x33FFFFFF) else Color(0x1F000000)

    Row(
        modifier = modifier
            .shadow(16.dp, IosTokens.Pill, ambientColor = Color.Black.copy(alpha = 0.2f))
            .clip(IosTokens.Pill)
            .background(bg)
            .border(IosTokens.Hairline, hairline, IosTokens.Pill)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("yellow", "green", "blue", "pink").forEach { name ->
            val color = palette.getValue(name)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .pressScale(onClick = {
                        haptic.impact()
                        onSelectColor(name)
                    })
                    .clip(CircleShape)
                    .background(color)
                    .border(IosTokens.Hairline, Color.Black.copy(alpha = 0.22f), CircleShape)
            )
        }
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "Clear selection",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable { onDismiss() }
                .padding(2.dp)
        )
    }
}
