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

@Composable
fun ChannelPage(a: Account, id: String, title: String, back: () -> Unit) {
    val p = P; val c = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    val ch = Store.recs.firstOrNull { it.id == id && it.k == "ch" }
    LaunchedEffect(id) { while (true) { delay(5000); if (withContext(Dispatchers.IO) { Store.refreshRecs(c) }) tick++ } }
    tick.let { }
    val posts = Store.recs.filter { it.k == "cp" && it.s("ch") == id }.sortedBy { it.ts }
    val owner = ch != null && isOwner(ch, a)
    var member by remember(ch) { mutableStateOf(ch != null && isMember(ch, a)) }
    val list = rememberLazyListState()
    LaunchedEffect(posts.size) { if (posts.isNotEmpty()) list.scrollToItem(posts.lastIndex) }
    var text by remember { mutableStateOf(""); }; var err by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle(back); Spacer(Modifier.width(10.dp))
            Glass(Modifier.weight(1f), radius = 24.dp, pad = 10.dp) {
                T(title, 16.5.sp, FontWeight.ExtraBold, lines = 1)
                val n = ch?.o?.optJSONObject("m")?.length() ?: 0
                T("$n مشترك" + (ch?.s("on")?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""), 12.5.sp, FontWeight.SemiBold, p.tx2, lines = 1)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (posts.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).padding(horizontal = 16.dp, vertical = 8.dp)) { T(ch?.s("cd")?.ifEmpty { null } ?: "لا توجد منشورات بعد", 14.sp, FontWeight.SemiBold, p.tx2) }
            } else LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(posts, key = { it.id }) { r ->
                    Glass(Modifier.fillMaxWidth(), pad = 0.dp) {
                        val img = r.s("img").ifEmpty { r.o.optJSONObject("md")?.optString("d") ?: "" }
                        if (img.startsWith("data:image") || img.startsWith("http")) NetImage(img, Modifier.fillMaxWidth().heightIn(max = 320.dp), crop = false)
                        Column(Modifier.padding(14.dp)) {
                            val t = r.s("t").ifEmpty { r.s("q") }
                            if (t.isNotEmpty()) T(t, 15.5.sp, FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(fmtDate(r.ts), 12.sp, FontWeight.SemiBold, p.tx3, Modifier.weight(1f))
                                if (owner) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
                            }
                        }
                    }
                }
            }
        }
        if (err.isNotEmpty()) T(err, 13.sp, FontWeight.Bold, p.acc, Modifier.padding(horizontal = 18.dp))
        if (owner) Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val sh = RoundedCornerShape(26.dp)
            Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(sh).background(p.gl2).border(1.dp, p.glb, sh).padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) T("اكتب منشوراً للقناة...", 15.sp, FontWeight.SemiBold, p.tx3)
                BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 6, cursorBrush = SolidColor(p.acc),
                    textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = p.tx))
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(52.dp).clip(CircleShape).background(p.accB).clickable {
                val t = text.trim(); if (t.isEmpty()) return@clickable
                text = ""; val pid = System.currentTimeMillis()
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { Store.addRec(c, JSONObject().put("id", pid).put("k", "cp").put("ch", ch!!.o.opt("id")).put("ts", pid).put("t", t)) }
                    if (!ok) { text = t; err = "ما انتشر المنشور، حاول مرة ثانية" } else { err = ""; tick++ }
                }
            }, contentAlignment = Alignment.Center) { Icon(Ic.send, "نشر", tint = Color.White, modifier = Modifier.size(22.dp)) }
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
}
