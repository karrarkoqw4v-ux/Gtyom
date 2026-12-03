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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** رسالة محادثة: نفس بنية الويب chat/g<الغرفة>/m<id> */
data class Msg(val id: Long, val uid: String, val name: String, val role: String, val ts: Long, val text: String, val img: String, val hasAud: Boolean, val aud: String = "", val ad: Int = 0, val poll: Boolean = false)

object ChatApi {
    fun load(c: Context, room: String, limit: Int = 80): List<Msg>? {
        val t = Net.get(c, "chat/g" + Net.okKey(room), "?orderBy=%22%24key%22&limitToLast=$limit") ?: return null
        val o = Net.obj(t) ?: return emptyList()
        return o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.filter { !it.has("c") && it.optLong("ts") > 0 && !it.optBoolean("del") }.map {
            Msg(it.optLong("id"), it.opt("u")?.toString() ?: "", it.optString("n"), it.optString("r"), it.optLong("ts"), it.optString("t", ""),
                it.optString("img", ""), it.has("aud"), it.optString("aud", ""), it.optInt("ad", 0), it.has("o"))
        }.sortedBy { it.ts }.toList()
    }
    fun send(c: Context, room: String, a: Account, text: String, img: String = ""): Msg? {
        val ts = System.currentTimeMillis()
        val j = JSONObject().put("id", ts).put("u", a.uid).put("n", a.name).put("r", a.role).put("ts", ts).put("t", text)
        if (img.isNotEmpty()) j.put("img", img)
        return if (Net.put(c, "chat/g" + Net.okKey(room) + "/m$ts", j.toString())) Msg(ts, a.uid, a.name, a.role, ts, text, img, false) else null
    }
    fun delete(c: Context, room: String, id: Long): Boolean = Net.put(c, "chat/g" + Net.okKey(room) + "/m$id", "null")

    /** صورة من المعرض: تصغير وضغط ثم data:URL (نفس شكل الويب عند عدم توفر رافع الصور) */
    fun imageData(c: Context, uri: android.net.Uri): String? = try {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        var sm = 1; while (maxOf(o.outWidth, o.outHeight) / sm > 2000) sm *= 2
        val b0 = c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sm }) }!!
        val k = 1024f / maxOf(b0.width, b0.height); val b = if (k < 1) android.graphics.Bitmap.createScaledBitmap(b0, (b0.width * k).toInt(), (b0.height * k).toInt(), true) else b0
        val out = java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 72, out)
        "data:image/jpeg;base64," + android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
    } catch (_: Throwable) { null }
    /** اسم الكروب من بيانات المدرسة إن وجد */
    fun roomName(g: String): String = when (g) { "p" -> "كروب ولي الأمر"; "all" -> "كروب الطلاب العام"; else -> "كروب " + gradeName(g) }
}

class RoomItem(val key: String, val title: String, val sub: String, val tint: Int)

@Composable
fun ChatsPage(a: Account, nav: Nav, back: (() -> Unit)?) {
    val rooms = buildList {
        when (a.role) {
            "parent" -> add(RoomItem("p", "كروب ولي الأمر", "أولياء أمور الطلاب والإدارة", 2))
            else -> if (a.grade.isNotEmpty()) add(RoomItem(a.grade, ChatApi.roomName(a.grade), if (a.role == "teacher") "كروب طلابك" else "زملاؤك ومدرّسو الصف", 0))
        }
    }
    val c = LocalContext.current
    var teachers by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    if (a.role == "teacher") LaunchedEffect(Unit) {
        teachers = withContext(Dispatchers.IO) {
            val t = Net.get(c, "accounts", "?orderBy=%22role%22&equalTo=%22teacher%22") ?: Net.get(c, "accounts")
            val o = Net.obj(t) ?: JSONObject()
            o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.filter { it.optString("role") == "teacher" && !it.optBoolean("kicked") && (it.opt("createdAt")?.toString() ?: "") != a.uid }.toList()
        }
    }
    Scroll {
        PageHead("المحادثات", "", back)
        ListCard(rooms.map { r -> Row3(r.title, Ic.users, r.tint, r.sub) { nav.go(Route("room", r.key, r.title)) } })
        val chs = channelsFor(a)
        if (chs.isNotEmpty()) {
            T("القنوات", 19.sp, FontWeight.ExtraBold)
            ListCard(chs.mapIndexed { i, ch -> Row3(ch.s("cn"), Ic.channel, i + 1, listOf(ch.s("on"), ch.s("sj")).filter { it.isNotEmpty() }.joinToString(" · ")) { nav.go(Route("chan", ch.id, ch.s("cn"))) } })
        }
        if (a.role == "teacher") {
            T("محادثة المدرّسين", 19.sp, FontWeight.ExtraBold)
            if (teachers.isEmpty()) Empty("جاري التحميل...")
            else ListCard(teachers.mapIndexed { i, t ->
                val other = t.opt("createdAt")?.toString() ?: t.optString("name")
                val k = "d" + listOf(a.uid, other).sorted().joinToString("~")
                Row3(t.optString("name"), Ic.teacher, i + 3, t.optString("subject")) { nav.go(Route("room", k, t.optString("name"))) }
            })
        }
    }
}

