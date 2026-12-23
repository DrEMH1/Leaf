package com.yourapp.pdfreader.data

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.yourapp.pdfreader.pdf.PdfTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class BookRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val coverStore: CoverStore,
    private val textExtractor: PdfTextExtractor
) {
    val books: Flow<List<BookEntity>> = db.bookDao().observeAll()

    suspend fun getBook(id: String): BookEntity? = withContext(Dispatchers.IO) {
        db.bookDao().get(id)
    }

    fun observeBookmarks(bookId: String): Flow<List<BookmarkEntity>> =
        db.bookmarkDao().observe(bookId)

    fun observeHighlights(bookId: String): Flow<List<HighlightEntity>> =
        db.highlightDao().observe(bookId)

    suspend fun importBook(uri: Uri): BookEntity = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: SecurityException) {
            // Permission not persistable from this provider. Reads still work this session.
        }

        val (title, pages) = readMeta(uri)
        require(pages > 0) { "This PDF has no readable pages" }

        val id = UUID.randomUUID().toString()
        val book = BookEntity(id = id, uri = uri.toString(), title = title, pageCount = pages)
        db.bookDao().upsert(book)
        coverStore.createCover(id, uri)
        book
    }

    suspend fun saveProgress(bookId: String, page: Int, offset: Int, mode: String) =
        withContext(Dispatchers.IO) {
            db.bookDao().updateProgress(bookId, page, offset, mode)
        }

    suspend fun toggleBookmark(bookId: String, page: Int): Boolean = withContext(Dispatchers.IO) {
        val dao = db.bookmarkDao()
        if (dao.count(bookId, page) > 0) {
            dao.deleteAt(bookId, page)
            false
        } else {
            dao.insert(BookmarkEntity(bookId = bookId, page = page))
            true
        }
    }

    suspend fun addHighlights(rows: List<HighlightEntity>) = withContext(Dispatchers.IO) {
        db.highlightDao().insertAll(rows)
    }

    suspend fun deleteHighlightGroup(groupId: String) = withContext(Dispatchers.IO) {
        db.highlightDao().deleteGroup(groupId)
    }

    suspend fun deleteBook(book: BookEntity) = withContext(Dispatchers.IO) {
        db.withTransaction {
            db.bookmarkDao().deleteForBook(book.id)
            db.highlightDao().deleteForBook(book.id)
            db.bookDao().delete(book.id)
        }
        val uri = Uri.parse(book.uri)
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        coverStore.evict(book.id)
        textExtractor.release(uri)
    }

    private fun readMeta(uri: Uri): Pair<String, Int> {
        val name = context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            ?.removeSuffix(".pdf")
            ?: "Untitled"

        val pages = context.contentResolver.openFileDescriptor(uri, "r")?.use { fd ->
            PdfRenderer(fd).use { it.pageCount }
        } ?: 0

        return name to pages
    }
}
