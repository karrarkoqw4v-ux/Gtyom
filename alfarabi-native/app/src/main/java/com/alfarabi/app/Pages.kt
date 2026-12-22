package com.alfarabi.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.material3.Icon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** اسم الطالب المقصود: الطالب نفسه أو ابن ولي الأمر */
fun who(a: Account) = if (a.role == "parent") a.child else a.name

/** التاريخ بالأشهر العراقية وأرقام عادية (مثل النسخة القديمة ar-IQ): 4 كانون الأول 2026 */
val IQ_MONTHS = listOf("كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول")
val AR_DAYS = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
private fun calOf(ts: Long) = java.util.Calendar.getInstance().apply { timeInMillis = ts }
fun fmtDate(ts: Long): String = if (ts <= 0) "" else calOf(ts).let { "${it.get(java.util.Calendar.DAY_OF_MONTH)} ${IQ_MONTHS[it.get(java.util.Calendar.MONTH)]} ${it.get(java.util.Calendar.YEAR)}" }
fun fmtDayMonth(ts: Long): String = calOf(ts).let { "${AR_DAYS[it.get(java.util.Calendar.DAY_OF_WEEK) - 1]}، ${it.get(java.util.Calendar.DAY_OF_MONTH)} ${IQ_MONTHS[it.get(java.util.Calendar.MONTH)]}" }
fun fmtTime(ts: Long): String = calOf(ts).let { val h = it.get(java.util.Calendar.HOUR); "${if (h == 0) 12 else h}:" + "%02d".format(Locale.US, it.get(java.util.Calendar.MINUTE)) + if (it.get(java.util.Calendar.AM_PM) == 0) " ص" else " م" }

fun annsFor(a: Account): List<Ann> {
    val all = Store.school?.anns ?: emptyList()
    if (a.role == "teacher") return all
    return all.filter { it.target == "all" || it.target.isEmpty() || Match.gradeEq(a.grade, it.target) || it.target == a.grade ||
        (it.target == "student" && Match.same(it.targetLabel, who(a))) }
}

@Composable
fun AnnCard(n: Ann) {
    val p = P
    Glass(Modifier.fillMaxWidth(), pad = 0.dp) {
        if (n.image.isNotEmpty()) NetImage(n.image, Modifier.fillMaxWidth().heightIn(max = 360.dp).tap { Viewer.img = n.image }, crop = false, desc = "صورة")
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(Ic.mega, Tints[0].first, Tints[0].second, 34.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { T(n.title, 16.5.sp, FontWeight.ExtraBold); T(listOf(n.targetLabel, fmtDate(n.ts)).filter { it.isNotEmpty() }.joinToString(" · "), 12.5.sp, FontWeight.SemiBold, p.tx3) }
            }
            if (n.desc.isNotEmpty()) { Spacer(Modifier.height(8.dp)); MoreText(n.desc, 15.sp) }
        }
    }
}

