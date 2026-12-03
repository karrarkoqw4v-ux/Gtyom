package com.alfarabi.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** رسالة محادثة: نفس بنية الويب chat/g<الغرفة>/m<id> */
data class Msg(val id: Long, val uid: String, val name: String, val role: String, val ts: Long, val text: String, val img: String, val hasAud: Boolean, val aud: String = "", val ad: Int = 0, val poll: Boolean = false, val q: String = "", val opts: List<String> = emptyList(), val deleted: Boolean = false, val edited: Boolean = false)

object ChatApi {
    fun parse(it: JSONObject): Msg? {
        if (it.has("c") || it.optLong("ts") <= 0 || it.optBoolean("del")) return null
        return Msg(it.optLong("id", it.optLong("ts")), it.opt("u")?.toString() ?: "", it.optString("n"), it.optString("r"), it.optLong("ts"), it.optString("t", ""),
            it.optString("img", ""), it.has("aud"), it.optString("aud", ""), it.optInt("ad", 0), it.has("o"),
            it.optString("q", ""), Net.list(it.opt("o")).map { x -> if (x is JSONObject) x.optString("t") else x.toString() }, it.has("dl"), it.has("ed"))
    }
    fun parseAll(o: JSONObject): List<Msg> = o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.mapNotNull { parse(it) }.distinctBy { it.id.toString() + "_" + it.ts }.sortedBy { it.ts }.toList()
    fun load(c: Context, room: String, limit: Int = 80): List<Msg>? = loadRaw(c, room, limit)?.let { parseAll(it) }
    fun loadRaw(c: Context, room: String, limit: Int = 80): JSONObject? {
        val t = Net.get(c, "chat/g" + Net.okKey(room), "?orderBy=%22%24key%22&limitToLast=$limit", 45000) ?: return null
        return Net.obj(t) ?: JSONObject()
    }
    /** نسخة محفوظة بالجهاز حتى تفتح المحادثة فوراً بدون انتظار */
    private fun cacheFile(c: Context, room: String) = java.io.File(c.filesDir, "chat_" + Net.okKey(room).replace(Regex("[^A-Za-z0-9_~-]"), "_") + ".json")
    fun cached(c: Context, room: String): JSONObject? = try { cacheFile(c, room).takeIf { it.exists() }?.readText()?.let { JSONObject(it) } } catch (_: Throwable) { null }
    fun saveCache(c: Context, room: String, o: JSONObject) { try { cacheFile(c, room).writeText(o.toString()) } catch (_: Throwable) {} }
    /** يطبّق حدث البث المباشر على نسخة الرسائل */
    fun applyEvent(map: JSONObject, ev: String, path: String, data: Any?) {
        val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) {
            if (ev == "put") { val ks = map.keys().asSequence().toList(); ks.forEach { map.remove(it) } }
            if (data is JSONObject) for (k in data.keys()) { val v = data.opt(k); if (v == null || v == JSONObject.NULL) map.remove(k) else map.put(k, v) }
            return
        }
        val k = parts[0]
        if (parts.size == 1) {
            if (ev == "put") { if (data == null || data == JSONObject.NULL) map.remove(k) else map.put(k, data) }
            else if (data is JSONObject) { val m = map.optJSONObject(k) ?: JSONObject().also { map.put(k, it) }; for (f in data.keys()) { val v = data.opt(f); if (v == null || v == JSONObject.NULL) m.remove(f) else m.put(f, v) } }
        } else {
            var m = map.optJSONObject(k) ?: JSONObject().also { map.put(k, it) }
            for (i in 1 until parts.size - 1) m = m.optJSONObject(parts[i]) ?: JSONObject().also { x -> m.put(parts[i], x) }
            val f = parts.last()
            if (ev == "patch" && data is JSONObject) { val mm = m.optJSONObject(f) ?: JSONObject().also { m.put(f, it) }; for (x in data.keys()) mm.put(x, data.opt(x)) }
            else if (data == null || data == JSONObject.NULL) m.remove(f) else m.put(f, data)
        }
    }
    fun edit(c: Context, room: String, m: Msg, text: String? = null, img: String? = null): Boolean {
        val base = "chat/g" + Net.okKey(room) + "/m${m.id}"
        val a = text?.let { Net.put(c, "$base/t", JSONObject.quote(it)) } ?: true
        val b = img?.let { Net.put(c, "$base/img", JSONObject.quote(it)) } ?: true
        return a && b && Net.put(c, "$base/ed", "1")
    }
    val REASONS = listOf("كلمة غير أخلاقية", "كلام سيء", "سب وشتم", "إساءة لزميل أو تنمر", "إساءة لمدرس", "سخرية واستهزاء", "تهديد أو تخويف", "صور أو محتوى غير لائق", "أخرى")
    fun report(c: Context, room: String, m: Msg, a: Account, why: String, note: String): Boolean {
        val id = System.currentTimeMillis()
        val txt = m.text.ifEmpty { if (m.img.isNotEmpty()) "[صورة]" else if (m.hasAud) "[رسالة صوتية]" else "" }
        val gr = if (room.matches(Regex("^[1-5]$"))) room else a.grade
        return Store.addRec(c, JSONObject().put("id", id).put("k", "rp").put("ts", id).put("g", room).put("gr", gr).put("mid", m.id).put("mt", txt.take(500))
            .put("sn", m.name).put("su", m.uid).put("srole", m.role).put("rn", a.name).put("ru", a.uid).put("rr", a.role).put("why", why).put("nt", note.take(200)).put("st", "new"))
    }
    fun groupImg(g: String): String = Store.school?.groupImgs?.get(g) ?: ""
    fun send(c: Context, room: String, a: Account, text: String, img: String = "", aud: String = "", ad: Int = 0, q: String = "", opts: List<String> = emptyList()): Msg? {
        val ts = System.currentTimeMillis()
        val j = JSONObject().put("id", ts).put("u", a.uid).put("n", a.name).put("r", a.role).put("ts", ts).put("t", text)
        if (img.isNotEmpty()) j.put("img", img)
        if (aud.isNotEmpty()) j.put("aud", aud).put("ad", ad)
        if (opts.isNotEmpty()) j.put("q", q).put("o", org.json.JSONArray(opts.map { JSONObject().put("t", it) }))
        return if (Net.put(c, "chat/g" + Net.okKey(room) + "/m$ts", j.toString(), 60000)) Msg(ts, a.uid, a.name, a.role, ts, text, img, aud.isNotEmpty(), aud, ad, opts.isNotEmpty(), q, opts) else null
    }
    /** الأصوات: votes/g<الغرفة>/m<id>/u<uid> = رقم الخيار (نفس الويب) */
    fun votes(c: Context, room: String): Map<Long, Map<String, Int>>? {
        val o = Net.obj(Net.get(c, "votes/g" + Net.okKey(room)) ?: return null) ?: return emptyMap()
        return o.keys().asSequence().mapNotNull { k -> k.removePrefix("m").toLongOrNull()?.let { id -> id to (o.optJSONObject(k)?.let { v -> v.keys().asSequence().associateWith { u -> v.optInt(u, -1) } } ?: emptyMap()) } }.toMap()
    }
    fun vote(c: Context, room: String, id: Long, uid: String, i: Int?): Boolean = Net.put(c, "votes/g" + Net.okKey(room) + "/m$id/u" + Net.okKey(uid), i?.toString() ?: "null")
    /** المحادثات الخاصة الموجودة للإدارة */
    fun adminDms(c: Context): List<String> = Net.obj(Net.get(c, "chat", "?shallow=true"))?.keys()?.asSequence()?.filter { it.startsWith("gd") && (it.contains("admin") || it.startsWith("gdsup_")) }?.map { it.removePrefix("g") }?.toList() ?: emptyList()
    fun dmKey(a: Account, other: String) = "d" + listOf(a.uid, other).sorted().joinToString("~")
    /** حذف ناعم مثل الويب: تبقى الرسالة بعلامة dl وتظهر «تم حذف هذه الرسالة» */
    fun delete(c: Context, room: String, m: Msg, by: Account): Boolean = Net.put(c, "chat/g" + Net.okKey(room) + "/m${m.id}",
        JSONObject().put("id", m.id).put("u", m.uid).put("n", m.name).put("r", m.role).put("ts", m.ts).put("dl", if (by.role == "admin" || by.role == "teacher") 2 else 1).put("dby", by.role).toString())

    /** صورة من المعرض: تصغير وضغط ثم data:URL (نفس شكل الويب عند عدم توفر رافع الصور) */
    fun imageData(c: Context, uri: android.net.Uri): String? = Media.imageData(c, uri)
    private fun imageDataOld(c: Context, uri: android.net.Uri): String? = try {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        var sm = 1; while (maxOf(o.outWidth, o.outHeight) / sm > 2000) sm *= 2
        val b0 = c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sm }) }!!
        val k = 1024f / maxOf(b0.width, b0.height); val b = if (k < 1) android.graphics.Bitmap.createScaledBitmap(b0, (b0.width * k).toInt(), (b0.height * k).toInt(), true) else b0
        val out = java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 72, out)
        "data:image/jpeg;base64," + android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
    } catch (_: Throwable) { null }
    /** اسم الكروب من بيانات المدرسة إن وجد */
    fun roomName(g: String): String = Store.school?.groups?.get(g) ?: when (g) { "p" -> "كروب ولي الأمر"; "all" -> "كروب الطلاب العام"; else -> "كروب " + gradeName(g) }
}

