package com.alfarabi.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/* ===================== إعدادات المحادثة (مثل cset بالنسخة القديمة) ===================== */

data class ChatSt(val bub: Long = 0, val bg: Long = 0, val tx: Long = 0, val bold: Boolean = false, val fs: Int = 16, val wall: Int = -1)

val LocalChatSt = compositionLocalOf { ChatSt() }

/** خلفيات المحادثة: نفس أسماء وألوان النسخة القديمة */
val WALLS = listOf(
    "غروب" to listOf(0xFFFF9A5A, 0xFFFF4D8D, 0xFF5B2A86, 0xFF1C1235), "محيط" to listOf(0xFF35D4FF, 0xFF2B6FFF, 0xFF0B3A73, 0xFF06142B),
    "غابة" to listOf(0xFF7DFFB2, 0xFF1FAE6B, 0xFF0F5A3A, 0xFF06190F), "ليل" to listOf(0xFF8B6BFF, 0xFF3B2FB8, 0xFF241A5E, 0xFF0A0720),
    "وردي" to listOf(0xFFFFC2E0, 0xFFFF6FAE, 0xFFB3306F, 0xFF2B0B1D), "صحراء" to listOf(0xFFFFE29A, 0xFFE39A3A, 0xFF8A5A22, 0xFF241407),
    "مجرة" to listOf(0xFFFF5AD1, 0xFF4F6DF0, 0xFF160A33, 0xFF05030F), "نعناع" to listOf(0xFFB9FFE8, 0xFF2FD1B0, 0xFF127A73, 0xFF04201F))
fun wallBrush(i: Int): Brush? = WALLS.getOrNull(i)?.second?.let { l -> Brush.verticalGradient(l.map { Color(it) }) }

val BUBS = listOf(0xFFCFE8FF, 0xFFD3F5E3, 0xFFFFDBE6, 0xFFE6DCFF, 0xFFFFE3CF, 0xFFF6F0B8, 0xFF3F5FD6, 0xFF1F8A5B, 0xFF7B3FA0, 0xFFC23B5A)
val BGS = listOf(0xFFFFFFFF, 0xFFF4FAFF, 0xFFF4FFF9, 0xFFFFF6F9, 0xFFFAF7FF, 0xFFFFFAF5, 0xFF0F172A, 0xFF0F0F10, 0xFF1B1020)
val TXS = listOf(0xFFFFFFFF, 0xFF0B3A5B, 0xFF16213A, 0xFF0E4A2F, 0xFF6A1030, 0xFF33176B, 0xFFFFE27A, 0xFF9DE0FF)

object ChatStyle {
    private fun sp(c: Context) = c.getSharedPreferences("chat_style", Context.MODE_PRIVATE)
    /** المحادثات الخاصة كلها تشترك بتخصيص واحد (المفتاح d) */
    fun key(room: String) = if (room.startsWith("d")) "d" else room
    fun load(c: Context, room: String): ChatSt {
        val s = sp(c).getString(key(room), null) ?: return ChatSt()
        return try { val o = JSONObject(s); ChatSt(o.optLong("bub"), o.optLong("bg"), o.optLong("tx"), o.optBoolean("bold"), o.optInt("fs", 15).coerceIn(13, 26), o.optInt("wall", -1)) } catch (_: Throwable) { ChatSt() }
    }
    fun save(c: Context, room: String, s: ChatSt) { sp(c).edit().putString(key(room), JSONObject().put("bub", s.bub).put("bg", s.bg).put("tx", s.tx).put("bold", s.bold).put("fs", s.fs).put("wall", s.wall).toString()).apply() }
    fun reset(c: Context, room: String) { sp(c).edit().remove(key(room)).apply() }
}

/** كروبات المستخدم (للتخصيص) */
fun myRooms(a: Account): List<String> = when (a.role) {
    "parent" -> listOf("p")
    "admin" -> a.stageGrades + "p"
    "teacher" -> a.stageGrades
    else -> listOf(a.grade.ifEmpty { "2" })
} + "d"

fun styleRoomName(g: String) = if (g == "d") "المحادثات الخاصة" else ChatApi.roomName(g)

