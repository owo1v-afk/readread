@file:OptIn(ExperimentalFoundationApi::class)

package com.readread.app.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readread.app.data.Book
import com.readread.app.data.ParsedBook
import com.readread.app.data.Settings
import com.readread.app.data.Store
import com.readread.app.logic.BookPager
import com.readread.app.logic.Page
import com.readread.app.logic.measureParas
import com.readread.app.logic.paginate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.File
import kotlin.math.roundToInt

private enum class Panel { NONE, TYPE, COLOR, TOC }

@Composable
fun ReaderScreen(
    store: Store,
    bookId: String,
    startChapter: Int?,
    onClose: () -> Unit
) {
    val c = appColors()
    val dark = LocalIsDark.current
    val data by store.data.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val book = data.books.firstOrNull { it.id == bookId }

    if (book == null) {
        Box(Modifier.fillMaxSize().background(c.bg))
        return
    }

    val parsed by produceState<ParsedBook?>(null, book.id) {
        value = try {
            withContext(Dispatchers.IO) { loadParsed(store, book) }
        } catch (e: Exception) {
            null
        }
    }

    val settings = data.settings

    val customFF by produceState<FontFamily?>(null, settings.fontFamily) {
        if (settings.fontFamily.startsWith("f:")) {
            val f = File(store.fontsDir, settings.fontFamily.drop(2))
            value = try {
                if (f.exists()) FontFamily(Font(f)) else null
            } catch (e: Exception) {
                null
            }
        } else value = null
    }

    val baseFF = when {
        settings.fontFamily == "serif" -> FontFamily.Serif
        settings.fontFamily == "mono" -> FontFamily.Monospace
        settings.fontFamily.startsWith("f:") -> customFF ?: FontFamily.SansSerif
        else -> FontFamily.SansSerif
    }

    fun argb(v: Long): Color = Color(v.toInt())
    val textColor = if (dark) argb(settings.darkText) else argb(settings.lightText)
    val readerBg = if (dark) argb(settings.darkBg) else argb(settings.lightBg)

    val textStyle = TextStyle(
        fontFamily = baseFF,
        fontSize = settings.fontSize.sp,
        lineHeight = (settings.fontSize * settings.lineSpacing).sp
    )

    val p = parsed
    if (p == null) {
        Box(Modifier.fillMaxSize().background(readerBg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp, modifier = Modifier.size(38.dp))
        }
        LaunchedEffect(book.id) {
            kotlinx.coroutines.delay(4000)
            onClose()
        }
        return
    }
    if (p.chapters.isEmpty() || p.chapters.all { ch -> ch.paragraphs.none { it.isNotBlank() } }) {
        Box(Modifier.fillMaxSize().background(readerBg), contentAlignment = Alignment.Center) {
            Text("В книге не найден текст", fontSize = 15.sp, color = c.textMuted)
        }
        return
    }

    val chapters = p.chapters
    val chapterTexts = remember(p) {
        chapters.map { ch -> ch.paragraphs.filter { it.isNotBlank() } }
    }
    val chapterTitles = remember(p) {
        chapters.mapIndexed { i, ch ->
            (ch.title ?: "Глава ${i + 1}").ifBlank { "Глава ${i + 1}" }
        }
    }

    var chapter by remember(book.id) {
        mutableIntStateOf((startChapter ?: book.chapterIndex).coerceIn(0, chapters.lastIndex))
    }

    BoxWithConstraintsInstance(
        modifier = Modifier.fillMaxSize().background(readerBg),
        chapter = chapter,
        setChapter = { chapter = it },
        book = book,
        store = store,
        dark = dark,
        chapterTexts = chapterTexts,
        chapterTitles = chapterTitles,
        textStyle = textStyle,
        settings = settings,
        readerBg = readerBg,
        textColor = textColor,
        highlightsFor = { ch ->
            data.quotes.filter { it.bookId == book.id && it.chapterIndex == ch }
                .mapNotNull { it.paraIndex }.toSet()
        },
        onCopyToast = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
        clipboardSet = { txt -> clipboard.setText(AnnotatedString(txt)) },
        share = { txt -> shareText(context, txt) },
        addQuote = { pi, txt ->
            store.addQuote(book.id, book.title, chapter, pi, txt)
        },
        onClose = onClose
    )
}

