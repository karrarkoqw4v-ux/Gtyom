package com.alfarabi.app

import android.content.Context
import android.media.MediaPlayer
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/* ===================== الأسئلة الوزارية ===================== */
data class MinItem(val key: String, val o: JSONObject) {
    val title get() = o.optString("t"); val subject get() = o.optString("s"); val by get() = o.optString("by")
    val grades get() = Net.list(o.opt("gr")).map { it.toString() }
    val pages get() = Net.objs(o.opt("pg"))
    val ts get() = o.optLong("ts")
}

object Ministry {
    fun list(c: Context): List<MinItem>? {
        val t = Net.get(c, "ministry") ?: return null
        val o = Net.obj(t) ?: return emptyList()
        return o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k)?.let { MinItem(k, it) } }.sortedByDescending { it.ts }.toList()
    }
    fun page(c: Context, key: String, i: Int): String? = Net.obj(Net.get(c, "ministry_img/$key/$i"))?.optString("d")
}

@Composable
fun MinistryPage(a: Account, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current
    var items by remember { mutableStateOf<List<MinItem>?>(null) }
    LaunchedEffect(Unit) { items = withContext(Dispatchers.IO) { Ministry.list(c) } ?: emptyList() }
    Scroll {
        PageHead("الأسئلة الوزارية", gradeName(a.grade), back)
        val l = items?.filter { a.role == "teacher" || it.grades.isEmpty() || it.grades.any { g -> Match.gradeEq(a.grade, g) || g == a.grade } }
        when {
            l == null -> Empty("جاري التحميل...")
            l.isEmpty() -> Empty("لا توجد أسئلة وزارية منشورة لصفك بعد")
            else -> ListCard(l.mapIndexed { i, m -> Row3(m.title.ifEmpty { "أسئلة وزارية" }, Ic.book, i, listOf(m.subject, m.by, "${m.pages.size} صفحة").filter { it.isNotEmpty() }.joinToString(" · ")) { nav.go(Route("min", m.key, m.title)) } })
        }
    }
}

@Composable
fun MinistryView(key: String, title: String, back: () -> Unit) {
    val c = LocalContext.current
    var pages by remember { mutableStateOf<List<String?>>(emptyList()) }; var n by remember { mutableIntStateOf(-1) }
    LaunchedEffect(key) {
        val it = withContext(Dispatchers.IO) { Ministry.list(c)?.firstOrNull { x -> x.key == key } }
        n = it?.pages?.size ?: 0
        val acc = ArrayList<String?>()
        for (i in 0 until n) { acc.add(withContext(Dispatchers.IO) { Ministry.page(c, key, i) }); pages = acc.toList() }
    }
    Scroll {
        PageHead(title.ifEmpty { "أسئلة وزارية" }, if (n > 0) "$n صفحة" else "", back)
        if (n == 0) Empty("لا توجد صفحات")
        pages.forEachIndexed { i, d ->
            Glass(Modifier.fillMaxWidth(), pad = 0.dp) {
                if (d.isNullOrEmpty()) T("تعذّر تحميل الصفحة ${i + 1}", 14.sp, FontWeight.SemiBold, P.tx2, Modifier.padding(16.dp))
                else NetImage(d, Modifier.fillMaxWidth().clickable { Viewer.img = d }, crop = false, desc = "صورة")
            }
        }
        if (n > 0 && pages.size < n) Empty("جاري تحميل الصفحات ${pages.size + 1} من $n...")
    }
}

/* ===================== التقييمات (k='ev') ===================== */
@Composable
fun EvalsSection(a: Account) {
    val l = Store.recs.filter { it.k == "ev" && Match.same(who(a), it.s("n")) }
    if (l.isEmpty()) return
    T("التقييمات", 19.sp, FontWeight.ExtraBold)
    l.forEach { r ->
        Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
            val l2 = lvOf(r.o.optInt("lv")); T(r.s("s").ifEmpty { "تقييم" } + " · " + (l2?.first ?: r.s("lv")), 16.sp, FontWeight.ExtraBold, l2?.second ?: P.tx)
            if (r.s("nt").isNotEmpty()) T(r.s("nt"), 14.sp, FontWeight.SemiBold, P.tx2)
            T(listOf(if (r.s("by").isNotEmpty()) "أ. " + r.s("by") else "", fmtDate(r.ts)).filter { it.isNotEmpty() }.joinToString(" · "), 12.sp, FontWeight.SemiBold, P.tx3)
        }
    }
}

/* ===================== تشغيل الرسائل الصوتية ===================== */
object Voice {
    private var mp: MediaPlayer? = null
    var playing by mutableStateOf("")
    fun toggle(c: Context, id: String, data: String) {
        val wasMe = playing == id
        stop(); if (wasMe) return
        try {
            val f: String = if (data.startsWith("data:")) {
                val ext = if (data.contains("mp4") || data.contains("m4a")) "m4a" else if (data.contains("ogg")) "ogg" else "webm"
                val file = File(c.cacheDir, "v_${id}.$ext")
                if (!file.exists()) file.writeBytes(Base64.decode(data.substringAfter(","), Base64.DEFAULT))
                file.absolutePath
            } else data
            mp = MediaPlayer().apply { setDataSource(f); setOnCompletionListener { stop() }; prepare(); start() }
            playing = id
        } catch (_: Throwable) { stop() }
    }
    fun stop() { try { mp?.release() } catch (_: Throwable) {}; mp = null; playing = "" }
}

@Composable
fun VoiceChip(id: String, data: String, me: Boolean, secs: Int) {
    val c = LocalContext.current; val on = Voice.playing == id
    Row(Modifier.clip(RoundedCornerShape(50)).background(if (me) Color(0x33FFFFFF) else P.field).clickable { Voice.toggle(c, id, data) }.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (me) Color.White else P.acc), contentAlignment = Alignment.Center) {
            T(if (on) "■" else "▶", 12.sp, FontWeight.ExtraBold, if (me) P.acc else Color.White)
        }
        Spacer(Modifier.width(8.dp))
        T(if (on) "جاري التشغيل..." else "رسالة صوتية" + (if (secs > 0) " · ${secs / 60}:${"%02d".format(java.util.Locale.US, secs % 60)}" else ""), 14.sp, FontWeight.Bold, if (me) Color.White else P.tx)
    }
}
