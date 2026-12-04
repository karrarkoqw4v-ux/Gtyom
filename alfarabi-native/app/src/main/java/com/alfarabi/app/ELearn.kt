package com.alfarabi.app

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/* ===================== الدراسة الإلكترونية: كروب لكل صف (e1..e5) ===================== */
fun isELearn(g: String) = g.length == 2 && g[0] == 'e' && g[1] in '1'..'5'
fun eGrade(g: String) = g.removePrefix("e")

@Composable
fun ELearnPage(a: Account, nav: Nav, back: () -> Unit) {
    val p = P
    val grades = when (a.role) { "student" -> listOfNotNull(a.grade.takeIf { it.isNotEmpty() }); else -> a.stageGrades }
    Scroll {
        PageHead("الدراسة الإلكترونية", "حصص ومحادثات الدراسة عن بعد", back)
        Glass(Modifier.fillMaxWidth(), pad = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(Ic.cap, Tints[2 % Tints.size].first, Tints[2 % Tints.size].second, 48.dp); Spacer(Modifier.width(12.dp))
                Column { T("مرحباً بك في الدراسة الإلكترونية", 17.sp, FontWeight.ExtraBold); T("شارك الأسئلة والملفات وتابع شرح المدرّسين", 13.sp, FontWeight.SemiBold, p.tx2) }
            }
        }
        if (grades.isEmpty()) Empty("ما انحدد صفك بعد")
        ListCard(grades.mapIndexed { i, g -> val room = "e$g"
            Row3(ChatApi.roomName(room), Ic.cap, i + 2, if (a.role == "student") "كروب صفك" else "كروب " + gradeName(g), img = ChatApi.groupImg(room)) { nav.go(Route("room", room, ChatApi.roomName(room))) } })
    }
}

/** رسالة الترحيب: تطلع أول ما يدخل الكروب وبعد ثواني تروح */
@Composable
fun ELearnWelcome() {
    var show by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(3500); show = false }
    if (show) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        Glass(Modifier.fillMaxWidth(), pad = 14.dp, onClick = { show = false }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(Ic.cap, Tints[2 % Tints.size].first, Tints[2 % Tints.size].second, 40.dp); Spacer(Modifier.width(10.dp))
                T("مرحباً بك في الدراسة الإلكترونية", 16.sp, FontWeight.ExtraBold)
            }
        }
    }
}

/* ===================== الإشراف: كتم، منع الصور/الفيديو، طرد (لكل الكروبات) ===================== */
object Mod {
    data class Rules(val muted: Boolean = false, val until: Long = 0, val noImg: Boolean = false, val noVid: Boolean = false, val kicked: Boolean = false) {
        val any get() = muted || noImg || noVid || kicked
    }
    val NONE = Rules()
    fun key(name: String) = Match.sid(Match.norm(name))
    fun parse(o: JSONObject?, now: Long = System.currentTimeMillis()): Rules {
        if (o == null) return NONE
        val u = o.optLong("m", 0L)
        val muted = u == -1L || u > now
        return Rules(muted, u, o.optInt("i") == 1, o.optInt("v") == 1, o.optInt("k") == 1)
    }
    fun mine(c: Context, room: String, a: Account): Rules =
        if (a.role == "admin") NONE else parse(Net.obj(Net.get(c, "mod/g" + Net.okKey(room) + "/" + key(a.name))))
    fun all(c: Context, room: String): Map<String, JSONObject> =
        Net.obj(Net.get(c, "mod/g" + Net.okKey(room)))?.let { o -> o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k)?.let { k to it } }.toMap() } ?: emptyMap()
    fun set(c: Context, room: String, key: String, o: JSONObject?): Boolean =
        Net.put(c, "mod/g" + Net.okKey(room) + "/" + key, o?.toString() ?: "null")
    fun until(r: Rules): String = if (r.until == -1L) "حتى يفكّها الإداري" else "حتى " + java.text.SimpleDateFormat("h:mm a", java.util.Locale("ar")).format(java.util.Date(r.until))
}

