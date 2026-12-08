package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

    @Composable private fun Bar(l: String, v: Float, t: String, c: Color) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
            T(l, 13.sp, FontWeight.Bold, P.tx2, Modifier.width(78.dp))
            Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(50)).background(P.field)) { Box(Modifier.fillMaxWidth(v).fillMaxHeight().clip(RoundedCornerShape(50)).background(c)) }
            T(t, 13.sp, FontWeight.ExtraBold, c, Modifier.width(44.dp), align = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
    @Composable private fun Kpi(n: String, l: String, c: Color, m: Modifier) { Glass(m, 18.dp, 12.dp) { T(n, 24.sp, FontWeight.ExtraBold, c); T(l, 12.5.sp, FontWeight.Bold, P.tx2) } }

    /** 1: لوحة قيادة المدير */
    @Composable private fun AdminDash() {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T("لوحة المدرسة · اليوم", 26.sp, FontWeight.ExtraBold, lh = 36.sp); T("الأحد · كل شي بنظرة وحدة", 14.sp, FontWeight.SemiBold, P.tx2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("94%", "حضور الطلاب", green, Modifier.weight(1f)); Kpi("17/18", "المدرّسون الحاضرون", P.acc, Modifier.weight(1f)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("12", "غائبون اليوم", red, Modifier.weight(1f)); Kpi("3", "حصص بلا مدرّس", red, Modifier.weight(1f)) }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                T("حضور الطلاب حسب الصف", 15.sp, FontWeight.ExtraBold)
                Bar("الأول", .96f, "96%", green); Bar("الثاني", .91f, "91%", green); Bar("الثالث", .78f, "78%", red)
            }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                T("تحتاج قرارك", 15.sp, FontWeight.ExtraBold)
                listOf("حصة الرياضيات (الثالث) بلا مدرّس · عيّن بديل", "3 طلاب غابوا 5 أيام متتالية", "طلب إجازة من أ. هدى ليوم الأربعاء").forEach {
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(P.acc)); Spacer(Modifier.width(10.dp)); T(it, 13.5.sp, FontWeight.SemiBold, P.tx2, Modifier.weight(1f)); T("فتح", 13.sp, FontWeight.ExtraBold, P.acc) }
                }
            }
            Row(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(red), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { Icon(Ic.mega, null, tint = Color.White, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(8.dp)); T("إعلان طارئ لكل الأجهزة", 15.sp, FontWeight.ExtraBold, Color.White) }
        }
    }

    /** 8: تحليل امتحان للمدرّس */
    @Composable private fun ExamAnalysis() {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PageHead("تحليل الامتحان", "الرياضيات · الأول متوسط · الشهر الأول", {})
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("81", "المعدل", P.acc, Modifier.weight(1f)); Kpi("98", "الأعلى", green, Modifier.weight(1f)); Kpi("42", "الأدنى", red, Modifier.weight(1f)) }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                T("توزيع الدرجات", 15.sp, FontWeight.ExtraBold); Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    listOf("50-" to .15f, "60" to .3f, "70" to .55f, "80" to 1f, "90" to .7f).forEachIndexed { i, (l, h) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height((90 * h).dp).clip(RoundedCornerShape(8.dp)).background(if (i == 0) red else P.acc)); T(l, 12.sp, FontWeight.Bold, P.tx3) } }
                }
            }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                T("يحتاجون دعماً (تحت 60)", 15.sp, FontWeight.ExtraBold)
                listOf("علي حسين محمد" to "42", "حسن جواد كريم" to "55").forEach { (n, v) -> Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { T(n, 14.sp, FontWeight.Bold, modifier = Modifier.weight(1f)); T(v, 16.sp, FontWeight.ExtraBold, red) } }
                PrimaryBtn("أرسل ملاحظة دعم لأولياء أمورهم") {}
            }
            T("ملخص جاهز للطباعة أو المشاركة بملف PDF", 12.5.sp, FontWeight.SemiBold, P.tx3)
        }
    }

    /** 19: التقرير الأسبوعي لولي الأمر */
    @Composable private fun ParentWeek() {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T("أسبوع أحمد", 28.sp, FontWeight.ExtraBold, lh = 38.sp); T("الأول متوسط · من الأحد إلى الخميس", 14.sp, FontWeight.SemiBold, P.tx2)
            Glass(Modifier.fillMaxWidth(), 24.dp, 18.dp) {
                T("ملخص الأسبوع", 13.sp, FontWeight.Bold, P.tx3)
                T("أسبوع ممتاز، غاب يوماً واحداً ودرجاته بارتفاع", 17.sp, FontWeight.ExtraBold, lh = 26.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("4/5", "أيام الحضور", green, Modifier.weight(1f)); Kpi("88", "معدل الدرجات", P.acc, Modifier.weight(1f)); Kpi("5/6", "واجبات منجزة", green, Modifier.weight(1f)) }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                T("الدرجات الجديدة", 15.sp, FontWeight.ExtraBold)
                Bar("الرياضيات", .92f, "92", green); Bar("العلوم", .85f, "85", green); Bar("العربي", .74f, "74", P.acc)
            }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                T("ملاحظات المدرّسين", 15.sp, FontWeight.ExtraBold)
                T("أ. سامر: مشاركة ممتازة بالحصة ⭐".replace(" ⭐", ""), 13.5.sp, FontWeight.SemiBold, P.tx2); T("أ. هدى: يحتاج مراجعة قواعد الإعراب", 13.5.sp, FontWeight.SemiBold, P.tx2)
            }
            Row(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp)).background(P.field), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { Icon(Ic.chat, null, tint = P.acc, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); T("مراسلة مدرّس", 14.5.sp, FontWeight.ExtraBold, P.acc) }
        }
    }

    /** 15: نقاط وشارات ولوحة الشرف للطالب */
    @Composable private fun Honor() {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T("إنجازاتي", 28.sp, FontWeight.ExtraBold, lh = 38.sp)
            Glass(Modifier.fillMaxWidth(), 24.dp, 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T("مستواك: متميّز", 18.sp, FontWeight.ExtraBold); T("340 نقطة · باقي 60 للمستوى التالي", 13.sp, FontWeight.SemiBold, P.tx2) }; Box(Modifier.size(56.dp).clip(RoundedCornerShape(50)).background(P.accB), contentAlignment = Alignment.Center) { Icon(Ic.star, null, tint = Color.White, modifier = Modifier.size(30.dp)) } }
                Spacer(Modifier.height(10.dp)); Bar("التقدّم", .85f, "85%", P.acc)
            }
            T("شاراتي", 16.sp, FontWeight.ExtraBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Triple("ملتزم", Ic.check, true), Triple("متفوّق", Ic.star, true), Triple("مبدع", Ic.badge, false)).forEach { (t, ic, on) ->
                    Glass(Modifier.weight(1f), 18.dp, 12.dp) { Box(Modifier.size(40.dp).clip(RoundedCornerShape(50)).background(if (on) P.acc.copy(alpha = .16f) else P.field), contentAlignment = Alignment.Center) { Icon(ic, null, tint = if (on) P.acc else P.tx3, modifier = Modifier.size(22.dp)) }; T(t, 13.5.sp, FontWeight.ExtraBold, if (on) P.tx else P.tx3) }
                }
            }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                T("لوحة شرف الصف هذا الأسبوع", 15.sp, FontWeight.ExtraBold)
                listOf("زينب كاظم" to "420", "أحمد علي (أنت)" to "340", "سارة نبيل" to "310").forEachIndexed { i, (n, p) -> Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(30.dp).clip(RoundedCornerShape(50)).background(if (i == 1) P.accB else Brush.linearGradient(listOf(P.field, P.field))), contentAlignment = Alignment.Center) { T("${i + 1}", 13.sp, FontWeight.ExtraBold, if (i == 1) Color.White else P.tx2) }; Spacer(Modifier.width(12.dp)); T(n, 14.5.sp, FontWeight.Bold, modifier = Modifier.weight(1f)); T(p, 14.sp, FontWeight.ExtraBold, P.acc) } }
            }
            T("نقاط على: الحضور، الواجبات، الدرجات العالية، المشاركة", 12.5.sp, FontWeight.SemiBold, P.tx3)
        }
    }

    /** 7+16: تقويم المدرسة وعدّاد الامتحانات */
    @Composable private fun CalendarIdea() {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T("التقويم", 28.sp, FontWeight.ExtraBold, lh = 38.sp)
            Glass(Modifier.fillMaxWidth(), 24.dp, 18.dp) {
                T("امتحان الرياضيات", 13.sp, FontWeight.Bold, P.tx3)
                Row(verticalAlignment = Alignment.CenterVertically) { T("بعد 3 أيام", 26.sp, FontWeight.ExtraBold, P.acc, Modifier.weight(1f)); T("الأربعاء 10 ص", 14.sp, FontWeight.Bold, P.tx2) }
                T("المطلوب: الفصل 3 و4 · ملازم الرياضيات جاهزة", 13.sp, FontWeight.SemiBold, P.tx2)
                Spacer(Modifier.height(8.dp)); Bar("استعدادي", .6f, "60%", P.acc)
            }
            listOf(Triple("الأحد 14", "عطلة رسمية", red), Triple("الأربعاء 17", "امتحان الرياضيات", P.acc), Triple("الخميس 18", "امتحان العلوم", P.acc), Triple("الأحد 21", "فعالية: يوم المعرض العلمي", green)).forEach { (d, t, c) ->
                Glass(Modifier.fillMaxWidth(), 18.dp, 12.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(5.dp).height(36.dp).clip(RoundedCornerShape(50)).background(c)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(t, 15.sp, FontWeight.ExtraBold); T(d, 12.5.sp, FontWeight.SemiBold, P.tx3) }; T("ذكّرني", 13.sp, FontWeight.ExtraBold, P.acc) } }
            }
            T("الإدارة تضيف الأحداث مرة وحدة، وتظهر للطلاب والأهالي مع تذكير تلقائي", 12.5.sp, FontWeight.SemiBold, P.tx3)
        }
    }
    @Test fun ideaAdmin() = snap("prev_big_admin") { AdminDash() }
    @Test fun ideaExam() = snap("prev_big_exam") { ExamAnalysis() }
    @Test fun ideaParent() = snap("prev_big_parent") { ParentWeek() }
    @Test fun ideaHonor() = snap("prev_big_honor") { Honor() }
    @Test fun ideaCal() = snap("prev_big_cal") { CalendarIdea() }

    @Composable private fun Page(title: String, sub: String = "", c: @Composable ColumnScope.() -> Unit) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T(title, 27.sp, FontWeight.ExtraBold, lh = 37.sp); if (sub.isNotEmpty()) T(sub, 14.sp, FontWeight.SemiBold, P.tx2); c()
        }
    }
    @Composable private fun Line(a: String, b: String, tag: String = "", tc: Color = P.acc) {
        Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { T(a, 14.5.sp, FontWeight.ExtraBold); if (b.isNotEmpty()) T(b, 12.5.sp, FontWeight.SemiBold, P.tx3) }
            if (tag.isNotEmpty()) Box(Modifier.clip(RoundedCornerShape(50)).background(tc.copy(alpha = .14f)).padding(horizontal = 12.dp, vertical = 4.dp)) { T(tag, 12.sp, FontWeight.ExtraBold, tc) }
        }
    }

    @Test fun i05() = snap("prev_i05_school_analysis") { Page("تحليل المدرسة", "مقارنة بالشهر الماضي") {
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("معدل الدرجات حسب المادة", 15.sp, FontWeight.ExtraBold); Bar("الرياضيات", .88f, "88", green); Bar("العلوم", .81f, "81", green); Bar("العربي", .74f, "74", P.acc); Bar("الإنجليزي", .58f, "58", red) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("+4%", "الحضور عن الشهر الماضي", green, Modifier.weight(1f)); Kpi("-6%", "الإنجليزي الثالث", red, Modifier.weight(1f)) }
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("أضعف 3 صفوف بالحضور", 15.sp, FontWeight.ExtraBold); Line("الثالث متوسط", "78% حضور", "تحذير", red); Line("الثاني إعدادي", "84% حضور", "متوسط"); Line("الأول إعدادي", "86% حضور", "متوسط") }
        PrimaryBtn("تصدير التقرير PDF") {} } }

    @Test fun i21() = snap("prev_i21_teacher_attendance") { Page("حضور المدرّسين", "الأحد · 17 من 18") {
        Glass(Modifier.fillMaxWidth(), 22.dp, 0.dp) {
            listOf(Triple("سامر علي", "الرياضيات", 0), Triple("هدى كريم", "العربي", 0), Triple("ليث حسن", "العلوم", 1), Triple("دانة سعد", "الإنجليزي", 0), Triple("باسم نوري", "الاجتماعيات", 2)).forEachIndexed { i, (n, sbj, st) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { T(n, 15.sp, FontWeight.ExtraBold); T(sbj, 12.5.sp, FontWeight.SemiBold, P.tx3) }
                    Pill("حاضر", st == 0, green); Spacer(Modifier.width(6.dp)); Pill("تأخر", st == 1, Color(0xFFE0922F)); Spacer(Modifier.width(6.dp)); Pill("غائب", st == 2, red)
                }
                if (i < 4) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(P.sep))
            }
        }
        T("الغائب يظهر له زر «تعيين بديل» تلقائياً", 12.5.sp, FontWeight.SemiBold, P.tx3); PrimaryBtn("حفظ الحضور") {} } }

    @Test fun i23() = snap("prev_i23_alerts") { Page("تنبيهات ذكية", "تحتاج انتباهك") {
        listOf(Triple("علي حسين محمد", "غاب 3 أيام متتالية · الأول متوسط", red), Triple("زينب كاظم", "درجاتها نزلت 18 نقطة بالرياضيات", Color(0xFFE0922F)), Triple("الثالث متوسط", "حضور الصف أقل من 80% هذا الأسبوع", Color(0xFFE0922F)), Triple("أ. باسم", "لم يرصد درجات الشهر الأول بعد", P.acc)).forEach { (a, b, c) ->
            Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(5.dp).height(44.dp).clip(RoundedCornerShape(50)).background(c)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(a, 15.sp, FontWeight.ExtraBold); T(b, 12.5.sp, FontWeight.SemiBold, P.tx2) }; T("إجراء", 13.sp, FontWeight.ExtraBold, P.acc) } }
        } } }

    @Test fun i37() = snap("prev_i37_homework") { Page("واجباتي", "3 مطلوبة · 1 منجز") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Pill("الكل", true, P.acc); Pill("اليوم", false, P.acc); Pill("هذا الأسبوع", false, P.acc) }
        listOf(Triple("الرياضيات", "صفحة 42 كاملة", "غداً"), Triple("العلوم", "ملخص دورة الماء", "الأربعاء"), Triple("العربي", "حفظ قصيدة", "الخميس"), Triple("الإنجليزي", "كتابة فقرة", "تم")).forEachIndexed { i, (a, b, d) ->
            Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).then(if (i == 3) Modifier.background(green) else Modifier.border(2.dp, P.acc, RoundedCornerShape(9.dp))), contentAlignment = Alignment.Center) { if (i == 3) Icon(Ic.check, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(a, 15.sp, FontWeight.ExtraBold); T(b, 12.5.sp, FontWeight.SemiBold, P.tx2) }
                T(d, 12.5.sp, FontWeight.ExtraBold, if (i == 3) green else if (i == 0) red else P.tx3) } }
        } } }

    @Test fun i38() = snap("prev_i38_study_plan") { Page("خطة المذاكرة", "امتحان الرياضيات · الأربعاء") {
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("خطتك لـ 3 أيام", 15.sp, FontWeight.ExtraBold); Bar("اليوم", .33f, "1/3", P.acc) }
        listOf(Triple("اليوم", "الفصل 3 · حلّ 10 مسائل", true), Triple("الثلاثاء", "الفصل 4 · مراجعة القوانين", false), Triple("الأربعاء صباحاً", "نظرة أخيرة على الأخطاء", false)).forEach { (d, t, on) ->
            Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T(d, 13.sp, FontWeight.Bold, P.acc); T(t, 15.sp, FontWeight.ExtraBold) }; Pill(if (on) "ابدأ" else "لاحقاً", on, P.acc) } }
        }
        T("التطبيق يوزّع الأيام تلقائياً حسب موعد الامتحان والمطلوب", 12.5.sp, FontWeight.SemiBold, P.tx3) } }

    @Test fun i39() = snap("prev_i39_focus") { Page("وقت التركيز", "مؤقت مذاكرة مع سجل") {
        Glass(Modifier.fillMaxWidth(), 28.dp, 24.dp) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { T("الرياضيات", 14.sp, FontWeight.Bold, P.tx3); T("18:42", 56.sp, FontWeight.ExtraBold, P.acc, lh = 70.sp); Bar("الجلسة", .26f, "26%", P.acc); Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Pill("إيقاف مؤقت", false, P.acc); Pill("إنهاء", true, red) } } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("2.5", "ساعات اليوم", P.acc, Modifier.weight(1f)); Kpi("14", "ساعة هذا الأسبوع", green, Modifier.weight(1f)) }
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("آخر الجلسات", 15.sp, FontWeight.ExtraBold); Line("الرياضيات", "25 دقيقة · اليوم", ""); Line("العلوم", "25 دقيقة · أمس", "") } } }

    @Test fun i41() = snap("prev_i41_progress") { Page("تطور درجاتي", "الرياضيات") {
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
            Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                listOf("تشرين" to 62, "كانون" to 70, "شباط" to 78, "آذار" to 85, "نيسان" to 92).forEachIndexed { i, (m, v) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { T("$v", 12.sp, FontWeight.ExtraBold, P.acc); Box(Modifier.fillMaxWidth().height((v * 1.3f).dp).clip(RoundedCornerShape(8.dp)).background(if (i == 4) P.accB else Brush.linearGradient(listOf(P.acc.copy(alpha = .35f), P.acc.copy(alpha = .35f))))); T(m, 11.sp, FontWeight.Bold, P.tx3) } }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("+30", "ارتفاع منذ البداية", green, Modifier.weight(1f)); Kpi("92", "آخر درجة", P.acc, Modifier.weight(1f)) }
        T("أحسنت! أفضل شهر لك بهذي المادة", 14.sp, FontWeight.ExtraBold, green) } }

    @Test fun i46() = snap("prev_i46_confused") { Page("مؤشر الفهم المباشر", "الرياضيات · الحصة الآن") {
        Glass(Modifier.fillMaxWidth(), 24.dp, 18.dp) { T("من 28 طالباً", 13.sp, FontWeight.Bold, P.tx3); Bar("فهمت", .68f, "19", green); Bar("ما فهمت", .32f, "9", red) }
        T("هذا المؤشر يظهر للمدرّس فقط. الطالب يضغط زر «ما فهمت» بدون ما يحرج نفسه.", 13.sp, FontWeight.SemiBold, P.tx2)
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("المواضيع اللي سُئل عنها", 15.sp, FontWeight.ExtraBold); Line("المعادلات من الدرجة الثانية", "6 طلاب", "أعد الشرح", red); Line("الجذور", "3 طلاب", "") }
        PrimaryBtn("إعادة الشرح بعد الحصة (إرسال فيديو)") {} } }

    @Test fun i49() = snap("prev_i49_parent_hw") { Page("ابني · أحمد", "تبديل: أحمد | سارة") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Pill("أحمد", true, P.acc); Pill("سارة", false, P.acc) }
        Glass(Modifier.fillMaxWidth(), 24.dp, 18.dp) { T("التزام الواجبات هذا الأسبوع", 14.sp, FontWeight.Bold, P.tx3); T("83%", 40.sp, FontWeight.ExtraBold, green, lh = 50.sp); Bar("منجز", .83f, "5/6", green) }
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("لم يُنجز بعد", 15.sp, FontWeight.ExtraBold); Line("العربي · حفظ قصيدة", "الخميس", "متبقٍ", red) }
        T("ولي الأمر يطمئن بدون ما يسأل ابنه كل يوم", 12.5.sp, FontWeight.SemiBold, P.tx3) } }

    @Test fun i50() = snap("prev_i50_booking") { Page("حجز لقاء مع مدرّس", "أ. سامر · الرياضيات") {
        T("اختر الموعد", 15.sp, FontWeight.ExtraBold)
        listOf("الأحد 10:30" to false, "الأحد 11:00" to true, "الثلاثاء 09:00" to false, "الأربعاء 12:15" to false).forEach { (t, on) -> Glass(Modifier.fillMaxWidth(), 18.dp, 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { T(t, 15.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f)); Pill(if (on) "محجوز" else "متاح", on, P.acc) } } }
        Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) { T("سبب اللقاء", 13.sp, FontWeight.Bold, P.tx3); T("متابعة مستوى ابني بالرياضيات", 14.5.sp, FontWeight.SemiBold) }
        PrimaryBtn("تأكيد الحجز") {} } }

    @Test fun i60() = snap("prev_i60_poll") { Page("استطلاع: موعد الرحلة", "ينتهي بعد يومين · 41 صوتاً") {
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { Bar("الأحد", .55f, "55%", P.acc); Bar("الاثنين", .30f, "30%", P.acc); Bar("الثلاثاء", .15f, "15%", P.acc) }
        T("صوتك: الأحد · تقدر تغيّره قبل الانتهاء", 13.sp, FontWeight.SemiBold, P.tx2)
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { Line("النتيجة مباشرة", "تظهر للجميع بعد التصويت", ""); Line("تصويت سري", "المدرّس لا يرى الأسماء", "") } } }

    @Test fun i24() = snap("prev_i24_import") { Page("استيراد طلاب من ملف", "Excel أو CSV") {
        Glass(Modifier.fillMaxWidth(), 22.dp, 18.dp) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Ic.file, null, tint = P.acc, modifier = Modifier.size(40.dp)); T("طلاب-الاول-متوسط.xlsx", 15.sp, FontWeight.ExtraBold); T("42 طالباً جاهزين للإضافة", 13.sp, FontWeight.SemiBold, green) } }
        Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("معاينة قبل الإضافة", 15.sp, FontWeight.ExtraBold); Line("أحمد علي حسن", "معرّف S482 · كلمة سر 731904", "جديد", green); Line("زينب كاظم جاسم", "معرّف S519 · كلمة سر 280465", "جديد", green); Line("علي حسين محمد", "موجود مسبقاً بالصف", "تخطّي", red) }
        T("المعرّفات وكلمات السر تتولّد تلقائياً، وتطلع ورقة جاهزة للطباعة", 12.5.sp, FontWeight.SemiBold, P.tx3); PrimaryBtn("إضافة 41 طالباً") {} } }

    private fun snapD(n: String, c: @Composable () -> Unit) {
        rule.setContent { CompositionLocalProvider(LocalPal provides DarkPal, LocalLayoutDirection provides LayoutDirection.Rtl) { Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2A1F19), Color(0xFF1D1A17))))) { c() } } }
        rule.waitForIdle(); val r = rule.onAllNodes(isRoot()); r[r.fetchSemanticsNodes().size - 1].captureRoboImage("build/shots/n_$n.png")
    }
    /** صورة المدرسة (تمثيل): مبنى ببرج وأشجار — بالتطبيق تُستعمل خلفية/صورة المدرسة الحقيقية مغبّشة */
    @Composable private fun SchoolCover(h: androidx.compose.ui.unit.Dp, m: Modifier = Modifier) {
        Box(m.fillMaxWidth().height(h).background(Brush.verticalGradient(listOf(Color(0xFF6F8FA8), Color(0xFFC79A74), Color(0xFF8B5A3C))))) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.78f).height(h * .5f).background(Color(0xFFD9C3A5)))
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.18f).height(h * .72f).background(Color(0xFFCDB08C)))
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) { repeat(7) { Box(Modifier.size(width = 14.dp, height = 20.dp).background(Color(0xFF3B4A5A))) } }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0xFF241B16)))))
        }
    }

    /** الرئيسية: صورة المدرسة مغبّشة بالمكان اللي دوّرته */
    @Test fun d1() = snapD("prev_d1_home_cover") {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(330.dp).alpha(.55f)) { SchoolCover(330.dp) }
            Box(Modifier.fillMaxWidth().height(330.dp).background(Brush.verticalGradient(listOf(Color(0x00241B16), Color(0xFF241B16)))))
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(50)).background(Brush.linearGradient(listOf(P.acc1, P.acc2))), contentAlignment = Alignment.Center) { T("ح", 20.sp, FontWeight.ExtraBold, Color.White) }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) { Icon(Ic.bell, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                }
                Spacer(Modifier.height(30.dp))
                T("مساء الخير،", 30.sp, FontWeight.ExtraBold, Color.White, lh = 38.sp); T("حسين", 30.sp, FontWeight.ExtraBold, P.acc, lh = 38.sp)
                T("الثلاثاء · مدرّس · الثالث متوسط", 14.sp, FontWeight.SemiBold, Color(0xBBFFFFFF))
                Glass(Modifier.fillMaxWidth(), 26.dp, 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T("حصتك الآن", 12.5.sp, FontWeight.Bold, P.tx3); T("الرياضيات · الثالث متوسط", 17.sp, FontWeight.ExtraBold); T("الحصة 1 · تنتهي بعد 22 دقيقة", 12.5.sp, FontWeight.SemiBold, P.tx2) }; Box(Modifier.clip(RoundedCornerShape(50)).background(P.accB).padding(horizontal = 16.dp, vertical = 9.dp)) { T("بدء", 14.sp, FontWeight.ExtraBold, Color.White) } }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(Triple("الجدول", Ic.cal, "5 حصص اليوم"), Triple("التحاضير", Ic.clip, "منشور واحد نشط")).forEachIndexed { i, (t, ic, sub) -> Glass(Modifier.weight(1f), 22.dp, 14.dp) { Badge(ic, Tints[i].first, Tints[i].second, 40.dp); Spacer(Modifier.height(8.dp)); T(t, 15.sp, FontWeight.ExtraBold); T(sub, 12.sp, FontWeight.SemiBold, P.tx3) } }
                }
            }
        }
    }

    /** صفحة المدرسة بتصميم القنوات */
    @Test fun d2() = snapD("prev_d2_school_page") {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(250.dp)) {
                SchoolCover(250.dp)
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(70.dp).clip(RoundedCornerShape(50)).background(P.accB).border(3.dp, Color(0xFF241B16), RoundedCornerShape(50)), contentAlignment = Alignment.Center) { Icon(Ic.school, null, tint = Color.White, modifier = Modifier.size(36.dp)) }
                        Column { Row(verticalAlignment = Alignment.CenterVertically) { T("متوسطة الفارابي للبنين", 20.sp, FontWeight.ExtraBold, Color.White); Spacer(Modifier.width(6.dp)); VBadge(18.dp) }; T("بغداد · 612 طالباً · 34 مدرّساً", 12.5.sp, FontWeight.SemiBold, Color(0xCCFFFFFF)) }
                    }
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("اتصال" to Ic.phone, "الموقع" to Ic.info, "مشاركة" to Ic.share).forEach { (t, ic) -> Glass(Modifier.weight(1f), 18.dp, 12.dp) { Icon(ic, null, tint = P.acc, modifier = Modifier.size(24.dp)); T(t, 13.sp, FontWeight.ExtraBold) } }
                }
                Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("عن المدرسة", 14.sp, FontWeight.ExtraBold); T("مدرسة حكومية تأسست عام 1998، تهتم بالتميّز العلمي والأنشطة الثقافية والرياضية.", 13.5.sp, FontWeight.SemiBold, P.tx2, lh = 22.sp) }
                Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("آخر الأخبار", 14.sp, FontWeight.ExtraBold); Line("معرض العلوم السنوي", "الأحد القادم · القاعة الكبرى", "جديد"); Line("نتائج الشهر الأول", "متاحة في صفحة الدرجات", "") }
                Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("أرقام التواصل", 14.sp, FontWeight.ExtraBold); Line("الإدارة", "07701234567", ""); Line("المرشد التربوي", "07709876543", "") }
            }
        }
    }

    /** المساعد الذكي: يقترح للمدرّس */
    @Test fun d3() = snapD("prev_d3_smart") {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T("المساعد الذكي", 27.sp, FontWeight.ExtraBold, Color.White, lh = 37.sp); T("اقتراحات حسب يومك وبياناتك", 14.sp, FontWeight.SemiBold, P.tx2)
            Glass(Modifier.fillMaxWidth(), 24.dp, 18.dp) { T("صباح الخير أستاذ حسين", 17.sp, FontWeight.ExtraBold); T("عندك اليوم 5 حصص، و3 أشياء تحتاج انتباهك:", 13.5.sp, FontWeight.SemiBold, P.tx2) }
            listOf(Triple("رصد درجات الشهر الأول", "8 طلاب بالثالث بلا درجة · الامتحان كان قبل 5 أيام", "رصد"), Triple("طالبان كثّرا الغياب", "علي وحسن غابا هذا الأسبوع مرتين · أرسل رسالة لولي الأمر", "راسل"), Triple("تحضير الغد غير منشور", "حسب جدولك عندك حصتان بالرياضيات غداً", "حضّر")).forEach { (a, b, act) ->
                Glass(Modifier.fillMaxWidth(), 20.dp, 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T(a, 15.sp, FontWeight.ExtraBold); T(b, 12.5.sp, FontWeight.SemiBold, P.tx2) }; Pill(act, true, P.acc) } }
            }
            Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) { T("اسأل المساعد", 14.sp, FontWeight.ExtraBold); Row(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(23.dp)).background(P.field).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { T("مثلاً: من لم يسلّم واجب الأحد؟", 13.5.sp, FontWeight.SemiBold, P.tx3) } }
            T("المساعد يقرأ بيانات مدرستك فقط (درجات، غياب، واجبات) ولا يرسل شيئاً بدون موافقتك", 12.sp, FontWeight.SemiBold, P.tx3)
        }
    }

    /** أزرار وتوجيهات: زر إجراء سريع عائم + تلميحات + حالة فارغة مفيدة */
    @Test fun d4() = snapD("prev_d4_buttons_guides") {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PageHead("التحاضير", "منشوراتي · الرياضيات", {})
                Glass(Modifier.fillMaxWidth(), 22.dp, 16.dp) {
                    Row(verticalAlignment = Alignment.Top) { Box(Modifier.size(34.dp).clip(RoundedCornerShape(50)).background(P.acc.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Icon(Ic.info, null, tint = P.acc, modifier = Modifier.size(20.dp)) }; Spacer(Modifier.width(12.dp)); Column { T("نصيحة", 12.sp, FontWeight.Bold, P.acc); T("التحضير يختفي تلقائياً بعد المدة اللي تختارها، وتقدر تعدّله قبلها.", 13.5.sp, FontWeight.SemiBold, P.tx2, lh = 21.sp) } }
                }
                Glass(Modifier.fillMaxWidth(), 22.dp, 18.dp) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Ic.clip, null, tint = P.tx3, modifier = Modifier.size(40.dp)); T("ما عندك تحاضير منشورة", 16.sp, FontWeight.ExtraBold); T("اضغط الزر وانشر أول تحضير، الطلاب يوصلهم إشعار", 12.5.sp, FontWeight.SemiBold, P.tx3, align = androidx.compose.ui.text.style.TextAlign.Center) } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Pill("تحضير جديد", true, P.acc); Pill("من قالب", false, P.acc); Pill("نسخ من صف ثاني", false, P.acc) }
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).fillMaxWidth(.92f).height(68.dp).clip(RoundedCornerShape(34.dp)).background(Color(0xFF2E2621)).border(1.dp, P.glb, RoundedCornerShape(34.dp))) {
                Row(Modifier.fillMaxSize().padding(horizontal = 22.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    listOf(Ic.grid, Ic.clip, null, Ic.chat, Ic.home).forEach { ic -> if (ic == null) Box(Modifier.size(54.dp).clip(RoundedCornerShape(50)).background(P.accB), contentAlignment = Alignment.Center) { Icon(Ic.plus, null, tint = Color.White, modifier = Modifier.size(28.dp)) } else Icon(ic, null, tint = P.tx2, modifier = Modifier.size(26.dp)) }
                }
            }
        }
    }
}