@Composable
fun SchedulePage(a: Account, back: (() -> Unit)?) {
    val p = P; val today = todayName()
    val sc = Store.school?.schedule?.get(a.grade) ?: emptyMap()
    Scroll {
        PageHead("الجدول الأسبوعي", gradeName(a.grade), back)
        if (sc.isEmpty()) Empty("لا يوجد جدول منشور لهذا الصف بعد")
        else DAYS5.forEach { d ->
            val ls = sc[d]?.filter { it.isNotBlank() } ?: emptyList()
            val on = d == today
            Glass(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(d, 19.sp, FontWeight.ExtraBold, if (on) p.acc else p.tx, Modifier.weight(1f))
                    if (on) Box(Modifier.clip(RoundedCornerShape(50)).background(p.accB).padding(horizontal = 12.dp, vertical = 3.dp)) { T("اليوم", 12.sp, FontWeight.Bold, Color.White) }
                    else T("${ls.size} حصص", 13.sp, FontWeight.SemiBold, p.tx3)
                }
                Spacer(Modifier.height(8.dp))
                if (ls.isEmpty()) T("لا توجد حصص", 14.sp, FontWeight.SemiBold, p.tx2)
                ls.forEachIndexed { i, s ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (on) p.accB else androidx.compose.ui.graphics.SolidColor(p.field)), contentAlignment = Alignment.Center) {
                            T("${i + 1}", 13.sp, FontWeight.ExtraBold, if (on) Color.White else p.acc)
                        }
                        Spacer(Modifier.width(12.dp)); T(s, 15.5.sp, FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** قيمة الدرجة كرقم (يقبل الأرقام العربية) */
fun gradeNum(v: String): Double? = v.map { ch -> if (ch in '٠'..'٩') '0' + (ch - '٠') else ch }.joinToString("").trim().toDoubleOrNull()

@Composable
fun GradesPage(a: Account, back: (() -> Unit)?) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var form by remember { mutableStateOf(false) }; var sheet by remember { mutableStateOf(false) }
    tick.let { }
    val list = Store.recs.filter { it.k == "g" }.filter { r ->
        if (a.role == "teacher") Match.norm(r.s("by")) == Match.norm(a.name) || (a.stageGrades.any { g -> Match.gradeEq(r.s("gr"), g) } && Match.subjKey(r.s("s")) == Match.subjKey(a.subject))
        else Match.same(who(a), r.s("n"))
    }.sortedByDescending { it.ts }
    var sub by remember { mutableStateOf("") }
    val subjects = list.map { it.s("s") }.filter { it.isNotEmpty() }.distinct()
    val good = Color(0xFF8FCB8F); val bad = Color(0xFFE5846A)
    Scroll {
        BigHead("الدرجات", if (a.role == "teacher") "درجات مادتك · " + a.subject else "درجات " + who(a), back)
        if (a.role == "teacher") Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { PrimaryBtn("رصد درجات الصف كله") { sheet = true } }
            Box(Modifier.weight(1f)) { ChipFill("نشر درجة لطالب واحد", false) { form = true } }
        }
        /* ملخص: المعدل هذا الشهر (أو العام إذا ما اكو درجات هذا الشهر) وأعلى درجة */
        val nums = list.mapNotNull { r -> gradeNum(r.s("v"))?.let { r to it } }
        if (a.role != "teacher" && nums.isNotEmpty()) {
            val now = calOf(System.currentTimeMillis())
            val month = nums.filter { val k = calOf(it.first.ts); k.get(java.util.Calendar.MONTH) == now.get(java.util.Calendar.MONTH) && k.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) }
            val use = month.ifEmpty { nums }
            val avg = use.map { it.second }.average()
            val top = nums.maxByOrNull { it.second }!!
            Glass(Modifier.fillMaxWidth(), radius = 26.dp, pad = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(if (month.isNotEmpty()) "معدلك هذا الشهر" else "معدلك العام", 14.sp, FontWeight.Bold, p.tx2)
                        T(String.format(java.util.Locale.US, if (avg % 1.0 == 0.0) "%.0f" else "%.1f", avg), 40.sp, FontWeight.ExtraBold, p.acc, lh = 50.sp)
                    }
                    Column(Modifier.clip(RoundedCornerShape(20.dp)).background(p.field).padding(horizontal = 18.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        T("أعلى درجة", 13.sp, FontWeight.SemiBold, p.tx2)
                        T((top.first.s("s").ifEmpty { "مادة" }) + " " + top.first.s("v"), 15.5.sp, FontWeight.ExtraBold, good, lines = 1)
                    }
                }
            }
        }
        if (subjects.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("الكل", sub == "") { sub = "" }
            subjects.forEach { s -> Chip(s, sub == s) { sub = s } }
        }
        val shown = list.filter { sub.isEmpty() || it.s("s") == sub }
        if (shown.isEmpty()) Empty("لا توجد درجات منشورة بعد")
        shown.forEach { r ->
            val v = r.s("v"); val num = gradeNum(v)
            val col = when { num == null -> p.acc; num >= 50 -> good; else -> bad }
            Glass(Modifier.fillMaxWidth(), radius = 24.dp, pad = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T(if (a.role == "teacher") r.s("n") else r.s("s").ifEmpty { "مادة" }, 18.sp, FontWeight.ExtraBold, lines = 1, modifier = Modifier.weight(1f, false))
                            if (num != null && num < 50 && a.role != "teacher") { Spacer(Modifier.width(8.dp)); Box(Modifier.clip(RoundedCornerShape(50)).background(bad.copy(alpha = .16f)).padding(horizontal = 10.dp, vertical = 2.dp)) { T("تحتاج مراجعة", 12.5.sp, FontWeight.ExtraBold, bad, lines = 1) } }
                        }
                        val line = listOf(if (a.role == "teacher") r.s("s") else "", r.s("ex"), if (r.s("by").isNotEmpty() && a.role != "teacher") "أ. " + r.s("by") else "", r.s("nt")).filter { it.isNotEmpty() }.joinToString(" · ")
                        if (line.isNotEmpty()) T(line, 14.sp, FontWeight.SemiBold, p.tx2, lines = 2)
                        T(fmtDate(r.ts), 12.5.sp, FontWeight.SemiBold, p.tx3, lines = 1)
                    }
                    Spacer(Modifier.width(12.dp))
                    if (num != null && num <= 100) Ring((num / 100.0).toFloat(), v, 76.dp, 7.dp, col)
                    else Box(Modifier.size(76.dp).clip(CircleShape).background(col.copy(alpha = .14f)), contentAlignment = Alignment.Center) { T(v, 20.sp, FontWeight.ExtraBold, col, lines = 1) }
                    if (a.role == "teacher" && Match.norm(r.s("by")) == Match.norm(a.name)) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
        if (a.role != "teacher" && sub.isEmpty()) EvalsSection(a)
    }
    if (form) GradeForm(a, { form = false }) { form = false; tick++ }
    if (sheet) GradeSheet(a, { sheet = false }) { sheet = false; tick++ }
}

