package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** زر «نشر جديد» أعلى صفحات المدرّس */
@Composable
fun AddBtn(text: String, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    Row(Modifier.heightIn(min = 46.dp).clip(sh).background(p.acc).tap { onClick() }.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(Ic.plus, null, tint = p.onAcc, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp)); T(text, 14.5.sp, FontWeight.ExtraBold, p.onAcc, lines = 1)
    }
}

/** خيار صغير (للنماذج: الصف، المدة) */
@Composable
fun SmallChip(text: String, on: Boolean, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    Box(Modifier.heightIn(min = 34.dp).clip(sh).then(if (on) Modifier.background(p.acc) else Modifier.background(p.gl).border(1.dp, p.glb, sh)).tap { onClick() }.padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        T(text, 13.5.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) p.onAcc else p.tx, lines = 1, lh = 18.sp)
    }
}

/** أيقونة حذف صغيرة مع تأكيد */
@Composable
fun DelIcon(onDel: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (!ask) Box(Modifier.size(36.dp).clip(CircleShape).tap { ask = true }, contentAlignment = Alignment.Center) { Icon(Ic.trash, "حذف", tint = P.tx3, modifier = Modifier.size(19.dp)) }
    else Row(verticalAlignment = Alignment.CenterVertically) {
        T("حذف؟", 13.sp, FontWeight.ExtraBold, Color(0xFFC0392B), Modifier.tap { ask = false; onDel() }.padding(6.dp))
        T("لا", 13.sp, FontWeight.Bold, P.tx2, Modifier.tap { ask = false }.padding(6.dp))
    }
}

/** نافذة نموذج منبثقة من الأسفل */
@Composable
fun FormSheet(title: String, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(dismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(remember { MutableInteractionSource() }, null) { dismiss() }, contentAlignment = Alignment.BottomCenter) {
                val p = P; val sh = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
                Column(Modifier.fillMaxWidth().heightIn(max = 700.dp).clip(sh).background(p.gl2)
                    .clickable(remember { MutableInteractionSource() }, null) {}.imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.align(Alignment.CenterHorizontally).size(width = 44.dp, height = 5.dp).clip(RoundedCornerShape(50)).background(p.sep))
                    T(title, 21.sp, FontWeight.ExtraBold)
                    content()
                }
            }
        }
    }
}

/** حقل نص متعدد الأسطر */
@Composable
fun Area(value: String, onChange: (String) -> Unit, hint: String) {
    val p = P; val sh = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = 110.dp).clip(sh).background(p.field).border(1.dp, p.glb, sh).padding(16.dp)) {
        if (value.isEmpty()) T(hint, 15.sp, FontWeight.SemiBold, p.tx3)
        BasicTextField(value, onChange, Modifier.fillMaxWidth(), cursorBrush = SolidColor(p.acc),
            textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
    }
}

fun myStudents(a: Account): List<String> = Store.school?.students?.filter { Match.gradeEq(it.grade, a.grade) }?.map { it.name }?.sorted() ?: emptyList()

/** يشغّل النشر بالخلفية ويرجع النتيجة */
@Composable
fun rememberPublisher(): (JSONObject, (Boolean) -> Unit) -> Unit {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    return { r, done -> scope.launch { val ok = withContext(Dispatchers.IO) { Store.addRec(c, r) }; done(ok) } }
}

@Composable
fun GradeForm(a: Account, dismiss: () -> Unit, done: () -> Unit) {
    var st by remember { mutableStateOf("") }; var ex by remember { mutableStateOf("") }; var v by remember { mutableStateOf("") }; var nt by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var gg by remember { mutableStateOf(a.grade.take(1).takeIf { it in a.stageGrades } ?: a.stageGrades.first()) }
    val pub = rememberPublisher()
    FormSheet("نشر درجة · " + a.subject, dismiss) {
        GradePick(gg, a.stageGrades) { gg = it; st = "" }
        SelectField(st.ifEmpty { "اختيار الطالب" }, st.isNotEmpty(), Ic.user) { pick = true }
        Field(ex, { ex = it }, "نوع الامتحان (مثلاً: الشهر الأول)", Ic.clip)
        Field(v, { v = it.take(6) }, "الدرجة", Ic.star, kb = KeyboardType.Number)
        Field(nt, { nt = it }, "ملاحظة (اختياري)", Ic.info)
        Msg(msg)
        PrimaryBtn("نشر الدرجة", busy = busy) {
            if (st.isEmpty()) { msg = "اختر الطالب"; return@PrimaryBtn }
            if (v.isBlank()) { msg = "اكتب الدرجة"; return@PrimaryBtn }
            val id = System.currentTimeMillis(); busy = true
            pub(JSONObject().put("id", id).put("k", "g").put("gr", gg).put("n", st).put("s", a.subject).put("v", v.trim()).put("nt", nt.trim()).put("ex", ex.trim()).put("ts", id).put("by", a.name)) { ok ->
                busy = false; if (ok) done() else msg = "ما انحفظت، تأكد من الإنترنت" }
        }
    }
    if (pick) PickSheet("طلاب " + gradeName(gg), studentsOf(gg), st, { pick = false }) { st = it; pick = false }
}

