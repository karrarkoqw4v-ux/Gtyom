package com.alfarabi.app

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ===== قطع واجهة Duet المشتركة بين الشاشات ===== */

/** آخر رسالة شافها المستخدم بكل محادثة (محفوظة بالجهاز فقط) حتى نحسب الرسائل الجديدة */
object ChatSeen {
    private fun k(key: String) = "seen_$key"
    fun get(c: Context, key: String): Long = Store.prefs(c).getLong(k(key), 0L)
    fun has(c: Context, key: String): Boolean = Store.prefs(c).contains(k(key))
    fun mark(c: Context, key: String, ts: Long) {
        val p = Store.prefs(c); if (ts > p.getLong(k(key), 0L)) p.edit().putLong(k(key), ts).apply()
    }
    /** عدد الرسائل الجديدة من غيري بعد آخر مرة شفت المحادثة. أول مرة: نعتبر الموجود مقروء ونبدأ العد من الآن */
    fun unread(c: Context, key: String, msgs: List<Msg>, me: String): Int {
        val last = msgs.maxOfOrNull { it.ts } ?: return 0
        if (!has(c, key)) { mark(c, key, last); return 0 }
        val s = get(c, key)
        return msgs.count { it.ts > s && it.uid != me && !it.deleted }
    }
}

/** ألوان الصور الحرفية الهادئة (حرف غامق فوق لون فاتح) */
val Pastels = listOf(Color(0xFFE08A68), Color(0xFFC9A8E8), Color(0xFF8FB4E8), Color(0xFFF2C66D), Color(0xFFA8D69A), Color(0xFF86D0D4))
fun pastelOf(name: String): Color = Pastels[((name.trim().firstOrNull()?.code ?: 0) + name.length) % Pastels.size]

/** الوقت المختصر لقائمة المحادثات: الساعة اليوم، «أمس»، اسم اليوم بالأسبوع، أو التاريخ */
fun shortWhen(ts: Long): String {
    if (ts <= 0) return ""
    val now = System.currentTimeMillis()
    val d = dayKey(now) - dayKey(ts)
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = ts }
    return when {
        d == 0L -> fmtTime(ts)
        d == 1L -> "أمس"
        d in 2..6 -> listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1]
        else -> "${cal.get(java.util.Calendar.DAY_OF_MONTH)}/${cal.get(java.util.Calendar.MONTH) + 1}"
    }
}

/** صورة دائرية مع علامة صغيرة تبين نوع المحادثة (كروب، خاص، قناة) */
@Composable
fun KindAvatar(img: String, name: String, kind: ImageVector?, size: Dp = 56.dp, logo: Boolean = false) {
    val p = P
    Box(Modifier.size(size)) {
        Avatar(img, name, size, logo = logo)
        if (kind != null) Box(Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp).size(22.dp).clip(CircleShape).background(p.w1).padding(2.dp).clip(CircleShape).background(p.gl2), contentAlignment = Alignment.Center) {
            Icon(kind, null, tint = p.tx, modifier = Modifier.size(12.dp))
        }
    }
}

/** شارة عدد الرسائل الجديدة */
@Composable
fun CountPill(n: Int) {
    val p = P
    Box(Modifier.heightIn(min = 22.dp).widthIn(min = 26.dp).clip(RoundedCornerShape(50)).background(p.acc).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
        T(if (n > 99) "99+" else "$n", 12.sp, FontWeight.ExtraBold, p.onAcc, lh = 16.sp)
    }
}

/** صف محادثة مسطح: صورة، الاسم وآخر رسالة، والوقت وعدد الجديدة */
@Composable
fun ChatListRow(title: String, sub: String, time: String, unread: Int, avatar: @Composable () -> Unit, divider: Boolean = true, onClick: () -> Unit) {
    val p = P
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).tap { onClick() }.padding(horizontal = 4.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            avatar(); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T(title, 17.sp, FontWeight.ExtraBold, lines = 1)
                if (sub.isNotEmpty()) T(sub, 14.sp, FontWeight.SemiBold, p.tx2, lines = 1)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (time.isNotEmpty()) T(time, 12.5.sp, FontWeight.Bold, if (unread > 0) p.acc else p.tx3, lines = 1)
                if (unread > 0) CountPill(unread)
            }
        }
        if (divider) Box(Modifier.fillMaxWidth().padding(start = 74.dp).height(1.dp).background(p.sep))
    }
}

/** مفتاح تبويب مقسّم (كبسولة وبداخلها الخيارات) */
@Composable
fun SegTabs(items: List<String>, sel: Int, onSel: (Int) -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    Row(Modifier.fillMaxWidth().clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(4.dp)) {
        items.forEachIndexed { i, t ->
            val on = i == sel
            Box(Modifier.weight(1f).heightIn(min = 44.dp).clip(sh).background(if (on) p.field else Color.Transparent).tap { onSel(i) }, contentAlignment = Alignment.Center) {
                T(t, 15.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) p.tx else p.tx2, lines = 1)
            }
        }
    }
}