@Composable
fun AbsencePage(a: Account, back: (() -> Unit)?) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var form by remember { mutableStateOf(false) }; var roll by remember { mutableStateOf(false) }
    tick.let { }
    val list = Store.recs.filter { it.k == "a" }.filter { r ->
        if (a.role == "teacher") a.stageGrades.any { g -> Match.gradeEq(r.s("gr"), g) } else Match.same(who(a), r.s("n"))
    }.sortedByDescending { it.ts }
    Scroll {
        BigHead("الغيابات", if (a.role == "teacher") a.stageGrades.joinToString("، ") { gradeName(it) } else who(a), back)
        if (a.role == "teacher") Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { PrimaryBtn("تسجيل غياب الصف") { roll = true } }
            Box(Modifier.weight(1f)) { ChipFill("غياب طالب واحد", false) { form = true } }
        }
        /* العدد فوق: هذا الشهر، الكل، هذا الأسبوع */
        val now = System.currentTimeMillis(); val nc = calOf(now)
        val thisMonth = list.count { val k = calOf(it.ts); k.get(java.util.Calendar.MONTH) == nc.get(java.util.Calendar.MONTH) && k.get(java.util.Calendar.YEAR) == nc.get(java.util.Calendar.YEAR) }
        val thisWeek = list.count { now - it.ts < 7L * 86_400_000L && dayKey(it.ts) <= dayKey(now) && calOf(it.ts).get(java.util.Calendar.WEEK_OF_YEAR) == nc.get(java.util.Calendar.WEEK_OF_YEAR) }
        Glass(Modifier.fillMaxWidth(), radius = 26.dp, pad = 18.dp) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                listOf(Triple(thisMonth, "غياب هذا الشهر", p.acc), Triple(list.size, "كل الغيابات", p.tx), Triple(thisWeek, "غياب هذا الأسبوع", Color(0xFF8FCB8F))).forEachIndexed { i, (n, l, col) ->
                    if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 8.dp).background(p.sep))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        T(n.toString(), 34.sp, FontWeight.ExtraBold, col, lh = 44.sp)
                        T(l, 13.sp, FontWeight.SemiBold, p.tx2, lines = 1)
                    }
                }
            }
        }
        if (list.isEmpty()) Empty(if (a.role == "teacher") "لا توجد غيابات مسجلة" else "لا توجد غيابات مسجلة 👏")
        list.groupBy { val k = calOf(it.ts); k.get(java.util.Calendar.YEAR) * 100 + k.get(java.util.Calendar.MONTH) }.forEach { (_, rs) ->
            val k0 = calOf(rs.first().ts)
            SecLabel(IQ_MONTHS[k0.get(java.util.Calendar.MONTH)] + " " + k0.get(java.util.Calendar.YEAR))
            rs.forEach { r ->
                val k = calOf(r.ts)
                Glass(Modifier.fillMaxWidth(), radius = 24.dp, pad = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(p.acc.copy(alpha = .16f)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            T(k.get(java.util.Calendar.DAY_OF_MONTH).toString(), 20.sp, FontWeight.ExtraBold, p.acc, lh = 24.sp)
                            T(IQ_MONTHS[k.get(java.util.Calendar.MONTH)].split(" ").first(), 11.5.sp, FontWeight.Bold, p.acc, lines = 1, lh = 15.sp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            T(if (a.role == "teacher") r.s("n") else "غياب يوم " + r.s("d").ifEmpty { AR_DAYS[k.get(java.util.Calendar.DAY_OF_WEEK) - 1] }, 17.sp, FontWeight.ExtraBold, lines = 1)
                            T(listOf(if (a.role == "teacher") r.s("d") else "", if (r.s("by").isNotEmpty()) "سجّله: " + r.s("by") else "").filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { fmtDate(r.ts) }, 13.5.sp, FontWeight.SemiBold, p.tx2, lines = 1)
                        }
                        if (a.role == "teacher" && Match.norm(r.s("by")) == Match.norm(a.name)) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                    }
                }
            }
        }
        if (a.role != "teacher" && a.role != "admin") {
            val sh = RoundedCornerShape(24.dp)
            Row(Modifier.fillMaxWidth().clip(sh).border(1.dp, p.glb, sh).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.info, null, tint = p.tx2, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    T("إذا غيابك مسجّل بالغلط، راسل الإدارة", 14.sp, FontWeight.SemiBold, p.tx2)
                    T("من المحادثات الخاصة", 14.sp, FontWeight.ExtraBold, p.acc, modifier = Modifier.clip(RoundedCornerShape(8.dp)).tap { AppState.open = "nav" to "chat:" + ChatApi.dmKey(a, "admin") })
                }
            }
        }
    }
    if (form) AbsenceForm(a, { form = false }) { form = false; tick++ }
    if (roll) RollCall(a, { roll = false }) { roll = false; tick++ }
}

/** التحاضير: سجلات k='lp' + نسخة احتياطية بمسار plans/p<id> (نفس الويب)، وتختفي بعد مدة النشر */
object Plans {
    @Volatile var extra: List<Rec> = emptyList()
    fun refresh(c: android.content.Context) {
        val o = Net.obj(Net.get(c, "plans") ?: return) ?: JSONObject()
        extra = o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.filter { it.has("id") }.map { Rec(JSONObject(it.toString()).put("k", "lp").also { x -> if (!x.has("ts")) x.put("ts", x.opt("id")) }) }.toList()
    }
    fun all(): List<Rec> {
        val now = System.currentTimeMillis()
        val ids = HashSet<String>(); val out = ArrayList<Rec>()
        (Store.recs.filter { it.k == "lp" } + extra).forEach { r -> if (ids.add(r.id)) out.add(r) }
        return out.filter { it.o.optLong("exp") == 0L || it.o.optLong("exp") > now }.sortedByDescending { it.ts }
    }
    fun left(exp: Long): String { val h = (exp - System.currentTimeMillis()) / 3600000; return if (exp <= 0) "" else if (h < 1) "ينتهي خلال أقل من ساعة" else if (h < 24) "باقي $h ساعة" else "باقي ${h / 24} يوم" }
    fun save(c: android.content.Context, r: JSONObject): Boolean {
        val ok = Store.addRec(c, r)
        val copy = JSONObject(r.toString()); copy.remove("k")
        val ok2 = Net.put(c, "plans/p" + r.opt("id"), copy.toString())
        if (ok || ok2) extra = extra.filter { it.id != r.opt("id").toString() } + Rec(r)
        return ok || ok2
    }
    fun delete(c: android.content.Context, id: String): Boolean {
        val a = Store.delRec(c, id); val b = Net.put(c, "plans/p$id", "null")
        extra = extra.filter { it.id != id }; return a || b
    }
}

