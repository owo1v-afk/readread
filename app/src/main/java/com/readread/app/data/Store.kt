package com.readread.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class Store private constructor(ctx: Context) {

    val booksDir = File(ctx.filesDir, "books").apply { mkdirs() }
    val fontsDir = File(ctx.filesDir, "fonts").apply { mkdirs() }

    private val dataFile = File(ctx.filesDir, "data.json")
    private val appCtx = ctx.applicationContext

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saving = AtomicBoolean(false)

    private val _data = MutableStateFlow(readDisk())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun readDisk(): AppData = try {
        if (dataFile.exists()) json.decodeFromString<AppData>(dataFile.readText()) else AppData()
    } catch (e: Exception) {
        AppData()
    }

    fun update(transform: (AppData) -> AppData) {
        _data.value = transform(_data.value)
        scheduleSave()
    }

    private fun scheduleSave() {
        if (saving.compareAndSet(false, true)) {
            scope.launch {
                delay(600)
                writeNow()
                saving.set(false)
            }
        }
    }

    fun flush() {
        writeNow()
    }

    private fun writeNow() {
        try {
            val tmp = File(dataFile.parentFile, dataFile.name + ".tmp")
            tmp.writeText(json.encodeToString(AppData.serializer(), _data.value))
            if (!tmp.renameTo(dataFile)) {
                dataFile.delete()
                tmp.renameTo(dataFile)
            }
        } catch (e: Exception) {
        }
    }

    fun today(): String = LocalDate.now().toString()

    fun importBook(uri: Uri): Result<Book> {
        _busy.value = true
        try {
        val resolver = appCtx.contentResolver
        var name = "book.txt"
        resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx)?.let { name = it }
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return Result.failure(Exception("Не удалось открыть файл"))
        if (bytes.size > 40 * 1024 * 1024) return Result.failure(Exception("Файл слишком большой"))
        val ext = name.substringAfterLast('.', "txt").lowercase()
        val cleanTitle = name.removeSuffix(".$ext")
            .replace('_', ' ').replace('-', ' ').trim().ifEmpty { "Без названия" }
        val id = UUID.randomUUID().toString()
        val fileName = "$id.$ext"
        File(booksDir, fileName).writeBytes(bytes)
        if (ext == "pdf") {
            try {
                com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(appCtx)
            } catch (e: Exception) {
            }
        }
        val parsed = try {
            com.readread.app.logic.BookParsers.parse(ext, bytes, cleanTitle)
        } catch (e: Exception) {
            return Result.failure(Exception("Не удалось прочитать книгу"))
        }
        if (parsed.chapters.all { it.paragraphs.isEmpty() }) {
            File(booksDir, fileName).delete()
            return Result.failure(Exception("В файле не найден текст"))
        }
        val book = Book(
            id = id,
            title = parsed.title.ifBlank { cleanTitle },
            author = parsed.author,
            fileName = fileName,
            format = ext,
            addedAt = System.currentTimeMillis()
        )
        update { d -> d.copy(books = listOf(book) + d.books) }
        return Result.success(book)
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            _busy.value = false
        }
    }

    fun deleteBook(id: String) {
        val f = _data.value.books.firstOrNull { it.id == id }?.fileName
        update { d -> d.copy(books = d.books.filterNot { it.id == id }) }
        if (f != null) {
            File(booksDir, f).delete()
            File(booksDir, "$id.pcache").delete()
        }
    }

    fun updateProgress(id: String, chapter: Int, offset: Int, page: Int, pagesCount: Int, chaptersCount: Int) {
        val progress = if (chaptersCount <= 0) 0f
        else ((chapter.toFloat() + if (pagesCount > 0) page.toFloat() / pagesCount else 0f) / chaptersCount).coerceIn(0f, 1f)
        update { d ->
            d.copy(
                books = d.books.map {
                    if (it.id == id) it.copy(
                        chapterIndex = chapter,
                        charOffset = offset,
                        progress = progress,
                        lastOpenedAt = System.currentTimeMillis()
                    ) else it
                }
            )
        }
    }

    fun tick(id: String, seconds: Long) {
        if (seconds <= 0) return
        val t = today()
        update { d ->
            val day = d.days[t] ?: DayStat(t)
            d.copy(
                books = d.books.map { if (it.id == id) it.copy(totalTimeSec = it.totalTimeSec + seconds) else it },
                days = d.days + (t to day.copy(secs = day.secs + seconds))
            )
        }
    }

    fun onPageTurned(id: String, isLastOverall: Boolean) {
        val t = today()
        update { d ->
            val day = d.days[t] ?: DayStat(t)
            d.copy(
                books = d.books.map { b ->
                    if (b.id == id) {
                        var nb = b.copy(pagesRead = b.pagesRead + 1)
                        if (isLastOverall && !nb.finished) {
                            nb = nb.copy(finished = true, finishedAt = System.currentTimeMillis(), progress = 1f)
                        }
                        nb
                    } else b
                },
                days = d.days + (t to day.copy(pages = day.pages + 1))
            )
        }
    }

    fun addQuote(bookId: String, bookTitle: String, chapter: Int, para: Int, text: String): Result<Quote> {
        if (_data.value.quotes.any { it.bookId == bookId && it.text == text }) {
            return Result.failure(Exception("Цитата уже добавлена"))
        }
        val q = Quote(
            id = UUID.randomUUID().toString(),
            bookId = bookId,
            bookTitle = bookTitle,
            chapterIndex = chapter,
            paraIndex = para,
            text = text.take(800),
            createdAt = System.currentTimeMillis()
        )
        update { d -> d.copy(quotes = listOf(q) + d.quotes) }
        return Result.success(q)
    }

    fun deleteQuote(id: String) {
        update { d -> d.copy(quotes = d.quotes.filterNot { it.id == id }) }
    }

    fun clearStats() {
        update { d ->
            d.copy(
                days = emptyMap(),
                books = d.books.map { it.copy(totalTimeSec = 0, pagesRead = 0) }
            )
        }
    }

    fun setThemeMode(mode: String) {
        update { it.copy(settings = it.settings.copy(themeMode = mode)) }
    }

    fun editSettings(fn: (Settings) -> Settings) {
        update { it.copy(settings = fn(it.settings)) }
    }

    fun importFont(name: String, bytes: ByteArray): Result<String> {
        _busy.value = true
        try {
            val ext = name.substringAfterLast('.', "ttf").lowercase()
            if (ext !in setOf("ttf", "otf")) {
                return Result.failure(Exception("Поддерживаются только TTF и OTF"))
            }
            val fname = "${UUID.randomUUID()}.$ext"
            File(fontsDir, fname).writeBytes(bytes)
            editSettings { it.copy(fontFamily = "f:$fname", customFonts = it.customFonts + fname) }
            return Result.success(fname)
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            _busy.value = false
        }
    }

    fun importFontFromUri(uri: Uri): Result<String> {
        val resolver = appCtx.contentResolver
        var name = "font.ttf"
        resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx)?.let { name = it }
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return Result.failure(Exception("Не удалось открыть файл"))
        return importFont(name, bytes)
    }

    fun removeFont(fname: String) {
        File(fontsDir, fname).delete()
        editSettings {
            it.copy(
                customFonts = it.customFonts - fname,
                fontFamily = if (it.fontFamily == "f:$fname") "sans" else it.fontFamily
            )
        }
    }

    companion object {
        @Volatile
        private var inst: Store? = null

        fun get(c: Context): Store =
            inst ?: synchronized(this) { inst ?: Store(c).also { inst = it } }
    }
}
