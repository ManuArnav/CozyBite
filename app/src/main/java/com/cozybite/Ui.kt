package com.cozybite

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val Bg = Color(0xFF121010)
val SurfaceCard = Color(0xFF211C1B)
val SurfaceDeep = Color(0xFF1A1615)
val SheetBg = Color(0xFF24201F)
val PillBg = Color(0xFF2F2927)
val BorderCol = Color(0xFF3A312E)
val Coral = Color(0xFFFAA992)
val CoralHi = Color(0xFFFEC7B4)
val CoralDeep = Color(0xFFE7866E)
val Cream = Color(0xFFFAF2EF)
val Muted = Color(0xFFA69994)
val TrackCol = Color(0xFF433836)
val Ink = Color(0xFF2C1612)
val Over = Color(0xFFFF7B72)
val CardShape = RoundedCornerShape(24.dp)

@Composable
fun Txt(
    s: String,
    size: Int = 16,
    color: Color = Cream,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign = TextAlign.Start
) = Text(
    s,
    fontSize = size.sp,
    color = color,
    fontWeight = weight,
    lineHeight = (size * 1.25).sp,
    maxLines = maxLines,
    textAlign = align
)

@Composable
fun NavIcon(tab: String, color: Color, active: Boolean) = Canvas(Modifier.size(22.dp)) {
    val w = size.width
    val h = size.height
    val sw = 1.8.dp.toPx()
    val st = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (tab) {
        "Home" -> {
            val path = Path().apply {
                moveTo(w * 0.14f, h * 0.46f)
                lineTo(w * 0.5f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.46f)
                lineTo(w * 0.80f, h * 0.46f)
                lineTo(w * 0.80f, h * 0.88f)
                lineTo(w * 0.20f, h * 0.88f)
                lineTo(w * 0.20f, h * 0.46f)
                close()
            }
            if (active) drawPath(path, color) else drawPath(path, color, style = st)
        }
        "History" -> {
            drawRoundRect(
                color,
                Offset(w * 0.16f, h * 0.22f),
                Size(w * 0.68f, h * 0.64f),
                CornerRadius(4.dp.toPx()),
                style = st
            )
            drawLine(color, Offset(w * 0.16f, h * 0.42f), Offset(w * 0.84f, h * 0.42f), sw)
            drawLine(color, Offset(w * 0.34f, h * 0.12f), Offset(w * 0.34f, h * 0.28f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.28f), sw, StrokeCap.Round)
            drawCircle(color, 1.5.dp.toPx(), Offset(w * 0.36f, h * 0.62f))
            drawCircle(color, 1.5.dp.toPx(), Offset(w * 0.64f, h * 0.62f))
        }
        "Stats" -> {
            val c = Offset(w * 0.5f, h * 0.52f)
            val r = w * 0.36f
            drawCircle(color, r, c, style = st)
            drawLine(color, c, Offset(c.x, c.y - r), sw, StrokeCap.Round)
            drawLine(color, c, Offset(c.x + r * 0.9f, c.y + r * 0.25f), sw, StrokeCap.Round)
        }
        else -> {
            val c = Offset(w * 0.5f, h * 0.5f)
            for (i in 0 until 8) {
                val a = (i * 45.0) * PI / 180.0
                drawLine(
                    color,
                    Offset(c.x + cos(a).toFloat() * w * 0.29f, c.y + sin(a).toFloat() * h * 0.29f),
                    Offset(c.x + cos(a).toFloat() * w * 0.42f, c.y + sin(a).toFloat() * h * 0.42f),
                    sw,
                    StrokeCap.Round
                )
            }
            drawCircle(color, w * 0.28f, c, style = st)
            drawCircle(color, w * 0.12f, c, style = st)
        }
    }
}