@Composable
private fun BoxWithConstraintsInstance(
    modifier: Modifier,
    chapter: Int,
    setChapter: (Int) -> Unit,
    book: Book,
    store: Store,
    dark: Boolean,
    chapterTexts: List<List<String>>,
    chapterTitles: List<String>,
    textStyle: TextStyle,
    settings: Settings,
    readerBg: Color,
    textColor: Color,
    highlightsFor: (Int) -> Set<Int>,
    onCopyToast: (String) -> Unit,
    clipboardSet: (String) -> Unit,
    share: (String) -> Unit,
    addQuote: (Int, String) -> Result<com.readread.app.data.Quote>,
    onClose: () -> Unit
) {
    val c = appColors()
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val textWpx = with(density) { (maxWidth - 48.dp).toPx().roundToInt() }
        val pageHpx = with(density) { (maxHeight - 158.dp).toPx() }
        val paraSpPx = with(density) { (settings.fontSize.dp * 0.75f).toPx() }
        val paraSpDp = with(density) { paraSpPx.toDp() }

        val measurer = rememberTextMeasurer()

        val pager = remember(
            chapterTexts, textWpx, pageHpx.roundToInt(),
            settings.fontSize, settings.lineSpacing, settings.fontFamily
        ) {
            BookPager(chapterTexts, textWpx, pageHpx, paraSpPx)
        }

        var pages by remember(pager) { mutableStateOf<List<Page>?>(null) }
        var totalPages by remember(pager) { mutableIntStateOf(0) }
        var pendingRestore by remember(pager, chapter) { mutableIntStateOf(0) }
        var restoreMode by remember(pager, chapter) { mutableIntStateOf(RESTORE_NONE) }

        LaunchedEffect(pager, chapter, textStyle, textWpx) {
            val idx = chapter.coerceIn(0, chapterTexts.size - 1)
            val texts = chapterTexts[idx]
            pages = pager.pagesFor(measurer, idx, textStyle)
            totalPages = pager.totalPages()
        }

        LaunchedEffect(pager, textStyle) {
            for (i in chapterTexts.indices) {
                if (!isActive) break
                if (!pager.warmed(i)) {
                    pager.pagesFor(measurer, i, textStyle)
                    totalPages = pager.totalPages()
                    yield()
                }
            }
        }

        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { pages?.size ?: 1 }
        )

        LaunchedEffect(pages) {
            val pgList = pages ?: return@LaunchedEffect
            when (restoreMode) {
                RESTORE_OFFSET -> {
                    pendingRestore.takeIf { it >= 0 }?.let { off ->
                        val t = pgList.indexOfLast { it.startChar <= off }.coerceAtLeast(0)
                        pagerState.scrollToPage(t.coerceIn(0, pgList.lastIndex))
                    }
                }
                RESTORE_LAST -> pagerState.scrollToPage(pgList.lastIndex)
                RESTORE_FIRST -> pagerState.scrollToPage(0)
            }
            restoreMode = RESTORE_NONE
        }

        var panel by remember { mutableStateOf(Panel.NONE) }
        var menuPara by remember { mutableStateOf<Pair<Int, String>?>(null) }

        val scope = rememberCoroutineScope()

        LaunchedEffect(pagerState, pager) {
            var prev = pagerState.currentPage
            snapshotFlow { pagerState.currentPage }.collect { cur ->
                val pgList = pages ?: return@collect
                if (cur > prev) {
                    val lastOverall = chapter == chapterTexts.lastIndex && cur == pgList.lastIndex
                    store.onPageTurned(book.id, lastOverall)
                }
                prev = cur
                pgList.getOrNull(cur)?.let { pg ->
                    store.updateProgress(book.id, chapter, pg.startChar, cur + 1, pgList.size, chapterTexts.size)
                }
            }
        }

        fun goNextChapter() {
            if (chapter < chapterTexts.size - 1) {
                restoreMode = RESTORE_FIRST
                setChapter(chapter + 1)
            }
        }

        fun goPrevChapter() {
            if (chapter > 0) {
                restoreMode = RESTORE_LAST
                setChapter(chapter - 1)
            }
        }

        val cum = remember(totalPages) { pager.cumulative() }
        val globalPos = cum.getOrElse(chapter) { 0 } + pagerState.currentPage + 1

        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding()))
            AnimatedVisibility(
                visible = panel != Panel.NONE,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(color = c.overlay, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleIconButton({ t, m -> IconBack(22.dp, t, m) }, c.text, onClick = onClose)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                book.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                color = c.text, maxLines = 1, textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${chapterTitles[chapter]} · ${(book.progress * 100).toInt()}%",
                                fontSize = 11.sp, color = c.textMuted, maxLines = 1
                            )
                        }
                        CircleIconButton({ t, m -> IconClose(20.dp, t, m) }, c.textMuted, onClick = { panel = Panel.NONE })
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    pageSpacing = 22.dp
                ) { pageIndex ->
                    val pg = pages?.getOrNull(pageIndex)
                    if (pg != null && pageIndex < (pages?.size ?: 0)) {
                        PageView(
                            page = pg,
                            style = textStyle,
                            textColor = textColor,
                            highlightColor = c.accent.copy(alpha = 0.13f),
                            highlights = highlightsFor(chapter),
                            paraSpDp = paraSpDp,
                            onParaLongPress = { pair -> menuPara = pair }
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = c.accent.copy(alpha = 0.6f), strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                        }
                    }
                }

                Box(
                    Modifier.matchParentSize().pointerInput(Unit) {
                        detectTapGestures { pos ->
                            val w = size.width.toFloat()
                            scope.launch {
                                when {
                                    pos.x < w / 3f -> {
                                        if (pagerState.currentPage <= 0) goPrevChapter()
                                        else pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                    pos.x > w * 2f / 3f -> {
                                        val lastIdx = (pages?.size ?: 1) - 1
                                        if (pagerState.currentPage >= lastIdx) {
                                            if (chapter < chapterTexts.size - 1) goNextChapter()
                                            else store.onPageTurned(book.id, true)
                                        } else pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                    else -> panel = if (panel == Panel.NONE) Panel.TYPE else Panel.NONE
                                }
                            }
                        }
                    }
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = panel == Panel.NONE && menuPara == null,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ProgressBarThin(
                            if (totalPages > 0) globalPos.toFloat() / totalPages else 0f,
                            Modifier.width(120.dp)
                        )
                        Spacer(Modifier.height(7.dp))
                        Text(
                            if (totalPages > 0 && pager.allWarmed()) "$globalPos из $totalPages стр."
                            else "${pagerState.currentPage + 1} из ${pages?.size ?: 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.textMuted.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = panel != Panel.NONE || menuPara != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeOut()
        ) {
            Column(
                Modifier.navigationBarsPadding().padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = menuPara != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    ParaMenu(
                        onCopy = {
                            menuPara?.let { (_, txt) ->
                                clipboardSet(txt); onCopyToast("Абзац скопирован")
                            }
                            menuPara = null
                        },
                        onQuote = {
                            menuPara?.let { (pi, txt) ->
                                addQuote(pi, txt)
                                    .onSuccess { onCopyToast("Добавлено в цитаты") }
                                    .onFailure { e -> onCopyToast(e.message ?: "") }
                            }
                            menuPara = null
                        },
                        onShare = {
                            menuPara?.let { (_, txt) -> share(txt) }
                            menuPara = null
                        },
                        onClose = { menuPara = null }
                    )
                }
                if (menuPara != null) {
                    Spacer(Modifier.height(10.dp))
                }
                Surface(shape = RoundedCornerShape(26), color = c.overlay) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ControlButton(label = "Aa", selected = panel == Panel.TYPE) {
                            panel = if (panel == Panel.TYPE) Panel.NONE else Panel.TYPE
                        }
                        CircleIconButton({ t, m -> PaletteDot(t, m) }, c.text, size = 42, onClick = {
                            panel = if (panel == Panel.COLOR) Panel.NONE else Panel.COLOR
                        })
                        CircleIconButton({ t, m -> IconList(21.dp, t, m) }, c.text, size = 42, onClick = {
                            panel = if (panel == Panel.TOC) Panel.NONE else Panel.TOC
                        })
                        CircleIconButton({ t, m -> IconChevronLeft(21.dp, t, m) }, c.textMuted, size = 42, onClick = { goPrevChapter() })
                        CircleIconButton({ t, m -> IconChevronRight(21.dp, t, m) }, c.textMuted, size = 42, onClick = { goNextChapter() })
                    }
                }

                AnimatedVisibility(visible = panel == Panel.TYPE, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    TypePanel(store, settings)
                }
                AnimatedVisibility(visible = panel == Panel.COLOR, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    ColorPanel(store, dark)
                }
                AnimatedVisibility(visible = panel == Panel.TOC, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    TocPanel(
                        titles = chapterTitles,
                        current = chapter,
                        totalPages = totalPages,
                        allWarmed = pager.allWarmed(),
                        globalCurrent = globalPos,
                        onSelect = { i ->
                            if (i != chapter) {
                                restoreMode = RESTORE_FIRST
                                setChapter(i)
                            }
                            panel = Panel.NONE
                        },
                        onJump = { globalPage ->
                            pager.locate(globalPage - 1)?.let { (chI, pgI) ->
                                restoreMode = RESTORE_OFFSET
                                pendingRestore = pgI
                                setChapter(chI)
                            }
                        }
                    )
                }
            }
        }
    }
}