@Composable
fun ChatRoom(a: Account, room: String, title: String, back: () -> Unit) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var msgs by remember { mutableStateOf<List<Msg>?>(null) }
    var text by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    var delAsk by remember { mutableStateOf<Msg?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            err = "جاري إرسال الصورة..."
            val sent = withContext(Dispatchers.IO) { ChatApi.imageData(c, uri)?.let { ChatApi.send(c, room, a, "", it) } }
            if (sent == null) err = "ما انرسلت الصورة، حاول مرة ثانية" else { err = ""; msgs = (msgs ?: emptyList()) + sent; list.scrollToItem((msgs?.size ?: 1) - 1) }
        }
    }
    LaunchedEffect(room) {
        while (true) {
            val m = withContext(Dispatchers.IO) { ChatApi.load(c, room) }
            if (m != null) { val grew = (msgs?.size ?: -1) != m.size; msgs = m; err = ""; if (grew && m.isNotEmpty()) list.scrollToItem(m.lastIndex) }
            else if (msgs == null) err = "تعذّر تحميل الرسائل، تأكد من الإنترنت"
            delay(3000)
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle(back); Spacer(Modifier.width(10.dp))
            Glass(Modifier.weight(1f), radius = 24.dp, pad = 10.dp) {
                T(title, 16.5.sp, FontWeight.ExtraBold, lines = 1)
                T(msgs?.let { "${it.size} رسالة" } ?: "جاري التحميل...", 12.5.sp, FontWeight.SemiBold, p.tx2)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val m = msgs
            if (m == null || m.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    T(err.ifEmpty { if (m == null) "جاري التحميل..." else "لا توجد رسائل بعد، ابدأ المحادثة" }, 14.sp, FontWeight.SemiBold, p.tx2)
                }
            } else LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(m, key = { it.id.toString() + it.ts }) { Bubble(it, it.uid == a.uid) { if (it.uid == a.uid) delAsk = it } }
            }
        }
        if (err.isNotEmpty() && msgs != null) T(err, 13.sp, FontWeight.Bold, p.acc, Modifier.padding(horizontal = 18.dp))
        delAsk?.let { d ->
            Glass(Modifier.fillMaxWidth().padding(horizontal = 12.dp), pad = 12.dp) {
                T("حذف هذه الرسالة عند الجميع؟", 15.sp, FontWeight.ExtraBold); Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { PrimaryBtn("حذف") { delAsk = null; scope.launch { if (withContext(Dispatchers.IO) { ChatApi.delete(c, room, d.id) }) msgs = msgs?.filter { it.id != d.id } else err = "تعذّر الحذف" } } }
                    Box(Modifier.weight(1f)) { ChipFill("إلغاء", false) { delAsk = null } }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(p.gl2).border(1.dp, p.glb, CircleShape).clickable {
                picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, contentAlignment = Alignment.Center) { Icon(Ic.image, "صورة", tint = p.tx, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(8.dp))
            val sh = RoundedCornerShape(26.dp)
            Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) T("اكتب رسالة...", 15.sp, FontWeight.SemiBold, p.tx3)
                BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 5, cursorBrush = SolidColor(p.acc),
                    textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(52.dp).clip(CircleShape).background(p.accB).clickable {
                val t = text.trim(); if (t.isEmpty()) return@clickable
                text = ""
                scope.launch {
                    val sent = withContext(Dispatchers.IO) { ChatApi.send(c, room, a, t) }
                    if (sent == null) { text = t; err = "ما انرسلت الرسالة، حاول مرة ثانية" }
                    else { msgs = (msgs ?: emptyList()) + sent; list.scrollToItem((msgs?.size ?: 1) - 1) }
                }
            }, contentAlignment = Alignment.Center) { Icon(Ic.send, "إرسال", tint = Color.White, modifier = Modifier.size(22.dp)) }
        }
    }
}

private val TF = SimpleDateFormat("h:mm a", Locale("ar"))

@Composable
fun Bubble(m: Msg, me: Boolean, onLong: () -> Unit = {}) {
    val p = P
    val sh = if (me) RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp) else RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (me) Arrangement.Start else Arrangement.End) {
        Column(Modifier.widthIn(max = 300.dp).pointerInput(m.id) { detectTapGestures(onLongPress = { onLong() }) }.clip(sh).then(if (me) Modifier.background(p.accB) else Modifier.background(p.gl2).border(1.dp, p.glb, sh)).padding(horizontal = 14.dp, vertical = 8.dp)) {
            if (!me) T(m.name + roleTag(m.role), 13.sp, FontWeight.ExtraBold, p.acc, lines = 1)
            if (m.img.isNotEmpty()) { NetImage(m.img, Modifier.widthIn(max = 260.dp).heightIn(max = 260.dp).clip(RoundedCornerShape(16.dp)), crop = false); Spacer(Modifier.height(4.dp)) }
            if (m.hasAud && m.aud.isNotEmpty()) { VoiceChip(m.id.toString(), m.aud, me, m.ad); Spacer(Modifier.height(4.dp)) }
            if (m.poll) T("📊 استطلاع", 13.sp, FontWeight.Bold, if (me) Color.White else p.acc)
            if (m.text.isNotEmpty()) T(m.text, 15.5.sp, FontWeight.SemiBold, if (me) Color.White else p.tx)
            T(TF.format(Date(m.ts)), 11.sp, FontWeight.SemiBold, if (me) Color(0xCCFFFFFF) else p.tx3)
        }
    }
}

fun roleTag(r: String) = when (r) { "teacher" -> " · مدرّس"; "admin" -> " · الإدارة"; "parent" -> " · ولي أمر"; else -> "" }
