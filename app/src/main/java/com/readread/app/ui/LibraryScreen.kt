package com.readread.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readread.app.data.Book
import com.readread.app.data.Store
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val df = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun LibraryScreen(store: Store, onOpen: (String) -> Unit) {
    val c = appColors()
    val data by store.data.collectAsStateWithLifecycle()
    val busy by store.busy.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<Book?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            store.importBook(uri)
                .onFailure { e ->
                    Toast.makeText(ctx, e.message ?: "Ошибка импорта", Toast.LENGTH_SHORT).show()
                }
        }
    }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Библиотека",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.text,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.weight(1f)
                )
                CircleIconButton({ t, m -> IconPlus(22.dp, t, m) }, c.accent, {
                    importLauncher.launch(arrayOf("*/*"))
                }, bg = c.surfaceAlt)
            }
            if (data.books.isEmpty()) {
                EmptyLibrary()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(data.books.size, key = { data.books[it].id }) { i ->
                        val b = data.books[i]
                        BookCard(b, { onOpen(b.id) }, { pendingDelete = b })
                    }
                }
            }
        }
        if (busy) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
            }
        }
        pendingDelete?.let { b ->
            ConfirmDialog(
                title = "Удалить книгу?",
                text = "«${b.title}» будет удалена вместе с прогрессом чтения.",
                confirmLabel = "Удалить",
                destructive = true,
                onDismiss = { pendingDelete = null },
                onConfirm = { store.deleteBook(b.id); pendingDelete = null }
            )
        }
    }
}

@Composable
private fun EmptyLibrary() {
    val c = appColors()
    Column(
        Modifier.fillMaxSize().padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = c.surfaceAlt, modifier = Modifier.size(132.dp)) {
            Box(contentAlignment = Alignment.Center) {
                IconBookOpen(56.dp, c.textMuted.copy(alpha = 0.55f))
            }
        }
        Spacer(Modifier.height(26.dp))
        Text("Пока пусто", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.text)
        Spacer(Modifier.height(8.dp))
        Text(
            "Нажмите «плюс», чтобы добавить книгу\nв формате TXT, EPUB, FB2 или PDF",
            fontSize = 13.5.sp,
            color = c.textMuted,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun BookCard(b: Book, onOpen: () -> Unit, onDelete: () -> Unit) {
    val c = appColors()
    Surface(
        shape = RoundedCornerShape(24),
        color = c.surface,
        modifier = Modifier.fillMaxWidth().clickable(rememberNoRipple(), null, onClick = onOpen)
    ) {
        Row(Modifier.padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    b.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.text,
                    maxLines = 2
                )
                if (b.author.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(b.author, fontSize = 13.sp, color = c.textMuted, maxLines = 1)
                }
                Spacer(Modifier.height(12.dp))
                ProgressBarThin(b.progress)
                Spacer(Modifier.height(7.dp))
                Text(
                    subtitle(b),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (b.finished) c.success else c.textMuted
                )
            }
            CircleIconButton({ t, m -> IconTrash(19.dp, t, m) }, c.textMuted.copy(alpha = 0.75f), onDelete, size = 38)
        }
    }
}

fun subtitle(b: Book): String = if (b.finished) {
    val d = b.finishedAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(df) } ?: ""
    "Прочитана" + if (d.isNotBlank()) " · $d" else ""
} else {
    val p = (b.progress * 100).toInt()
    if (p > 0) "глава ${b.chapterIndex + 1} · $p%" else "не начата"
}