@Composable
fun PlansPage(a: Account, back: (() -> Unit)?) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var form by remember { mutableStateOf(false) }; var edit by remember { mutableStateOf<Rec?>(null) }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { Plans.refresh(c) }; tick++ }
    tick.let { }
    val isT = a.role == "teacher"
    val myGrade = if (a.role == "parent") (Store.school?.students?.firstOrNull { s -> Match.sameStudentName(s.name, a.child) }?.grade ?: a.grade) else a.grade
    val list = Plans.all().filter { r ->
        if (isT) r.s("tid") == a.uid || Match.norm(r.s("by")) == Match.norm(a.name)
        else if (a.role == "admin") true
        else r.s("gr").take(1) == myGrade.take(1) || Match.gradeEq(myGrade, r.s("gr").take(1))
    }
    Scroll {
        PageHead("تحاضير الدروس", if (isT) "منشوراتي · " + a.subject else gradeName(myGrade), back)
        if (isT) AddBtn("تحضير جديد") { edit = null; form = true }
        if (list.isEmpty()) Empty("لا توجد تحاضير منشورة حالياً")
        val subjects = list.map { it.s("s") }.filter { it.isNotEmpty() }.distinct()
        var subj by remember { mutableStateOf("") }
        if (!isT && subjects.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("الكل", subj.isEmpty()) { subj = "" }; subjects.forEach { x -> Chip(x, subj == x) { subj = x } }
        }
        list.filter { subj.isEmpty() || it.s("s") == subj }.forEach { r ->
            val mine = isT && (r.s("tid") == a.uid || Match.norm(r.s("by")) == Match.norm(a.name))
            val left = Plans.left(r.o.optLong("exp"))
            Glass(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        T(r.s("title").ifEmpty { "تحضير" }, 17.sp, FontWeight.ExtraBold)
                        T(listOf(r.s("s"), if (!isT && r.s("by").isNotEmpty()) "الأستاذ " + r.s("by") else "", if (isT || a.role == "admin") gradeName(r.s("gr").take(1)) else "", ago(r.ts)).filter { it.isNotEmpty() }.joinToString(" · "), 13.sp, FontWeight.SemiBold, p.tx2)
                    }
                    if (left.isNotEmpty()) Box(Modifier.clip(RoundedCornerShape(50)).background(p.acc.copy(alpha = .14f)).padding(horizontal = 10.dp, vertical = 4.dp)) { T(left, 12.sp, FontWeight.ExtraBold, p.acc) }
                }
                if (r.s("d").isNotEmpty()) { Spacer(Modifier.height(10.dp)); MoreText(r.s("d"), 15.5.sp) }
                val imgs = r.o.optJSONArray("imgs"); val mds = r.o.optJSONArray("mds")
                if (imgs != null) for (k in 0 until imgs.length()) { Spacer(Modifier.height(10.dp)); NetImage(imgs.optString(k), Modifier.fillMaxWidth().heightIn(max = 380.dp).clip(RoundedCornerShape(14.dp)).tap { Viewer.img = imgs.optString(k) }, crop = false, fill = true, desc = "صورة") }
                if (mds != null) for (k in 0 until mds.length()) { val m = mds.optJSONObject(k) ?: continue; Spacer(Modifier.height(10.dp)); Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))) { PostMedia(JSONObject().put("md", m)) } }
                if (mine) {
                    Spacer(Modifier.height(8.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(p.sep))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T("تعديل", 13.5.sp, FontWeight.ExtraBold, p.acc, Modifier.tap { edit = r; form = true }.padding(8.dp))
                        Spacer(Modifier.weight(1f))
                        DelIcon { scope.launch { withContext(Dispatchers.IO) { Plans.delete(c, r.id) }; tick++ } }
                    }
                }
            }
        }
    }
    if (form) PlanForm(a, edit, { form = false }) { form = false; tick++ }
}

@Composable
fun AnnsPage(a: Account, back: (() -> Unit)?) {
    val list = annsFor(a)
    val imp = Store.recs.filter { it.k == "imp" }.take(20)
    Scroll {
        PageHead("الإعلانات", "إعلانات وتبليغات المدرسة", back)
        if (list.isEmpty() && imp.isEmpty()) Empty("لا توجد إعلانات حالياً")
        imp.forEach { r -> AnnCard(Ann(r.id, r.s("title"), r.s("body"), r.s("img"), "all", r.s("from"), r.ts)) }
        list.forEach { AnnCard(it) }
    }
}

