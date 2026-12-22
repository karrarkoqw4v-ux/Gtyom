package com.alfarabi.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/* =====================================================================
   دخول الإدارة: نفس حسابات الويب (config/creds) ونفس التشفير PBKDF2-SHA256
   ===================================================================== */
object AdminAuth {
    class Cred(val label: String, val e: String, val s: String, val h: String, val it: Int, val ts: Long)
    private val ORDER = listOf("school", "admin", "maint")
    private val DEF = mapOf(
        "school" to Cred("حساب الإدارة", "pallw@sooail.com", "222ea943f836372e310cc86cecbaebd2", "5af3ef8e923150b50868fb76176aaa1ec7528f84dac47a8829904017ec1e6b29", 210000, 0),
        "admin" to Cred("حساب الأدمن", "tooui@sooail.com", "fec61e42b35aca9f208fd6edd48e3188", "568d8a7156c7bd32061ef0b4f32a9077a7da5e89152914095772623e3228c0e7", 210000, 0),
        "maint" to Cred("حساب الصيانة", "asso@sooail.com", "1fda0285df7adb98a8b8b83b2115a4cc", "e8a3e7b171aed10c196db3d21284b2d27ad14da0a3b16ce5ac11b7b1e716c969", 210000, 0)
    )

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    /** PBKDF2-HMAC-SHA256 (32 بايت) بنفس نتيجة crypto.subtle بالويب */
    fun pbkdf2(pw: String, saltHex: String, iters: Int): String {
        val mac = Mac.getInstance("HmacSHA256"); mac.init(SecretKeySpec(pw.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val salt = unhex(saltHex)
        mac.update(salt); mac.update(byteArrayOf(0, 0, 0, 1))
        var u = mac.doFinal(); val t = u.copyOf()
        for (i in 1 until iters) { u = mac.doFinal(u); for (j in t.indices) t[j] = (t[j].toInt() xor u[j].toInt()).toByte() }
        return hex(t)
    }

    fun creds(c: Context): Map<String, Cred> {
        val out = HashMap(DEF)
        Net.obj(Net.get(c, "config/creds"))?.let { x ->
            for (k in ORDER) x.optJSONObject(k)?.let { v ->
                if (v.optString("h").isNotEmpty() && v.optString("s").isNotEmpty() && v.optString("e").isNotEmpty())
                    out[k] = Cred(DEF[k]!!.label, v.optString("e").lowercase(), v.optString("s"), v.optString("h"), v.optInt("it", 210000), v.optLong("ts"))
            }
        }
        return out
    }

    class R(val acc: Account? = null, val err: String = "")

    fun login(c: Context, email: String, pw: String, stage: String): R {
        val p = Store.prefs(c); val until = p.getLong("adm_lock_u", 0)
        if (until > System.currentTimeMillis()) return R(err = "محاولات كثيرة خاطئة، انتظر ${(until - System.currentTimeMillis()) / 1000 + 1} ثانية")
        val em = email.trim().lowercase()
        if (em.isEmpty() || pw.isEmpty()) return R(err = "اكتب البريد الإلكتروني وكلمة السر")
        if (Net.base(c) == null) return R(err = "تعذّر الاتصال بقاعدة المدرسة، تأكد من الإنترنت")
        val cr = creds(c)
        val role = ORDER.firstOrNull { cr[it]!!.e == em }
        val ok = role != null && cr[role]!!.let { pbkdf2(pw, it.s, it.it) == it.h }
        if (!ok) {
            val n = p.getInt("adm_lock_n", 0) + 1
            p.edit().putInt("adm_lock_n", n).apply()
            if (n >= 5) p.edit().putLong("adm_lock_u", System.currentTimeMillis() + 60000L * minOf(10, n - 4)).apply()
            return R(err = "البريد الإلكتروني أو كلمة السر غير صحيحة")
        }
        p.edit().remove("adm_lock_n").remove("adm_lock_u").apply()
        val acc = JSONObject().put("role", "admin").put("name", "إدارة المدرسة").put("createdAt", "admin").put("arole", role)
            .put("stage", stage).put("cv", cr[role]!!.ts).put("email", em)
        val a = Account(acc); Store.saveSession(c, a); return R(a)
    }

    /** إذا تغيّرت بيانات الحساب من جهاز ثاني: يطلع من الجلسة (نفس حماية الويب) */
    fun stillValid(c: Context, a: Account): Boolean {
        if (Net.get(c, "config/creds") == null) return true
        val cr = creds(c)[a.o.optString("arole")] ?: return false
        return cr.ts == a.o.optLong("cv")
    }

    fun changePassword(c: Context, a: Account, current: String, email: String, newPw: String): String? {
        val role = a.o.optString("arole"); val cr = creds(c); val me = cr[role] ?: return "حساب غير معروف"
        val em = email.trim().lowercase()
        if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(em)) return "صيغة البريد الإلكتروني غير صحيحة"
        if (newPw.isNotEmpty() && newPw.length < 6) return "كلمة السر الجديدة لازم تكون 6 خانات أو أكثر"
        if (cr.any { it.key != role && it.value.e == em }) return "هذا البريد مستخدم لحساب آخر"
        if (pbkdf2(current, me.s, me.it) != me.h) return "كلمة السر الحالية غير صحيحة"
        val salt = if (newPw.isNotEmpty()) ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) } else me.s
        val h = if (newPw.isNotEmpty()) pbkdf2(newPw, salt, 210000) else me.h
        val ts = System.currentTimeMillis()
        val rec = JSONObject().put("e", em).put("s", salt).put("h", h).put("it", if (newPw.isNotEmpty()) 210000 else me.it).put("ts", ts)
        if (!Net.put(c, "config/creds/$role", rec.toString())) return "تعذّر الحفظ، تأكد من الاتصال"
        a.o.put("cv", ts).put("email", em); Store.saveSession(c, a)
        return null
    }
}

val Account.stageGrades: List<String> get() {
    val base = if (o.optString("stage") == "prep" || (o.optString("stage").isEmpty() && grade.take(1).let { it == "4" || it == "5" })) PREP else MID
    // المدرس اللي عنده صفوف إضافية (xg) من مرحلة ثانية تنضاف كروباتها وطلابها
    val xg = if (role == "teacher") o.optString("xg").split(",").map { it.trim() }.filter { it in MID || it in PREP } else emptyList()
    return (base + xg).distinct().sortedBy { it }
}

