package com.alfarabi.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** صفوف المدرس: كل صفوف مرحلته (المتوسطة 1-3، الإعدادية 4-5) مثل النسخة القديمة */
val Account.tGrades: List<String> get() = stageGrades
fun studentsOf(g: String): List<String> = Store.school?.students?.filter { Match.gradeEq(it.grade, g) }?.map { it.name }?.sorted() ?: emptyList()

/** مستويات تقييم الطالب (سجلات k='ev') */
val LV = listOf(5 to ("ممتاز" to Color(0xFF16A36A)), 4 to ("جيد جداً" to Color(0xFF2E8BC0)), 3 to ("جيد" to Color(0xFF6C63D9)), 2 to ("متوسط" to Color(0xFFD9822B)), 1 to ("ضعيف" to Color(0xFFC0392B)))
fun lvOf(n: Int) = LV.firstOrNull { it.first == n }?.second

@Composable
fun EvalsPage(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var g by remember { mutableStateOf(a.grade.take(1).takeIf { it in a.tGrades } ?: a.tGrades.first()) }
    var st by remember { mutableStateOf("") }; var lv by remember { mutableIntStateOf(0) }; var nt by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var tick by remember { mutableIntStateOf(0) }
    tick.let { }
    val mine = Store.recs.filter { it.k == "ev" && (it.s("tid") == a.uid || Match.norm(it.s("by")) == Match.norm(a.name)) }.take(30)
    Scroll {
        PageHead("تقييم الطلاب", a.subject, back)
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradePick(g, a.tGrades) { g = it; st = "" }
                SelectField(st.ifEmpty { "اختر الطالب" }, st.isNotEmpty(), Ic.user) { pick = true }
                T("مستوى الطالب", 15.sp, FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LV.forEach { (n, l) -> Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (lv == n) l.second else l.second.copy(alpha = .13f)).clickable { lv = n }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        T(l.first, 12.5.sp, FontWeight.ExtraBold, if (lv == n) Color.White else l.second, lines = 1) } }
                }
                Field(nt, { nt = it }, "ملاحظة (اختياري)", Ic.info)
                Msg(msg)
                PrimaryBtn("حفظ التقييم", busy = busy) {
                    if (st.isEmpty()) { msg = "اختر الطالب"; return@PrimaryBtn }
                    if (lv == 0) { msg = "اختر مستوى الطالب"; return@PrimaryBtn }
                    val id = System.currentTimeMillis(); busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { Store.addRec(c, JSONObject().put("id", id).put("k", "ev").put("ts", id).put("gr", g).put("n", st).put("s", a.subject).put("lv", lv).put("nt", nt.trim()).put("by", a.name).put("tid", a.uid)) }
                        busy = false; if (ok) { msg = ""; st = ""; lv = 0; nt = ""; tick++ } else msg = "ما انحفظ، تأكد من الإنترنت"
                    }
                }
            }
        }
        T("تقييماتي", 18.sp, FontWeight.ExtraBold)
        if (mine.isEmpty()) Empty("ما قيّمت أي طالب بعد")
        mine.forEach { r ->
            val l = lvOf(r.o.optInt("lv"))
            Glass(Modifier.fillMaxWidth(), pad = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(r.s("n"), 15.5.sp, FontWeight.ExtraBold)
                        T(gradeName(r.s("gr").take(1)) + " · " + (l?.first ?: "—") + (if (r.s("nt").isNotEmpty()) " · " + r.s("nt") else ""), 13.sp, FontWeight.SemiBold, l?.second ?: p.tx2)
                    }
                    DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
    }
    if (pick) PickSheet("طلاب " + gradeName(g), studentsOf(g), st, { pick = false }) { st = it; pick = false }
}

