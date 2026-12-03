package com.alfarabi.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import androidx.compose.ui.test.*
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** فحص على القاعدة الحقيقية — قراءة فقط (الكتابة ممنوعة). يشتغل بس يدوياً: REAL_DB=1 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w392dp-h850dp-xxhdpi")
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class RealDataTest {
    @get:org.junit.Rule val rule = androidx.compose.ui.test.junit4.createComposeRule()
    private val c get() = ApplicationProvider.getApplicationContext<Context>()
    @Before fun up() {
        assumeTrue(System.getenv("REAL_DB") == "1")
        Net.override = "https://ssjjs-591e7-default-rtdb.asia-southeast1.firebasedatabase.app"; Net.readOnly = true
        Store.prefs(c).edit().clear().commit()
    }
    @After fun down() { Net.override = null; Net.readOnly = false }

    @Test fun everything() {
        val out = StringBuilder()
        assertTrue(Store.refreshSchool(c)); assertTrue(Store.refreshRecs(c))
        val s = Store.school!!
        out.appendLine("students=${s.students.size} teachers=${s.teachers.size} anns=${s.anns.size} phones=${s.phones} groups=${s.groups}")
        for (g in listOf("1", "2", "3", "4", "5")) out.appendLine("schedule $g: " + DAYS5.joinToString(" | ") { d -> d + ":" + (s.schedule[g]?.get(d)?.filter { it.isNotBlank() }?.size ?: 0) })
        out.appendLine("records: " + Store.recs.groupingBy { it.k }.eachCount())
        var okSt = 0; var newSt = 0; val bad = ArrayList<String>()
        for (st in s.students) {
            val r = Auth.student(c, st.name, st.accountId, st.password, st.grade)
            when { r.acc != null -> okSt++; r.err.startsWith("تعذّر إنشاء") -> newSt++; else -> bad.add("STUDENT ${st.name} ${st.grade} ${st.accountId}: ${r.err}") }
        }
        var okT = 0; var newT = 0
        for (t in s.teachers) {
            val r = Auth.teacher(c, t.name, t.accountId, t.grade, t.subject)
            when { r.acc != null -> okT++; r.err.startsWith("تعذّر إنشاء") -> newT++; else -> bad.add("TEACHER ${t.name} ${t.grade} ${t.accountId} ${t.subject}: ${r.err}") }
        }
        var okP = 0; val parents = accountsAll(c)!!.filter { it.optString("role") == "parent" }
        for (pa in parents) {
            val st = s.students.firstOrNull { Match.norm(it.name) == Match.norm(pa.optString("child")) }
            if (st == null) { bad.add("PARENT ${pa.optString("name")}: child not in list: ${pa.optString("child")}"); continue }
            val r = Auth.parentPrev(c, st.name, st.password, pa.optString("name"))
            if (r.acc?.email == pa.optString("email")) okP++ else bad.add("PARENT ${pa.optString("name")} child=${st.name}: ${r.err} ${r.acc?.email} vs ${pa.optString("email")}")
        }
        out.appendLine("parents: ${parents.size} linked=$okP")
        out.appendLine("students login: existing=$okSt new=$newSt  teachers login: existing=$okT new=$newT")
        // درجات كل طالب حسب الاسم
        val withGrades = s.students.count { st -> Store.recs.any { it.k == "g" && Match.same(st.name, it.s("n")) } }
        val orphan = Store.recs.filter { it.k == "g" }.filter { r -> s.students.none { Match.same(it.name, r.s("n")) } }.map { it.s("n") }.distinct()
        out.appendLine("students with grades=$withGrades; grade records not matching any student=${orphan.size} ${orphan.take(15)}")
        for (g in listOf("1", "2", "3", "4", "5", "p")) out.appendLine("chat $g: " + (ChatApi.load(c, g)?.size ?: "FAILED"))
        out.appendLine("ministry: " + (Ministry.list(c)?.map { it.title + " pages=" + it.pages.size } ?: "FAILED"))
        out.appendLine("handouts: " + (Handouts.list(c)?.size ?: "FAILED"))
        out.appendLine("channels: " + Store.recs.filter { it.k == "ch" }.map { it.s("cn") + " gr=" + it.s("gr") })
        bad.forEach { out.appendLine(it) }
        java.io.File("build/real-report.txt").writeText(out.toString())
    }

    private fun shot(n: String) { rule.waitForIdle(); val r = rule.onAllNodes(androidx.compose.ui.test.isRoot()); r[r.fetchSemanticsNodes().size - 1].captureRoboImage("build/real/$n.png") }
    private fun click(t: String) { rule.waitUntil(15000) { rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty() }; val a = rule.onAllNodesWithText(t); a[a.fetchSemanticsNodes().size - 1].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); rule.waitForIdle() }

    @Test fun realScreens() {
        Store.refreshSchool(c); Store.refreshRecs(c)
        val st = Store.school!!.students.first { it.accountId == "G974" }
        val acc = Auth.student(c, st.name, st.accountId, st.password, st.grade).acc!!
        rule.setContent { androidx.compose.runtime.CompositionLocalProvider(LocalPal provides LightPal, androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) { AppShell(acc, false, {}, {}) } }
        Thread.sleep(3000); shot("1_home")
        click("الجدول"); shot("2_sched")
        click("الدرجات"); shot("3_grades")
        click("المحادثات"); Thread.sleep(2000); shot("4_chats")
        click(ChatApi.roomName("3")); Thread.sleep(4000); shot("5_room")
    }
}
