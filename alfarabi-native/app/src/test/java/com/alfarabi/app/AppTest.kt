package com.alfarabi.app

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.net.ServerSocket
import kotlin.concurrent.thread
import java.util.Collections

/** اختبار وهمي كامل: خادم محلي ببيانات مدرسة وهمية (لا يلمس القاعدة الحقيقية أبداً) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w392dp-h850dp-xxhdpi")
class AppTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var srv: ServerSocket
    private val puts = Collections.synchronizedList(ArrayList<Pair<String, String>>())
    private val now = System.currentTimeMillis()
    @Volatile private var modRes = "null"

    private val school = JSONObject("""{"name":"ثانوية الفارابي الأهلية للبنين","logo":"",
      "students":[{"name":"حيدر علي حسين","accountId":"S100","password":"P123","grade":"3"},{"name":"محمد كاظم جواد","accountId":"S101","password":"P456","grade":"3"}],
      "teachers":[{"name":"سعد كريم جاسم","accountId":"T1001","grade":"3","subject":"العربي","ver":1}],
      "schedule":{"3":{"cls":"الثالث متوسط","days":{"الأحد":["إسلامية","عربي","رياضيات","فيزياء","إنكليزي"],"الاثنين":["كيمياء","أحياء","عربي","رياضيات"],"الثلاثاء":["اجتماعيات","إنكليزي","فيزياء","عربي","حاسوب"],"الأربعاء":["رياضيات","كيمياء","إسلامية","أحياء"],"الخميس":["عربي","إنكليزي","رياضيات","رياضة"],"الجمعة":["x"],"السبت":["x"]}}},
      "groups":{"3":{"name":"كروب الثالث متوسط","desc":"كروب طلاب الثالث متوسط الرسمي. الواجبات على www.alfarabi.iq","phones":[{"t":"مرشد الصف","v":"07701234567"}],"links":[{"t":"قناة اليوتيوب","u":"https://youtube.com/@alfarabi"}]}},
      "info":{"phones":["07700000000"],"announcements":[{"id":"1","title":"عطلة رسمية","desc":"تعطل الدراسة يوم الأحد القادم بمناسبة المولد النبوي الشريف.","target":"all","targetLabel":"كل الطلاب","createdAt":${now - 3600000}},
        {"id":"2","title":"امتحان الشهر","desc":"يبدأ امتحان الشهر الأول للثالث متوسط يوم الاثنين.","target":"3","targetLabel":"الثالث متوسط","createdAt":${now - 7200000}}]}}""")
    private val recs = JSONObject("""{
      "r90":{"id":90,"k":"p","ts":${now - 90000},"t":"🗓️ ابتداءً من 16 / 11 / 2026 ينطلق تطبيق المدرسة الرسمي 📱💙\n\n👨‍🎓 للطالب: جدول صفّك، التحاضير، الدرجات.\n💙 تربية هادفة وتعليم متميز 💙","tp":{"f":1,"b":6,"a":"center","s":24},"likes":{"u1":0,"u2":0,"u3":1,"u4":0},"shares":{"u1":1,"u2":1},"comments":{"c1":{"id":1,"u":"5","n":"أحمد","t":"بالتوفيق 🌹","ts":${now - 5000}}}},
      "r95":{"id":95,"k":"ev","n":"محمد كاظم جواد","s":"العربي","lv":5,"by":"سعد كريم جاسم","gr":"3","ts":${now - 7000}},
      "r96":{"id":96,"k":"ev","n":"محمد كاظم جواد","s":"الرياضيات","lv":5,"by":"علي صادق","gr":"3","ts":${now - 8000}},
      "r1":{"id":1,"k":"g","gr":"3","n":"حيدر علي حسين","s":"الرياضيات","v":"92","ex":"الشهر الأول","by":"علي صادق","ts":${now - 1000}},
      "r2":{"id":2,"k":"g","gr":"3","n":"حيدر علي حسين","s":"العربي","v":"45","nt":"تحتاج مراجعة","by":"سعد كريم جاسم","ts":${now - 2000}},
      "r3":{"id":3,"k":"g","gr":"3","n":"محمد كاظم جواد","s":"العربي","v":"80","by":"سعد كريم جاسم","ts":${now - 3000}},
      "r4":{"id":4,"k":"a","gr":"3","n":"حيدر علي حسين","d":"الثلاثاء","by":"الإدارة","ts":${now - 4000}},
      "r6":{"id":6,"k":"ch","cn":"قناة الرياضيات","cd":"قناة مادة الرياضيات","s":"math3","gr":"3","o":"902","on":"علي صادق محمد","sj":"الرياضيات","m":{"u902":"902"},"ts":${now - 9000}},
      "r7":{"id":7,"k":"cp","ch":6,"ts":${now - 8000},"t":"واجب اليوم: تمارين الصفحة 45 كاملة","img":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACgAAAAeCAIAAADRv8uKAAAAK0lEQVR4nO3NMQ0AAAgDsMnEDVaRggw4mvRvputExGKxWCwWi8VisVj8N150iwpJeUrDJgAAAABJRU5ErkJggg=="},
      "r5":{"id":5,"k":"lp","gr":"3","title":"المعادلات التربيعية","d":"مراجعة القانون العام وحل تمارين الصفحة 45.","s":"الرياضيات","by":"علي صادق","tid":"77","ts":${now - 5000}}}""")
    private val chat = JSONObject("""{
      "m0":{"id":0,"u":"901","n":"سعد كريم جاسم","r":"teacher","ts":${now - 90000000},"t":"مساء الخير، غداً امتحان قصير بالعربي"},
      "m1":{"id":1,"u":"900","n":"محمد كاظم جواد","r":"student","ts":${now - 600000},"t":"السلام عليكم شباب، منو حل واجب الرياضيات؟"},
      "m11":{"id":11,"u":"900","n":"محمد كاظم جواد","r":"student","ts":${now - 590000},"t":"الصفحة كم؟"},
      "m2":{"id":2,"u":"901","n":"سعد كريم جاسم","r":"teacher","ts":${now - 500000},"t":"الواجب للصفحة 45 فقط، وبالتوفيق للجميع"},
      "m3":{"id":3,"u":"111","n":"حيدر علي حسين","r":"student","ts":${now - 400000},"t":"شكراً أستاذ 🌹","rp":{"id":2,"n":"سعد كريم جاسم","t":"الواجب للصفحة 45 فقط، وبالتوفيق للجميع"}},
      "m31":{"id":31,"u":"901","n":"سعد كريم جاسم","r":"teacher","ts":${now - 350000},"t":"شرح الدرس هنا: www.youtube.com/watch?v=abc وقناتي n.m/math3"},
      "m4":{"id":4,"u":"901","n":"سعد كريم جاسم","r":"teacher","ts":${now - 300000},"t":"","q":"متى تفضّلون امتحان العربي؟","o":[{"t":"الأحد"},{"t":"الثلاثاء"}]}}""")
    private val votes = JSONObject("""{"m4":{"u900":0,"u902":1,"u903":1}}""")
    private val handouts = JSONObject("""{"h1":{"id":"h1","name":"ملزمة الرياضيات الشاملة","teacher":"علي صادق","cat":"ملزمة منهجية","grade":"3","upd":${now - 9000},"fv":1,"pages":120,"size":5242880,"chunks":5,"rat":{"u900":5,"u901":4}},
      "h2":{"id":"h2","name":"أسئلة وزارية فيزياء","teacher":"سعد كريم جاسم","cat":"أسئلة وزارية","grade":"3","upd":${now - 19000},"fv":1,"pages":40,"size":1048576,"chunks":1,"by":"901"}}""")
    private val creds by lazy { JSONObject().put("school", JSONObject().put("e", "test@school.iq").put("s", "00112233445566778899aabbccddeeff").put("h", AdminAuth.pbkdf2("secret123", "00112233445566778899aabbccddeeff", 1000)).put("it", 1000).put("ts", 5)) }
    private fun walk(path: String): String { var x: Any? = school; for (k in path.split("/").drop(1)) x = when (x) { is JSONObject -> x.opt(k); is org.json.JSONArray -> x.opt(k.toIntOrNull() ?: -1); else -> null }; return when (x) { null -> "null"; is String -> JSONObject.quote(x); else -> x.toString() } }
    private val accounts = JSONObject("""{"a111":{"role":"student","name":"حيدر علي حسين","accountId":"S100","grade":"3","email":"x","createdAt":111},
      "a901":{"role":"teacher","name":"سعد كريم جاسم","subject":"العربي","grade":"3","email":"y","createdAt":901},
      "a902":{"role":"teacher","name":"علي صادق محمد","subject":"الرياضيات","grade":"3","email":"z","createdAt":902}}""")

    @Before fun up() {
        GCall.st = ""; GCall.room = ""; GCall.min = false; Call.st = ""; Call.min = false
        srv = ServerSocket(0)
        thread(isDaemon = true) {
            while (!srv.isClosed) {
                val sock = try { srv.accept() } catch (_: Throwable) { break }
                thread(isDaemon = true) { sock.use { so ->
                    val ins = so.getInputStream().buffered()
                    fun line(): String { val sb = StringBuilder(); while (true) { val b = ins.read(); if (b < 0 || b == '\n'.code) break; if (b != '\r'.code) sb.append(b.toChar()) }; return sb.toString() }
                    val req = line().split(" "); var len = 0
                    while (true) { val h = line(); if (h.isEmpty()) break; if (h.lowercase().startsWith("content-length:")) len = h.substringAfter(":").trim().toInt() }
                    val raw = ByteArray(len); var off = 0; while (off < len) { val n = ins.read(raw, off, len - off); if (n < 0) break; off += n }
                    val method = req[0]; val uri = java.net.URI(req[1])
                    val path = uri.path.removeSuffix(".json").trimStart('/')
                    val body = if (method == "PUT") { val b = String(raw, Charsets.UTF_8); puts.add(path to b); b } else when {
                        path == "school" -> school.toString(); path == "school/name" -> "\"x\""; path == "records" -> recs.toString()
                        path.startsWith("mod/g") -> modRes; path == "chat/g3" -> chat.toString(); path == "votes/g3" -> votes.toString(); path == "handouts" -> handouts.toString(); path == "config/creds" -> creds.toString()
                        path.startsWith("handouts/") -> handouts.optJSONObject(path.removePrefix("handouts/"))?.toString() ?: "null"
                        path.startsWith("school/") -> walk(path); path == "accounts" -> if ((uri.rawQuery ?: "").contains("email")) "{}" else accounts.toString()
                        else -> "null"
                    }
                    val out = body.toByteArray(Charsets.UTF_8)
                    so.getOutputStream().apply { write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${out.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(out); flush() }
                } }
            }
        }
        Net.override = "http://127.0.0.1:${srv.localPort}"
        val c = ApplicationProvider.getApplicationContext<Context>()
        Store.prefs(c).edit().clear().commit(); Store.school = null; Store.recs = emptyList(); Store.dark = false
    }
    @After fun down() { srv.close(); Net.override = null; Call.clear(); GCall.st = ""; GCall.room = ""; GCall.min = false }

    private fun ctx() = ApplicationProvider.getApplicationContext<Context>()
    private fun shot(n: String) { rule.waitForIdle(); val r = rule.onAllNodes(isRoot()); r[r.fetchSemanticsNodes().size - 1].captureRoboImage("build/shots/n_$n.png") }

    private fun host(acc0: Account?, dark: Boolean = false) {
        Anim.on = false
        rule.setContent {
            var acc by remember { mutableStateOf(acc0) }
            CompositionLocalProvider(LocalPal provides if (dark) DarkPal else LightPal, LocalLayoutDirection provides LayoutDirection.Rtl) {
                val a = acc
                if (a == null) LoginFlow { acc = it } else AppShell(a, dark, {}, { acc = null })
            }
        }
    }
    private fun wait(text: String) = try { rule.waitUntil(25000) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() } } catch (e: Throwable) { try { shot("FAIL_" + text.take(12)) } catch (_: Throwable) {}
        val seen = try { rule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().mapNotNull { n -> n.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }.joinToString { t -> t.text }.ifEmpty { null } }.take(40) } catch (_: Throwable) { emptyList() }
        throw AssertionError("waited for [$text]; screen shows: $seen", e) }
    private fun tab(t: String) {
        repeat(5) { if (rule.onAllNodesWithText("مساء", substring = true).fetchSemanticsNodes().isEmpty() && rule.onAllNodesWithText("صباح", substring = true).fetchSemanticsNodes().isEmpty()) Espresso_back() }
        click(t)
    }
    private fun click(text: String) {
        wait(text)
        val exact = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        val all = rule.onAllNodesWithText(text, substring = !exact)
        val n = all[all.fetchSemanticsNodes().size - 1]
        try { n.performScrollTo() } catch (_: Throwable) {}
        try { n.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) } catch (_: Throwable) { n.performClick() }; rule.waitForIdle()
    }

    @Test fun emailsMatchWeb() {
        // القيم محسوبة من كود الويب نفسه (node) — لازم تطابق حتى يدخل المستخدم لنفس حسابه
        assertEquals("student.1wjp3st@alfarabi.local", Match.emailFor("student", "حيدر علي حسين", "3", "", ""))
        assertEquals("teacher.1v3qh3n@alfarabi.local", Match.emailFor("teacher", "سعد كريم  جاسم", "2", "العربي", ""))
        assertEquals("parent.cusrzu@alfarabi.local", Match.emailFor("parent", "أبو علي", "1", "", "عليّ أحمد إبراهيم"))
        assertEquals("student.y3x965@alfarabi.local", Match.emailFor("student", "Mohammed Ali Hassan", "5", "", ""))
    }

    @Test fun loginStudentFlow() {
        host(null); shot("01_stages")
        click("المرحلة المتوسطة"); shot("01b_roles")
        click("طالب"); shot("02_student_login")
        val f = rule.onAllNodes(hasSetTextAction())
        f[0].performTextInput("حسين علي حيدر")   // ترتيب مختلف: لازم يقبله مثل الويب
        f[1].performTextInput("s100"); f[2].performTextInput("p123")
        click("الثالث"); click("دخول")
        wait("حصص اليوم"); shot("03_after_login_home")
        val acc = puts.firstOrNull { it.first.startsWith("accounts/a") }
        assertTrue("account created on first login", acc != null)
        assertEquals("student.1wjp3st@alfarabi.local", JSONObject(acc!!.second).getString("email"))
    }

    @Test fun loginWrongPassword() {
        host(null); click("المرحلة المتوسطة"); click("طالب")
        val f = rule.onAllNodes(hasSetTextAction())
        f[0].performTextInput("حيدر علي حسين"); f[1].performTextInput("S100"); f[2].performTextInput("WRONG")
        click("الثالث"); click("دخول"); wait("كلمة السر غير صحيحة"); shot("04_wrong_pw")
        assertTrue(puts.isEmpty())
    }

    private val student = Account(JSONObject("""{"role":"student","name":"حيدر علي حسين","accountId":"S100","grade":"3","createdAt":111,"email":"s"}"""))
    private val teacher = Account(JSONObject("""{"role":"teacher","name":"سعد كريم جاسم","accountId":"T1001","grade":"3","subject":"العربي","createdAt":901,"email":"t"}"""))
    private val parent = Account(JSONObject("""{"role":"parent","name":"علي حسين","child":"حيدر علي حسين","grade":"3","createdAt":555,"email":"p","phone":"+9647700000000"}"""))

    @Test fun studentScreens() {
        host(student); wait("حصص اليوم"); shot("10_home")
        tab("الجدول"); wait("الجدول الأسبوعي"); shot("11_schedule")
        tab("الدرجات"); wait("92"); shot("12_grades")
        assertTrue(rule.onAllNodesWithText("محمد كاظم", substring = true).fetchSemanticsNodes().isEmpty())   // درجات غيره ما تطلع له
        tab("المزيد"); shot("13_more")
        click("الغيابات"); wait("غياب يوم"); shot("14_absence")
        Espresso_back(); wait("صفحة المدرسة"); shot("15_back_to_more")
        click("الإعدادات"); shot("16_settings")
        Espresso_back(); tab("الإعلانات"); wait("عطلة رسمية"); shot("17_anns")
        Espresso_back(); wait("حصص اليوم")
        tab("المزيد"); click("صفحة المدرسة"); wait("طالب ·"); shot("18_school")
        Espresso_back(); wait("الجدول الأسبوعي")
    }

    @Test fun chatRoom() {
        host(student); click("المحادثات"); shot("20_chats")
        click("كروب الثالث متوسط"); wait("الواجب للصفحة"); shot("21_room")
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("تمام أستاذ")
        rule.onNodeWithContentDescription("إرسال").performClick()
        rule.waitUntil(20000) { puts.any { it.first.startsWith("chat/g3/m") } }
        val m = JSONObject(puts.first { it.first.startsWith("chat/g3/m") }.second)
        assertEquals("تمام أستاذ", m.getString("t")); assertEquals("111", m.get("u").toString()); assertEquals("student", m.getString("r"))
        wait("تمام أستاذ"); shot("22_sent")
        Espresso_back(); wait("كروب الثالث متوسط")
    }

    @Test fun chatRoomDark() {
        host(student, dark = true); click("المحادثات"); shot("20d_chats_dark")
        click("كروب الثالث متوسط"); wait("الواجب للصفحة"); shot("21d_room_dark")
    }

    @Test fun teacherScreens() {
        host(teacher); wait("حصص اليوم"); shot("30_teacher_home")
        tab("التحاضير"); shot("31_teacher_plans")
        click("تحضير جديد"); wait("المرفقات"); shot("31b_plan_form")
        Espresso_back()
        tab("المحادثات"); wait("رسالة جديدة"); shot("32_teacher_chats")
        tab("الدرجات"); wait("محمد كاظم"); shot("33_teacher_grades")
    }

    @Test fun parentScreens() {
        host(parent); wait("حصص اليوم"); shot("40_parent_home")
        tab("الدرجات"); wait("92"); shot("41_parent_grades")
        tab("المحادثات"); wait("كروب ولي الأمر"); shot("42_parent_chats")
        tab("المزيد"); click("تفاصيل الطالب"); wait("المستوى"); shot("43_parent_kid")
    }

    @Test fun prepStageGrades() {
        host(null); click("المرحلة الإعدادية"); click("طالب"); wait("الرابع"); shot("05_prep_student")
        assertTrue(rule.onAllNodesWithText("الأول").fetchSemanticsNodes().isEmpty())
    }

    @Test fun myAccountScreen() {
        host(null); click("معرفة حسابي"); wait("مسح باركود البطاقة"); shot("06_myaccount")
        assertTrue(rule.onAllNodesWithText("اكتب اسمك", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test fun loginTeacherWithSubjectPicker() {
        host(null); click("المرحلة المتوسطة"); click("مدرّس")
        val f = rule.onAllNodes(hasSetTextAction())
        f[0].performTextInput("سعد كريم جاسم"); f[1].performTextInput("T1001")
        click("اختيار المادة"); wait("اختر الصف أولاً")
        click("الثالث"); click("اختيار المادة"); wait("مواد الثالث متوسط"); shot("07_subject_sheet")
        click("اللغة العربية والأدب"); shot("08_teacher_filled")
        click("دخول"); wait("حصص اليوم"); shot("09_teacher_in")
        val acc = JSONObject(puts.first { it.first.startsWith("accounts/a") }.second)
        assertEquals("teacher", acc.getString("role")); assertEquals("اللغة العربية والأدب", acc.getString("subject"))
    }

    @Test fun teacherGradeSheetAndRollCall() {
        host(teacher); click("المزيد"); click("الدرجات"); click("رصد درجات الصف كله"); wait("الفارغ ما ينشر"); shot("34b_grade_sheet")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("77")
        click("نشر الدرجات")
        rule.waitUntil(20000) { puts.any { it.first.startsWith("records/r") } }
        val g = JSONObject(puts.first { it.first.startsWith("records/r") }.second)
        assertEquals("g", g.getString("k")); assertEquals("77", g.getString("v"))
        puts.clear()
        tab("المزيد"); click("الغيابات"); click("تسجيل غياب الصف"); wait("الكل حاضر"); shot("34c_roll_call")
        click("غائب"); click("حفظ الغياب")
        rule.waitUntil(20000) { puts.any { it.first.startsWith("records/r") } }
        val a = JSONObject(puts.first { it.first.startsWith("records/r") }.second)
        assertEquals("a", a.getString("k"))
    }

    @Test fun teacherPublishesGrade() {
        host(teacher); click("المزيد"); click("الدرجات"); click("نشر درجة لطالب واحد"); wait("اختيار الطالب"); shot("34_grade_form")
        click("اختيار الطالب"); click("محمد كاظم جواد")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("88")
        click("نشر الدرجة")
        rule.waitUntil(20000) { puts.any { it.first.startsWith("records/r") } }
        val r = JSONObject(puts.first { it.first.startsWith("records/r") }.second)
        assertEquals("g", r.getString("k")); assertEquals("محمد كاظم جواد", r.getString("n")); assertEquals("88", r.getString("v")); assertEquals("العربي", r.getString("s")); assertEquals("3", r.getString("gr"))
        wait("88"); shot("35_grade_published")
    }

    @Test fun teacherStageGroupsAndEvals() {
        host(teacher); click("المحادثات"); wait(ChatApi.roomName("1")); wait(ChatApi.roomName("2")); shot("36_teacher_stage_groups")
        tab("المزيد"); click("تقييم الطلاب"); wait("حفظ التقييم")
        click("اختر الطالب"); click("محمد كاظم جواد"); click("جيد جداً"); click("حفظ التقييم")
        rule.waitUntil(20000) { puts.any { it.first.startsWith("records/r") && it.second.contains("\"k\":\"ev\"") } }
        val r = JSONObject(puts.first { it.first.startsWith("records/r") }.second)
        assertEquals(4, r.getInt("lv")); assertEquals("محمد كاظم جواد", r.getString("n")); assertEquals("3", r.getString("gr")); shot("37_evals")
    }

    @Test fun supportAndMakeChannel() {
        host(teacher); click("المزيد"); click("إنشاء قناة مادة"); wait("إنشاء القناة"); shot("38_mkch")
        rule.onAllNodes(hasSetTextAction())[2].performTextInput("arabic3")
        click("إنشاء القناة")
        rule.waitUntil(20000) { puts.any { it.first.startsWith("records/r") && it.second.contains("arabic3") } }
    }

    @Test fun settingsPagesAndChatStyle() {
        host(student); click("المزيد"); click("الإعدادات"); click("إعدادات المحادثة"); click("كروب الثالث متوسط"); wait("خلفية المحادثة"); click("محيط"); click("عريض"); shot("60_chat_custom")
        val st = ChatStyle.load(ctx(), "3")
        assertEquals(1, st.wall); assertTrue(st.bold)
    }

    @Test fun chatStyleAppliesInRoom() {
        host(student); click("المزيد"); click("الإعدادات"); click("إعدادات المحادثة"); shot("69_cset_rooms"); click("كروب الثالث متوسط"); wait("خلفية المحادثة")
        click("ليل"); click("عريض"); click("20"); shot("70_custom")
        Espresso_back(); click("إعدادات المحادثة"); click("المحادثات الخاصة"); wait("خلفية المحادثة"); click("غابة"); shot("70b_custom_dm")
        assertEquals(2, ChatStyle.load(ctx(), "d111~901").wall); assertEquals(3, ChatStyle.load(ctx(), "3").wall)
        tab("المحادثات"); click("كروب الثالث متوسط"); wait("الواجب للصفحة")
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("رسالة بالتصميم الجديد")
        rule.onNodeWithContentDescription("إرسال").performClick()
        rule.waitUntil(20000) { puts.any { it.first.startsWith("chat/g3/m") } }
        wait("رسالة بالتصميم الجديد"); shot("71_room_styled")
    }

    @Test fun parentStudyControl() {
        host(parent); wait("قريباً"); shot("80_parent_home_ctl_soon")
        click("تحكم الدراسي"); wait("قريباً")
    }

    @Test fun introPreviews() {
        Anim.on = false
        var st by mutableStateOf(1); var tt by mutableStateOf(.35f)
        rule.setContent { CompositionLocalProvider(LocalPal provides LightPal, LocalLayoutDirection provides LayoutDirection.Rtl) { IntroFrame(st, tt) } }
        for (s2 in 1..3) for ((i, t2) in listOf(.35f, .85f).withIndex()) { st = s2; tt = t2; shot("intro${s2}_$i") }
    }

    @Test fun elearnStudentAndModeration() {
        host(student); wait("الدراسة الإلكترونية"); click("الدراسة الإلكترونية"); wait("كروب صفك"); shot("95_elearn_page")
        click("دخول الصف"); wait("اكتب"); shot("96_elearn_room")
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("سؤال بالدراسة الإلكترونية")
        rule.onNodeWithContentDescription("إرسال").performClick()
        rule.waitUntil(20000) { puts.any { it.first.startsWith("chat/ge3/m") } }
    }

    @Test fun moderationMembersAndMute() {
        Anim.on = false
        rule.setContent { CompositionLocalProvider(LocalPal provides LightPal, LocalLayoutDirection provides LayoutDirection.Rtl) { MembersPage("3", "كروب الثالث متوسط", {}) } }
        wait("حيدر علي حسين"); shot("97_members")
        click("حيدر علي حسين"); wait("كتم الرسائل"); shot("98_member_sheet")
        click("ساعة")
        rule.waitUntil(20000) { puts.any { it.first == "mod/g3/" + Mod.key("حيدر علي حسين") && it.second.contains("\"m\"") } }
        val r = Mod.parse(JSONObject(puts.first { it.first.startsWith("mod/g3/") }.second))
        assertTrue(r.muted); assertTrue(!(r.kicked))
        assertTrue(Mod.parse(JSONObject("""{"m":-1}""")).muted); assertTrue(Mod.parse(JSONObject("""{"k":1,"i":1}""")).kicked)
        assertTrue(!(Mod.parse(JSONObject("""{"m":1}""")).muted))
    }

    @Test fun mutedStudentCannotSend() {
        modRes = """{"m":-1,"n":"حيدر علي حسين"}"""
        try { host(student); click("المحادثات"); click("كروب الثالث متوسط"); wait("أنت مكتوم"); shot("99_muted") } finally { modRes = "null" }
    }

    @Test fun privacyDevicesPermsTools() {
        host(student); click("المزيد"); click("الإعدادات"); click("الإعدادات والخصوصية"); wait("معرّف الحساب"); shot("61_priv")
    }

    @Test fun studentFriendsAndTools() {
        host(student); click("المزيد"); click("أدوات مفيدة للطلبة"); wait("ترجمة"); shot("62_tools")
    }

    @Test fun teacherExtraGradeAcrossStages() {
        val t = Account(JSONObject("""{"role":"teacher","name":"سعد كريم جاسم","accountId":"T1001","grade":"3","xg":"4","subject":"العربي","createdAt":901,"email":"t"}"""))
        assertEquals(listOf("1", "2", "3", "4"), t.stageGrades)
        host(t); tab("المحادثات"); wait(ChatApi.roomName("4")); shot("64_teacher_xg_groups")
    }

    @Test fun studentFriendsList() {
        host(student); click("المحادثات"); click("رسالة جديدة"); click("محادثة الأصدقاء"); wait("أصدقاؤك"); shot("65_friends")
    }

    @Test fun schoolPostBar() {
        host(student, dark = true); tab("المزيد"); click("صفحة المدرسة"); wait("تربية هادفة")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("أعجبني"))
        shot("70_post_bar_dark")
        rule.onNodeWithText("أعجبني").performTouchInput { longClick() }; shot("71_post_react_pick")
    }

    @Test fun deleteOwnMessage() {
        host(student); click("المحادثات"); click("كروب الثالث متوسط"); wait("شكراً أستاذ")
        rule.onNodeWithText("شكراً أستاذ", substring = true).performTouchInput { longClick() }
        wait("خيارات الرسالة"); shot("23_msg_menu"); click("حذف الرسالة")
        wait("حذف هذه الرسالة"); click("حذف")
        rule.waitUntil(20000) { puts.any { it.first == "chat/g3/m3" && it.second.contains("\"dl\":1") } }
    }

    @Test fun editAndReportMessage() {
        host(student); click("المحادثات"); click("كروب الثالث متوسط"); wait("شكراً أستاذ")
        rule.onNodeWithText("شكراً أستاذ", substring = true).performTouchInput { longClick() }
        click("تعديل الرسالة"); wait("حفظ")
        rule.onAllNodes(hasSetTextAction()).let { n -> n[n.fetchSemanticsNodes().size - 1].performTextClearance(); n[n.fetchSemanticsNodes().size - 1].performTextInput("شكراً جزيلاً") }
        click("حفظ")
        rule.waitUntil(20000) { puts.any { it.first == "chat/g3/m3/t" && it.second.contains("شكراً جزيلاً") } && puts.any { it.first == "chat/g3/m3/ed" } }
        wait("الواجب للصفحة")
        rule.onAllNodesWithText("الواجب للصفحة", substring = true)[0].performTouchInput { longClick() }
        click("إبلاغ عن الرسالة"); click("سب وشتم"); shot("26_report"); click("إرسال البلاغ")
        rule.waitUntil(20000) { puts.any { it.first.startsWith("records/r") && it.second.contains("\"k\":\"rp\"") && it.second.contains("سب وشتم") } }
        wait("وصل البلاغ")
    }

    @Test fun channelOwnerDesign() {
        val t2 = Account(JSONObject("""{"role":"teacher","name":"علي صادق محمد","accountId":"T1002","grade":"3","subject":"الرياضيات","createdAt":902,"email":"t2"}"""))
        host(t2); tab("المحادثات"); click("قناة الرياضيات"); wait("واجب اليوم"); shot("25b_channel_owner")
        click("قناة الرياضيات"); wait("إعدادات القناة"); shot("25c_channel_info")
        click("إعدادات القناة"); wait("تعليقات الطلاب"); shot("25e_channel_edit")
        click("تعليقات الطلاب"); click("حفظ")
        rule.waitUntil(20000) { puts.toList().any { it.first == "records/r6/nc" && it.second == "\"1\"" } }
    }

    @Test fun duetDarkStudent() {
        host(student, dark = true); tab("الدرجات"); wait("92"); shot("d2_grades_dark")
        tab("المزيد"); click("الغيابات"); wait("غياب يوم"); shot("d3_absence_dark")
        tab("المزيد"); click("صفحة المدرسة"); wait("طالب ·"); shot("d4_school_dark")
    }

    @Test fun duetDarkDms() {
        host(student, dark = true); click("المحادثات"); click("رسالة جديدة"); wait("سعد كريم جاسم"); shot("d1_dm_list_dark")
    }

    @Test fun duetDarkElearn() {
        host(student, dark = true); wait("الدراسة الإلكترونية"); click("الدراسة الإلكترونية"); wait("كروب صفك"); shot("d5_elearn_dark")
    }

    @Test fun channelStudentMute() {
        host(student); click("المحادثات"); click("قناة الرياضيات"); wait("واجب اليوم"); shot("25f_channel_student")
        click("كتم إشعارات القناة")
        rule.waitUntil(20000) { puts.toList().any { it.first == "records/r6/mu/u111" } }
    }

    @Test fun channelJoin() {
        host(parent); click("المحادثات"); wait("قناة الرياضيات"); shot("24_chats_with_channels")
        click("قناة الرياضيات"); wait("واجب اليوم"); shot("25_channel")
        click("انضمام للقناة")
        rule.waitUntil(20000) { puts.any { it.first == "records/r6/m/u555" } }
    }

    /** خط كبير مثل موبايل المستخدم: أسماء الصفوف لازم تطلع كاملة */
    @Config(qualifiers = "w360dp-h780dp-xxhdpi", fontScale = 1.3f)
    @Test fun bigFontGrades() {
        host(null); click("المرحلة المتوسطة"); click("طالب"); wait("الثالث"); shot("60_bigfont_student")
        rule.onAllNodesWithText("الثالث").assertCountEquals(1)
        rule.onAllNodesWithText("متوسط").assertCountEquals(3)
    }

    @Test fun darkChannelAndProfile() {
        host(student, dark = true); tab("المحادثات"); click("قناة الرياضيات"); wait("واجب اليوم"); shot("52_dark_channel")
    }

    @Test fun darkHome() { host(student, dark = true); wait("حصص اليوم"); shot("50_dark_home") }

    @Suppress("FunctionName") private fun Espresso_back() { androidx.test.espresso.Espresso.pressBack(); rule.waitForIdle() }

    @Test fun channelImageOpensAndReacts() {
        host(student); click("المحادثات"); click("قناة الرياضيات"); wait("واجب اليوم")
        rule.waitUntil(15000) { rule.onAllNodesWithContentDescription("صورة").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithContentDescription("صورة")[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.waitUntil(15000) { rule.onAllNodesWithContentDescription("إغلاق").fetchSemanticsNodes().isNotEmpty() }
        shot("50_viewer")
        rule.onAllNodesWithContentDescription("إغلاق")[0].performClick()
        rule.onAllNodesWithContentDescription("تفاعل")[0].performClick(); rule.waitForIdle(); rule.onAllNodesWithContentDescription("تفاعل 2")[0].performClick()
        rule.waitUntil(15000) { puts.any { it.first.contains("/rx/u") && it.second == "2" } }
        shot("51_reacted")
    }

    @Test fun arabicCounts() {
        assertEquals("1 عضو", cnt(1, "عضو", "أعضاء")); assertEquals("3 أعضاء", cnt(3, "عضو", "أعضاء")); assertEquals("10 أعضاء", cnt(10, "عضو", "أعضاء")); assertEquals("25 عضو", cnt(25, "عضو", "أعضاء"))
        val old = java.util.Locale.getDefault(); java.util.Locale.setDefault(java.util.Locale("ar"))
        try {
            val c = java.util.Calendar.getInstance().apply { set(2026, 11, 4, 13, 5) }
            assertEquals("4 كانون الأول 2026", fmtDate(c.timeInMillis)); assertEquals("1:05 م", fmtTime(c.timeInMillis)); assertEquals("الجمعة، 4 كانون الأول", fmtDayMonth(c.timeInMillis))
            assertEquals("2:07", "%d:%02d".format(java.util.Locale.US, 2, 7))
        } finally { java.util.Locale.setDefault(old) }
    }

    @Test fun liveChatEventsAndEmoji() {
        val m = JSONObject()
        ChatApi.applyEvent(m, "put", "/", JSONObject("""{"m1":{"id":1,"u":"5","n":"أ","ts":1,"t":"هلا"},"mT5":{"c":"t","ts":0}}"""))
        assertEquals(1, ChatApi.parseAll(m).size)
        ChatApi.applyEvent(m, "put", "/m2", JSONObject("""{"id":2,"u":"6","n":"ب","ts":2,"t":"😂😂"}"""))
        ChatApi.applyEvent(m, "patch", "/m1", JSONObject("""{"t":"معدلة"}"""))
        ChatApi.applyEvent(m, "put", "/m2/dl", 1)
        val l = ChatApi.parseAll(m)
        assertEquals(listOf("معدلة", "😂😂"), l.map { it.text }); assertTrue(l[1].deleted)
        ChatApi.applyEvent(m, "put", "/m1", null); assertEquals(1, ChatApi.parseAll(m).size)
        assertTrue(Emoji.only("😂😂")); assertTrue(!Emoji.only("هلا 😂")); assertTrue(Emoji.has("هلا 😂")); assertEquals(2, Emoji.count("👍🏻❤️"))
    }

    @Test fun pbkdf2MatchesStandard() {
        // متجه اختبار PBKDF2-HMAC-SHA256 المعروف ("password","salt",1)
        assertEquals("120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b", AdminAuth.pbkdf2("password", "73616c74", 1))
    }

    @Test fun adminLoginAndManage() {
        host(null); tab("الإدارة"); shot("30_admin_login")
        val f = rule.onAllNodes(hasSetTextAction())
        f[0].performTextInput("test@school.iq"); f[1].performTextInput("wrong")
        click("دخول"); wait("غير صحيحة")
        f[1].performTextClearance(); f[1].performTextInput("secret123")
        click("دخول"); wait("إدارة المدرسة"); shot("31_admin_home")
        repeat(5) { if (rule.onAllNodesWithText("لوحة الإدارة").fetchSemanticsNodes().isEmpty()) { Thread.sleep(500); tab("الإدارة") } }
        wait("لوحة الإدارة"); shot("32_admin_panel")
        click("الطلاب"); click("الثالث"); wait("حيدر علي حسين"); shot("33_admin_students")
        click("إضافة طالب"); wait("إضافة طالب ·")
        rule.onAllNodes(hasSetTextAction())[1].let { } // الحقول داخل النافذة
        val ff = rule.onAllNodes(hasSetTextAction()); ff[ff.fetchSemanticsNodes().size - 3].performTextInput("كرار حيدر مرزه")
        shot("34_admin_add_student")
        click("إضافة"); rule.waitUntil(20000) { puts.any { it.first == "school/students" } }
        val body = puts.last { it.first == "school/students" }.second
        assertTrue(body.contains("كرار حيدر مرزه") && body.contains("حيدر علي حسين"))
    }

    private val admin = Account(JSONObject("""{"role":"admin","name":"إدارة المدرسة","createdAt":"admin","arole":"school","stage":"mid","cv":5,"email":"test@school.iq"}"""))

    @Test fun chatDesignAndReply() {
        host(student); click("المحادثات"); click("كروب الثالث متوسط"); wait("شرح الدرس"); shot("80_chat_group")
        rule.onNodeWithText("الصفحة كم", substring = true).performTouchInput { longClick() }
        click("رد"); wait("رد على محمد"); shot("81_chat_reply_bar")
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("صفحة 45")
        rule.onNodeWithContentDescription("إرسال").performClick()
        rule.waitUntil(20000) { puts.any { it.first.startsWith("chat/g3/m") && it.second.contains("\"rp\"") } }
        val m = JSONObject(puts.first { it.first.startsWith("chat/g3/m") && it.second.contains("\"rp\"") }.second)
        assertEquals(11L, m.getJSONObject("rp").getLong("id")); assertEquals("محمد كاظم جواد", m.getJSONObject("rp").getString("n"))
        wait("صفحة 45"); shot("82_chat_replied")
        click("اضغط لمعلومات الكروب"); wait("مرشد الصف"); shot("83_group_info")
        click("الروابط ("); wait("youtube.com/watch"); shot("84_group_links")
    }

    @Test fun deletedHiddenAndProfile() {
        host(student); click("المحادثات"); click("كروب الثالث متوسط"); wait("شكراً أستاذ")
        rule.onAllNodesWithText("شكراً أستاذ", substring = true)[0].performTouchInput { longClick() }
        click("حذف الرسالة"); wait("حذف هذه الرسالة"); click("حذف")
        rule.waitUntil(20000) { rule.onAllNodesWithText("شكراً أستاذ", substring = true).fetchSemanticsNodes().isEmpty() }
        assertTrue(rule.onAllNodesWithText("تم حذف", substring = true).fetchSemanticsNodes().isEmpty())
        // إرسال رسالة بعد الحذف (كان يطلّع من التطبيق)
        assertTrue(rule.onAllNodesWithContentDescription("تسجيل صوت").fetchSemanticsNodes().isEmpty())
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("رسالة بعد الحذف")
        rule.onNodeWithContentDescription("إرسال").performClick()
        wait("رسالة بعد الحذف")
        rule.onAllNodesWithText("محمد كاظم جواد")[0].performClick()
        wait("المستوى بالمدرسة"); wait("متفوق"); shot("90_user_profile")
        click("مشاركة الحساب"); wait("إرسال للكروب"); shot("91_share_sheet"); click("إرسال للكروب")
        rule.waitUntil(20000) { puts.toList().any { it.first.startsWith("chat/g3/m") && it.second.contains("\"pf\"") } }
        wait("تم إرسال الحساب")
        click("مراسلة"); wait("محادثة خاصة"); shot("92_dm_from_profile")
    }

    @Test fun voiceCallScreens() {
        host(student); click("المحادثات"); click("رسالة جديدة"); wait("سعد كريم جاسم"); click("سعد كريم جاسم"); wait("لا توجد رسائل بعد"); shot("93_dm_header_call")
        assertTrue(rule.onAllNodesWithContentDescription("تسجيل صوت").fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithContentDescription("اتصال صوتي").performClick()
        wait("يرن"); shot("94_call_out")
        rule.waitUntil(20000) { puts.toList().any { it.second.contains("\"c\":\"cr\"") } }
        rule.onNodeWithContentDescription("إنهاء").performClick(); wait("تم الإلغاء")
        rule.waitUntil(20000) { puts.toList().any { it.second.contains("\"c\":\"ce\"") } }
        rule.waitUntil(8000) { !Call.active }
        rule.runOnIdle { Call.incoming("d111~901", "سعد كريم جاسم", "901", 777L) }
        wait("مكالمة صوتية واردة"); shot("95_call_in")
        rule.onNodeWithContentDescription("رفض").performClick(); rule.waitUntil(20000) { puts.toList().any { it.second.contains("\"c\":\"cd\"") } }
        rule.waitUntil(8000) { !Call.active }
    }

    @Test fun chatDesignDark() {
        host(student, dark = true); tab("المحادثات"); wait("كروب الثالث متوسط"); click("كروب الثالث متوسط"); wait("شرح الدرس"); shot("85_chat_group_dark")
    }

    @Test fun chatDm() {
        host(student); click("المحادثات"); click("رسالة جديدة"); wait("سعد كريم جاسم"); click("سعد كريم جاسم"); wait("لا توجد رسائل بعد"); shot("86_chat_dm_empty")
    }

    @Test fun linksParse() {
        val l = Links.find("شوف www.google.com و https://x.iq/a?b=1، وقناة n.m/math3.")
        assertEquals(listOf("www.google.com", "https://x.iq/a?b=1", "n.m/math3"), l.map { it.second })
    }

    @Test fun adminBackup() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(admin)
        tab("الإدارة"); click("النسخة الاحتياطية"); wait("تشمل النسخة"); shot("89c_admin_backup")
        val n = puts.size; click("حفظ ومشاركة النسخة"); wait("تم تجهيز النسخة")
        assertEquals(n, puts.size)   // قراءة فقط
    }

    @Test fun adminChannels() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(admin)
        tab("الإدارة"); click("قنوات المواد"); wait("قناة الرياضيات"); shot("89_admin_channels")
        click("إيقاف مؤقت")
        rule.waitUntil(20000) { puts.toList().any { it.first == "records/r6/ps" && it.second == "\"1\"" } }
        wait("موقوفة"); click("توثيق ✔")
        rule.waitUntil(20000) { puts.toList().any { it.first == "records/r6/vf" } }
        shot("89b_admin_channels_done")
    }

    @Test fun adminGroupEditAndStage() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(admin)
        click("القسم الإعدادي"); wait("الرابع"); shot("87_admin_stage_prep"); assertEquals("prep", Store.session(ctx())?.o?.optString("stage"))
        tab("الإدارة")
        click("القسم المتوسط"); click("الكروبات"); wait("اختر الكروب"); click("كروب الثالث متوسط"); wait("أرقام التواصل"); shot("88_group_edit")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("رابط تلكرام: t.me/alfarabi ")
        click("حفظ التعديلات")
        rule.waitUntil(20000) { puts.toList().any { it.first == "school/groups/3/links" && it.second.contains("youtube.com") } }
        assertTrue(puts.toList().any { it.first == "school/groups/3/desc" && it.second.contains("alfarabi ") })
        assertTrue(puts.toList().any { it.first == "school/groups/3/phones" && it.second.contains("07701234567") })
        wait("تم حفظ معلومات الكروب"); shot("89_group_saved")
    }

    @Test fun adminScheduleAndStatus() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(admin)
        tab("الإدارة"); click("الجدول الأسبوعي"); click("الثالث"); wait("حفظ جدول"); shot("35_admin_sched")
        click("حفظ جدول الأحد"); rule.waitUntil(20000) { puts.any { it.first == "school/schedule/3/days/الأحد" } }
        assertTrue(puts.last { it.first == "school/schedule/3/days/الأحد" }.second.contains("رياضيات"))
        rule.runOnIdle { }
    }

    @Test fun adminSchoolPosts() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(admin)
        tab("الإدارة"); click("منشورات المدرسة"); wait("المنشورات ("); shot("63_admin_posts")
        click("منشور جديد"); wait("المعرض"); shot("66_composer_pick")
        click("منشور نصي"); wait("A+")
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("رحلة مدرسية يوم الخميس")
        click("A+"); shot("67_composer_text")
        click("نشر")
        rule.waitUntil(20000) { puts.any { it.first.startsWith("records/r") && it.second.contains("رحلة مدرسية") && it.second.contains("\"tp\"") } }
        wait("تم النشر"); shot("68_composer_done")
    }

    @Test fun adminRecordsAndAnns() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(admin)
        tab("الإدارة"); click("درجات الامتحانات"); click("الثالث"); wait("92"); shot("36_admin_grades")
    }

    @Test fun schoolPageFacebook() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(admin)
        tab("المدرسة"); wait("التفاصيل"); wait("اكتب شي للطلاب"); shot("60_school_admin")
        click("حول"); wait("نظرة عامة"); shot("61_school_about")
        click("الصور"); shot("62_school_photos")
    }

    @Test fun handoutsAndPoll() {
        Store.refreshSchool(ctx()); Store.refreshRecs(ctx()); host(student)
        click("الملازم"); wait("ملزمة الرياضيات الشاملة"); shot("37_handouts")
    }

    @Test fun studentVotesInPoll() {
        Store.refreshSchool(ctx()); host(student)
        tab("المحادثات"); click("كروب الثالث متوسط"); wait("متى تفضّلون"); shot("38_poll")
        click("الثلاثاء"); rule.waitUntil(20000) { puts.any { it.first.startsWith("votes/g3/m4/u111") } }
        assertEquals("1", puts.last { it.first.startsWith("votes/g3/m4/u111") }.second)
    }

    @Test fun studentDirectMessages() {
        Store.refreshSchool(ctx()); host(student)
        tab("المحادثات"); click("رسالة جديدة"); wait("إدارة المدرسة"); wait("سعد كريم جاسم"); shot("39_dm_list")
    }
}