@Composable
fun BtnIcon(kind: String, color: Color, sizeDp: Int = 18) = Canvas(Modifier.size(sizeDp.dp)) {
    val w = size.width
    val h = size.height
    val sw = 1.7.dp.toPx()
    val st = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (kind) {
        "camera" -> {
            drawRoundRect(
                color,
                Offset(w * 0.1f, h * 0.28f),
                Size(w * 0.8f, h * 0.56f),
                CornerRadius(3.dp.toPx()),
                style = st
            )
            drawLine(color, Offset(w * 0.34f, h * 0.26f), Offset(w * 0.42f, h * 0.16f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.42f, h * 0.16f), Offset(w * 0.58f, h * 0.16f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.58f, h * 0.16f), Offset(w * 0.66f, h * 0.26f), sw, StrokeCap.Round)
            drawCircle(color, w * 0.15f, Offset(w * 0.5f, h * 0.56f), style = st)
        }
        "gallery" -> {
            drawRoundRect(
                color,
                Offset(w * 0.12f, h * 0.16f),
                Size(w * 0.76f, h * 0.68f),
                CornerRadius(3.dp.toPx()),
                style = st
            )
            drawCircle(color, w * 0.08f, Offset(w * 0.34f, h * 0.38f))
            val p = Path().apply {
                moveTo(w * 0.16f, h * 0.78f)
                lineTo(w * 0.40f, h * 0.54f)
                lineTo(w * 0.56f, h * 0.68f)
                lineTo(w * 0.70f, h * 0.52f)
                lineTo(w * 0.86f, h * 0.78f)
            }
            drawPath(p, color, style = st)
        }
        "check" -> {
            val p = Path().apply {
                moveTo(w * 0.18f, h * 0.52f)
                lineTo(w * 0.42f, h * 0.76f)
                lineTo(w * 0.84f, h * 0.26f)
            }
            drawPath(p, color, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        "avatar" -> {
            drawCircle(color, w * 0.17f, Offset(w * 0.5f, h * 0.33f))
            drawArc(color, 180f, 180f, true, Offset(w * 0.16f, h * 0.54f), Size(w * 0.68f, h * 0.64f))
        }
        "sparkle" -> {
            val p = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                lineTo(w * 0.62f, h * 0.38f)
                lineTo(w * 0.92f, h * 0.5f)
                lineTo(w * 0.62f, h * 0.62f)
                lineTo(w * 0.5f, h * 0.92f)
                lineTo(w * 0.38f, h * 0.62f)
                lineTo(w * 0.08f, h * 0.5f)
                lineTo(w * 0.38f, h * 0.38f)
                close()
            }
            drawPath(p, color)
        }
        "edit" -> {
            val p = Path().apply {
                moveTo(w * 0.18f, h * 0.82f)
                lineTo(w * 0.24f, h * 0.60f)
                lineTo(w * 0.72f, h * 0.12f)
                lineTo(w * 0.88f, h * 0.28f)
                lineTo(w * 0.40f, h * 0.76f)
                close()
            }
            drawPath(p, color, style = st)
        }
        else -> {
            val c = Offset(w * 0.5f, h * 0.52f)
            val p = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) w * 0.44f else w * 0.20f
                val a = ((i * 36.0) - 90.0) * PI / 180.0
                val x = c.x + cos(a).toFloat() * r
                val y = c.y + sin(a).toFloat() * r
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            if (kind == "star_on") drawPath(p, color)
            else drawPath(p, color, style = Stroke(1.4.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
fun CalorieArcCard(today: Int, goal: Int, carbs: Int, protein: Int, fat: Int, onClick: () -> Unit) {
    val over = today > goal
    val left = goal - today
    val frac by animateFloatAsState((today.toFloat() / maxOf(1, goal)).coerceIn(0f, 1f), label = "arc")
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF28211F), Color(0xFF1A1615))))
            .border(1.dp, BorderCol, RoundedCornerShape(30.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(178.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(194.dp)) {
                val pad = 14.dp.toPx()
                val arcSz = size.width - pad * 2
                val tl = Offset(pad, pad + 6.dp.toPx())
                val sz = Size(arcSz, arcSz)
                val start = 145f
                val maxSweep = 250f
                drawArc(
                    TrackCol,
                    start,
                    maxSweep,
                    false,
                    tl,
                    sz,
                    style = Stroke(11.dp.toPx(), cap = StrokeCap.Round)
                )
                if (today > 0) {
                    val sweep = (maxSweep * frac).coerceAtLeast(6f)
                    val glowCol = if (over) Over else Coral
                    val brush = if (over) Brush.linearGradient(listOf(Over, Color(0xFFFFA59E)))
                    else Brush.linearGradient(listOf(CoralDeep, Coral, CoralHi))
                    drawArc(
                        glowCol.copy(alpha = 0.16f),
                        start,
                        sweep,
                        false,
                        tl,
                        sz,
                        style = Stroke(24.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        glowCol.copy(alpha = 0.30f),
                        start,
                        sweep,
                        false,
                        tl,
                        sz,
                        style = Stroke(16.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush,
                        start,
                        sweep,
                        false,
                        tl,
                        sz,
                        style = Stroke(11.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Column(Modifier.padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (over) Over else Cream
                        )
                    ) { append(fmtNum(today)) }
                    withStyle(
                        SpanStyle(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Normal,
                            color = Muted
                        )
                    ) { append(" /") }
                })
                Txt("${fmtNum(goal)} kcal", 19, Cream, FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Txt(
                    if (over) "${fmtNum(-left)} kcal over limit" else "${fmtNum(left)} kcal remaining",
                    12,
                    if (over) Over else Muted
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Carbs" to carbs, "Protein" to protein, "Fat" to fat).forEach { (lbl, g) ->
                Row(
                    Modifier.background(PillBg, RoundedCornerShape(20.dp))
                        .border(1.dp, Color(0xFF423936), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Txt("$lbl ", 12, Muted)
                    Txt("${g}g", 12, Cream, FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun DishThumb(emoji: String, thumbFile: String, sizeDp: Int, context: Context) {
    val bmp = remember(thumbFile) { loadThumb(context, thumbFile) }
    Box(
        Modifier.size(sizeDp.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF3A312E), Color(0xFF1E1918))))
            .border(1.dp, Color(0xFF463B38), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bmp.asImageBitmap(),
                null,
                Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(emoji, fontSize = (sizeDp * 0.48f).sp)
        }
    }
}

@Composable
fun ScannerPreview(bitmap: Bitmap?, fallbackEmoji: String, sizeDp: Int = 138) {
    if (bitmap == null) {
        val circleDp = (sizeDp * 0.66f).dp
        Box(
            Modifier.size(circleDp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF3B312E), Color(0xFF201A19))))
                .border(1.5.dp, Color(0xFF564844), CircleShape),
            contentAlignment = Alignment.Center
        ) { Text(fallbackEmoji, fontSize = (sizeDp * 0.30f).sp) }
        return
    }
    val innerDp = (sizeDp * 0.80f).dp
    Box(Modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(innerDp)
                .clip(CircleShape)
                .background(Color(0xFF181413))
                .border(2.dp, Color(0xFF4C3F3B), CircleShape)
        ) {
            Image(
                bitmap.asImageBitmap(),
                null,
                Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val arm = (sizeDp * 0.14f).dp.toPx()
            val cr = 7.dp.toPx()
            val p = 4.dp.toPx()
            val sw = 2.4.dp.toPx()
            val corners = listOf(
                Path().apply {
                    moveTo(p, p + arm)
                    lineTo(p, p + cr)
                    arcTo(Rect(p, p, p + cr * 2, p + cr * 2), 180f, 90f, false)
                    lineTo(p + arm, p)
                },
                Path().apply {
                    moveTo(w - p - arm, p)
                    lineTo(w - p - cr, p)
                    arcTo(Rect(w - p - cr * 2, p, w - p, p + cr * 2), 270f, 90f, false)
                    lineTo(w - p, p + arm)
                },
                Path().apply {
                    moveTo(p, h - p - arm)
                    lineTo(p, h - p - cr)
                    arcTo(Rect(p, h - p - cr * 2, p + cr * 2, h - p), 180f, -90f, false)
                    lineTo(p + arm, h - p)
                },
                Path().apply {
                    moveTo(w - p - arm, h - p)
                    lineTo(w - p - cr, h - p)
                    arcTo(Rect(w - p - cr * 2, h - p - cr * 2, w - p, h - p), 90f, -90f, false)
                    lineTo(w - p, h - p - arm)
                }
            )
            corners.forEach { drawPath(it, Coral, style = Stroke(sw, cap = StrokeCap.Round)) }
            drawLine(
                Brush.horizontalGradient(listOf(Color.Transparent, Coral.copy(alpha = 0.8f), Color.Transparent)),
                Offset(p, h / 2f),
                Offset(w - p, h / 2f),
                1.5.dp.toPx()
            )
        }
    }
}

@Composable
fun CozySnackbar(data: SnackbarData) {
    val ok = !data.visuals.message.startsWith("Could not")
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .background(Color(0xFF2B2220), RoundedCornerShape(16.dp))
            .border(1.dp, Coral.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(end = 8.dp)) {
            Txt(data.visuals.message, 13, Cream, FontWeight.Medium)
        }
        if (ok) BtnIcon("check", Coral, 18)
    }
}
