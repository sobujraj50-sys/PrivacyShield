package io.github.sobujraj50sys.privacyshield.ui

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap

/** Shield + check mark, drawn in a 100x100 box. */
fun DrawScope.drawShield(fill: Color, check: Color, highlight: Color? = null) {
    val s = size.minDimension / 100f
    val ox = (size.width - 100f * s) / 2f
    val oy = (size.height - 100f * s) / 2f
    fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    val shield = Path().apply {
        moveTo(p(50f, 4f).x, p(50f, 4f).y)
        lineTo(p(90f, 18f).x, p(90f, 18f).y)
        lineTo(p(90f, 48f).x, p(90f, 48f).y)
        cubicTo(p(90f, 73f).x, p(90f, 73f).y, p(72f, 90f).x, p(72f, 90f).y, p(50f, 98f).x, p(50f, 98f).y)
        cubicTo(p(28f, 90f).x, p(28f, 90f).y, p(10f, 73f).x, p(10f, 73f).y, p(10f, 48f).x, p(10f, 48f).y)
        lineTo(p(10f, 18f).x, p(10f, 18f).y)
        close()
    }
    drawPath(shield, fill)
    if (highlight != null) {
        val half = Path().apply {
            moveTo(p(50f, 4f).x, p(50f, 4f).y)
            lineTo(p(90f, 18f).x, p(90f, 18f).y)
            lineTo(p(90f, 48f).x, p(90f, 48f).y)
            cubicTo(p(90f, 73f).x, p(90f, 73f).y, p(72f, 90f).x, p(72f, 90f).y, p(50f, 98f).x, p(50f, 98f).y)
            close()
        }
        drawPath(half, highlight)
    }
    val tick = Path().apply {
        moveTo(p(31f, 52f).x, p(31f, 52f).y)
        lineTo(p(45f, 66f).x, p(45f, 66f).y)
        lineTo(p(70f, 39f).x, p(70f, 39f).y)
    }
    drawPath(tick, check, style = Stroke(width = 9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
fun ShieldLogo(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawShield(C.Accent, Color.White, C.AccentSoft) }
}

/** The big round on/off button on the home screen. */
@Composable
fun ShieldOrb(on: Boolean, paused: Boolean, onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.85f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "glow",
    )
    val active = on && !paused
    val ring = when {
        active -> C.Accent
        paused -> C.Warn
        else -> C.Line
    }
    Box(
        Modifier
            .size(220.dp)
            .clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().scale(if (active) glow else 0.92f)) {
            drawCircle(Brush.radialGradient(listOf(ring.copy(alpha = 0.45f), Color.Transparent)))
        }
        Canvas(Modifier.size(170.dp)) {
            drawCircle(Brush.linearGradient(
                if (active) listOf(Color(0xFF6E4BFF), Color(0xFF9C7DFF)) else listOf(C.CardHigh, C.Card),
                start = Offset.Zero, end = Offset(size.width, size.height),
            ))
            drawCircle(ring, style = Stroke(width = 3.dp.toPx()))
        }
        Canvas(Modifier.size(78.dp)) {
            if (active) drawShield(Color.White, C.Accent)
            else drawShield(C.Muted.copy(alpha = 0.5f), C.Card)
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(C.Card)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = C.Muted,
        letterSpacing = 1.sp,
    )
}

@Composable
fun RowScope.StatTile(value: String, label: String, color: Color = C.Text) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(C.Card)
            .padding(vertical = 14.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = C.Muted, textAlign = TextAlign.Center, maxLines = 2)
    }
}

fun gradeColor(g: String): Color = when (g) {
    "A+", "A" -> C.Good
    "B" -> Color(0xFF9BE15D)
    "C" -> C.Warn
    "D" -> Color(0xFFFF8A4C)
    else -> C.Bad
}

@Composable
fun GradeBadge(grade: String, size: Dp = 40.dp) {
    val c = gradeColor(grade)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3.2f)).background(c.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(grade, color = c, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
    }
}

@Composable
fun SettingSwitch(title: String, subtitle: String? = null, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) C.Text else C.Muted)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = C.Accent, uncheckedTrackColor = C.CardHigh),
        )
    }
}

@Composable
fun SettingRow(title: String, subtitle: String? = null, trailing: String? = null, trailingColor: Color = C.AccentSoft, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
        }
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelLarge, color = trailingColor)
    }
}

@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line.copy(alpha = 0.6f)))
}

/** Simple bar chart: values with labels under each bar. */
@Composable
fun BarChart(values: List<Int>, labels: List<String>, height: Dp = 120.dp, highlightLast: Boolean = true) {
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Column {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val bw = slot * 0.58f
            values.forEachIndexed { i, v ->
                val h = (v.toFloat() / max) * (size.height - 6f)
                val color = if (highlightLast && i == values.lastIndex) C.Accent else C.AccentSoft.copy(alpha = 0.45f)
                drawRoundRect(
                    color,
                    topLeft = Offset(i * slot + (slot - bw) / 2, size.height - h.coerceAtLeast(3f)),
                    size = Size(bw, h.coerceAtLeast(3f)),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw / 3, bw / 3),
                )
            }
        }
        if (labels.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            labels.forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = C.Muted,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Clip)
            }
        }
    }
}

/** Horizontal share bar used for the company list. */
@Composable
fun ShareBar(fraction: Float, color: Color = C.Accent) {
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(C.CardHigh)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0.02f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
    }
}

object AppIcons {
    private val cache = ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()
    fun get(ctx: Context, pkg: String): androidx.compose.ui.graphics.ImageBitmap? {
        cache[pkg]?.let { return it }
        return try {
            val d: Drawable = ctx.packageManager.getApplicationIcon(pkg)
            d.toBitmap(96, 96).asImageBitmap().also { cache[pkg] = it }
        } catch (_: Exception) { null }
    }
}

@Composable
fun AppIcon(pkg: String, size: Dp = 40.dp) {
    val ctx = LocalContext.current
    val bmp = remember(pkg) { AppIcons.get(ctx, pkg) }
    if (bmp != null) {
        Image(bmp, null, Modifier.size(size).clip(RoundedCornerShape(size / 4)))
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(C.CardHigh), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size * 0.55f)) { drawShield(C.Muted.copy(alpha = 0.6f), C.CardHigh) }
        }
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 4.dp),
        color = color, style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun HGap(w: Dp) = Spacer(Modifier.width(w))
