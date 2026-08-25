package com.readread.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readread.app.data.Book
import com.readread.app.data.Store
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun StatsScreen(store: Store, onOpen: (String) -> Unit) {
    val c = appColors()
    val data by store.data.collectAsStateWithLifecycle()

    val finished = data.books.filter { it.finished }.sortedByDescending { it.finishedAt ?: 0 }
    val reading = data.books.filter { !it.finished && it.lastOpenedAt != null }
        .sortedByDescending { it.lastOpenedAt ?: 0 }
    val totalSec = data.books.sumOf { it.totalTimeSec } + data.days.values.sumOf { it.secs }
    val totalPages = data.books.sumOf { it.pagesRead } + data.days.values.sumOf { it.pages }
    val streak = computeStreak(data.days.keys)

    val today = LocalDate.now()
    val series = (13 downTo 0).map { offset ->
        val d = today.minusDays(offset.toLong())
        d to (data.days[d.toString()]?.secs ?: 0L)
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Статистика",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = c.text,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(finished.size.toString(), "прочитано книг", Modifier.weight(1f))
                    MetricCard(formatNum(totalPages), "страниц прочитано", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(formatTime(totalSec), "время чтения", Modifier.weight(1f))
                    MetricCard(streak.toString(), "дней подряд", Modifier.weight(1f))
                }
            }
        }
        item {
            SectionCard("Активность за 14 дней") {
                BarsChart(series)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(series.first().first.format(mdf), fontSize = 10.5.sp, color = c.textMuted)
                    Text("сегодня", fontSize = 10.5.sp, color = if (series.last().second > 0) c.accent else c.textMuted)
                }
            }
        }
        if (reading.isNotEmpty()) {
            item {
                SectionCard("Читаю сейчас") {
                    Column {
                        reading.forEachIndexed { i, b ->
                            BookRow(b, showProgress = true) { onOpen(b.id) }
                            if (i < reading.size - 1) DividerThin()
                        }
                    }
                }
            }
        }
        if (finished.isNotEmpty()) {
            item {
                SectionCard("Прочитанные книги") {
                    Column {
                        finished.forEachIndexed { i, b ->
                            BookRow(b, showProgress = false) { onOpen(b.id) }
                            if (i < finished.size - 1) DividerThin()
                        }
                    }
                }
            }
        }
        if (data.books.isEmpty()) {
            item { EmptyStats() }
        }
        item { Spacer(Modifier.height(90.dp)) }
    }
}

private val mdf = DateTimeFormatter.ofPattern("d MMM")

@Composable
fun BookRow(b: Book, showProgress: Boolean, onClick: () -> Unit) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth()
            .clickable(rememberNoRipple(), null, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(b.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                if (b.author.isNotBlank()) b.author else "Без автора",
                fontSize = 12.sp,
                color = c.textMuted,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            if (b.finished) "готова" else "${(b.progress * 100).toInt()}%",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (b.finished) c.success else c.accent
        )
    }
}

@Composable
fun DividerThin() {
    val c = appColors()
    Box(
        Modifier.fillMaxWidth()
            .padding(vertical = 2.dp)
            .height(1.dp)
            .background(c.surfaceAlt.copy(alpha = 0.7f))
    )
}

@Composable
private fun BarsChart(series: List<Pair<LocalDate, Long>>) {
    val c = appColors()
    Box(Modifier.fillMaxWidth().height(104.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val n = series.size
            if (n == 0) return@Canvas
            val gap = 5.dp.toPx()
            val bw = (size.width - gap * (n - 1)) / n
            val maxV = (series.maxOf { it.second }).coerceAtLeast(60000L).toFloat()
            series.forEachIndexed { i, (_, v) ->
                val h = if (v <= 0L) 3.dp.toPx()
                else ((v / maxV) * (size.height - 6.dp.toPx())).coerceAtLeast(8.dp.toPx())
                val x = i * (bw + gap)
                drawRoundRect(
                    color = if (i == n - 1) c.accent else c.chartBar,
                    topLeft = Offset(x, size.height - h),
                    size = Size(bw, h),
                    cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                )
            }
        }
    }
}

@Composable
private fun EmptyStats() {
    val c = appColors()
    Column(
        Modifier.fillMaxWidth().padding(vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = CircleShape, color = c.surfaceAlt, modifier = Modifier.size(120.dp)) {
            Box(contentAlignment = Alignment.Center) {
                IconStats(48.dp, c.textMuted.copy(alpha = 0.55f))
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Нет данных", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
        Spacer(Modifier.height(7.dp))
        Text(
            "Начните читать книгу, и здесь\nпоявится статистика",
            fontSize = 13.sp,
            color = c.textMuted,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
    }
}

fun formatTime(secs: Long): String {
    val m = secs / 60
    return when {
        m < 60 -> "$m мин"
        m < 24 * 60 -> "${m / 60} ч ${m % 60} мин"
        else -> "${m / 1440} д ${(m % 1440) / 60} ч"
    }
}

fun formatNum(n: Long): String = java.text.DecimalFormat("#,##0").format(n).replace(',', ' ')

fun computeStreak(dates: Collection<String>): Int {
    val set = dates.toHashSet()
    var day = LocalDate.now()
    if (!set.contains(day.toString())) {
        day = day.minusDays(1)
        if (!set.contains(day.toString())) return 0
    }
    var streak = 0
    while (set.contains(day.toString())) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}