private const val RESTORE_NONE = 0
private const val RESTORE_FIRST = 1
private const val RESTORE_LAST = 2
private const val RESTORE_OFFSET = 3

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageView(
    page: Page,
    style: TextStyle,
    textColor: Color,
    highlightColor: Color,
    highlights: Set<Int>,
    paraSpDp: Dp,
    onParaLongPress: (Pair<Int, String>) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        page.chunks.forEachIndexed { ci, chunk ->
            if (chunk.newPara && ci > 0) Spacer(Modifier.height(paraSpDp))
            val hl = chunk.paraIdx in highlights
            Text(
                text = chunk.text,
                style = style.copy(color = textColor),
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (hl) drawRoundRect(highlightColor, cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()))
                    }
                    .combinedClickable(
                        interactionSource = rememberNoRipple(),
                        indication = null,
                        onClick = {},
                        onLongClick = { onParaLongPress(chunk.paraIdx to chunk.text) }
                    )
            )
        }
    }
}

@Composable
private fun ControlButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = appColors()
    Box(
        Modifier.size(42.dp)
            .clip(CircleShape)
            .background(if (selected) c.accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(rememberNoRipple(), null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) c.accent else c.text
        )
    }
}

@Composable
private fun PaletteDot(tint: Color, modifier: Modifier) {
    val c = appColors()
    Box(modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(19.dp).clip(CircleShape).background(tint))
        Box(Modifier.size(8.dp).clip(CircleShape).background(c.bg))
    }
}

