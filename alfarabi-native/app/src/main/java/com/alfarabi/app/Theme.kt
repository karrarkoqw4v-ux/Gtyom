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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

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
val DarkPal = Pal(   // داكن بأسلوب Claude Duet: خلفية مسطحة، أسطح رمادية دافئة، لون طيني
    Color(0xFF1F1E1D), Color(0xFF1F1E1D), Color(0xFF1F1E1D), Color(0xFF1F1E1D),
    Color(0xFF262624), Color(0xFF2B2A28), Color(0xFF3A3936), Color(0xFFF5F4EE), Color(0xFFA6A39A), Color(0xFF85827A),
    Color(0x1FFFFFFF), Color(0xFFE08A68), Color(0xFFE08A68), Color(0xFFD97757), Color(0xFF30302E), Color(0xFF262624), true
)

val LocalPal = staticCompositionLocalOf { LightPal }
val P: Pal @Composable get() = LocalPal.current

val Cairo = FontFamily(
    Font(R.font.cairo_400, FontWeight.Normal), Font(R.font.cairo_600, FontWeight.SemiBold),
    Font(R.font.cairo_700, FontWeight.Bold), Font(R.font.cairo_800, FontWeight.ExtraBold)
)

@Composable
fun T(text: String, size: TextUnit = 15.sp, w: FontWeight = FontWeight.SemiBold, color: Color = P.tx, modifier: Modifier = Modifier,
      align: TextAlign? = null, lines: Int = Int.MAX_VALUE, lh: TextUnit = TextUnit.Unspecified, big: Boolean = false) {
    val only = big && Emoji.only(text)
    val sz = if (only) size * (if (Emoji.count(text) <= 3) 2.6f else 1.8f) else size
    val st = TextStyle(fontFamily = Cairo, fontWeight = w, fontSize = sz, lineHeight = if (only) sz * 1.25f else if (lh == TextUnit.Unspecified) size * 1.6f else lh,
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None),
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(emojiSupportMatch = androidx.compose.ui.text.EmojiSupportMatch.None))
    if (only || !Emoji.has(text)) Text(text, modifier, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis, textAlign = align, style = st)
    else Text(Emoji.styled(text, size * 1.2f), modifier, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis, textAlign = align, style = st)
}

/** الإيموجي: نفس إيموجيات النظام الأصلية، بس أكبر وبالوسط مع الكتابة؛ والرسالة اللي كلها إيموجي تطلع كبيرة */
object Emoji {
    private fun isEm(cp: Int) = cp >= 0x1F000 || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF || cp in 0x2300..0x23FF || cp == 0x200D || cp == 0xFE0F || cp == 0x20E3 || cp in 0xE0020..0xE007F || cp == 0x2122 || cp == 0x00A9 || cp == 0x00AE || cp in 0x2190..0x21FF || cp in 0x3030..0x303D
    fun has(s: String): Boolean { var i = 0; while (i < s.length) { val cp = s.codePointAt(i); if (cp >= 0x1F000 || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF) return true; i += Character.charCount(cp) }; return false }
    fun only(s: String): Boolean {
        val t = s.trim(); if (t.isEmpty() || t.length > 40 || !has(t)) return false
        var i = 0; while (i < t.length) { val cp = t.codePointAt(i); if (!isEm(cp) && !Character.isWhitespace(cp)) return false; i += Character.charCount(cp) }; return true
    }
    fun count(s: String): Int { var n = 0; var i = 0; var prevJ = false; while (i < s.length) { val cp = s.codePointAt(i); if ((cp >= 0x1F000 && cp !in 0x1F3FB..0x1F3FF || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF) && !prevJ) n++; prevJ = cp == 0x200D; i += Character.charCount(cp) }; return n }
    fun styled(s: String, big: TextUnit): androidx.compose.ui.text.AnnotatedString = androidx.compose.ui.text.buildAnnotatedString {
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i); val n = Character.charCount(cp)
            if (isEm(cp) && (cp >= 0x1F000 || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF || cp == 0x200D || cp == 0xFE0F || cp == 0x20E3)) {
                var j = i + n
                while (j < s.length) { val c2 = s.codePointAt(j); if (isEm(c2) && c2 !in 0x2190..0x21FF) j += Character.charCount(c2) else break }
                pushStyle(androidx.compose.ui.text.SpanStyle(fontSize = big)); append(s.substring(i, j)); pop(); i = j
            } else { append(s.substring(i, i + n)); i += n }
        }
    }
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