/* =====================================================================
   الكتابة على بيانات المدرسة: نقرأ آخر نسخة من الحقل ونعدّل ونرجعه (نفس مسارات الويب)
   ===================================================================== */
object AdminApi {
    fun arr(c: Context, path: String): JSONArray? {
        val t = Net.get(c, path) ?: return null
        if (t == "null") return JSONArray()
        return JSONArray(Net.list(try { if (t.trim().startsWith("[")) JSONArray(t) else JSONObject(t) } catch (_: Throwable) { return null }))
    }
    fun save(c: Context, path: String, v: Any): Boolean { val ok = Net.put(c, path, if (v is String) Net.str(v) else v.toString()); if (ok) Store.refreshSchool(c); return ok }

    /** يعدّل قائمة (طلاب/مدرسين/إعلانات) بأمان: يجلبها من الخادم ثم يطبق التعديل */
    fun editList(c: Context, path: String, f: (MutableList<JSONObject>) -> String?): String? {
        val a = arr(c, path) ?: return "تعذّر الاتصال، تأكد من الإنترنت"
        val l = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.toMutableList()
        f(l)?.let { return it }
        return if (save(c, path, JSONArray(l))) null else "ما انحفظ، تأكد من الإنترنت"
    }

    fun digits(n: Int): String { val d = (0..9).toMutableList(); return (1..n).joinToString("") { d.removeAt((Math.random() * d.size).toInt()).toString() } }
    fun idTaken(id: String, skip: String = ""): Boolean {
        val s = Store.school ?: return false
        return (s.students.map { it.accountId } + s.teachers.map { it.accountId }).any { it.uppercase() == id.uppercase() && it.uppercase() != skip.uppercase() }
    }
    fun newId(prefix: String, n: Int): String { var id: String; var t = 0; do { id = prefix + digits(n); t++ } while (idTaken(id) && t < 500); return id }
    val PREFIX = mapOf("1" to "S", "2" to "B", "3" to "G", "4" to "V", "5" to "D")
}

/* ===================== شاشة دخول الإدارة ===================== */
@Composable
fun AdminLogin(stage0: String, back: () -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var em by remember { mutableStateOf("") }; var pw by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(if (stage0 == "prep") "prep" else "mid") }
    var busy by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }
    PageHead("دخول الإدارة", "خاص بإدارة المدرسة فقط", back)
    Glass(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(em, { em = it }, "البريد الإلكتروني", Ic.user, kb = KeyboardType.Email)
            Field(pw, { pw = it }, "كلمة السر", Ic.lock, password = true)
            T("القسم", 14.sp, FontWeight.Bold, P.tx2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ChipFill("المتوسطة", stage == "mid") { stage = "mid" } }
                Box(Modifier.weight(1f)) { ChipFill("الإعدادية", stage == "prep") { stage = "prep" } }
            }
        }
    }
    Msg(msg)
    PrimaryBtn("دخول", busy = busy) {
        if (busy) return@PrimaryBtn
        busy = true; msg = ""
        scope.launch { val r = withContext(Dispatchers.Default) { AdminAuth.login(c, em, pw, stage) }; busy = false; if (r.acc != null) onIn(r.acc) else msg = r.err }
    }
}

/* ===================== الرئيسية ولوحة الإدارة ===================== */
fun adminItems(a: Account) = listOf(
    Triple("الطلاب", Ic.users, "ad_st"), Triple("المدرّسين", Ic.teacher, "ad_te"), Triple("الحسابات النشطة والموقوفة", Ic.lock2, "ad_status"),
    Triple("الجدول الأسبوعي", Ic.cal, "ad_sched"), Triple("الإعلانات المدرسية", Ic.mega, "ad_ann"), Triple("العطل والدوام", Ic.cal, "ad_days"),
    Triple("درجات الامتحانات", Ic.star, "ad_rec:g"), Triple("غيابات الطلبة", Ic.absent, "ad_rec:a"), Triple("تحاضير الدروس", Ic.clip, "ad_rec:lp"),
    Triple("الملازم", Ic.file, "handouts"), Triple("الأسئلة الوزارية", Ic.book, "ministry"), Triple("توثيق حسابات المدرسين", Ic.badge, "ad_ver"),
    Triple("حسابات المستخدمين", Ic.id, "ad_acc"), Triple("صفحة المدرسة", Ic.school, "ad_page"), Triple("منشورات المدرسة", Ic.image, "ad_posts"), Triple("الكروبات (الصورة والوصف والروابط)", Ic.users, "ad_groups"), Triple("قنوات المواد", Ic.channel, "ad_ch"), Triple("بلاغات الطلبة", Ic.shield, "reports"), Triple("مستوى الطلاب", Ic.star, "ad_level"), Triple("النسخة الاحتياطية", Ic.down, "ad_backup"), Triple("بيانات دخول الإدارة", Ic.key, "ad_pass")
)

/** حساب إدارة واحد للقسمين: التبديل بين المتوسطة والإعدادية بدون تسجيل خروج */
object Stage { var v by mutableIntStateOf(0) }

@Composable
fun StageSwitch(a: Account) {
    val c = LocalContext.current; val p = P; Stage.v.let { }
    val cur = if (a.o.optString("stage") == "prep") "prep" else "mid"
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(20.dp)).padding(4.dp)) {
        listOf("mid" to "القسم المتوسط", "prep" to "القسم الإعدادي").forEach { (k, l) ->
            Box(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).then(if (cur == k) Modifier.background(p.accB) else Modifier)
                .tap { if (cur != k) { a.o.put("stage", k); Store.saveSession(c, a); Store.prefs(c).edit().putString("stage", k).apply(); Stage.v++ } }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                T(l, 14.5.sp, FontWeight.ExtraBold, if (cur == k) Color.White else p.tx2)
            }
        }
    }
}

