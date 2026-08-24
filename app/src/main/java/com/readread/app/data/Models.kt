package com.readread.app.data

import kotlinx.serialization.Serializable

@Serializable
data class Chapter(
    val title: String? = null,
    val paragraphs: List<String> = emptyList()
)

@Serializable
data class ParsedBook(
    val title: String,
    val author: String = "",
    val chapters: List<Chapter> = emptyList()
)

@Serializable
data class Book(
    val id: String,
    val title: String,
    val author: String = "",
    val fileName: String,
    val format: String,
    val addedAt: Long,
    val chapterIndex: Int = 0,
    val charOffset: Int = 0,
    val progress: Float = 0f,
    val finished: Boolean = false,
    val finishedAt: Long? = null,
    val totalTimeSec: Long = 0,
    val pagesRead: Long = 0,
    val lastOpenedAt: Long? = null
)

@Serializable
data class DayStat(
    val date: String,
    val secs: Long = 0,
    val pages: Long = 0
)

@Serializable
data class Settings(
    val themeMode: String = "system",
    val fontFamily: String = "sans",
    val fontSize: Float = 18f,
    val lineSpacing: Float = 1.65f,
    val customFonts: List<String> = emptyList(),
    val lightText: Long = 0xFF1D1D1F,
    val lightBg: Long = 0xFFF7F7F5,
    val darkText: Long = 0xFFECECF1,
    val darkBg: Long = 0xFF15151A
)

@Serializable
data class Quote(
    val id: String,
    val bookId: String,
    val bookTitle: String,
    val chapterIndex: Int = 0,
    val paraIndex: Int = -1,
    val text: String,
    val createdAt: Long
)

@Serializable
data class AppData(
    val books: List<Book> = emptyList(),
    val quotes: List<Quote> = emptyList(),
    val days: Map<String, DayStat> = emptyMap(),
    val settings: Settings = Settings()
)
