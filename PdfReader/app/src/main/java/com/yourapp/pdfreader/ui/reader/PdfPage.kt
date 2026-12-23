package com.yourapp.pdfreader.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.yourapp.pdfreader.data.HighlightEntity
import com.yourapp.pdfreader.ui.components.impact
import com.yourapp.pdfreader.ui.theme.IosTokens

@Composable
fun PdfPage(
    index: Int,
    darkMode: Boolean,
    colorFilter: ColorFilter?,
    highlights: List<HighlightEntity>,
    selection: SelectionState?,
    loadAspect: suspend (Int) -> Float,
    renderPage: suspend (Int, Int) -> ImageBitmap?,
    onTap: () -> Unit,
    onStartSelection: (Float, Float) -> Unit,
    onExtendSelection: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var size by remember { mutableStateOf(IntSize.Zero) }

    val aspect by produceState(initialValue = 0.707f, key1 = index) {
        value = loadAspect(index).coerceIn(0.3f, 3.0f)
    }

    val image by produceState<ImageBitmap?>(initialValue = null, key1 = index, key2 = size.width) {
        if (size.width > 0) {
            value = renderPage(index, size.width)
        }
    }

    val palette = if (darkMode) IosTokens.HighlightDark else IosTokens.HighlightLight
    val highlightAlpha = if (darkMode) 0.42f else 0.48f
    val blendMode = if (darkMode) BlendMode.SrcOver else BlendMode.Multiply
    val paperBg = if (darkMode) Color(0xFF1C1C1E) else Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .onSizeChanged { size = it }
            .shadow(10.dp, RoundedCornerShape(6.dp))
            .background(paperBg)
            .pointerInput(index) {
                detectTapGestures(onTap = { onTap() })
            }
            .pointerInput(index) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { pos ->
                        if (size.width > 0 && size.height > 0) {
                            haptic.impact()
                            onStartSelection(
                                (pos.x / size.width).coerceIn(0f, 1f),
                                (pos.y / size.height).coerceIn(0f, 1f)
                            )
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) {
                            onExtendSelection(
                                (change.position.x / size.width).coerceIn(0f, 1f),
                                (change.position.y / size.height).coerceIn(0f, 1f)
                            )
                        }
                    }
                )
            }
    ) {
        image?.let { img ->
            Image(
                bitmap = img,
                contentDescription = "Page ${index + 1}",
                contentScale = ContentScale.FillBounds,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            highlights.forEach { h ->
                val baseColor = palette[h.color] ?: palette.getValue("yellow")
                drawRect(
                    color = baseColor.copy(alpha = highlightAlpha),
                    topLeft = Offset(h.left * this.size.width, h.top * this.size.height),
                    size = Size(
                        ((h.right - h.left) * this.size.width).coerceAtLeast(2f),
                        ((h.bottom - h.top) * this.size.height).coerceAtLeast(2f)
                    ),
                    blendMode = blendMode
                )
            }

            if (selection != null && selection.page == index) {
                val activeColor = IosTokens.LightScheme.primary.copy(alpha = 0.28f)
                selection.rects.forEach { r ->
                    drawRect(
                        color = activeColor,
                        topLeft = Offset(r.left * this.size.width, r.top * this.size.height),
                        size = Size(
                            ((r.right - r.left) * this.size.width).coerceAtLeast(2f),
                            ((r.bottom - r.top) * this.size.height).coerceAtLeast(2f)
                        )
                    )
                }
            }
        }
    }
}