@Composable
fun MembersPage(g: String, title: String, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var mods by remember { mutableStateOf<Map<String, JSONObject>?>(null) }
    var pick by remember { mutableStateOf<String?>(null) }
    var seen by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(g) {
        withContext(Dispatchers.IO) {
            mods = Mod.all(c, g)
            seen = ChatApi.loadRaw(c, g, 200)?.let { ChatApi.parseAll(it) }?.filter { it.role != "admin" && it.name.isNotBlank() && it.call.isEmpty() }?.map { it.name }?.distinct() ?: emptyList()
        }
    }
    val grade = if (isELearn(g)) eGrade(g) else g
    val roster = (Store.school?.students?.filter { Match.gradeEq(it.grade, grade) }?.map { it.name } ?: emptyList()).let { r ->
        if (grade.matches(Regex("[1-5]"))) r else emptyList()
    }
    val people = (roster + seen).distinctBy { Match.norm(it) }.sorted()
    fun upd(name: String, f: (JSONObject) -> Unit) {
        val k = Mod.key(name); val cur = JSONObject((mods?.get(k) ?: JSONObject()).toString()).put("n", name); f(cur)
        val empty = cur.optLong("m") == 0L && cur.optInt("i") == 0 && cur.optInt("v") == 0 && cur.optInt("k") == 0
        mods = (mods ?: emptyMap()).toMutableMap().also { if (empty) it.remove(k) else it[k] = cur }
        scope.launch(Dispatchers.IO) { Mod.set(c, g, k, if (empty) null else cur) }
    }
    Scroll {
        PageHead("إدارة الأعضاء", title, back)
        if (mods == null) Empty("جاري التحميل…")
        else if (people.isEmpty()) Empty("ما بعد أعضاء حتى تدير صلاحياتهم")
        else ListCard(people.mapIndexed { i, n ->
            val r = Mod.parse(mods!![Mod.key(n)])
            val st = buildList { if (r.kicked) add("مطرود"); if (r.muted) add("مكتوم"); if (r.noImg) add("بدون صور"); if (r.noVid) add("بدون فيديو/ملفات") }.joinToString(" · ")
            Row3(n, Ic.user, i, st.ifEmpty { "بدون قيود" }) { pick = n }
        })
    }
    pick?.let { n ->
        val r = Mod.parse(mods?.get(Mod.key(n)))
        FormSheet(n, { pick = null }) {
            T("كتم الرسائل" + if (r.muted) " (" + Mod.until(r) + ")" else "", 14.sp, FontWeight.ExtraBold, p.tx2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("15 د" to 15L * 60_000, "ساعة" to 3_600_000L, "يوم" to 86_400_000L).forEach { (l, d) -> Box(Modifier.weight(1f)) { ChipFill(l, false) { upd(n) { it.put("m", System.currentTimeMillis() + d) } } } }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ChipFill("كتم مفتوح", r.muted && r.until == -1L) { upd(n) { it.put("m", -1L) } } }
                Box(Modifier.weight(1f)) { ChipFill("إلغاء الكتم", false) { upd(n) { it.put("m", 0L) } } }
            }
            Row(verticalAlignment = Alignment.CenterVertically) { T("منع إرسال الصور", 15.sp, FontWeight.Bold, modifier = Modifier.weight(1f)); Toggle(r.noImg) { on -> upd(n) { it.put("i", if (on) 1 else 0) } } }
            Row(verticalAlignment = Alignment.CenterVertically) { T("منع الفيديو والملفات", 15.sp, FontWeight.Bold, modifier = Modifier.weight(1f)); Toggle(r.noVid) { on -> upd(n) { it.put("v", if (on) 1 else 0) } } }
            Row(verticalAlignment = Alignment.CenterVertically) { T("طرد من الكروب", 15.sp, FontWeight.Bold, Color(0xFFC0392B), Modifier.weight(1f)); Toggle(r.kicked) { on -> upd(n) { it.put("k", if (on) 1 else 0) } } }
        }
    }
}

/* ===================== رفع فيديو/ملف للمحادثة (أجزاء base64 مثل الملازم) ===================== */
object ChatMedia {
    private const val CHUNK = 1024 * 1024
    const val MAX = 60L * 1024 * 1024

    private fun nameOf(c: Context, u: Uri): String = try {
        c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (_: Throwable) { null } ?: "ملف"

    private fun thumb(f: File): String { return try {
        val r = android.media.MediaMetadataRetriever(); r.setDataSource(f.absolutePath)
        val b = r.getFrameAtTime(0) ?: return ""; r.release()
        val w = 480; val s = android.graphics.Bitmap.createScaledBitmap(b, w, (b.height * w / b.width.toFloat()).toInt().coerceAtLeast(1), true)
        val out = java.io.ByteArrayOutputStream(); s.compress(android.graphics.Bitmap.CompressFormat.JPEG, 60, out)
        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (_: Throwable) { "" } }

    /** يرجّع (md, خطأ) */
    fun upload(c: Context, uri: Uri, kind: String, progress: (Float) -> Unit): Pair<JSONObject?, String> {
        val f = File(c.cacheDir, "chat_up.bin")
        try { c.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { i.copyTo(it) } } ?: return null to "تعذّرت قراءة الملف" } catch (_: Throwable) { return null to "تعذّرت قراءة الملف" }
        if (f.length() > MAX) { f.delete(); return null to "الحجم أكبر من 60 ميغا" }
        val id = "m" + System.currentTimeMillis(); val n = ((f.length() + CHUNK - 1) / CHUNK).toInt().coerceAtLeast(1)
        f.inputStream().use { ins ->
            val buf = ByteArray(CHUNK)
            for (i in 0 until n) {
                var got = 0; while (got < CHUNK) { val r = ins.read(buf, got, CHUNK - got); if (r < 0) break; got += r }
                val body = JSONObject.quote(Base64.encodeToString(buf, 0, got, Base64.NO_WRAP))
                var ok = false; for (t in 0..2) { if (Net.put(c, "handout_files/$id/c$i", body, 300000)) { ok = true; break } }
                if (!ok) { Net.put(c, "handout_files/$id", "null"); return null to "تعذّر الرفع، تأكد من الإنترنت" }
                progress((i + 1f) / n)
            }
        }
        val md = JSONObject().put("id", id).put("k", kind).put("n", nameOf(c, uri)).put("t", c.contentResolver.getType(uri) ?: "").put("s", f.length().toString()).put("c", n)
        if (kind == "vid") thumb(f).takeIf { it.isNotEmpty() }?.let { md.put("th", it) }
        f.delete(); return md to ""
    }
}
