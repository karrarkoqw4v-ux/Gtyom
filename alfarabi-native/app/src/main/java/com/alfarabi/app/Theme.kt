package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.collectIsPressedAsState

/** ألوان التصميم الجديد (كريمي/تراكوتا) — نفس قيم الواجهة الحالية، فاتح وداكن */
class Pal(
    val w1: Color, val w2: Color, val w3: Color, val w4: Color,
    val gl: Color, val gl2: Color, val glb: Color, val tx: Color, val tx2: Color, val tx3: Color,
    val sep: Color, val acc: Color, val acc1: Color, val acc2: Color, val field: Color, val bar: Color, val dark: Boolean
) {
    val accB get() = Brush.linearGradient(listOf(acc1, acc2))
}

val LightPal = Pal(
    Color(0xFFF5EFE4), Color(0xFFF0C4A8), Color(0xFFF8DCC4), Color(0xFFE9D6B8),
    Color(0x8CFFFCF7), Color(0xB8FFFCF7), Color(0xD9FFFFFF), Color(0xFF2B2420), Color(0xAD2B2420), Color(0x732B2420),
    Color(0x1A2B2420), Color(0xFFC9633F), Color(0xFFE07F58), Color(0xFFC4573A), Color(0xC7FFFCF7), Color(0xB3FFFCF7), false
)
val DarkPal = Pal(
    Color(0xFF1D1A17), Color(0xFF7A3A22), Color(0xFF4A2C1D), Color(0xFF3B3226),
    Color(0x17FFF5EB), Color(0x26FFF5EB), Color(0x33FFEBDC), Color(0xFFF6EFE6), Color(0xB8F6EFE6), Color(0x73F6EFE6),
    Color(0x24FFF0E1), Color(0xFFEE8F68), Color(0xFFE8845C), Color(0xFFC4573A), Color(0x1AFFF5EB), Color(0x24FFF5EB), true
)

val LocalPal = staticCompositionLocalOf { LightPal }
val P: Pal @Composable get() = LocalPal.current

val Cairo = FontFamily(
    Font(R.font.cairo_400, FontWeight.Normal), Font(R.font.cairo_600, FontWeight.SemiBold),
    Font(R.font.cairo_700, FontWeight.Bold), Font(R.font.cairo_800, FontWeight.ExtraBold)
)

@Composable
fun T(text: String, size: TextUnit = 15.sp, w: FontWeight = FontWeight.SemiBold, color: Color = P.tx, modifier: Modifier = Modifier,
      align: TextAlign? = null, lines: Int = Int.MAX_VALUE, lh: TextUnit = TextUnit.Unspecified) {
    Text(text, modifier, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis, textAlign = align,
        style = TextStyle(fontFamily = Cairo, fontWeight = w, fontSize = size, lineHeight = if (lh == TextUnit.Unspecified) size * 1.55f else lh))
}

/** خلفية دافئة بطبقات إضاءة ناعمة */
@Composable
fun WarmBg(content: @Composable BoxScope.() -> Unit) {
    val p = P
    Box(Modifier.fillMaxSize().background(p.w1).drawBehind {
        drawRect(Brush.radialGradient(listOf(p.w3, Color.Transparent), Offset(size.width * .9f, 0f), size.width * 1.1f))
        drawRect(Brush.radialGradient(listOf(p.w4, Color.Transparent), Offset(0f, size.height * .3f), size.width * .9f))
        drawRect(Brush.radialGradient(listOf(p.w2.copy(alpha = .85f), Color.Transparent), Offset(size.width * .8f, size.height), size.width * 1.0f))
    }, content = content)
}

/** بطاقة زجاجية */
@Composable
fun Glass(modifier: Modifier = Modifier, radius: Dp = 26.dp, pad: Dp = 16.dp, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = P; val sh = RoundedCornerShape(radius)
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState()
    var m = modifier.scale(if (pressed) .97f else 1f).shadow(if (p.dark) 0.dp else 10.dp, sh, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
        .clip(sh).background(p.gl2).border(1.dp, p.glb, sh)
    if (onClick != null) m = m.clickable(src, null) { onClick() }
    Column(m.padding(pad), content = content)
}

/** أيقونة داخل مربع ملوّن متدرّج */
@Composable
fun Badge(icon: ImageVector, c1: Color, c2: Color, size: Dp = 46.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * .32f)).background(Brush.linearGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * .5f))
    }
}

val Tints = listOf(
    Color(0xFFE07F58) to Color(0xFFC4573A), Color(0xFF5B8DEF) to Color(0xFF3F5FC4), Color(0xFF4FB286) to Color(0xFF2E8B63),
    Color(0xFFB07CE8) to Color(0xFF7D4FC4), Color(0xFFF2B544) to Color(0xFFD9822B), Color(0xFF4CB8C4) to Color(0xFF2B8C9A),
    Color(0xFFE86A8A) to Color(0xFFC4456A), Color(0xFF8A9BB0) to Color(0xFF5E6E82)
)

/** زر أساسي بلون التراكوتا */
@Composable
fun PrimaryBtn(text: String, modifier: Modifier = Modifier, busy: Boolean = false, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(22.dp)
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState()
    Box(modifier.fillMaxWidth().heightIn(min = 56.dp).scale(if (pressed) .97f else 1f).shadow(12.dp, sh, spotColor = Color(0x55C4573A)).clip(sh).background(p.accB)
        .clickable(src, null, enabled = !busy) { onClick() }, contentAlignment = Alignment.Center) {
        T(if (busy) "جاري التحقق..." else text, 17.sp, FontWeight.Bold, Color.White, Modifier.padding(vertical = 10.dp), TextAlign.Center)
    }
}

/** زر رجوع دائري زجاجي (السهم يشير لليمين بالواجهة العربية) */
@Composable
fun BackCircle(onClick: () -> Unit) {
    val p = P
    Box(Modifier.size(44.dp).clip(CircleShape).background(p.gl2).border(1.dp, p.glb, CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(Ic.back, "رجوع", tint = p.tx, modifier = Modifier.size(22.dp))
    }
}

/** ترويسة الصفحة: زر رجوع + عنوان كبير */
@Composable
fun PageHead(title: String, sub: String = "", onBack: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp)) {
        if (onBack != null) { BackCircle(onBack); Spacer(Modifier.height(14.dp)) }
        T(title, 30.sp, FontWeight.ExtraBold, lh = 40.sp)
        if (sub.isNotEmpty()) T(sub, 15.sp, FontWeight.SemiBold, P.tx2)
    }
}

@Composable
fun Empty(text: String) {
    Glass(Modifier.fillMaxWidth()) { T(text, 15.sp, FontWeight.SemiBold, P.tx2, Modifier.fillMaxWidth(), TextAlign.Center) }
}

@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    Box(Modifier.clip(sh).then(if (on) Modifier.background(p.accB) else Modifier.background(p.gl2).border(1.dp, p.glb, sh)).clickable { onClick() }
        .padding(horizontal = 16.dp, vertical = 8.dp)) {
        T(text, 14.sp, FontWeight.Bold, if (on) Color.White else p.tx)
    }
}
