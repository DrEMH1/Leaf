package com.yourapp.pdfreader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.yourapp.pdfreader.ui.theme.IosTokens

@Composable
fun GlassBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val tint by animateColorAsState(
        targetValue = if (dark) Color(0xD11C1C1E) else Color(0xD1FFFFFF),
        animationSpec = tween(450),
        label = "glassTint"
    )
    val hairline by animateColorAsState(
        targetValue = if (dark) Color(0x33FFFFFF) else Color(0x1F000000),
        animationSpec = tween(450),
        label = "glassHairline"
    )

    Row(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = IosTokens.Pill,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.18f)
            )
            .clip(IosTokens.Pill)
            .background(tint)
            .border(IosTokens.Hairline, hairline, IosTokens.Pill)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