/** صفحة المدرسة بطابع فيسبوك: غلاف + صورة شخصية + أزرار + تبويبات + تفاصيل + صور + منشورات */
@Composable
fun SchoolPage(back: (() -> Unit)?, admin: Boolean = false) {
    val p = P; val s = Store.school; val c = LocalContext.current
    val fb = if (p.dark) Color(0xFF2D88FF) else Color(0xFF0866FF)
    val gray = p.field
    var cm by remember { mutableStateOf<Rec?>(null) }
    var tick by remember { mutableIntStateOf(0) }; tick.let { }
    cm?.let { r -> PostComments(r) { cm = null } }
    val name = s?.name ?: "ثانوية الفارابي الأهلية للبنين"
    val posts = Store.recs.filter { it.k == "p" }.sortedWith(compareByDescending<Rec> { it.s("pin") == "1" || it.s("pin") == "true" }.thenByDescending { it.ts })
    fun media(r: Rec, t: String): List<String> = (r.o.optJSONArray("media")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.optString("t") == t }.map { it.optString("d") } } ?: emptyList()) +
        (if (t == "i" && r.s("img").length > 8) listOf(r.s("img")) else emptyList())
    val imgs = posts.flatMap { media(it, "i") }.filter { it.isNotBlank() }
    val vids = posts.filter { media(it, "v").isNotEmpty() || it.s("vid").isNotEmpty() }
    val phones = s?.phones?.filter { it.isNotBlank() } ?: emptyList()
    val links = s?.links?.filter { it.second.isNotBlank() } ?: emptyList()
    var tab by remember { mutableStateOf("p") }
    fun dial(ph: String) { try { c.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph"))) } catch (_: Throwable) {} }
    @Composable fun Logo(m: Modifier) = Box(m.clip(CircleShape).background(Color.White)) {
        if (!s?.logo.isNullOrEmpty()) NetImage(s!!.logo, Modifier.fillMaxSize())
        else Image(painterResource(R.drawable.school_logo), null, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
    }
    @Composable fun Sep() = Box(Modifier.fillMaxWidth().height(8.dp).background(if (p.dark) Color.Black.copy(alpha = .35f) else Color(0x0F000000)))
    @Composable fun Btn(t: String, ic: androidx.compose.ui.graphics.vector.ImageVector, main: Boolean, m: Modifier, on: () -> Unit) =
        Row(m.height(42.dp).clip(RoundedCornerShape(10.dp)).background(if (main) fb else gray).tap { on() }.padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(ic, null, tint = if (main) Color.White else p.tx, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            T(t, 15.sp, FontWeight.ExtraBold, if (main) Color.White else p.tx, lines = 1)
        }
    @Composable fun Info(ic: androidx.compose.ui.graphics.vector.ImageVector, t: String, sub: String = "", on: (() -> Unit)? = null) =
        Row(Modifier.fillMaxWidth().then(if (on != null) Modifier.tap { on() } else Modifier).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(ic, null, tint = p.tx2, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(t, 15.sp, FontWeight.SemiBold, if (on != null && sub.isEmpty()) fb else p.tx, lines = 3)
                if (sub.isNotEmpty()) T(sub, 13.sp, FontWeight.SemiBold, p.tx3, lines = 1)
            }
        }
    @Composable fun Grid(list: List<String>, n: Int) = Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        list.take(n).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { im -> NetImage(im, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp)).tap { Viewer.img = im }, desc = "صورة") }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    @Composable fun Head(t: String, more: String = "", on: () -> Unit = {}) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        T(t, 19.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        if (more.isNotEmpty()) T(more, 15.sp, FontWeight.SemiBold, fb, Modifier.clip(RoundedCornerShape(8.dp)).tap { on() }.padding(6.dp))
    }
    @Composable fun Details(full: Boolean) = Column(Modifier.padding(16.dp)) {
        Head(if (full) "نظرة عامة" else "التفاصيل")
        Spacer(Modifier.height(4.dp))
        Info(Ic.info, "الصفحة · مدرسة ثانوية أهلية")
        if (full && !s?.bio.isNullOrBlank()) Row(Modifier.padding(vertical = 8.dp)) { LinkText(s!!.bio, 15.sp, FontWeight.SemiBold, p.tx, Modifier.fillMaxWidth()) }
        if (!s?.loc.isNullOrBlank()) Info(Ic.school, s!!.loc, "العنوان")
        Info(Ic.users, cnt(s?.students?.size ?: 0, "طالب", "طلاب") + " · " + cnt(s?.teachers?.size ?: 0, "مدرّس", "مدرّسين"))
        (if (full) phones else phones.take(1)).forEachIndexed { i, ph -> Info(Ic.phone, ph, s?.phoneLabels?.getOrNull(i)?.ifBlank { null } ?: "اتصال بالمدرسة") { dial(ph) } }
        (if (full) links else links.take(1)).forEach { l -> Info(Ic.link, l.first.ifBlank { l.second }, if (l.first.isBlank()) "" else l.second) { Links.open(c, l.second) } }
        if (!full) {
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp)).background(gray).tap { tab = "a" }, contentAlignment = Alignment.Center) { T("عرض المزيد عن المدرسة", 15.sp, FontWeight.ExtraBold, p.tx, lines = 1) }
        }
    }
    @Composable fun PostList(list: List<Rec>, empty: String) {
        if (list.isEmpty()) Box(Modifier.padding(16.dp)) { Empty(empty) }
        list.take(30).forEach { r -> key(tab + r.id) { Box(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) { SchoolPost(r, onComments = { cm = r }) } } }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 120.dp)) {
        /* الغلاف والصورة الشخصية */
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(200.dp).background(p.accB)) {
                if (!s?.cover.isNullOrEmpty()) NetImage(s!!.cover, Modifier.fillMaxSize().tap { Viewer.img = s.cover }, desc = "الغلاف")
                else {
                    Box(Modifier.size(190.dp).offset((-50).dp, 60.dp).clip(CircleShape).background(Color.White.copy(alpha = .13f)).align(Alignment.BottomStart))
                    Box(Modifier.size(110.dp).offset(30.dp, (-20).dp).clip(CircleShape).background(Color.White.copy(alpha = .11f)).align(Alignment.TopEnd))
                    Icon(Ic.school, null, tint = Color.White.copy(alpha = .22f), modifier = Modifier.size(96.dp).align(Alignment.Center))
                }
                if (back != null) Box(Modifier.statusBarsPadding().padding(12.dp).size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = .35f)).tap { back() }, contentAlignment = Alignment.Center) {
                    Icon(Ic.back, "رجوع", tint = Color.White, modifier = Modifier.size(21.dp))
                }
            }
            Box(Modifier.padding(top = 128.dp, start = 14.dp).size(140.dp).clip(CircleShape).background(p.w1).padding(4.dp)) {
                Logo(Modifier.fillMaxSize().border(1.dp, p.sep, CircleShape))
            }
        }
        /* الاسم والإحصاءات والأزرار */
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(name, 25.sp, FontWeight.ExtraBold, lines = 2, modifier = Modifier.weight(1f, false)); Spacer(Modifier.width(6.dp)); VBadge(22.dp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("${s?.students?.size ?: 0}", 15.sp, FontWeight.ExtraBold); T(" " + (if ((s?.students?.size ?: 0) in 3..10) "طلاب" else "طالب") + "  ·  ", 15.sp, FontWeight.SemiBold, p.tx2)
                T("${s?.teachers?.size ?: 0}", 15.sp, FontWeight.ExtraBold); T(" " + (if ((s?.teachers?.size ?: 0) in 3..10) "مدرّسين" else "مدرّس") + "  ·  ", 15.sp, FontWeight.SemiBold, p.tx2)
                T("${posts.size}", 15.sp, FontWeight.ExtraBold); T(" " + (if (posts.size in 3..10) "منشورات" else "منشور"), 15.sp, FontWeight.SemiBold, p.tx2)
            }
            if (!s?.bio.isNullOrBlank()) LinkText(s!!.bio.lines().first().take(140), 15.sp, FontWeight.SemiBold, p.tx, Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (admin) Btn("منشور جديد", Ic.plus, true, Modifier.weight(1f)) { Composer.start { tick++ } }
                else if (phones.isNotEmpty()) Btn("اتصال", Ic.phone, true, Modifier.weight(1f)) { dial(phones[0]) }
                else Btn("حول المدرسة", Ic.info, true, Modifier.weight(1f)) { tab = "a" }
                Btn("مشاركة", Ic.share, false, Modifier.weight(1f)) { MediaDl.share(c, (name + "\n" + (s?.bio ?: "")).trim()) }
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(gray).tap { tab = "a" }, contentAlignment = Alignment.Center) { Icon(Ic.info, "حول", tint = p.tx, modifier = Modifier.size(19.dp)) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.sep))
        /* التبويبات (حبوب مثل فيسبوك) */
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("p" to "المنشورات", "a" to "حول", "i" to "الصور", "v" to "الفيديوهات").forEach { (k, l) ->
                Box(Modifier.height(38.dp).clip(RoundedCornerShape(50)).background(if (tab == k) fb.copy(alpha = .13f) else Color.Transparent).tap { tab = k }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    T(l, 15.sp, FontWeight.ExtraBold, if (tab == k) fb else p.tx2, lines = 1)
                }
            }
        }
        Sep()
        when (tab) {
            "a" -> {
                Details(true)
                val anns = s?.anns ?: emptyList()
                if (anns.isNotEmpty()) { Sep(); Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Head("إعلانات المدرسة"); anns.take(5).forEach { AnnCard(it) } } }
            }
            "i" -> Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Head("الصور"); if (imgs.isEmpty()) Empty("لا توجد صور بعد") else Grid(imgs, 60)
            }
            "v" -> { Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)) { Head("الفيديوهات") }; PostList(vids, "لا توجد فيديوهات بعد") }
            else -> {
                Details(false)
                if (imgs.isNotEmpty()) { Sep(); Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Head("الصور", "عرض الكل") { tab = "i" }; Grid(imgs, 6) } }
                Sep()
                if (admin) {
                    Row(Modifier.fillMaxWidth().tap { Composer.start { tick++ } }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Logo(Modifier.size(42.dp).border(1.dp, p.sep, CircleShape)); Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(50)).border(1.dp, p.sep, RoundedCornerShape(50)).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                            T("اكتب شي للطلاب وأولياء الأمور...", 15.sp, FontWeight.SemiBold, p.tx2, lines = 1)
                        }
                        Spacer(Modifier.width(10.dp)); Icon(Ic.image, "صورة", tint = Color(0xFF45BD62), modifier = Modifier.size(26.dp))
                    }
                    Sep()
                }
                Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)) { Head("المنشورات") }
                PostList(posts, "لا توجد منشورات بعد")
            }
        }
    }
}

