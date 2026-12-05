package com.alfarabi.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.fragment.app.FragmentActivity

@Composable
fun Field(value: String, onChange: (String) -> Unit, hint: String, icon: ImageVector, password: Boolean = false, kb: KeyboardType = KeyboardType.Text) {
    val p = P; val sh = RoundedCornerShape(20.dp)
    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(sh).background(p.field).border(1.dp, p.glb, sh).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = p.acc, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) T(hint, 15.sp, FontWeight.SemiBold, p.tx3)
            BasicTextField(value, onChange, singleLine = true, cursorBrush = SolidColor(p.acc), modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = p.tx),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = kb))
        }
    }
}

@Composable
fun GradePick(sel: String, grades: List<String> = MID, onPick: (String) -> Unit) {
    val p = P
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("الصف", 14.sp, FontWeight.Bold, p.tx2)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            grades.forEach { g ->
                val on = sel == g; val sh = RoundedCornerShape(18.dp)
                val parts = gradeName(g).split(" ", limit = 2)
                Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 58.dp).clip(sh).then(if (on) Modifier.background(p.accB) else Modifier.background(p.field).border(1.dp, p.glb, sh))
                    .clickable { onPick(g) }.padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    T(parts[0], 16.sp, FontWeight.ExtraBold, if (on) Color.White else p.tx, align = TextAlign.Center, lh = 22.sp)
                    if (parts.size > 1) T(parts[1], 12.sp, FontWeight.SemiBold, if (on) Color(0xE6FFFFFF) else p.tx2, align = TextAlign.Center, lh = 16.sp)
                }
            }
        }
    }
}

@Composable
fun ChipFill(text: String, on: Boolean, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(16.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(sh).then(if (on) Modifier.background(p.accB) else Modifier.background(p.field).border(1.dp, p.glb, sh))
        .clickable { onClick() }.padding(horizontal = 6.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        T(text, 14.sp, FontWeight.Bold, if (on) Color.White else p.tx, align = TextAlign.Center, lh = 20.sp)
    }
}

@Composable
fun Msg(text: String, ok: Boolean = false) {
    if (text.isEmpty()) return
    val p = P
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (ok) Color(0x224F9A6A) else Color(0x22C0392B)).padding(12.dp)) {
        T(text, 14.sp, FontWeight.Bold, if (ok) Color(0xFF3E8A5A) else (if (p.dark) Color(0xFFFF9C8A) else Color(0xFFB03A2E)), Modifier.fillMaxWidth(), TextAlign.Center)
    }
}

val MID = listOf("1", "2", "3"); val PREP = listOf("4", "5")

/** مواد كل صف (نفس قائمة التطبيق الحالي) + أي مادة مسجلة للمدرّسين بهذا الصف */
val SUBJECTS = mapOf(
    "1" to listOf("اللغة العربية", "اللغة الإنكليزية", "التربية الإسلامية", "الاجتماعيات", "الأحياء", "الفيزياء", "الكيمياء", "الرياضيات", "التربية الأخلاقية", "التربية الرياضية"),
    "2" to listOf("اللغة العربية", "اللغة الإنكليزية", "التربية الإسلامية", "الاجتماعيات", "الأحياء", "الفيزياء", "الكيمياء", "الرياضيات", "التربية الأخلاقية", "التربية الرياضية"),
    "3" to listOf("اللغة العربية والأدب", "اللغة الإنكليزية", "التربية الإسلامية", "الاجتماعيات", "الأحياء", "الفيزياء", "الكيمياء", "الرياضيات"),
    "4" to listOf("اللغة العربية والأدب", "اللغة الإنكليزية", "التربية الإسلامية", "الأحياء", "الفيزياء", "الكيمياء", "الرياضيات"),
    "5" to listOf("اللغة العربية والأدب", "اللغة الإنكليزية", "التربية الإسلامية", "الأحياء", "الفيزياء", "الكيمياء", "الرياضيات")
)
fun subjectsFor(g: String): List<String> {
    val base = SUBJECTS[g] ?: emptyList()
    val extra = Store.school?.teachers?.filter { Match.gradeEq(it.grade, g) }?.map { it.subject.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    return (base + extra.filter { e -> base.none { Match.subjKey(it) == Match.subjKey(e) } }).distinct()
}

@Composable
fun LoginFlow(onIn: (Account) -> Unit) {
    val c = LocalContext.current
    var stage by remember { mutableStateOf(Store.prefs(c).getString("stage", "") ?: "") }
    var step by remember { mutableStateOf("stage") }
    fun back() { step = when (step) { "roles", "myacc", "admin" -> "stage"; "stage" -> "stage"; else -> "roles" } }
    androidx.activity.compose.BackHandler(enabled = step != "stage") { back() }
    val grades = if (stage == "prep") PREP else MID
    AnimBg {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (step) {
                "stage" -> Stages({ st -> stage = st; Store.prefs(c).edit().putString("stage", st).apply(); step = "roles" }, { step = it }, onIn)
                "roles" -> Roles(stage) { step = it }
                "student" -> StudentLogin(grades, ::back, onIn)
                "teacher" -> TeacherLogin(grades, ::back, onIn)
                "parent" -> ParentLogin(grades, ::back, onIn)
                "myacc" -> MyAccount(::back, onIn)
                "scan" -> PublicScanner(::back)
                "admin" -> AdminLogin(stage, ::back, onIn)
            }
        }
    }
}

