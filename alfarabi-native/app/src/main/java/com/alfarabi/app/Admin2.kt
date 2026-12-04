package com.alfarabi.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** منشورات صفحة المدرسة (k='p') للإدارة: نص + صور + تثبيت، مع حذف وتثبيت المنشورات القديمة */
@Composable
fun AdminPosts(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var t by remember { mutableStateOf("") }; var pin by remember { mutableStateOf(false) }
    val imgs = remember { mutableStateListOf<String>() }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var tick by remember { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris ->
        if (uris.isNotEmpty()) scope.launch { msg = "جاري تجهيز الصور..."; val l = withContext(Dispatchers.IO) { uris.mapNotNull { Media.imageData(c, it, 1280, 72) } }; imgs.addAll(l.take(6 - imgs.size)); msg = "" }
    }
    tick.let { }
    val posts = Store.recs.filter { it.k == "p" }.sortedByDescending { it.ts }
    Scroll {
        PageHead("منشورات المدرسة", "تظهر بصفحة المدرسة لكل المستخدمين", back)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF0AA6F5), androidx.compose.ui.graphics.Color(0xFF3F6FD6))))
            .clickable { Composer.start { tick++ } }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(androidx.compose.ui.graphics.Color(0x33FFFFFF)), contentAlignment = Alignment.Center) { T("＋", 26.sp, FontWeight.ExtraBold, androidx.compose.ui.graphics.Color.White) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { T("منشور جديد", 18.sp, FontWeight.ExtraBold, androidx.compose.ui.graphics.Color.White); T("صور، فيديو، أو منشور نصي ملوّن", 13.sp, FontWeight.SemiBold, androidx.compose.ui.graphics.Color(0xDDFFFFFF)) }
        }
        Msg(msg, msg.startsWith("تم"))
        T("المنشورات (${posts.size})", 18.sp, FontWeight.ExtraBold)
        if (posts.isEmpty()) Empty("لا توجد منشورات بعد")
        posts.take(40).forEach { r ->
            val pinned = r.s("pin") == "1" || r.s("pin") == "true"
            Glass(Modifier.fillMaxWidth(), pad = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T((if (pinned) "📌 " else "") + r.s("t").ifEmpty { "منشور صور" }, 15.sp, FontWeight.Bold, lines = 2)
                        T(ago(r.ts) + " · " + (r.o.optJSONObject("likes")?.length() ?: 0) + " إعجاب · " + (r.o.optJSONArray("media")?.length() ?: 0) + " وسائط", 12.5.sp, FontWeight.SemiBold, p.tx2)
                    }
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(p.field).clickable {
                        scope.launch { val ok = withContext(Dispatchers.IO) { Store.addRec(c, JSONObject(r.o.toString()).put("pin", if (pinned) 0 else 1)) }; msg = if (ok) "تم" else "ما انحفظ"; tick++ }
                    }.padding(horizontal = 10.dp, vertical = 6.dp)) { T(if (pinned) "إلغاء التثبيت" else "تثبيت", 12.5.sp, FontWeight.Bold, p.acc) }
                    DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                }
            }
        }
    }
}

/** الكروبات: تختار الكروب وتنتقل لصفحة تعديله (الصورة، الاسم، الوصف، الأرقام، الروابط) */
@Composable
fun AdminGroups(a: Account, nav: Nav, back: () -> Unit) {
    val keys = a.stageGrades + "p"
    Scroll {
        PageHead("الكروبات", "اختر الكروب حتى تعدّله", back)
        ListCard(keys.mapIndexed { i, g ->
            val d = GroupMeta.desc(g)
            Row3(ChatApi.roomName(g), Ic.users, i, d.ifBlank { if (g == "p") "أولياء الأمور" else gradeName(g) }.take(60), img = ChatApi.groupImg(g)) { nav.go(Route("gedit", g, ChatApi.roomName(g))) }
        })
    }
}

/** مستوى الطالب للإدارة (mylevel بالنسخة القديمة): تختار الطالب وتشوف يومه ودرجاته ودروسه وتقييماته */
@Composable
fun AdminLevel(a: Account, back: () -> Unit) {
    var g by remember { mutableStateOf(a.stageGrades.first()) }
    var st by remember { mutableStateOf("") }; var pick by remember { mutableStateOf(false) }
    if (st.isNotEmpty()) { KidPage(Account(JSONObject().put("role", "student").put("name", st).put("grade", g))) { st = "" }; return }
    Scroll {
        PageHead("مستوى الطلاب", "اختر الطالب حتى تشوف مستواه", back)
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradePick(g, a.stageGrades) { g = it }
                SelectField("اختر الطالب", false, Ic.user) { pick = true }
            }
        }
    }
    if (pick) PickSheet("طلاب " + gradeName(g), studentsOf(g), st, { pick = false }) { st = it; pick = false }
}