@Composable
fun AbsenceForm(a: Account, dismiss: () -> Unit, done: () -> Unit) {
    var st by remember { mutableStateOf("") }; var d by remember { mutableStateOf(todayName().takeIf { it in DAYS5 } ?: "الأحد") }
    var pick by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var gg by remember { mutableStateOf(a.grade.take(1).takeIf { it in a.stageGrades } ?: a.stageGrades.first()) }
    val pub = rememberPublisher()
    FormSheet("تسجيل غياب · " + a.subject, dismiss) {
        GradePick(gg, a.stageGrades) { gg = it; st = "" }
        SelectField(st.ifEmpty { "اختيار الطالب" }, st.isNotEmpty(), Ic.user) { pick = true }
        T("اليوم", 14.sp, FontWeight.Bold, P.tx2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { DAYS5.take(3).forEach { x -> Box(Modifier.weight(1f)) { ChipFill(x, d == x) { d = x } } } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { DAYS5.drop(3).forEach { x -> Box(Modifier.weight(1f)) { ChipFill(x, d == x) { d = x } } }; Spacer(Modifier.weight(1f)) }
        Msg(msg)
        PrimaryBtn("تسجيل الغياب", busy = busy) {
            if (st.isEmpty()) { msg = "اختر الطالب"; return@PrimaryBtn }
            val id = System.currentTimeMillis(); busy = true
            pub(JSONObject().put("id", id).put("k", "a").put("gr", gg).put("n", st).put("d", d).put("ts", id).put("by", a.name)) { ok ->
                busy = false; if (ok) done() else msg = "ما انحفظ، تأكد من الإنترنت" }
        }
    }
    if (pick) PickSheet("طلاب " + gradeName(gg), studentsOf(gg), st, { pick = false }) { st = it; pick = false }
}

@Composable
fun PlanForm(a: Account, old: Rec?, dismiss: () -> Unit, done: () -> Unit) {
    var t by remember { mutableStateOf(old?.s("title") ?: "") }; var d by remember { mutableStateOf(old?.s("d") ?: "") }
    val grades = if (a.grade.take(1) in listOf("4", "5")) listOf("4", "5") else listOf("1", "2", "3")
    var g by remember { mutableStateOf(old?.s("gr")?.take(1) ?: a.grade.take(1).ifEmpty { "" }) }
    var h by remember { mutableIntStateOf(old?.s("hrs")?.toIntOrNull() ?: 24) }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    val imgs = remember { mutableStateListOf<String>().apply { old?.o?.optJSONArray("imgs")?.let { for (k in 0 until it.length()) add(it.optString(k)) } } }
    val mds = remember { mutableStateListOf<JSONObject>().apply { old?.o?.optJSONArray("mds")?.let { for (k in 0 until it.length()) it.optJSONObject(k)?.let { x -> add(x) } } } }
    var upBusy by remember { mutableStateOf(false) }
    fun upload(uri: android.net.Uri, kind: String) { scope.launch {
        upBusy = true; msg = "جاري الرفع..."
        val (m, e) = withContext(Dispatchers.IO) { ChatMedia.upload(c, uri, kind) { msg = "جاري الرفع " + (it * 100).toInt() + "%" } }
        upBusy = false; if (m == null) msg = e else { mds.add(m); msg = "" }
    } }
    val imgPick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) scope.launch { upBusy = true; val d = withContext(Dispatchers.IO) { Media.imageData(c, u, 1280, 80) }; upBusy = false; if (d.isNullOrEmpty()) msg = "تعذّر قراءة الصورة" else imgs.add(d) } }
    val vidPick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) upload(u, "vid") }
    val filePick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u -> if (u != null) upload(u, "file") }
    FormSheet(if (old != null) "تعديل التحضير" else "تحضير جديد", dismiss) {
        Field(t, { t = it }, "عنوان الموضوع", Ic.clip)
        Area(d, { d = it }, "اكتب الموضوع كاملاً: ما سيقرؤه الطلاب والتفاصيل...")
        T("الصف", 13.5.sp, FontWeight.Bold, P.tx2)
        @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { grades.forEach { x -> SmallChip(gradeName(x), g == x) { g = x } } }
        T("المرفقات", 13.5.sp, FontWeight.Bold, P.tx2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable fun Att(l: String, ic: androidx.compose.ui.graphics.vector.ImageVector, m: Modifier, on: () -> Unit) {
                val s2 = RoundedCornerShape(50)
                Row(m.height(42.dp).clip(s2).background(P.gl2).border(1.dp, P.glb, s2).tap { if (!upBusy) on() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(ic, null, tint = P.acc, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); T(l, 13.sp, FontWeight.Bold, lines = 1)
                }
            }
            Att("صورة", Ic.image, Modifier.weight(1f)) { imgPick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            Att("فيديو", Ic.video, Modifier.weight(1f)) { vidPick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.VideoOnly)) }
            Att("ملف", Ic.file, Modifier.weight(1f)) { filePick.launch(arrayOf("*/*")) }
        }
        imgs.toList().forEachIndexed { k, d -> Row(verticalAlignment = Alignment.CenterVertically) {
            NetImage(d, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)), crop = true, desc = "صورة"); Spacer(Modifier.width(10.dp))
            T("صورة مرفقة", 14.sp, FontWeight.Bold, modifier = Modifier.weight(1f)); T("إزالة", 13.5.sp, FontWeight.ExtraBold, P.acc, Modifier.tap { imgs.removeAt(k) }.padding(8.dp)) } }
        mds.toList().forEachIndexed { k, m -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (m.optString("k") == "vid") Ic.video else Ic.file, null, tint = P.acc, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(10.dp))
            T(m.optString("n"), 14.sp, FontWeight.Bold, lines = 1, modifier = Modifier.weight(1f)); T("إزالة", 13.5.sp, FontWeight.ExtraBold, P.acc, Modifier.tap { mds.removeAt(k) }.padding(8.dp)) } }
        T("مدة النشر", 13.5.sp, FontWeight.Bold, P.tx2)
        @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { listOf(24 to "24 ساعة", 48 to "48 ساعة", 72 to "72 ساعة", 168 to "أسبوع").forEach { (k, l) -> SmallChip(l, h == k) { h = k } } }
        Msg(msg)
        PrimaryBtn(if (old != null) "حفظ التعديل" else "نشر التحضير", busy = busy) {
            if (upBusy) { msg = "انتظر لحد ما يخلص رفع المرفق"; return@PrimaryBtn }
            if (t.isBlank() || (d.isBlank() && imgs.isEmpty() && mds.isEmpty())) { msg = "اكتب العنوان والتحضير أو أضف مرفق"; return@PrimaryBtn }
            if (g.isEmpty()) { msg = "حدد الصف"; return@PrimaryBtn }
            val now = System.currentTimeMillis(); val id = old?.o?.opt("id") ?: now; busy = true
            val r = (old?.o?.let { JSONObject(it.toString()) } ?: JSONObject().put("id", id).put("k", "lp").put("ts", now).put("s", a.subject).put("by", a.name).put("tid", a.uid))
                .put("gr", g).put("title", t.trim()).put("d", d.trim()).put("hrs", h).put("imgs", org.json.JSONArray(imgs.toList())).put("mds", org.json.JSONArray(mds.toList())).put("exp", now + h * 3600000L)
            if (old != null) r.put("ed", now)
            scope.launch { val ok = withContext(Dispatchers.IO) { Plans.save(c, r) }; busy = false; if (ok) done() else msg = "ما انحفظ، تأكد من الإنترنت" }
        }
    }
}
