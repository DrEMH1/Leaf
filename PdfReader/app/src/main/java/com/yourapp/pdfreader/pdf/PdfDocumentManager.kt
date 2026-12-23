package com.yourapp.pdfreader.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Renders PDF pages with the platform PdfRenderer.
 * PdfRenderer is not thread-safe, so every call goes through [mutex].
 * Rendered pages live in a byte-bounded LRU cache (1/8 of the heap). Bitmaps are never
 * recycled manually, because Compose may still be drawing them.
 */
class PdfDocumentManager(private val context: Context, private val uri: Uri) {

    private val mutex = Mutex()
    private var pfd: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private val aspects = HashMap<Int, Float>()

    private val cache = object : LruCache<String, ImageBitmap>(
        (Runtime.getRuntime().maxMemory() / 8).toInt()
    ) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4
    }

    @Volatile
    var pageCount: Int = 0
        private set

    suspend fun open() = withContext(Dispatchers.IO) {
        mutex.withLock { openLocked() }
    }

    /** Must be called while holding [mutex]. */
    private fun openLocked() {
        if (renderer != null) return
        val fd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("Cannot open $uri")
        val r = PdfRenderer(fd)
        pfd = fd
        renderer = r
        pageCount = r.pageCount
    }

    /** Width / height of a page in points. Cached after the first read. */
    suspend fun pageAspect(index: Int): Float = withContext(Dispatchers.IO) {
        mutex.withLock {
            openLocked()
            aspects[index] ?: run {
                val r = renderer ?: error("Document closed")
                r.openPage(index).use { p -> p.width.toFloat() / p.height }
                    .also { aspects[index] = it }
            }
        }
    }

    /** Renders a page at [targetWidth] px. Width is bucketed to 64 px to limit cache churn. */
    suspend fun renderPage(index: Int, targetWidth: Int): ImageBitmap = withContext(Dispatchers.IO) {
        val bucket = (targetWidth.coerceAtLeast(64) / 64) * 64
        val key = "$index@$bucket"
        cache.get(key)?.let { return@withContext it }

        mutex.withLock {
            openLocked()
            val r = renderer ?: error("Document closed")
            r.openPage(index).use { page ->
                val h = (bucket * page.height / page.width.toFloat()).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(bucket, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val image = bmp.asImageBitmap()
                cache.put(key, image)
                image
            }
        }
    }

    suspend fun close() = mutex.withLock {
        cache.evictAll()
        aspects.clear()
        renderer?.close()
        pfd?.close()
        renderer = null
        pfd = null
    }
}
