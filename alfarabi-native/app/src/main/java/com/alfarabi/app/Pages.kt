package com.alfarabi.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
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

fun fmtDate(ts: Long): String = if (ts <= 0) "" else SimpleDateFormat("d MMM yyyy", Locale("ar")).format(Date(ts))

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
        if (n.image.isNotEmpty()) NetImage(n.image, Modifier.fillMaxWidth().height(170.dp))
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(Ic.mega, Tints[0].first, Tints[0].second, 34.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { T(n.title, 16.5.sp, FontWeight.ExtraBold); T(listOf(n.targetLabel, fmtDate(n.ts)).filter { it.isNotEmpty() }.joinToString(" · "), 12.5.sp, FontWeight.SemiBold, p.tx3) }
            }
            if (n.desc.isNotEmpty()) { Spacer(Modifier.height(8.dp)); T(n.desc, 15.sp, FontWeight.SemiBold, p.tx2) }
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

@Composable
fun GradesPage(a: Account, back: (() -> Unit)?) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var form by remember { mutableStateOf(false) }
    tick.let { }
    val list = Store.recs.filter { it.k == "g" }.filter { r ->
        if (a.role == "teacher") Match.norm(r.s("by")) == Match.norm(a.name) || (Match.gradeEq(r.s("gr"), a.grade) && Match.subjKey(r.s("s")) == Match.subjKey(a.subject))
        else Match.same(who(a), r.s("n"))
    }
    var sub by remember { mutableStateOf("") }
    val subjects = list.map { it.s("s") }.filter { it.isNotEmpty() }.distinct()
    Scroll {
        PageHead("الدرجات", if (a.role == "teacher") "درجات مادتك · " + gradeName(a.grade) else "درجات " + who(a), back)
        if (a.role == "teacher") AddBtn("نشر درجة") { form = true }
        if (subjects.size > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("الكل", sub == "") { sub = "" }
            subjects.take(3).forEach { s -> Chip(s, sub == s) { sub = s } }
        }
        val shown = list.filter { sub.isEmpty() || it.s("s") == sub }
        if (shown.isEmpty()) Empty("لا توجد درجات منشورة بعد")
        if (a.role != "teacher" && sub.isEmpty()) EvalsSection(a)
        shown.forEach { r ->
            Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val v = r.s("v"); val num = v.map { ch -> if (ch in '٠'..'٩') '0' + (ch - '٠') else ch }.joinToString("").toDoubleOrNull()
                    val col = when { num == null -> p.acc; num >= 50 -> Color(0xFF3E8A5A); else -> Color(0xFFC0392B) }
                    Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(col.copy(alpha = .14f)), contentAlignment = Alignment.Center) { T(v, 20.sp, FontWeight.ExtraBold, col, lines = 1) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(if (a.role == "teacher") r.s("n") else r.s("s").ifEmpty { "مادة" }, 16.sp, FontWeight.ExtraBold, lines = 1)
                        T(listOf(if (a.role == "teacher") r.s("s") else "", r.s("ex"), r.s("nt")).filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { fmtDate(r.ts) }, 13.sp, FontWeight.SemiBold, p.tx2, lines = 2)
                        if (r.s("by").isNotEmpty() && a.role != "teacher") T("أ. " + r.s("by") + " · " + fmtDate(r.ts), 12.sp, FontWeight.SemiBold, p.tx3, lines = 1)
                    }
                    if (a.role == "teacher" && Match.norm(r.s("by")) == Match.norm(a.name)) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
    }
    if (form) GradeForm(a, { form = false }) { form = false; tick++ }
}

