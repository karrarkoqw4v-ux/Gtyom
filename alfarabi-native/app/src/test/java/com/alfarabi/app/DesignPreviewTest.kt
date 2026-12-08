package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isRoot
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

/** معاينة تصميم «رصد درجات الصف» (معاينة فقط، لا تدخل التطبيق) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w392dp-h850dp-xxhdpi")
class DesignPreviewTest {
    @get:Rule val rule = createComposeRule()
    private fun snap(n: String, c: @Composable () -> Unit) {
        rule.setContent { CompositionLocalProvider(LocalPal provides LightPal, LocalLayoutDirection provides LayoutDirection.Rtl) { Box(Modifier.fillMaxSize().background(P.w1)) { c() } } }
        rule.waitForIdle(); val r = rule.onAllNodes(isRoot()); r[r.fetchSemanticsNodes().size - 1].captureRoboImage("build/shots/n_$n.png")
    }

    private val names = listOf("أحمد علي حسن" to "85", "زينب كاظم جاسم" to "92", "علي حسين محمد" to "", "مريم صادق عبد" to "78", "حسن جواد كريم" to "")

    @Composable private fun Cell(v: String, hint: String) {
        Box(Modifier.width(86.dp).height(40.dp).clip(RoundedCornerShape(12.dp)).background(P.field).border(1.dp, if (v.isNotEmpty()) P.acc.copy(alpha = .5f) else P.sep, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            if (v.isEmpty()) T(hint, 13.sp, FontWeight.SemiBold, P.tx3) else T(v, 17.sp, FontWeight.ExtraBold, P.acc)
        }
    }

    @Composable private fun Sheet(add: Boolean) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PageHead("رصد الدرجات", "الرياضيات", {})
            GradePick("1", listOf("1", "2", "3")) {}
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(P.field).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Ic.clip, null, tint = P.tx3, modifier = Modifier.size(18.dp)); T("الشهر الأول", 14.sp, FontWeight.Bold)
                }
                Row(Modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(P.acc.copy(alpha = .14f)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) { T("${names.size} طلاب", 14.sp, FontWeight.ExtraBold, P.acc) }
            }
            Glass(Modifier.fillMaxWidth().weight(1f), 22.dp, 0.dp) {
                Row(Modifier.fillMaxWidth().background(P.acc.copy(alpha = .10f)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("اسم الطالب", 13.sp, FontWeight.ExtraBold, P.tx2, Modifier.weight(1f)); Box(Modifier.width(86.dp), contentAlignment = Alignment.Center) { T("الدرجة", 13.sp, FontWeight.ExtraBold, P.tx2) }
                }
                names.forEachIndexed { i, (n, v) ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        T("${i + 1}", 13.sp, FontWeight.Bold, P.tx3, Modifier.width(26.dp)); T(n, 15.sp, FontWeight.Bold, modifier = Modifier.weight(1f), lines = 1); Cell(v, "—")
                    }
                    if (i < names.lastIndex) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(P.sep))
                }
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Ic.plus, null, tint = P.acc, modifier = Modifier.size(20.dp)); T("إضافة طالب غير موجود بالقائمة", 14.sp, FontWeight.ExtraBold, P.acc)
                }
            }
            T("3 من 5 درجات مكتوبة · الفارغة ما تنشر", 12.5.sp, FontWeight.SemiBold, P.tx3)
            PrimaryBtn("نشر الدرجات (3)") {}
        }
        if (add) Box(Modifier.fillMaxSize().background(Color(0x66000000)), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(P.w1).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("إضافة طالب · الأول", 18.sp, FontWeight.ExtraBold)
                Field("", {}, "اسم الطالب الثلاثي", Ic.user)
                Field("", {}, "الدرجة", Ic.star)
                T("يُضاف الطالب للصف ويُنشر له درجته مباشرة", 12.5.sp, FontWeight.SemiBold, P.tx3)
                PrimaryBtn("إضافة ونشر الدرجة") {}
            }
        }
    }
    @Test fun gradesSheet() = snap("prev_grades_sheet") { Sheet(false) }
    @Test fun gradesAdd() = snap("prev_grades_add") { Sheet(true) }

    @Composable private fun Pill(t: String, on: Boolean, col: Color) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(if (on) col else P.field).padding(horizontal = 18.dp, vertical = 8.dp)) { T(t, 13.5.sp, FontWeight.ExtraBold, if (on) Color.White else P.tx2) }
    }
    private val green = Color(0xFF2E9E62); private val red = Color(0xFFD03A2E)

    /** فكرة 1: تسجيل الغياب بلمسة (الكل حاضر، تلمس الغائب فقط) */
    @Composable private fun Roll() {
        val absent = setOf(2, 4)
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PageHead("تسجيل الغياب", "الأول متوسط · الأحد", {})
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Triple("3", "حاضر", green), Triple("2", "غائب", red), Triple("5", "المجموع", P.acc)).forEach { (n, l, c) ->
                    Glass(Modifier.weight(1f), 18.dp, 12.dp) { T(n, 24.sp, FontWeight.ExtraBold, c); T(l, 13.sp, FontWeight.Bold, P.tx2) }
                }
            }
            Row(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(green.copy(alpha = .14f)), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.check, null, tint = green, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); T("الكل حاضر", 15.sp, FontWeight.ExtraBold, green)
            }
            Glass(Modifier.fillMaxWidth().weight(1f), 22.dp, 0.dp) {
                names.forEachIndexed { i, (n, _) ->
                    val ab = i in absent
                    Row(Modifier.fillMaxWidth().background(if (ab) red.copy(alpha = .07f) else Color.Transparent).padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        T("${i + 1}", 13.sp, FontWeight.Bold, P.tx3, Modifier.width(26.dp)); T(n, 15.sp, FontWeight.Bold, modifier = Modifier.weight(1f), lines = 1)
                        Pill("حاضر", !ab, green); Spacer(Modifier.width(8.dp)); Pill("غائب", ab, red)
                    }
                    if (i < names.lastIndex) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(P.sep))
                }
            }
            T("الغياب ينرسل لولي الأمر تلقائياً بإشعار", 12.5.sp, FontWeight.SemiBold, P.tx3)
            PrimaryBtn("حفظ الغياب (2 غائب)") {}
        }
    }

    /** فكرة 2: شاشة المدرّس الرئيسية — أزرار كبيرة لأكثر ما يستعمله */
    @Composable private fun TeacherHome() {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("صباح الخير", 30.sp, FontWeight.ExtraBold, lh = 40.sp); T("أستاذ سامر", 30.sp, FontWeight.ExtraBold, P.acc, lh = 40.sp)
            Glass(Modifier.fillMaxWidth(), 24.dp, 16.dp) {
                T("حصتك الآن", 13.sp, FontWeight.Bold, P.tx3)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { T("الرياضيات · الأول متوسط", 18.sp, FontWeight.ExtraBold); T("الحصة الثانية · 08:50 – 09:35", 13.sp, FontWeight.SemiBold, P.tx2) }
                    Box(Modifier.clip(RoundedCornerShape(50)).background(P.accB).padding(horizontal = 16.dp, vertical = 9.dp)) { T("بدء الحصة", 14.sp, FontWeight.ExtraBold, Color.White) }
                }
            }
            T("إجراءات سريعة", 17.sp, FontWeight.ExtraBold)
            listOf(listOf(Triple("رصد الدرجات", Ic.star, "اكتب درجات الصف كله"), Triple("تسجيل الغياب", Ic.absent, "لمسة لكل غائب")), listOf(Triple("نشر واجب", Ic.clip, "نص أو صورة أو ملف"), Triple("رسالة للصف", Ic.chat, "كروب الصف"))).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { c, (t, ic, sub) ->
                        val ti = Tints[(r * 2 + c) % Tints.size]
                        Glass(Modifier.weight(1f).fillMaxHeight(), 22.dp, 14.dp) { Badge(ic, ti.first, ti.second, 44.dp); Spacer(Modifier.height(10.dp)); T(t, 16.sp, FontWeight.ExtraBold); T(sub, 12.5.sp, FontWeight.SemiBold, P.tx3) }
                    }
                }
            }
            T("يحتاج متابعة", 17.sp, FontWeight.ExtraBold)
            Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) {
                listOf("علي حسين غاب مرتين هذا الأسبوع", "3 طلاب بلا درجة للشهر الأول").forEach { Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(P.acc)); Spacer(Modifier.width(10.dp)); T(it, 14.sp, FontWeight.SemiBold, P.tx2) } }
            }
        }
    }

    /** فكرة 3: شاشة الطالب «اليوم» — كل شيء بمكان واحد */
    @Composable private fun StudentToday() {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("اليوم", 30.sp, FontWeight.ExtraBold, lh = 40.sp); T("الأحد · لديك 4 حصص", 14.sp, FontWeight.SemiBold, P.tx2)
            Glass(Modifier.fillMaxWidth(), 24.dp, 16.dp) {
                T("الحصة القادمة بعد 12 دقيقة", 13.sp, FontWeight.Bold, P.acc)
                T("اللغة العربية", 22.sp, FontWeight.ExtraBold); T("الحصة الثانية · أ. هدى", 13.sp, FontWeight.SemiBold, P.tx2)
            }
            T("واجبات مطلوبة", 17.sp, FontWeight.ExtraBold)
            Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) {
                listOf("الرياضيات" to "صفحة 42 كاملة · غداً", "العلوم" to "ملخص دورة الماء · الأربعاء").forEachIndexed { i, (a, b) ->
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).border(2.dp, P.acc, RoundedCornerShape(8.dp))); Spacer(Modifier.width(12.dp))
                        Column { T(a, 15.sp, FontWeight.ExtraBold); T(b, 12.5.sp, FontWeight.SemiBold, P.tx2) }
                    }
                }
            }
            T("جديد لك", 17.sp, FontWeight.ExtraBold)
            Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(P.field), contentAlignment = Alignment.Center) { T("92", 20.sp, FontWeight.ExtraBold, P.acc) }
                    Spacer(Modifier.width(12.dp)); Column { T("درجة جديدة بالرياضيات", 15.sp, FontWeight.ExtraBold); T("الشهر الأول · قبل ساعة", 12.5.sp, FontWeight.SemiBold, P.tx2) }
                }
            }
        }
    }
    @Test fun rollCall() = snap("prev_idea_roll") { Roll() }
    @Test fun teacherHome() = snap("prev_idea_teacher") { TeacherHome() }
    @Test fun studentToday() = snap("prev_idea_student") { StudentToday() }
}