class RoomItem(val key: String, val title: String, val sub: String, val tint: Int)

@Composable
fun ChatsPage(a: Account, nav: Nav, back: (() -> Unit)?) {
    val rooms = buildList {
        when (a.role) {
            "parent" -> add(RoomItem("p", "كروب ولي الأمر", "أولياء أمور الطلاب والإدارة", 2))
            "teacher" -> a.stageGrades.forEach { g -> add(RoomItem(g, ChatApi.roomName(g), "طلاب " + gradeName(g) + " ومدرّسوه", g.toInt())) }
            "admin" -> { a.stageGrades.forEach { g -> add(RoomItem(g, ChatApi.roomName(g), "طلاب ومدرّسو الصف", g.toInt())) }; add(RoomItem("p", "كروب ولي الأمر", "أولياء أمور الطلاب", 2)) }
            else -> if (a.grade.isNotEmpty()) add(RoomItem(a.grade, ChatApi.roomName(a.grade), if (a.role == "teacher") "كروب طلابك" else "زملاؤك ومدرّسو الصف", 0))
        }
    }
    val c = LocalContext.current
    var people by remember { mutableStateOf<List<JSONObject>?>(null) }
    var dms by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            if (a.role == "admin") { dms = ChatApi.adminDms(c); people = accountsAll(c) ?: emptyList() }
            else {
                val all = Net.obj(Net.get(c, "accounts", "?orderBy=%22role%22&equalTo=%22teacher%22") ?: Net.get(c, "accounts"))
                people = all?.let { o -> o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.toList() }?.filter {
                    it.optString("role") == "teacher" && !it.optBoolean("kicked") && (it.opt("createdAt")?.toString() ?: "") != a.uid &&
                        (a.role == "teacher" || it.optString("grade").isEmpty() || teacherGrades(it).any { tg -> tg.contains(if (a.role == "parent") (Store.school?.students?.firstOrNull { s -> Match.sameStudentName(s.name, a.child) }?.grade ?: a.grade) else a.grade) })
                } ?: emptyList()
            }
        }
    }
    Scroll {
        PageHead("المحادثات", "", back)
        ListCard(rooms.map { r -> Row3(r.title, Ic.users, r.tint, r.sub, img = ChatApi.groupImg(r.key)) { nav.go(Route("room", r.key, r.title)) } })
        val chs = channelsFor(a)
        if (chs.isNotEmpty()) {
            T("القنوات", 19.sp, FontWeight.ExtraBold)
            ListCard(chs.mapIndexed { i, ch -> Row3(ch.s("cn"), Ic.channel, i + 1, listOf(ch.s("on"), ch.s("sj")).filter { it.isNotEmpty() }.joinToString(" · "), img = ch.s("img")) { nav.go(Route("chan", ch.id, ch.s("cn"))) } })
        }
        if (a.role == "admin") {
            T("المحادثات الخاصة", 19.sp, FontWeight.ExtraBold)
            val p = people
            if (p == null) Empty("جاري التحميل...")
            else if (dms.isEmpty()) Empty("لا توجد محادثات خاصة. تقدر تراسل أي شخص من «حسابات المستخدمين»")
            else ListCard(dms.mapIndexed { i, k ->
                val other = if (k.startsWith("dsup_")) k.removePrefix("dsup_") else k.removePrefix("d").split("~").firstOrNull { it != "admin" } ?: ""
                val acc = p.firstOrNull { (it.opt("createdAt")?.toString() ?: "") == other }
                val nm = (acc?.optString("name") ?: "مستخدم") + (if (k.startsWith("dsup_")) " · الدعم" else "")
                Row3(nm, Ic.user, i + 2, acc?.let { x -> listOf(x.optString("role").let { r -> when (r) { "student" -> "طالب"; "teacher" -> "مدرّس"; "parent" -> "ولي أمر"; else -> "" } }, gradeName(x.optString("grade"))).filter { it.isNotEmpty() }.joinToString(" · ") } ?: "") { nav.go(Route("room", k, nm)) }
            })
        } else {
            T(if (a.role == "teacher") "محادثة المدرّسين" else "مراسلة المدرّسين والإدارة", 19.sp, FontWeight.ExtraBold)
            val rows = mutableListOf(Row3("إدارة المدرسة", Ic.shield, 0, "مراسلة خاصة مع الإدارة") { nav.go(Route("room", ChatApi.dmKey(a, "admin"), "إدارة المدرسة")) },
                Row3("الدعم", Ic.info, 1, "مشكلة بالتطبيق أو بحسابك") { nav.go(Route("room", "dsup_" + a.uid, "الدعم")) })
            if (a.role == "student") rows.add(0, Row3("محادثة الأصدقاء", Ic.users, 4, "طلاب " + gradeName(a.grade)) { nav.go(Route("friends")) })
            val p = people
            if (p != null) p.sortedBy { it.optString("name") }.forEachIndexed { i, t ->
                val other = t.opt("createdAt")?.toString() ?: t.optString("name")
                rows.add(Row3(t.optString("name"), Ic.teacher, i + 3, listOf(t.optString("subject"), gradeName(t.optString("grade"))).filter { it.isNotEmpty() }.joinToString(" · ")) { nav.go(Route("room", ChatApi.dmKey(a, other), t.optString("name"))) })
            }
            ListCard(rows)
            if (p == null) Empty("جاري تحميل المدرّسين...")
        }
    }
}

