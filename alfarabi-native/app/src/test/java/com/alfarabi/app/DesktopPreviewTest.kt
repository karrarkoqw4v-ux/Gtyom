package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** تصاميم نسخة الكمبيوتر (معاينة فقط، لا تدخل التطبيق) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-mdpi")
class DesktopPreviewTest {
    @get:Rule val rule = createComposeRule()

    private fun snap(n: String, dark: Boolean, c: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalPal provides if (dark) DarkPal else LightPal, LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().background(P.w1)) { c() }
            }
        }
        rule.waitForIdle()
        val r = rule.onAllNodes(isRoot()); r[r.fetchSemanticsNodes().size - 1].captureRoboImage("build/shots/desk_$n.png")
    }

    @Composable private fun Side(sel: Int) {
        val items = listOf(Ic.home to "الرئيسية", Ic.chat to "المحادثات", Ic.channel to "القنوات", Ic.book to "التحاضير", Ic.cal to "الجدول", Ic.star to "الدرجات", Ic.absent to "الغيابات", Ic.bell to "الإشعارات")
        Column(Modifier.width(250.dp).fillMaxHeight().background(P.gl2).border(1.dp, P.sep).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 18.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(P.accB), contentAlignment = Alignment.Center) { Icon(Ic.school, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                Column { T("تعليم الفارابي", 16.sp, FontWeight.ExtraBold); T("نسخة الكمبيوتر", 11.sp, color = P.tx3) }
            }
            items.forEachIndexed { i, (ic, t) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (i == sel) P.acc.copy(alpha = .14f) else Color.Transparent).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(ic, null, tint = if (i == sel) P.acc else P.tx2, modifier = Modifier.size(21.dp))
                    T(t, 14.sp, if (i == sel) FontWeight.ExtraBold else FontWeight.SemiBold, if (i == sel) P.acc else P.tx2)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(P.gl).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(P.accB), contentAlignment = Alignment.Center) { T("أ", 15.sp, FontWeight.ExtraBold, Color.White) }
                Column { T("أحمد علي", 13.sp, FontWeight.Bold); T("طالب · السادس أ", 11.sp, color = P.tx3) }
            }
        }
    }

    @Composable private fun Top(title: String) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            T(title, 20.sp, FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            Row(Modifier.width(320.dp).height(40.dp).clip(RoundedCornerShape(12.dp)).background(P.field).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Ic.scan, null, tint = P.tx3, modifier = Modifier.size(18.dp)); T("بحث…", 13.sp, color = P.tx3)
            }
            Spacer(Modifier.width(14.dp))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(P.field), contentAlignment = Alignment.Center) { Icon(Ic.bell, null, tint = P.tx2, modifier = Modifier.size(20.dp)) }
        }
    }

    @Composable private fun Stat(ic: ImageVector, v: String, l: String, m: Modifier) {
        Glass(m, 20.dp, 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Badge(ic, P.acc1, P.acc2, 50.dp)
                Column { T(v, 26.sp, FontWeight.ExtraBold); T(l, 12.sp, color = P.tx3) }
            }
        }
    }

    @Composable private fun Row2(t: String, s: String, tag: String) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(P.acc.copy(alpha = .15f)), contentAlignment = Alignment.Center) { Icon(Ic.book, null, tint = P.acc, modifier = Modifier.size(20.dp)) }
            Column(Modifier.weight(1f)) { T(t, 14.sp, FontWeight.Bold); T(s, 12.sp, color = P.tx3) }
            Box(Modifier.clip(RoundedCornerShape(50)).background(P.acc.copy(alpha = .14f)).padding(horizontal = 12.dp, vertical = 4.dp)) { T(tag, 11.sp, FontWeight.Bold, P.acc) }
        }
    }

    @Composable private fun Home() {
        Row(Modifier.fillMaxSize()) {
            Side(0)
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Top("الرئيسية")
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Glass(Modifier.fillMaxWidth(), 24.dp, 24.dp) {
                        T("أهلاً أحمد 👋".replace(" 👋", ""), 24.sp, FontWeight.ExtraBold)
                        T("اليوم الأحد · لديك 4 حصص وواجبان جديدان", 14.sp, color = P.tx2)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Stat(Ic.cal, "4", "حصص اليوم", Modifier.weight(1f))
                        Stat(Ic.book, "2", "واجبات جديدة", Modifier.weight(1f))
                        Stat(Ic.star, "92%", "معدل الدرجات", Modifier.weight(1f))
                        Stat(Ic.absent, "1", "غياب هذا الشهر", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Glass(Modifier.weight(1.4f), 24.dp, 20.dp) {
                            T("جدول اليوم", 16.sp, FontWeight.ExtraBold)
                            Row2("الرياضيات", "08:00 – 08:45 · أ. سامر", "الآن")
                            Row2("اللغة العربية", "08:50 – 09:35 · أ. هدى", "التالية")
                            Row2("العلوم", "09:40 – 10:25 · أ. ليث", "10:00")
                            Row2("الإنجليزي", "10:45 – 11:30 · أ. دانة", "11:00")
                        }
                        Glass(Modifier.weight(1f), 24.dp, 20.dp) {
                            T("آخر المحادثات", 16.sp, FontWeight.ExtraBold)
                            listOf("صف السادس أ" to "المعلمة: لا تنسوا الواجب", "قناة الرياضيات" to "اختبار قصير الأربعاء", "الإدارة" to "عطلة رسمية الخميس").forEach { (a, b) ->
                                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(Modifier.size(40.dp).clip(CircleShape).background(P.accB), contentAlignment = Alignment.Center) { T(a.take(1), 15.sp, FontWeight.ExtraBold, Color.White) }
                                    Column { T(a, 14.sp, FontWeight.Bold); T(b, 12.sp, color = P.tx3, lines = 1) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable private fun Bubble(t: String, me: Boolean) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (me) Arrangement.Start else Arrangement.End) {
            Box(Modifier.widthIn(max = 460.dp).clip(RoundedCornerShape(18.dp)).background(if (me) P.acc else P.gl2).border(1.dp, if (me) Color.Transparent else P.glb, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 10.dp)) {
                T(t, 14.sp, color = if (me) Color.White else P.tx)
            }
        }
    }

    @Composable private fun Chats() {
        Row(Modifier.fillMaxSize()) {
            Side(1)
            Column(Modifier.width(340.dp).fillMaxHeight().border(1.dp, P.sep).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T("المحادثات", 20.sp, FontWeight.ExtraBold, modifier = Modifier.padding(6.dp))
                listOf("صف السادس أ" to "المعلمة: لا تنسوا الواجب", "أ. سامر" to "تمام، شكراً لك", "قناة الرياضيات" to "اختبار قصير الأربعاء", "الإدارة" to "عطلة رسمية الخميس", "مجموعة العلوم" to "تم رفع الملخص").forEachIndexed { i, (a, b) ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (i == 0) P.acc.copy(alpha = .13f) else Color.Transparent).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(P.accB), contentAlignment = Alignment.Center) { T(a.take(1), 16.sp, FontWeight.ExtraBold, Color.White) }
                        Column(Modifier.weight(1f)) { T(a, 14.sp, FontWeight.Bold); T(b, 12.sp, color = P.tx3, lines = 1) }
                        T("10:2$i", 11.sp, color = P.tx3)
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth().height(64.dp).background(P.gl2).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(P.accB), contentAlignment = Alignment.Center) { T("ص", 15.sp, FontWeight.ExtraBold, Color.White) }
                    Column { T("صف السادس أ", 15.sp, FontWeight.ExtraBold); T("28 عضواً", 11.sp, color = P.tx3) }
                }
                Column(Modifier.weight(1f).padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bubble("السلام عليكم، هل الواجب للغد؟", false)
                    Bubble("وعليكم السلام، نعم صفحة 42 كاملة", true)
                    Bubble("شكراً أستاذة", false)
                    Bubble("لا تنسوا إحضار الدفتر غداً", true)
                }
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(P.accB), contentAlignment = Alignment.Center) { Icon(Ic.send, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
                    Row(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(P.field).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) { T("اكتب رسالة…", 14.sp, color = P.tx3) }
                    Icon(Ic.clip, null, tint = P.tx2, modifier = Modifier.size(24.dp))
                }
            }
        }
    }

    @Composable private fun Plans() {
        Row(Modifier.fillMaxSize()) {
            Side(3)
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Top("التحاضير")
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("الكل", "الرياضيات", "العربي", "العلوم", "الإنجليزي").forEachIndexed { i, t ->
                            Box(Modifier.clip(RoundedCornerShape(50)).background(if (i == 0) P.acc else P.gl2).padding(horizontal = 18.dp, vertical = 8.dp)) { T(t, 13.sp, FontWeight.Bold, if (i == 0) Color.White else P.tx2) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        listOf("الكسور العشرية" to "الرياضيات · باقي يومان", "قواعد الإعراب" to "العربي · باقي 4 أيام", "دورة الماء" to "العلوم · باقي 5 أيام").forEach { (a, b) ->
                            Glass(Modifier.weight(1f), 22.dp, 18.dp) {
                                Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(14.dp)).background(P.acc.copy(alpha = .13f)), contentAlignment = Alignment.Center) { Icon(Ic.image, null, tint = P.acc, modifier = Modifier.size(34.dp)) }
                                Spacer(Modifier.height(12.dp))
                                T(a, 16.sp, FontWeight.ExtraBold); T(b, 12.sp, color = P.tx3)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.clip(RoundedCornerShape(50)).background(P.field).padding(horizontal = 12.dp, vertical = 4.dp)) { T("صورة", 11.sp, color = P.tx2) }
                                    Box(Modifier.clip(RoundedCornerShape(50)).background(P.field).padding(horizontal = 12.dp, vertical = 4.dp)) { T("ملف", 11.sp, color = P.tx2) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun homeLight() = snap("home_l", false) { Home() }
    @Test fun homeDark() = snap("home_d", true) { Home() }
    @Test fun chatLight() = snap("chat_l", false) { Chats() }
    @Test fun chatDark() = snap("chat_d", true) { Chats() }
    @Test fun plansLight() = snap("plans_l", false) { Plans() }
}
