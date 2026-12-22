package com.alfarabi.app

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** رسالة محادثة: نفس بنية الويب chat/g<الغرفة>/m<id> */
data class Msg(val id: Long, val uid: String, val name: String, val role: String, val ts: Long, val text: String, val img: String, val hasAud: Boolean, val aud: String = "", val ad: Int = 0, val poll: Boolean = false, val q: String = "", val opts: List<String> = emptyList(), val deleted: Boolean = false, val edited: Boolean = false,
               /** الرد على رسالة: rp = {id, n, t} (نفس النسخة القديمة x.rp.n) */
               val rpId: Long = 0, val rpN: String = "", val rpT: String = "",
               /** مشاركة حساب شخص: pf = {u, n, g, r} */
               val pfU: String = "", val pfN: String = "", val pfG: String = "",
               /** سجل مكالمة: ce انتهت / cd رفض (ad = المدة) */
               val call: String = "",
               /** وسائط (فيديو/ملف) مرفوعة بأجزاء: md = {id,k,n,t,s,c,th} */
               val md: String = "")

object ChatApi {
    fun parse(it: JSONObject): Msg? {
        if (it.optLong("ts") <= 0 || it.optBoolean("del")) return null
        if (it.has("c")) { val cv = it.optString("c"); return if (cv == "ce" || cv == "cd") Msg(it.optLong("id", it.optLong("ts")), it.opt("u")?.toString() ?: "", it.optString("n"), "", it.optLong("ts"), "", "", false, ad = it.optInt("dur", 0), call = cv) else null }
        return Msg(it.optLong("id", it.optLong("ts")), it.opt("u")?.toString() ?: "", it.optString("n"), it.optString("r"), it.optLong("ts"), it.optString("t", ""),
            it.optString("img", ""), it.has("aud"), it.optString("aud", ""), it.optInt("ad", 0), it.has("o"),
            it.optString("q", ""), Net.list(it.opt("o")).map { x -> if (x is JSONObject) x.optString("t") else x.toString() }, it.has("dl"), it.has("ed"),
            it.optJSONObject("rp")?.optLong("id") ?: 0L, it.optJSONObject("rp")?.optString("n") ?: "", it.optJSONObject("rp")?.optString("t") ?: "",
            it.optJSONObject("pf")?.opt("u")?.toString() ?: "", it.optJSONObject("pf")?.optString("n") ?: "", it.optJSONObject("pf")?.optString("g") ?: "",
            md = it.optJSONObject("md")?.toString() ?: "")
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
    fun preview(m: Msg): String = when { m.deleted -> "رسالة محذوفة"; m.text.isNotEmpty() -> m.text.take(120); m.poll -> "استفتاء: " + m.q; m.img.isNotEmpty() -> "صورة"; m.md.isNotEmpty() -> (if (JSONObject(m.md).optString("k") == "vid") "فيديو" else "ملف"); m.hasAud -> "رسالة صوتية"; else -> "رسالة" }
    fun send(c: Context, room: String, a: Account, text: String, img: String = "", aud: String = "", ad: Int = 0, q: String = "", opts: List<String> = emptyList(), rp: Msg? = null, pf: JSONObject? = null, md: JSONObject? = null): Msg? {
        val ts = System.currentTimeMillis()
        val j = JSONObject().put("id", ts).put("u", a.uid).put("n", a.name).put("r", a.role).put("ts", ts).put("t", text)
        if (pf != null) j.put("pf", pf)
        if (md != null) j.put("md", md)
        if (rp != null) j.put("rp", JSONObject().put("id", rp.id).put("n", rp.name).put("t", preview(rp)))
        if (img.isNotEmpty()) j.put("img", img)
        if (aud.isNotEmpty()) j.put("aud", aud).put("ad", ad)
        if (opts.isNotEmpty()) j.put("q", q).put("o", org.json.JSONArray(opts.map { JSONObject().put("t", it) }))
        return if (Net.put(c, "chat/g" + Net.okKey(room) + "/m$ts", j.toString(), 60000)) Msg(ts, a.uid, a.name, a.role, ts, text, img, aud.isNotEmpty(), aud, ad, opts.isNotEmpty(), q, opts,
            rpId = rp?.id ?: 0L, rpN = rp?.name ?: "", rpT = rp?.let { preview(it) } ?: "", pfU = pf?.opt("u")?.toString() ?: "", pfN = pf?.optString("n") ?: "", pfG = pf?.optString("g") ?: "", md = md?.toString() ?: "") else null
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
    fun roomName(g: String): String = Store.school?.groups?.get(g) ?: if (isELearn(g)) "الدراسة الإلكترونية · " + gradeName(eGrade(g)) else when (g) { "p" -> "كروب ولي الأمر"; "all" -> "كروب الطلاب العام"; else -> "كروب " + gradeName(g) }
}

class RoomItem(val key: String, val title: String, val sub: String, val tint: Int)

/** المدرّسين اللي يقدر يراسلهم المستخدم (لغير الإدارة) */
fun dmPeople(c: Context, a: Account): List<JSONObject> {
    val all = Net.obj(Net.get(c, "accounts", "?orderBy=%22role%22&equalTo=%22teacher%22") ?: Net.get(c, "accounts"))
    val g = if (a.role == "parent") (Store.school?.students?.firstOrNull { s -> Match.sameStudentName(s.name, a.child) }?.grade ?: a.grade) else a.grade
    return all?.let { o -> o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.toList() }?.filter {
        it.optString("role") == "teacher" && !it.optBoolean("kicked") && (it.opt("createdAt")?.toString() ?: "") != a.uid &&
            (a.role == "teacher" || it.optString("grade").isEmpty() || teacherGrades(it).any { tg -> tg.contains(g) })
    } ?: emptyList()
}

/** غرف المراسلة المتاحة لغير الإدارة: الإدارة + الدعم + المدرّسين (المفتاح، الاسم، الوصف، رقم الحساب) */
fun dmCands(a: Account, people: List<JSONObject>?): List<Triple<String, String, String>> = buildList {
    add(Triple(ChatApi.dmKey(a, "admin"), "إدارة المدرسة", "مراسلة خاصة مع الإدارة"))
    add(Triple("dsup_" + a.uid, "الدعم", "مشكلة بالتطبيق أو بحسابك"))
    people?.sortedBy { it.optString("name") }?.forEach { t ->
        val other = t.opt("createdAt")?.toString() ?: t.optString("name")
        add(Triple(ChatApi.dmKey(a, other), t.optString("name"), listOf(t.optString("subject"), gradeName(t.optString("grade"))).filter { it.isNotEmpty() }.joinToString(" · ")))
    }
}

/** آخر رسائل كل غرفة (طلبات متوازية خفيفة) */
suspend fun loadLasts(c: Context, keys: List<String>, n: Int): Map<String, List<Msg>> {
    val out = HashMap<String, List<Msg>>()
    keys.chunked(8).forEach { part ->
        kotlinx.coroutines.coroutineScope {
            part.map { k -> async { val m = try { ChatApi.load(c, k, n) } catch (_: Throwable) { null }; if (!m.isNullOrEmpty()) synchronized(out) { out[k] = m } } }.forEach { it.join() }
        }
    }
    return out
}

/** اسم الطرف الثاني لمحادثة خاصة عند الإدارة */
fun adminDmTitle(k: String, people: List<JSONObject>?): Pair<String, String> {
    val other = if (k.startsWith("dsup_")) k.removePrefix("dsup_") else k.removePrefix("d").split("~").firstOrNull { it != "admin" } ?: ""
    val acc = people?.firstOrNull { (it.opt("createdAt")?.toString() ?: "") == other }
    val nm = (acc?.optString("name")?.ifEmpty { null } ?: "مستخدم") + (if (k.startsWith("dsup_")) " · الدعم" else "")
    val sub = acc?.let { x -> listOf(when (x.optString("role")) { "student" -> "طالب"; "teacher" -> "مدرّس"; "parent" -> "ولي أمر"; else -> "" }, gradeName(x.optString("grade"))).filter { it.isNotEmpty() }.joinToString(" · ") } ?: ""
    return nm to sub
}

class CEntry(val key: String, val title: String, val kind: Int, val img: String, val logo: Boolean, val route: Route, val ts: Long, val prev: String, val unread: Int, val uid: String = "")

@Composable
fun ChatsPage(a: Account, nav: Nav, back: (() -> Unit)?) {
    Stage.v.let { }
    val ctx = LocalContext.current; val p = P
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { if (withContext(Dispatchers.IO) { Store.refreshRecs(ctx) }) tick++; delay(8000) } }
    tick.let { }
    val rooms = buildList {
        when (a.role) {
            "parent" -> add(RoomItem("p", "كروب ولي الأمر", "أولياء أمور الطلاب والإدارة", 2))
            "teacher" -> a.stageGrades.forEach { g -> add(RoomItem(g, ChatApi.roomName(g), "طلاب " + gradeName(g) + " ومدرّسوه", g.toInt())) }
            "admin" -> { a.stageGrades.forEach { g -> add(RoomItem(g, ChatApi.roomName(g), "طلاب ومدرّسو الصف", g.toInt())) }; add(RoomItem("p", "كروب ولي الأمر", "أولياء أمور الطلاب", 2)) }
            else -> if (a.grade.isNotEmpty()) add(RoomItem(a.grade, ChatApi.roomName(a.grade), if (a.role == "teacher") "كروب طلابك" else "زملاؤك ومدرّسو الصف", 0))
        }
    }
    /* آخر الرسائل بكل كروب ومحادثة خاصة: للمعاينة والوقت وعدد الجديدة */
    var lasts by remember { mutableStateOf<Map<String, List<Msg>>>(emptyMap()) }
    var dms by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    var refresh by remember { mutableIntStateOf(0) }
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(life) { val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) refresh++ }; life.lifecycle.addObserver(o); onDispose { life.lifecycle.removeObserver(o) } }
    LaunchedEffect(refresh) {
        while (true) {
            withContext(Dispatchers.IO) {
                val g = loadLasts(ctx, rooms.map { it.key }, 15)
                lasts = lasts + g
                if (a.role == "admin") {
                    val keys = ChatApi.adminDms(ctx).map { it.removePrefix("g") }
                    val ppl = if (keys.isEmpty()) null else accountsAll(ctx)
                    dms = keys.map { k -> val t = adminDmTitle(k, ppl); Triple(k, t.first, t.second) }
                    lasts = lasts + loadLasts(ctx, keys, 15)
                } else {
                    val cands = dmCands(a, try { dmPeople(ctx, a) } catch (_: Throwable) { null })
                    val one = loadLasts(ctx, cands.map { it.first }, 1)
                    val talked = cands.filter { one.containsKey(it.first) }
                    dms = talked
                    lasts = lasts + loadLasts(ctx, talked.map { it.first }, 15)
                }
            }
            delay(15000)
        }
    }
    val chs = channelsFor(a)
    var f by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf("") }; var search by remember { mutableStateOf(false) }
    fun unreadOf(k: String, l: List<Msg>?): Int = if (l == null) 0 else ChatSeen.unread(ctx, k, l, a.uid)
    val entries = buildList {
        rooms.forEach { r -> val l = lasts[r.key]; val m = l?.lastOrNull()
            add(CEntry(r.key, r.title, 1, ChatApi.groupImg(r.key), true, Route("room", r.key, r.title), m?.ts ?: 0L,
                m?.let { (if (it.uid == a.uid) "أنت: " else it.name.split(" ").take(2).joinToString(" ") + ": ") + ChatApi.preview(it) } ?: r.sub, unreadOf(r.key, l))) }
        chs.forEach { ch ->
            val posts = Store.recs.filter { it.k == "cp" && it.s("ch") == ch.id }
            val lp = posts.maxByOrNull { it.ts }
            val sk = "ch_" + ch.id
            val un = if (lp == null) 0 else if (!ChatSeen.has(ctx, sk)) { ChatSeen.mark(ctx, sk, lp.ts); 0 } else posts.count { it.ts > ChatSeen.get(ctx, sk) }
            add(CEntry(sk, ch.s("cn"), 2, ch.s("img"), false, Route("chan", ch.id, ch.s("cn")), lp?.ts ?: ch.ts,
                lp?.let { it.s("t").ifEmpty { if (it.s("q").isNotEmpty()) "استفتاء: " + it.s("q") else if (it.s("img").isNotEmpty()) "صورة" else "منشور" } } ?: listOf(ch.s("on"), ch.s("sj")).filter { it.isNotEmpty() }.joinToString(" · "), un))
        }
        dms.forEach { d -> val l = lasts[d.first]; val m = l?.lastOrNull()
            add(CEntry(d.first, d.second, 3, "", d.first.contains("admin") && a.role != "admin", Route("room", d.first, d.second), m?.ts ?: 0L,
                m?.let { (if (it.uid == a.uid) "أنت: " else "") + ChatApi.preview(it) } ?: d.third, unreadOf(d.first, l), uid = m?.let { if (it.uid != a.uid) it.uid else "" } ?: "")) }
    }.filter { e -> (f == 0 || e.kind == f) && (q.isBlank() || e.title.contains(q.trim()) || e.prev.contains(q.trim())) }
        .sortedByDescending { it.ts }
    Box(Modifier.fillMaxSize()) {
        Scroll {
            BigHead("المحادثات", back = back, action = { CircleBtn(Ic.search, "بحث") { search = !search; if (!search) q = "" } })
            if (search) SearchBar(q, { q = it }, "ابحث بالمحادثات")
            SegTabs(listOf("الكل", "الكروبات", "القنوات", "الخاص"), f) { f = it }
            Column {
                entries.forEachIndexed { i, e ->
                    ChatListRow(e.title, e.prev, shortWhen(if (e.kind == 2 || lasts.containsKey(e.key)) e.ts else 0L), e.unread, avatar = {
                        if (e.kind == 3 && e.uid.isNotEmpty()) Box(Modifier.size(56.dp)) { UserAvatar(e.uid, e.title, 56.dp); KindAvatarBadge(Ic.lock) }
                        else KindAvatar(e.img, e.title, when (e.kind) { 1 -> Ic.users; 2 -> Ic.mega; else -> Ic.lock }, 56.dp, logo = e.logo)
                    }, divider = i < entries.lastIndex) { nav.go(e.route) }
                }
                if (entries.isEmpty()) Empty(if (q.isNotBlank()) "ما لكيت محادثة بهذا الاسم" else if (f == 3) "ما راسلت أحد بعد. اضغط «رسالة جديدة» وابدأ" else "لا توجد محادثات")
            }
            Spacer(Modifier.height(60.dp))
        }
        FabPill("رسالة جديدة", Ic.edit, Modifier.align(Alignment.BottomEnd).padding(start = 18.dp, end = 18.dp, bottom = if (back == null) 96.dp else 24.dp).navigationBarsPadding()) { nav.go(Route("dms")) }
    }
}

