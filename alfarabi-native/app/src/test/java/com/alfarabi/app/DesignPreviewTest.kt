package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** معاينة تصميم (مو مطبّق بالتطبيق): قنوات ومدرسة بطابع قنوات واتساب، مكتوبة بـ Compose نفس التطبيق */
private val BG = Color(0xFF0B0F12); private val CARD = Color(0xFF1B2125); private val MUT = Color(0xFF8A969E); private val ACC = Color(0xFF00A884); private val TX = Color(0xFFE9EDEF)

@Composable private fun Av(t: String, s: Int, bg: Color = Color(0xFF2A3942)) { Box(Modifier.size(s.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { T(t, (s * .42f).sp, FontWeight.ExtraBold, ACC) } }
@Composable private fun Ico(i: ImageVector, s: Int = 22, c: Color = TX) { Icon(i, null, tint = c, modifier = Modifier.size(s.dp)) }
@Composable private fun Pill(content: @Composable RowScope.() -> Unit) { Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF161C20)).border(1.dp, Color(0xFF263036), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = content) }
@Composable private fun Reacts(n: String) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
    Pill { Ico(Ic.like, 18, Color(0xFF4DA3FF)); Ico(Ic.star, 18, Color(0xFFFF5A6E)); Ico(Ic.smile, 18, Color(0xFFFFC857)); T(n, 13.sp, FontWeight.Bold, MUT) }
    Pill { Ico(Ic.share, 18, MUT) } } }
@Composable private fun Pic(h: Int, a: Long, b: Long) { Box(Modifier.fillMaxWidth().height(h.dp).background(Brush.linearGradient(listOf(Color(a), Color(b))))) }
@Composable private fun Post(title: String, body: String, link: String, time: String, n: String, pic: Boolean = true) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CARD)) {
            if (pic) Pic(170, 0xFF3C6E9E, 0xFFB78A5E)
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(title, 17.sp, FontWeight.ExtraBold, TX)
                T(body, 14.sp, FontWeight.SemiBold, MUT)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF263036)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { T(link, 14.sp, FontWeight.Bold, TX, Modifier.weight(1f)); Ico(Ic.link, 18, MUT) }
            Box(Modifier.fillMaxWidth().background(Color(0xFF151A1E)).padding(horizontal = 14.dp, vertical = 6.dp)) { T(time, 12.sp, FontWeight.SemiBold, MUT) }
        }
        Spacer(Modifier.height(8.dp)); Reacts(n)
    }
}
@Composable private fun Top(title: String, sub: String, trailing: List<ImageVector>, avatar: Boolean = true) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF0F1418)).statusBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico(Ic.back, 24); Spacer(Modifier.width(10.dp)); if (avatar) { Av(title.take(1), 40); Spacer(Modifier.width(10.dp)) }
        Column(Modifier.weight(1f)) { Row(verticalAlignment = Alignment.CenterVertically) { T(title, 17.sp, FontWeight.ExtraBold, TX); Spacer(Modifier.width(5.dp)); VBadge(16.dp) }; T(sub, 12.5.sp, FontWeight.SemiBold, MUT) }
        trailing.forEach { Spacer(Modifier.width(14.dp)); Ico(it, 22) }
    }
}
@Composable private fun Act(t: String, i: ImageVector, on: Boolean = false) { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(92.dp)) {
    Box(Modifier.size(width = 82.dp, height = 52.dp).clip(RoundedCornerShape(26.dp)).background(if (on) ACC.copy(alpha = .22f) else Color(0xFF1F272C)), contentAlignment = Alignment.Center) { Ico(i, 24, if (on) ACC else TX) }
    Spacer(Modifier.height(6.dp)); T(t, 13.sp, FontWeight.Bold, TX) } }