@Composable
fun AbsencePage(a: Account, back: (() -> Unit)?) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var form by remember { mutableStateOf(false) }
    tick.let { }
    val list = Store.recs.filter { it.k == "a" }.filter { r ->
        if (a.role == "teacher") Match.gradeEq(r.s("gr"), a.grade) else Match.same(who(a), r.s("n"))
    }
    Scroll {
        PageHead("الغيابات", if (a.role == "teacher") gradeName(a.grade) else who(a), back)
        if (a.role == "teacher") AddBtn("تسجيل غياب") { form = true }
        if (list.isEmpty()) Empty(if (a.role == "teacher") "لا توجد غيابات مسجلة" else "لا توجد غيابات مسجلة 👏")
        list.forEach { r ->
            Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(Ic.absent, Tints[6].first, Tints[6].second, 40.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(if (a.role == "teacher") r.s("n") else "غياب يوم " + r.s("d"), 16.sp, FontWeight.ExtraBold, lines = 1)
                        T(listOf(if (a.role == "teacher") r.s("d") else "", if (r.s("by").isNotEmpty()) "سجّله: " + r.s("by") else "", fmtDate(r.ts)).filter { it.isNotEmpty() }.joinToString(" · "), 13.sp, FontWeight.SemiBold, p.tx2)
                    }
                    if (a.role == "teacher" && Match.norm(r.s("by")) == Match.norm(a.name)) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
    }
    if (form) AbsenceForm(a, { form = false }) { form = false; tick++ }
}

@Composable
fun PlansPage(a: Account, back: (() -> Unit)?) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }; var form by remember { mutableStateOf(false) }
    tick.let { }
    val now = System.currentTimeMillis()
    val list = Store.recs.filter { it.k == "lp" && (it.o.optLong("exp") == 0L || it.o.optLong("exp") > now) }.filter { r ->
        if (a.role == "teacher") r.s("tid") == a.uid || Match.norm(r.s("by")) == Match.norm(a.name) else Match.gradeEq(r.s("gr"), a.grade) || r.s("gr") == a.grade
    }
    Scroll {
        PageHead("التحاضير", gradeName(a.grade) + if (a.role == "teacher") " · " + a.subject else "", back)
        if (a.role == "teacher") AddBtn("تحضير جديد") { form = true }
        if (list.isEmpty()) Empty("لا توجد تحاضير منشورة بعد")
        list.forEach { r ->
            Glass(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(Ic.clip, Tints[3].first, Tints[3].second, 40.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(r.s("title").ifEmpty { "تحضير" }, 16.5.sp, FontWeight.ExtraBold)
                        T(listOf(r.s("s"), if (r.s("by").isNotEmpty()) "أ. " + r.s("by") else "", fmtDate(r.ts)).filter { it.isNotEmpty() }.joinToString(" · "), 13.sp, FontWeight.SemiBold, p.tx2)
                    }
                    if (a.role == "teacher" && (r.s("tid") == a.uid || Match.norm(r.s("by")) == Match.norm(a.name))) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
                if (r.s("d").isNotEmpty()) { Spacer(Modifier.height(10.dp)); T(r.s("d"), 15.sp, FontWeight.SemiBold, p.tx) }
            }
        }
    }
    if (form) PlanForm(a, { form = false }) { form = false; tick++ }
}

@Composable
fun AnnsPage(a: Account, back: (() -> Unit)?) {
    val list = annsFor(a)
    val imp = Store.recs.filter { it.k == "imp" }.take(20)
    Scroll {
        PageHead("الإعلانات", "إعلانات وتبليغات المدرسة", back)
        if (list.isEmpty() && imp.isEmpty()) Empty("لا توجد إعلانات حالياً")
        imp.forEach { r -> AnnCard(Ann(r.id, r.s("title"), r.s("body"), "", "all", r.s("from"), r.ts)) }
        list.forEach { AnnCard(it) }
    }
}

