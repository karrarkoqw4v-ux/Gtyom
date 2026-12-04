package com.alfarabi.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** صفحة «تحكم الدراسي» لولي الأمر */
@Composable
fun StudyControlPage(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    val key = remember { Ctl.keyOf(a) }
    var loading by remember { mutableStateOf(true) }
    var pinJ by remember { mutableStateOf<JSONObject?>(null) }
    var safeOn by remember { mutableStateOf(false) }
    var cfg by remember { mutableStateOf(JSONObject()) }
    var apps by remember { mutableStateOf(JSONObject()) }
    var reqs by remember { mutableStateOf(JSONObject()) }
    var dev by remember { mutableStateOf<JSONObject?>(null) }
    var h by remember { mutableStateOf("1") }; var m by remember { mutableStateOf("0") }
    var np by remember { mutableStateOf("") }; var np2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var ask by remember { mutableStateOf("") }   // إدخال الرمز لإلغاء الوضع الآمن
    var showApps by remember { mutableStateOf(true) }
    val mode = cfg.optString("mode", "allow"); val ap = cfg.optJSONObject("ap") ?: JSONObject()

    suspend fun load() {
        if (key == null) { loading = false; return }
        withContext(Dispatchers.IO) {
            pinJ = Net.obj(Net.get(c, "ctl/$key/pin")); safeOn = Net.get(c, "ctl/$key/safe")?.trim() == "1"
            cfg = Net.obj(Net.get(c, "ctl/$key/cfg")) ?: JSONObject()
            apps = Net.obj(Net.get(c, "ctl/$key/apps")) ?: JSONObject()
            reqs = Net.obj(Net.get(c, "ctl/$key/req")) ?: JSONObject()
            dev = Net.obj(Net.get(c, "ctl/$key/dev"))
        }
        loading = false
    }
    fun saveCfg(j: JSONObject) { cfg = j; scope.launch(Dispatchers.IO) { Net.put(c, "ctl/$key/cfg", j.toString()) } }
    LaunchedEffect(Unit) { load(); while (true) { delay(5000); now = System.currentTimeMillis(); if (System.currentTimeMillis() % 3 == 0L) load() } }

    val until = cfg.optLong("until"); val dur = cfg.optLong("dur"); val rem = cfg.optLong("rem")
    val running = until > now; val paused = !running && rem > 0
    val left = if (running) until - now else if (paused) rem else 0L

    Scroll {
        PageHead("تحكم الدراسي", "", back)
        if (key == null) { Empty("ما لقيت ابنك بقائمة طلاب المدرسة. تأكد من اسمه بحساب ولي الأمر"); return@Scroll }
        if (loading) { Empty("جاري التحميل…"); return@Scroll }

        // ===== الخطوة 1: الوضع الآمن =====
        if (pinJ == null || !safeOn) {
            Glass(Modifier.fillMaxWidth(), pad = 18.dp) {
                T("الوضع الآمن أولاً", 20.sp, FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                T("قبل الدراسة لازم تفعّل الوضع الآمن: تحط رمز من 6 أرقام، وأي محاولة من الطالب لحذف التطبيق أو فتح معلوماته أو إيقاف الحماية تطلب هذا الرمز.", 14.sp, color = p.tx2)
                Spacer(Modifier.height(12.dp))
                Field(np, { np = it.filter(Char::isDigit).take(6) }, "رمز جديد (6 أرقام)", Ic.lock, true, KeyboardType.NumberPassword)
                Spacer(Modifier.height(8.dp))
                Field(np2, { np2 = it.filter(Char::isDigit).take(6) }, "أعد كتابة الرمز", Ic.lock, true, KeyboardType.NumberPassword)
                if (msg.isNotEmpty()) { Spacer(Modifier.height(8.dp)); T(msg, 14.sp, FontWeight.Bold, Color(0xFFC0392B)) }
                Spacer(Modifier.height(12.dp))
                PrimaryBtn("تفعيل الوضع الآمن", busy = busy) {
                    if (np.length != 6) { msg = "الرمز لازم 6 أرقام"; return@PrimaryBtn }
                    if (np != np2) { msg = "الرمزين مو متطابقين"; return@PrimaryBtn }
                    busy = true; msg = ""
                    scope.launch {
                        val salt = Ctl.newSalt()
                        val j = JSONObject().put("s", salt).put("h", Ctl.hash(np, salt))
                        val ok = withContext(Dispatchers.IO) { Net.put(c, "ctl/$key/pin", j.toString()) && Net.put(c, "ctl/$key/safe", "1") }
                        busy = false
                        if (ok) { pinJ = j; safeOn = true; np = ""; np2 = "" } else msg = "ما انحفظ، تأكد من الإنترنت"
                    }
                }
            }
            return@Scroll
        }

        // حالة جهاز الطالب
        Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
            val last = dev?.optLong("ts") ?: 0L; val on = last > 0 && now - last < 120_000
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (on) Color(0xFF2E9E5B) else Color(0xFFB0A59B)))
                Spacer(Modifier.width(8.dp))
                T(if (on) "جهاز الطالب متصل — الوضع الآمن شغّال" else "جهاز الطالب غير متصل حالياً", 14.sp, FontWeight.Bold)
            }
            if (dev != null && (dev!!.optInt("a") == 0 || dev!!.optInt("d") == 0)) {
                Spacer(Modifier.height(4.dp))
                T("تنبيه: على جهاز الطالب لازم يكتمل تفعيل الحماية (خدمة الوصول ومدير الجهاز) من إعدادات التطبيق عنده.", 13.sp, color = Color(0xFFC0392B))
            }
        }
        Spacer(Modifier.height(12.dp))

        // ===== الدائرة =====
        Glass(Modifier.fillMaxWidth(), pad = 18.dp) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val frac = if (dur > 0 && left > 0) (left.toFloat() / dur).coerceIn(0f, 1f) else 0f
                val acc = p.acc; val track = p.tx2.copy(alpha = .18f)
                Canvas(Modifier.size(210.dp)) {
                    val st = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round); val pad = 12.dp.toPx()
                    val sz = Size(size.width - pad * 2, size.height - pad * 2)
                    drawArc(track, 0f, 360f, false, Offset(pad, pad), sz, style = st)
                    drawArc(acc, -90f, 360f * frac, false, Offset(pad, pad), sz, style = st)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val tot = left / 1000; val hh = tot / 3600; val mm = (tot % 3600) / 60; val ss = tot % 60
                    if (left > 0) T("%02d:%02d".format(hh, mm) + if (running) ":%02d".format(ss) else "", 40.sp, FontWeight.ExtraBold)
                    else T("%02d:%02d".format(h.toIntOrNull() ?: 0, m.toIntOrNull() ?: 0), 40.sp, FontWeight.ExtraBold)
                    T(if (running) "وقت الدراسة شغّال" else if (paused) "موقوف مؤقتاً" else "حدد وقت الدراسة", 14.sp, color = p.tx2)
                }
            }
            if (!running && !paused) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) { Field(h, { h = it.filter(Char::isDigit).take(2) }, "ساعات", Ic.cal, false, KeyboardType.Number) }
                    Box(Modifier.weight(1f)) { Field(m, { m = it.filter(Char::isDigit).take(2) }, "دقائق", Ic.cal, false, KeyboardType.Number) }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "30د", 60 to "ساعة", 90 to "1:30", 120 to "ساعتين", 180 to "3 ساعات").forEach { (mn, t) ->
                        ChipFill(t, (h.toIntOrNull() ?: 0) * 60 + (m.toIntOrNull() ?: 0) == mn) { h = (mn / 60).toString(); m = (mn % 60).toString() }
                    }
                }
                Spacer(Modifier.height(12.dp))
                PrimaryBtn("ابدأ الدراسة") {
                    val mins = (h.toIntOrNull() ?: 0) * 60 + (m.toIntOrNull() ?: 0)
                    if (mins <= 0) { msg = "حدد وقت أكبر من صفر"; return@PrimaryBtn }
                    msg = ""; val d = mins * 60_000L
                    saveCfg(JSONObject(cfg.toString()).put("until", System.currentTimeMillis() + d).put("dur", d).put("rem", 0))
                }
            } else {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        if (running) ChipFill("إيقاف مؤقت", false) { saveCfg(JSONObject(cfg.toString()).put("rem", until - System.currentTimeMillis()).put("until", 0)) }
                        else ChipFill("استئناف", true) { saveCfg(JSONObject(cfg.toString()).put("until", System.currentTimeMillis() + rem).put("rem", 0)) }
                    }
                    Box(Modifier.weight(1f)) { ChipFill("إلغاء الوقت", false) { saveCfg(JSONObject(cfg.toString()).put("until", 0).put("rem", 0).put("dur", 0)) } }
                    Box(Modifier.weight(1f)) { ChipFill("سحب الصلاحية", false) {
                        saveCfg(JSONObject().put("until", 0).put("rem", 0).put("dur", 0).put("mode", "allow").put("ap", JSONObject()))
                    } }
                }
            }
            if (msg.isNotEmpty()) { Spacer(Modifier.height(6.dp)); T(msg, 13.sp, FontWeight.Bold, Color(0xFFC0392B)) }
        }
        Spacer(Modifier.height(12.dp))

        // ===== الطلبات =====
        val pend = reqs.keys().asSequence().toList().mapNotNull { k -> reqs.optJSONObject(k)?.takeIf { it.optString("st") == "p" }?.let { k to it } }.sortedByDescending { it.second.optLong("ts") }
        if (pend.isNotEmpty()) {
            Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
                T("طلبات سماح", 17.sp, FontWeight.ExtraBold)
                pend.forEach { (id, r) ->
                    Spacer(Modifier.height(8.dp))
                    T("ابنك يطلب «" + r.optString("n") + "»", 14.sp, FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { PrimaryBtn("سماح 15 دقيقة") {
                            val u = System.currentTimeMillis() + 15 * 60_000L
                            scope.launch(Dispatchers.IO) { Net.put(c, "ctl/$key/req/$id/u", u.toString()); Net.put(c, "ctl/$key/req/$id/st", "\"a\"") }
                            reqs = JSONObject(reqs.toString()).also { it.optJSONObject(id)?.put("st", "a") }
                        } }
                        Box(Modifier.weight(1f)) { ChipFill("تجاهل", false) {
                            scope.launch(Dispatchers.IO) { Net.put(c, "ctl/$key/req/$id/st", "\"i\"") }
                            reqs = JSONObject(reqs.toString()).also { it.optJSONObject(id)?.put("st", "i") }
                        } }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // ===== التطبيقات =====
        Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
            T("تطبيقات جهاز ابنك", 17.sp, FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ChipFill("أمنع المحدد فقط", mode == "deny") { saveCfg(JSONObject(cfg.toString()).put("mode", "deny")) } }
                Box(Modifier.weight(1f)) { ChipFill("أقفل الكل إلا المسموح", mode == "allow") { saveCfg(JSONObject(cfg.toString()).put("mode", "allow")) } }
            }
            Spacer(Modifier.height(4.dp))
            T(if (mode == "deny") "التطبيقات المفعّلة تحت ممنوعة وقت الدراسة، والباقي مفتوح" else "كل تطبيقات الجهاز مقفولة وقت الدراسة، إلا اللي تفعّلها تحت (المسموحة)", 12.sp, color = p.tx2)
            val list = apps.keys().asSequence().toList().mapNotNull { k -> apps.optJSONObject(k)?.let { k to it } }.sortedWith(compareBy({ it.second.optInt("h") }, { it.second.optString("n") }))
            if (list.isEmpty()) { Spacer(Modifier.height(8.dp)); T("بانتظار جهاز الطالب حتى يرسل قائمة التطبيقات (تظهر خلال دقائق من فتح التطبيق عنده)", 13.sp, color = p.tx2) }
            list.forEach { (pk, o) ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(o.optString("n"), 15.sp, FontWeight.Bold)
                        if (o.optInt("h") == 1) T("تطبيق مخفي", 12.sp, color = Color(0xFFC0392B))
                    }
                    Toggle(ap.optInt(pk, 0) == 1) { on ->
                        val na = JSONObject(ap.toString()); if (on) na.put(pk, 1) else na.remove(pk)
                        saveCfg(JSONObject(cfg.toString()).put("ap", na))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ===== إيقاف الوضع الآمن =====
        Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
            T("إيقاف الوضع الآمن", 16.sp, FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            Field(ask, { ask = it.filter(Char::isDigit).take(6) }, "اكتب الرمز", Ic.lock, true, KeyboardType.NumberPassword)
            Spacer(Modifier.height(8.dp))
            ChipFill("إيقاف", false) {
                if (Ctl.pinOk(ask, pinJ)) {
                    scope.launch { withContext(Dispatchers.IO) { Net.put(c, "ctl/$key/safe", "0"); Net.put(c, "ctl/$key/cfg", JSONObject().put("until", 0).toString()) }; safeOn = false; ask = ""; pinJ = null; withContext(Dispatchers.IO) { Net.put(c, "ctl/$key/pin", "null") } }
                } else msg = "الرمز غير صحيح"
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}

/** بطاقة الوضع الآمن بإعدادات الطالب: تكميل التفعيل (خدمة الوصول + مدير الجهاز + عرض التطبيقات) */
@Composable
fun SafeModeCard() {
    val c = LocalContext.current; val p = P
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(2000); tick++ } }
    val safe = remember(tick) { Ctl.safe(c) }; val a11 = remember(tick) { Ctl.a11yOn(c) }; val adm = remember(tick) { Ctl.adminOn(c) }
    Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
        T("الوضع الآمن (حماية ولي الأمر)", 16.sp, FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        T(if (safe) "مفعّل من ولي الأمر — لإيقافه أو حذف التطبيق لازم رمزه" else "يفعّله ولي الأمر من حسابه. بعدها كمّل الخطوات تحت.", 13.sp, color = p.tx2)
        if (safe) {
            Spacer(Modifier.height(8.dp))
            ChipFill(if (a11) "✓ خدمة المراقبة شغّالة" else "تفعيل خدمة المراقبة", a11) { c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            Spacer(Modifier.height(6.dp))
            ChipFill(if (adm) "✓ حماية الحذف شغّالة" else "تفعيل حماية الحذف", adm) {
                c.startActivity(Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, android.content.ComponentName(c, ParentAdmin::class.java)))
            }
        }
    }
}
