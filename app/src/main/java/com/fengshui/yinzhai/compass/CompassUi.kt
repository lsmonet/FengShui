package com.fengshui.yinzhai.compass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.fengshui.core.LuopanMath
import com.fengshui.core.RuleBook
import kotlin.math.cos
import kotlin.math.sin

private const val CARDINALS = "子午卯酉"

/**
 * 三元罗盘盘面:外圈 360° 刻度,中圈八卦(每 45°),内圈二十四山(每 15°)。
 * 盘面随 bearing 旋转,指针固定向上。ruleBook 提供山名/卦名数据。
 */
@Composable
fun CompassDial(
    bearingDeg: Double,
    modifier: Modifier = Modifier,
    ruleBook: RuleBook? = null,
    lockedDeg: Double? = null,
) {
    val dialBg = Color(0xFF1B3A2F)
    val ringColor = Color(0xFFE8D9B5)
    val cardinalColor = Color(0xFFC8442C)
    val dimColor = Color(0xFF9DB5A6)

    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2f

        rotate(degrees = -bearingDeg.toFloat(), pivot = c) {
            // 盘底与外环
            drawCircle(dialBg, radius = r, center = c)
            drawCircle(ringColor, radius = r, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.02f))
            drawCircle(ringColor.copy(alpha = 0.6f), radius = r * 0.62f, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.008f))
            drawCircle(ringColor.copy(alpha = 0.4f), radius = r * 0.40f, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.008f))

            // 刻度:每 5° 一小格,15° 一大格
            for (d in 0 until 360 step 5) {
                val major = d % 15 == 0
                drawTick(c, r, d, r * (if (major) 0.10f else 0.05f), ringColor, if (major) 0.85f else 0.4f)
            }
            // 度数:每 30° 标注
            for (d in 0 until 360 step 30) {
                drawLabel(c, r * 0.88f, d.toDouble(), "$d", ringColor.copy(alpha = 0.55f), r * 0.07f)
            }

            // 二十四山
            ruleBook?.mountains?.forEach { m ->
                val isCardinal = m.name in CARDINALS
                drawLabel(
                    c, r * 0.53f, m.center.toDouble(),
                    m.name,
                    if (isCardinal) cardinalColor else ringColor,
                    r * 0.12f,
                )
                // 山界细线
                drawTick(c, r, m.from, r * 0.06f, ringColor, 0.35f)
            }
            // 八卦
            ruleBook?.let { rb ->
                listOf("坎" to 0.0, "艮" to 45.0, "震" to 90.0, "巽" to 135.0, "离" to 180.0, "坤" to 225.0, "兑" to 270.0, "乾" to 315.0)
                    .forEach { (g, deg) ->
                        drawLabel(c, r * 0.30f, deg, g, dimColor, r * 0.10f)
                    }
            }
        }

        // 锁定线
        lockedDeg?.let { locked ->
            rotate(degrees = (-bearingDeg + locked).toFloat(), pivot = c) {
                drawLine(
                    Color(0xFFFFC107),
                    start = Offset(c.x, c.y - r * 0.40f),
                    end = Offset(c.x, c.y - r * 0.97f),
                    strokeWidth = r * 0.025f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 固定指针(向上)
        drawCircle(Color(0xFF111111).copy(alpha = 0.35f), radius = r * 0.06f, center = c + Offset(0f, r * 0.015f))
        drawNeedle(c, r, cardinalColor, ringColor)
        drawCircle(Color(0xFFF5EFE0), radius = r * 0.045f, center = c)
    }
}

private fun DrawScope.drawNeedle(c: Offset, r: Float, red: Color, dark: Color) {
    val w = r * 0.09f
    val len = r * 0.72f
    // 北针(红,向上)
    drawTriangle(c, c - Offset(0f, len), w, red)
    // 南针(浅,向下)
    drawTriangle(c, c + Offset(0f, len), w, dark)
}

private fun DrawScope.drawTriangle(base: Offset, tip: Offset, halfWidth: Float, color: Color) {
    val dir = tip - base
    val norm = dir / kotlin.math.hypot(dir.x.toDouble(), dir.y.toDouble()).toFloat()
    val perp = Offset(-norm.y, norm.x) * halfWidth
    drawPath(
        androidx.compose.ui.graphics.Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(base.x + perp.x, base.y + perp.y)
            lineTo(base.x - perp.x, base.y - perp.y)
            close()
        },
        color,
    )
}

private fun DrawScope.drawTick(c: Offset, r: Float, deg: Int, len: Float, color: Color, alpha: Float) {
    val rad = Math.toRadians(deg.toDouble())
    val sinV = sin(rad).toFloat()
    val cosV = -cos(rad).toFloat()
    drawLine(
        color.copy(alpha = alpha),
        start = c + Offset(sinV, cosV) * (r * 0.965f),
        end = c + Offset(sinV, cosV) * (r * 0.965f - len),
        strokeWidth = r * 0.012f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawTick(c: Offset, r: Float, deg: Double, len: Float, color: Color, alpha: Float) {
    drawTick(c, r, Math.round(deg).toInt(), len, color, alpha)
}

private fun DrawScope.drawLabel(c: Offset, radius: Float, deg: Double, text: String, color: Color, fontSize: Float) {
    val rad = Math.toRadians(deg)
    val x = c.x + radius * sin(rad).toFloat()
    val y = c.y - radius * cos(rad).toFloat()
    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(
                (color.alpha * 255).toInt(),
                (color.red * 255).toInt(),
                (color.green * 255).toInt(),
                (color.blue * 255).toInt(),
            )
            textSize = fontSize
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        drawText(text, x, y + fontSize * 0.35f, paint)
    }
}

/** 读数信息面板:度数、坐向、卦、五行、空亡警示 */
@Composable
fun BearingInfoPanel(angleDeg: Double?, ruleBook: RuleBook?, title: String = "当前朝向") {
    Column(Modifier.fillMaxWidth()) {
        if (angleDeg == null || ruleBook == null) {
            Text("等待读数…", style = MaterialTheme.typography.bodyMedium)
            return
        }
        val m = ruleBook.mountainOf(angleDeg)
        val sit = ruleBook.mountainOf(LuopanMath.opposite(angleDeg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(8.dp))
            Text(
                String.format("%.1f°", LuopanMath.norm(angleDeg)),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            buildString {
                append("向 ${m?.name ?: "?"} · 坐 ${sit?.name ?: "?"}")
                if (sit?.name != null && m?.name != null) append(" → ${sit.name}山${m.name}向")
                m?.let { append("  ·  ${it.trigram}卦 · 五行属${it.element}") }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        val hit = ruleBook.boundaryHit(angleDeg)
        if (hit != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                if (hit.isMajor) "⚠ 大空亡:压卦界线(${hit.label}) — 大凶,建议避开"
                else "⚠ 小空亡:压两山界线(${hit.label}) — 大凶,建议避开",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.padding(bottom = 2.dp))
    }
}