/** ضغطة بأسلوب Claude: بدون تموّج، يغمق ناعم لحظة اللمس ويرجع بهدوء + اهتزاز خفيف */
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val k by animateFloatAsState(if (pressed && enabled) 1f else 0f, if (pressed) tween(60) else tween(240), label = "tap")
    val hap = LocalHapticFeedback.current
    LaunchedEffect(pressed) { if (pressed && enabled) hap.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    val dark = P.dark
    this.drawWithContent {
        drawContent()
        if (k > 0f) drawRect(if (dark) Color.White.copy(alpha = .09f * k) else Color(0xFF2B2420).copy(alpha = .07f * k))
    }.clickable(src, null, enabled) { onClick() }
}

/** تصغير ناعم بنابض (spring) للزر المضغوط، مثل أزرار Claude */
@Composable
fun pressScale(pressed: Boolean, to: Float = .96f): Float =
    animateFloatAsState(if (pressed) to else 1f, spring(dampingRatio = .55f, stiffness = if (pressed) Spring.StiffnessHigh else Spring.StiffnessMediumLow), label = "press").value

/** بطاقة زجاجية */
@Composable
fun Glass(modifier: Modifier = Modifier, radius: Dp = 22.dp, pad: Dp = 16.dp, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = P; val sh = RoundedCornerShape(radius)
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState()
    val sc = pressScale(pressed && onClick != null, .975f)
    var m = modifier.graphicsLayer { scaleX = sc; scaleY = sc }.shadow(if (p.dark) 0.dp else if (pressed) 4.dp else 10.dp, sh, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
        .clip(sh).background(p.gl2).border(1.dp, p.glb, sh)
    if (onClick != null) {
        val hap = LocalHapticFeedback.current
        LaunchedEffect(pressed) { if (pressed) hap.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        m = m.drawWithContent { drawContent(); if (pressed) drawRect(if (p.dark) Color(0x12FFFFFF) else Color(0x0D2B2420)) }.clickable(src, null) { onClick() }
    }
    Column(m.padding(pad), content = content)
}

/** لون المربع حسب نوع الأيقونة (نفس الأيقونة دائماً بنفس اللون)، وإذا ما معروفة يُستعمل اللون الممرَّر */
private fun iconTint(i: ImageVector): Pair<Color, Color>? = when (i) {
    Ic.home, Ic.school -> Tints[0]
    Ic.cal, Ic.upd, Ic.info -> Tints[1]
    Ic.chat, Ic.users, Ic.send, Ic.phone, Ic.check -> Tints[2]
    Ic.grid, Ic.cap, Ic.badge, Ic.poll, Ic.key -> Tints[3]
    Ic.star, Ic.mega, Ic.bell, Ic.clip -> Tints[4]
    Ic.book, Ic.file, Ic.teacher, Ic.id, Ic.link -> Tints[5]
    Ic.absent, Ic.shield, Ic.lock, Ic.trash, Ic.out -> Tints[6]
    Ic.gear, Ic.user, Ic.channel, Ic.video, Ic.image -> Tints[7]
    else -> null
}

/** أيقونة داخل دائرة بلون التطبيق الخفيف (أسلوب Claude Duet) */
@Composable
fun Badge(icon: ImageVector, c1: Color, c2: Color, size: Dp = 46.dp) {
    val p = P
    Box(Modifier.size(size).clip(CircleShape).background(p.acc.copy(alpha = if (p.dark) .16f else .13f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = p.acc, modifier = Modifier.size(size * .54f))
    }
}

/** لون الكتابة فوق لون التطبيق */
val Pal.onAcc: Color get() = if (dark) Color(0xFF1F1E1D) else Color.White

val Tints = listOf(
    Color(0xFFF2672F) to Color(0xFFD4450F), Color(0xFF3B82F6) to Color(0xFF1D4ED8), Color(0xFF16B364) to Color(0xFF0B8A47),
    Color(0xFF9B5CF6) to Color(0xFF6D28D9), Color(0xFFF5A300) to Color(0xFFD97706), Color(0xFF06B6D4) to Color(0xFF0E7490),
    Color(0xFFEC4899) to Color(0xFFBE185D), Color(0xFF64748B) to Color(0xFF334155)
)

/** زر أساسي بلون التراكوتا */
@Composable
fun PrimaryBtn(text: String, modifier: Modifier = Modifier, busy: Boolean = false, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState()
    val sc = pressScale(pressed && !busy)
    val hap = LocalHapticFeedback.current
    LaunchedEffect(pressed) { if (pressed && !busy) hap.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    Box(modifier.fillMaxWidth().heightIn(min = 56.dp).graphicsLayer { scaleX = sc; scaleY = sc; alpha = if (busy) .7f else 1f }
        .clip(sh).background(p.acc)
        .drawWithContent { drawContent(); if (pressed) drawRect(Color(0x1A000000)) }
        .clickable(src, null, enabled = !busy) { onClick() }, contentAlignment = Alignment.Center) {
        T(if (busy) "جاري التحقق..." else text, 16.5.sp, FontWeight.ExtraBold, p.onAcc, Modifier.padding(vertical = 10.dp), TextAlign.Center)
    }
}

/** زر رجوع دائري زجاجي (السهم يشير لليمين بالواجهة العربية) */
@Composable
fun BackCircle(onClick: () -> Unit) {
    val p = P
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState(); val sc = pressScale(pressed, .9f)
    Box(Modifier.size(48.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(CircleShape).background(p.gl2).border(1.dp, p.glb, CircleShape)
        .drawWithContent { drawContent(); if (pressed) drawRect(if (p.dark) Color(0x17FFFFFF) else Color(0x122B2420)) }
        .clickable(src, null) { onClick() }, contentAlignment = Alignment.Center) {
        Icon(Ic.back, "رجوع", tint = p.tx, modifier = Modifier.size(22.dp))
    }
}

/** ترويسة الصفحة: زر الرجوع والعنوان بنفس السطر، وتحتها سطر صغير */
@Composable
fun PageHead(title: String, sub: String = "", onBack: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) { BackCircle(onBack); Spacer(Modifier.width(12.dp)) }
            T(title, 25.sp, FontWeight.ExtraBold, lh = 34.sp, modifier = Modifier.weight(1f))
        }
        if (sub.isNotEmpty()) { Spacer(Modifier.height(4.dp)); T(sub, 14.sp, FontWeight.SemiBold, P.tx2) }
    }
}

/** عنوان قسم صغير فوق مجموعة أزرار */
@Composable
fun SecLabel(text: String) { T(text, 14.sp, FontWeight.ExtraBold, P.tx2, Modifier.padding(top = 6.dp, start = 4.dp)) }

@Composable
fun Empty(text: String) {
    Glass(Modifier.fillMaxWidth()) { T(text, 15.sp, FontWeight.SemiBold, P.tx2, Modifier.fillMaxWidth(), TextAlign.Center) }
}

/** فشل التحميل (ماكو إنترنت): رسالة واضحة وزر إعادة المحاولة بدل "جاري التحميل" للأبد */
@Composable
fun LoadFail(retry: () -> Unit) {
    Glass(Modifier.fillMaxWidth()) {
        T("تعذّر التحميل، تأكد من الإنترنت", 15.sp, FontWeight.Bold, P.tx2, Modifier.fillMaxWidth(), TextAlign.Center)
        T("إعادة المحاولة", 15.sp, FontWeight.ExtraBold, P.acc, Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).tap { retry() }.padding(8.dp), TextAlign.Center)
    }
}

@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState(); val sc = pressScale(pressed, .94f)
    Box(Modifier.graphicsLayer { scaleX = sc; scaleY = sc }.heightIn(min = 40.dp).clip(sh).then(if (on) Modifier.background(p.acc) else Modifier.background(p.gl).border(1.dp, p.glb, sh))
        .drawWithContent { drawContent(); if (pressed) drawRect(if (p.dark) Color(0x17FFFFFF) else Color(0x122B2420)) }
        .clickable(src, null) { onClick() }
        .padding(horizontal = 18.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        T(text, 14.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) p.onAcc else p.tx, lines = 1)
    }
}

/** إيموجي النظام بحجم ثابت وبالوسط تماماً (بدون مسافات أسطر تخرّب المحاذاة) */
@Composable
fun EmojiGlyph(e: String, size: TextUnit) {
    Text(e, style = TextStyle(fontSize = size, lineHeight = size * 1.15f, textAlign = TextAlign.Center,
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(emojiSupportMatch = androidx.compose.ui.text.EmojiSupportMatch.None)))
}

/** عدد مع التمييز الصحيح: من 3 إلى 10 جمع، والباقي مفرد (1 عضو، 5 أعضاء، 20 عضو) */
fun cnt(n: Int, one: String, many: String) = if (n in 3..10) "$n $many" else "$n $one"
