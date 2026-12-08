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

    private val names = listOf("أحمد علي حسن" to "85", "زينب كاظم جاسم" to "92", "علي حسين محمد" to "", "مريم صادق عبد" to "78", "حسن جواد كريم" to "", "سارة نبيل فاضل" to "95", "محمد باقر ياسين" to "88")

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
            T("5 من 7 درجات مكتوبة · الفارغة ما تنشر", 12.5.sp, FontWeight.SemiBold, P.tx3)
            PrimaryBtn("نشر الدرجات (5)") {}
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
}
