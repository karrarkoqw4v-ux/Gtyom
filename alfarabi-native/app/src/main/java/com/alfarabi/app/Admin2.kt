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
