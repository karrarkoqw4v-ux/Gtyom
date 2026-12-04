package com.alfarabi.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** تحكم عام بالحركات (الاختبارات توقفها حتى ما تعلّق) */
object Anim { @JvmField @Volatile var on = true }

/** رقم الدخولية المعتمدة (1 شروق، 2 نجوم، 3 أمواج) */
const val INTRO_STYLE = 1

private fun ease(x: Float) = (1f - (1f - x.coerceIn(0f, 1f)).let { it * it * it })
private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private val Gold = Color(0xFFF2B35E); private val Terra = Color(0xFFC9633F); private val Sky = Color(0xFF0AA6F5)

@Composable
private fun LogoBadge(size: Int, glow: Color, sc: Float) {
    Box(Modifier.size(size.dp).scale(sc).shadow(26.dp, CircleShape, ambientColor = glow, spotColor = glow).clip(CircleShape).background(Color.White).border(4.dp, Color.White, CircleShape)) {
        Image(painterResource(R.drawable.school_logo), null, Modifier.fillMaxSize().padding((size * .1f).dp), contentScale = ContentScale.Fit)
    }
}

/** لقطة دخولية بالوقت t من 0 إلى 1 (دالة صرفة حتى نقدر نصوّرها بأي لحظة) */
@Composable
fun IntroFrame(style: Int, t: Float) {
    when (style) { 2 -> IntroStars(t); 3 -> IntroWaves(t); else -> IntroSunrise(t) }
}

/* ============ 1) شروق: دفء + حلقات تتوسع + أشعة ============ */
@Composable
private fun IntroSunrise(t: Float) {
    val logoIn = ease(seg(t, .05f, .35f)); val tx = ease(seg(t, .38f, .6f)); val sub = ease(seg(t, .5f, .72f)); val dots = seg(t, .6f, 1f)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFFF4E4), Color(0xFFF7C9A6), Color(0xFFE88F62)))), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * .28f + 66.dp.toPx())
            // أشعة تدور
            for (i in 0 until 16) {
                val a = (i * 22.5f + t * 40f) * PI.toFloat() / 180f
                val p = Path().apply { moveTo(c.x, c.y); lineTo(c.x + cos(a - .05f) * size.height, c.y + sin(a - .05f) * size.height); lineTo(c.x + cos(a + .05f) * size.height, c.y + sin(a + .05f) * size.height); close() }
                drawPath(p, Color.White.copy(alpha = .10f * logoIn))
            }
            // حلقات تتوسع
            for (k in 0 until 3) {
                val r = ((t * 1.4f + k * .33f) % 1f)
                drawCircle(Terra.copy(alpha = (1f - r) * .35f * logoIn), radius = 70f + r * size.width * .6f, center = c, style = Stroke(width = 3f + (1 - r) * 5f))
            }
            // جزيئات تطفو
            for (i in 0 until 26) {
                val sx = ((i * 97) % 100) / 100f; val sp = .15f + ((i * 53) % 100) / 400f
                val y = size.height * (1f - ((t * sp + ((i * 31) % 100) / 100f) % 1f))
                drawCircle(Color.White.copy(alpha = .55f * logoIn), radius = 3f + (i % 4) * 2f, center = Offset(size.width * sx + sin(t * 6f + i) * 14f, y))
            }
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.fillMaxHeight(.28f))
            LogoBadge(132, Terra, .6f + .4f * logoIn + (if (logoIn >= 1f) 0.02f * sin(t * 18f) else 0f))
            Spacer(Modifier.height(22.dp))
            T("تعليم الفارابي", 34.sp, FontWeight.ExtraBold, Color(0xFF3A2418), Modifier.alpha(tx).offset(y = ((1f - tx) * 24f).dp), TextAlign.Center)
            T("ثانوية الفارابي الأهلية للبنين", 15.sp, FontWeight.Bold, Color(0xFF7A4A33), Modifier.alpha(sub), TextAlign.Center)
            T("تربية هادفة وتعليم متميز", 13.sp, FontWeight.SemiBold, Terra, Modifier.alpha(sub), TextAlign.Center)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 54.dp)) {
                for (i in 0 until 3) Box(Modifier.size(9.dp).clip(CircleShape).background(Terra.copy(alpha = if (dots <= 0f) 0f else (.35f + .65f * (0.5f + 0.5f * sin(t * 24f - i * 1.2f))))))
            }
        }
    }
}

