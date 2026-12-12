package com.sahithi.kinora.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.sahithi.kinora.ui.theme.KinoraColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated brand intro: the reel ring draws itself, the play triangle pops in,
 * the REELVANA letters rise one by one, then the tagline fades in.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val ring = remember { Animatable(0f) }
    val play = remember { Animatable(0f) }
    val letters = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.35f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowAlpha",
    )

    LaunchedEffect(Unit) {
        ring.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        launch { play.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
        letters.animateTo(1f, tween(700))
        tagline.animateTo(1f, tween(500))
        delay(700)
        onFinished()
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(KinoraColors.SurfaceHigh, KinoraColors.Background), radius = 1400f)
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(170.dp)) {
                val stroke = size.minDimension * 0.09f
                val inset = stroke / 2 + 6f
                // soft glow behind the ring
                drawCircle(KinoraColors.Accent.copy(alpha = glow * 0.25f * ring.value), radius = size.minDimension / 2)
                rotate(-90f) {
                    drawArc(
                        color = KinoraColors.Accent,
                        startAngle = 0f,
                        sweepAngle = 360f * ring.value,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                // three reel holes appear with the ring
                val r = size.minDimension * 0.05f
                val c = center
                val d = size.minDimension * 0.30f
                listOf(Offset(c.x - d, c.y + r), Offset(c.x - r, c.y - d), Offset(c.x - r, c.y + d)).forEach {
                    drawCircle(KinoraColors.Accent.copy(alpha = ring.value), radius = r, center = it)
                }
                // play triangle
                val s = play.value
                if (s > 0f) {
                    val w = size.width * 0.30f * s
                    val h = size.height * 0.34f * s
                    val path = Path().apply {
                        moveTo(c.x - w * 0.35f, c.y - h / 2)
                        lineTo(c.x + w * 0.65f, c.y)
                        lineTo(c.x - w * 0.35f, c.y + h / 2)
                        close()
                    }
                    drawPath(path, KinoraColors.Gold)
                }
            }
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val word = "REELVANA"
                word.forEachIndexed { i, ch ->
                    val start = i / word.length.toFloat()
                    val p = ((letters.value - start) * 3f).coerceIn(0f, 1f)
                    Text(
                        ch.toString(),
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        color = KinoraColors.TextPrimary,
                        modifier = Modifier.alpha(p).scale(0.7f + 0.3f * p),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Every story, on the big screen",
                style = MaterialTheme.typography.titleMedium,
                color = KinoraColors.Gold,
                modifier = Modifier.alpha(tagline.value),
            )
        }
    }
}