@Composable
fun AdminHome(a: Account, nav: Nav) {
    Stage.v.let { }
    val s = Store.school; val g = a.stageGrades
    Scroll {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Badge(Ic.shield, Tints[0].first, Tints[0].second, 46.dp); Spacer(Modifier.weight(1f))
        }
        Column {
            T(greet(), 32.sp, FontWeight.ExtraBold, lh = 42.sp)
            T("إدارة المدرسة", 32.sp, FontWeight.ExtraBold, P.acc, lh = 42.sp)
            T(todayName() + " · " + (if (a.o.optString("stage") == "prep") "القسم الإعدادي" else "القسم المتوسط"), 15.sp, FontWeight.SemiBold, P.tx2)
        }
        StageSwitch(a)
        UpdateCard(auto = true)
        val st = s?.students?.filter { x -> g.any { Match.gradeEq(x.grade, it) } } ?: emptyList()
        val te = s?.teachers?.filter { x -> g.any { Match.gradeEq(x.grade, it) } } ?: emptyList()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Triple("${st.size}", "طالب", "ad_st"), Triple("${te.size}", "مدرّس", "ad_te"), Triple("${st.count { it.stopped } + te.count { it.stopped }}", "موقوف", "ad_status")).forEach { (n, l, r) ->
                Glass(Modifier.weight(1f), pad = 12.dp, onClick = { nav.go(Route(r)) }) { T(n, 26.sp, FontWeight.ExtraBold, P.acc); T(l, 14.sp, FontWeight.Bold, P.tx2) }
            }
        }
        g.forEach { gr ->
            val n = st.count { Match.gradeEq(it.grade, gr) }
            Glass(Modifier.fillMaxWidth(), pad = 14.dp, onClick = { nav.go(Route("room", gr, ChatApi.roomName(gr))) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(Ic.users, Tints[(gr.toIntOrNull() ?: 0) % Tints.size].first, Tints[(gr.toIntOrNull() ?: 0) % Tints.size].second, 40.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { T(gradeName(gr), 16.sp, FontWeight.ExtraBold); T(cnt(n, "طالب", "طلاب") + " · كروب الصف", 13.sp, FontWeight.SemiBold, P.tx2) }
                    Icon(Ic.chev, null, tint = P.tx3, modifier = Modifier.size(18.dp))
                }
            }
        }
        T("اختصارات", 19.sp, FontWeight.ExtraBold)
        adminItems(a).take(6).chunked(2).forEachIndexed { ri, row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { ci, t ->
                    val ti = Tints[(ri * 2 + ci) % Tints.size]
                    Glass(Modifier.weight(1f).fillMaxHeight().heightIn(min = 112.dp), pad = 14.dp, onClick = { nav.go(Route(t.third)) }) {
                        Badge(t.second, ti.first, ti.second, 42.dp); Spacer(Modifier.height(12.dp)); T(t.first, 15.sp, FontWeight.ExtraBold)
                    }
                }
            }
        }
        listOf(Triple("الإدارة", Ic.shield, "manage"), Triple("المحادثات", Ic.chat, "chats"), Triple("المدرسة", Ic.school, "school"), Triple("المزيد", Ic.grid, "more")).chunked(2).forEachIndexed { ri, row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { ci, t ->
                    val ti = Tints[(ri * 2 + ci + 3) % Tints.size]
                    Glass(Modifier.weight(1f).fillMaxHeight().heightIn(min = 96.dp), pad = 14.dp, onClick = { nav.go(Route(t.third)) }) {
                        Badge(t.second, ti.first, ti.second, 42.dp); Spacer(Modifier.height(10.dp)); T(t.first, 15.sp, FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPanel(a: Account, nav: Nav, back: (() -> Unit)?) {
    Scroll {
        Stage.v.let { }
        PageHead("لوحة الإدارة", if (a.o.optString("stage") == "prep") "القسم الإعدادي" else "القسم المتوسط", back)
        StageSwitch(a)
        val byKey = adminItems(a).associateBy { it.third }
        val secs = listOf(
            "الأشخاص والحسابات" to listOf("ad_st", "ad_te", "ad_acc", "ad_status", "ad_ver", "ad_level"),
            "الدراسة والجداول" to listOf("ad_sched", "ad_days", "ad_rec:g", "ad_rec:a", "ad_rec:lp", "handouts", "ministry"),
            "المحتوى والتواصل" to listOf("ad_ann", "ad_page", "ad_posts", "ad_groups", "ad_ch", "reports"),
            "النظام" to listOf("ad_backup", "ad_pass"))
        var n = 0
        secs.forEach { (title, keys) ->
            T(title, 17.sp, FontWeight.ExtraBold, P.tx2)
            ButtonList(keys.mapNotNull { byKey[it] }.map { t -> Row3(t.first, t.second, n++) { nav.go(Route(t.third)) } })
        }
    }
}

/** شرائح اختيار الصف ضمن قسم الإدارة */
@Composable
fun StageChips(a: Account, sel: String, onPick: (String) -> Unit) = GradePick(sel, a.stageGrades, onPick)

/* ===================== الطلاب والمدرّسين ===================== */
@Composable
fun AdminPeople(a: Account, teachers: Boolean, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var g by remember { mutableStateOf(a.stageGrades.first()) }
    var q by remember { mutableStateOf("") }; var tick by remember { mutableIntStateOf(0) }
    var edit by remember { mutableStateOf<JSONObject?>(null) }; var adding by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    tick.let { }
    val s = Store.school
    data class P2(val name: String, val id: String, val pw: String, val sub: String, val stopped: Boolean)
    val all = if (teachers) s?.teachers?.filter { Match.gradeEq(it.grade, g) || it.grade == g }?.map { P2(it.name, it.accountId, "", it.subject, it.stopped) }
              else s?.students?.filter { Match.gradeEq(it.grade, g) || it.grade == g }?.map { P2(it.name, it.accountId, it.password, "", it.stopped) }
    val list = (all ?: emptyList()).filter { q.isBlank() || Match.norm(it.name).contains(Match.norm(q)) || it.id.contains(q.trim().uppercase()) }.sortedBy { it.name }
    fun del(x: P2) {
        scope.launch {
                            val e = withContext(Dispatchers.IO) { AdminApi.editList(c, if (teachers) "school/teachers" else "school/students") { l -> l.removeAll { it.optString("accountId").uppercase() == x.id.uppercase() && Match.norm(it.optString("name")) == Match.norm(x.name) }; null } }
                            msg = e ?: "تم الحذف"; tick++
                        }
    }
    Box(Modifier.fillMaxSize()) {
    Scroll {
        BigHead(if (teachers) "المدرّسين" else "الطلاب", gradeName(g) + " · العدد: ${list.size}", back)
        SearchBar(q, { q = it }, "ابحث بالاسم أو المعرّف")
        StageChips(a, g) { g = it }
        Msg(msg, ok = msg.startsWith("تم"))
        if (list.isEmpty()) Empty(if (teachers) "لا يوجد مدرّسين بهذا الصف" else "لا يوجد طلاب بهذا الصف")
        else Glass(Modifier.fillMaxWidth(), pad = 8.dp) {
            list.forEachIndexed { i, x ->
                ChatListRow(x.name + (if (x.stopped) "  ⛔" else ""), listOf(if (teachers) x.sub else "", "المعرّف: " + x.id).filter { it.isNotEmpty() }.joinToString(" · "), "", 0,
                    avatar = { Avatar("", x.name, 52.dp, logo = false) }, divider = i < list.lastIndex) {
                    edit = JSONObject().put("name", x.name).put("accountId", x.id).put("password", x.pw).put("subject", x.sub); adding = true
                }
            }
        }
        Spacer(Modifier.height(60.dp))
    }
    FabPill(if (teachers) "إضافة مدرّس" else "إضافة طالب", Ic.plus, Modifier.align(Alignment.BottomEnd).padding(start = 18.dp, end = 18.dp, bottom = 96.dp).navigationBarsPadding()) { adding = true; edit = null }
    }
    if (adding) PersonForm(teachers, g, edit, { adding = false }, onDelete = { val e = edit; adding = false; if (e != null) list.firstOrNull { it.id == e.optString("accountId") }?.let { del(it) } }) { m -> adding = false; msg = m; tick++ }
}

@Composable
private fun PersonForm(teachers: Boolean, g: String, old: JSONObject?, dismiss: () -> Unit, onDelete: () -> Unit = {}, done: (String) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    val oldId = old?.optString("accountId") ?: ""
    var name by remember { mutableStateOf(old?.optString("name") ?: "") }
    var id by remember { mutableStateOf(oldId.ifEmpty { if (teachers) AdminApi.newId("M", 4) else AdminApi.newId(AdminApi.PREFIX[g] ?: "S", 3) }) }
    var pw by remember { mutableStateOf(old?.optString("password")?.ifEmpty { null } ?: AdminApi.digits(6)) }
    var sub by remember { mutableStateOf(old?.optString("subject") ?: "") }
    var pick by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    FormSheet((if (old != null) "تعديل " else "إضافة ") + (if (teachers) "مدرّس" else "طالب") + " · " + gradeName(g), dismiss) {
        Field(name, { name = it }, if (teachers) "اسم المدرّس الثلاثي أو الرباعي" else "اسم الطالب الثلاثي أو الرباعي", Ic.user)
        if (teachers) SelectField(sub.ifEmpty { "المادة التي يدرّسها" }, sub.isNotEmpty(), Ic.book) { pick = true }
        Field(id, { id = it.uppercase().trim() }, "معرّف الحساب", Ic.id)
        if (!teachers) Field(pw, { pw = it.trim() }, "كلمة السر", Ic.lock)
        Msg(msg)
        PrimaryBtn(if (old != null) "حفظ التعديل" else "إضافة", busy = busy) {
            val n = name.trim().replace(Regex("\\s+"), " ")
            when {
                n.split(" ").size < 3 -> { msg = "أدخل الاسم الثلاثي أو الرباعي."; return@PrimaryBtn }
                teachers && sub.isBlank() -> { msg = "اختر المادة الدراسية."; return@PrimaryBtn }
                !teachers && !Regex("^[A-Z][A-Z0-9]{3,7}$").matches(id) -> { msg = "المعرّف يبدأ بحرف إنجليزي كبير ويتكون من أحرف وأرقام إنجليزية."; return@PrimaryBtn }
                teachers && id != oldId.uppercase() && !Regex("^M[A-Z0-9]{3,7}$").matches(id) -> { msg = "معرّف المدرّس يبدأ بحرف M."; return@PrimaryBtn }
                AdminApi.idTaken(id, oldId) -> { msg = "معرّف الحساب مستخدم مسبقاً."; return@PrimaryBtn }
                !teachers && pw.isBlank() -> { msg = "اكتب كلمة السر."; return@PrimaryBtn }
            }
            busy = true
            scope.launch {
                val e = withContext(Dispatchers.IO) {
                    AdminApi.editList(c, if (teachers) "school/teachers" else "school/students") { l ->
                        val ix = if (old != null) l.indexOfFirst { it.optString("accountId").uppercase() == oldId.uppercase() } else -1
                        if (l.withIndex().any { (i, x) -> i != ix && Match.norm(x.optString("name")) == Match.norm(n) && x.optString("grade") == g })
                            return@editList if (teachers) "هذا المدرّس موجود مسبقاً لهذا الصف." else "هذا الطالب مسجل مسبقاً في الصف نفسه."
                        val gi = g.toInt(); val dep = if (gi <= 3) "middle" else "prep"
                        if (ix >= 0) { l[ix].put("name", n).put("grade", gi).put("accountId", id).put("department", dep); if (teachers) l[ix].put("subject", sub) else l[ix].put("password", pw) }
                        else l.add(JSONObject().put("name", n).put("grade", gi).put("accountId", id).put("status", "active").put("createdAt", System.currentTimeMillis()).put("department", dep)
                            .apply { if (teachers) put("subject", sub) else put("password", pw) })
                        null
                    }
                }
                busy = false
                if (e != null) msg = e else done((if (old != null) "تم حفظ التعديل: " else "تمت الإضافة: ") + n + " · المعرّف " + id + (if (!teachers) " · كلمة السر " + pw else ""))
            }
        }
        if (old != null) {
            var sure by remember { mutableStateOf(false) }
            T(if (sure) "متأكد؟ اضغط مرة ثانية للحذف" else if (teachers) "حذف المدرّس" else "حذف الطالب", 15.sp, FontWeight.ExtraBold, Color(0xFFE5846A),
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).tap { if (sure) onDelete() else sure = true }.padding(12.dp), androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
    if (pick) PickSheet("مواد " + gradeName(g), subjectsFor(g), sub, { pick = false }) { sub = it; pick = false }
}

/* ===================== الحسابات النشطة / الموقوفة ===================== */
@Composable
fun AdminStatus(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(true) }; var q by remember { mutableStateOf("") }; var tick by remember { mutableIntStateOf(0) }; var msg by remember { mutableStateOf("") }
    tick.let { }
    val g = a.stageGrades; val s = Store.school
    class X(val teacher: Boolean, val name: String, val id: String, val grade: String, val stopped: Boolean)
    val rows = ((s?.students?.map { X(false, it.name, it.accountId, it.grade, it.stopped) } ?: emptyList()) + (s?.teachers?.map { X(true, it.name, it.accountId, it.grade, it.stopped) } ?: emptyList()))
        .filter { x -> g.any { Match.gradeEq(x.grade, it) || x.grade == it } && x.stopped != active }
        .filter { q.isBlank() || Match.norm(it.name).contains(Match.norm(q)) || it.id.contains(q.trim().uppercase()) }
    Scroll {
        PageHead("الحسابات", "إيقاف أو إرجاع حسابات الطلاب والمدرّسين", back)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { ChipFill("النشطة", active) { active = true } }
            Box(Modifier.weight(1f)) { ChipFill("الموقوفة", !active) { active = false } }
        }
        Field(q, { q = it }, "ابحث بالاسم أو المعرّف", Ic.user)
        Msg(msg, ok = msg.startsWith("تم"))
        T("العدد: ${rows.size}", 14.sp, FontWeight.Bold, P.tx2)
        if (rows.isEmpty()) Empty(if (active) "لا توجد حسابات" else "لا توجد حسابات موقوفة")
        rows.forEach { x ->
            Glass(Modifier.fillMaxWidth(), pad = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(x.name, 16.sp, FontWeight.ExtraBold)
                        T((if (x.teacher) "مدرّس" else "طالب") + " · " + gradeName(x.grade) + " · " + x.id, 13.sp, FontWeight.SemiBold, P.tx2)
                    }
                    Box(Modifier.clip(RoundedCornerShape(50)).background(if (active) Color(0x22C0392B) else Color(0x224F9A6A)).tap {
                        scope.launch {
                            val e = withContext(Dispatchers.IO) {
                                AdminApi.editList(c, if (x.teacher) "school/teachers" else "school/students") { l ->
                                    l.firstOrNull { it.optString("accountId").uppercase() == x.id.uppercase() }?.put("status", if (active) "disabled" else "active")?.put("statusChangedAt", System.currentTimeMillis())
                                        ?: return@editList "الحساب غير موجود"
                                    null
                                }
                            }
                            msg = e ?: (if (active) "تم إيقاف حساب " else "تم إرجاع حساب ") + x.name; tick++
                        }
                    }.padding(horizontal = 14.dp, vertical = 8.dp)) { T(if (active) "إيقاف" else "إرجاع", 14.sp, FontWeight.ExtraBold, if (active) Color(0xFFC0392B) else Color(0xFF3E8A5A)) }
                }
            }
        }
    }
}

/* ===================== تعديل الجدول الأسبوعي ===================== */
@Composable
fun AdminSchedule(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var g by remember { mutableStateOf(a.stageGrades.first()) }; var d by remember { mutableStateOf(DAYS5.first()) }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val cur = Store.school?.schedule?.get(g)?.get(d) ?: emptyList()
    val cells = remember(g, d) { mutableStateListOf<String>().apply { addAll(cur); while (size < 6) add("") } }
    Scroll {
        PageHead("الجدول الأسبوعي", gradeName(g), back)
        StageChips(a, g) { g = it; msg = "" }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { DAYS5.take(3).forEach { x -> Box(Modifier.weight(1f)) { ChipFill(x, d == x) { d = x; msg = "" } } } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { DAYS5.drop(3).forEach { x -> Box(Modifier.weight(1f)) { ChipFill(x, d == x) { d = x; msg = "" } } }; Spacer(Modifier.weight(1f)) }
        var pickAt by remember { mutableIntStateOf(-1) }
        cells.forEachIndexed { i, v ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Field(v, { cells[i] = it }, "الحصة ${i + 1}", Ic.book) }
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(P.field).tap { pickAt = i }, contentAlignment = Alignment.Center) { Icon(Ic.down, "اختيار", tint = P.acc, modifier = Modifier.size(20.dp)) }
            }
        }
        if (cells.size < 8) Chip("+ حصة إضافية", false) { cells.add("") }
        Msg(msg, ok = msg.startsWith("تم"))
        PrimaryBtn("حفظ جدول " + d, busy = busy) {
            busy = true
            val list = cells.map { it.trim() }.dropLastWhile { it.isEmpty() }
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    if (Net.get(c, "school/schedule/$g/cls").let { it == null || it == "null" }) Net.put(c, "school/schedule/$g/cls", Net.str(gradeName(g)))
                    AdminApi.save(c, "school/schedule/$g/days/$d", JSONArray((list + List(maxOf(0, 5 - list.size)) { "" })))
                }
                busy = false; msg = if (ok) "تم حفظ جدول $d لـ ${gradeName(g)}" else "ما انحفظ، تأكد من الإنترنت"
            }
        }
        if (pickAt >= 0) PickSheet("مواد " + gradeName(g), subjectsFor(g), cells.getOrElse(pickAt) { "" }, { pickAt = -1 }) { cells[pickAt] = it; pickAt = -1 }
    }
}