/* ============ 2) ليل ونجوم: داكن فخم + نجوم تلمع ============ */
@Composable
private fun IntroStars(t: Float) {
    val logoIn = ease(seg(t, .08f, .38f)); val tx = ease(seg(t, .42f, .65f)); val sub = ease(seg(t, .55f, .78f))
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1030), Color(0xFF2A1B52), Color(0xFF6B2E5E)))), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 70) {
                val x = ((i * 71) % 100) / 100f * size.width; val y = ((i * 37 + 13) % 100) / 100f * size.height * .85f
                val tw = .35f + .65f * (0.5f + 0.5f * sin(t * 14f + i * 1.7f))
                drawCircle(Color.White.copy(alpha = tw * (.4f + .6f * seg(t, 0f, .25f))), radius = 1.5f + (i % 3) * 1.1f, center = Offset(x, y))
            }
            // نجمة شهابية
            val sh = seg(t, .55f, .85f)
            if (sh > 0f && sh < 1f) {
                val x0 = size.width * 1.0f - sh * size.width * .8f; val y0 = size.height * .10f + sh * size.height * .22f
                drawLine(Brush.linearGradient(listOf(Color.White, Color.Transparent), Offset(x0, y0), Offset(x0 + 160f, y0 - 60f)), Offset(x0, y0), Offset(x0 + 160f, y0 - 60f), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            val c = Offset(size.width / 2, size.height * .28f + 64.dp.toPx())
            for (k in 0 until 4) drawCircle(Gold.copy(alpha = (.20f - k * .045f) * logoIn), radius = 90f + k * 46f + 8f * sin(t * 12f), center = c)
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.fillMaxHeight(.28f))
            LogoBadge(128, Gold, .5f + .5f * logoIn)
            Spacer(Modifier.height(24.dp))
            T("تعليم الفارابي", 34.sp, FontWeight.ExtraBold, Gold, Modifier.alpha(tx).offset(y = ((1f - tx) * 20f).dp), TextAlign.Center)
            T("ثانوية الفارابي الأهلية للبنين", 15.sp, FontWeight.Bold, Color(0xFFE8DDF5), Modifier.alpha(sub), TextAlign.Center)
            T("✦  العلم نور  ✦", 14.sp, FontWeight.SemiBold, Color(0xFFB9A7E0), Modifier.alpha(sub).padding(top = 6.dp), TextAlign.Center)
            Spacer(Modifier.weight(1f))
            Box(Modifier.padding(bottom = 56.dp).width(120.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .15f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(seg(t, .3f, 1f)).clip(CircleShape).background(Brush.horizontalGradient(listOf(Gold, Color(0xFFFF8E6E)))))
            }
        }
    }
}

/* ============ 3) أمواج: برتقالي متدرج + أمواج تصعد + حلقة تقدّم ============ */
@Composable
private fun IntroWaves(t: Float) {
    val logoIn = ease(seg(t, .1f, .4f)); val tx = ease(seg(t, .45f, .68f)); val sub = ease(seg(t, .58f, .8f)); val rise = ease(seg(t, 0f, .7f))
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE8794A), Color(0xFFC4452F), Color(0xFF7E1F2E)))), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            fun wave(base: Float, amp: Float, ph: Float, col: Color) {
                val p = Path(); val top = size.height * (1.05f - base * rise)
                p.moveTo(0f, size.height); p.lineTo(0f, top)
                var x = 0f
                while (x <= size.width + 8f) { p.lineTo(x, top + sin(x / size.width * 2f * PI.toFloat() * 1.6f + ph + t * 16f) * amp); x += 8f }
                p.lineTo(size.width, size.height); p.close(); drawPath(p, col)
            }
            wave(.38f, 26f, 0f, Color.White.copy(alpha = .10f)); wave(.30f, 34f, 1.5f, Color.White.copy(alpha = .14f)); wave(.22f, 22f, 3f, Color(0xFFFFE2C8).copy(alpha = .22f))
            for (i in 0 until 14) {
                val sx = ((i * 83) % 100) / 100f; val y = size.height * (1f - ((t * (.2f + (i % 4) * .05f) + ((i * 29) % 100) / 100f) % 1f))
                drawCircle(Color.White.copy(alpha = .35f), radius = 4f + (i % 3) * 3f, center = Offset(size.width * sx + sin(t * 9f + i) * 10f, y), style = Stroke(2f))
            }
            val c = Offset(size.width / 2, size.height * .28f + 76.dp.toPx()); val rr = 90.dp.toPx()
            drawArc(Color.White.copy(alpha = .9f), -90f, 360f * seg(t, .1f, .95f), false, Offset(c.x - rr, c.y - rr), androidx.compose.ui.geometry.Size(rr * 2, rr * 2), style = Stroke(6f, cap = StrokeCap.Round))
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.fillMaxHeight(.28f))
            LogoBadge(176 - 24, Color.Black, .6f + .4f * logoIn)
            Spacer(Modifier.height(36.dp))
            T("تعليم الفارابي", 34.sp, FontWeight.ExtraBold, Color.White, Modifier.alpha(tx).offset(y = ((1f - tx) * 24f).dp), TextAlign.Center)
            T("ثانوية الفارابي الأهلية للبنين", 15.sp, FontWeight.Bold, Color(0xFFFFE9D6), Modifier.alpha(sub), TextAlign.Center)
            Spacer(Modifier.weight(1f))
        }
    }
}

