package com.yourapp.pdfreader.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yourapp.pdfreader.ui.components.GlassBar
import com.yourapp.pdfreader.ui.components.impact
import com.yourapp.pdfreader.ui.components.tick
import com.yourapp.pdfreader.ui.theme.IosTokens
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReaderScreen(
    vm: ReaderViewModel,
    onBack: () -> Unit,
    onDarkModeChanged: (Boolean) -> Unit
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val colorFilter = if (s.darkMode) IosTokens.DarkPageFilter else null

    var showGoTo by remember { mutableStateOf(false) }
    var showMarkers by remember { mutableStateOf(false) }

    LaunchedEffect(s.darkMode) {
        onDarkModeChanged(s.darkMode)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            s.loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            s.error != null -> {
                Text(
                    text = s.error ?: "Unable to open PDF",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    textAlign = TextAlign.Center
                )
            }

            s.pageCount > 0 -> {
                if (s.viewMode == ViewMode.PAGED) {
                    val pagerState = rememberPagerState(
                        initialPage = s.initialPage.coerceIn(0, s.pageCount - 1)
                    ) { s.pageCount }

                    LaunchedEffect(pagerState) {
                        snapshotFlow { pagerState.currentPage }
                            .distinctUntilChanged()
                            .collect { page ->
                                if (page != vm.state.value.currentPage) {
                                    haptic.tick()
                                    vm.onPageChanged(page, 0)
                                }
                            }
                    }

                    LaunchedEffect(s.jumpToken) {
                        if (s.jumpToken > 0) {
                            pagerState.animateScrollToPage(s.jumpPage.coerceIn(0, s.pageCount - 1))
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        pageSpacing = 12.dp
                    ) { index ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            PdfPage(
                                index = index,
                                darkMode = s.darkMode,
                                colorFilter = colorFilter,
                                highlights = s.highlights.filter { it.page == index },
                                selection = s.selection,
                                loadAspect = vm::pageAspect,
                                renderPage = vm::renderPage,
                                onTap = {
                                    if (s.selection != null) vm.clearSelection()
                                    else vm.toggleChrome()
                                },
                                onStartSelection = { x, y -> vm.startSelection(index, x, y) },
                                onExtendSelection = { x, y -> vm.extendSelection(index, x, y) }
                            )
                        }
                    }
                } else {
                    val listState = rememberLazyListState(
                        initialFirstVisibleItemIndex = s.initialPage.coerceIn(0, s.pageCount - 1),
                        initialFirstVisibleItemScrollOffset = s.initialScrollOffset.coerceAtLeast(0)
                    )

                    LaunchedEffect(listState) {
                        snapshotFlow {
                            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                        }
                            .distinctUntilChanged()
                            .collect { (page, offset) ->
                                vm.onPageChanged(page, offset)
                            }
                    }

                    LaunchedEffect(s.jumpToken) {
                        if (s.jumpToken > 0) {
                            listState.animateScrollToItem(s.jumpPage.coerceIn(0, s.pageCount - 1))
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = 92.dp,
                            bottom = 92.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(s.pageCount, key = { it }) { index ->
                            PdfPage(
                                index = index,
                                darkMode = s.darkMode,
                                colorFilter = colorFilter,
                                highlights = s.highlights.filter { it.page == index },
                                selection = s.selection,
                                loadAspect = vm::pageAspect,
                                renderPage = vm::renderPage,
                                onTap = {
                                    if (s.selection != null) vm.clearSelection()
                                    else vm.toggleChrome()
                                },
                                onStartSelection = { x, y -> vm.startSelection(index, x, y) },
                                onExtendSelection = { x, y -> vm.extendSelection(index, x, y) }
                            )
                        }
                    }
                }
            }
        }

        // Floating glass top bar
        AnimatedVisibility(
            visible = s.chromeVisible && !s.loading,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(spring(dampingRatio = 0.8f)) { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            GlassBar(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth()
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = s.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    haptic.impact()
                    vm.toggleBookmark()
                }) {
                    val isBookmarked = s.currentPage in s.bookmarks
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = { showMarkers = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Highlight,
                        contentDescription = "Bookmarks and Highlights",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = {
                    haptic.tick()
                    vm.toggleDarkMode()
                }) {
                    Icon(
                        imageVector = if (s.darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle Light or Dark Mode",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Selection popover above the bottom bar
        AnimatedVisibility(
            visible = s.selection != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp)
        ) {
            SelectionPopover(
                darkMode = s.darkMode,
                onSelectColor = { color -> vm.highlightSelection(color) },
                onDismiss = { vm.clearSelection() }
            )
        }

        // Floating glass bottom bar
        AnimatedVisibility(
            visible = s.chromeVisible && !s.loading && s.pageCount > 0,
            enter = fadeIn() + slideInVertically(spring(dampingRatio = 0.8f)) { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            GlassBar(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
            ) {
                IconButton(onClick = {
                    haptic.tick()
                    vm.setViewMode(
                        if (s.viewMode == ViewMode.PAGED) ViewMode.CONTINUOUS else ViewMode.PAGED
                    )
                }) {
                    Icon(
                        imageVector = if (s.viewMode == ViewMode.PAGED) {
                            Icons.Outlined.ViewStream
                        } else {
                            Icons.Outlined.AutoStories
                        },
                        contentDescription = "Switch View Mode",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${s.currentPage + 1} / ${s.pageCount}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showGoTo = true }
                        .padding(vertical = 8.dp)
                )
                Text(
                    text = "${(((s.currentPage + 1f) / s.pageCount) * 100).toInt()}%",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
    }

    if (showGoTo) {
        GoToPageSheet(
            current = s.currentPage,
            total = s.pageCount,
            onDismiss = { showGoTo = false },
            onGo = { page ->
                vm.jumpToPage(page)
                showGoTo = false
            }
        )
    }

    if (showMarkers) {
        MarkersSheet(
            state = s,
            onDismiss = { showMarkers = false },
            onJump = { page ->
                vm.jumpToPage(page)
                showMarkers = false
            },
            onDeleteHighlight = vm::deleteHighlight
        )
    }
}