@Composable
fun ChatSettingsPage(a: Account, back: () -> Unit) {
    val rooms = myRooms(a)
    var room by remember { mutableStateOf(if (rooms.size == 1) rooms[0] else "") }
    if (room.isEmpty()) {
        Scroll {
            PageHead("إعدادات المحادثة", "اختر الكروب اللي تريد تخصّصه", back)
            ListCard(rooms.mapIndexed { i, g -> if (g == "d") Row3(styleRoomName(g), Ic.user, i, "كل محادثاتك الخاصة") { room = g } else Row3(ChatApi.roomName(g), Ic.users, i, "", img = ChatApi.groupImg(g)) { room = g } })
        }
    } else ChatCustom(room) { if (rooms.size == 1) back() else room = "" }
}

@Composable
private fun Dots(list: List<Long>, sel: Long, onPick: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { col -> Box(Modifier.size(30.dp).clip(CircleShape).background(Color(col)).border(if (sel == col) 3.dp else 1.dp, if (sel == col) P.acc else P.glb, CircleShape).clickable { onPick(col) }) }
    }
}

@Composable
fun ChatCustom(room: String, back: () -> Unit) {
    val c = LocalContext.current; val p = P
    var st by remember { mutableStateOf(ChatStyle.load(c, room)) }
    fun set(n: ChatSt) { st = n; ChatStyle.save(c, room, n) }
    Scroll {
        PageHead("تخصيص " + styleRoomName(room), "التغييرات تبين عندك فقط", back)
        // معاينة
        Box(Modifier.fillMaxWidth().heightIn(min = 150.dp).clip(RoundedCornerShape(24.dp)).then(wallBrush(st.wall)?.let { Modifier.background(it) } ?: Modifier.background(if (st.bg != 0L) Color(st.bg) else p.gl2)).padding(12.dp)) {
            CompositionLocalProvider(LocalChatSt provides st) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Bubble(Msg(1, "x", "زميلك", "student", System.currentTimeMillis(), "هلا شلونك؟ 👋", "", false), false)
                    Bubble(Msg(2, "me", "أنا", "student", System.currentTimeMillis(), "تمام الحمد لله", "", false), true)
                }
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T("لون المحادثة", 15.sp, FontWeight.ExtraBold); Dots(BUBS.take(5), st.bub) { set(st.copy(bub = it)) }; Dots(BUBS.drop(5), st.bub) { set(st.copy(bub = it)) }
                T("لون الخلفية", 15.sp, FontWeight.ExtraBold); Dots(BGS.take(5), st.bg) { set(st.copy(bg = it, wall = -1)) }; Dots(BGS.drop(5), st.bg) { set(st.copy(bg = it, wall = -1)) }
                T("لون الخط", 15.sp, FontWeight.ExtraBold); Dots(TXS.take(4), st.tx) { set(st.copy(tx = it)) }; Dots(TXS.drop(4), st.tx) { set(st.copy(tx = it)) }
                T("سمك الخط", 15.sp, FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.weight(1f)) { ChipFill("عادي", !st.bold) { set(st.copy(bold = false)) } }; Box(Modifier.weight(1f)) { ChipFill("عريض", st.bold) { set(st.copy(bold = true)) } } }
                T("حجم الخط: ${st.fs}", 15.sp, FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(14, 16, 18, 20, 22, 24).forEach { s -> Box(Modifier.weight(1f)) { ChipFill("$s", st.fs == s) { set(st.copy(fs = s)) } } } }
                T("خلفية المحادثة", 15.sp, FontWeight.ExtraBold)
                WALLS.chunked(4).forEachIndexed { r, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEachIndexed { j, w -> val i = r * 4 + j
                            Box(Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(16.dp)).background(wallBrush(i)!!).border(if (st.wall == i) 3.dp else 0.dp, p.acc, RoundedCornerShape(16.dp)).clickable { set(st.copy(wall = if (st.wall == i) -1 else i)) }, contentAlignment = Alignment.BottomCenter) {
                                T(w.first, 12.sp, FontWeight.ExtraBold, Color.White, Modifier.padding(bottom = 4.dp)) }
                        }
                    }
                }
                ChipFill("إرجاع الافتراضي", false) { ChatStyle.reset(c, room); st = ChatSt() }
            }
        }
    }
}

/* ===================== الإعدادات والخصوصية / الملف الشخصي ===================== */

