package com.alfarabi.app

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** القنوات (سجلات k='ch')، ومنشوراتها سجلات k='cp' مرتبطة بها عبر ch */
fun isMember(ch: Rec, a: Account) = ch.o.optJSONObject("m")?.has("u" + Net.okKey(a.uid)) == true
fun isOwner(ch: Rec, a: Account) = ch.s("o") == a.uid || (a.role == "teacher" && ch.s("on").isNotBlank() && ch.s("o") != "admin" && Match.sameStudentName(ch.s("on"), a.name))

fun channelsFor(a: Account): List<Rec> = Store.recs.filter { it.k == "ch" }.filter { ch ->
    val g = ch.s("gr")
    isOwner(ch, a) || isMember(ch, a) || ch.s("s") == "school" || g.isEmpty() || (a.role != "parent" && Match.gradeEq(a.grade, g)) || g == a.grade
}.sortedWith(compareByDescending<Rec> { it.s("s") == "school" }.thenByDescending { isMember(it, a) }.thenByDescending { it.ts })

val RX = listOf("👍", "❤️", "🔥", "😂", "😮", "😢", "🎉", "👏")
fun isSys(ch: Rec) = ch.s("sys") == "true" || ch.s("sys") == "1" || ch.s("s") == "school"

@Composable
fun ChannelPage(a: Account, id: String, title: String, back: () -> Unit) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    val ch = Store.recs.firstOrNull { it.id == id && it.k == "ch" }
    LaunchedEffect(id) { while (true) { delay(6000); if (withContext(Dispatchers.IO) { Store.refreshRecs(c) }) tick++ } }
    tick.let { }
    val posts = Store.recs.filter { it.k == "cp" && it.s("ch") == id }.sortedByDescending { it.ts }
    val owner = ch != null && (isOwner(ch, a) || (isSys(ch) && a.role == "admin") || a.role == "admin")
    var member by remember(ch) { mutableStateOf(ch != null && (isMember(ch, a) || isSys(ch) || (a.role == "student" && a.grade.isNotEmpty() && ch.s("gr") == a.grade))) }
    val key = "u" + Net.okKey(a.uid)
    var muted by remember(ch) { mutableStateOf(ch?.o?.optJSONObject("mu")?.has(key) == true) }
    val noCm = ch?.s("nc") == "1"; val noRx = ch?.s("nr") == "1"; val paused = ch?.s("ps") == "1"
    val list = rememberLazyListState()
    /* تسجيل المشاهدة مثل الويب: vw/u<uid> */
    LaunchedEffect(posts.size) {
        withContext(Dispatchers.IO) { posts.filter { it.o.optJSONObject("vw")?.has(key) != true }.take(15).forEach { r -> if (Store.setRec(c, r.id, "vw/$key", "1")) (r.o.optJSONObject("vw") ?: JSONObject().also { r.o.put("vw", it) }).put(key, 1) } }
    }
    var text by remember { mutableStateOf("") }; var err by remember { mutableStateOf("") }; var img by remember { mutableStateOf("") }
    var md by remember { mutableStateOf<JSONObject?>(null) }; var upBusy by remember { mutableStateOf(false) }
    fun upload(uri: android.net.Uri, kind: String) { scope.launch {
        upBusy = true; err = "جاري الرفع..."
        val (m, e) = withContext(Dispatchers.IO) { ChatMedia.upload(c, uri, kind) { err = "جاري الرفع " + (it * 100).toInt() + "%" } }
        upBusy = false; if (m == null) err = e else { md = m; err = "" }
    } }
    val vidPick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) upload(u, "vid") }
    val filePick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u -> if (u != null) upload(u, "file") }
    var comments by remember { mutableStateOf<Rec?>(null) }
    var tab by remember { mutableIntStateOf(0) }; var composing by remember { mutableStateOf(false) }; var editing by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { img = withContext(Dispatchers.IO) { Media.imageData(c, uri, 1280, 80) } ?: ""; if (img.isEmpty()) err = "تعذّر قراءة الصورة" }
    }
    val name = ch?.s("cn")?.ifEmpty { null } ?: title
    val slug = ch?.s("s") ?: ""
    fun join() = scope.launch {
        if (ch == null) return@launch
        if (withContext(Dispatchers.IO) { Store.setRec(c, id, "m/$key", JSONObject.quote(a.uid)) }) {
            ch.o.optJSONObject("m")?.put(key, a.uid) ?: ch.o.put("m", JSONObject().put(key, a.uid)); member = true
        } else err = "تعذّر الانضمام"
    }
    val media = posts.filter { it.s("img").let { s -> s.startsWith("data:image") || s.startsWith("http") } }
    val links = posts.flatMap { r -> Links.find(r.s("t")).map { it.second to r } }.distinctBy { it.first }
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, contentPadding = PaddingValues(bottom = 16.dp)) {
            item("head") {
                Column {
                    /* الغلاف */
                    Box(Modifier.fillMaxWidth().height(170.dp)) {
                        Box(Modifier.fillMaxSize().background(p.accB))
                        if (!ch?.s("bg").isNullOrEmpty()) NetImage(ch!!.s("bg"), Modifier.fillMaxSize(), desc = "خلفية القناة")
                        Box(Modifier.size(150.dp).offset((-40).dp, 40.dp).clip(CircleShape).background(Color.White.copy(alpha = .14f)).align(Alignment.BottomStart))
                        Box(Modifier.size(80.dp).offset(30.dp, 10.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f)).align(Alignment.TopEnd))
                        Box(Modifier.statusBarsPadding().padding(12.dp).size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = .22f)).clickable { back() }, contentAlignment = Alignment.Center) {
                            Icon(Ic.back, "رجوع", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        if (owner) Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = .22f)).clickable { editing = true }, contentAlignment = Alignment.Center) {
                            Icon(Ic.gear, "إعدادات القناة", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(Modifier.padding(horizontal = 18.dp)) {
                        Box(Modifier.offset(y = (-44).dp).size(92.dp).clip(CircleShape).background(p.w1).padding(4.dp)) { Avatar(ch?.s("img") ?: "", name, 84.dp) }
                        Column(Modifier.offset(y = (-34).dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(name, 22.sp, FontWeight.ExtraBold, lines = 2, modifier = Modifier.weight(1f, false))
                                if (ch != null && (isSys(ch) || ch.s("vf") == "1")) { Spacer(Modifier.width(6.dp)); VBadge(20.dp) }
                            }
                            val meta = listOfNotNull(slug.takeIf { it.isNotEmpty() }?.let { "c.m/$it" }, ch?.s("gr")?.takeIf { it.isNotEmpty() }?.let { gradeName(it) }, ch?.s("on")?.takeIf { it.isNotEmpty() })
                            if (meta.isNotEmpty()) T(meta.joinToString(" · "), 13.5.sp, FontWeight.SemiBold, p.tx2, lines = 2)
                            ch?.s("cd")?.takeIf { it.isNotEmpty() }?.let { LinkText(it, 15.sp) }
                            ch?.s("pn")?.takeIf { it.isNotEmpty() }?.let { n -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Ic.mega, null, tint = p.acc, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); T(n, 14.5.sp, FontWeight.SemiBold, lines = 6) } }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (ch?.s("hc") != "1" || owner) T(cnt(ch?.o?.optJSONObject("m")?.length() ?: 0, "مشترك", "مشتركين"), 13.5.sp, FontWeight.Bold, p.tx2)
                                T(cnt(posts.size, "منشور", "منشورات"), 13.5.sp, FontWeight.Bold, p.tx2)
                                T(cnt(media.size, "صورة", "صور"), 13.5.sp, FontWeight.Bold, p.tx2)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                @Composable fun Btn(t: String, ic: androidx.compose.ui.graphics.vector.ImageVector?, main: Boolean, m: Modifier, on: () -> Unit) {
                                    val sh = RoundedCornerShape(18.dp)
                                    Row(m.fillMaxHeight().heightIn(min = 50.dp).clip(sh).then(if (main) Modifier.background(p.accB) else Modifier.background(p.gl2).border(1.dp, p.glb, sh)).clickable { on() }.padding(horizontal = 10.dp),
                                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        if (ic != null) { Icon(ic, null, tint = if (main) Color.White else p.tx, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(6.dp)) }
                                        T(t, 15.sp, FontWeight.ExtraBold, if (main) Color.White else p.tx, lines = 1)
                                    }
                                }
                                if (owner) {
                                    Btn(if (composing) "إخفاء الكتابة" else "منشور جديد", if (composing) null else Ic.plus, true, Modifier.weight(1f)) { composing = !composing }
                                    Btn("تعديل القناة", Ic.gear, false, Modifier.weight(1f)) { editing = true }
                                } else if (!member) {
                                    Btn("انضمام للقناة", Ic.plus, true, Modifier.weight(1f)) { join() }
                                } else {
                                    Btn("مشترك", Ic.check, true, Modifier.weight(1f)) {}
                                    Btn(if (muted) "الإشعارات مطفّاة" else "الإشعارات", Ic.bell, false, Modifier.weight(1f)) {
                                        val nv = !muted; muted = nv
                                        scope.launch { if (!withContext(Dispatchers.IO) { Store.setRec(c, id, "mu/$key", if (nv) "1" else "null") }) { muted = !nv; err = "ما انحفظ، تأكد من الإنترنت" } }
                                    }
                                }
                                Box(Modifier.size(50.dp).clip(RoundedCornerShape(18.dp)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(18.dp)).clickable {
                                    MediaDl.share(c, (name + (if (slug.isNotEmpty()) "\nc.m/$slug" else "")).trim())
                                }, contentAlignment = Alignment.Center) { Icon(Ic.share, "مشاركة القناة", tint = p.tx, modifier = Modifier.size(20.dp)) }
                            }
                        }
                    }
                    /* التبويبات */
                    Box(Modifier.fillMaxWidth().offset(y = (-22).dp).padding(horizontal = 14.dp)) {
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(p.sep))
                        Row(Modifier.fillMaxWidth()) {
                            listOf("المنشورات", "الوسائط", "الروابط").forEachIndexed { i, t ->
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)).clickable { tab = i }.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    T(t, 15.5.sp, FontWeight.ExtraBold, if (tab == i) p.acc else p.tx2, lines = 1)
                                    Spacer(Modifier.height(8.dp))
                                    Box(Modifier.fillMaxWidth(.7f).height(3.dp).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(if (tab == i) p.acc else Color.Transparent))
                                }
                            }
                        }
                    }
                }
            }
            fun empty(t: String) = item("empty$tab") {
                Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).padding(horizontal = 16.dp, vertical = 8.dp)) { T(t, 14.sp, FontWeight.SemiBold, p.tx2) }
                }
            }
            when (tab) {
                0 -> if (posts.isEmpty()) empty(if (owner) "ما نشرت بعد، اضغط «منشور جديد»" else "لا توجد منشورات بعد") else items(posts, key = { it.id }) { r ->
                    var rx by remember(r.id, tick) { mutableStateOf(r.o.optJSONObject("rx")) }
                    Glass(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), pad = 0.dp) {
                        Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(ch?.s("img") ?: "", name, 40.dp); Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                T(ch?.s("on")?.ifEmpty { null } ?: name, 15.sp, FontWeight.ExtraBold, lines = 1)
                                T(ago(r.ts), 12.5.sp, FontWeight.SemiBold, p.tx3, lines = 1)
                            }
                            if (owner) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                        }
                        val t = r.s("t")
                        if (t.isNotEmpty()) Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) { MoreText(t) }
                        Spacer(Modifier.height(6.dp))
                        PostMedia(r.o)
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            if (r.s("q").isNotEmpty()) ChannelPoll(a, r, member)
                            if (!noRx) Reactions(RX, rx, a.uid, member && ch != null) { v ->
                                val nx = JSONObject((rx ?: JSONObject()).toString()); if (v == null) nx.remove(key) else nx.put(key, v); rx = nx; r.o.put("rx", nx)
                                scope.launch { if (!withContext(Dispatchers.IO) { Store.setRec(c, r.id, "rx/$key", v?.toString() ?: "null") }) err = "ما انحفظ التفاعل" }
                            }
                            val nc = Store.recs.count { it.k == "cc" && it.s("cp") == r.id && it.s("ch") == id }
                            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (ch?.s("hv") != "1" || owner) { Icon(Ic.eye, null, tint = p.tx3, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                                T(cnt(r.o.optJSONObject("vw")?.length() ?: 0, "مشاهدة", "مشاهدات") + (if (nc > 0) " · " + cnt(nc, "تعليق", "تعليقات") else ""), 12.5.sp, FontWeight.SemiBold, p.tx3, lines = 1) }
                            }
                            Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(1.dp).background(p.sep))
                            Row(Modifier.fillMaxWidth()) {
                                if (!noCm || owner) Row(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable { comments = r }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Ic.chat, null, tint = p.tx2, modifier = Modifier.size(21.dp)); Spacer(Modifier.width(6.dp)); T("تعليق", 14.5.sp, FontWeight.ExtraBold, p.tx2, lines = 1, lh = 18.sp)
                                }
                                Row(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable { MediaDl.share(c, (name + "\n\n" + t).trim()) }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Ic.share, null, tint = p.tx2, modifier = Modifier.size(21.dp)); Spacer(Modifier.width(6.dp)); T("مشاركة", 14.5.sp, FontWeight.ExtraBold, p.tx2, lines = 1, lh = 18.sp)
                                }
                            }
                        }
                    }
                }
                1 -> if (media.isEmpty()) empty("ماكو صور بالقناة بعد") else items(media.chunked(3), key = { "m" + it.first().id }) { row ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { r -> val im = r.s("img"); NetImage(im, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp)).clickable { Viewer.img = im }, desc = "صورة") }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                else -> if (links.isEmpty()) empty("ماكو روابط بالقناة بعد") else items(links, key = { "l" + it.first }) { (u, r) ->
                    Glass(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp), pad = 14.dp, onClick = { Links.open(c, u) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(p.acc.copy(alpha = .14f)), contentAlignment = Alignment.Center) { Icon(Ic.link, null, tint = p.acc, modifier = Modifier.size(21.dp)) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { T(u, 14.5.sp, FontWeight.Bold, p.acc, lines = 1); T(ago(r.ts), 12.sp, FontWeight.SemiBold, p.tx3, lines = 1) }
                        }
                    }
                }
            }
        }
        if (err.isNotEmpty()) T(err, 13.sp, FontWeight.Bold, p.acc, Modifier.padding(horizontal = 18.dp))
        if (paused) Box(Modifier.fillMaxWidth().padding(10.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x22D03A2E)).padding(12.dp), contentAlignment = Alignment.Center) {
            T("القناة موقوفة مؤقتاً من الإدارة", 14.sp, FontWeight.ExtraBold, Color(0xFFD03A2E))
        }
        if (owner && composing && (!paused || a.role == "admin")) {
            Glass(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), pad = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T("منشور جديد", 17.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        Box(Modifier.size(34.dp).clip(CircleShape).background(p.gl2).clickable { composing = false }, contentAlignment = Alignment.Center) { Icon(Ic.x, "إغلاق", tint = p.tx2, modifier = Modifier.size(18.dp)) }
                    }
                    val sh = RoundedCornerShape(18.dp)
                    Box(Modifier.fillMaxWidth().heightIn(min = 104.dp).clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(14.dp)) {
                        if (text.isEmpty()) T(if (md != null) "اكتب وصف الفيديو أو الملف..." else "اكتب منشورك هنا...", 15.5.sp, FontWeight.SemiBold, p.tx3)
                        BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 8, cursorBrush = SolidColor(p.acc),
                            textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
                    }
                    if (img.isNotEmpty()) Box(Modifier.fillMaxWidth().heightIn(max = 180.dp).clip(RoundedCornerShape(14.dp))) {
                        NetImage(img, Modifier.fillMaxWidth().heightIn(max = 180.dp), crop = false, fill = true, desc = "صورة")
                        Box(Modifier.padding(8.dp).size(32.dp).clip(CircleShape).background(Color(0x99000000)).clickable { img = "" }.align(Alignment.TopStart), contentAlignment = Alignment.Center) { Icon(Ic.x, "إزالة", tint = Color.White, modifier = Modifier.size(16.dp)) }
                    }
                    md?.let { m -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.gl2).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (m.optString("k") == "vid") Ic.video else Ic.file, null, tint = p.acc, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
                        T(m.optString("n"), 14.sp, FontWeight.Bold, p.tx, Modifier.weight(1f), lines = 1)
                        T("إزالة", 14.sp, FontWeight.ExtraBold, p.acc, Modifier.clickable { md = null }.padding(6.dp))
                    } }
                    @Composable fun Att(t: String, ic: androidx.compose.ui.graphics.vector.ImageVector, m: Modifier, on: () -> Unit) {
                        val s2 = RoundedCornerShape(16.dp)
                        Row(m.height(48.dp).clip(s2).background(p.gl2).border(1.dp, p.glb, s2).clickable { on() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(ic, null, tint = p.acc, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)); T(t, 14.5.sp, FontWeight.ExtraBold, p.tx, lines = 1)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Att("صورة", Ic.image, Modifier.weight(1f)) { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        Att("فيديو", Ic.video, Modifier.weight(1f)) { vidPick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.VideoOnly)) }
                        Att("ملف", Ic.file, Modifier.weight(1f)) { filePick.launch(arrayOf("*/*")) }
                    }
                    PrimaryBtn("نشر", busy = upBusy) {
                        val t = text.trim(); val im = img; val mm = md; if (upBusy || (t.isEmpty() && im.isEmpty() && mm == null)) return@PrimaryBtn
                        text = ""; img = ""; md = null; val pid = System.currentTimeMillis()
                        scope.launch {
                            err = "جاري النشر..."
                            val j = JSONObject().put("id", pid).put("k", "cp").put("ch", ch!!.o.opt("id")).put("ts", pid).put("t", t); if (im.isNotEmpty()) j.put("img", im); if (mm != null) j.put("md", mm)
                            val ok = withContext(Dispatchers.IO) { Store.addRec(c, j) }
                            if (!ok) { text = t; img = im; md = mm; err = "ما انتشر المنشور، حاول مرة ثانية" } else {
                                err = ""; tick++; tab = 0; composing = false; list.scrollToItem(0)
                            }
                        }
                    }
                }
            }
        }
    }
    comments?.let { r -> if (ch != null) ChannelComments(a, ch, r) { comments = null; tick++ } }
    if (editing && ch != null) ChannelEdit(ch, a, { editing = false; tick++ }) { editing = false; back() }
}