/** منشور واحد من صفحة المدرسة (يفتح مباشرة من الإشعار) */
@Composable
fun PostPage(id: String, back: () -> Unit) {
    val c = LocalContext.current
    var cm by remember { mutableStateOf<Rec?>(null) }; var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(id) { if (Store.recs.none { it.id == id }) { withContext(Dispatchers.IO) { Store.refreshRecs(c) }; tick++ } }
    tick.let { }
    val r = Store.recs.firstOrNull { it.id == id && it.k == "p" }
    cm?.let { x -> PostComments(x) { cm = null } }
    Scroll {
        PageHead("منشور المدرسة", "", back)
        if (r == null) Empty("جاري تحميل المنشور...") else SchoolPost(r, onComments = { cm = r })
    }
}

@Composable
fun AccountPage(a: Account, back: () -> Unit) {
    Scroll {
        PageHead("حسابي", "", back)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ProfilePhoto(a)
            Spacer(Modifier.height(10.dp)); T(a.name, 22.sp, FontWeight.ExtraBold, align = TextAlign.Center); T(a.roleName, 14.sp, FontWeight.SemiBold, P.tx2)
        }
        val rows = buildList {
            if (a.grade.isNotEmpty()) add(Row3("الصف", Ic.school, 1, gradeName(a.grade), onClick = null))
            if (a.role == "teacher" && a.subject.isNotEmpty()) add(Row3("المادة", Ic.book, 2, a.subject, onClick = null))
            if (a.role == "parent") { add(Row3("الابن", Ic.users, 3, a.child, onClick = null)); val ph = a.o.optString("phone"); if (ph.isNotEmpty()) add(Row3("الهاتف", Ic.phone, 4, ph, onClick = null)) }
            val id = a.o.optString("accountId"); if (id.isNotEmpty()) add(Row3("المعرّف", Ic.id, 5, id, onClick = null))
        }
        if (rows.isNotEmpty()) ListCard(rows)
    }
}

@Composable
fun SettingsPage(a: Account, dark: Boolean, onDark: (Boolean) -> Unit, onLogout: () -> Unit, back: () -> Unit, nav: Nav) {
    var ask by remember { mutableStateOf(false) }
    Scroll {
        PageHead("الإعدادات", "", back)
        // الحساب بالأعلى
        ListCard(listOf(Row3(a.name, Ic.user, 1, "الملف الشخصي") { nav.go(Route("account")) }))
        SecLabel("المظهر")
        ListCard(buildList {
            add(Row3("الوضع الداكن", Ic.moon, 3, if (dark) "مفعّل" else "متوقف", trailing = { Toggle(dark) { onDark(it) } }) { onDark(!dark) })
            add(Row3("إعدادات المحادثة", Ic.chat, 5, "الألوان، الخط، الخلفية") { nav.go(Route("cset")) })
            if (a.role == "teacher") add(Row3("الصفوف الإضافية", Ic.school, 6, a.o.optString("xg").split(",").filter { it.isNotBlank() && it != a.grade }.joinToString(" + ") { gradeName(it) }) { nav.go(Route("xgr")) })
        })
        SecLabel("الإشعارات والأمان")
        ListCard(listOf(
            Row3("صلاحيات التطبيق", Ic.shield, 0, "الإشعارات والعمل بالخلفية") { nav.go(Route("appperm")) },
            Row3("الإعدادات والخصوصية", Ic.lock, 2, "") { nav.go(Route("priv")) },
            Row3("الأجهزة المسجلة", Ic.phone, 4, "") { nav.go(Route("devices")) }
        ))
        if (a.role != "admin") BioRow(a)
        SecLabel("المساعدة")
        UpdateCard()
        ListCard(listOf(
            Row3("الدعم", Ic.phone, 6, "مشكلة بالتطبيق أو بحسابك") { nav.go(Route("support")) },
            Row3("عن التطبيق", Ic.info, 5, "ثانوية الفارابي · نسخة أصلية " + appVersion(LocalContext.current), onClick = null)
        ))
        LogoutBtn { ask = true }
        if (ask) Glass(Modifier.fillMaxWidth()) {
            T("متأكد تريد تسجيل الخروج؟", 17.sp, FontWeight.ExtraBold); Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { PrimaryBtn("خروج", onClick = onLogout) }
                Box(Modifier.weight(1f)) { ChipFill("إلغاء", false) { ask = false } }
            }
        }
    }
}

/** زر تسجيل الخروج: كبسولة بحد أحمر خفيف */
@Composable
fun LogoutBtn(onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50); val red = if (p.dark) Color(0xFFF08F7A) else Color(0xFFC0392B)
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(sh).background(p.gl).border(1.dp, red.copy(alpha = .45f), sh).tap { onClick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.out, null, tint = red, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); T("تسجيل الخروج", 15.sp, FontWeight.ExtraBold, red)
    }
}

