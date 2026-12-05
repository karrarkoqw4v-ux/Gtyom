package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    var info by remember { mutableStateOf(false) }; var attach by remember { mutableStateOf(false) }; var pollForm by remember { mutableStateOf(false) }
    var recOn by remember { mutableStateOf(false) }; var recSecs by remember { mutableIntStateOf(0) }
    LaunchedEffect(recOn) { recSecs = 0; while (recOn) { delay(400); recSecs = Recorder.elapsed() } }
    val micPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (ok) { recOn = Recorder.start(c); if (!recOn) err = "تعذّر تشغيل المايكروفون" } }
    androidx.activity.compose.BackHandler(info) { info = false }
    val d = p.dark
    val cBg = if (d) Color(0xFF0B0F12) else Color(0xFFF1F4F5); val cBar = if (d) Color(0xFF0F1418) else Color.White
    val cCard = if (d) Color(0xFF1B2125) else Color.White; val cLine = if (d) Color(0xFF263036) else Color(0xFFDDE3E6)
    val cMut = if (d) Color(0xFF8A969E) else Color(0xFF667781); val cTx = if (d) Color(0xFFE9EDEF) else Color(0xFF111B21); val cAcc = Color(0xFF00A884)
    val subs = ch?.o?.optJSONObject("m")?.length() ?: 0
    val subTxt = if (ch?.s("hc") != "1" || owner) cnt(subs, "مشترك", "مشتركين") else "قناة"
    fun toggleMute() { val nv = !muted; muted = nv; scope.launch { if (!withContext(Dispatchers.IO) { Store.setRec(c, id, "mu/$key", if (nv) "1" else "null") }) { muted = !nv; err = "ما انحفظ، تأكد من الإنترنت" } } }
    fun publish(t: String, im: String = "", mm: JSONObject? = null, aud: String = "", ad: Int = 0, q: String = "", opts: List<String> = emptyList()) {
        val pid = System.currentTimeMillis()
        scope.launch {
            err = "جاري النشر..."
            val j = JSONObject().put("id", pid).put("k", "cp").put("ch", ch!!.o.opt("id")).put("ts", pid).put("t", t)
            if (im.isNotEmpty()) j.put("img", im); if (mm != null) j.put("md", mm); if (aud.isNotEmpty()) j.put("aud", aud).put("ad", ad)
            if (q.isNotEmpty()) { j.put("q", q); j.put("o", org.json.JSONArray(opts)) }
            val ok = withContext(Dispatchers.IO) { Store.addRec(c, j) }
            if (!ok) { err = "ما انتشر المنشور، حاول مرة ثانية" } else { err = ""; tick++; text = ""; img = ""; md = null; if (posts.isNotEmpty()) list.scrollToItem(0) }
        }
    }
    @Composable fun IcoC(i: androidx.compose.ui.graphics.vector.ImageVector, s: Int = 22, col: Color = cTx, m: Modifier = Modifier) { Icon(i, null, tint = col, modifier = m.size(s.dp)) }
    @Composable fun Pill(m: Modifier = Modifier, on: (() -> Unit)? = null, desc: String = "", content: @Composable RowScope.() -> Unit) {
        val sh = RoundedCornerShape(50)
        Row(m.then(if (desc.isNotEmpty()) Modifier.semantics(mergeDescendants = true) { contentDescription = desc } else Modifier).clip(sh).background(if (d) Color(0xFF161C20) else Color(0xFFF4F6F7)).border(1.dp, cLine, sh).then(if (on != null) Modifier.clickable { on() } else Modifier).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
    val RXI = listOf(Ic.like to Color(0xFF4DA3FF), Ic.star to Color(0xFFFF5A6E), Ic.smile to Color(0xFFFFC857), Ic.hand to Color(0xFFFFC857))

    Box(Modifier.fillMaxSize().background(cBg)) {
    if (!info) Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        /* ---- الشريط العلوي ---- */
        Row(Modifier.fillMaxWidth().background(cBar).statusBarsPadding().padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { back() }, contentAlignment = Alignment.Center) { IcoC(Ic.back, 24) }
            Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { info = true }.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(ch?.s("img") ?: "", name, 40.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { T(name, 17.sp, FontWeight.ExtraBold, cTx, lines = 1, modifier = Modifier.weight(1f, false)); if (ch != null && (isSys(ch) || ch.s("vf") == "1")) { Spacer(Modifier.width(5.dp)); VBadge(16.dp) } }
                    T(subTxt, 12.5.sp, FontWeight.SemiBold, cMut, lines = 1)
                }
            }
            if (member && !owner) Box(Modifier.size(44.dp).clip(CircleShape).clickable { toggleMute() }, contentAlignment = Alignment.Center) { IcoC(Ic.bell, 22, if (muted) cMut else cTx) }
            if (owner) Box(Modifier.size(44.dp).clip(CircleShape).clickable { editing = true }, contentAlignment = Alignment.Center) { IcoC(Ic.gear, 22) }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, contentPadding = PaddingValues(vertical = 8.dp)) {
            if (posts.isEmpty()) item("empty") {
                if (owner) Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cCard).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.clickable { editing = true }) { Avatar(ch?.s("img") ?: "", name, 76.dp); Box(Modifier.align(Alignment.BottomStart).size(28.dp).clip(CircleShape).background(cAcc), contentAlignment = Alignment.Center) { IcoC(Ic.image, 15, Color.White) } }
                    T("ابدأ بتكبير " + name, 18.sp, FontWeight.ExtraBold, cTx, align = androidx.compose.ui.text.style.TextAlign.Center)
                    Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable { editing = true }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) { IcoC(Ic.edit, 18, cAcc); Spacer(Modifier.width(6.dp)); T(if (ch?.s("cd").isNullOrEmpty()) "إضافة وصف" else "تعديل الوصف", 15.sp, FontWeight.ExtraBold, cAcc) }
                    Row(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(23.dp)).border(1.dp, cLine, RoundedCornerShape(23.dp)).clickable { MediaDl.share(c, (name + (if (slug.isNotEmpty()) "\nc.m/$slug" else "")).trim()) }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { IcoC(Ic.share, 20, cAcc); Spacer(Modifier.width(8.dp)); T("مشاركة رابط القناة", 15.sp, FontWeight.ExtraBold, cAcc) }
                } else Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { T("لا توجد منشورات بعد", 14.sp, FontWeight.SemiBold, cMut) }
            }
            items(posts, key = { it.id }) { r ->
                var rx by remember(r.id, tick) { mutableStateOf(r.o.optJSONObject("rx")) }; var pickRx by remember(r.id) { mutableStateOf(false) }
                val t = r.s("t"); val im = r.s("img"); val hasImg = im.startsWith("data:image") || im.startsWith("http")
                val nc = Store.recs.count { it.k == "cc" && it.s("cp") == r.id && it.s("ch") == id }
                val tot = rx?.length() ?: 0; val mine = rx?.let { if (it.has(key)) it.optInt(key) else -1 } ?: -1
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cCard)) {
                        if (hasImg) NetImage(im, Modifier.fillMaxWidth().heightIn(max = 360.dp).clickable { Viewer.img = im }, crop = false, fill = true, desc = "صورة")
                        if (t.isNotEmpty()) Box(Modifier.padding(14.dp)) { MoreText(t, 16.sp) }
                        if (r.o.optJSONObject("md") != null) Box(Modifier.padding(horizontal = 10.dp).clip(RoundedCornerShape(12.dp))) { PostMedia(JSONObject().put("md", r.o.optJSONObject("md"))) }
                        if (r.s("aud").isNotEmpty()) Box(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) { VoiceChip(r.id.toString(), r.s("aud"), false, r.o.optInt("ad")) }
                        if (r.s("q").isNotEmpty()) Column(Modifier.padding(14.dp)) { ChannelPoll(a, r, member) }
                        val lk = Links.find(t).firstOrNull()?.second
                        if (lk != null) { Box(Modifier.fillMaxWidth().height(1.dp).background(cLine)); Row(Modifier.fillMaxWidth().clickable { Links.open(c, lk) }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { T(lk.removePrefix("https://").removePrefix("http://"), 14.sp, FontWeight.Bold, cTx, Modifier.weight(1f), lines = 1); IcoC(Ic.link, 18, cMut) } }
                        Row(Modifier.fillMaxWidth().background(if (d) Color(0xFF151A1E) else Color(0xFFF4F6F7)).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(ago(r.ts), 12.sp, FontWeight.SemiBold, cMut, Modifier.weight(1f))
                            if (ch?.s("hv") != "1" || owner) { IcoC(Ic.eye, 14, cMut); Spacer(Modifier.width(4.dp)); T((r.o.optJSONObject("vw")?.length() ?: 0).toString(), 12.sp, FontWeight.SemiBold, cMut) }
                            if (owner) Box(Modifier.padding(start = 6.dp).size(28.dp).clip(CircleShape).clickable { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }, contentAlignment = Alignment.Center) { IcoC(Ic.trash, 16, cMut) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!noRx) Pill(on = { if (member && ch != null) pickRx = !pickRx }, desc = "تفاعل") {
                            val shown = (0 until 4).filter { i -> rx?.keys()?.asSequence()?.any { k -> rx!!.optInt(k) == i } == true }.ifEmpty { listOf(0, 1) }
                            shown.take(3).forEach { i -> IcoC(RXI[i].first, 18, RXI[i].second) }
                            if (tot > 0) T(tot.toString(), 13.sp, FontWeight.Bold, cMut)
                        }
                        if (!noCm || owner) Pill(on = { comments = r }) { IcoC(Ic.chat, 18, cMut); if (nc > 0) T(nc.toString(), 13.sp, FontWeight.Bold, cMut) }
                        Pill(on = { MediaDl.share(c, (name + "\n\n" + t).trim()) }) { IcoC(Ic.share, 18, cMut) }
                    }
                    if (pickRx) Row(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(cCard).border(1.dp, cLine, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RXI.forEachIndexed { i, (ic, col) ->
                            Box(Modifier.size(42.dp).clip(CircleShape).background(if (mine == i) col.copy(alpha = .2f) else Color.Transparent).clickable {
                                val v = if (mine == i) null else i
                                val nx = JSONObject((rx ?: JSONObject()).toString()); if (v == null) nx.remove(key) else nx.put(key, v); rx = nx; r.o.put("rx", nx); pickRx = false
                                scope.launch { if (!withContext(Dispatchers.IO) { Store.setRec(c, r.id, "rx/$key", v?.toString() ?: "null") }) err = "ما انحفظ التفاعل" }
                            }.semantics { contentDescription = "تفاعل $i" }, contentAlignment = Alignment.Center) { IcoC(ic, 22, col) }
                        }
                    }
                }
            }
        }
        if (err.isNotEmpty()) T(err, 13.sp, FontWeight.Bold, cAcc, Modifier.padding(horizontal = 18.dp))
        if (paused) Box(Modifier.fillMaxWidth().padding(10.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x22D03A2E)).padding(12.dp), contentAlignment = Alignment.Center) { T("القناة موقوفة مؤقتاً من الإدارة", 14.sp, FontWeight.ExtraBold, Color(0xFFD03A2E)) }
        if (owner && (!paused || a.role == "admin")) {
            if (recOn) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(cBar).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("${recSecs / 60}:${"%02d".format(java.util.Locale.US, recSecs % 60)}", 17.sp, FontWeight.ExtraBold, cTx); Spacer(Modifier.width(12.dp))
                    Row(Modifier.weight(1f).height(36.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(26) { i -> Box(Modifier.width(3.dp).height((8 + 24 * kotlin.math.abs(kotlin.math.sin((i + recSecs * 2) * 0.7))).dp).clip(RoundedCornerShape(2.dp)).background(cMut)) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0x33D03A2E)).clickable { Recorder.stop(false); recOn = false }, contentAlignment = Alignment.Center) { IcoC(Ic.trash, 22, Color(0xFFFF6B7A)) }
                    Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(if (d) Color(0xFF1F272C) else Color(0xFFF1F4F5)), contentAlignment = Alignment.Center) { T("جاري التسجيل...", 16.sp, FontWeight.ExtraBold, cTx) }
                    Box(Modifier.size(52.dp).clip(CircleShape).background(cAcc).clickable {
                        val r = Recorder.stop(true); recOn = false
                        if (r == null) err = "التسجيل قصير جداً" else publish("", aud = r.first, ad = r.second)
                    }, contentAlignment = Alignment.Center) { IcoC(Ic.send, 24, Color.White) }
                }
            } else Column(Modifier.fillMaxWidth().background(cBg)) {
                if (img.isNotEmpty() || md != null) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (img.isNotEmpty()) NetImage(img, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)), crop = true, desc = "صورة")
                    md?.let { m -> IcoC(if (m.optString("k") == "vid") Ic.video else Ic.file, 26, cAcc); Spacer(Modifier.width(8.dp)); T(m.optString("n"), 14.sp, FontWeight.Bold, cTx, Modifier.weight(1f), lines = 1) }
                    if (md == null) Spacer(Modifier.weight(1f))
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable { img = ""; md = null }, contentAlignment = Alignment.Center) { IcoC(Ic.x, 18, cMut) }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val empty = text.isBlank() && img.isEmpty() && md == null
                    Box(Modifier.size(52.dp).clip(CircleShape).background(cAcc).clickable {
                        if (upBusy) return@clickable
                        if (empty) {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) { recOn = Recorder.start(c); if (!recOn) err = "تعذّر تشغيل المايكروفون" }
                            else micPerm.launch(android.Manifest.permission.RECORD_AUDIO)
                        } else publish(text.trim(), img, md)
                    }, contentAlignment = Alignment.Center) { IcoC(if (empty) Ic.mic else Ic.send, 24, Color.White) }
                    val sh = RoundedCornerShape(26.dp)
                    Row(Modifier.weight(1f).heightIn(min = 52.dp).clip(sh).background(cCard).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.weight(1f).padding(vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) T("اكتب تحديثاً", 15.sp, FontWeight.SemiBold, cMut)
                            BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 6, cursorBrush = SolidColor(cAcc), textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = cTx))
                        }
                        Box(Modifier.size(32.dp).clip(CircleShape).clickable { attach = true }, contentAlignment = Alignment.Center) { IcoC(Ic.clip2, 22, cMut) }
                        Box(Modifier.size(32.dp).clip(CircleShape).clickable { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }, contentAlignment = Alignment.Center) { IcoC(Ic.image, 22, cMut) }
                    }
                }
            }
        } else if (!owner) Row(Modifier.fillMaxWidth().background(cBar).padding(14.dp), horizontalArrangement = Arrangement.Center) {
            if (!member) Pill(on = { join() }) { IcoC(Ic.plus, 18, cAcc); T("انضمام للقناة", 14.sp, FontWeight.Bold, cTx) }
            else Pill(on = { toggleMute() }) { IcoC(Ic.bell, 18, cAcc); T(if (muted) "إلغاء كتم الإشعارات" else "كتم الإشعارات", 14.sp, FontWeight.Bold, cTx) }
        }
    } else Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState())) {
        /* ---- صفحة معلومات القناة ---- */
        Column(Modifier.fillMaxWidth().background(cBar).statusBarsPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().height(40.dp)) { Box(Modifier.size(40.dp).clip(CircleShape).clickable { info = false }, contentAlignment = Alignment.Center) { IcoC(Ic.back, 24) } }
            Avatar(ch?.s("img") ?: "", name, 120.dp)
            Row(verticalAlignment = Alignment.CenterVertically) { T(name, 22.sp, FontWeight.ExtraBold, cTx, align = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f, false)); if (ch != null && (isSys(ch) || ch.s("vf") == "1")) { Spacer(Modifier.width(6.dp)); VBadge(20.dp) } }
            val meta = listOfNotNull("قناة", slug.takeIf { it.isNotEmpty() }?.let { "c.m/$it" }, subTxt.takeIf { it != "قناة" }, ch?.s("gr")?.takeIf { it.isNotEmpty() }?.let { gradeName(it) })
            T(meta.joinToString(" · "), 14.sp, FontWeight.SemiBold, cMut, align = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            @Composable fun Act(t: String, i: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean = false, click: () -> Unit) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(92.dp)) {
                    Box(Modifier.size(width = 82.dp, height = 52.dp).clip(RoundedCornerShape(26.dp)).background(if (on) cAcc.copy(alpha = .22f) else if (d) Color(0xFF1F272C) else Color(0xFFEEF1F2)).clickable { click() }, contentAlignment = Alignment.Center) { IcoC(i, 24, if (on) cAcc else cTx) }
                    Spacer(Modifier.height(6.dp)); T(t, 13.sp, FontWeight.Bold, cTx, lines = 1)
                }
            }
            Row(horizontalArrangement = Arrangement.Center) {
                if (owner) { Act("منشور", Ic.plus) { info = false }; Act("إعدادات", Ic.gear) { editing = true } }
                else if (!member) Act("متابعتها", Ic.plus) { join() } else Act("مشترك", Ic.check, true) {}
                Act("مشاركة", Ic.share) { MediaDl.share(c, (name + (if (slug.isNotEmpty()) "\nc.m/$slug" else "")).trim()) }
            }
        }
        val desc = ch?.s("cd") ?: ""; val pin = ch?.s("pn") ?: ""
        if (desc.isNotEmpty() || pin.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(cBar).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (desc.isNotEmpty()) LinkText(desc, 15.sp)
            if (pin.isNotEmpty()) Row(verticalAlignment = Alignment.Top) { IcoC(Ic.mega, 18, cAcc); Spacer(Modifier.width(8.dp)); T(pin, 14.5.sp, FontWeight.SemiBold, cTx, lines = 6) }
        }
        if (media.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(cBar).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row { T("الوسائط والروابط", 15.sp, FontWeight.ExtraBold, cMut, Modifier.weight(1f)); T((media.size + links.size).toString(), 14.sp, FontWeight.Bold, cMut) }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                media.take(12).forEach { r -> val im = r.s("img"); NetImage(im, Modifier.size(width = 108.dp, height = 120.dp).clip(RoundedCornerShape(12.dp)).clickable { Viewer.img = im }, desc = "صورة") }
            }
        }
        if (owner) Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(cBar).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T("إحصاءات القناة", 15.sp, FontWeight.ExtraBold, cMut)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(subs.toString() to "المشتركون", posts.size.toString() to "المنشورات", posts.sumOf { it.o.optJSONObject("vw")?.length() ?: 0 }.toString() to "المشاهدات").forEach { (n, l) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).border(1.dp, cLine, RoundedCornerShape(14.dp)).padding(14.dp)) { T(n, 20.sp, FontWeight.ExtraBold, cTx); T(l, 13.sp, FontWeight.SemiBold, cMut) }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(cBar).padding(horizontal = 16.dp, vertical = 8.dp)) {
            @Composable fun R2(t: String, i: androidx.compose.ui.graphics.vector.ImageVector, sub: String = "", click: () -> Unit) {
                Row(Modifier.fillMaxWidth().clickable { click() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { IcoC(i, 22, cMut); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { T(t, 16.sp, FontWeight.Bold, cTx); if (sub.isNotEmpty()) T(sub, 12.5.sp, FontWeight.SemiBold, cMut) } }
            }
            if (member && !owner) R2("الإشعارات", Ic.bell, if (muted) "مكتومة" else "مفعّلة") { toggleMute() }
            if (owner) R2("إعدادات القناة", Ic.gear, "الاسم، الصورة، التفاعلات، التعليقات") { editing = true }
            if (slug.isNotEmpty()) R2("رابط القناة", Ic.link, "c.m/$slug") { MediaDl.share(c, "c.m/$slug") }
        }
        if (owner) Row(Modifier.fillMaxWidth().padding(top = 10.dp).background(cBar).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(a.uid, a.name, 44.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T("أنت", 16.sp, FontWeight.ExtraBold, cTx); T("مالك القناة", 12.5.sp, FontWeight.SemiBold, cMut) }
            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(cAcc.copy(alpha = .18f)).padding(horizontal = 10.dp, vertical = 4.dp)) { T("المالك", 12.sp, FontWeight.ExtraBold, cAcc) }
        }
    }
    }
    if (attach) FormSheet("إرسال", { attach = false }) {
        @Composable fun Tile(m: Modifier, t: String, i: androidx.compose.ui.graphics.vector.ImageVector, col: Color, go: () -> Unit) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = m.clickable { attach = false; go() }) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { Icon(i, null, tint = col, modifier = Modifier.size(28.dp)) }
                Spacer(Modifier.height(6.dp)); T(t, 13.sp, FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Tile(Modifier.weight(1f), "المعرض", Ic.image, Color(0xFF4DA3FF)) { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            Tile(Modifier.weight(1f), "فيديو", Ic.video, Color(0xFFFFC857)) { vidPick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.VideoOnly)) }
            Tile(Modifier.weight(1f), "ملف", Ic.file, Color(0xFF7C6BFF)) { filePick.launch(arrayOf("*/*")) }
            Tile(Modifier.weight(1f), "استطلاع", Ic.poll, Color(0xFFFFC857)) { pollForm = true }
        }
    }
    if (pollForm) PollForm({ pollForm = false }) { q, o -> pollForm = false; publish("", q = q, opts = o) }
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