/** قنوات المواد للإدارة: توثيق، إيقاف مؤقت، فتح، حذف */
@Composable
fun AdminChannels(a: Account, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var tick by remember { mutableIntStateOf(0) }; var f by remember { mutableIntStateOf(0) }; var sure by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    tick.let { }
    val all = Store.recs.filter { it.k == "ch" }.sortedByDescending { it.ts }
    val list = when (f) { 1 -> all.filter { it.s("vf") == "1" || isSys(it) }; 2 -> all.filter { it.s("ps") == "1" }; else -> all }
    fun flip(ch: Rec, k: String) {
        val on = ch.s(k) != "1"
        scope.launch {
            if (withContext(Dispatchers.IO) { Store.setRec(c, ch.id, k, if (on) "\"1\"" else "null") }) { if (on) ch.o.put(k, "1") else ch.o.remove(k); msg = ""; tick++ } else msg = "ما انحفظ، تأكد من الإنترنت"
        }
    }
    Scroll {
        PageHead("قنوات المواد", "كل قنوات المدرسين بمكان واحد", back)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("الكل (${all.size})", "الموثّقة", "الموقوفة (${all.count { it.s("ps") == "1" }})").forEachIndexed { i, l -> Box(Modifier.weight(1f)) { ChipFill(l, f == i) { f = i } } }
        }
        if (msg.isNotEmpty()) Msg(msg)
        if (list.isEmpty()) T("ماكو قنوات هنا", 15.sp, FontWeight.SemiBold, p.tx2, Modifier.fillMaxWidth().padding(20.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
        list.forEach { ch ->
            Glass(Modifier.fillMaxWidth(), onClick = { nav.go(Route("chan", ch.id, ch.s("cn"))) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(ch.s("img"), ch.s("cn"), 50.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { T(ch.s("cn"), 16.sp, FontWeight.ExtraBold, lines = 1, modifier = Modifier.weight(1f, false)); if (ch.s("vf") == "1" || isSys(ch)) { Spacer(Modifier.width(5.dp)); VBadge(16.dp) } }
                        T(listOfNotNull(ch.s("on").ifEmpty { null }, ch.s("gr").ifEmpty { null }?.let { gradeName(it) }, cnt(ch.o.optJSONObject("m")?.length() ?: 0, "مشترك", "مشتركين")).joinToString(" · "), 13.sp, FontWeight.SemiBold, p.tx2, lines = 2)
                    }
                    if (ch.s("ps") == "1") T("موقوفة", 12.5.sp, FontWeight.ExtraBold, androidx.compose.ui.graphics.Color(0xFFD03A2E),
                        Modifier.clip(RoundedCornerShape(50)).background(androidx.compose.ui.graphics.Color(0x22D03A2E)).padding(horizontal = 10.dp, vertical = 3.dp))
                }
                if (!isSys(ch)) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    @Composable fun Act(t: String, col: androidx.compose.ui.graphics.Color, m: Modifier, on: () -> Unit) =
                        T(t, 13.5.sp, FontWeight.ExtraBold, col, m.clip(RoundedCornerShape(50)).background(p.gl2).clickable { on() }.padding(vertical = 8.dp), lines = 1, align = androidx.compose.ui.text.style.TextAlign.Center)
                    Act(if (ch.s("vf") == "1") "إلغاء التوثيق" else "توثيق ✔", p.tx, Modifier.weight(1f)) { flip(ch, "vf") }
                    Act(if (ch.s("ps") == "1") "تشغيل" else "إيقاف مؤقت", p.tx, Modifier.weight(1f)) { flip(ch, "ps") }
                    Act(if (sure == ch.id) "متأكد؟" else "حذف", androidx.compose.ui.graphics.Color(0xFFD03A2E), Modifier.weight(0.8f)) {
                        if (sure != ch.id) { sure = ch.id; return@Act }
                        scope.launch { if (withContext(Dispatchers.IO) { Store.delRec(c, ch.id) }) { sure = ""; tick++ } else msg = "ما انحذفت" }
                    }
                }
            }
        }
    }
}

/** نسخة احتياطية لبيانات المدرسة (backup بالنسخة القديمة): يحفظ ملف JSON ويشاركه — قراءة فقط، ما يغيّر القاعدة */
@Composable
fun AdminBackup(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val s = Store.school
    Scroll {
        PageHead("النسخة الاحتياطية", "احفظ نسخة من بيانات المدرسة بملف", back)
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("تشمل النسخة", 15.sp, FontWeight.ExtraBold)
                listOf("👨‍🎓 " + cnt(s?.students?.size ?: 0, "طالب", "طلاب"), "👨‍🏫 " + cnt(s?.teachers?.size ?: 0, "مدرّس", "مدرّسين"),
                    "📅 الجدول الأسبوعي (" + cnt(s?.schedule?.size ?: 0, "صف", "صفوف") + ")", "📢 الإعلانات والعطل والكروبات").forEach { T(it, 14.5.sp, FontWeight.SemiBold, p.tx2) }
                T("الملف بيه كلمات سر الطلاب، فاحفظه بمكان أمين ولا تنشره.", 13.sp, FontWeight.Bold, androidx.compose.ui.graphics.Color(0xFFD03A2E))
            }
        }
        Msg(msg, ok = msg.contains("✓"))
        PrimaryBtn("حفظ ومشاركة النسخة", busy = busy) {
            busy = true; msg = ""
            scope.launch {
                val f = withContext(Dispatchers.IO) {
                    try {
                        val t = Net.get(c, "school") ?: return@withContext null
                        val cal = java.util.Calendar.getInstance()
                        val name = "alfarabi-backup-%d-%02d-%02d.json".format(java.util.Locale.US, cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
                        java.io.File(java.io.File(c.cacheDir, "share").apply { mkdirs() }, name).apply { writeText(t) }
                    } catch (_: Throwable) { null }
                }
                busy = false
                if (f == null) { msg = "ما گدرنا نجيب البيانات، تأكد من الإنترنت"; return@launch }
                msg = "تم تجهيز النسخة ✓ (" + (f.length() / 1024) + " ك.ب)"
                try {
                    val u = androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".fp", f)
                    c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("application/json")
                        .putExtra(android.content.Intent.EXTRA_STREAM, u).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION), "حفظ النسخة").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Throwable) {}
            }
        }
    }
}