fun accountsAll(c: Context): List<JSONObject>? = Net.obj(Net.get(c, "accounts", timeout = 30000))?.let { o -> o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.toList() }

@Composable
fun ChatRoom(a: Account, room: String, title: String, back: () -> Unit) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var msgs by remember { mutableStateOf<List<Msg>?>(null) }
    var votes by remember { mutableStateOf<Map<Long, Map<String, Int>>>(emptyMap()) }
    var text by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    var delAsk by remember { mutableStateOf<Msg?>(null) }
    var pollForm by remember { mutableStateOf(false) }
    var recOn by remember { mutableStateOf(false) }; var recSecs by remember { mutableIntStateOf(0) }
    fun added(m: Msg?) { if (m == null) err = "ما انرسلت، حاول مرة ثانية" else { err = ""; msgs = (msgs ?: emptyList()) + m; scope.launch { list.scrollToItem((msgs?.size ?: 1) - 1) } } }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            err = "جاري إرسال الصورة..."
            added(withContext(Dispatchers.IO) { ChatApi.imageData(c, uri)?.let { ChatApi.send(c, room, a, "", it) } })
        }
    }
    val micPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { recOn = Recorder.start(c); if (!recOn) err = "تعذّر تشغيل المايكروفون" } else err = "اسمح للتطبيق باستخدام المايكروفون حتى ترسل رسالة صوتية"
    }
    LaunchedEffect(recOn) { while (recOn) { recSecs = Recorder.elapsed(); if (recSecs >= 120) break; delay(300) } }
    DisposableEffect(Unit) { AppState.room = room; onDispose { AppState.room = null; if (Recorder.on) Recorder.stop(false) } }
    LaunchedEffect(room) {
        /* 1) النسخة المحفوظة تطلع فوراً  2) بث مباشر من القاعدة (مثل واتساب)  3) إذا البث ما اشتغل نرجع للتحديث كل كم ثانية */
        val map = withContext(Dispatchers.IO) { ChatApi.cached(c, room) } ?: JSONObject()
        if (map.length() > 0) msgs = ChatApi.parseAll(map)
        var lastSave = 0L
        while (true) {
            var events = 0
            val alive = this
            withContext(Dispatchers.IO) {
                Net.stream(c, "chat/g" + Net.okKey(room), "?orderBy=%22%24key%22&limitToLast=80", { alive.isActive }) { ev, path, data ->
                    synchronized(map) { ChatApi.applyEvent(map, ev, path, data) }
                    events++
                    val l = synchronized(map) { ChatApi.parseAll(map) }
                    msgs = l; err = ""
                    if (System.currentTimeMillis() - lastSave > 4000) { lastSave = System.currentTimeMillis(); synchronized(map) { ChatApi.saveCache(c, room, JSONObject(map.toString())) } }
                }
            }
            if (events == 0) {
                val raw = withContext(Dispatchers.IO) { ChatApi.loadRaw(c, room) }
                if (raw != null) { synchronized(map) { map.keys().asSequence().toList().forEach { map.remove(it) }; raw.keys().forEach { k -> map.put(k, raw.opt(k)) } }; msgs = ChatApi.parseAll(map); err = ""; withContext(Dispatchers.IO) { ChatApi.saveCache(c, room, raw) } }
                else if (msgs == null) err = "تعذّر تحميل الرسائل، تأكد من الإنترنت"
            } else withContext(Dispatchers.IO) { synchronized(map) { ChatApi.saveCache(c, room, JSONObject(map.toString())) } }
            if (msgs?.any { it.poll } == true) withContext(Dispatchers.IO) { ChatApi.votes(c, room) }?.let { votes = it }
            delay(if (events == 0) 3000 else 1500)
        }
    }
    LaunchedEffect(Unit) { while (true) { delay(5000); if (msgs?.any { it.poll } == true) withContext(Dispatchers.IO) { ChatApi.votes(c, room) }?.let { votes = it } } }
    val count = msgs?.size ?: 0
    LaunchedEffect(count) { if (count > 0) list.scrollToItem(count - 1) }
    val canPoll = a.role == "teacher" || a.role == "admin"
    val chatSt = remember(room) { ChatStyle.load(c, room) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle(back); Spacer(Modifier.width(10.dp))
            Glass(Modifier.weight(1f), radius = 24.dp, pad = 8.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dm = room.startsWith("d")
                    Avatar(if (dm) "" else ChatApi.groupImg(room), title, 42.dp, logo = !dm || title == "إدارة المدرسة" || title == "الدعم"); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        T(title, 16.5.sp, FontWeight.ExtraBold, lines = 1)
                        T(msgs?.let { m -> if (dm) "محادثة خاصة" else "${m.map { it.uid }.distinct().size} مشارك · ${m.size} رسالة" } ?: "جاري التحميل...", 12.5.sp, FontWeight.SemiBold, p.tx2, lines = 1)
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().then(wallBrush(chatSt.wall)?.let { Modifier.background(it) } ?: if (chatSt.bg != 0L) Modifier.background(Color(chatSt.bg)) else Modifier)) {
          CompositionLocalProvider(LocalChatSt provides chatSt) {
            val m = msgs
            if (m == null || m.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    T(err.ifEmpty { if (m == null) "جاري التحميل..." else "لا توجد رسائل بعد، ابدأ المحادثة" }, 14.sp, FontWeight.SemiBold, p.tx2)
                }
            } else LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(m, key = { it.id.toString() + it.ts }) { msg ->
                    Bubble(msg, msg.uid == a.uid, votes[msg.id] ?: emptyMap(), a.uid, onVote = if (a.role == "student") { i ->
                        val mine = votes[msg.id]?.get("u" + Net.okKey(a.uid))
                        val nv = if (mine == i) null else i
                        votes = votes + (msg.id to ((votes[msg.id] ?: emptyMap()) - ("u" + Net.okKey(a.uid)) + (if (nv != null) mapOf(("u" + Net.okKey(a.uid)) to nv) else emptyMap())))
                        scope.launch { if (!withContext(Dispatchers.IO) { ChatApi.vote(c, room, msg.id, a.uid, nv) }) err = "ما انحفظ التصويت" }
                    } else null) { if (!msg.deleted && !msg.poll) delAsk = msg }
                }
            }
          }
        }
        if (err.isNotEmpty() && msgs != null) T(err, 13.sp, FontWeight.Bold, p.acc, Modifier.padding(horizontal = 18.dp))
        delAsk?.let { d -> MsgMenu(a, room, d, { delAsk = null }) { upd -> msgs = msgs?.map { if (it.id == d.id) upd(it) else it } } }
        if (recOn) Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(p.gl2).clickable { Recorder.stop(false); recOn = false }, contentAlignment = Alignment.Center) { Icon(Ic.trash, "إلغاء", tint = Color(0xFFC0392B), modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(Color(0x22C0392B)).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                T("● جاري التسجيل  ${recSecs / 60}:${"%02d".format(recSecs % 60)}", 15.sp, FontWeight.ExtraBold, Color(0xFFC0392B))
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(52.dp).clip(CircleShape).background(p.accB).clickable {
                val r = Recorder.stop(true); recOn = false
                if (r == null) err = "التسجيل قصير جداً" else scope.launch { err = "جاري إرسال الرسالة الصوتية..."; added(withContext(Dispatchers.IO) { ChatApi.send(c, room, a, "", aud = r.first, ad = r.second) }) }
            }, contentAlignment = Alignment.Center) { Icon(Ic.send, "إرسال", tint = Color.White, modifier = Modifier.size(22.dp)) }
        } else Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(p.gl2).border(1.dp, p.glb, CircleShape).clickable {
                picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, contentAlignment = Alignment.Center) { Icon(Ic.image, "صورة", tint = p.tx, modifier = Modifier.size(21.dp)) }
            if (canPoll) { Spacer(Modifier.width(6.dp)); Box(Modifier.size(46.dp).clip(CircleShape).background(p.gl2).border(1.dp, p.glb, CircleShape).clickable { pollForm = true }, contentAlignment = Alignment.Center) { Icon(Ic.poll, "سؤال للطلبة", tint = p.tx, modifier = Modifier.size(21.dp)) } }
            Spacer(Modifier.width(8.dp))
            val sh = RoundedCornerShape(26.dp)
            Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) T("اكتب رسالة...", 15.sp, FontWeight.SemiBold, p.tx3)
                BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 5, cursorBrush = SolidColor(p.acc),
                    textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(52.dp).clip(CircleShape).background(p.accB).clickable {
                val t = text.trim()
                if (t.isEmpty()) {
                    if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) { recOn = Recorder.start(c); if (!recOn) err = "تعذّر تشغيل المايكروفون" }
                    else micPerm.launch(android.Manifest.permission.RECORD_AUDIO)
                    return@clickable
                }
                text = ""
                scope.launch {
                    val sent = withContext(Dispatchers.IO) { ChatApi.send(c, room, a, t) }
                    if (sent == null) { text = t; err = "ما انرسلت الرسالة، حاول مرة ثانية" } else added(sent)
                }
            }, contentAlignment = Alignment.Center) { Icon(if (text.isBlank()) Ic.mic else Ic.send, if (text.isBlank()) "تسجيل صوت" else "إرسال", tint = Color.White, modifier = Modifier.size(22.dp)) }
        }
    }
    if (pollForm) PollForm({ pollForm = false }) { q, o -> pollForm = false; scope.launch { added(withContext(Dispatchers.IO) { ChatApi.send(c, room, a, "", q = q, opts = o) }) } }
}