/* ===================== الإعلانات ===================== */
@Composable
fun AdminAnns(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf(false) }; var tick by remember { mutableIntStateOf(0) }; var msg by remember { mutableStateOf("") }
    tick.let { }
    Scroll {
        PageHead("الإعلانات المدرسية", "", back)
        AddBtn("نشر إعلان") { form = true }
        Msg(msg, ok = msg.startsWith("تم"))
        val anns = Store.school?.anns ?: emptyList()
        if (anns.isEmpty()) Empty("لا توجد إعلانات")
        anns.forEach { n ->
            Box { AnnCard(n)
                Box(Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(50)).background(P.gl2)) {
                    DelIcon { scope.launch {
                        val e = withContext(Dispatchers.IO) { AdminApi.editList(c, "school/info/announcements") { l -> l.removeAll { it.opt("id")?.toString() == n.id && it.optString("title") == n.title }; null } }
                        msg = e ?: "تم حذف الإعلان"; tick++ } }
                }
            }
        }
    }
    if (form) AnnForm(a, { form = false }) { form = false; msg = "تم نشر الإعلان"; tick++ }
}

@Composable
private fun AnnForm(a: Account, dismiss: () -> Unit, done: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var t by remember { mutableStateOf("") }; var d by remember { mutableStateOf("") }; var target by remember { mutableStateOf("all") }
    var st by remember { mutableStateOf("") }; var img by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var pick by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { img = withContext(Dispatchers.IO) { Media.imageData(c, uri, 700, 65) } ?: "" }
    }
    FormSheet("إعلان جديد", dismiss) {
        Field(t, { t = it }, "عنوان الإعلان", Ic.mega)
        Area(d, { d = it }, "وصف وتفاصيل الإعلان")
        T("لمن الإعلان؟", 14.sp, FontWeight.Bold, P.tx2)
        val opts = listOf("all" to "كل الطلاب") + a.stageGrades.map { it to gradeName(it) } + listOf("student" to "طالب محدد")
        opts.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { (k, l) -> Box(Modifier.weight(1f)) { ChipFill(l, target == k) { target = k } } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
        if (target == "student") SelectField(st.ifEmpty { "اختيار الطالب" }, st.isNotEmpty(), Ic.user) { pick = true }
        if (img.isNotEmpty()) NetImage(img, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(18.dp)))
        Chip(if (img.isEmpty()) "+ إضافة صورة (اختياري)" else "تغيير الصورة", false) { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        Msg(msg)
        PrimaryBtn("نشر الإعلان", busy = busy) {
            if (t.isBlank() || d.isBlank()) { msg = "اكتب عنوان الإعلان والتفاصيل"; return@PrimaryBtn }
            if (target == "student" && st.isBlank()) { msg = "اختر الطالب المستهدف"; return@PrimaryBtn }
            busy = true
            scope.launch {
                val now = System.currentTimeMillis()
                val j = JSONObject().put("id", now).put("title", t.trim()).put("desc", d.trim()).put("image", img).put("target", target).put("student", st)
                    .put("targetLabel", if (target == "student") st else opts.first { it.first == target }.second).put("createdAt", now)
                val e = withContext(Dispatchers.IO) { AdminApi.editList(c, "school/info/announcements") { l -> l.add(j); null } }
                busy = false; if (e == null) done() else msg = e
            }
        }
    }
    if (pick) PickSheet("الطلاب", Store.school?.students?.filter { x -> a.stageGrades.any { Match.gradeEq(x.grade, it) } }?.map { it.name }?.sorted() ?: emptyList(), st, { pick = false }) { st = it; pick = false }
}

