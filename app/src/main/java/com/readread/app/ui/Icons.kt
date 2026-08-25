package com.readread.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val SW = 1.8f

@Composable
fun RIcon(
    size: Dp = 24.dp,
    tint: Color,
    modifier: Modifier = Modifier,
    draw: DrawScope.(Float) -> Unit
) {
    Canvas(modifier.then(Modifier.defaultMinSize(minWidth = size, minHeight = size))) {
        val s = this.size.width / 24f
        this.draw(s)
    }
}

private fun DrawScope.strokeP(s: Float, color: Color, w: Float = SW, build: Path.() -> Unit) {
    val p = Path()
    p.build()
    withTransform({ scale(s, s, pivot = Offset.Zero) }) {
        drawPath(p, color, style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun IconLibrary(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(16f, 6f); lineTo(20f, 20f)
        moveTo(12f, 6f); lineTo(12f, 20f)
        moveTo(8f, 8f); lineTo(8f, 20f)
        moveTo(4f, 4f); lineTo(4f, 20f)
    }
}

@Composable
fun IconStats(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(4f, 4f); lineTo(4f, 20f); lineTo(20f, 20f)
        moveTo(9f, 16f); lineTo(9f, 11f)
        moveTo(14f, 16f); lineTo(14f, 7f)
        moveTo(19f, 16f); lineTo(19f, 12.5f)
    }
}

@Composable
fun IconSliders(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(3f, 7f); lineTo(9.2f, 7f)
        moveTo(14.8f, 7f); lineTo(21f, 7f)
        moveTo(3f, 17f); lineTo(11.2f, 17f)
        moveTo(16.8f, 17f); lineTo(21f, 17f)
    }
    withTransform({ scale(s, s, pivot = Offset.Zero) }) {
        drawCircle(tint, radius = 2.3f, center = Offset(12f, 7f), style = Stroke(SW, cap = StrokeCap.Round))
        drawCircle(tint, radius = 2.3f, center = Offset(14f, 17f), style = Stroke(SW, cap = StrokeCap.Round))
    }
}

@Composable
fun IconQuote(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(10.5f, 6.5f)
        lineTo(8f, 6.5f)
        quadraticBezierTo(6.5f, 6.5f, 6.5f, 8f)
        lineTo(6.5f, 10.5f)
        quadraticBezierTo(6.5f, 12f, 8f, 12f)
        lineTo(9f, 12f)
        lineTo(9f, 12.5f)
        quadraticBezierTo(9f, 16f, 5.5f, 17.5f)
        lineTo(6f, 18.5f)
        quadraticBezierTo(11f, 16.5f, 11f, 11f)
        lineTo(11f, 8f)
        quadraticBezierTo(11f, 6.5f, 9.5f, 6.5f)
        close()
        moveTo(18f, 6.5f)
        lineTo(15.5f, 6.5f)
        quadraticBezierTo(14f, 6.5f, 14f, 8f)
        lineTo(14f, 10.5f)
        quadraticBezierTo(14f, 12f, 15.5f, 12f)
        lineTo(16.5f, 12f)
        lineTo(16.5f, 12.5f)
        quadraticBezierTo(16.5f, 16f, 13f, 17.5f)
        lineTo(13.5f, 18.5f)
        quadraticBezierTo(18.5f, 16.5f, 18.5f, 11f)
        lineTo(18.5f, 8f)
        quadraticBezierTo(18.5f, 6.5f, 17f, 6.5f)
        close()
    }
}

@Composable
fun IconPlus(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(12f, 5f); lineTo(12f, 19f)
        moveTo(5f, 12f); lineTo(19f, 12f)
    }
}

@Composable
fun IconBack(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(19f, 12f); lineTo(5f, 12f)
        moveTo(11f, 18f); lineTo(5f, 12f); lineTo(11f, 6f)
    }
}

@Composable
fun IconChevronLeft(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(14.5f, 6f); lineTo(8.5f, 12f); lineTo(14.5f, 18f)
    }
}

@Composable
fun IconChevronRight(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f)
    }
}

@Composable
fun IconClose(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(6f, 6f); lineTo(18f, 18f)
        moveTo(18f, 6f); lineTo(6f, 18f)
    }
}

@Composable
fun IconCheck(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7f)
    }
}

@Composable
fun IconTrash(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(4f, 7f); lineTo(20f, 7f)
        moveTo(9.5f, 7f); lineTo(9.5f, 4.5f); lineTo(14.5f, 4.5f); lineTo(14.5f, 7f)
        moveTo(6.5f, 7f); lineTo(7.5f, 20f); lineTo(16.5f, 20f); lineTo(17.5f, 7f)
        moveTo(10f, 11f); lineTo(10f, 16f)
        moveTo(14f, 11f); lineTo(14f, 16f)
    }
}

@Composable
fun IconCopy(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(9f, 9f); lineTo(9f, 4.5f); lineTo(19.5f, 4.5f); lineTo(19.5f, 15f); lineTo(15f, 15f)
        moveTo(4.5f, 9f); lineTo(15f, 9f); lineTo(15f, 19.5f); lineTo(4.5f, 19.5f); close()
    }
}

@Composable
fun IconShare(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(12f, 3f); lineTo(12f, 14.5f)
        moveTo(7.5f, 7.5f); lineTo(12f, 3f); lineTo(16.5f, 7.5f)
        moveTo(5f, 12.5f); lineTo(5f, 19f); lineTo(19f, 19f); lineTo(19f, 12.5f)
    }
}

@Composable
fun IconUpload(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(12f, 15.5f); lineTo(12f, 4f)
        moveTo(7.5f, 8f); lineTo(12f, 3.5f); lineTo(16.5f, 8f)
        moveTo(4.5f, 14.5f); lineTo(4.5f, 18.5f)
        quadraticBezierTo(4.5f, 20.5f, 6.5f, 20.5f)
        lineTo(17.5f, 20.5f)
        quadraticBezierTo(19.5f, 20.5f, 19.5f, 18.5f)
        lineTo(19.5f, 14.5f)
    }
}

@Composable
fun IconBookOpen(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(3.5f, 4f); lineTo(8.5f, 4f)
        quadraticBezierTo(12f, 4.5f, 12f, 7.5f)
        lineTo(12f, 20f)
        quadraticBezierTo(12f, 17f, 9f, 17f)
        lineTo(3.5f, 17f)
        close()
        moveTo(20.5f, 4f); lineTo(15.5f, 4f)
        quadraticBezierTo(12f, 4.5f, 12f, 7.5f)
        lineTo(12f, 20f)
        quadraticBezierTo(12f, 17f, 15f, 17f)
        lineTo(20.5f, 17f)
        close()
    }
}

@Composable
fun IconList(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(8f, 6f); lineTo(20f, 6f)
        moveTo(8f, 12f); lineTo(20f, 12f)
        moveTo(8f, 18f); lineTo(20f, 18f)
    }
    withTransform({ scale(s, s, pivot = Offset.Zero) }) {
        drawCircle(tint, radius = 1.25f, center = Offset(4.2f, 6f))
        drawCircle(tint, radius = 1.25f, center = Offset(4.2f, 12f))
        drawCircle(tint, radius = 1.25f, center = Offset(4.2f, 18f))
    }
}

@Composable
fun IconMinus(size: Dp = 24.dp, tint: Color, modifier: Modifier = Modifier) = RIcon(size, tint, modifier) { s ->
    strokeP(s, tint) {
        moveTo(6f, 12f); lineTo(18f, 12f)
    }
}
