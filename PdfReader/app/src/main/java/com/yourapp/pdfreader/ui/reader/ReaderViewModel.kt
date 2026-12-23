package com.yourapp.pdfreader.ui.reader

import android.content.Context
import android.graphics.RectF
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.pdfreader.data.BookRepository
import com.yourapp.pdfreader.data.HighlightEntity
import com.yourapp.pdfreader.pdf.PageText
import com.yourapp.pdfreader.pdf.PdfDocumentManager
import com.yourapp.pdfreader.pdf.PdfTextExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class ViewMode { PAGED, CONTINUOUS }

data class SelectionState(
    val page: Int,
    val anchor: Int,
    val focus: Int,
    val rects: List<RectF>,
    val text: String
)

data class ReaderUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val title: String = "",
    val pageCount: Int = 0,
    val initialPage: Int = 0,
    val initialScrollOffset: Int = 0,
    val currentPage: Int = 0,
    val scrollOffset: Int = 0,
    val viewMode: ViewMode = ViewMode.PAGED,
    val darkMode: Boolean = false,
    val chromeVisible: Boolean = true,
    val bookmarks: Set<Int> = emptySet(),
    val highlights: List<HighlightEntity> = emptyList(),
    val selection: SelectionState? = null,
    val jumpPage: Int = 0,
    val jumpToken: Int = 0
)

