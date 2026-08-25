package com.readread.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readread.app.data.Store
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(store: Store) {
    val c = appColors()
    val data by store.data.collectAsStateWithLifecycle()
    val s = data.settings
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var clearConfirm by remember { mutableStateOf(false) }

    val fontLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            store.importFontFromUri(uri)
                .onSuccess { Toast.makeText(ctx, "Шрифт добавлен", Toast.LENGTH_SHORT).show() }
                .onFailure { e -> Toast.makeText(ctx, e.message ?: "Ошибка", Toast.LENGTH_SHORT).show() }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                "Настройки",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = c.text,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        item {
            SectionCard("Оформление") {
                Text("Тема", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.text)
                Spacer(Modifier.height(10.dp))
                Segmented(
                    options = listOf("Системная", "Светлая", "Тёмная"),
                    selected = when (s.themeMode) {
                        "light" -> 1; "dark" -> 2; else -> 0
                    },
                    onSelect = { i ->
                        store.setThemeMode(when (i) { 1 -> "light"; 2 -> "dark"; else -> "system" })
                    }
                )
            }
        }
        item {
            SectionCard("Чтение по умолчанию") {
                Text("Шрифт", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.text)
                Spacer(Modifier.height(9.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Chip("Гротеск", s.fontFamily == "sans") {
                            store.editSettings { it.copy(fontFamily = "sans") }
                        }
                    }
                    item {
                        Chip("Серифный", s.fontFamily == "serif") {
                            store.editSettings { it.copy(fontFamily = "serif") }
                        }
                    }
                    item {
                        Chip("Моноширинный", s.fontFamily == "mono") {
                            store.editSettings { it.copy(fontFamily = "mono") }
                        }
                    }
                    items(s.customFonts.size) { i ->
                        val fname = s.customFonts[i]
                        val label = fname.substringAfter('.').uppercase().let { e ->
                            fname.removeSuffix(".$e")
                        }.take(14)
                        Chip(label, s.fontFamily == "f:$fname", trailing = {
                            CircleIconButton({ t, m -> IconClose(13.dp, t, m) }, c.textMuted, size = 26, onClick = {
                                store.removeFont(fname)
                            })
                        }) {
                            store.editSettings { it.copy(fontFamily = "f:$fname") }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(12),
                            color = c.surfaceAlt,
                            modifier = Modifier.clickable(
                                rememberNoRipple(), null
                            ) { fontLauncher.launch(arrayOf("*/*")) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                IconUpload(15.dp, c.accent)
                                Spacer(Modifier.width(6.dp))
                                Text("Свой шрифт", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.accent)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Размер шрифта", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.text, modifier = Modifier.weight(1f))
                    Text("${s.fontSize.toInt()} pt", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.accent)
                }
                Slider(
                    value = s.fontSize,
                    onValueChange = { v -> store.editSettings { it.copy(fontSize = (v * 2).toInt() / 2f) } },
                    valueRange = 13f..30f,
                    steps = 33,
                    colors = SliderDefaults.colors(
                        thumbColor = c.accent,
                        activeTrackColor = c.accent,
                        inactiveTrackColor = c.surfaceAlt
                    )
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Межстрочный интервал", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.text, modifier = Modifier.weight(1f))
                    Text(String.format("%.2f", s.lineSpacing), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.accent)
                }
                Slider(
                    value = s.lineSpacing,
                    onValueChange = { v -> store.editSettings { it.copy(lineSpacing = (v * 20).toInt() / 20f) } },
                    valueRange = 1.2f..2.2f,
                    colors = SliderDefaults.colors(
                        thumbColor = c.accent,
                        activeTrackColor = c.accent,
                        inactiveTrackColor = c.surfaceAlt
                    )
                )
            }
        }
        item {
            SectionCard("Данные") {
                SettingRow(
                    title = "Очистить статистику",
                    subtitle = "Время и страницы за все дни будут удалены",
                    danger = true
                ) { clearConfirm = true }
            }
        }
        item {
            SectionCard("О приложении") {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text("Версия", fontSize = 14.sp, color = c.text, modifier = Modifier.weight(1f))
                    Text(com.readread.app.BuildConfig.VERSION_NAME, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.textMuted)
                }
                DividerThin()
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(
                        "ReadRead — минималистичная читалка.\nПоддерживаются TXT, EPUB, FB2 и PDF.",
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = c.textMuted
                    )
                }
            }
        }
        item { Spacer(Modifier.height(90.dp)) }
    }

    if (clearConfirm) {
        ConfirmDialog(
            title = "Очистить статистику?",
            text = "Данные о времени чтения и прочитанных страницах будут безвозвратно удалены.",
            confirmLabel = "Очистить",
            destructive = true,
            onDismiss = { clearConfirm = false },
            onConfirm = { store.clearStats(); clearConfirm = false }
        )
    }
}

@Composable
fun SettingRow(title: String, subtitle: String = "", danger: Boolean = false, onClick: () -> Unit) {
    val c = appColors()
    Column(
        Modifier.fillMaxWidth()
            .clickable(rememberNoRipple(), null, onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = if (danger) c.danger else c.text)
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 12.sp, color = c.textMuted)
        }
    }
}