@Composable
private fun ParaMenu(
    onCopy: () -> Unit,
    onQuote: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit
) {
    val c = appColors()
    Surface(shape = RoundedCornerShape(24), color = c.overlay) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton({ t, m -> IconCopy(19.dp, t, m) }, c.text, onClick = onCopy, size = 40)
            CircleIconButton({ t, m -> IconQuote(19.dp, t, m) }, c.accent, onClick = onQuote, size = 40)
            CircleIconButton({ t, m -> IconShare(19.dp, t, m) }, c.text, onClick = onShare, size = 40)
            CircleIconButton({ t, m -> IconClose(17.dp, t, m) }, c.textMuted, onClick = onClose, size = 40)
        }
    }
}

suspend fun loadParsed(store: Store, book: Book): ParsedBook {
    val cache = File(store.booksDir, "${book.id}.pcache")
    val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    if (cache.exists()) {
        try {
            return json.decodeFromString(ParsedBook.serializer(), cache.readText())
        } catch (e: Exception) {
        }
    }
    val f = File(store.booksDir, book.fileName)
    if (!f.exists()) throw Exception("Файл книги не найден")
    val bytes = f.readBytes()
    val parsed = com.readread.app.logic.BookParsers.parse(book.format, bytes, book.title)
    try {
        cache.writeText(json.encodeToString(ParsedBook.serializer(), parsed))
    } catch (e: Exception) {
    }
    return parsed
}