/** علامة النوع الصغيرة فوق صورة شخص */
@Composable
fun BoxScope.KindAvatarBadge(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val p = P
    Box(Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp).size(22.dp).clip(CircleShape).background(p.w1).padding(2.dp).clip(CircleShape).background(p.gl2), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = p.tx, modifier = Modifier.size(12.dp))
    }
}

@Composable
fun PrivateChatsPage(a: Account, nav: Nav, back: (() -> Unit)?) {
    val c = LocalContext.current; val p = P
    var people by remember { mutableStateOf<List<JSONObject>?>(null) }
    var adms by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            if (a.role == "admin") { adms = ChatApi.adminDms(c).map { it.removePrefix("g") }; people = accountsAll(c) ?: emptyList() }
            else people = try { dmPeople(c, a) } catch (_: Throwable) { emptyList() }
        }
    }
    val cands = remember(people, adms) { if (a.role == "admin") adms.map { k -> val t = adminDmTitle(k, people); Triple(k, t.first, t.second) } else dmCands(a, people) }
    /* آخر الرسائل لكل محادثة (حتى نعرف منو راسلته، والوقت وعدد الجديدة) */
    var talked by remember { mutableStateOf<Map<String, List<Msg>>?>(null) }
    LaunchedEffect(cands) {
        if (people == null) return@LaunchedEffect
        talked = withContext(Dispatchers.IO) { val one = loadLasts(c, cands.map { it.first }, 1); loadLasts(c, cands.filter { one.containsKey(it.first) }.map { it.first }, 15) }
    }
    var q by remember { mutableStateOf("") }
    fun hit(t: Triple<String, String, String>) = q.isBlank() || t.second.contains(q.trim()) || t.third.contains(q.trim())
    @Composable fun av(k: Triple<String, String, String>, i: Int, uid: String) {
        when {
            k.first.startsWith("dsup_") && a.role != "admin" -> Badge(Ic.help, Color.Unspecified, Color.Unspecified, 52.dp)
            k.first.contains("admin") && a.role != "admin" -> Badge(Ic.shield, Color.Unspecified, Color.Unspecified, 52.dp)
            uid.isNotEmpty() -> UserAvatar(uid, k.second, 52.dp)
            else -> Avatar("", k.second, 52.dp, logo = false)
        }
    }
    Scroll {
        BigHead("المحادثات الخاصة", if (a.role == "admin") "الأشخاص اللي راسلوا الإدارة أو الدعم" else "راسل مدرّسك أو الإدارة أو الدعم مباشرة", back)
        SearchBar(q, { q = it }, "ابحث عن شخص")
        val tk = talked
        val mine = cands.filter { tk?.containsKey(it.first) == true && hit(it) }.sortedByDescending { tk!![it.first]!!.last().ts }
        SecLabel("محادثاتك")
        if (people == null || tk == null) Empty("جاري تحميل محادثاتك...")
        else if (mine.isEmpty()) Empty(if (q.isNotBlank()) "ما لكيت أحد بهذا الاسم" else if (a.role == "admin") "لا توجد محادثات خاصة. تقدر تراسل أي شخص من «حسابات المستخدمين»" else "ما راسلت أحد بعد. اختر شخصاً من تحت وابدأ")
        else Glass(Modifier.fillMaxWidth(), pad = 8.dp) {
            mine.forEachIndexed { i, k -> val l = tk[k.first]!!; val m = l.last()
                ChatListRow(k.second, (if (m.uid == a.uid) "أنت: " else "") + ChatApi.preview(m), shortWhen(m.ts), ChatSeen.unread(c, k.first, l, a.uid),
                    avatar = { av(k, i, l.lastOrNull { it.uid != a.uid }?.uid ?: "") }, divider = i < mine.lastIndex) { nav.go(Route("room", k.first, k.second)) }
            }
        }
        if (a.role != "admin") {
            SecLabel("ابدأ محادثة جديدة")
            val rows = cands.filter { hit(it) }.mapIndexed { i, k -> Row3(k.second, when { k.first.startsWith("dsup_") -> Ic.help; i == 0 -> Ic.shield; else -> Ic.teacher }, i, k.third) { nav.go(Route("room", k.first, k.second)) } }.toMutableList()
            if (a.role == "student" && (q.isBlank() || "محادثة الأصدقاء".contains(q.trim()))) rows.add(minOf(2, rows.size), Row3("محادثة الأصدقاء", Ic.users, 4, "طلاب " + gradeName(a.grade)) { nav.go(Route("friends")) })
            ListCard(rows)
            if (people == null) Empty("جاري تحميل المدرّسين...")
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
    var replyTo by remember { mutableStateOf<Msg?>(null) }
    var pollForm by remember { mutableStateOf(false) }
    var recOn by remember { mutableStateOf(false) }; var recSecs by remember { mutableIntStateOf(0) }
    var rules by remember { mutableStateOf(Mod.NONE) }
    var upPct by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(room) { while (a.role != "admin") { withContext(Dispatchers.IO) { Mod.mine(c, room, a) }.let { rules = it }; delay(8000) } }
    var capImg by remember { mutableStateOf("") }; var cap by remember { mutableStateOf("") }; var capErr by remember { mutableStateOf("") }
    fun added(m: Msg?) { if (m == null) err = "ما انرسلت، حاول مرة ثانية" else { err = ""; msgs = (msgs ?: emptyList()).filter { it.id != m.id } + m } }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        /* الصورة ما تنرسل إلا وياها وصف */
        if (uri != null && rules.noImg) err = "ممنوع ترسل صور بهذا الكروب" else if (uri != null) scope.launch {
            val d = withContext(Dispatchers.IO) { ChatApi.imageData(c, uri) }
            if (d == null) err = "تعذّر فتح الصورة" else { capImg = d; cap = text.trim(); capErr = "" }
        }
    }
    fun sendMedia(uri: android.net.Uri, kind: String) {
        if (rules.noVid) { err = "ممنوع ترسل فيديو أو ملفات بهذا الكروب"; return }
        val rp = replyTo; val t = text.trim()
        scope.launch {
            upPct = 0f; err = ""
            val (md, e) = withContext(Dispatchers.IO) { ChatMedia.upload(c, uri, kind) { upPct = it; err = "جاري الرفع " + (it * 100).toInt() + "%" } }
            upPct = null
            if (md == null) { err = e; return@launch }
            replyTo = null; text = ""
            val sent = withContext(Dispatchers.IO) { ChatApi.send(c, room, a, t, md = md, rp = rp) }
            if (sent == null) err = "ما انرسلت، حاول مرة ثانية" else added(sent)
        }
    }
    val vidPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) sendMedia(uri, "vid") }
    val filePicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) sendMedia(uri, "file") }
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
    /* الرسالة المحذوفة تختفي نهائياً (بالكروب والخاص) */
    val shown = msgs?.filter { !it.deleted }?.distinctBy { it.id.toString() + "_" + it.ts }
    val count = shown?.size ?: 0
    var flash by remember { mutableLongStateOf(0L) }
    var attach by remember { mutableStateOf(false) }
    val atBottom by remember { derivedStateOf { val li = list.layoutInfo; val last = li.visibleItemsInfo.lastOrNull()?.index ?: 0; li.totalItemsCount == 0 || last >= li.totalItemsCount - 2 } }
    var seen by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(count) {
        if (count == 0) return@LaunchedEffect
        val mineLast = shown?.lastOrNull()?.uid == a.uid
        if (first || atBottom || mineLast) { list.scrollToItem(count - 1); seen = count; first = false }
    }
    LaunchedEffect(atBottom) { if (atBottom) seen = count }
    val unread = (count - seen).coerceAtLeast(0)
    val canPoll = a.role == "teacher" || a.role == "admin"
    LaunchedEffect(msgs) { msgs?.maxOfOrNull { it.ts }?.let { ChatSeen.mark(c, room, it) } }
    val chatSt = remember(room) { ChatStyle.load(c, room) }
    val dm = room.startsWith("d")
    /* البصمة: بالخاص للجميع، وبالكروبات للإدارة والمدرسين فقط */
    val canVoice = dm || a.role == "teacher" || a.role == "admin"
    val other = if (dm && !room.startsWith("dsup_")) room.removePrefix("d").split("~").firstOrNull { it != a.uid } ?: "" else ""
    var callAsk by remember { mutableStateOf(false) }
    fun openInfo() { if (!dm) AppState.open = "nav" to "ginfo:$room" else if (other.isNotEmpty() && other != "admin") AppState.open = "nav" to "user:$other\u0001$title" }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        /* ---- الرأس: صورة + اسم + عدد الأعضاء، والضغط يفتح معلومات الكروب ---- */
        Row(Modifier.fillMaxWidth().background(p.gl).padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle { back() }
            Spacer(Modifier.width(8.dp))
            Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).tap { openInfo() }.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (other.isNotEmpty() && other != "admin") UserAvatar(other, title, 48.dp) else Avatar(if (dm) "" else ChatApi.groupImg(room), title, 48.dp, logo = !dm || title == "إدارة المدرسة" || title == "الدعم" || other == "admin")
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(title, 18.sp, FontWeight.ExtraBold, lines = 1)
                    T(if (dm) (if (room.startsWith("dsup_")) "فريق الدعم · يرد بأقرب وقت" else "محادثة خاصة") else if (msgs == null) "جاري التحميل..." else "${GroupMeta.members(room).takeIf { it > 0 }?.let { cnt(it, "عضو", "أعضاء") } ?: cnt(msgs?.map { it.uid }?.distinct()?.size ?: 0, "مشارك", "مشاركين")} · اضغط لمعلومات الكروب",
                        12.5.sp, FontWeight.SemiBold, p.tx2, lines = 1)
                }
            }
            if (Call.canCall(room, a) && other.isNotEmpty()) { Spacer(Modifier.width(6.dp)); CircleBtn(Ic.phone, "اتصال صوتي", tinted = true) { Call.start(c, room, title, other) } }
            if (GCall.canStart(room, a)) { Spacer(Modifier.width(6.dp)); CircleBtn(Ic.video, "بدء درس مباشر", tinted = true) { GCall.start(c, a, room) } }
            if (!dm) { Spacer(Modifier.width(6.dp)); CircleBtn(Ic.info, "معلومات الكروب") { openInfo() } }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.sep))
        LiveBanner(a, room)
        Box(Modifier.weight(1f).fillMaxWidth().then(wallBrush(chatSt.wall)?.let { Modifier.background(it) } ?: if (chatSt.bg != 0L) Modifier.background(Color(chatSt.bg)) else Modifier)) {
          CompositionLocalProvider(LocalChatSt provides chatSt) {
            val m = shown
            if (m == null || m.isEmpty()) Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (m != null && err.isEmpty()) { if (other.isNotEmpty() && other != "admin") UserAvatar(other, title, 96.dp) else Avatar(if (dm) "" else ChatApi.groupImg(room), title, 96.dp, logo = !dm || other == "admin"); Spacer(Modifier.height(16.dp)) }
                    T(err.ifEmpty { if (m == null) "جاري التحميل..." else "لا توجد رسائل بعد" }, 19.sp, FontWeight.ExtraBold, align = androidx.compose.ui.text.style.TextAlign.Center)
                    if (m != null && err.isEmpty()) T("أرسل أول رسالة وابدأ المحادثة", 14.5.sp, FontWeight.SemiBold, p.tx2, align = androidx.compose.ui.text.style.TextAlign.Center)
                }
            } else LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 12.dp)) {
                itemsIndexed(m, key = { _, x -> x.id.toString() + x.ts }) { i, msg ->
                    val prev = m.getOrNull(i - 1); val next = m.getOrNull(i + 1)
                    val newDay = prev == null || dayKey(prev.ts) != dayKey(msg.ts)
                    val joinPrev = !newDay && prev != null && prev.uid == msg.uid && msg.ts - prev.ts < 5 * 60_000
                    val joinNext = next != null && next.uid == msg.uid && dayKey(next.ts) == dayKey(msg.ts) && next.ts - msg.ts < 5 * 60_000
                    Column {
                        if (newDay) DateChip(msg.ts)
                        Spacer(Modifier.height(if (joinPrev) 2.dp else 8.dp))
                        Bubble(msg, msg.uid == a.uid, votes[msg.id] ?: emptyMap(), a.uid, onVote = if (a.role == "student") { idx ->
                            val mine = votes[msg.id]?.get("u" + Net.okKey(a.uid))
                            val nv = if (mine == idx) null else idx
                            votes = votes + (msg.id to ((votes[msg.id] ?: emptyMap()) - ("u" + Net.okKey(a.uid)) + (if (nv != null) mapOf(("u" + Net.okKey(a.uid)) to nv) else emptyMap())))
                            scope.launch { if (!withContext(Dispatchers.IO) { ChatApi.vote(c, room, msg.id, a.uid, nv) }) err = "ما انحفظ التصويت" }
                        } else null, first = !joinPrev, last = !joinNext, group = !dm, flash = flash == msg.id,
                            onReply = if (!msg.deleted) ({ replyTo = msg }) else null,
                            onJump = { id -> val k = m.indexOfFirst { it.id == id }; if (k >= 0) scope.launch { list.animateScrollToItem(k); flash = id; delay(1400); if (flash == id) flash = 0L } }
                            , onUser = { u, n -> if (u.isNotEmpty()) AppState.open = "nav" to "user:$u\u0001$n" }
                        ) { if (!msg.deleted) delAsk = msg }
                    }
                }
            }
            /* زر النزول لآخر رسالة مع عدد الرسائل الجديدة */
            if (!atBottom && count > 0) Box(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Box(Modifier.size(46.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(p.gl2).tap { scope.launch { list.animateScrollToItem(count - 1) } }, contentAlignment = Alignment.Center) {
                    Icon(Ic.down2, "آخر رسالة", tint = p.tx, modifier = Modifier.size(24.dp))
                }
                if (unread > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-6).dp).clip(RoundedCornerShape(50)).background(p.accB).padding(horizontal = 7.dp, vertical = 1.dp)) { T(if (unread > 99) "99+" else "$unread", 11.sp, FontWeight.ExtraBold, Color.White) }
            }
          }
        }
        if (err.isNotEmpty() && msgs != null) T(err, 13.sp, FontWeight.Bold, p.acc, Modifier.padding(horizontal = 18.dp, vertical = 2.dp))
        delAsk?.let { d -> MsgMenu(a, room, d, { delAsk = null }, onReply = { replyTo = d; delAsk = null }) { upd -> msgs = msgs?.map { if (it.id == d.id) upd(it) else it } } }
        /* ---- شريط الرد ---- */
        replyTo?.let { r ->
            Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 6.dp).clip(RoundedCornerShape(16.dp)).background(p.gl2).padding(start = 0.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(4.dp).height(46.dp).background(p.acc))
                Spacer(Modifier.width(10.dp)); Icon(Ic.reply, null, tint = p.acc, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f).padding(vertical = 5.dp)) { T("رد على " + (if (r.uid == a.uid) "رسالتك" else r.name), 13.sp, FontWeight.ExtraBold, p.acc, lines = 1); T(ChatApi.preview(r), 13.sp, FontWeight.SemiBold, p.tx2, lines = 1) }
                Box(Modifier.size(34.dp).clip(CircleShape).tap { replyTo = null }, contentAlignment = Alignment.Center) { Icon(Ic.x, "إلغاء الرد", tint = p.tx2, modifier = Modifier.size(18.dp)) }
            }
        }
        if (rules.kicked) BanRow("تم إخراجك من هذا الكروب") else if (rules.muted) BanRow("أنت مكتوم " + Mod.until(rules)) else if (recOn) Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(p.gl2).tap { Recorder.stop(false); recOn = false }, contentAlignment = Alignment.Center) { Icon(Ic.trash, "إلغاء", tint = Color(0xFFC0392B), modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(Color(0x22C0392B)).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                T("● جاري التسجيل  ${recSecs / 60}:${"%02d".format(java.util.Locale.US, recSecs % 60)}", 15.sp, FontWeight.ExtraBold, Color(0xFFC0392B))
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(56.dp).clip(CircleShape).background(p.acc).tap {
                val r = Recorder.stop(true); recOn = false; val rp = replyTo
                if (r == null) err = "التسجيل قصير جداً" else scope.launch { err = "جاري إرسال الرسالة الصوتية..."; replyTo = null; added(withContext(Dispatchers.IO) { ChatApi.send(c, room, a, "", aud = r.first, ad = r.second, rp = rp) }) }
            }, contentAlignment = Alignment.Center) { Icon(Ic.send, "إرسال", tint = p.onAcc, modifier = Modifier.size(22.dp)) }
        } else Row(Modifier.fillMaxWidth().background(p.gl).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Bottom) {
            /* ---- شريط الكتابة: حقل دائري فيه زر المرفقات، وزر إرسال/مايك ---- */
            val sh = RoundedCornerShape(26.dp)
            Row(Modifier.weight(1f).heightIn(min = 56.dp).clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).padding(vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) T("اكتب رسالة...", 15.sp, FontWeight.SemiBold, p.tx3)
                    BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 6, cursorBrush = SolidColor(p.acc),
                        textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
                }
                Box(Modifier.size(44.dp).clip(CircleShape).tap { attach = true }, contentAlignment = Alignment.Center) { Icon(Ic.clip2, "مرفقات", tint = p.tx2, modifier = Modifier.size(22.dp)) }
                if (text.isEmpty() && !rules.noImg) Box(Modifier.size(44.dp).clip(CircleShape).tap { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }, contentAlignment = Alignment.Center) { Icon(Ic.image, "صورة", tint = p.tx2, modifier = Modifier.size(22.dp)) }
            }
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(56.dp).clip(CircleShape).background(p.acc).tap {
                val t = text.trim()
                if (t.isEmpty()) {
                    if (!canVoice) return@tap
                    if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) { recOn = Recorder.start(c); if (!recOn) err = "تعذّر تشغيل المايكروفون" }
                    else micPerm.launch(android.Manifest.permission.RECORD_AUDIO)
                    return@tap
                }
                text = ""; val rp = replyTo; replyTo = null
                scope.launch {
                    val sent = withContext(Dispatchers.IO) { ChatApi.send(c, room, a, t, rp = rp) }
                    if (sent == null) { text = t; replyTo = rp; err = "ما انرسلت الرسالة، حاول مرة ثانية" } else added(sent)
                }
            }, contentAlignment = Alignment.Center) { Icon(if (text.isBlank() && canVoice) Ic.mic else Ic.send, if (text.isBlank() && canVoice) "تسجيل صوت" else "إرسال", tint = if (text.isBlank() && !canVoice) p.onAcc.copy(alpha = .6f) else p.onAcc, modifier = Modifier.size(24.dp)) }
        }
    }
    if (capImg.isNotEmpty()) FormSheet("إرسال صورة", { capImg = "" }) {
        NetImage(capImg, Modifier.fillMaxWidth().heightIn(max = 360.dp).clip(RoundedCornerShape(18.dp)), crop = false, desc = "الصورة")
        Area(cap, { cap = it; capErr = "" }, "اكتب وصف للصورة (مطلوب)")
        if (capErr.isNotEmpty()) Msg(capErr)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { PrimaryBtn("إرسال") {
                val t = cap.trim(); if (t.isEmpty()) { capErr = "اكتب وصف للصورة أولاً حتى تنرسل"; return@PrimaryBtn }
                val img = capImg; val rp = replyTo; capImg = ""; cap = ""; replyTo = null; text = ""; err = "جاري إرسال الصورة..."
                scope.launch { added(withContext(Dispatchers.IO) { ChatApi.send(c, room, a, t, img, rp = rp) }) }
            } }
            Box(Modifier.weight(1f)) { ChipFill("إلغاء", false) { capImg = "" } }
        }
    }
    if (attach) FormSheet("إرسال", { attach = false }) {
        ListCard(buildList {
            if (!rules.noImg) add(Row3("صورة من المعرض", Ic.image, 1, "صورة تنرسل للمحادثة") { attach = false; picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) })
            if (!rules.noVid) add(Row3("فيديو", Ic.video, 4, "فيديو من المعرض (حتى 60 ميغا)") { attach = false; vidPicker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.VideoOnly)) })
            if (!rules.noVid) add(Row3("ملف", Ic.file, 5, "PDF أو أي ملف (حتى 60 ميغا)") { attach = false; filePicker.launch(arrayOf("*/*")) })
            if (canVoice) add(Row3("رسالة صوتية", Ic.mic, 2, "سجّل وأرسل") { attach = false
                if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) { recOn = Recorder.start(c); if (!recOn) err = "تعذّر تشغيل المايكروفون" } else micPerm.launch(android.Manifest.permission.RECORD_AUDIO) })
            if (canPoll) add(Row3("سؤال للطلبة", Ic.poll, 3, "استطلاع بخيارات والطلبة يصوّتون") { attach = false; pollForm = true })
        })
    }
    if (rules.kicked) androidx.compose.ui.window.Dialog({ back() }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) { Box(Modifier.fillMaxSize().background(p.w1).padding(24.dp), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { T("تم إخراجك من هذا الكروب", 20.sp, FontWeight.ExtraBold, align = TextAlign.Center); Spacer(Modifier.height(16.dp)); PrimaryBtn("رجوع") { back() } } } }
    if (pollForm) PollForm({ pollForm = false }) { q, o -> pollForm = false; scope.launch { added(withContext(Dispatchers.IO) { ChatApi.send(c, room, a, "", q = q, opts = o) }) } }
}