/** تفاصيل الطالب (لولي الأمر والطالب): اليوم، الدرجات، الدروس، المستوى */
@Composable
fun KidPage(a: Account, back: () -> Unit) {
    val p = P
    val child = who(a)
    val g = if (a.role == "parent") (Store.school?.students?.firstOrNull { Match.sameStudentName(it.name, a.child) }?.grade ?: a.grade) else a.grade
    var tab by remember { mutableStateOf("today") }
    val R = Store.recs
    Scroll {
        PageHead("تفاصيل الطالب", "", back)
        Glass(Modifier.fillMaxWidth()) { Row(verticalAlignment = Alignment.CenterVertically) { Avatar("", child, 48.dp, logo = false); Spacer(Modifier.width(12.dp)); Column { T(child.ifEmpty { "—" }, 18.sp, FontWeight.ExtraBold); T(gradeName(g), 13.5.sp, FontWeight.SemiBold, p.tx2) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("today" to "اليوم", "grades" to "الدرجات", "lessons" to "الدروس", "level" to "المستوى").forEach { (k, l) -> Box(Modifier.weight(1f)) { ChipFill(l, tab == k) { tab = k } } } }
        when (tab) {
            "today" -> {
                val td = todayName(); val subs = Store.school?.schedule?.get(g)?.get(td) ?: emptyList()
                val abs = R.filter { it.k == "a" && Match.same(child, it.s("n")) && it.s("d") == td && System.currentTimeMillis() - it.ts < 7 * 86400000L }
                if (td !in DAYS5) Empty("اليوم عطلة، الدوام يرجع يوم الأحد")
                else {
                    Glass(Modifier.fillMaxWidth()) {
                        T(if (abs.isNotEmpty()) "❌ غائب اليوم" else "✅ ما مسجّل غياب اليوم", 16.sp, FontWeight.ExtraBold, if (abs.isNotEmpty()) Color(0xFFC0392B) else Color(0xFF16A36A))
                    }
                    if (subs.isEmpty()) Empty("لا يوجد جدول لهذا اليوم")
                    else ListCard(subs.mapIndexed { i, s -> Row3("الحصة ${i + 1}", Ic.book, i, s, onClick = null) })
                }
            }
            "grades" -> {
                val gs = R.filter { it.k == "g" && Match.same(child, it.s("n")) }
                if (gs.isEmpty()) Empty("لا توجد درجات بعد")
                gs.forEach { r -> Glass(Modifier.fillMaxWidth(), pad = 12.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { T(r.s("s"), 15.5.sp, FontWeight.ExtraBold); T(listOf(r.s("ex"), fmtDate(r.ts)).filter { it.isNotEmpty() }.joinToString(" · "), 12.5.sp, FontWeight.SemiBold, p.tx2) }
                    T(r.s("v"), 20.sp, FontWeight.ExtraBold, p.acc) } } }
            }
            "lessons" -> {
                val ps = Plans.all().filter { it.s("gr").take(1) == g.take(1) }
                if (ps.isEmpty()) Empty("لا توجد دروس منشورة حالياً")
                ps.forEach { r -> Glass(Modifier.fillMaxWidth(), pad = 12.dp) { T(r.s("title"), 15.5.sp, FontWeight.ExtraBold); T(r.s("s") + " · الأستاذ " + r.s("by"), 12.5.sp, FontWeight.SemiBold, p.tx2); if (r.s("d").isNotEmpty()) MoreText(r.s("d"), 14.5.sp) } }
            }
            else -> {
                val ev = R.filter { it.k == "ev" && Match.same(child, it.s("n")) }
                if (ev.isEmpty()) Empty("ما في تقييمات من المدرسين بعد")
                else {
                    val avg = ev.map { it.o.optInt("lv") }.filter { it in 1..5 }.average()
                    val l = lvOf(Math.round(avg).toInt())
                    Glass(Modifier.fillMaxWidth()) { T("المستوى العام", 14.sp, FontWeight.SemiBold, p.tx2); T((l?.first ?: "—") + "  " + "⭐".repeat(Math.round(avg).toInt().coerceIn(0, 5)), 22.sp, FontWeight.ExtraBold, l?.second ?: p.tx) }
                    ev.forEach { r -> val x = lvOf(r.o.optInt("lv")); Glass(Modifier.fillMaxWidth(), pad = 12.dp) {
                        T(r.s("s").ifEmpty { "تقييم" } + " · " + (x?.first ?: ""), 15.5.sp, FontWeight.ExtraBold, x?.second ?: p.tx)
                        T("الأستاذ " + r.s("by") + (if (r.s("nt").isNotEmpty()) " · " + r.s("nt") else "") + " · " + ago(r.ts), 12.5.sp, FontWeight.SemiBold, p.tx2) } }
                }
            }
        }
    }
}

/** إنشاء قناة مادة (للمدرس) */
@Composable
fun MakeChannelPage(a: Account, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var cn by remember { mutableStateOf(a.subject.ifEmpty { "" } + if (a.grade.isNotEmpty()) " - " + gradeName(a.grade) else "") }
    var cd by remember { mutableStateOf("") }; var slug by remember { mutableStateOf("") }; var img by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { img = withContext(Dispatchers.IO) { Media.imageData(c, uri, 300, 80) } ?: "" }
    }
    val own = Store.recs.filter { it.k == "ch" && it.s("o") == a.uid }
    Scroll {
        PageHead("إنشاء قناة مادة", "قناة لطلابك تنشر بيها الواجبات والصور", back)
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clickable { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Avatar(img, cn, 64.dp, logo = img.isEmpty()) }
                    Spacer(Modifier.width(12.dp)); T("اضغط على الصورة لاختيار صورة القناة", 13.5.sp, FontWeight.SemiBold, P.tx2)
                }
                Field(cn, { cn = it.take(40) }, "اسم القناة", Ic.channel)
                Field(cd, { cd = it.take(160) }, "وصف القناة", Ic.info)
                Field(slug, { slug = it.lowercase().filter { ch -> ch.isLetterOrDigit() && ch.code < 128 || ch == '_' }.take(30) }, "رابط القناة (حروف إنكليزية) c.m/", Ic.id)
                Msg(msg)
                PrimaryBtn("إنشاء القناة", busy = busy) {
                    if (cn.isBlank()) { msg = "اكتب اسم القناة"; return@PrimaryBtn }
                    if (slug.length < 3) { msg = "اكتب رابط القناة (3 حروف إنكليزية على الأقل)"; return@PrimaryBtn }
                    if (Store.recs.any { it.k == "ch" && it.s("s") == slug }) { msg = "هذا الرابط مستخدم، اختر غيره"; return@PrimaryBtn }
                    val id = System.currentTimeMillis(); busy = true
                    val j = JSONObject().put("id", id).put("k", "ch").put("ts", id).put("cn", cn.trim()).put("cd", cd.trim()).put("s", slug).put("o", a.uid).put("on", a.name).put("sj", a.subject).put("gr", a.grade.take(1))
                        .put("m", JSONObject().put("u" + Net.okKey(a.uid), a.uid)); if (img.isNotEmpty()) j.put("img", img)
                    scope.launch { val ok = withContext(Dispatchers.IO) { Store.addRec(c, j) }; busy = false; if (ok) { nav.back(); nav.go(Route("chan", id.toString(), cn.trim())) } else msg = "ما انحفظت، تأكد من الإنترنت" }
                }
            }
        }
        if (own.isNotEmpty()) { T("قنواتي", 18.sp, FontWeight.ExtraBold); ListCard(own.mapIndexed { i, ch -> Row3(ch.s("cn"), Ic.channel, i, cnt(ch.o.optJSONObject("m")?.length() ?: 0, "مشترك", "مشتركين"), img = ch.s("img")) { nav.go(Route("chan", ch.id, ch.s("cn"))) } }) }
    }
}