@Composable
fun PrivacyPage(a: Account, back: () -> Unit) {
    Scroll {
        PageHead("الإعدادات والخصوصية", "معلومات الحساب للعرض فقط ولا يمكن تعديلها من هذه الصفحة", back)
        ListCard(buildList {
            add(Row3("الاسم", Ic.user, 0, a.name, onClick = null))
            val id = a.o.optString("accountId").ifEmpty { a.uid }; if (id.isNotEmpty()) add(Row3("معرّف الحساب", Ic.id, 1, id, onClick = null))
            add(Row3("نوع الحساب", Ic.badge, 2, a.roleName, onClick = null))
            if (a.grade.isNotEmpty()) add(Row3("الصف", Ic.school, 3, gradeName(a.grade), onClick = null))
            if (a.subject.isNotEmpty()) add(Row3("المادة", Ic.book, 4, a.subject, onClick = null))
            if (a.role == "parent") {
                add(Row3("اسم الطالب المرتبط", Ic.users, 5, a.child.ifEmpty { "غير مسجل" }, onClick = null))
                a.o.optString("phone").ifEmpty { a.o.optString("mobile") }.takeIf { it.isNotEmpty() }?.let { add(Row3("رقم الهاتف", Ic.phone, 6, it, onClick = null)) }
                a.o.optString("relation").takeIf { it.isNotEmpty() }?.let { add(Row3("صلة القرابة", Ic.user, 7, it, onClick = null)) }
            }
        })
        Glass(Modifier.fillMaxWidth()) { T("🔒 كلمة السر يغيّرها الطالب من الإدارة فقط. إذا نسيتها راسل الدعم أو الإدارة.", 14.sp, FontWeight.SemiBold, P.tx2) }
    }
}

/* ===================== الأجهزة المسجلة ===================== */

object Devices {
    fun kind(): String = "هاتف Android · " + (Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL).trim()
    /** يسجّل الجهاز الحالي بحساب المستخدم (accounts/a<uid>/devs/<id>) */
    fun register(c: Context, uid: String) {
        if (uid.isEmpty() || uid == "admin") return
        val id = Settings.Secure.getString(c.contentResolver, Settings.Secure.ANDROID_ID)?.take(16) ?: return
        val sp = c.getSharedPreferences("dev", Context.MODE_PRIVATE)
        val k = "reg_$uid"; val day = System.currentTimeMillis() / 86_400_000L
        if (sp.getLong(k, 0) == day) return
        val ok = Net.put(c, "accounts/a" + Net.okKey(uid) + "/devs/" + Net.okKey(id), JSONObject().put("k", kind()).put("v", appVersion(c)).put("at", System.currentTimeMillis()).put("sdk", Build.VERSION.SDK_INT).toString())
        if (ok) sp.edit().putLong(k, day).apply()
    }
    fun list(c: Context, uid: String): List<JSONObject>? { val t = Net.get(c, "accounts/a" + Net.okKey(uid) + "/devs") ?: return null; return Net.obj(t)?.let { o -> o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k)?.put("_id", k) }.sortedByDescending { it.optLong("at") }.toList() } ?: emptyList() }
    fun myId(c: Context) = Net.okKey(Settings.Secure.getString(c.contentResolver, Settings.Secure.ANDROID_ID)?.take(16) ?: "")
}

@Composable
fun DevicesPage(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    fun load() { scope.launch { list = withContext(Dispatchers.IO) { Devices.register(c, a.uid); Devices.list(c, a.uid) } ?: emptyList() } }
    LaunchedEffect(Unit) { load() }
    val me = remember { Devices.myId(c) }
    Scroll {
        PageHead("الأجهزة المسجلة", "الأجهزة اللي دخلت منها على حسابك", back)
        val l = list
        if (l == null) Empty("جاري التحميل...")
        else if (l.isEmpty()) ListCard(listOf(Row3(Devices.kind(), Ic.phone, 0, "هذا الجهاز · " + appVersion(c), onClick = null)))
        else ListCard(l.mapIndexed { i, d ->
            val mine = d.optString("_id") == me
            Row3(d.optString("k"), Ic.phone, i, (if (mine) "هذا الجهاز · " else "") + "آخر دخول " + ago(d.optLong("at")) + " · " + d.optString("v"),
                trailing = if (mine) null else ({ DelIcon { scope.launch { withContext(Dispatchers.IO) { Net.put(c, "accounts/a" + Net.okKey(a.uid) + "/devs/" + d.optString("_id"), "null") }; load() } } }), onClick = null)
        })
    }
}

/* ===================== صلاحيات التطبيق ===================== */