@Composable
private fun BanRow(msg: String) {
    val p = P
    Box(Modifier.fillMaxWidth().padding(10.dp).clip(RoundedCornerShape(26.dp)).background(Color(0x22C0392B)).padding(horizontal = 18.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
        T(msg, 15.sp, FontWeight.ExtraBold, Color(0xFFC0392B), align = TextAlign.Center)
    }
}

@Composable
fun PollForm(dismiss: () -> Unit, send: (String, List<String>) -> Unit) {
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


private val NAME_COLORS = listOf(0xFFE0533D, 0xFF2E86DE, 0xFF16A085, 0xFF8E44AD, 0xFFD35400, 0xFF1E8449, 0xFFC0397A, 0xFF2C7DA0)
fun nameColor(uid: String) = Color(NAME_COLORS[(uid.hashCode() and 0x7fffffff) % NAME_COLORS.size])
fun dayKey(ts: Long): Long { val c = java.util.Calendar.getInstance().apply { timeInMillis = ts }; return c.get(java.util.Calendar.YEAR) * 1000L + c.get(java.util.Calendar.DAY_OF_YEAR) }

/** فاصل التاريخ بين الرسائل: اليوم / أمس / التاريخ */
@Composable
fun DateChip(ts: Long) {
    val p = P; val now = System.currentTimeMillis()
    val l = when (dayKey(ts)) { dayKey(now) -> "اليوم"; dayKey(now - 86_400_000L) -> "أمس"; else -> fmtDayMonth(ts) }
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 4.dp)) { T(l, 13.sp, FontWeight.ExtraBold, p.tx2) }
    }
}