/* ===================== العطل والدوام ===================== */
@Composable
fun AdminDays(back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var msg by remember { mutableStateOf("") }
    tick.let { }
    val days = Store.school?.days ?: emptyMap()
    Scroll {
        PageHead("العطل والدوام", "حدد اليوم عطلة حتى لا يظهر جدول ذلك اليوم للطلاب", back)
        Msg(msg, ok = msg.startsWith("تم"))
        DAYS5.forEach { d ->
            val hol = days[d]?.first == "holiday"
            var note by remember(d, tick) { mutableStateOf(days[d]?.second ?: "") }
            Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(d, 18.sp, FontWeight.ExtraBold, if (hol) P.acc else P.tx, Modifier.weight(1f))
                    T(if (hol) "عطلة" else "دوام", 14.sp, FontWeight.Bold, P.tx2); Spacer(Modifier.width(8.dp))
                    Toggle(hol) { v ->
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { AdminApi.save(c, "school/info/schoolDays/$d", JSONObject().put("status", if (v) "holiday" else "work").put("note", note.trim())) }
                            msg = if (ok) "تم حفظ حالة $d" else "ما انحفظ، تأكد من الإنترنت"; tick++
                        }
                    }
                }
                if (hol) { Spacer(Modifier.height(8.dp)); Field(note, { note = it }, "ملاحظة (اختياري) ثم اضغط حفظ", Ic.info)
                    Spacer(Modifier.height(6.dp)); Chip("حفظ الملاحظة", false) { scope.launch {
                        val ok = withContext(Dispatchers.IO) { AdminApi.save(c, "school/info/schoolDays/$d", JSONObject().put("status", "holiday").put("note", note.trim())) }
                        msg = if (ok) "تم حفظ ملاحظة $d" else "ما انحفظ"; tick++ } } }
            }
        }
    }
}