@Composable
private fun Logo(size: Int = 108) {
    val ph = if (Anim.on) rememberInfiniteTransition(label = "lg").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "p").value else .3f
    Box(Modifier.size((size + 44).dp).drawBehind {
        for (k in 0 until 2) { val r = ((ph + k * .5f) % 1f); drawCircle(Color(0xFFC9633F).copy(alpha = (1f - r) * .35f), radius = size.dp.toPx() / 2 + r * 22.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(3f)) }
    }, contentAlignment = Alignment.Center) { LogoCore(size) }
}

@Composable
private fun LogoCore(size: Int) {
    Box(Modifier.size(size.dp).shadow(18.dp, CircleShape).clip(CircleShape).background(Color.White).border(4.dp, Color.White, CircleShape)) {
        Image(painterResource(R.drawable.school_logo), null, Modifier.fillMaxSize().padding(10.dp), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun Stages(pick: (String) -> Unit, go: (String) -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current; var msg by remember { mutableStateOf("") }
    Spacer(Modifier.height(16.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Logo() }
    T("ثانوية الفارابي الأهلية", 30.sp, FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center, lh = 42.sp)
    T("أهلاً بك، اختر مرحلتك الدراسية", 15.sp, FontWeight.SemiBold, P.tx2, Modifier.fillMaxWidth(), TextAlign.Center)
    Spacer(Modifier.height(4.dp))
    RoleRow("المرحلة المتوسطة", "الأول · الثاني · الثالث متوسط", Ic.school, 0) { pick("mid") }
    RoleRow("المرحلة الإعدادية", "الرابع العلمي · الخامس العلمي", Ic.book, 1) { pick("prep") }
    Spacer(Modifier.height(4.dp))
    val rows = buildList {
        if (Bio.saved(c)) add(Row3("الدخول بالبصمة", Ic.fp, 2, Bio.savedName(c)) {
            (c as? FragmentActivity)?.let { a -> Bio.login(a) { acc, m -> if (acc != null) onIn(acc) else msg = m } }
        })
        add(Row3("معرفة حسابي", Ic.id, 4, "عبر باركود البطاقة أو البصمة") { go("myacc") })
        add(Row3("الإدارة", Ic.shield, 3, "لوحة إدارة المدرسة") { go("admin") })
    }
    ListCard(rows)
    Msg(msg)
}

@Composable
private fun Roles(stage: String, pick: (String) -> Unit) {
    PageHead(if (stage == "prep") "المرحلة الإعدادية" else "المرحلة المتوسطة", "اختر نوع حسابك", { pick("stage") })
    RoleRow("طالب", "ادخل بمعرّفك وكلمة السر", Ic.user, 0) { pick("student") }
    RoleRow("مدرّس", "ادخل بمعرّف المدرّس ومادتك", Ic.teacher, 1) { pick("teacher") }
    RoleRow("ولي أمر", "تابع درجات وغيابات ابنك", Ic.users, 2) { pick("parent") }
    RoleRow("ماسح الدراسة", "ماسح القراءة والرياضيات بدون تسجيل دخول", Ic.scan, 4) { pick("scan") }
}

@Composable
private fun MyAccount(back: () -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf("") }; var found by remember { mutableStateOf<Student?>(null) }; var busy by remember { mutableStateOf(false) }
    var scan by remember { mutableStateOf(false) }
    if (scan && found == null) { ScanCard({ scan = false }) { found = it; scan = false }; return }
    PageHead("معرفة حسابي", "اختر طريقة التحقق من هويتك", back)
    val st = found
    if (st == null) {
        RoleRow("مسح باركود البطاقة", "بالكاميرا أو من صورة بالجهاز", Ic.scan, 2) { msg = ""; scan = true }
        RoleRow("الدخول بالبصمة", if (Bio.saved(c)) Bio.savedName(c) else "فعّلها أولاً من داخل حسابك: الإعدادات ← الدخول بالبصمة", Ic.fp, 3) {
            msg = ""; (c as? FragmentActivity)?.let { a -> Bio.login(a) { acc, m -> if (acc != null) onIn(acc) else msg = m } }
        }
        Glass(Modifier.fillMaxWidth()) { T("لحماية حسابات الطلاب، ما تنعرض معلومات أي حساب بكتابة الاسم فقط.", 13.5.sp, FontWeight.SemiBold, P.tx2) }
        if (busy) Msg("جاري التحقق...", true)
        Msg(msg)
    } else {
        var show by remember { mutableStateOf(false) }
        Glass(Modifier.fillMaxWidth()) {
            T("تم التحقق ✓", 18.sp, FontWeight.ExtraBold, Color(0xFF3E8A5A)); Spacer(Modifier.height(8.dp))
            Info("الاسم الثلاثي", st.name); Info("الصف", gradeName(st.grade)); Info("معرّف الحساب", st.accountId)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Info("كلمة السر", if (show) st.password else "••••••") }
                T(if (show) "إخفاء" else "إظهار", 14.sp, FontWeight.Bold, P.acc, Modifier.clickable { show = !show }.padding(8.dp))
            }
        }
        Busy({ Auth.enterStudent(c, st) }, onIn) { go, b, m -> Msg(m); PrimaryBtn("دخول لحسابي", busy = b, onClick = go) }
    }
}

@Composable
private fun Info(k: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { T(k, 14.sp, FontWeight.SemiBold, P.tx2, Modifier.width(110.dp)); T(v, 15.sp, FontWeight.ExtraBold) }
}

@Composable
private fun RoleRow(t: String, s: String, ic: ImageVector, ci: Int, onClick: () -> Unit) {
    Glass(Modifier.fillMaxWidth(), pad = 14.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(ic, Tints[ci].first, Tints[ci].second, 50.dp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { T(t, 18.sp, FontWeight.ExtraBold); T(s, 13.5.sp, FontWeight.SemiBold, P.tx2) }
            Icon(Ic.chev, null, tint = P.tx3, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun Busy(run: suspend () -> Auth.Res, onIn: (Account) -> Unit, content: @Composable (go: () -> Unit, busy: Boolean, msg: String) -> Unit) {
    val scope = rememberCoroutineScope(); var busy by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }
    content({ if (!busy) { busy = true; msg = ""; scope.launch { val r = withContext(Dispatchers.IO) { run() }; busy = false; if (r.acc != null) onIn(r.acc) else msg = r.err } } }, busy, msg)
}

@Composable
private fun StudentLogin(grades: List<String>, back: () -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current
    var name by remember { mutableStateOf("") }; var id by remember { mutableStateOf("") }; var pw by remember { mutableStateOf("") }; var g by remember { mutableStateOf("") }
    PageHead("دخول الطالب", "اكتب بياناتك كما أعطتها لك الإدارة", back)
    Glass(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(name, { name = it }, "الاسم الثلاثي", Ic.user)
            Field(id, { id = it }, "معرّف الطالب", Ic.id)
            Field(pw, { pw = it }, "كلمة السر", Ic.lock, password = true)
            GradePick(g, grades) { g = it }
        }
    }
    Busy({ Auth.student(c, name, id, pw, g) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
}

@Composable
private fun TeacherLogin(grades: List<String>, back: () -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current
    var name by remember { mutableStateOf("") }; var id by remember { mutableStateOf("") }; var g by remember { mutableStateOf("") }; var sub by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(false) }; var hint by remember { mutableStateOf("") }
    PageHead("دخول المدرّس", "اكتب بياناتك كما بسجل الإدارة", back)
    Glass(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(name, { name = it }, "الاسم الثلاثي", Ic.user)
            Field(id, { id = it.uppercase() }, "معرّف المدرّس", Ic.id)
            GradePick(g, grades) { if (it != g) sub = ""; g = it; hint = "" }
            SelectField(if (sub.isEmpty()) "اختيار المادة" else sub, sub.isNotEmpty(), Ic.book) { if (g.isEmpty()) hint = "اختر الصف أولاً حتى تطلع مواده" else pick = true }
            if (hint.isNotEmpty()) T(hint, 13.sp, FontWeight.Bold, P.acc)
        }
    }
    Busy({ Auth.teacher(c, name, id, g, sub) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
    if (pick) PickSheet("مواد " + gradeName(g), subjectsFor(g), sub, { pick = false }) { sub = it; pick = false }
}

/** حقل اختيار يفتح قائمة */
@Composable
fun SelectField(text: String, filled: Boolean, icon: ImageVector, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(20.dp)
    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(sh).background(p.field).border(1.dp, p.glb, sh).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = p.acc, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp))
        T(text, 16.sp, if (filled) FontWeight.Bold else FontWeight.SemiBold, if (filled) p.tx else p.tx3, Modifier.weight(1f), lines = 1)
        Icon(Ic.down, null, tint = p.tx3, modifier = Modifier.size(20.dp))
    }
}

/** قائمة اختيار منبثقة من الأسفل */
@Composable
fun PickSheet(title: String, items: List<String>, sel: String, dismiss: () -> Unit, onPick: (String) -> Unit) {
    androidx.compose.ui.window.Dialog(dismiss, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { dismiss() }, contentAlignment = Alignment.BottomCenter) {
                val p = P; val sh = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
                Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).clip(sh).background(if (p.dark) Color(0xFF2A2420) else Color(0xFFFFFAF3))
                    .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.navigationBarsPadding().padding(18.dp)) {
                    Box(Modifier.align(Alignment.CenterHorizontally).size(width = 44.dp, height = 5.dp).clip(RoundedCornerShape(50)).background(p.sep))
                    Spacer(Modifier.height(12.dp)); T(title, 20.sp, FontWeight.ExtraBold); Spacer(Modifier.height(8.dp))
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        items.forEach { it ->
                            val on = it == sel
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).then(if (on) Modifier.background(p.gl2) else Modifier).clickable { onPick(it) }.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                T(it, 16.sp, FontWeight.Bold, if (on) p.acc else p.tx, Modifier.weight(1f))
                                if (on) Icon(Ic.check, null, tint = p.acc, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentLogin(grades: List<String>, back: () -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current
    var mode by remember { mutableStateOf("new") }
    PageHead("دخول ولي الأمر", "", back)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) { ChipFill("تسجيل جديد", mode == "new") { mode = "new" } }
        Box(Modifier.weight(1f)) { ChipFill("مسجّل سابقاً", mode == "old") { mode = "old" } }
    }
    if (mode == "new") {
        var pn by remember { mutableStateOf("") }; var ch by remember { mutableStateOf("") }; var g by remember { mutableStateOf("") }
        var ph by remember { mutableStateOf("") }; var code by remember { mutableStateOf("") }
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(pn, { pn = it }, "اسمك", Ic.user)
                Field(ch, { ch = it }, "اسم الابن الثلاثي", Ic.users)
                GradePick(g, grades) { g = it }
                Field(ph, { ph = it }, "رقم الهاتف (7xxxxxxxxx)", Ic.phone, kb = KeyboardType.Phone)
                Field(code, { code = it }, "معرّف الابن أو كلمة سره", Ic.lock)
            }
        }
        Busy({ Auth.parentNew(c, pn, ch, g, ph, code) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
    } else {
        var ch by remember { mutableStateOf("") }; var pw by remember { mutableStateOf("") }; var me by remember { mutableStateOf("") }
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(ch, { ch = it }, "اسم الابن الثلاثي", Ic.users)
                Field(pw, { pw = it }, "كلمة سر الطالب", Ic.lock, password = true)
                Field(me, { me = it }, "اسمك (اختياري)", Ic.user)
            }
        }
        Busy({ Auth.parentPrev(c, ch, pw, me) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
    }
}
