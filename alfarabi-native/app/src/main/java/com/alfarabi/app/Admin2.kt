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
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Area(t, { t = it }, "اكتب المنشور...")
                if (imgs.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    imgs.toList().forEachIndexed { i, im -> Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).clickable { imgs.removeAt(i) }) { NetImage(im, Modifier.fillMaxSize()); T("✕", 14.sp, FontWeight.ExtraBold, androidx.compose.ui.graphics.Color.White, Modifier.align(Alignment.TopEnd).padding(4.dp)) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { ChipFill("📷 صور (${imgs.size}/6)", false) { if (imgs.size < 6) picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } }
                    Box(Modifier.weight(1f)) { ChipFill("📌 تثبيت", pin) { pin = !pin } }
                }
                Msg(msg, msg.startsWith("تم"))
                PrimaryBtn("نشر", busy = busy) {
                    if (t.isBlank() && imgs.isEmpty()) { msg = "اكتب وصفاً أو اختر صورة"; return@PrimaryBtn }
                    val ts = System.currentTimeMillis(); busy = true
                    val r = JSONObject().put("id", ts).put("k", "p").put("ts", ts).put("t", t.trim()).put("pin", if (pin) 1 else 0)
                        .put("media", JSONArray(imgs.map { JSONObject().put("t", "i").put("d", it).put("f", 0).put("ov", JSONArray()) }))
                    scope.launch { val ok = withContext(Dispatchers.IO) { Store.addRec(c, r) }; busy = false; if (ok) { t = ""; imgs.clear(); pin = false; msg = "تم نشر المنشور"; tick++ } else msg = "ما انحفظ، تأكد من الإنترنت" }
                }
            }
        }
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

/** أسماء وصور الكروبات (school/groups) */
@Composable
fun AdminGroups(a: Account, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    val keys = MID + PREP + "p"
    var sel by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var tick by remember { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val g = sel
        if (uri != null && g.isNotEmpty()) scope.launch {
            msg = "جاري رفع الصورة..."
            val ok = withContext(Dispatchers.IO) { Media.imageData(c, uri, 400, 75)?.let { AdminApi.save(c, "school/groups/$g/img", it) } ?: false }
            msg = if (ok) "تم تغيير صورة الكروب" else "تعذّر رفع الصورة"; tick++
        }
    }
    tick.let { }
    Scroll {
        PageHead("الكروبات", "اسم وصورة كل كروب", back)
        ListCard(keys.mapIndexed { i, g -> Row3(ChatApi.roomName(g), Ic.users, i, if (g == "p") "أولياء الأمور" else gradeName(g), img = ChatApi.groupImg(g)) { sel = g; name = ChatApi.roomName(g); msg = "" } })
        if (sel.isNotEmpty()) Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("تعديل " + ChatApi.roomName(sel), 16.sp, FontWeight.ExtraBold)
                Field(name, { name = it.take(40) }, "اسم الكروب", Ic.users)
                ChipFill("تغيير صورة الكروب", false) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                Msg(msg, msg.startsWith("تم"))
                PrimaryBtn("حفظ الاسم", busy = busy) {
                    if (name.isBlank()) { msg = "اكتب الاسم"; return@PrimaryBtn }
                    busy = true
                    scope.launch { val ok = withContext(Dispatchers.IO) { AdminApi.save(c, "school/groups/$sel/name", name.trim()) }; busy = false; msg = if (ok) "تم حفظ الاسم" else "ما انحفظ، تأكد من الإنترنت"; tick++ }
                }
            }
        }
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
