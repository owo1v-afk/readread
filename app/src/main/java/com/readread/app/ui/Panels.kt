package com.readread.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readread.app.data.Settings
import com.readread.app.data.Store
import kotlin.math.roundToInt

private val bgPresets = listOf(
    0xFFFFFFFF, 0xFFF7F7F5, 0xFFF6F0E4, 0xFFEFEFEF,
    0xFFE9EFEA, 0xFF15151A, 0xFF1C1C22, 0xFF23262D
)

private val textPresets = listOf(
    0xFF1D1D1F, 0xFF3B3630, 0xFF55555C, 0xFF8E8E93,
    0xFFB7BCC6, 0xFFECECF1, 0xFFD9C9A3
)

@Composable
fun TypePanel(store: Store, settings: Settings) {
    val c = appColors()
    Surface(
        shape = RoundedCornerShape(24),
        color = c.overlay,
        modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Шрифт", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = c.textMuted)
            Spacer(Modifier.height(9.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Chip("Гротеск", settings.fontFamily == "sans") {
                        store.editSettings { it.copy(fontFamily = "sans") }
                    }
                }
                item {
                    Chip("Серифный", settings.fontFamily == "serif") {
                        store.editSettings { it.copy(fontFamily = "serif") }
                    }
                }
                item {
                    Chip("Моноширинный", settings.fontFamily == "mono") {
                        store.editSettings { it.copy(fontFamily = "mono") }
                    }
                }
                items(settings.customFonts.size) { i ->
                    val fname = settings.customFonts[i]
                    val ext = fname.substringAfterLast('.', "")
                    val label = fname.removeSuffix(".$ext").take(16)
                    Chip(label, settings.fontFamily == "f:$fname", trailing = {
                        CircleIconButton({ t, m -> IconClose(13.dp, t, m) }, c.textMuted, size = 26, onClick = {
                            store.removeFont(fname)
                        })
                    }) {
                        store.editSettings { it.copy(fontFamily = "f:$fname") }
                    }
                }
            }

            Spacer(Modifier.height(15.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Размер шрифта", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.text, modifier = Modifier.weight(1f))
                CircleIconButton({ t, m -> IconMinus(18.dp, t, m) }, c.text, size = 34, bg = c.surfaceAlt, onClick = {
                    store.editSettings { it.copy(fontSize = (it.fontSize - 0.5f).coerceAtLeast(13f)) }
                })
                Spacer(Modifier.width(10.dp))
                Text("${settings.fontSize.toInt()}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.accent, modifier = Modifier.width(30.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.width(10.dp))
                CircleIconButton({ t, m -> IconPlus(18.dp, t, m) }, c.text, size = 34, bg = c.surfaceAlt, onClick = {
                    store.editSettings { it.copy(fontSize = (it.fontSize + 0.5f).coerceAtMost(30f)) }
                })
            }

            Spacer(Modifier.height(13.dp))
            Text("Межстрочный интервал", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.text)
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1.35f to "Тесно", 1.65f to "Обычно", 2f to "Просторно").forEach { (v, label) ->
                    Box(Modifier.weight(1f)) {
                        Chip(label, (settings.lineSpacing * 100).toInt() == (v * 100).toInt()) {
                            store.editSettings { it.copy(lineSpacing = v) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPanel(store: Store, dark: Boolean) {
    val c = appColors()
    val data by store.data.collectAsStateWithLifecycle()
    var target by remember { mutableStateOf(0) }
    val s = data.settings

    fun currentColor(): Long = if (dark) {
        if (target == 0) s.darkBg else s.darkText
    } else {
        if (target == 0) s.lightBg else s.lightText
    }

    fun setColor(v: Long) {
        store.editSettings {
            if (dark) {
                if (target == 0) it.copy(darkBg = v) else it.copy(darkText = v)
            } else {
                if (target == 0) it.copy(lightBg = v) else it.copy(lightText = v)
            }
        }
    }

    val col = currentColor()

    Surface(
        shape = RoundedCornerShape(24),
        color = c.overlay,
        modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Segmented(
                options = listOf("Фон", "Текст"),
                selected = target,
                onSelect = { target = it },
                modifier = Modifier.width(190.dp)
            )
            Spacer(Modifier.height(13.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val presets = if (target == 0) bgPresets else textPresets
                items(presets.size) { i ->
                    val pc = presets[i]
                    Swatch(pc, col == pc) { setColor(pc) }
                }
            }
            Spacer(Modifier.height(13.dp))
            RgbSliders(col, ::setColor)
        }
    }
}

@Composable
private fun Swatch(argb: Long, selected: Boolean, onClick: () -> Unit) {
    val c = appColors()
    Box(
        Modifier.size(38.dp)
            .clip(CircleShape)
            .background(Color(argb.toInt()))
            .clickable(rememberNoRipple(), null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            IconCheck(18.dp, if (isLumaDark(argb)) Color.White else Color.Black)
        }
    }
}

private fun isLumaDark(argb: Long): Boolean {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return (0.299 * r + 0.587 * g + 0.114 * b) < 140
}

@Composable
private fun RgbSliders(argb: Long, onChange: (Long) -> Unit) {
    val c = appColors()
    val r = ((argb shr 16) and 0xFF).toInt()
    val g = ((argb shr 8) and 0xFF).toInt()
    val b = (argb and 0xFF).toInt()

    @Composable
    fun one(label: String, value: Int, set: (Int) -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.textMuted, modifier = Modifier.width(14.dp))
            Slider(
                value = value / 255f,
                onValueChange = { v -> set((v * 255).roundToInt()) },
                colors = SliderDefaults.colors(
                    thumbColor = c.accent,
                    activeTrackColor = c.accent,
                    inactiveTrackColor = c.surfaceAlt
                ),
                modifier = Modifier.weight(1f).height(26.dp)
            )
            Text("$value", fontSize = 10.sp, color = c.textMuted, modifier = Modifier.width(26.dp))
        }
    }
    Column {
        one("R", r) { v -> onChange((argb and 0xFF00FFFFL) or (v.toLong() shl 16)) }
        one("G", g) { v -> onChange((argb and 0xFFFF00FFL) or (v.toLong() shl 8)) }
        one("B", b) { v -> onChange((argb and 0xFFFFFF00L) or v.toLong()) }
    }
}

@Composable
fun TocPanel(
    titles: List<String>,
    current: Int,
    totalPages: Int,
    allWarmed: Boolean,
    globalCurrent: Int,
    onSelect: (Int) -> Unit,
    onJump: (Int) -> Unit
) {
    val c = appColors()
    var jumpText by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(24),
        color = c.overlay,
        modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            if (allWarmed && totalPages > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Перейти на страницу", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = c.textMuted)
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = jumpText,
                        onValueChange = { v -> jumpText = v.filter { it.isDigit() }.take(6) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = c.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(c.accent),
                        decorationBox = { inner ->
                            Box(
                                Modifier
                                    .width(86.dp)
                                    .clip(RoundedCornerShape(11))
                                    .background(c.surfaceAlt)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (jumpText.isEmpty()) Text("$globalCurrent", fontSize = 13.5.sp, color = c.textMuted.copy(alpha = 0.6f))
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(11))
                            .background(c.accent)
                            .clickable(rememberNoRipple(), null) {
                                jumpText.toIntOrNull()?.let { n ->
                                    if (n in 1..totalPages) {
                                        onJump(n)
                                        jumpText = ""
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text("Перейти", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            LazyColumn(Modifier.height(230.dp)) {
                items(titles.size) { i ->
                    val sel = i == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12))
                            .background(if (sel) c.accent.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable(rememberNoRipple(), null) { onSelect(i) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${i + 1}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) c.accent else c.textMuted,
                            modifier = Modifier.width(30.dp)
                        )
                        Text(
                            titles[i],
                            fontSize = 13.5.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (sel) c.accent else c.text,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