@Composable private fun Sec(t: String, trailing: String = "", content: @Composable ColumnScope.() -> Unit) { Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(Color(0xFF0F1418)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (t.isNotEmpty()) Row { T(t, 15.sp, FontWeight.ExtraBold, MUT, Modifier.weight(1f)); if (trailing.isNotEmpty()) T(trailing, 14.sp, FontWeight.Bold, MUT) }; content() } }
@Composable private fun Info(name: String, kind: String, desc: String, acts: @Composable RowScope.() -> Unit, extra: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(BG).verticalScrollX()) {
        Column(Modifier.fillMaxWidth().background(Color(0xFF0F1418)).statusBarsPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth()) { Ico(Ic.back, 24) }
            Av(name.take(1), 120)
            Row(verticalAlignment = Alignment.CenterVertically) { T(name, 22.sp, FontWeight.ExtraBold, TX); Spacer(Modifier.width(6.dp)); VBadge(20.dp) }
            T(kind, 14.sp, FontWeight.SemiBold, MUT)
            Spacer(Modifier.height(6.dp)); Row(horizontalArrangement = Arrangement.Center, content = acts)
        }
        Sec("") { T(desc, 15.sp, FontWeight.SemiBold, TX); Row { T("قراءة المزيد", 15.sp, FontWeight.ExtraBold, ACC) } }
        extra()
    }
}
private fun Modifier.verticalScrollX(): Modifier = this
@Composable private fun Strip(count: String) { Sec("الوسائط والروابط", count) { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    listOf(0xFF2E5E8E to 0xFF8E5E2E, 0xFF7A2E3A to 0xFFC86A4A, 0xFF2E7A5E to 0xFF9EC86A, 0xFF4A2E7A to 0xFF8A6AC8).forEach { (a, b) -> Box(Modifier.size(width = 108.dp, height = 120.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(a), Color(b))))) } } } }
@Composable private fun Row2(t: String, i: ImageVector, sub: String = "") { Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Ico(i, 22, MUT); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { T(t, 16.sp, FontWeight.Bold, TX); if (sub.isNotEmpty()) T(sub, 12.5.sp, FontWeight.SemiBold, MUT) }; Ico(Ic.back, 18, MUT) } }

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w392dp-h850dp-xxhdpi")
class DesignPreviewTest {
    @get:Rule val rule = createComposeRule()
    private fun go(n: String, c: @Composable () -> Unit) {
        Anim.on = false
        rule.setContent { CompositionLocalProvider(LocalPal provides DarkPal, LocalLayoutDirection provides LayoutDirection.Rtl) { c() } }
        rule.waitForIdle(); val r = rule.onAllNodes(isRoot()); r[r.fetchSemanticsNodes().size - 1].captureRoboImage("build/shots/p_$n.png")
    }
    @Test fun feed() = go("1_channel_feed") { Column(Modifier.fillMaxSize().background(BG)) {
        Top("قناة الرياضيات", "1,240 مشترك", listOf(Ic.bell, Ic.gear))
        Post("امتحان الأسبوع القادم", "راجعوا الفصل الرابع كامل مع تمارين الصفحة 45، والامتحان يشمل القانون العام.", "c.m/math3", "8:44 م", "23")
        Post("شرح المعادلات التربيعية", "فيديو شرح مختصر مع أمثلة محلولة.", "c.m/math3", "8:54 م", "16", pic = false) } }
    @Test fun info() = go("2_channel_info") { Info("قناة الرياضيات", "قناة · 1,240 مشتركاً", "قناة مادة الرياضيات للصف الثالث المتوسط: شرح ومراجعات وواجبات وامتحانات الأستاذ علي صادق.",
        { Act("متابعتها", Ic.check, true); Act("مشاركة", Ic.share); Act("إعدادات", Ic.gear) },
        { Strip("2,646"); Sec("") { Row2("كتم الإشعارات", Ic.bell); Row2("الصف المستهدف", Ic.mega, "الثالث متوسط") } }) }
    @Test fun viewer() = go("3_media_viewer") { Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF0F1418)).statusBarsPadding().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(Ic.back, 24); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { T("قناة الرياضيات", 17.sp, FontWeight.ExtraBold, TX); T("اليوم، 1:19 م", 12.5.sp, FontWeight.SemiBold, MUT) }
            Ico(Ic.down, 22); Spacer(Modifier.width(16.dp)); Ico(Ic.share, 22); Spacer(Modifier.width(16.dp)); Ico(Ic.gear, 22) }
        Spacer(Modifier.height(60.dp)); Pic(340, 0xFF9E3C3C, 0xFFD97A4E)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { T("لا تفوّتوا شرح الدرس الأول: المبتدأ والخبر، وراجعوا الصفحات 20 إلى 25. قراءة المزيد", 18.sp, FontWeight.Bold, TX); Reacts("173") } } }
    @Test fun school() = go("4_school_front") { Info("ثانوية الفارابي الأهلية", "مدرسة · 540 طالب", "ثانوية الفارابي الأهلية للبنين: تربية هادفة وتعليم متميز. الدوام من 8 صباحاً حتى 2 ظهراً.",
        { Act("متابعتها", Ic.check, true); Act("اتصال", Ic.phone); Act("الموقع", Ic.mega); Act("مشاركة", Ic.share) },
        { Strip("86"); Sec("الأقسام") { Row2("الصفوف والجداول", Ic.cal, "الأول إلى الثالث متوسط"); Row2("المدرّسون", Ic.users, "24 مدرّساً"); Row2("الإعلانات", Ic.mega, "آخر إعلان قبل ساعتين"); Row2("كتم الإشعارات", Ic.bell) } }) }
    @Test fun student() = go("5_student_view") { Column(Modifier.fillMaxSize().background(BG)) {
        Top("قناة الرياضيات", "1,240 مشترك", listOf(Ic.bell, Ic.gear))
        Post("واجب اليوم", "تمارين الصفحة 45 كاملة، التسليم صباح الغد.", "c.m/math3", "2:55 م", "12", pic = false)
        Post("ملف المراجعة", "ملخص القوانين للفصل الثاني.", "pdf · 2.4 م.ب", "3:10 م", "8", pic = false)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().background(Color(0xFF0F1418)).navigationBarsPadding().padding(14.dp), horizontalArrangement = Arrangement.Center) { Pill { Ico(Ic.bell, 18, ACC); T("كتم الإشعارات", 14.sp, FontWeight.Bold, TX) } } } }
}
