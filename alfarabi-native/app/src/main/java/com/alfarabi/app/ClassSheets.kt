package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val GREEN = Color(0xFF2E9E62)
private val RED = Color(0xFFD03A2E)

/** مربع إدخال درجة صغير */
@Composable
private fun ScoreBox(v: String, onChange: (String) -> Unit) {
    val p = P; val sh = RoundedCornerShape(12.dp)
    Box(Modifier.width(86.dp).height(42.dp).clip(sh).background(p.field).border(1.dp, if (v.isNotEmpty()) p.acc.copy(alpha = .5f) else p.sep, sh), contentAlignment = Alignment.Center) {
        if (v.isEmpty()) T("—", 14.sp, FontWeight.SemiBold, p.tx3)
        BasicTextField(v, { onChange(it.filter { ch -> ch.isDigit() || ch == '.' || ch in '٠'..'٩' }.take(6)) }, Modifier.fillMaxWidth().padding(horizontal = 6.dp), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), cursorBrush = SolidColor(p.acc),
            textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = p.acc, textAlign = TextAlign.Center))
    }
}

/** رصد درجات الصف كله بجدول واحد: تكتب الدرجات وتنشرها مرة وحدة، مع إضافة طالب غير موجود بالقائمة */
@Composable
fun GradeSheet(a: Account, dismiss: () -> Unit, done: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var gg by remember { mutableStateOf(a.grade.take(1).takeIf { it in a.stageGrades } ?: a.stageGrades.first()) }
    var ex by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val extra = remember { mutableStateListOf<String>() }; val vals = remember { mutableStateMapOf<String, String>() }
    var an by remember { mutableStateOf("") }; var av by remember { mutableStateOf("") }
    val names = (studentsOf(gg) + extra).distinct()
    val filled = names.count { !vals[it].isNullOrBlank() }
    FormSheet("رصد الدرجات · " + a.subject, dismiss) {
        GradePick(gg, a.stageGrades) { gg = it; vals.clear(); extra.clear() }
        Field(ex, { ex = it }, "نوع الامتحان (مثلاً: الشهر الأول)", Ic.clip)
        T(if (names.isEmpty()) "لا يوجد طلاب بهذا الصف" else "${names.size} طالب · اكتب درجة كل طالب (الفارغ ما ينشر)", 13.sp, FontWeight.Bold, P.tx2)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(P.field)) {
            names.forEachIndexed { i, n ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("${i + 1}", 12.sp, FontWeight.Bold, P.tx3, Modifier.width(24.dp)); T(n, 14.5.sp, FontWeight.Bold, modifier = Modifier.weight(1f), lines = 1)
                    ScoreBox(vals[n] ?: "") { vals[n] = it }
                }
            }
        }
        T("إضافة طالب غير موجود بالقائمة", 14.sp, FontWeight.ExtraBold, P.acc)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Field(an, { an = it }, "اسم الطالب", Ic.user) }
            ScoreBox(av) { av = it }
            Chip("＋", false) { if (an.isNotBlank() && av.isNotBlank()) { val n = an.trim(); if (n !in extra) extra.add(n); vals[n] = av.trim(); an = ""; av = "" } else msg = "اكتب اسم الطالب ودرجته" }
        }
        Msg(msg)
        PrimaryBtn(if (filled > 0) "نشر الدرجات ($filled)" else "نشر الدرجات", busy = busy) {
            if (filled == 0) { msg = "اكتب درجة طالب واحد على الأقل"; return@PrimaryBtn }
            busy = true; msg = ""
            val base = System.currentTimeMillis(); val list = names.filter { !vals[it].isNullOrBlank() }
            scope.launch {
                var ok = true
                withContext(Dispatchers.IO) {
                    list.forEachIndexed { i, n ->
                        val id = base + i
                        if (!Store.addRec(c, JSONObject().put("id", id).put("k", "g").put("gr", gg).put("n", n).put("s", a.subject).put("v", vals[n]!!.trim()).put("nt", "").put("ex", ex.trim()).put("ts", id).put("by", a.name))) ok = false
                    }
                }
                busy = false; if (ok) done() else msg = "بعض الدرجات ما انحفظت، تأكد من الإنترنت"
            }
        }
    }
}

@Composable
private fun StateBtn(t: String, on: Boolean, col: Color, onClick: () -> Unit) {
    val p = P
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (on) col else p.gl2).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 8.dp)) { T(t, 13.5.sp, FontWeight.ExtraBold, if (on) Color.White else p.tx2, lines = 1) }
}

/** تسجيل غياب الصف بلمسة: الكل حاضر، تلمس الغائب فقط */
@Composable
fun RollCall(a: Account, dismiss: () -> Unit, done: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var gg by remember { mutableStateOf(a.grade.take(1).takeIf { it in a.stageGrades } ?: a.stageGrades.first()) }
    var d by remember { mutableStateOf(todayName().takeIf { it in DAYS5 } ?: "الأحد") }
    val absent = remember { mutableStateListOf<String>() }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val names = studentsOf(gg)
    FormSheet("تسجيل الغياب · " + a.subject, dismiss) {
        GradePick(gg, a.stageGrades) { gg = it; absent.clear() }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { DAYS5.take(3).forEach { x -> Box(Modifier.weight(1f)) { ChipFill(x, d == x) { d = x } } } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { DAYS5.drop(3).forEach { x -> Box(Modifier.weight(1f)) { ChipFill(x, d == x) { d = x } } }; Spacer(Modifier.weight(1f)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Glass(Modifier.weight(1f), 18.dp, 10.dp) { T("${names.size - absent.size}", 22.sp, FontWeight.ExtraBold, GREEN); T("حاضر", 12.5.sp, FontWeight.Bold, P.tx2) }
            Glass(Modifier.weight(1f), 18.dp, 10.dp) { T("${absent.size}", 22.sp, FontWeight.ExtraBold, RED); T("غائب", 12.5.sp, FontWeight.Bold, P.tx2) }
        }
        Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).background(GREEN.copy(alpha = .14f)).clickable { absent.clear() }, contentAlignment = Alignment.Center) { T("الكل حاضر", 15.sp, FontWeight.ExtraBold, GREEN) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(P.field)) {
            names.forEachIndexed { i, n ->
                val ab = n in absent
                Row(Modifier.fillMaxWidth().background(if (ab) RED.copy(alpha = .07f) else Color.Transparent).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("${i + 1}", 12.sp, FontWeight.Bold, P.tx3, Modifier.width(24.dp)); T(n, 14.5.sp, FontWeight.Bold, modifier = Modifier.weight(1f), lines = 1)
                    StateBtn("حاضر", !ab, GREEN) { absent.remove(n) }; Spacer(Modifier.width(6.dp)); StateBtn("غائب", ab, RED) { if (!ab) absent.add(n) }
                }
            }
        }
        Msg(msg)
        PrimaryBtn(if (absent.isEmpty()) "الكل حاضر · لا يوجد غياب" else "حفظ الغياب (${absent.size} غائب)", busy = busy) {
            if (absent.isEmpty()) { dismiss(); return@PrimaryBtn }
            busy = true; msg = ""
            val base = System.currentTimeMillis(); val list = absent.toList()
            scope.launch {
                var ok = true
                withContext(Dispatchers.IO) {
                    list.forEachIndexed { i, n -> val id = base + i; if (!Store.addRec(c, JSONObject().put("id", id).put("k", "a").put("gr", gg).put("n", n).put("d", d).put("ts", id).put("by", a.name))) ok = false }
                }
                busy = false; if (ok) done() else msg = "بعض السجلات ما انحفظت، تأكد من الإنترنت"
            }
        }
    }
}
