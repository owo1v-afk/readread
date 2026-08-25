package com.readread.app.logic

import com.readread.app.data.Chapter
import com.readread.app.data.ParsedBook
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.nio.charset.Charset
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

object BookParsers {

    data class CacheKey(val fileName: String)

    fun parse(ext: String, bytes: ByteArray, fallbackTitle: String): ParsedBook = when (ext) {
        "epub" -> parseEpub(bytes, fallbackTitle)
        "fb2", "fb2.zip", "xml" -> parseFb2(bytes, fallbackTitle)
        "pdf" -> parsePdf(bytes)
        else -> parseTxt(bytes, fallbackTitle)
    }

    fun parsePdf(bytes: ByteArray): ParsedBook {
        val doc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(bytes)
        try {
            val n = doc.numberOfPages
            val stripper = com.tom_roush.pdfbox.text.PDFTextStripper()
            val chapters = ArrayList<Chapter>(n)
            for (i in 1..n) {
                stripper.startPage = i
                stripper.endPage = i
                val raw = try {
                    stripper.getText(doc)
                } catch (e: Exception) {
                    ""
                }
                val paras = ArrayList<String>()
                for (b in raw.replace("\r\n", "\n").split(Regex("\n\\s*\n"))) {
                    val t = b.split('\n').joinToString(" ") { it.trim() }
                        .replace(Regex("\\s+"), " ").trim()
                    if (t.isNotEmpty()) paras.add(t)
                }
                chapters.add(Chapter("Страница $i", paras))
            }
            return ParsedBook(
                title = "",
                author = "",
                chapters = if (chapters.isEmpty()) listOf(Chapter(null, emptyList())) else chapters
            )
        } finally {
            doc.close()
        }
    }

    fun parseTxt(bytes: ByteArray, fallbackTitle: String): ParsedBook {
        val text = decode(bytes)
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        val blocks = normalized.split(Regex("\n\\s*\n"))
        val paras = ArrayList<String>(blocks.size)
        for (b in blocks) {
            val merged = b.split('\n').joinToString(" ") { it.trim() }
                .replace(Regex("\\s+"), " ").trim()
            if (merged.isNotEmpty()) paras.add(merged)
        }
        return ParsedBook(
            title = fallbackTitle,
            author = "",
            chapters = if (paras.isEmpty()) listOf(Chapter(null, emptyList()))
            else listOf(Chapter(null, paras))
        )
    }

    fun decode(bytes: ByteArray): String = try {
        val s = String(bytes, Charsets.UTF_8)
        if (s.contains('\uFFFD')) String(bytes, Charset.forName("windows-1251")) else s
    } catch (e: Exception) {
        String(bytes, Charsets.UTF_8)
    }