/** الدعم: نفس روابط النسخة القديمة + مراسلة الدعم */
@Composable
fun SupportPage(a: Account, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current
    fun open(u: String) { try { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {} }
    Scroll {
        PageHead("الدعم", "تواصل ويانا", back)
        ListCard(listOf(
            Row3("مراسلة الدعم", Ic.chat, 0, "مشكلة بالتطبيق أو بحسابك") { nav.go(Route("room", "dsup_" + a.uid, "الدعم")) },
            Row3("صفحة المدرسة (فيسبوك)", Ic.school, 1, "") { open("https://www.facebook.com/share/1CUhXi7Ktz/") },
            Row3("حساب التيك توك", Ic.star, 2, "") { open("https://www.tiktok.com/@alfarabyhs?_r=1&_t=ZS-9Aox0sbicBZ") },
            Row3("حساب المعاونة (واتساب)", Ic.phone, 3, "") { open("https://wa.me/9647800188441") }
        ))
    }
}

/** صور الحسابات (accounts/a<uid>/photo) مع ذاكرة */
object Photos {
    private val m = java.util.concurrent.ConcurrentHashMap<String, String>()
    fun get(c: android.content.Context, uid: String): String {
        if (uid.isEmpty() || uid == "admin") return ""
        m[uid]?.let { return it }
        val t = Net.get(c, "accounts/a" + Net.okKey(uid) + "/photo")?.trim() ?: ""
        val ph = if (t.startsWith("\"")) try { org.json.JSONTokener(t).nextValue() as? String ?: "" } catch (_: Throwable) { "" } else ""
        val out = if (ph.length in 1..400_000) ph else ""
        m[uid] = out; return out
    }
    fun set(uid: String, v: String) { m[uid] = v }
}

/** صورة الشخص من حسابه، وإذا ما عنده صورة أول حرف من اسمه */
@Composable
fun UserAvatar(uid: String, name: String, size: androidx.compose.ui.unit.Dp, admin: Boolean = false) {
    val c = LocalContext.current
    var ph by remember(uid) { mutableStateOf("") }
    LaunchedEffect(uid) { if (!admin) ph = withContext(Dispatchers.IO) { Photos.get(c, uid) } }
    Avatar(ph, name, size, logo = admin)
}

/** صورة الحساب: تتغير من صفحة حسابي وتنحفظ بـ accounts/a<uid>/photo */
@Composable
fun ProfilePhoto(a: Account) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var ph by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }
    LaunchedEffect(a.uid) { ph = withContext(Dispatchers.IO) { Photos.get(c, a.uid) } }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val d = withContext(Dispatchers.IO) { Media.imageData(c, uri, 320, 78) }
            val ok = d != null && withContext(Dispatchers.IO) { Net.put(c, "accounts/a" + Net.okKey(a.uid) + "/photo", JSONObject.quote(d)) }
            busy = false
            if (ok && d != null) { ph = d; Photos.set(a.uid, d); msg = "" } else msg = "ما تغيّرت الصورة، تأكد من الإنترنت"
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.clickable(enabled = a.role != "admin" && !busy) { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Avatar(ph, a.name, 96.dp, logo = a.role == "admin") }
        if (a.role != "admin") T(if (busy) "جاري رفع الصورة…" else "اضغط على الصورة لتغييرها", 12.5.sp, FontWeight.SemiBold, P.tx2)
        if (msg.isNotEmpty()) Msg(msg)
    }
}