@Composable
fun AppPermPage(back: () -> Unit) {
    val c = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val notif = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { tick++ }
    val cam = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { tick++ }
    fun has(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED
    fun open(i: Intent) { try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { try { c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {} } }
    tick.let { }
    val nOk = Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS)
    val camOk = has(Manifest.permission.CAMERA)
    val pm = c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
    val batOk = pm.isIgnoringBatteryOptimizations(c.packageName)
    LifecycleResume { tick++ }
    Scroll {
        PageHead("صلاحيات التطبيق", "حتى توصلك الإشعارات والرسائل بوقتها", back)
        ListCard(listOf(
            Row3("الإشعارات", Ic.bell, 0, if (nOk) "✅ مفعّلة" else "❌ متوقفة · اضغط للتفعيل") { if (!nOk && Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS) else open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)) },
            Row3("العمل بالخلفية", Ic.refresh, 1, if (batOk) "✅ مسموح (الإشعارات توصل حتى لو التطبيق مسكّر)" else "❌ مقيّد · اضغط حتى توصلك الإشعارات") { open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + c.packageName))) },
            Row3("الكاميرا", Ic.scan, 2, if (camOk) "✅ مسموحة" else "لمسح الباركود · اضغط للسماح") { if (!camOk) cam.launch(Manifest.permission.CAMERA) else open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName))) },
            Row3("كل إعدادات التطبيق", Ic.gear, 3, "فتح إعدادات النظام") { open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName))) }
        ))
    }
}

@Composable
fun LifecycleResume(onResume: () -> Unit) {
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) onResume() }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
}

/* ===================== الصفوف الإضافية للمدرس (xg) ===================== */

fun teacherGrades(t: JSONObject): List<String> = (listOf(t.optString("grade")) + t.optString("xg").split(",").map { it.trim() }).filter { it.isNotEmpty() }.distinct()

@Composable
fun ExtraGradesPage(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var sel by remember { mutableStateOf(a.o.optString("xg").split(",").map { it.trim() }.filter { it.isNotEmpty() && it != a.grade }.toSet()) }
    var msg by remember { mutableStateOf("") }; var ok by remember { mutableStateOf(false) }; var busy by remember { mutableStateOf(false) }
    Scroll {
        PageHead("الصفوف الإضافية", "إذا تدرّس أكثر من صف، ضيف صفوفك حتى يشوفك طلابها بمحادثة المدرسين", back)
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("صفك الأساسي: " + gradeName(a.grade), 15.sp, FontWeight.ExtraBold)
                (MID + PREP).filter { it != a.grade }.forEach { g -> ChipFill((if (g in sel) "✓ " else "") + gradeName(g), g in sel) { sel = if (g in sel) sel - g else sel + g } }
                Msg(msg, ok)
                PrimaryBtn("حفظ", busy = busy) {
                    busy = true
                    scope.launch {
                        val v = sel.sorted().joinToString(",")
                        val r = withContext(Dispatchers.IO) { Net.put(c, "accounts/a" + Net.okKey(a.uid) + "/xg", JSONObject.quote(v)) }
                        busy = false; ok = r; msg = if (r) "تم الحفظ" else "ما انحفظ، تأكد من الإنترنت"
                        if (r) { a.o.put("xg", v); Store.session(c)?.let { s -> s.o.put("xg", v); Store.saveSession(c, s) } }
                    }
                }
            }
        }
    }
}

/* ===================== أدوات مفيدة للطلبة: المترجم ===================== */

object Translate {
    /** ترجمة مجانية (MyMemory) بقطع صغيرة، نفس الخدمة الاحتياطية بالنسخة القديمة */
    fun run(text: String, from: String, to: String): String? {
        val parts = text.trim().split(Regex("(?<=[.!?؟\\n])")).fold(mutableListOf<String>()) { acc, s -> if (acc.isNotEmpty() && acc.last().length + s.length < 400) acc[acc.lastIndex] = acc.last() + s else acc.add(s); acc }.filter { it.isNotBlank() }
        val out = StringBuilder()
        for (p in parts) {
            val u = URL("https://api.mymemory.translated.net/get?q=" + URLEncoder.encode(p.take(480), "UTF-8") + "&langpair=$from|$to")
            val conn = (u.openConnection() as HttpURLConnection).apply { connectTimeout = 12000; readTimeout = 20000 }
            try {
                if (conn.responseCode != 200) return null
                val j = JSONObject(conn.inputStream.bufferedReader().readText())
                val t = j.optJSONObject("responseData")?.optString("translatedText") ?: return null
                if (j.optInt("responseStatus", 200) != 200) return null
                out.append(android.text.Html.fromHtml(t, 0).toString()).append(' ')
            } catch (_: Throwable) { return null } finally { conn.disconnect() }
        }
        return out.toString().trim()
    }
}