    private fun parseEpub(bytes: ByteArray, fallbackTitle: String): ParsedBook {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (!e.isDirectory) {
                    val out = ByteArrayOutputStream2()
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = z.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                    }
                    entries[normalizePath(e.name)] = out.toByteArray()
                }
                e = z.nextEntry
            }
        }

        val container = entries["META-INF/container.xml"]
            ?: throw Exception("Некорректный EPUB")
        val opfPath = normalizePath(findRootfile(container))
        val opfBytes = entries[opfPath] ?: throw Exception("Некорректный EPUB")
        val opfDir = opfPath.substringBeforeLast('/', "")

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ByteArrayInputStream(opfBytes))
        doc.documentElement.normalize()

        var title = ""
        var author = ""
        val meta = doc.getElementsByTagName("dc:title")
        if (meta.length > 0) title = meta.item(0).textContent.trim()
        val creator = doc.getElementsByTagName("dc:creator")
        if (creator.length > 0) author = creator.item(0).textContent.trim()

        val manifest = HashMap<String, Pair<String, String>>()
        val items = doc.getElementsByTagName("item")
        for (i in 0 until items.length) {
            val el = items.item(i) as? Element ?: continue
            val id = el.getAttribute("id")
            val href = el.getAttribute("href")
            val mt = el.getAttribute("media-type")
            if (id.isNotEmpty() && href.isNotEmpty()) manifest[id] = href to mt
        }

        val spineIds = ArrayList<String>()
        val refs = doc.getElementsByTagName("itemref")
        for (i in 0 until refs.length) {
            val el = refs.item(i) as? Element ?: continue
            val idref = el.getAttribute("idref")
            if (idref.isNotEmpty()) spineIds.add(idref)
        }

        val chapters = ArrayList<Chapter>()
        for (sid in spineIds) {
            val (href, mt) = manifest[sid] ?: continue
            val isDoc = mt.contains("html") || href.substringAfterLast('.', "").lowercase().startsWith("xhtm") || href.endsWith(".html") || href.endsWith(".htm")
            if (!isDoc) continue
            val full = resolvePath(opfDir, href)
            val data = entries[full] ?: continue
            extractHtml(data)?.let { c ->
                if (c.paragraphs.isNotEmpty()) chapters.add(c)
            }
        }

        return ParsedBook(
            title = title.ifBlank { fallbackTitle },
            author = author,
            chapters = if (chapters.isEmpty()) listOf(Chapter(null, emptyList())) else chapters
        )
    }

    private fun findRootfile(containerXml: ByteArray): String {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ByteArrayInputStream(containerXml))
        val roots = doc.getElementsByTagName("rootfile")
        for (i in 0 until roots.length) {
            val el = roots.item(i) as? Element ?: continue
            val p = el.getAttribute("full-path")
            if (p.isNotEmpty()) return p
        }
        throw Exception("Некорректный EPUB")
    }

    private fun extractHtml(data: ByteArray): Chapter? {
        val raw = decode(data)
        val titleMatch = Regex("<h[1-4][^>]*>(.*?)</h[1-4]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).find(raw)
        val chapTitle = titleMatch?.groupValues?.get(1)?.let(::stripTags)?.replace(Regex("\\s+"), " ")?.trim()?.take(120)

        var s = raw
        s = Regex("(?is)<(style|script|head)[^>]*>.*?</\\1>").replace(s, " ")
        s = Regex("(?i)<br\\s*/?>").replace(s, "\n\n")
        s = Regex("(?i)</(p|div|h[1-6]|li|blockquote|section|article|td|tr)>").replace(s, "\n\n")
        s = Regex("(?s)<[^>]+>").replace(s, "")
        s = decodeEntities(s)
        s = s.replace("\r\n", "\n")

        val paras = ArrayList<String>()
        for (b in s.split(Regex("\n\\s*\n"))) {
            val t = b.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
            if (t.length >= 2) paras.add(t)
        }
        return if (paras.isEmpty()) null else Chapter(chapTitle?.ifBlank { null }, paras)
    }

    private fun parseFb2(bytes: ByteArray, fallbackTitle: String): ParsedBook {
        val parser = org.xmlpull.v1.XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), null)

        var title = ""
        var firstName = ""
        var lastName = ""
        val chaptersOut = ArrayList<Chapter>()
        var curParas: ArrayList<String>? = null
        var curTitle: String? = null
        var capture: StringBuilder? = null
        var captureKind: Int = 0
        var bodyIdx = 0

        fun emitChapter() {
            curParas?.let { p ->
                if (p.isNotEmpty()) chaptersOut.add(Chapter(curTitle, ArrayList(p)))
            }
            curParas = null
            curTitle = null
        }

        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "body" -> {
                        bodyIdx++
                        if (bodyIdx == 1) curParas = ArrayList()
                    }
                    "section" -> if (bodyIdx == 1) {
                        emitChapter()
                        curParas = ArrayList()
                    }
                    "title" -> if (bodyIdx == 1 && curParas != null && curTitle == null) {
                        capture = StringBuilder(); captureKind = 1
                    }
                    "book-title" -> { capture = StringBuilder(); captureKind = 2 }
                    "first-name" -> { capture = StringBuilder(); captureKind = 3 }
                    "last-name" -> { capture = StringBuilder(); captureKind = 4 }
                    "p" -> if (bodyIdx == 1 && curParas != null) {
                        capture = StringBuilder(); captureKind = 5
                    }
                }
                XmlPullParser.TEXT -> {
                    capture?.append(parser.text)
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "p" -> if (captureKind == 5) {
                        val t = capture.toString().replace(Regex("\\s+"), " ").trim()
                        if (t.isNotEmpty()) curParas?.add(t)
                        capture = null; captureKind = 0
                    }
                    "title" -> if (captureKind == 1) {
                        val t = capture.toString().replace(Regex("\\s+"), " ").trim()
                        if (curTitle == null && t.isNotEmpty()) curTitle = t.take(120)
                        capture = null; captureKind = 0
                    }
                    "book-title" -> if (captureKind == 2) {
                        title = capture.toString().trim(); capture = null; captureKind = 0
                    }
                    "first-name" -> if (captureKind == 3) {
                        firstName = capture.toString().trim(); capture = null; captureKind = 0
                    }
                    "last-name" -> if (captureKind == 4) {
                        lastName = capture.toString().trim(); capture = null; captureKind = 0
                    }
                    "section" -> if (bodyIdx == 1) emitChapter()
                    "body" -> if (bodyIdx == 1) emitChapter()
                }
            }
            ev = parser.next()
        }
        emitChapter()

        val authorName = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
        val paras = chaptersOut.flatMap { it.paragraphs }
        return ParsedBook(
            title = title.ifBlank { fallbackTitle },
            author = authorName,
            chapters = if (chaptersOut.isEmpty()) listOf(Chapter(null, emptyList())) else chaptersOut
        ).let { pb ->
            if (pb.chapters.isEmpty() && paras.isEmpty()) pb else pb
        }
    }

    private val namedEntities = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
        "nbsp" to " ", "mdash" to "—", "ndash" to "–", "hellip" to "…",
        "laquo" to "«", "raquo" to "»", "ldquo" to "“", "rdquo" to "”",
        "lsquo" to "‘", "rsquo" to "’", "middot" to "·", "bull" to "•"
    )

    fun decodeEntities(s: String): String {
        if (!s.contains('&')) return s
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '&') {
                val semi = s.indexOf(';', i + 1)
                if (semi > i && semi - i <= 10) {
                    val ent = s.substring(i + 1, semi)
                    val rep = when {
                        ent.startsWith("#x") || ent.startsWith("#X") ->
                            ent.substring(2).toIntOrNull(16)?.toChar()?.toString()
                        ent.startsWith("#") -> ent.substring(1).toIntOrNull()?.toChar()?.toString()
                        else -> namedEntities[ent]
                    }
                    if (rep != null) {
                        sb.append(rep); i = semi + 1; continue
                    }
                }
            }
            sb.append(ch); i++
        }
        return sb.toString()
    }

    private fun stripTags(s: String) = Regex("(?s)<[^>]+>").replace(s, "")

    private fun normalizePath(p: String) =
        p.split('/').fold(ArrayList<String>()) { acc, part ->
            when (part) {
                "", "." -> {}
                ".." -> if (acc.isNotEmpty()) acc.removeAt(acc.size - 1)
                else -> acc.add(part)
            }
            acc
        }.joinToString("/")

    private fun resolvePath(baseDir: String, rel: String): String {
        if (rel.startsWith("/")) return normalizePath(rel)
        return normalizePath(if (baseDir.isEmpty()) rel else "$baseDir/$rel")
    }

    private class ByteArrayOutputStream2 : java.io.OutputStream() {
        private val buf = java.io.ByteArrayOutputStream()
        override fun write(b: Int) = buf.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) = buf.write(b, off, len)
        fun toByteArray(): ByteArray = buf.toByteArray()
    }
}
