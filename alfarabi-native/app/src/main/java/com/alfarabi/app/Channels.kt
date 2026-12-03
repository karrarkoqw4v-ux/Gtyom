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
fun isOwner(ch: Rec, a: Account) = ch.s("o") == a.uid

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
    val posts = Store.recs.filter { it.k == "cp" && it.s("ch") == id }.sortedBy { it.ts }
    val owner = ch != null && (isOwner(ch, a) || (isSys(ch) && a.role == "admin"))
    var member by remember(ch) { mutableStateOf(ch != null && (isMember(ch, a) || isSys(ch) || (a.role == "student" && a.grade.isNotEmpty() && ch.s("gr") == a.grade))) }
    val list = rememberLazyListState()
    LaunchedEffect(posts.size) { if (posts.isNotEmpty()) list.scrollToItem(posts.lastIndex) }
    /* تسجيل المشاهدة مثل الويب: vw/u<uid> */
    LaunchedEffect(posts.size) {
        val key = "u" + Net.okKey(a.uid)
        withContext(Dispatchers.IO) { posts.filter { it.o.optJSONObject("vw")?.has(key) != true }.takeLast(15).forEach { r -> if (Store.setRec(c, r.id, "vw/$key", "1")) (r.o.optJSONObject("vw") ?: JSONObject().also { r.o.put("vw", it) }).put(key, 1) } }
    }
    var text by remember { mutableStateOf("") }; var err by remember { mutableStateOf("") }; var img by remember { mutableStateOf("") }
    var comments by remember { mutableStateOf<Rec?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { img = withContext(Dispatchers.IO) { Media.imageData(c, uri, 1280, 80) } ?: ""; if (img.isEmpty()) err = "تعذّر قراءة الصورة" }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle(back); Spacer(Modifier.width(10.dp))
            Glass(Modifier.weight(1f), radius = 24.dp, pad = 8.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(ch?.s("img") ?: "", title, 42.dp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        T(title, 16.5.sp, FontWeight.ExtraBold, lines = 1)
                        val n = ch?.o?.optJSONObject("m")?.length() ?: 0
                        T("$n مشترك" + (ch?.s("on")?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""), 12.5.sp, FontWeight.SemiBold, p.tx2, lines = 1)
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (posts.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).padding(horizontal = 16.dp, vertical = 8.dp)) { T(ch?.s("cd")?.ifEmpty { null } ?: "لا توجد منشورات بعد", 14.sp, FontWeight.SemiBold, p.tx2) }
            } else LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(posts, key = { it.id }) { r ->
                    var rx by remember(r.id, tick) { mutableStateOf(r.o.optJSONObject("rx")) }
                    Glass(Modifier.fillMaxWidth(), pad = 0.dp) {
                        PostMedia(r.o)
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            val t = r.s("t")
                            if (t.isNotEmpty()) MoreText(t)
                            if (r.s("q").isNotEmpty()) ChannelPoll(a, r, member)
                            Reactions(RX, rx, a.uid, member && ch != null) { v ->
                                val key = "u" + Net.okKey(a.uid)
                                val nx = JSONObject((rx ?: JSONObject()).toString()); if (v == null) nx.remove(key) else nx.put(key, v); rx = nx; r.o.put("rx", nx)
                                scope.launch { if (!withContext(Dispatchers.IO) { Store.setRec(c, r.id, "rx/$key", v?.toString() ?: "null") }) err = "ما انحفظ التفاعل" }
                            }
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                T(ago(r.ts), 12.5.sp, FontWeight.SemiBold, p.tx3, lines = 1)
                                Spacer(Modifier.width(10.dp)); Icon(Ic.eye, null, tint = p.tx3, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                                T((r.o.optJSONObject("vw")?.length() ?: 0).toString() + " مشاهدة", 12.5.sp, FontWeight.SemiBold, p.tx3, lines = 1)
                                Spacer(Modifier.weight(1f))
                                if (owner) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                            }
                            Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(1.dp).background(p.sep))
                            val nc = Store.recs.count { it.k == "cc" && it.s("cp") == r.id && it.s("ch") == id }
                            Row(Modifier.fillMaxWidth()) {
                                Row(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable { comments = r }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Ic.chat, null, tint = p.tx2, modifier = Modifier.size(21.dp)); Spacer(Modifier.width(6.dp)); T(if (nc > 0) "$nc تعليق" else "تعليق", 14.5.sp, FontWeight.ExtraBold, p.tx2, lines = 1, lh = 18.sp)
                                }
                                Row(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable { MediaDl.share(c, (title + "\n\n" + t).trim()) }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Ic.share, null, tint = p.tx2, modifier = Modifier.size(21.dp)); Spacer(Modifier.width(6.dp)); T("مشاركة", 14.5.sp, FontWeight.ExtraBold, p.tx2, lines = 1, lh = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (err.isNotEmpty()) T(err, 13.sp, FontWeight.Bold, p.acc, Modifier.padding(horizontal = 18.dp))
        if (owner) {
            if (img.isNotEmpty()) Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                NetImage(img, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))); Spacer(Modifier.width(8.dp))
                T("إزالة الصورة", 14.sp, FontWeight.Bold, p.acc, Modifier.clickable { img = "" }.padding(6.dp))
            }
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(p.gl2).border(1.dp, p.glb, CircleShape).clickable {
                    picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, contentAlignment = Alignment.Center) { Icon(Ic.image, "صورة", tint = p.tx, modifier = Modifier.size(21.dp)) }
                Spacer(Modifier.width(8.dp))
                val sh = RoundedCornerShape(26.dp)
                Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) T("اكتب منشوراً للقناة...", 15.sp, FontWeight.SemiBold, p.tx3)
                    BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 6, cursorBrush = SolidColor(p.acc),
                        textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(52.dp).clip(CircleShape).background(p.accB).clickable {
                    val t = text.trim(); val im = img; if (t.isEmpty() && im.isEmpty()) return@clickable
                    text = ""; img = ""; val pid = System.currentTimeMillis()
                    scope.launch {
                        err = "جاري النشر..."
                        val j = JSONObject().put("id", pid).put("k", "cp").put("ch", ch!!.o.opt("id")).put("ts", pid).put("t", t); if (im.isNotEmpty()) j.put("img", im)
                        val ok = withContext(Dispatchers.IO) { Store.addRec(c, j) }
                        if (!ok) { text = t; img = im; err = "ما انتشر المنشور، حاول مرة ثانية" } else {
                            err = ""; tick++
                        }
                    }
                }, contentAlignment = Alignment.Center) { Icon(Ic.send, "نشر", tint = Color.White, modifier = Modifier.size(22.dp)) }
            }
        } else if (ch != null && !member) Box(Modifier.fillMaxWidth().padding(12.dp)) {
            PrimaryBtn("انضمام للقناة") {
                scope.launch {
                    if (withContext(Dispatchers.IO) { Store.setRec(c, id, "m/u" + Net.okKey(a.uid), JSONObject.quote(a.uid)) }) {
                        ch.o.optJSONObject("m")?.put("u" + Net.okKey(a.uid), a.uid) ?: ch.o.put("m", JSONObject().put("u" + Net.okKey(a.uid), a.uid)); member = true
                    } else err = "تعذّر الانضمام"
                }
            }
        }
    }
    comments?.let { r -> if (ch != null) ChannelComments(a, ch, r) { comments = null; tick++ } }
}

/** استطلاع داخل منشور القناة: q + o[] + vt{u<uid>: رقم} */
@Composable
fun ChannelPoll(a: Account, r: Rec, canVote: Boolean) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var vt by remember(r.id) { mutableStateOf(r.o.optJSONObject("vt") ?: JSONObject()) }
    val opts = Net.list(r.o.opt("o")).map { if (it is JSONObject) it.optString("t") else it.toString() }
    val key = "u" + Net.okKey(a.uid); val mine = if (vt.has(key)) vt.optInt(key) else -1
    val tot = vt.length()
    T("📊 " + r.s("q"), 16.sp, FontWeight.ExtraBold)
    T("$tot صوت", 12.sp, FontWeight.SemiBold, p.tx2)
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