@Composable
fun SchoolPage(back: () -> Unit) {
    val p = P; val s = Store.school; val c = LocalContext.current
    Scroll {
        Row { BackCircle(back) }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(120.dp).shadow(16.dp, CircleShape).clip(CircleShape).background(Color.White).border(4.dp, Color.White, CircleShape)) {
                if (!s?.logo.isNullOrEmpty()) NetImage(s!!.logo, Modifier.fillMaxSize())
                else Image(painterResource(R.drawable.school_logo), null, Modifier.fillMaxSize().padding(10.dp), contentScale = ContentScale.Fit)
            }
            Spacer(Modifier.height(12.dp))
            T(s?.name ?: "ثانوية الفارابي الأهلية للبنين", 24.sp, FontWeight.ExtraBold, align = TextAlign.Center)
            T("${s?.students?.size ?: 0} طالب · ${s?.teachers?.size ?: 0} مدرّس", 14.sp, FontWeight.SemiBold, p.tx2)
        }
        val phones = s?.phones?.filter { it.isNotBlank() } ?: emptyList()
        if (!s?.bio.isNullOrBlank()) Glass(Modifier.fillMaxWidth()) { T(s!!.bio, 15.sp, FontWeight.SemiBold, p.tx2, Modifier.fillMaxWidth(), TextAlign.Center) }
        if (phones.isNotEmpty()) ListCard(phones.mapIndexed { i, ph ->
            Row3(ph, Ic.phone, 2, s?.phoneLabels?.getOrNull(i)?.ifBlank { null } ?: "اتصال بالمدرسة") { try { c.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph"))) } catch (_: Throwable) {} }
        })
        val links = s?.links?.filter { it.second.isNotBlank() } ?: emptyList()
        if (links.isNotEmpty()) ListCard(links.mapIndexed { i, l -> Row3(l.first.ifBlank { "رابط" }, Ic.info, i + 3, l.second) { try { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l.second))) } catch (_: Throwable) {} } })
        val posts = Store.recs.filter { it.k == "p" && it.s("t").isNotBlank() }.sortedWith(compareByDescending<Rec> { it.s("pin") == "1" }.thenByDescending { it.ts })
        if (posts.isNotEmpty()) {
            T("منشورات المدرسة", 19.sp, FontWeight.ExtraBold)
            posts.take(10).forEach { r ->
                Glass(Modifier.fillMaxWidth()) {
                    T((if (r.s("pin") == "1") "📌 " else "") + fmtDate(r.ts), 12.5.sp, FontWeight.SemiBold, p.tx3)
                    Spacer(Modifier.height(6.dp)); T(r.s("t"), 15.sp, FontWeight.SemiBold)
                }
            }
        }
        val anns = s?.anns ?: emptyList()
        if (anns.isNotEmpty()) { T("إعلانات المدرسة", 19.sp, FontWeight.ExtraBold); anns.take(5).forEach { AnnCard(it) } }
    }
}

@Composable
fun AccountPage(a: Account, back: () -> Unit) {
    Scroll {
        PageHead("حسابي", "", back)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).clip(CircleShape).background(P.accB), contentAlignment = Alignment.Center) { T(a.first.take(1), 40.sp, FontWeight.ExtraBold, Color.White) }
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
        ListCard(listOf(
            Row3("حسابي", Ic.user, 1, a.name) { nav.go(Route("account")) },
            Row3("الوضع الداكن", Ic.moon, 3, if (dark) "مفعّل" else "متوقف", trailing = { Toggle(dark) { onDark(it) } }) { onDark(!dark) }
        ))
        if (a.role != "admin") BioRow(a)
        UpdateCard()
        ListCard(listOf(Row3("عن التطبيق", Ic.info, 5, "ثانوية الفارابي · نسخة أصلية " + appVersion(LocalContext.current), onClick = null)))
        ListCard(listOf(Row3("تسجيل الخروج", Ic.out, 6) { ask = true }))
        if (ask) Glass(Modifier.fillMaxWidth()) {
            T("متأكد تريد تسجيل الخروج؟", 17.sp, FontWeight.ExtraBold); Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { PrimaryBtn("خروج", onClick = onLogout) }
                Box(Modifier.weight(1f)) { ChipFill("إلغاء", false) { ask = false } }
            }
        }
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
    Box(Modifier.size(width = 52.dp, height = 30.dp).clip(RoundedCornerShape(50)).then(if (on) Modifier.background(p.accB) else Modifier.background(p.sep)).clickable { onChange(!on) }.padding(3.dp),
        contentAlignment = if (on) Alignment.CenterStart else Alignment.CenterEnd) {
        Box(Modifier.size(24.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(Color.White))
    }
}

fun appVersion(c: android.content.Context): String = try { c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "6.0" } catch (_: Throwable) { "6.0" }
