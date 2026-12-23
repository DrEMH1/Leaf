package com.yourapp.pdfreader.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yourapp.pdfreader.data.BookEntity
import com.yourapp.pdfreader.data.CoverStore
import com.yourapp.pdfreader.ui.components.PillButton
import com.yourapp.pdfreader.ui.components.impact
import com.yourapp.pdfreader.ui.components.pressScale
import com.yourapp.pdfreader.ui.theme.IosTokens

@Composable
fun LibraryScreen(
    vm: LibraryViewModel,
    coverStore: CoverStore,
    onOpen: (String) -> Unit
) {
    val books by vm.books.collectAsStateWithLifecycle()
    val importing by vm.importing.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var pendingDelete by remember { mutableStateOf<BookEntity?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importPdf(uri)
    }
    val openPicker: () -> Unit = { picker.launch(arrayOf("application/pdf")) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.weight(1f)
            )
            if (books.isNotEmpty()) {
                PillButton(
                    label = if (importing) "Importing…" else "Import",
                    enabled = !importing,
                    onClick = openPicker
                )
            }
        }

        error?.let { message ->
            Text(
                text = "$message (tap to dismiss)",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.dismissError() }
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        if (books.isEmpty()) {
            EmptyLibrary(
                importing = importing,
                onImport = openPicker,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(books, key = { it.id }) { book ->
                    BookCard(
                        book = book,
                        coverStore = coverStore,
                        onClick = { onOpen(book.id) },
                        onLongPress = {
                            haptic.impact()
                            pendingDelete = book
                        }
                    )
                }
            }
        }
    }

    pendingDelete?.let { book ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete \"${book.title}\"?") },
            text = {
                Text(
                    "This removes the book, its bookmarks, and its highlights from this app. " +
                        "Your PDF file is not deleted."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(book)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BookCard(
    book: BookEntity,
    coverStore: CoverStore,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val progress = if (book.pageCount == 0) 0f else (book.lastPage + 1f) / book.pageCount

    Column(Modifier.pressScale(onClick = onClick, onLongClick = onLongPress)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .shadow(
                    elevation = 14.dp,
                    shape = IosTokens.CardShape,
                    ambientColor = Color.Black.copy(alpha = 0.12f),
                    spotColor = Color.Black.copy(alpha = 0.12f)
                )
                .clip(IosTokens.CardShape)
        ) {
            AsyncCover(book = book, coverStore = coverStore, modifier = Modifier.fillMaxSize())
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = book.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(IosTokens.Pill),
            trackColor = MaterialTheme.colorScheme.outline
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "${(progress * 100).toInt()}% · p. ${book.lastPage + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyLibrary(
    importing: Boolean,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Your library is empty",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Import a PDF from your device to start reading. " +
                "Your place, bookmarks and highlights stay on this phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        PillButton(
            label = if (importing) "Importing…" else "Import PDF",
            enabled = !importing,
            onClick = onImport
        )
    }
}