@Composable
private fun PollForm(dismiss: () -> Unit, send: (String, List<String>) -> Unit) {
    var q by remember { mutableStateOf("") }; val o = remember { mutableStateListOf("", "") }; var msg by remember { mutableStateOf("") }
    FormSheet("سؤال للطلبة", dismiss) {
        Field(q, { q = it }, "اكتب السؤال", Ic.poll)
        o.forEachIndexed { i, v -> Field(v, { o[i] = it }, "الخيار ${i + 1}", Ic.check) }
        if (o.size < 6) Chip("+ إضافة خيار", false) { o.add("") }
        Msg(msg)
        PrimaryBtn("نشر السؤال") {
            val opts = o.map { it.trim() }.filter { it.isNotEmpty() }
            if (q.isBlank() || opts.size < 2) { msg = "اكتب السؤال وخيارين على الأقل"; return@PrimaryBtn }
            send(q.trim(), opts)
        }
    }
}

private val TF = SimpleDateFormat("h:mm a", Locale("ar"))

@Composable
fun Bubble(m: Msg, me: Boolean, votes: Map<String, Int> = emptyMap(), uid: String = "", onVote: ((Int) -> Unit)? = null, onLong: () -> Unit = {}) {
    val p = P; val st = LocalChatSt.current
    val sh = if (me) RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp) else RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
    val bubC = if (me && st.bub != 0L) Color(st.bub) else null
    val lightBub = bubC != null && (bubC.red * .3f + bubC.green * .59f + bubC.blue * .11f) > .6f
    val fg = if (st.tx != 0L) Color(st.tx) else if (me) (if (lightBub) Color(0xFF16213A) else Color.White) else p.tx
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (me) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.Bottom) {
        if (!me) { UserAvatar(m.uid, m.name, 32.dp, admin = m.role == "admin"); Spacer(Modifier.width(6.dp)) }
        Column(Modifier.widthIn(max = 300.dp).pointerInput(m.id) { detectTapGestures(onLongPress = { onLong() }) }.clip(sh).then(if (bubC != null) Modifier.background(bubC) else if (me) Modifier.background(p.accB) else Modifier.background(p.gl2).border(1.dp, p.glb, sh)).padding(horizontal = 14.dp, vertical = 8.dp)) {
            if (!me) T(m.name + roleTag(m.role), 13.sp, FontWeight.ExtraBold, p.acc, lines = 1)
            if (m.deleted) T("🚫 تم حذف هذه الرسالة", 14.5.sp, FontWeight.SemiBold, if (me) Color(0xDDFFFFFF) else p.tx2)
            else if (m.img.isNotEmpty()) { NetImage(m.img, Modifier.widthIn(max = 260.dp).heightIn(max = 300.dp).clip(RoundedCornerShape(16.dp)).clickable { Viewer.img = m.img }, crop = false, desc = "صورة"); Spacer(Modifier.height(4.dp)) }
            if (!m.deleted && m.hasAud && m.aud.isNotEmpty()) { VoiceChip(m.id.toString(), m.aud, me, m.ad); Spacer(Modifier.height(4.dp)) }
            if (!m.deleted && m.poll) {
                val tot = votes.values.count { it in m.opts.indices }; val mine = votes["u" + Net.okKey(uid)]
                T("📊 " + m.q.ifEmpty { "سؤال" }, 15.5.sp, FontWeight.ExtraBold, fg)
                T("سؤال · $tot صوت" + (if (onVote != null) " · اضغط على خيار للتصويت" else ""), 12.sp, FontWeight.SemiBold, if (me) Color(0xCCFFFFFF) else p.tx2)
                m.opts.forEachIndexed { i, t ->
                    val n = votes.values.count { it == i }; val pc = if (tot > 0) n * 100 / tot else 0
                    Box(Modifier.padding(top = 6.dp).widthIn(min = 220.dp).clip(RoundedCornerShape(14.dp)).background(if (me) Color(0x22FFFFFF) else p.field).then(if (onVote != null) Modifier.clickable { onVote(i) } else Modifier)) {
                        Box(Modifier.matchParentSize()) { if (pc > 0) Box(Modifier.fillMaxHeight().fillMaxWidth(pc / 100f).background(if (me) Color(0x33FFFFFF) else p.acc.copy(alpha = .18f))) }
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            T((if (mine == i) "✓ " else "") + t, 14.5.sp, FontWeight.Bold, fg, Modifier.weight(1f)); T("$n ($pc%)", 12.5.sp, FontWeight.Bold, if (me) Color(0xDDFFFFFF) else p.tx2)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            if (!m.deleted && m.text.isNotEmpty()) T(m.text, st.fs.sp, if (st.bold) FontWeight.ExtraBold else FontWeight.SemiBold, fg, big = true)
            T((if (m.edited && !m.deleted) "تم التعديل · " else "") + TF.format(Date(m.ts)), 11.sp, FontWeight.SemiBold, if (me) Color(0xCCFFFFFF) else p.tx3)
        }
    }
}

fun roleTag(r: String) = when (r) { "teacher" -> " · مدرّس"; "admin" -> " · الإدارة"; "parent" -> " · ولي أمر"; else -> "" }

/** خيارات الرسالة (ضغطة مطوّلة) مثل النسخة القديمة: نسخ، تعديل الرسالة، تعديل الصورة، حذف، إبلاغ */
@Composable
fun MsgMenu(a: Account, room: String, m: Msg, dismiss: () -> Unit, update: ((Msg) -> Msg) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    val mine = m.uid == a.uid; val staff = a.role == "teacher" || a.role == "admin"
    var mode by remember { mutableStateOf("menu") }; var text by remember { mutableStateOf(m.text) }; var why by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true; val d = withContext(Dispatchers.IO) { Media.imageData(c, uri, 1100, 78) }
            val ok = d != null && withContext(Dispatchers.IO) { ChatApi.edit(c, room, m, img = d) }
            busy = false; if (ok) { update { it.copy(img = d!!, edited = true) }; dismiss() } else msg = "ما انحفظ التعديل"
        }
    }
    when (mode) {
        "menu" -> FormSheet("خيارات الرسالة", dismiss) {
            val rows = buildList {
                if (m.text.isNotEmpty()) add(Row3("نسخ النص", Ic.file, 1) {
                    (c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("msg", m.text)); dismiss()
                })
                if (mine && m.img.isNotEmpty()) add(Row3("تعديل الصورة", Ic.image, 2) { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                if (mine && !m.hasAud) add(Row3("تعديل الرسالة", Ic.edit, 3) { mode = "edit" })
                if (mine || staff) add(Row3("حذف الرسالة", Ic.trash, 6) { mode = "del" })
                if (!mine && a.role != "admin") add(Row3("إبلاغ عن الرسالة", Ic.shield, 0) { mode = "report" })
            }
            ListCard(rows); if (busy) Msg("جاري الحفظ...", true); Msg(msg)
        }
        "edit" -> FormSheet("تعديل الرسالة", dismiss) {
            Area(text, { text = it }, "اكتب الرسالة"); Msg(msg)
            PrimaryBtn("حفظ", busy = busy) {
                val t = text.trim(); if (t.isEmpty() && m.img.isEmpty()) return@PrimaryBtn
                busy = true; scope.launch { val ok = withContext(Dispatchers.IO) { ChatApi.edit(c, room, m, text = t) }; busy = false; if (ok) { update { it.copy(text = t, edited = true) }; dismiss() } else msg = "ما انحفظ التعديل" }
            }
        }
        "del" -> FormSheet("حذف هذه الرسالة عند الجميع؟", dismiss) {
            Msg(msg)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { PrimaryBtn("حذف", busy = busy) { busy = true; scope.launch { val ok = withContext(Dispatchers.IO) { ChatApi.delete(c, room, m, a) }; busy = false; if (ok) { update { it.copy(deleted = true, text = "", img = "", aud = "", hasAud = false, poll = false) }; dismiss() } else msg = "تعذّر الحذف" } } }
                Box(Modifier.weight(1f)) { ChipFill("إلغاء", false) { dismiss() } }
            }
        }
        "report" -> FormSheet("إبلاغ عن الرسالة", dismiss) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.field).padding(12.dp)) {
                T(m.name, 13.sp, FontWeight.ExtraBold, p.acc); T(m.text.ifEmpty { if (m.img.isNotEmpty()) "[صورة]" else "[رسالة صوتية]" }.take(300), 14.5.sp, FontWeight.SemiBold)
            }
            T("سبب البلاغ", 15.sp, FontWeight.ExtraBold)
            ChatApi.REASONS.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { r -> Box(Modifier.weight(1f)) { ChipFill(r, why == r) { why = r } } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
            Field(note, { note = it }, "اكتب ملاحظة (اختياري)", Ic.edit)
            Msg(msg)
            PrimaryBtn("إرسال البلاغ", busy = busy) {
                if (why.isEmpty()) { msg = "اختر سبب البلاغ"; return@PrimaryBtn }
                if (Store.recs.any { it.k == "rp" && it.s("ru") == a.uid && it.s("mid") == m.id.toString() && it.s("g") == room }) { msg = "سبق وأبلغت عن هذه الرسالة"; return@PrimaryBtn }
                busy = true; scope.launch { val ok = withContext(Dispatchers.IO) { ChatApi.report(c, room, m, a, why, note.trim()) }; busy = false; if (ok) { msg = ""; mode = "done" } else msg = "ما وصل البلاغ، حاول مرة ثانية" }
            }
            ChipFill("لا أريد إرسال بلاغ", false) { dismiss() }
        }
        else -> FormSheet("وصل البلاغ ✓", dismiss) { T("وصل البلاغ للإدارة والمدرس، شكراً لك.", 15.sp, FontWeight.SemiBold, p.tx2); PrimaryBtn("تمام") { dismiss() } }
    }
}

