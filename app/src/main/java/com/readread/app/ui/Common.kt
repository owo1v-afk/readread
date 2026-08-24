package com.readread.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun rememberNoRipple(): MutableInteractionSource = remember { MutableInteractionSource() }

@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = appColors()
    Surface(color = c.surfaceAlt, shape = RoundedCornerShape(14), modifier = modifier) {
        Row(Modifier.padding(3.dp)) {
            options.forEachIndexed { i, o ->
                val sel = i == selected
                val bg by animateColorAsState(
                    if (sel) c.surface else Color.Transparent,
                    tween(220), label = "segBg"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11))
                        .background(bg)
                        .clickable(rememberNoRipple(), null) { onSelect(i) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val tc by animateColorAsState(
                        if (sel) c.text else c.textMuted, tween(220), label = "segTc"
                    )
                    Text(o, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = tc, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = appColors()
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textMuted,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
            )
        }
        Surface(shape = RoundedCornerShape(24), color = c.surface) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) { content() }
        }
    }
}

@Composable
fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    val c = appColors()
    Surface(shape = RoundedCornerShape(24), color = c.surface, modifier = modifier) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.height(5.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.textMuted, maxLines = 1)
        }
    }
}

@Composable
fun Chip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = appColors()
    val bg by animateColorAsState(
        if (selected) c.accent.copy(alpha = 0.14f) else c.surfaceAlt, tween(200), label = "chipBg"
    )
    Surface(
        shape = RoundedCornerShape(12),
        color = bg,
        modifier = Modifier.clickable(rememberNoRipple(), null, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = if (trailing != null) 4.dp else 12.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) c.accent else c.textMuted,
                maxLines = 1
            )
            trailing?.invoke()
        }
    }
}

@Composable
fun CircleIconButton(
    icon: @Composable (Color, Modifier) -> Unit,
    tint: Color,
    onClick: () -> Unit,
    size: Int = 40,
    bg: Color? = null
) {
    val c = appColors()
    Box(
        Modifier
            .defaultMinSize(minWidth = size.dp, minHeight = size.dp)
            .clip(CircleShape)
            .background(bg ?: Color.Transparent)
            .clickable(rememberNoRipple(), null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon(tint, Modifier)
    }
}

@Composable
fun ProgressBarThin(fraction: Float, modifier: Modifier = Modifier) {
    val c = appColors()
    val f by animateFloatAsState(
        fraction.coerceIn(0f, 1f),
        spring(stiffness = Spring.StiffnessLow), label = "prog"
    )
    Box(
        modifier
            .height(4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(c.surfaceAlt)
    ) {
        Box(
            Modifier
                .height(4.dp)
                .fillMaxWidth(f)
                .clip(RoundedCornerShape(2.dp))
                .background(c.accent)
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val c = appColors()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24),
        title = { Text(title, color = c.text, fontWeight = FontWeight.Bold) },
        text = { Text(text, color = c.textMuted) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = if (destructive) c.danger else c.accent)
            ) { Text(confirmLabel, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = c.textMuted)) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun PressScale(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "ps")
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clickable(src, null) {}) { content() }
}
