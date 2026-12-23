package com.yourapp.pdfreader.pdf

import android.content.Context
import android.graphics.RectF
import android.net.Uri
import android.util.LruCache
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One glyph and its normalized (0..1, top-left origin) bounding box. */
data class CharBox(val char: Char, val rect: RectF)

/**
 * The text layer of one page, in content-stream order.
 * Selection works on character indices, so phrases and drag selections are exact.
 */
class PageText(val chars: List<CharBox>) {

    /** Index of the glyph under the point, or the nearest glyph if the point is between them. */
    fun charIndexAt(x: Float, y: Float): Int {
        var best = -1
        var bestScore = Float.MAX_VALUE
        for (i in chars.indices) {
            val r = chars[i].rect
            if (r.contains(x, y)) return i
            val dx = maxOf(r.left - x, 0f, x - r.right)
            val dy = maxOf(r.top - y, 0f, y - r.bottom)
            val score = dx + dy * 3f  // vertical distance weighs more, so drags stay on their line
            if (score < bestScore) {
                bestScore = score
                best = i
            }
        }
        return best
    }

    /** One merged rectangle per text line covering characters [a]..[b] inclusive. */
    fun rectsBetween(a: Int, b: Int): List<RectF> {
        if (chars.isEmpty()) return emptyList()
        val from = minOf(a, b).coerceIn(0, chars.lastIndex)
        val to = maxOf(a, b).coerceIn(0, chars.lastIndex)
        val out = mutableListOf<RectF>()
        var current: RectF? = null
        for (i in from..to) {
            val ch = chars[i]
            if (ch.char.isWhitespace()) continue
            val c = current
            if (c != null && sameLine(c, ch.rect)) {
                c.union(ch.rect)
            } else {
                if (c != null) out += c
                current = RectF(ch.rect)
            }
        }
        current?.let { out += it }
        return out
    }

    /** Plain text for characters [a]..[b], with spaces inserted at line breaks. */
    fun textBetween(a: Int, b: Int): String {
        if (chars.isEmpty()) return ""
        val from = minOf(a, b).coerceIn(0, chars.lastIndex)
        val to = maxOf(a, b).coerceIn(0, chars.lastIndex)
        return buildString {
            for (i in from..to) {
                if (i > from && !sameLine(chars[i - 1].rect, chars[i].rect)) append(' ')
                append(chars[i].char)
            }
        }.replace(Regex("\\s+"), " ").trim()
    }
}

private fun sameLine(a: RectF, b: RectF): Boolean {
    val h = minOf(a.height(), b.height())
    if (h <= 0f) return true
    val overlap = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
    return overlap > h * 0.5f
}

/**
 * Extracts per-glyph text positions with PDFBox-Android.
 * The parsed PDDocument stays open between calls, so long-presses and drags don't
 * re-parse the file. Pages are cached in an LRU. Access is serialized by [mutex].
 */
class PdfTextExtractor(private val context: Context) {

    private val mutex = Mutex()
    private var openUri: Uri? = null
    private var document: PDDocument? = null
    private val pages = LruCache<Int, PageText>(48)

    suspend fun pageText(uri: Uri, index: Int): PageText = withContext(Dispatchers.IO) {
        mutex.withLock {
            val doc = documentFor(uri)
            pages.get(index) ?: extract(doc, index).also { pages.put(index, it) }
        }
    }

    /** Must be called while holding [mutex]. */
    private fun documentFor(uri: Uri): PDDocument {
        document?.let { if (openUri == uri) return it }
        document?.close()
        pages.evictAll()
        val loaded = context.contentResolver.openInputStream(uri)?.use { PDDocument.load(it) }
            ?: error("Cannot open $uri")
        document = loaded
        openUri = uri
        return loaded
    }

    private fun extract(doc: PDDocument, index: Int): PageText {
        val box = doc.getPage(index).mediaBox
        val pw = box.width
        val ph = box.height
        val out = ArrayList<CharBox>()

        val stripper = object : PDFTextStripper() {
            override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
                for (tp in textPositions) {
                    val rect = RectF(
                        (tp.xDirAdj / pw).coerceIn(0f, 1f),
                        ((tp.yDirAdj - tp.heightDir) / ph).coerceIn(0f, 1f),
                        ((tp.xDirAdj + tp.widthDirAdj) / pw).coerceIn(0f, 1f),
                        (tp.yDirAdj / ph).coerceIn(0f, 1f)
                    )
                    for (ch in tp.unicode.orEmpty()) out += CharBox(ch, rect)
                }
            }
        }
        stripper.startPage = index + 1
        stripper.endPage = index + 1
        stripper.getText(doc)
        return PageText(out)
    }

    suspend fun release(uri: Uri) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (openUri == uri) {
                document?.close()
                document = null
                openUri = null
                pages.evictAll()
            }
        }
    }
}