/** تعديل القناة للمدرس والإدارة: الصورة، الاسم، الوصف، التعليقات، التفاعلات، حذف */
@Composable
fun ChannelEdit(ch: Rec, a: Account, done: () -> Unit, deleted: () -> Unit) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var cn by remember { mutableStateOf(ch.s("cn")) }; var cd by remember { mutableStateOf(ch.s("cd")) }; var img by remember { mutableStateOf(ch.s("img")) }
    var nc by remember { mutableStateOf(ch.s("nc") == "1") }; var nr by remember { mutableStateOf(ch.s("nr") == "1") }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var sure by remember { mutableStateOf(false) }
    var bg by remember { mutableStateOf(ch.s("bg")) }
    var gr by remember { mutableStateOf(ch.s("gr")) }; var slug by remember { mutableStateOf(ch.s("s")) }; var pn by remember { mutableStateOf(ch.s("pn")) }
    var hc by remember { mutableStateOf(ch.s("hc") == "1") }; var hv by remember { mutableStateOf(ch.s("hv") == "1") }
    val pick = rememberCropPicker(RATIO_SQUARE, 360) { img = it }
    val pickBg = rememberCropPicker(RATIO_COVER, 1280) { bg = it }
    FormSheet("تعديل القناة", done) {
        Column(Modifier.fillMaxWidth().clickable { pick() }, horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(img, cn, 86.dp); T("تغيير صورة القناة", 13.5.sp, FontWeight.Bold, p.acc, Modifier.padding(top = 6.dp))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { pickBg() }, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(16.dp)).background(p.accB)) { if (bg.isNotEmpty()) NetImage(bg, Modifier.fillMaxSize(), desc = "الخلفية") }
            T(if (bg.isEmpty()) "إضافة خلفية للقناة (تختار القياس)" else "تغيير خلفية القناة", 13.5.sp, FontWeight.Bold, p.acc, Modifier.padding(top = 6.dp))
            if (bg.isNotEmpty()) T("حذف الخلفية", 13.sp, FontWeight.Bold, Color(0xFFD03A2E), Modifier.clickable { bg = "" }.padding(4.dp))
        }
        Field(cn, { cn = it.take(40) }, "اسم القناة", Ic.channel)
        Field(cd, { cd = it.take(160) }, "وصف القناة", Ic.info)
        Field(pn, { pn = it.take(200) }, "رسالة مثبّتة بأعلى القناة (اختياري)", Ic.mega)
        if (!isSys(ch)) Field(slug, { slug = it.lowercase().filter { x -> x.isLetterOrDigit() && x.code < 128 || x == '_' }.take(30) }, "رابط القناة (حروف إنكليزية) c.m/", Ic.id)
        T("الصف اللي تظهر له القناة", 14.5.sp, FontWeight.ExtraBold, p.tx2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("" to "الكل", "1" to "١", "2" to "٢", "3" to "٣", "4" to "٤", "5" to "٥").forEach { (k, l) -> Box(Modifier.weight(1f)) { ChipFill(l, gr == k) { gr = k } } }
        }
        ListCard(listOf(
            Row3("عدد المشتركين", Ic.users, 2, if (hc) "مخفي عن الطلاب" else "ظاهر", trailing = { Toggle(!hc) { hc = !it } }) { hc = !hc },
            Row3("عدد المشاهدات", Ic.eye, 3, if (hv) "مخفي عن الطلاب" else "ظاهر", trailing = { Toggle(!hv) { hv = !it } }) { hv = !hv }
        ))
        ListCard(listOf(
            Row3("تعليقات الطلاب", Ic.chat, 0, if (nc) "مسدودة، بس انت تعلّق" else "يقدر الطالب يعلّق ويسأل", trailing = { Toggle(!nc) { nc = !it } }) { nc = !nc },
            Row3("التفاعلات", Ic.star, 1, if (nr) "مخفية" else "👍 ❤️ 🔥 😮", trailing = { Toggle(!nr) { nr = !it } }) { nr = !nr }
        ))
        Msg(msg)
        PrimaryBtn("حفظ", busy = busy) {
            if (cn.isBlank()) { msg = "اكتب اسم القناة"; return@PrimaryBtn }
            if (!isSys(ch) && slug != ch.s("s") && (slug.length < 3 || Store.recs.any { it.k == "ch" && it.id != ch.id && it.s("s") == slug })) { msg = "رابط القناة لازم 3 حروف إنكليزية وما يكون مستخدم"; return@PrimaryBtn }
            busy = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    Store.setRec(c, ch.id, "cn", JSONObject.quote(cn.trim())) && Store.setRec(c, ch.id, "cd", JSONObject.quote(cd.trim())) &&
                        (img == ch.s("img") || Store.setRec(c, ch.id, "img", JSONObject.quote(img))) &&
                        (bg == ch.s("bg") || Store.setRec(c, ch.id, "bg", if (bg.isEmpty()) "null" else JSONObject.quote(bg))) &&
                        (gr == ch.s("gr") || Store.setRec(c, ch.id, "gr", if (gr.isEmpty()) "null" else JSONObject.quote(gr))) &&
                        (slug == ch.s("s") || Store.setRec(c, ch.id, "s", JSONObject.quote(slug))) &&
                        (pn == ch.s("pn") || Store.setRec(c, ch.id, "pn", if (pn.isBlank()) "null" else JSONObject.quote(pn.trim()))) &&
                        Store.setRec(c, ch.id, "hc", if (hc) "\"1\"" else "null") && Store.setRec(c, ch.id, "hv", if (hv) "\"1\"" else "null") &&
                        Store.setRec(c, ch.id, "nc", if (nc) "\"1\"" else "null") && Store.setRec(c, ch.id, "nr", if (nr) "\"1\"" else "null")
                }
                busy = false
                if (ok) {
                    ch.o.put("cn", cn.trim()).put("cd", cd.trim()).put("img", img); if (bg.isEmpty()) ch.o.remove("bg") else ch.o.put("bg", bg); if (gr.isEmpty()) ch.o.remove("gr") else ch.o.put("gr", gr); if (!isSys(ch)) ch.o.put("s", slug); if (pn.isBlank()) ch.o.remove("pn") else ch.o.put("pn", pn.trim()); if (hc) ch.o.put("hc", "1") else ch.o.remove("hc"); if (hv) ch.o.put("hv", "1") else ch.o.remove("hv")
                    if (nc) ch.o.put("nc", "1") else ch.o.remove("nc"); if (nr) ch.o.put("nr", "1") else ch.o.remove("nr")
                    done()
                } else msg = "ما انحفظ، تأكد من الإنترنت"
            }
        }
        T(if (sure) "متأكد؟ اضغط مرة ثانية للحذف نهائياً" else "حذف القناة", 15.sp, FontWeight.ExtraBold, Color(0xFFD03A2E),
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                if (!sure) { sure = true; return@clickable }
                scope.launch { if (withContext(Dispatchers.IO) { Store.delRec(c, ch.id) }) deleted() else msg = "ما انحذفت" }
            }.padding(12.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** استطلاع داخل منشور القناة: q + o[] + vt{u<uid>: رقم} */
@Composable
fun ChannelPoll(a: Account, r: Rec, canVote: Boolean) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var vt by remember(r.id) { mutableStateOf(r.o.optJSONObject("vt") ?: JSONObject()) }
    val opts = Net.list(r.o.opt("o")).map { if (it is JSONObject) it.optString("t") else it.toString() }
    val key = "u" + Net.okKey(a.uid); val mine = if (vt.has(key)) vt.optInt(key) else -1
    val tot = vt.length()
    T("" + r.s("q"), 16.sp, FontWeight.ExtraBold)
    T(cnt(tot, "صوت", "أصوات"), 12.sp, FontWeight.SemiBold, p.tx2)
    opts.forEachIndexed { i, t ->
        val n = vt.keys().asSequence().count { vt.optInt(it) == i }; val pc = if (tot > 0) n * 100 / tot else 0
        Box(Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.field).then(if (canVote) Modifier.clickable {
            val nx = JSONObject(vt.toString()); if (mine == i) nx.remove(key) else nx.put(key, i); vt = nx; r.o.put("vt", nx)
            scope.launch { withContext(Dispatchers.IO) { Store.setRec(c, r.id, "vt/$key", if (mine == i) "null" else i.toString()) } }
        } else Modifier)) {
            Box(Modifier.matchParentSize()) { if (pc > 0) Box(Modifier.fillMaxHeight().fillMaxWidth(pc / 100f).background(p.acc.copy(alpha = .18f))) }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                T((if (mine == i) "✓ " else "") + t, 14.5.sp, FontWeight.Bold, p.tx, Modifier.weight(1f)); T("$pc%", 12.5.sp, FontWeight.Bold, p.tx2)
            }
        }
    }
}