/** فقاعة الرسالة: تجميع الرسائل المتتالية، ذيل للفقاعة الأخيرة، الاسم بلون لكل شخص، الرد، الروابط، والسحب للرد */
@Composable
fun Bubble(m: Msg, me: Boolean, votes: Map<String, Int> = emptyMap(), uid: String = "", onVote: ((Int) -> Unit)? = null,
           first: Boolean = true, last: Boolean = true, group: Boolean = true, flash: Boolean = false,
           onReply: (() -> Unit)? = null, onJump: (Long) -> Unit = {}, onUser: (String, String) -> Unit = { _, _ -> }, onLong: () -> Unit = {}) {
    val p = P; val st = LocalChatSt.current
    if (m.call.isNotEmpty()) { CallLog(m, me); return }
    val big = 22.dp; val small = 8.dp; val tail = 6.dp
    /* RTL: start = يمين. رسائلي على اليمين وذيلها تحت يمين */
    val sh = if (me) RoundedCornerShape(topStart = if (first) big else small, topEnd = big, bottomEnd = big, bottomStart = if (last) tail else small)
             else RoundedCornerShape(topStart = big, topEnd = if (first) big else small, bottomEnd = if (last) tail else small, bottomStart = big)
    val bubC = if (me && st.bub != 0L) Color(st.bub) else null
    val lightBub = bubC != null && (bubC.red * .3f + bubC.green * .59f + bubC.blue * .11f) > .6f
    val onMe = me && !lightBub
    val fg = if (st.tx != 0L) Color(st.tx) else if (me) (if (lightBub) Color(0xFF16213A) else p.onAcc) else p.tx
    val sub = if (onMe) p.onAcc.copy(alpha = .72f) else p.tx3
    val otherBg = p.gl2
    var dx by remember(m.id) { mutableFloatStateOf(0f) }
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val lim = with(dens) { 72.dp.toPx() }
    Box(Modifier.fillMaxWidth().background(if (flash) p.acc.copy(alpha = .16f) else Color.Transparent)
        .then(if (onReply != null) Modifier.pointerInput(m.id) {
            detectHorizontalDragGestures(onDragEnd = { if (kotlin.math.abs(dx) >= lim * .8f) onReply(); dx = 0f }, onDragCancel = { dx = 0f }) { ch: androidx.compose.ui.input.pointer.PointerInputChange, d: Float -> ch.consume(); dx = (dx + d).coerceIn(-lim, lim) }
        } else Modifier)) {
        if (dx != 0f) Box(Modifier.align(if (dx < 0) Alignment.CenterStart else Alignment.CenterEnd).padding(horizontal = 14.dp).size(32.dp).clip(CircleShape).background(p.gl2).graphicsLayer(alpha = (kotlin.math.abs(dx) / lim).coerceIn(0f, 1f)), contentAlignment = Alignment.Center) {
            Icon(Ic.reply, null, tint = p.acc, modifier = Modifier.size(18.dp))
        }
    Row(Modifier.fillMaxWidth().graphicsLayer(translationX = dx), horizontalArrangement = if (me) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.Bottom) {
        Column(Modifier.widthIn(min = 64.dp, max = 300.dp).clip(sh).pointerInput(m.id) { detectTapGestures(onLongPress = { onLong() }) }
            .then(if (bubC != null) Modifier.background(bubC) else if (me) Modifier.background(p.acc) else Modifier.background(otherBg).border(1.dp, p.glb, sh)).padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp)) {
            if (!me && group && first) Row(Modifier.tap { onUser(m.uid, m.name) }, verticalAlignment = Alignment.CenterVertically) {
                T(m.name, 14.5.sp, FontWeight.ExtraBold, nameColor(m.uid), lines = 1, modifier = Modifier.weight(1f, fill = false))
                if (m.role == "admin" || (m.role == "teacher" && isVer(m.name))) { Spacer(Modifier.width(4.dp)); VBadge(14.dp) }
                if (m.role == "teacher" || m.role == "admin") { Spacer(Modifier.width(6.dp)); Box(Modifier.clip(RoundedCornerShape(50)).background(nameColor(m.uid).copy(alpha = .14f)).padding(horizontal = 7.dp)) { T(if (m.role == "admin") "الإدارة" else "مدرّس", 10.5.sp, FontWeight.ExtraBold, nameColor(m.uid)) } }
            }
            if (m.rpId != 0L && !m.deleted) {
                Row(Modifier.padding(top = 3.dp, bottom = 4.dp).clip(RoundedCornerShape(10.dp)).background(if (onMe) p.onAcc.copy(alpha = .14f) else p.acc.copy(alpha = .09f)).tap { onJump(m.rpId) }.height(IntrinsicSize.Min)) {
                    Box(Modifier.width(3.dp).fillMaxHeight().background(if (onMe) p.onAcc else p.acc))
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
                        T(m.rpN, 13.5.sp, FontWeight.ExtraBold, if (onMe) p.onAcc else p.acc, lines = 1)
                        T(m.rpT, 13.5.sp, FontWeight.SemiBold, if (onMe) p.onAcc.copy(alpha = .85f) else p.tx2, lines = 1)
                    }
                }
            }
            if (m.deleted) T("تم حذف هذه الرسالة", 15.5.sp, FontWeight.SemiBold, sub)
            else if (m.img.isNotEmpty()) { Spacer(Modifier.height(2.dp)); NetImage(m.img, Modifier.widthIn(max = 268.dp).heightIn(max = 320.dp).clip(RoundedCornerShape(14.dp)).tap { Viewer.img = m.img }, crop = false, desc = "صورة"); Spacer(Modifier.height(4.dp)) }
            if (!m.deleted && m.md.isNotEmpty()) { Spacer(Modifier.height(2.dp)); Box(Modifier.widthIn(max = 268.dp).clip(RoundedCornerShape(14.dp))) { PostMedia(JSONObject().put("md", JSONObject(m.md))) }; Spacer(Modifier.height(4.dp)) }
            if (!m.deleted && m.hasAud && m.aud.isNotEmpty()) { VoiceChip(m.id.toString(), m.aud, me, m.ad); Spacer(Modifier.height(4.dp)) }
            if (!m.deleted && m.poll) {
                val tot = votes.values.count { it in m.opts.indices }; val mine = votes["u" + Net.okKey(uid)]
                T(m.q.ifEmpty { "سؤال" }, 15.5.sp, FontWeight.ExtraBold, fg)
                T("سؤال · " + cnt(tot, "صوت", "أصوات") + (if (onVote != null) " · اضغط على خيار للتصويت" else ""), 12.sp, FontWeight.SemiBold, sub)
                m.opts.forEachIndexed { i, t ->
                    val n = votes.values.count { it == i }; val pc = if (tot > 0) n * 100 / tot else 0
                    Box(Modifier.padding(top = 8.dp).widthIn(min = 230.dp).clip(RoundedCornerShape(50)).background(if (onMe) p.onAcc.copy(alpha = .12f) else p.field).then(if (onVote != null) Modifier.tap { onVote(i) } else Modifier)) {
                        Box(Modifier.matchParentSize()) { if (pc > 0) Box(Modifier.fillMaxHeight().fillMaxWidth(pc / 100f).background(if (onMe) p.onAcc.copy(alpha = .2f) else p.acc.copy(alpha = .18f))) }
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            T((if (mine == i) "✓ " else "") + t, 15.5.sp, FontWeight.Bold, fg, Modifier.weight(1f)); T("$n ($pc%)", 12.5.sp, FontWeight.Bold, sub)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            if (m.pfU.isNotEmpty()) {
                /* بطاقة حساب مُشارك: تنضغط وتفتح ملف الشخص */
                Row(Modifier.padding(top = 4.dp, bottom = 2.dp).widthIn(min = 210.dp).clip(RoundedCornerShape(14.dp)).background(if (onMe) p.onAcc.copy(alpha = .14f) else p.acc.copy(alpha = .08f)).tap { onUser(m.pfU, m.pfN) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(m.pfU, m.pfN, 44.dp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f, fill = false)) {
                        T(m.pfN, 15.sp, FontWeight.ExtraBold, fg, lines = 1)
                        T("حساب" + (if (m.pfG.isNotEmpty()) " · " + gradeName(m.pfG) else "") + " · عرض الملف", 12.sp, FontWeight.SemiBold, sub, lines = 1)
                    }
                }
            }
            val meta: @Composable () -> Unit = {
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (m.edited && !m.deleted) T("معدّلة ", 11.5.sp, FontWeight.SemiBold, sub, lh = 13.sp)
                    T(fmtTime(m.ts), 11.5.sp, FontWeight.Bold, sub, lh = 13.sp)
                    if (me && !m.deleted) { Spacer(Modifier.width(3.dp)); T("✓✓", 11.5.sp, FontWeight.ExtraBold, sub, lh = 13.sp) }
                }
            }
            if (!m.deleted && m.text.isNotEmpty() && m.pfU.isEmpty()) TextWithMeta({ cb -> LinkText(m.text, (st.fs + 1).sp, if (st.bold) FontWeight.ExtraBold else FontWeight.Normal, fg, big = true,
                link = if (onMe) p.onAcc else p.acc, onLong = onLong, lh = 1.4f, onLayout = cb) }, meta)
            else Box(Modifier.align(Alignment.End)) { meta() }
        }
        if (!me && group) { Spacer(Modifier.width(6.dp)); if (last) Box(Modifier.clip(CircleShape).tap { onUser(m.uid, m.name) }) { UserAvatar(m.uid, m.name, 34.dp, admin = m.role == "admin") } else Spacer(Modifier.width(34.dp)) }
    }
    }
}