/** حقل بحث دائري */
@Composable
fun SearchBar(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val p = P; val sh = RoundedCornerShape(50)
    Row(modifier.fillMaxWidth().heightIn(min = 54.dp).clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.search, null, tint = p.tx2, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).padding(vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) T(hint, 15.sp, FontWeight.SemiBold, p.tx3, lines = 1)
            BasicTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = true, cursorBrush = SolidColor(p.acc),
                textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
        }
        if (value.isNotEmpty()) Box(Modifier.size(34.dp).clip(CircleShape).tap { onChange("") }, contentAlignment = Alignment.Center) { Icon(Ic.x, "مسح", tint = p.tx2, modifier = Modifier.size(18.dp)) }
    }
}

/** زر دائري صغير بأيقونة (بحث، معلومات، اتصال) */
@Composable
fun CircleBtn(icon: ImageVector, desc: String, tinted: Boolean = false, size: Dp = 48.dp, onClick: () -> Unit) {
    val p = P
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState(); val sc = pressScale(pressed, .9f)
    Box(Modifier.size(size).graphicsLayer { scaleX = sc; scaleY = sc }.clip(CircleShape).background(if (tinted) p.acc.copy(alpha = .16f) else p.gl2).border(1.dp, if (tinted) Color.Transparent else p.glb, CircleShape)
        .drawWithContent { drawContent(); if (pressed) drawRect(if (p.dark) Color(0x17FFFFFF) else Color(0x122B2420)) }
        .clickable(src, null) { onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = if (tinted) p.acc else p.tx, modifier = Modifier.size(size * .45f))
    }
}

/** زر عائم كبسولي بلون التطبيق (مثل «رسالة جديدة») */
@Composable
fun FabPill(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState(); val sc = pressScale(pressed, .94f)
    Row(modifier.graphicsLayer { scaleX = sc; scaleY = sc }.heightIn(min = 58.dp).clip(sh).background(p.acc)
        .drawWithContent { drawContent(); if (pressed) drawRect(Color(0x1A000000)) }
        .clickable(src, null) { onClick() }.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = p.onAcc, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
        T(text, 16.sp, FontWeight.ExtraBold, p.onAcc, lines = 1)
    }
}

/** ترويسة شاشة كبيرة: العنوان، وزر دائري اختياري بالجهة الثانية */
@Composable
fun BigHead(title: String, sub: String = "", back: (() -> Unit)? = null, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (back != null) { BackCircle(back); Spacer(Modifier.width(12.dp)) }
            T(title, 28.sp, FontWeight.ExtraBold, lh = 38.sp, modifier = Modifier.weight(1f), lines = 1)
            if (action != null) action()
        }
        if (sub.isNotEmpty()) { Spacer(Modifier.height(4.dp)); T(sub, 14.sp, FontWeight.SemiBold, P.tx2) }
    }
}

/** دائرة نسبة (للدرجات) مع النص بالوسط */
@Composable
fun Ring(frac: Float, label: String, size: Dp = 64.dp, stroke: Dp = 6.dp, color: Color = P.acc) {
    val p = P
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx(); val r = Size(this.size.width - w, this.size.height - w); val o = Offset(w / 2, w / 2)
            drawArc(p.glb, 0f, 360f, false, o, r, style = Stroke(w))
            drawArc(color, -90f, 360f * frac.coerceIn(0f, 1f), false, o, r, style = Stroke(w, cap = StrokeCap.Round))
        }
        T(label, (size.value * .26f).sp, FontWeight.ExtraBold, p.tx, lh = (size.value * .32f).sp, align = TextAlign.Center)
    }
}

/** بطاقة رقم كبير (المعدل، الأيام، العدد) */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    val p = P; val sh = RoundedCornerShape(22.dp)
    Column(modifier.clip(sh).background(if (accent) p.acc.copy(alpha = .14f) else p.gl2).border(1.dp, if (accent) p.acc.copy(alpha = .35f) else p.glb, sh).padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        T(value, 28.sp, FontWeight.ExtraBold, if (accent) p.acc else p.tx, lh = 36.sp, lines = 1)
        T(label, 13.sp, FontWeight.SemiBold, p.tx2, lines = 1, align = TextAlign.Center)
    }
}

/** زر مربع كبير بأيقونة فوق الاسم (مراسلة، اتصال، مشاركة...) */
@Composable
fun TileBtn(text: String, icon: ImageVector, modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(22.dp)
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState(); val sc = pressScale(pressed, .95f)
    Column(modifier.graphicsLayer { scaleX = sc; scaleY = sc }.heightIn(min = 96.dp).clip(sh).background(if (primary) p.acc else p.gl2).border(1.dp, if (primary) Color.Transparent else p.glb, sh)
        .drawWithContent { drawContent(); if (pressed) drawRect(if (p.dark) Color(0x17FFFFFF) else Color(0x122B2420)) }
        .clickable(src, null) { onClick() }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = if (primary) p.onAcc else p.acc, modifier = Modifier.size(24.dp)); Spacer(Modifier.height(8.dp))
        T(text, 15.sp, FontWeight.ExtraBold, if (primary) p.onAcc else p.tx, lines = 1, align = TextAlign.Center)
    }
}

/** شريط صف مع عنوان ونص صغير داخل بطاقة (للتفاصيل) */
@Composable
fun InfoCard(label: String, content: @Composable ColumnScope.() -> Unit) {
    val p = P
    Glass(Modifier.fillMaxWidth()) {
        T(label, 13.5.sp, FontWeight.ExtraBold, p.acc)
        Spacer(Modifier.height(4.dp))
        content()
    }
}