/** بلاغات الطلبة (للمدرس والإدارة): سجلات k='rp' */
@Composable
fun ReportsPage(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var tick by remember { mutableIntStateOf(0) }; tick.let { }
    LaunchedEffect(Unit) { if (withContext(Dispatchers.IO) { Store.refreshRecs(c) }) tick++ }
    val list = Store.recs.filter { it.k == "rp" && (a.role == "admin" || a.grade.isEmpty() || it.s("gr").take(1) == a.grade.take(1)) }.sortedByDescending { it.ts }
    Scroll {
        PageHead("بلاغات الطلبة", "${list.count { it.s("st") == "new" }} بلاغ جديد", back)
        if (list.isEmpty()) Empty("لا توجد بلاغات")
        list.forEach { r ->
            Glass(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(r.s("why"), 16.sp, FontWeight.ExtraBold, if (r.s("st") == "new") Color(0xFFC0392B) else p.tx, Modifier.weight(1f))
                    T(if (r.s("st") == "new") "جديد" else "تمت المراجعة", 12.sp, FontWeight.Bold, p.tx3)
                }
                T("المُبلَّغ عنه: " + r.s("sn") + roleTag(r.s("srole")) + " · " + ChatApi.roomName(r.s("g").ifEmpty { r.s("gr") }), 13.sp, FontWeight.SemiBold, p.tx2)
                Spacer(Modifier.height(6.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.field).padding(10.dp)) { T(r.s("mt"), 14.5.sp, FontWeight.SemiBold) }
                if (r.s("nt").isNotEmpty()) T("ملاحظة: " + r.s("nt"), 13.sp, FontWeight.SemiBold, p.tx2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("من " + r.s("rn") + " · " + ago(r.ts), 12.sp, FontWeight.SemiBold, p.tx3, Modifier.weight(1f))
                    if (r.s("st") == "new") T("تمت المراجعة ✓", 13.sp, FontWeight.ExtraBold, p.acc, Modifier.clickable { scope.launch { if (withContext(Dispatchers.IO) { Store.setRec(c, r.id, "st", "\"done\"") }) { r.o.put("st", "done"); tick++ } } }.padding(6.dp))
                    if (a.role == "admin") DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
    }
}