/** الدخولية الفعلية: تظهر مرة وحدة عند فتح التطبيق ثم تختفي */
@Composable
fun IntroSplash(style: Int = INTRO_STYLE, onDone: () -> Unit) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        if (!Anim.on) { onDone(); return@LaunchedEffect }
        val total = 3300L; val t0 = System.nanoTime()
        while (true) { val e = (System.nanoTime() - t0) / 1_000_000L; t = (e.toFloat() / total).coerceAtMost(1f); if (e >= total) break; delay(16) }
        delay(150); onDone()
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) { IntroFrame(style, t) }
}

/* ============ خلفية تسجيل الدخول المتحركة ============ */
@Composable
fun AnimBg(content: @Composable BoxScope.() -> Unit) {
    val p = P
    val ph = if (Anim.on) rememberInfiniteTransition(label = "bg").animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "ph").value else .25f
    Box(Modifier.fillMaxSize().background(if (p.dark) Brush.verticalGradient(listOf(p.w1, p.w1)) else Brush.verticalGradient(listOf(Color(0xFFFFF4E4), Color(0xFFF7C9A6), Color(0xFFEE9A6E))))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val a = ph * 2f * PI.toFloat()
            if (!p.dark) { val c0 = Offset(w / 2f, h * .16f)
                for (i in 0 until 16) { val an = (i * 22.5f + ph * 360f / 4f) * PI.toFloat() / 180f
                    val pa = Path().apply { moveTo(c0.x, c0.y); lineTo(c0.x + cos(an - .05f) * h, c0.y + sin(an - .05f) * h); lineTo(c0.x + cos(an + .05f) * h, c0.y + sin(an + .05f) * h); close() }
                    drawPath(pa, Color.White.copy(alpha = .10f)) } }
            fun orb(cx: Float, cy: Float, r: Float, col: Color) = drawCircle(Brush.radialGradient(listOf(col, Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
            orb(w * (.85f + .10f * sin(a)), h * (.08f + .05f * cos(a)), w * .85f, p.w3.copy(alpha = .95f))
            orb(w * (.05f + .12f * cos(a + 1f)), h * (.38f + .06f * sin(a + 1f)), w * .75f, p.w4.copy(alpha = .9f))
            orb(w * (.80f + .12f * sin(a + 2f)), h * (.92f + .04f * cos(a + 2f)), w * .95f, p.w2.copy(alpha = .9f))
            orb(w * (.25f + .22f * sin(a + 3.5f)), h * (.62f + .08f * cos(a + 3.5f)), w * .7f, Terra.copy(alpha = .30f))
            orb(w * (.90f + .08f * cos(a + .5f)), h * (.45f + .07f * sin(a + .5f)), w * .6f, Sky.copy(alpha = .22f))
            orb(w * (.15f + .10f * sin(a + 4.2f)), h * (.10f + .05f * cos(a + 4.2f)), w * .55f, Gold.copy(alpha = .38f))
            orb(w * (.55f + .15f * cos(a + 2.4f)), h * (.82f + .05f * sin(a + 2.4f)), w * .6f, Color(0xFF9B6BE0).copy(alpha = .16f))
            // حلقات خفيفة وجزيئات
            for (i in 0 until 5) drawCircle(Terra.copy(alpha = .14f), radius = w * (.28f + i * .16f) + 10f * sin(a + i), center = Offset(w * .5f, h * .17f), style = Stroke(1.6f))
            for (i in 0 until 22) {
                val sx = ((i * 89) % 100) / 100f; val sp = 1 + (i % 3)
                val y = h * (1f - ((ph * sp + ((i * 41) % 100) / 100f) % 1f))
                drawCircle((if (i % 2 == 0) Terra else Gold).copy(alpha = .45f), radius = 3f + (i % 4) * 2.6f, center = Offset(w * sx + sin(a * sp + i) * 16f, y))
            }
        }
        content()
    }
}