/* ===================== توثيق المدرّسين ===================== */
@Composable
fun AdminVerify(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var msg by remember { mutableStateOf("") }; var days by remember { mutableIntStateOf(7) }
    tick.let { }
    val list = Store.school?.teachers?.filter { x -> a.stageGrades.any { Match.gradeEq(x.grade, it) } }?.sortedBy { it.name } ?: emptyList()
    Scroll {
        PageHead("توثيق الحسابات", "علامة التوثيق تظهر بجانب اسم المدرّس", back)
        T("مدة التوثيق", 14.sp, FontWeight.Bold, P.tx2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("يوم" to 1, "أسبوع" to 7, "شهر" to 30, "سنة" to 365, "دائم" to 0).forEach { (l, n) -> Box(Modifier.weight(1f)) { ChipFill(l, days == n) { days = n } } }
        }
        Msg(msg, ok = msg.startsWith("تم"))
        if (list.isEmpty()) Empty("لا يوجد مدرّسين")
        list.forEach { t ->
            Glass(Modifier.fillMaxWidth(), pad = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { T(t.name + (if (t.ver) " ✔" else ""), 16.sp, FontWeight.ExtraBold, if (t.ver) P.acc else P.tx); T(t.subject + " · " + gradeName(t.grade), 13.sp, FontWeight.SemiBold, P.tx2) }
                    Toggle(t.ver) { v ->
                        scope.launch {
                            val e = withContext(Dispatchers.IO) {
                                AdminApi.editList(c, "school/teachers") { l ->
                                    val x = l.firstOrNull { it.optString("accountId").uppercase() == t.accountId.uppercase() } ?: return@editList "غير موجود"
                                    if (v) x.put("ver", 1).put("vu", if (days == 0) 0 else System.currentTimeMillis() + days * 86400000L) else { x.remove("ver"); x.remove("vu") }
                                    null
                                }
                            }
                            msg = e ?: (if (v) "تم توثيق " else "تمت إزالة توثيق ") + t.name; tick++
                        }
                    }
                }
            }
        }
    }
}

