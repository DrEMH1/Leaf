package com.yourapp.pdfreader.ui.reader

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourapp.pdfreader.ui.theme.IosTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkersSheet(
    state: ReaderUiState,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
    onDeleteHighlight: (String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val palette = if (state.darkMode) IosTokens.HighlightDark else IosTokens.HighlightLight
    val sortedBookmarks = remember(state.bookmarks) { state.bookmarks.sorted() }
    val highlightGroups = remember(state.highlights) {
        state.highlights.groupBy { it.groupId }.values.toList()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = IosTokens.SheetShape,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = Color.Transparent,
                divider = {}
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("Bookmarks (${sortedBookmarks.size})") }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("Highlights (${highlightGroups.size})") }
                )
            }

            Spacer(Modifier.height(14.dp))

            if (tab == 0) {
                if (sortedBookmarks.isEmpty()) {
                    EmptyTabHint("No bookmarks yet. Tap the bookmark icon while reading.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(sortedBookmarks, key = { it }) { page ->
                            MarkerRow(
                                title = "Page ${page + 1}",
                                subtitle = "Bookmark",
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = { onJump(page) },
                                onDelete = null
                            )
                        }
                    }
                }
            } else {
                if (highlightGroups.isEmpty()) {
                    EmptyTabHint("Long-press and drag across text to highlight it.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(highlightGroups, key = { it.first().groupId }) { group ->
                            val first = group.first()
                            MarkerRow(
                                title = "“${first.text}”",
                                subtitle = "Page ${first.page + 1}",
                                accent = palette[first.color] ?: palette.getValue("yellow"),
                                onClick = { onJump(first.page) },
                                onDelete = { onDeleteHighlight(first.groupId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTabHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarkerRow(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(IosTokens.ControlShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .combinedClickable(onClick = onClick, onLongClick = onDelete)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 5.dp, height = 34.dp)
                .clip(IosTokens.Pill)
                .background(accent)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete highlight",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