@Composable
fun ToolsPage(a: Account, back: () -> Unit) {
    var sub by remember { mutableStateOf("") }
    when (sub) {
        "read" -> { StudyScanner(a.grade, "read") { sub = "" }; return }
        "math" -> { StudyScanner(a.grade, "math") { sub = "" }; return }
    }
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var dir by remember { mutableStateOf("en") }
    var input by remember { mutableStateOf("") }; var out by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf("") }
    Scroll {
        PageHead("أدوات مفيدة للطلبة", "ماسح وترجمة وحل", back)
        ButtonList(listOf(Row3("ماسح القراءة", Ic.scan, 0, "يقرأ السؤال ويترجمه") { sub = "read" }, Row3("ماسح الرياضيات", Ic.star, 2, "يحل المعادلات والعمليات") { sub = "math" }))
        T("المترجم", 17.sp, FontWeight.ExtraBold, p.tx2)
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { ChipFill("إنجليزي ← عربي", dir == "en") { dir = "en"; out = "" } }
                    Box(Modifier.weight(1f)) { ChipFill("عربي ← إنجليزي", dir == "ar") { dir = "ar"; out = "" } }
                }
                Box(Modifier.fillMaxWidth().heightIn(min = 120.dp).clip(RoundedCornerShape(18.dp)).background(p.field).padding(14.dp)) {
                    if (input.isEmpty()) T("اكتب أو الصق النص", 15.sp, FontWeight.SemiBold, p.tx3)
                    BasicTextField(input, { input = it.take(3500) }, Modifier.fillMaxWidth(), cursorBrush = SolidColor(p.acc), textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
                }
                Msg(err)
                PrimaryBtn("ترجمة", busy = busy) {
                    if (input.isBlank()) { err = "اكتب النص أولاً"; return@PrimaryBtn }
                    busy = true; err = ""
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { Translate.run(input, if (dir == "en") "en" else "ar", if (dir == "en") "ar" else "en") }
                        busy = false; if (r == null) err = "تعذّرت الترجمة، تأكد من الإنترنت" else out = r
                    }
                }
            }
        }
        if (out.isNotEmpty()) Glass(Modifier.fillMaxWidth()) {
            T("الترجمة", 14.sp, FontWeight.Bold, p.tx2)
            androidx.compose.foundation.text.selection.SelectionContainer { T(out, 17.sp, FontWeight.SemiBold) }
            Spacer(Modifier.height(8.dp))
            ChipFill("نسخ", false) { (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("t", out)) }
        }
    }
}

/* ===================== محادثة الأصدقاء (للطلاب: طلاب نفس الصف) ===================== */

@Composable
fun FriendsPage(a: Account, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    var q by remember { mutableStateOf("") }; var fail by remember { mutableStateOf(false) }; var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) {
        fail = false
        list = withContext(Dispatchers.IO) {
            val o = Net.obj(Net.get(c, "accounts", "?orderBy=%22grade%22&equalTo=%22" + a.grade + "%22") ?: Net.get(c, "accounts", timeout = 30000))
            o?.let { x -> x.keys().asSequence().mapNotNull { x.optJSONObject(it) }.filter { it.optString("role") == "student" && !it.optBoolean("kicked") && it.optString("grade") == a.grade && (it.opt("createdAt")?.toString() ?: it.optString("name")) != a.uid }.sortedBy { it.optString("name") }.toList() } ?: emptyList()
        }
        if (list == null) fail = true
    }
    Scroll {
        PageHead("محادثة الأصدقاء", "أصدقاؤك في " + gradeName(a.grade) + " فقط", back)
        val l = list
        if (l == null) { if (fail) LoadFail { tick++ } else Empty("جاري التحميل...") }
        else if (l.isEmpty()) Empty("ما في طلاب مسجّلين بصفك بعد")
        else {
            if (l.size > 6) Field(q, { q = it }, "ابحث بالاسم", Ic.user)
            val f = l.filter { q.isBlank() || it.optString("name").contains(q.trim()) }
            ListCard(f.mapIndexed { i, s ->
                val other = s.opt("createdAt")?.toString() ?: s.optString("name")
                Row3(s.optString("name"), Ic.user, i, gradeName(s.optString("grade"))) { nav.go(Route("room", ChatApi.dmKey(a, other), s.optString("name"))) }
            })
        }
    }
}