/* ===================== صفحة المدرسة ===================== */
@Composable
fun AdminSchoolPage(back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val s = Store.school
    var name by remember { mutableStateOf(s?.name ?: "") }; var bio by remember { mutableStateOf(s?.bio ?: "") }
    val phones = remember { mutableStateListOf<Pair<String, String>>().apply { s?.let { sc -> sc.phones.forEachIndexed { i, v -> add((sc.phoneLabels.getOrNull(i) ?: "") to v) } } } }
    val links = remember { mutableStateListOf<Pair<String, String>>().apply { addAll(s?.links ?: emptyList()) } }
    var pt by remember { mutableStateOf("") }; var pv by remember { mutableStateOf("") }; var lt by remember { mutableStateOf("") }; var lu by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var cover by remember { mutableStateOf(s?.cover ?: "") }; var loc by remember { mutableStateOf(s?.loc ?: "") }
    val pickLogo = rememberCropPicker(RATIO_SQUARE, 500) { d -> scope.launch { msg = "جاري رفع الصورة..."; val ok = withContext(Dispatchers.IO) { AdminApi.save(c, "school/logo", d) }; msg = if (ok) "تم تغيير صورة المدرسة" else "تعذّر رفع الصورة" } }
    val pickCover = rememberCropPicker(RATIO_COVER, 1280) { d -> scope.launch { msg = "جاري رفع الخلفية..."; val ok = withContext(Dispatchers.IO) { AdminApi.save(c, "school/info/cover", d) }; if (ok) cover = d; msg = if (ok) "تم تغيير خلفية المدرسة" else "تعذّر رفع الخلفية" } }
    Scroll {
        PageHead("صفحة المدرسة", "تعديل الاسم والوصف وأرقام الهاتف والروابط", back)
        Chip("تغيير صورة المدرسة (تختار القياس)", false) { pickLogo() }
        Chip(if (cover.isEmpty()) "إضافة خلفية للمدرسة (تختار القياس)" else "تغيير خلفية المدرسة", false) { pickCover() }
        if (cover.isNotEmpty()) Chip("حذف خلفية المدرسة", false) { scope.launch { val ok = withContext(Dispatchers.IO) { AdminApi.save(c, "school/info/cover", "") }; if (ok) { cover = ""; msg = "تم حذف الخلفية" } } }
        Field(loc, { loc = it }, "عنوان المدرسة", Ic.school)
        Field(name, { name = it }, "اسم المدرسة", Ic.school)
        Area(bio, { bio = it }, "وصف المدرسة")
        T("أرقام الهاتف", 17.sp, FontWeight.ExtraBold)
        phones.forEachIndexed { i, (t, v) -> Glass(Modifier.fillMaxWidth(), pad = 10.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T(t.ifEmpty { "هاتف" }, 15.sp, FontWeight.Bold); T(v, 14.sp, FontWeight.SemiBold, P.tx2) }; DelIcon { phones.removeAt(i) } } } }
        Field(pt, { pt = it }, "اسم الرقم (مثل: الإدارة)", Ic.info); Field(pv, { pv = it }, "الرقم", Ic.phone, kb = KeyboardType.Phone)
        Chip("+ إضافة رقم", false) { if (Regex("^[0-9+\\s]{6,20}$").matches(pv.trim())) { phones.add(pt.trim() to pv.trim()); pt = ""; pv = "" } else msg = "اكتب رقماً صحيحاً" }
        T("الروابط", 17.sp, FontWeight.ExtraBold)
        links.forEachIndexed { i, (t, u) -> Glass(Modifier.fillMaxWidth(), pad = 10.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T(t.ifEmpty { "رابط" }, 15.sp, FontWeight.Bold); T(u, 13.sp, FontWeight.SemiBold, P.tx2, lines = 1) }; DelIcon { links.removeAt(i) } } } }
        Field(lt, { lt = it }, "عنوان الرابط", Ic.info); Field(lu, { lu = it }, "https://...", Ic.info, kb = KeyboardType.Uri)
        Chip("+ إضافة رابط", false) { if (Regex("^https?://\\S+\\.\\S+", RegexOption.IGNORE_CASE).containsMatchIn(lu.trim())) { links.add(lt.trim() to lu.trim()); lt = ""; lu = "" } else msg = "اكتب رابطاً صحيحاً يبدأ بـ https://" }
        Msg(msg, ok = msg.startsWith("تم"))
        PrimaryBtn("حفظ", busy = busy) {
            if (name.trim().length < 3) { msg = "اكتب اسم المدرسة"; return@PrimaryBtn }
            busy = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    Net.put(c, "school/name", Net.str(name.trim())) && Net.put(c, "school/info/bio", Net.str(bio.trim())) && Net.put(c, "school/info/loc", JSONObject().put("t", loc.trim()).toString()) &&
                        Net.put(c, "school/info/phones", JSONArray(phones.map { JSONObject().put("t", it.first).put("v", it.second) }).toString()) &&
                        AdminApi.save(c, "school/info/links", JSONArray(links.map { JSONObject().put("t", it.first).put("u", it.second) }))
                }
                busy = false; msg = if (ok) "تم حفظ صفحة المدرسة" else "ما انحفظ، تأكد من الإنترنت"
            }
        }
    }
}