class ReaderViewModel(
    private val bookId: String,
    private val repo: BookRepository,
    private val extractor: PdfTextExtractor,
    private val appContext: Context,
    private val appScope: CoroutineScope
) : ViewModel() {

    private val _state = MutableStateFlow(ReaderUiState())
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    private var docManager: PdfDocumentManager? = null
    private var bookUri: Uri? = null
    private var saveJob: Job? = null
    private val pageTextCache = mutableMapOf<Int, PageText>()

    init {
        viewModelScope.launch {
            try {
                val book = repo.getBook(bookId)
                    ?: run {
                        _state.update { it.copy(loading = false, error = "Book not found") }
                        return@launch
                    }

                val uri = Uri.parse(book.uri)
                bookUri = uri
                val manager = PdfDocumentManager(appContext, uri)
                manager.open()
                docManager = manager

                val total = manager.pageCount
                val startPage = if (total > 0) book.lastPage.coerceIn(0, total - 1) else 0
                val mode = if (book.viewMode == ViewMode.CONTINUOUS.name) {
                    ViewMode.CONTINUOUS
                } else {
                    ViewMode.PAGED
                }

                _state.update {
                    it.copy(
                        loading = false,
                        title = book.title,
                        pageCount = total,
                        initialPage = startPage,
                        initialScrollOffset = book.lastScrollOffset,
                        currentPage = startPage,
                        scrollOffset = book.lastScrollOffset,
                        viewMode = mode
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Unable to open this PDF"
                    )
                }
            }
        }

        repo.observeBookmarks(bookId)
            .onEach { list ->
                _state.update { it.copy(bookmarks = list.map { b -> b.page }.toSet()) }
            }
            .launchIn(viewModelScope)

        repo.observeHighlights(bookId)
            .onEach { list ->
                _state.update { it.copy(highlights = list) }
            }
            .launchIn(viewModelScope)
    }

    suspend fun renderPage(index: Int, targetWidth: Int): ImageBitmap? {
        val manager = docManager ?: return null
        return runCatching { manager.renderPage(index, targetWidth) }.getOrNull()
    }

    suspend fun pageAspect(index: Int): Float {
        val manager = docManager ?: return 0.707f
        return runCatching { manager.pageAspect(index) }.getOrDefault(0.707f)
    }

    fun onPageChanged(page: Int, scrollOffset: Int = 0) {
        val clamped = page.coerceIn(0, (_state.value.pageCount - 1).coerceAtLeast(0))
        _state.update {
            it.copy(
                currentPage = clamped,
                scrollOffset = scrollOffset,
                selection = if (it.selection?.page == clamped) it.selection else null
            )
        }
        scheduleSave()
    }

    fun jumpToPage(page: Int) {
        val clamped = page.coerceIn(0, (_state.value.pageCount - 1).coerceAtLeast(0))
        _state.update {
            it.copy(
                currentPage = clamped,
                scrollOffset = 0,
                jumpPage = clamped,
                jumpToken = it.jumpToken + 1,
                selection = null
            )
        }
        scheduleSave()
    }

    fun setViewMode(mode: ViewMode) {
        _state.update {
            it.copy(
                viewMode = mode,
                initialPage = it.currentPage,
                initialScrollOffset = 0,
                selection = null
            )
        }
        scheduleSave()
    }

    fun toggleDarkMode() {
        _state.update { it.copy(darkMode = !it.darkMode) }
    }

    fun toggleChrome() {
        _state.update { it.copy(chromeVisible = !it.chromeVisible) }
    }

    fun toggleBookmark() {
        val page = _state.value.currentPage
        viewModelScope.launch {
            repo.toggleBookmark(bookId, page)
        }
    }

    fun startSelection(page: Int, x: Float, y: Float) {
        val uri = bookUri ?: return
        viewModelScope.launch {
            val pt = getOrLoadPageText(uri, page) ?: return@launch
            val idx = pt.charIndexAt(x, y)
            if (idx < 0) return@launch

            // Expand initial long-press to full word bounds for a natural iOS feel
            val (wordStart, wordEnd) = expandToWord(pt, idx)
            val rects = pt.rectsBetween(wordStart, wordEnd)
            val text = pt.textBetween(wordStart, wordEnd)
            if (rects.isEmpty() || text.isBlank()) return@launch

            _state.update {
                it.copy(
                    selection = SelectionState(
                        page = page,
                        anchor = wordStart,
                        focus = wordEnd,
                        rects = rects,
                        text = text
                    )
                )
            }
        }
    }

    fun extendSelection(page: Int, x: Float, y: Float) {
        val current = _state.value.selection ?: return
        if (current.page != page) return
        val uri = bookUri ?: return
        viewModelScope.launch {
            val pt = getOrLoadPageText(uri, page) ?: return@launch
            val idx = pt.charIndexAt(x, y)
            if (idx < 0) return@launch

            val rects = pt.rectsBetween(current.anchor, idx)
            val text = pt.textBetween(current.anchor, idx)
            if (rects.isEmpty()) return@launch

            _state.update {
                it.copy(
                    selection = current.copy(
                        focus = idx,
                        rects = rects,
                        text = text
                    )
                )
            }
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selection = null) }
    }

    fun highlightSelection(color: String) {
        val sel = _state.value.selection ?: return
        if (sel.rects.isEmpty() || sel.text.isBlank()) {
            clearSelection()
            return
        }
        val groupId = UUID.randomUUID().toString()
        val rows = sel.rects.map { r ->
            HighlightEntity(
                bookId = bookId,
                groupId = groupId,
                page = sel.page,
                text = sel.text,
                color = color,
                left = r.left,
                top = r.top,
                right = r.right,
                bottom = r.bottom
            )
        }
        viewModelScope.launch {
            repo.addHighlights(rows)
            clearSelection()
        }
    }

    fun deleteHighlight(groupId: String) {
        viewModelScope.launch {
            repo.deleteHighlightGroup(groupId)
        }
    }

    private suspend fun getOrLoadPageText(uri: Uri, page: Int): PageText? {
        pageTextCache[page]?.let { return it }
        return runCatching {
            extractor.pageText(uri, page).also { pageTextCache[page] = it }
        }.getOrNull()
    }

    private fun expandToWord(pt: PageText, index: Int): Pair<Int, Int> {
        if (pt.chars.isEmpty()) return index to index
        var start = index
        var end = index
        while (start > 0 && !pt.chars[start - 1].char.isWhitespace()) {
            start--
        }
        while (end < pt.chars.lastIndex && !pt.chars[end + 1].char.isWhitespace()) {
            end++
        }
        return start to end
    }

    private fun scheduleSave() {
        val snapshot = _state.value
        if (snapshot.pageCount <= 0) return
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            repo.saveProgress(
                bookId = bookId,
                page = snapshot.currentPage,
                offset = snapshot.scrollOffset,
                mode = snapshot.viewMode.name
            )
        }
    }

    override fun onCleared() {
        val snapshot = _state.value
        val manager = docManager
        docManager = null
        saveJob?.cancel()
        appScope.launch {
            if (snapshot.pageCount > 0) {
                repo.saveProgress(
                    bookId = bookId,
                    page = snapshot.currentPage,
                    offset = snapshot.scrollOffset,
                    mode = snapshot.viewMode.name
                )
            }
            manager?.close()
        }
        super.onCleared()
    }
}
