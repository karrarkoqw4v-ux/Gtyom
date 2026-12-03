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

@Composable
fun Field(value: String, onChange: (String) -> Unit, hint: String, icon: ImageVector, password: Boolean = false, kb: KeyboardType = KeyboardType.Text) {
    val p = P; val sh = RoundedCornerShape(20.dp)
    Row(Modifier.fillMaxWidth().height(58.dp).clip(sh).background(p.field).border(1.dp, p.glb, sh).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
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
fun GradePick(sel: String, grades: List<String> = listOf("1", "2", "3", "4", "5"), onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("الصف", 14.sp, FontWeight.Bold, P.tx2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            grades.take(3).forEach { g -> Box(Modifier.weight(1f)) { ChipFill(gradeName(g), sel == g) { onPick(g) } } }
        }
        if (grades.size > 3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            grades.drop(3).forEach { g -> Box(Modifier.weight(1f)) { ChipFill(gradeName(g), sel == g) { onPick(g) } } }
        }
    }
}

@Composable
fun ChipFill(text: String, on: Boolean, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(16.dp)
    Box(Modifier.fillMaxWidth().height(46.dp).clip(sh).then(if (on) Modifier.background(p.accB) else Modifier.background(p.field).border(1.dp, p.glb, sh))
        .clickable { onClick() }, contentAlignment = Alignment.Center) {
        T(text, 13.5.sp, FontWeight.Bold, if (on) Color.White else p.tx, lines = 1)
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

@Composable
fun LoginFlow(onIn: (Account) -> Unit) {
    var step by remember { mutableStateOf("roles") }
    val back = { step = "roles" }
    androidx.activity.compose.BackHandler(enabled = step != "roles") { back() }
    WarmBg {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (step) {
                "roles" -> Roles { step = it }
                "student" -> StudentLogin(back, onIn)
                "teacher" -> TeacherLogin(back, onIn)
                "parent" -> ParentLogin(back, onIn)
                "admin" -> AdminNote(back)
            }
        }
    }
}

@Composable
private fun Logo(size: Int = 108) {
    Box(Modifier.size(size.dp).shadow(18.dp, CircleShape).clip(CircleShape).background(Color.White).border(4.dp, Color.White, CircleShape)) {
        Image(painterResource(R.drawable.school_logo), null, Modifier.fillMaxSize().padding(10.dp), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun Roles(pick: (String) -> Unit) {
    Spacer(Modifier.height(20.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Logo() }
    T("ثانوية الفارابي", 32.sp, FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center, lh = 44.sp)
    T("الأهلية للبنين · اختر نوع حسابك", 15.sp, FontWeight.SemiBold, P.tx2, Modifier.fillMaxWidth(), TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    RoleRow("طالب", "ادخل بمعرّفك وكلمة السر", Ic.user, 0) { pick("student") }
    RoleRow("مدرّس", "ادخل بمعرّف المدرّس", Ic.teacher, 1) { pick("teacher") }
    RoleRow("ولي أمر", "تابع درجات وغيابات ابنك", Ic.users, 2) { pick("parent") }
    RoleRow("الإدارة", "لوحة إدارة المدرسة", Ic.shield, 3) { pick("admin") }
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
private fun StudentLogin(back: () -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current
    var name by remember { mutableStateOf("") }; var id by remember { mutableStateOf("") }; var pw by remember { mutableStateOf("") }; var g by remember { mutableStateOf("") }
    PageHead("دخول الطالب", "اكتب بياناتك كما أعطتها لك الإدارة", back)
    Glass(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(name, { name = it }, "الاسم الثلاثي", Ic.user)
            Field(id, { id = it }, "معرّف الطالب", Ic.id)
            Field(pw, { pw = it }, "كلمة السر", Ic.lock, password = true)
            GradePick(g) { g = it }
        }
    }
    Busy({ Auth.student(c, name, id, pw, g) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
}

private val SUBJECTS = listOf("الإسلامية", "العربي", "الإنكليزي", "الرياضيات", "الفيزياء", "الكيمياء", "الأحياء", "الاجتماعيات", "الحاسوب", "الرياضة", "الفنية")

@Composable
private fun TeacherLogin(back: () -> Unit, onIn: (Account) -> Unit) {
    val c = LocalContext.current
    var name by remember { mutableStateOf("") }; var id by remember { mutableStateOf("") }; var g by remember { mutableStateOf("") }; var sub by remember { mutableStateOf("") }
    val subs = remember(Store.school) { (Store.school?.teachers?.map { it.subject.trim() }?.filter { it.isNotEmpty() }?.distinct() ?: emptyList()).ifEmpty { SUBJECTS } }
    PageHead("دخول المدرّس", "معرّفك واسمك ومادتك كما بسجل الإدارة", back)
    Glass(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(name, { name = it }, "الاسم الثلاثي", Ic.user)
            Field(id, { id = it.uppercase() }, "معرّف المدرّس", Ic.id)
            GradePick(g) { g = it }
            T("المادة", 14.sp, FontWeight.Bold, P.tx2)
            subs.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { s -> Box(Modifier.weight(1f)) { ChipFill(s, sub == s) { sub = s } } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    Busy({ Auth.teacher(c, name, id, g, sub) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
}

@Composable
private fun ParentLogin(back: () -> Unit, onIn: (Account) -> Unit) {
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
                GradePick(g) { g = it }
                Field(ph, { ph = it }, "رقم الهاتف (7xxxxxxxxx)", Ic.phone, kb = KeyboardType.Phone)
                Field(code, { code = it }, "معرّف الابن أو كلمة سره", Ic.lock)
            }
        }
        Busy({ Auth.parentNew(c, pn, ch, g, ph, code) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
    } else {
        var ch by remember { mutableStateOf("") }; var pw by remember { mutableStateOf("") }
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(ch, { ch = it }, "اسم الابن الثلاثي", Ic.users)
                Field(pw, { pw = it }, "كلمة سر الطالب", Ic.lock, password = true)
            }
        }
        Busy({ Auth.parentPrev(c, ch, pw) }, onIn) { go, busy, msg -> Msg(msg); PrimaryBtn("دخول", busy = busy, onClick = go) }
    }
}

@Composable
private fun AdminNote(back: () -> Unit) {
    PageHead("الإدارة", "", back)
    Empty("لوحة الإدارة الأصلية قيد البناء بالمرحلة الثانية. استخدم التطبيق الحالي لحساب الإدارة مؤقتاً.")
}