/* ===================== حسابات المستخدمين ===================== */
@Composable
fun AdminAccounts(a: Account, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var all by remember { mutableStateOf<List<JSONObject>?>(null) }; var role by remember { mutableStateOf("student") }; var q by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { all = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "accounts", timeout = 30000))?.let { o -> o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k)?.put("_k", k) }.toList() } } ?: emptyList() }
    Scroll {
        PageHead("حسابات المستخدمين", "كل من سجّل دخول بالتطبيق", back)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("student" to "الطلاب", "teacher" to "المدرّسين", "parent" to "أولياء الأمور").forEach { (k, l) -> Box(Modifier.weight(1f)) { ChipFill(l, role == k) { role = k } } }
        }
        Field(q, { q = it }, "ابحث بالاسم", Ic.user)
        Msg(msg, ok = msg.startsWith("تم"))
        val l = all
        if (l == null) Empty("جاري التحميل...")
        else {
            val rows = l.filter { it.optString("role") == role && (a.stageGrades.any { g -> Match.gradeEq(it.optString("grade"), g) } || it.optString("grade").isEmpty()) }
                .filter { q.isBlank() || Match.norm(it.optString("name") + " " + it.optString("child")).contains(Match.norm(q)) }.sortedBy { it.optString("name") }
            T("العدد: ${rows.size}", 14.sp, FontWeight.Bold, P.tx2)
            if (rows.isEmpty()) Empty("لا توجد حسابات")
            rows.take(300).forEach { x ->
                val kicked = x.optBoolean("kicked")
                Glass(Modifier.fillMaxWidth(), pad = 12.dp) {
                    T(x.optString("name") + (if (kicked) "  ⛔" else ""), 16.sp, FontWeight.ExtraBold)
                    T(listOf(gradeName(x.optString("grade")), x.optString("subject"), if (x.optString("child").isNotEmpty()) "ولي أمر: " + x.optString("child") else "", x.optString("phone")).filter { it.isNotEmpty() }.joinToString(" · "), 13.sp, FontWeight.SemiBold, P.tx2)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val other = x.opt("createdAt")?.toString() ?: x.optString("name")
                        Chip("مراسلة", false) { nav.go(Route("room", "d" + listOf("admin", other).sorted().joinToString("~"), x.optString("name"))) }
                        Chip(if (kicked) "إرجاع الحساب" else "إيقاف الحساب", false) {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { Net.put(c, "accounts/" + x.optString("_k") + "/kicked", if (kicked) "null" else "true") }
                                if (ok) { if (kicked) x.remove("kicked") else x.put("kicked", true); all = all?.toList(); msg = "تم " + (if (kicked) "إرجاع " else "إيقاف ") + x.optString("name") } else msg = "ما انحفظ"
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ===================== السجلات (درجات/غيابات/تحاضير) لكل الصفوف ===================== */
@Composable
fun AdminRecords(a: Account, kind: String, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var g by remember { mutableStateOf(a.stageGrades.first()) }; var tick by remember { mutableIntStateOf(0) }; var q by remember { mutableStateOf("") }
    tick.let { }
    val title = when (kind) { "g" -> "درجات الامتحانات"; "a" -> "غيابات الطلبة"; else -> "تحاضير الدروس" }
    val list = Store.recs.filter { it.k == kind && (Match.gradeEq(it.s("gr"), g) || it.s("gr") == g) }
        .filter { q.isBlank() || Match.norm(it.s("n") + " " + it.s("title") + " " + it.s("by") + " " + it.s("s")).contains(Match.norm(q)) }
    Scroll {
        PageHead(title, gradeName(g), back)
        StageChips(a, g) { g = it }
        Field(q, { q = it }, "بحث بالطالب أو المدرّس أو المادة", Ic.user)
        T("العدد: ${list.size}", 14.sp, FontWeight.Bold, P.tx2)
        if (list.isEmpty()) Empty("لا توجد سجلات لهذا الصف")
        list.take(200).forEach { r ->
            Glass(Modifier.fillMaxWidth(), pad = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (kind == "g") { Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(P.field), contentAlignment = Alignment.Center) { T(r.s("v"), 18.sp, FontWeight.ExtraBold, P.acc, lines = 1) }; Spacer(Modifier.width(10.dp)) }
                    Column(Modifier.weight(1f)) {
                        T(when (kind) { "lp" -> r.s("title"); else -> r.s("n") }, 16.sp, FontWeight.ExtraBold)
                        T(listOf(r.s("s"), r.s("ex"), if (kind == "a") "يوم " + r.s("d") else "", if (r.s("by").isNotEmpty()) "أ. " + r.s("by") else "", fmtDate(r.ts)).filter { it.isNotBlank() }.joinToString(" · "), 13.sp, FontWeight.SemiBold, P.tx2)
                        if (kind == "lp" && r.s("d").isNotEmpty()) T(r.s("d"), 14.sp, FontWeight.SemiBold, P.tx2, lines = 4)
                    }
                    DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
    }
}

/* ===================== بيانات دخول الإدارة ===================== */
@Composable
fun AdminPassword(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var em by remember { mutableStateOf(a.email) }; var cur by remember { mutableStateOf("") }; var nw by remember { mutableStateOf("") }; var nw2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    Scroll {
        PageHead("بيانات دخول الإدارة", "تغيير البريد أو كلمة السر لحسابك", back)
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(em, { em = it }, "البريد الإلكتروني", Ic.user, kb = KeyboardType.Email)
                Field(nw, { nw = it }, "كلمة السر الجديدة (اتركها فارغة إذا ما تريد تغيّرها)", Ic.lock, password = true)
                Field(nw2, { nw2 = it }, "تأكيد كلمة السر الجديدة", Ic.lock, password = true)
                Field(cur, { cur = it }, "كلمة السر الحالية", Ic.key, password = true)
            }
        }
        Msg(msg, ok = msg.startsWith("تم"))
        PrimaryBtn("حفظ", busy = busy) {
            if (nw != nw2) { msg = "كلمتا السر الجديدتان غير متطابقتين"; return@PrimaryBtn }
            if (cur.isEmpty()) { msg = "اكتب كلمة السر الحالية"; return@PrimaryBtn }
            busy = true
            scope.launch { val e = withContext(Dispatchers.Default) { AdminAuth.changePassword(c, a, cur, em, nw) }; busy = false; msg = e ?: "تم حفظ بيانات الدخول. الأجهزة الثانية راح تطلب تسجيل دخول جديد."; if (e == null) { cur = ""; nw = ""; nw2 = "" } }
        }
    }
}