@Composable
fun BioRow(a: Account) {
    val c = LocalContext.current
    var on by remember { mutableStateOf(Bio.saved(c)) }; var msg by remember { mutableStateOf("") }
    fun flip() {
        msg = ""
        if (on) { Bio.disable(c); on = false; msg = "تم إيقاف الدخول بالبصمة"; return }
        val act = c as? androidx.fragment.app.FragmentActivity ?: return
        Bio.enable(act, a) { m -> if (m.isEmpty()) { on = true; msg = "تم حفظ حسابك بالبصمة ✓ تكدر تدخل بيها من شاشة الدخول" } else if (m != "-") msg = m }
    }
    ListCard(listOf(Row3("الدخول بالبصمة", Ic.fp, 2, if (on) "مفعّل على هذا الجهاز" else "سجّل دخولك بعد بالبصمة بدل كتابة البيانات",
        trailing = { Toggle(on) { flip() } }) { flip() }))
    if (msg.isNotEmpty()) Msg(msg, ok = msg.contains("✓") || msg.contains("إيقاف"))
}

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val p = P
    Box(Modifier.size(width = 52.dp, height = 30.dp).clip(RoundedCornerShape(50)).then(if (on) Modifier.background(p.acc) else Modifier.background(p.field).border(1.dp, p.glb, RoundedCornerShape(50))).tap { onChange(!on) }.padding(3.dp),
        contentAlignment = if (on) Alignment.CenterStart else Alignment.CenterEnd) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(if (on) p.onAcc else p.tx2))
    }
}

fun appVersion(c: android.content.Context): String = try { c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "6.0" } catch (_: Throwable) { "6.0" }

val EMS = listOf("👍", "❤️", "😆", "😢", "😡")

/** منشور صفحة المدرسة: إعجاب (5 تفاعلات)، تعليقات، مشاركة، صور وفيديو */
@Composable
fun SchoolPost(r: Rec, onComments: () -> Unit) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    val me = Store.session(c); val uid = me?.uid ?: ""; val key = "u" + Net.okKey(uid)
    var likes by remember(r.id) { mutableStateOf(r.o.optJSONObject("likes") ?: JSONObject()) }
    var shares by remember(r.id) { mutableIntStateOf(r.o.optJSONObject("shares")?.length() ?: 0) }
    var pick by remember { mutableStateOf(false) }
    val mine = if (likes.has(key)) likes.optInt(key, -1) else -1
    fun setLike(i: Int?) {
        val nx = JSONObject(likes.toString()); if (i == null) nx.remove(key) else nx.put(key, i); likes = nx; r.o.put("likes", nx); pick = false
        scope.launch { withContext(Dispatchers.IO) { Store.setRec(c, r.id, "likes/$key", i?.toString() ?: "null") } }
    }
    Glass(Modifier.fillMaxWidth(), pad = 0.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar("", Store.school?.name ?: "", 44.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) { T(Store.school?.name ?: "ثانوية الفارابي", 15.5.sp, FontWeight.ExtraBold, lines = 1, modifier = Modifier.weight(1f, false)); Spacer(Modifier.width(5.dp)); VBadge(16.dp) }
                T((if (r.s("pin") == "1" || r.s("pin") == "true") "📌 مثبّت · " else "") + ago(r.ts), 12.5.sp, FontWeight.SemiBold, p.tx3)
            }
        }
        val tp = r.o.optJSONObject("tp"); val t = r.s("t")
        if (tp != null && t.isNotEmpty()) TextCard(t, tp) else if (t.isNotEmpty()) Column(Modifier.padding(horizontal = 14.dp)) { MoreText(t) }
        Spacer(Modifier.height(6.dp)); PostMedia(r.o)
        // ملخص التفاعلات
        val counts = IntArray(EMS.size); likes.keys().forEach { k -> val v = likes.optInt(k, -1); if (v in EMS.indices) counts[v]++ }
        val tot = counts.sum(); val nc = Net.list(r.o.opt("comments")).sumOf { 1 + ((it as? JSONObject)?.let { x -> Net.list(x.opt("rp")).size } ?: 0) }
        if (tot > 0 || nc > 0 || shares > 0) Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (tot > 0) {
                // فقاعات التفاعلات فوق بعض مثل فيسبوك
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    EMS.indices.sortedByDescending { counts[it] }.filter { counts[it] > 0 }.take(3).forEach { e ->
                        Box(Modifier.size(24.dp).clip(CircleShape).background(p.gl2).border(1.5.dp, p.sep, CircleShape), contentAlignment = Alignment.Center) { EmojiGlyph(EMS[e], 14.sp) }
                    }
                }
                Spacer(Modifier.width(6.dp)); T("$tot", 14.sp, FontWeight.Bold, p.tx2, lines = 1)
            }
            Spacer(Modifier.weight(1f))
            T(listOf(if (nc > 0) "$nc تعليق" else "", if (shares > 0) "$shares مشاركة" else "").filter { it.isNotEmpty() }.joinToString("  ·  "), 13.5.sp, FontWeight.SemiBold, p.tx2, lines = 1)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(p.sep))
        Box {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)) {
                @Composable fun Act(label: String, on: Boolean, modifier: Modifier, icon: @Composable () -> Unit) {
                    Row(modifier.height(46.dp).clip(RoundedCornerShape(14.dp)), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { icon() }
                        Spacer(Modifier.width(6.dp))
                        T(label, 14.5.sp, FontWeight.ExtraBold, if (on) p.acc else p.tx2, lines = 1, lh = 18.sp)
                    }
                }
                Act(if (mine >= 0) listOf("أعجبني", "أحببته", "أضحكني", "أحزنني", "أغضبني")[mine] else "أعجبني", mine >= 0,
                    Modifier.weight(1f).pointerInput(mine) { detectTapGestures(onTap = { pick = false; setLike(if (mine >= 0) null else 0) }, onLongPress = { pick = !pick }) }) {
                    if (mine >= 0) EmojiGlyph(EMS[mine], 19.sp) else Icon(Ic.like, null, tint = p.tx2, modifier = Modifier.size(21.dp))
                }
                Act("تعليق", false, Modifier.weight(1f).tap { onComments() }) { Icon(Ic.chat, null, tint = p.tx2, modifier = Modifier.size(21.dp)) }
                Act("مشاركة", false, Modifier.weight(1f).tap {
                    if (r.o.optJSONObject("shares")?.has(key) != true) { shares++; (r.o.optJSONObject("shares") ?: JSONObject().also { r.o.put("shares", it) }).put(key, 1); scope.launch { withContext(Dispatchers.IO) { Store.setRec(c, r.id, "shares/$key", "1") } } }
                    MediaDl.share(c, ((Store.school?.name ?: "") + "\n\n" + t).trim())
                }) { Icon(Ic.share, null, tint = p.tx2, modifier = Modifier.size(21.dp)) }
            }
        }
        // اختيار التفاعل (ضغطة مطوّلة على أعجبني)
        if (pick) Row(Modifier.padding(start = 12.dp, bottom = 10.dp).shadow(10.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(p.gl2).padding(horizontal = 6.dp, vertical = 4.dp)) {
            EMS.forEachIndexed { i, e -> Box(Modifier.size(48.dp).clip(CircleShape).background(if (mine == i) p.acc.copy(alpha = .2f) else Color.Transparent).tap { pick = false; setLike(if (mine == i) null else i) }, contentAlignment = Alignment.Center) { EmojiGlyph(e, 28.sp) } }
        }
    }
}

