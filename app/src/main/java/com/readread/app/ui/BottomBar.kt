package com.readread.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TabItem(
    val label: String,
    val icon: @Composable (Color, Modifier) -> Unit
)

val tabs = listOf(
    TabItem("Библиотека") { t, m -> IconLibrary(23.dp, t, m) },
    TabItem("Цитаты") { t, m -> IconQuote(23.dp, t, m) },
    TabItem("Статистика") { t, m -> IconStats(23.dp, t, m) },
    TabItem("Настройки") { t, m -> IconSliders(23.dp, t, m) }
)

@Composable
fun BottomBar(
    visible: Boolean,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val c = appColors()
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.navigationBarsPadding()) {
                Surface(
                    shape = RoundedCornerShape(30),
                    color = c.overlay,
                    modifier = Modifier
                        .padding(horizontal = 36.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        Modifier
                            .height(62.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { i, tab ->
                            val sel = i == selected
                            val bg by animateColorAsState(
                                if (sel) c.accent.copy(alpha = 0.13f) else Color.Transparent,
                                label = "tabBg"
                            )
                            val tint = if (sel) c.accent else c.textMuted
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(22))
                                    .background(bg)
                                    .clickable(rememberNoRipple(), null) { onSelect(i) }
                                    .padding(vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                tab.icon(tint, Modifier.size(23.dp))
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    tab.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