/** سجل مكالمة داخل المحادثة */
@Composable
fun CallLog(m: Msg, me: Boolean) {
    val p = P; val dc = m.call == "cd"; val ok = !dc && m.ad > 0
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.clip(RoundedCornerShape(50)).background(if (p.dark) Color(0xCC2A2420) else Color(0xEEFFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.phone, null, tint = if (ok) Color(0xFF16A36A) else Color(0xFFE5484D), modifier = Modifier.size(16.dp)); Spacer(Modifier.width(8.dp))
            T((if (dc) (if (me) "رفضتَ المكالمة" else "رُفضت المكالمة") else if (ok) "مكالمة صوتية · %d:%02d".format(java.util.Locale.US, m.ad / 60, m.ad % 60) else "مكالمة فائتة") + " · " + fmtTime(m.ts), 12.5.sp, FontWeight.Bold, p.tx2)
        }
    }
}

fun roleTag(r: String) = when (r) { "teacher" -> " · مدرّس"; "admin" -> " · الإدارة"; "parent" -> " · ولي أمر"; else -> "" }

/** خيارات الرسالة (ضغطة مطوّلة) مثل النسخة القديمة: نسخ، تعديل الرسالة، تعديل الصورة، حذف، إبلاغ */
@Composable
fun MsgMenu(a: Account, room: String, m: Msg, dismiss: () -> Unit, onReply: (() -> Unit)? = null, update: ((Msg) -> Msg) -> Unit) {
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
                if (onReply != null) add(Row3("رد", Ic.reply, 4) { onReply() })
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
                    if (r.s("st") == "new") T("تمت المراجعة ✓", 13.sp, FontWeight.ExtraBold, p.acc, Modifier.tap { scope.launch { if (withContext(Dispatchers.IO) { Store.setRec(c, r.id, "st", "\"done\"") }) { r.o.put("st", "done"); tick++ } } }.padding(6.dp))
                    if (a.role == "admin") DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
    }
}