/** تعليقات منشور المدرسة: records/r<id>/comments/c<id> مع الردود rp */
@Composable
fun PostComments(r: Rec, dismiss: () -> Unit) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    val me = Store.session(c) ?: return
    var list by remember(r.id) { mutableStateOf(Net.objs(r.o.opt("comments")).sortedBy { it.optLong("ts") }) }
    var text by remember { mutableStateOf("") }; var rp by remember { mutableStateOf<JSONObject?>(null) }; var msg by remember { mutableStateOf("") }
    val admin = me.role == "admin"
    FormSheet("التعليقات", dismiss) {
        if (list.isEmpty()) T("لا توجد تعليقات، كن أول من يعلّق", 14.sp, FontWeight.SemiBold, p.tx2)
        list.forEach { cm ->
            @Composable fun One(x: JSONObject, reply: Boolean, parent: JSONObject?) {
                Row(Modifier.padding(start = if (reply) 40.dp else 0.dp), verticalAlignment = Alignment.Top) {
                    Avatar("", x.optString("n"), 34.dp, logo = x.optInt("a") == 1); Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Column(Modifier.clip(RoundedCornerShape(18.dp)).background(p.field).padding(horizontal = 12.dp, vertical = 8.dp)) {
                            T(x.optString("n") + (if (x.optInt("a") == 1) " ✔️" else ""), 13.sp, FontWeight.ExtraBold, p.acc)
                            if (x.optString("to").isNotEmpty()) T("رداً على " + x.optString("to"), 11.5.sp, FontWeight.Bold, p.tx3)
                            T(x.optString("t"), 15.sp, FontWeight.SemiBold)
                        }
                        Row { T(ago(x.optLong("ts")), 11.5.sp, FontWeight.SemiBold, p.tx3, Modifier.padding(6.dp))
                            if (!reply) T("رد", 12.5.sp, FontWeight.ExtraBold, p.tx2, Modifier.tap { rp = x }.padding(6.dp))
                            if (x.opt("u")?.toString() == me.uid || admin) T("حذف", 12.5.sp, FontWeight.ExtraBold, Color(0xFFC0392B), Modifier.tap {
                                val path = if (parent == null) "comments/c" + x.opt("id") else "comments/c" + parent.opt("id") + "/rp/c" + x.opt("id")
                                scope.launch { if (withContext(Dispatchers.IO) { Store.setRec(c, r.id, path, "null") }) {
                                    if (parent == null) list = list.filter { it.opt("id") != x.opt("id") } else { parent.optJSONObject("rp")?.remove("c" + x.opt("id")); list = list.toList() }
                                    r.o.put("comments", JSONObject().also { o -> list.forEach { o.put("c" + it.opt("id"), it) } })
                                } }
                            }.padding(6.dp))
                        }
                    }
                }
            }
            One(cm, false, null)
            Net.objs(cm.opt("rp")).sortedBy { it.optLong("ts") }.forEach { One(it, true, cm) }
        }
        rp?.let { x -> Row(verticalAlignment = Alignment.CenterVertically) { T("رداً على " + x.optString("n"), 13.sp, FontWeight.Bold, p.acc, Modifier.weight(1f)); T("إلغاء ✕", 13.sp, FontWeight.Bold, p.tx2, Modifier.tap { rp = null }.padding(6.dp)) } }
        Field(text, { text = it }, if (rp != null) "اكتب ردّك..." else "اكتب تعليقاً...", Ic.chat)
        Msg(msg)
        PrimaryBtn("إرسال") {
            val t = text.trim(); if (t.isEmpty()) return@PrimaryBtn
            val id = System.currentTimeMillis(); val o = JSONObject().put("id", id).put("u", me.uid).put("n", if (admin) (Store.school?.name ?: "الإدارة") else me.name).put("t", t).put("ts", id).put("a", if (admin) 1 else 0)
            val parent = rp; if (parent != null) o.put("to", parent.optString("n"))
            val path = if (parent != null) "comments/c" + parent.opt("id") + "/rp/c$id" else "comments/c$id"
            text = ""; rp = null
            scope.launch {
                if (withContext(Dispatchers.IO) { Store.setRec(c, r.id, path, o.toString()) }) {
                    if (parent != null) (parent.optJSONObject("rp") ?: JSONObject().also { parent.put("rp", it) }).put("c$id", o) 
                    list = (if (parent != null) list else list + o).toList(); msg = ""
                    r.o.put("comments", JSONObject().also { oo -> list.forEach { oo.put("c" + it.opt("id"), it) } })
                } else { text = t; msg = "ما انرسل التعليق" }
            }
        }
    }
}
