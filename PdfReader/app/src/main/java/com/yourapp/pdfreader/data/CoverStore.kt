package com.yourapp.pdfreader.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream

/**
 * Persists page-1 cover thumbnails as JPEG files in filesDir (not cacheDir, which the OS
 * may purge). Decoded covers are kept in a byte-bounded memory cache for instant scrolling.
 * If a file is missing, it is regenerated from the PDF on demand.
 */
class CoverStore(private val context: Context) {

    private val dir = File(context.filesDir, "covers").apply { mkdirs() }

    private val memory = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 16).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun fileFor(bookId: String): File = File(dir, "$bookId.jpg")

    /** Renders page 1 and writes it to disk. Returns false if the PDF can't be read. */
    fun createCover(bookId: String, uri: Uri): Boolean = runCatching {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return false
        pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                if (renderer.pageCount == 0) return false
                renderer.openPage(0).use { page ->
                    val width = COVER_WIDTH
                    val height = (width * page.height / page.width.toFloat()).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    val target = fileFor(bookId)
                    val tmp = File(dir, "$bookId.tmp")
                    FileOutputStream(tmp).use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                    target.delete()
                    tmp.renameTo(target)
                    bmp.recycle()
                }
            }
        }
        true
    }.getOrDefault(false)

    /** Returns the cover, creating it first if it's missing. Call off the main thread. */
    fun loadOrCreate(bookId: String, uri: Uri): Bitmap? {
        memory.get(bookId)?.let { return it }
        val file = fileFor(bookId)
        if (!file.exists()) createCover(bookId, uri)
        val bmp = if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        bmp?.let { memory.put(bookId, it) }
        return bmp
    }

    fun evict(bookId: String) {
        memory.remove(bookId)
        fileFor(bookId).delete()
    }

    private companion object {
        const val COVER_WIDTH = 600
    }
}
