package com.yourapp.pdfreader.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val uri: String,                  // SAF content:// URI with a persisted read permission
    val title: String,
    val pageCount: Int,
    val lastPage: Int = 0,
    val lastScrollOffset: Int = 0,    // px offset within the page, continuous mode only
    val viewMode: String = "PAGED",   // "PAGED" or "CONTINUOUS"
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks", indices = [Index("bookId")])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val page: Int,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * One row per highlighted line. Rows that belong to the same highlight share [groupId].
 * Coordinates are normalized 0..1 with a top-left origin, so they survive any zoom or screen size.
 */
@Entity(tableName = "highlights", indices = [Index("bookId"), Index("groupId")])
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val groupId: String,
    val page: Int,
    val text: String,
    val color: String,                // "yellow" | "green" | "blue" | "pink"
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val createdAt: Long = System.currentTimeMillis()
)
