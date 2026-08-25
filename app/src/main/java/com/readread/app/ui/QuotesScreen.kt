package com.readread.app.ui

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readread.app.data.Store
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val qdf = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

@Composable
fun QuotesScreen(store: Store, onOpen: (String, Int) -> Unit) {
    val c = appColors()
    val data by store.data.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            "Цитаты",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = c.text,
            letterSpacing = (-0.5).sp,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
        )
        if (data.quotes.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(bottom = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(shape = CircleShape, color = c.surfaceAlt, modifier = Modifier.height(132.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        IconQuote(52.dp, c.textMuted.copy(alpha = 0.55f))
                    }
                }
                Spacer(Modifier.height(26.dp))
                Text("Нет цитат", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.text)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Удерживайте абзац в книге,\nчтобы сохранить его в цитаты",
                    fontSize = 13.5.sp,
                    color = c.textMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(data.quotes.size, key = { data.quotes[it].id }) { i ->
                    val q = data.quotes[i]
                    Surface(
                        shape = RoundedCornerShape(24),
                        color = c.surface,
                        modifier = Modifier.fillMaxWidth()
                            .clickable(rememberNoRipple(), null) { onOpen(q.bookId, q.chapterIndex) }
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text(
                                q.text,
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp,
                                color = c.text,
                                maxLines = 7
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(q.bookTitle, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1)
                                    val d = Instant.ofEpochMilli(q.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().format(qdf)
                                    Text(d, fontSize = 11.sp, color = c.textMuted)
                                }
                                CircleIconButton({ t, m -> IconCopy(18.dp, t, m) }, c.accent, size = 34, onClick = {
                                    clipboard.setText(AnnotatedString(q.text))
                                    Toast.makeText(ctx, "Скопировано", Toast.LENGTH_SHORT).show()
                                })
                                CircleIconButton({ t, m -> IconTrash(17.dp, t, m) }, c.danger, size = 34, onClick = {
                                    store.deleteQuote(q.id)
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

fun shareText(ctx: android.content.Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    ctx.startActivity(Intent.createChooser(send, null))
}
