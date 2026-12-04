package com.alfarabi.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/* ===================== الروابط: أي رابط بأي مكان ينفتح بمتصفح الجهاز، ورابط قناة المدرس يفتح القناة داخل التطبيق ===================== */
object Links {
    private val RX = Regex("(https?://[^\\s<>\"'،]+)|((?<![\\w/@.])(?:www\\.[a-z0-9-]+(?:\\.[a-z0-9-]+)+|[a-z0-9-]+\\.(?:com|net|org|iq|edu|gov|io|me|tv|info|app|dev|co|ly|gl|be)(?![a-z0-9]))(?:/[^\\s<>\"'،]*)?)|((?<![\\w/.@])[nc]\\.m/[A-Za-z][A-Za-z0-9_]{2,29})", RegexOption.IGNORE_CASE)

    /** كل الروابط بالنص مع مواقعها */
    fun find(t: String): List<Pair<IntRange, String>> = RX.findAll(t).mapNotNull { m ->
        val raw = m.value; val clean = raw.trimEnd(')', '.', ',', ';', '!', '؟', '،', ':')
        if (clean.length < 4) null else (m.range.first until m.range.first + clean.length) to clean
    }.toList()

    fun has(t: String) = RX.containsMatchIn(t)

    /** قناة من رابط n.m/اسم أو c.m/اسم أو c.php?id= */
    fun channelOf(u: String): String? {
        val slug = Regex("^[nc]\\.m/([A-Za-z0-9_]+)$", RegexOption.IGNORE_CASE).find(u.trim())?.groupValues?.get(1)?.lowercase()
        if (slug != null) return Store.recs.firstOrNull { it.k == "ch" && it.s("s").lowercase() == slug }?.id ?: ""
        val id = Regex("c\\.php\\?id=([A-Za-z0-9_-]+)").find(u)?.groupValues?.get(1)
        if (id != null) return Store.recs.firstOrNull { it.k == "ch" && it.id == id }?.id ?: id
        return null
    }

    fun open(c: Context, u: String) {
        val ch = channelOf(u)
        if (ch != null) {
            if (ch.isEmpty()) { android.widget.Toast.makeText(c, "لم يتم العثور على قناة بهذا الاسم", android.widget.Toast.LENGTH_SHORT).show(); return }
            AppState.open = "link" to "chan:$ch"; return
        }
        val url = if (u.startsWith("http://", true) || u.startsWith("https://", true)) u else "https://$u"
        try { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Throwable) { android.widget.Toast.makeText(c, "ما يوجد متصفح لفتح الرابط", android.widget.Toast.LENGTH_SHORT).show() }
    }

    fun dial(c: Context, ph: String) { try { c.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph.filter { it.isDigit() || it == '+' })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {} }
}

/** نص بروابط قابلة للضغط (نفس خط التطبيق والإيموجي)، ويدعم الضغطة المطوّلة للفقاعة */
@Composable
fun LinkText(text: String, size: TextUnit = 15.sp, w: FontWeight = FontWeight.SemiBold, color: Color = P.tx, modifier: Modifier = Modifier,
             link: Color = Color(0xFF2E8BFF), big: Boolean = false, lines: Int = Int.MAX_VALUE, align: TextAlign? = null,
             onLong: (() -> Unit)? = null, onTap: (() -> Unit)? = null, lh: Float = 1.6f, onLayout: ((TextLayoutResult) -> Unit)? = null) {
    val links = remember(text) { Links.find(text) }
    if (links.isEmpty() && onLong == null && onTap == null && onLayout == null) { T(text, size, w, color, modifier, align, lines, big = big); return }
    if (links.isEmpty() && big && Emoji.only(text)) {
        T(text, size, w, color, modifier.pointerInput(text) { detectTapGestures(onLongPress = { onLong?.invoke() }, onTap = { onTap?.invoke() }) }, align, lines, big = true); return
    }
    val c = LocalContext.current
    val ann = remember(text, link) {
        val base = if (Emoji.has(text)) Emoji.styled(text, size * 1.2f) else AnnotatedString(text)
        AnnotatedString.Builder(base).apply {
            links.forEach { (r, u) -> if (r.last < base.length) { addStyle(SpanStyle(color = link, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Bold), r.first, r.last + 1); addStringAnnotation("url", u, r.first, r.last + 1) } }
        }.toAnnotatedString()
    }
    var lay by remember { mutableStateOf<TextLayoutResult?>(null) }
    val st = TextStyle(fontFamily = Cairo, fontWeight = w, fontSize = size, lineHeight = size * lh,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(emojiSupportMatch = androidx.compose.ui.text.EmojiSupportMatch.None))
    Text(ann, modifier.pointerInput(ann) {
        detectTapGestures(onLongPress = { onLong?.invoke() }, onTap = { pos ->
            val l = lay; val off = l?.getOffsetForPosition(pos) ?: -1
            val hit = if (off >= 0) ann.getStringAnnotations("url", off, off).firstOrNull() else null
            if (hit != null) Links.open(c, hit.item) else onTap?.invoke()
        })
    }, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis, textAlign = align, style = st, onTextLayout = { lay = it; onLayout?.invoke(it) })
}

/* ===================== معلومات الكروب ===================== */
object GroupMeta {
    fun of(g: String): JSONObject = Store.school?.groupInfo?.get(g) ?: JSONObject()
    fun desc(g: String) = of(g).optString("desc")
    fun phones(g: String): List<Pair<String, String>> = Net.list(of(g).opt("phones")).mapNotNull { (it as? JSONObject)?.let { x -> x.optString("t") to x.optString("v") }?.takeIf { p -> p.second.isNotBlank() } }
    fun links(g: String): List<Pair<String, String>> = Net.list(of(g).opt("links")).mapNotNull { (it as? JSONObject)?.let { x -> x.optString("t") to x.optString("u") }?.takeIf { p -> p.second.isNotBlank() } }
    fun members(g0: String): Int { val g = if (isELearn(g0)) eGrade(g0) else g0; return (Store.school?.students?.count { Match.gradeEq(it.grade, g) } ?: 0) + (Store.school?.teachers?.count { t -> t.grade.contains(g) } ?: 0) }
}

@Composable
fun GroupInfoPage(a: Account, g: String, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current; val p = P
    var msgs by remember { mutableStateOf<List<Msg>?>(null) }
    LaunchedEffect(g) {
        ChatApi.cached(c, g)?.let { msgs = ChatApi.parseAll(it) }
        withContext(Dispatchers.IO) { ChatApi.loadRaw(c, g, 300) }?.let { msgs = ChatApi.parseAll(it) }
        if (msgs == null) msgs = emptyList()
    }
    val name = ChatApi.roomName(g); val img = ChatApi.groupImg(g)
    val desc = GroupMeta.desc(g); val phones = GroupMeta.phones(g); val glinks = GroupMeta.links(g)
    val all = msgs ?: emptyList()
    val media = all.filter { !it.deleted && it.img.isNotEmpty() }.reversed()
    val chatLinks = all.filter { !it.deleted && it.text.isNotEmpty() }.flatMap { m -> Links.find(m.text).map { it.second to m } }.reversed()
    val posts = all.filter { !it.deleted && (it.role == "teacher" || it.role == "admin") && (it.text.length > 1 || it.poll || it.img.isNotEmpty()) }.reversed()
    var tab by remember { mutableStateOf("m") }
    Scroll {
        Row { BackCircle(back); Spacer(Modifier.weight(1f)); if (a.role == "admin") { Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(50)).clickable { nav.go(Route("gmem", g, name)) }.padding(horizontal = 16.dp, vertical = 9.dp)) { T("إدارة الأعضاء", 14.sp, FontWeight.ExtraBold, p.acc) }; Spacer(Modifier.width(8.dp)); Box(Modifier.clip(RoundedCornerShape(50)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(50)).clickable { nav.go(Route("gedit", g, name)) }.padding(horizontal = 16.dp, vertical = 9.dp)) { T("تعديل", 14.sp, FontWeight.ExtraBold, p.acc) } } }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(118.dp).shadow(14.dp, CircleShape).clip(CircleShape).clickable(enabled = img.isNotEmpty()) { Viewer.img = img }) { Avatar(img, name, 118.dp) }
            Spacer(Modifier.height(12.dp))
            T(name, 24.sp, FontWeight.ExtraBold, align = TextAlign.Center)
            T("كروب · " + cnt(GroupMeta.members(g), "عضو", "أعضاء"), 14.sp, FontWeight.SemiBold, p.tx2)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickAct(Ic.chat, "المحادثة", Modifier.weight(1f)) { back() }
            QuickAct(Ic.image, "الوسائط", Modifier.weight(1f)) { tab = "m" }
            QuickAct(Ic.link, "الروابط", Modifier.weight(1f)) { tab = "l" }
        }
        Glass(Modifier.fillMaxWidth(), pad = 16.dp) {
            T("الوصف", 13.sp, FontWeight.ExtraBold, p.acc)
            if (desc.isNotBlank()) LinkText(desc, 15.5.sp, FontWeight.SemiBold) else T("لا يوجد وصف للكروب", 14.5.sp, FontWeight.SemiBold, p.tx3)
        }
        if (phones.isNotEmpty() || glinks.isNotEmpty()) ListCard(
            phones.mapIndexed { i, (t, v) -> Row3(v, Ic.phone, 2, t.ifBlank { "رقم الكروب" }, trailing = { T("اتصال", 13.5.sp, FontWeight.ExtraBold, p.acc) }) { Links.dial(c, v) } } +
            glinks.mapIndexed { i, (t, u) -> Row3(t.ifBlank { u }, Ic.link, i + 3, u, trailing = { Icon(Ic.share, null, tint = p.tx3, modifier = Modifier.size(18.dp)) }) { Links.open(c, u) } })
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.gl2).padding(4.dp)) {
            listOf("m" to "الوسائط (${media.size})", "l" to "الروابط (${chatLinks.size + glinks.size})", "p" to "المنشورات (${posts.size})").forEach { (k, l) ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).then(if (tab == k) Modifier.background(p.accB) else Modifier).clickable { tab = k }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    T(l, 13.sp, FontWeight.ExtraBold, if (tab == k) Color.White else p.tx2, lines = 1)
                }
            }
        }
        when {
            msgs == null -> Empty("جاري التحميل...")
            tab == "m" -> if (media.isEmpty()) Empty("لا توجد صور بالكروب بعد") else media.take(90).chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { m -> NetImage(m.img, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).clickable { Viewer.img = m.img }, desc = "صورة") }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            tab == "l" -> if (chatLinks.isEmpty() && glinks.isEmpty()) Empty("لا توجد روابط بعد") else ListCard(
                glinks.mapIndexed { i, (t, u) -> Row3(t.ifBlank { u }, Ic.link, i, "رابط الكروب · $u") { Links.open(c, u) } } +
                chatLinks.take(60).mapIndexed { i, (u, m) -> Row3(u, Ic.link, i + 1, m.name + " · " + ago(m.ts)) { Links.open(c, u) } })
            else -> if (posts.isEmpty()) Empty("لا توجد منشورات من المدرّسين والإدارة بعد") else posts.take(40).forEach { m ->
                Glass(Modifier.fillMaxWidth(), pad = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(m.uid, m.name, 38.dp, admin = m.role == "admin"); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { T(m.name + roleTag(m.role), 14.5.sp, FontWeight.ExtraBold, lines = 1); T(ago(m.ts), 12.sp, FontWeight.SemiBold, p.tx3) }
                    }
                    if (m.img.isNotEmpty()) { Spacer(Modifier.height(8.dp)); NetImage(m.img, Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(16.dp)).clickable { Viewer.img = m.img }, crop = false, desc = "صورة") }
                    if (m.poll) T("📊 " + m.q, 15.sp, FontWeight.ExtraBold)
                    if (m.text.isNotEmpty()) { Spacer(Modifier.height(6.dp)); LinkText(m.text, 15.sp) }
                }
            }
        }
    }
}

@Composable
private fun QuickAct(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val p = P
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(18.dp)).clickable { onClick() }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = p.acc, modifier = Modifier.size(22.dp)); Spacer(Modifier.height(4.dp)); T(label, 13.sp, FontWeight.ExtraBold)
    }
}

/* ===================== تعديل الكروب (الإدارة): الصورة والاسم والوصف والأرقام والروابط ===================== */
@Composable
fun GroupEditPage(g: String, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    val meta = remember(g) { GroupMeta.of(g) }
    var name by remember { mutableStateOf(ChatApi.roomName(g)) }
    var desc by remember { mutableStateOf(meta.optString("desc")) }
    var img by remember { mutableStateOf(ChatApi.groupImg(g)) }
    val phones = remember { mutableStateListOf<Pair<String, String>>().apply { addAll(GroupMeta.phones(g)) } }
    val links = remember { mutableStateListOf<Pair<String, String>>().apply { addAll(GroupMeta.links(g)) } }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var newImg by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { msg = "جاري تجهيز الصورة..."; val d = withContext(Dispatchers.IO) { Media.imageData(c, uri, 500, 78) }; if (d != null) { newImg = d; img = d; msg = "" } else msg = "تعذّر قراءة الصورة" }
    }
    Scroll {
        PageHead("تعديل الكروب", gradeName(g).ifEmpty { name }, back)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(Modifier.size(112.dp).clip(CircleShape).clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Avatar(img, name, 112.dp) }
                Box(Modifier.size(36.dp).clip(CircleShape).background(p.accB).border(3.dp, p.gl, CircleShape), contentAlignment = Alignment.Center) { Icon(Ic.image, null, tint = Color.White, modifier = Modifier.size(17.dp)) }
            }
            T("اضغط على الصورة حتى تغيّرها", 13.sp, FontWeight.SemiBold, p.tx3)
        }
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("الاسم والوصف", 15.sp, FontWeight.ExtraBold)
                Field(name, { name = it.take(40) }, "اسم الكروب", Ic.users)
                Area(desc, { desc = it.take(600) }, "وصف الكروب (يظهر للطلاب، والروابط بيه تنضغط)")
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("أرقام التواصل", 15.sp, FontWeight.ExtraBold)
                phones.forEachIndexed { i, (t, v) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Field(v, { phones[i] = t to it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(18) }, "رقم الهاتف", Ic.phone, kb = androidx.compose.ui.text.input.KeyboardType.Phone)
                            Field(t, { phones[i] = it.take(30) to v }, "اسم الرقم (مثلاً: مرشد الصف)", Ic.user)
                        }
                        DelIcon { phones.removeAt(i) }
                    }
                }
                if (phones.size < 6) ChipFill("+ إضافة رقم", false) { phones.add("" to "") }
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("الروابط", 15.sp, FontWeight.ExtraBold)
                links.forEachIndexed { i, (t, u) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Field(u, { links[i] = t to it.trim().take(300) }, "الرابط (https://...)", Ic.link, kb = androidx.compose.ui.text.input.KeyboardType.Uri)
                            Field(t, { links[i] = it.take(40) to u }, "عنوان الرابط", Ic.edit)
                        }
                        DelIcon { links.removeAt(i) }
                    }
                }
                if (links.size < 10) ChipFill("+ إضافة رابط", false) { links.add("" to "") }
            }
        }
        Msg(msg, msg.startsWith("تم"))
        PrimaryBtn("حفظ التعديلات", busy = busy) {
            if (name.isBlank()) { msg = "اكتب اسم الكروب"; return@PrimaryBtn }
            busy = true; msg = ""
            scope.launch {
                val ph = JSONArray(phones.filter { it.second.isNotBlank() }.map { JSONObject().put("t", it.first.trim()).put("v", it.second.trim()) })
                val lk = JSONArray(links.filter { it.second.isNotBlank() }.map { JSONObject().put("t", it.first.trim()).put("u", it.second.trim()) })
                val ok = withContext(Dispatchers.IO) {
                    val base = (if (isELearn(g)) "school/elearn/" else "school/groups/") + Net.okKey(g)
                    Net.put(c, "$base/name", Net.str(name.trim())) && Net.put(c, "$base/desc", Net.str(desc.trim())) &&
                        Net.put(c, "$base/phones", ph.toString()) && Net.put(c, "$base/links", lk.toString()) &&
                        (newImg?.let { Net.put(c, "$base/img", Net.str(it)) } ?: true)
                }
                if (ok) withContext(Dispatchers.IO) { Store.refreshSchool(c) }
                busy = false; msg = if (ok) "تم حفظ معلومات الكروب ✓" else "ما انحفظ، تأكد من الإنترنت"
            }
        }
    }
}

/** نص الرسالة مع الوقت بنفس سطره الأخير إذا يكفي المكان (مثل تيليجرام)، وإلا ينزل تحته */
@Composable
fun TextWithMeta(text: @Composable ((TextLayoutResult) -> Unit) -> Unit, meta: @Composable () -> Unit) {
    val holder = remember { arrayOfNulls<TextLayoutResult>(1) }
    androidx.compose.ui.layout.Layout(content = { text { holder[0] = it }; meta() }) { ms, cs ->
        val tp = ms[0].measure(cs.copy(minWidth = 0)); val mp = ms[1].measure(androidx.compose.ui.unit.Constraints())
        val lay = holder[0]
        val lastW = lay?.let { val l = it.lineCount - 1; kotlin.math.ceil(it.getLineRight(l) - it.getLineLeft(l)).toInt() } ?: tp.width
        val gap = 10.dp.roundToPx()
        val inline = lastW + gap + mp.width <= cs.maxWidth
        val w = (if (inline) maxOf(tp.width, lastW + gap + mp.width) else maxOf(tp.width, mp.width)).coerceAtLeast(cs.minWidth).coerceAtMost(cs.maxWidth)
        val h = if (inline) maxOf(tp.height, mp.height) else tp.height + mp.height
        layout(w, h) {
            tp.placeRelative(0, 0)
            mp.placeRelative(w - mp.width, h - mp.height)
        }
    }
}

/* ===================== ملف المستخدم: المستوى والمراسلة ومشاركة الحساب ===================== */
val LVF = mapOf(5 to ("متفوق ⭐" to Color(0xFF16A36A)), 4 to ("شاطر 👏" to Color(0xFF2E8BC0)), 3 to ("جيد" to Color(0xFF6C63D9)), 2 to ("متوسط" to Color(0xFFD9822B)), 1 to ("كسول" to Color(0xFFC0392B)))

@Composable
fun UserProfilePage(a: Account, uid: String, name0: String, nav: Nav, back: () -> Unit) {
    val c = LocalContext.current; val p = P; val scope = rememberCoroutineScope()
    var acc by remember { mutableStateOf<JSONObject?>(null) }
    var share by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf("") }
    LaunchedEffect(uid) { acc = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "accounts/a" + Net.okKey(uid))) } ?: JSONObject() }
    val o = acc
    val name = o?.optString("name")?.ifBlank { null } ?: name0
    val role = o?.optString("role") ?: ""
    val grade = o?.optString("grade")?.ifBlank { null } ?: Store.school?.students?.firstOrNull { Match.same(it.name, name) }?.grade ?: ""
    val evs = Store.recs.filter { it.k == "ev" && Match.same(name, it.s("n")) }
    val lv = if (evs.isEmpty()) 0 else Math.round(evs.map { it.o.optInt("lv") }.filter { it in 1..5 }.ifEmpty { listOf(0) }.average()).toInt()
    Scroll {
        Row { BackCircle(back) }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.shadow(14.dp, CircleShape).clip(CircleShape)) { UserAvatar(uid, name, 112.dp, admin = role == "admin") }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(name, 24.sp, FontWeight.ExtraBold, align = TextAlign.Center, modifier = Modifier.weight(1f, false))
                if (role == "admin" || (role == "teacher" && isVer(name))) { Spacer(Modifier.width(8.dp)); VBadge(22.dp) }
            }
            T(listOf(when (role) { "student" -> "طالب"; "teacher" -> "مدرّس" + (o?.optString("subject")?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""); "parent" -> "ولي أمر"; "admin" -> "إدارة المدرسة"; else -> if (o == null) "جاري التحميل..." else "" }, gradeName(grade)).filter { it.isNotEmpty() }.joinToString(" · "), 14.5.sp, FontWeight.SemiBold, p.tx2, align = TextAlign.Center)
        }
        if (role == "student" || (role.isEmpty() && grade.isNotEmpty())) Glass(Modifier.fillMaxWidth(), pad = 18.dp) {
            T("المستوى بالمدرسة", 13.sp, FontWeight.ExtraBold, p.acc)
            val l = LVF[lv]
            if (l == null) T("لم يتم تقييم الطالب بعد", 15.sp, FontWeight.SemiBold, p.tx3)
            else Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(l.second.copy(alpha = .15f)).padding(horizontal = 16.dp, vertical = 6.dp)) { T(l.first, 18.sp, FontWeight.ExtraBold, l.second) }
                Spacer(Modifier.width(10.dp)); T("حسب ${evs.size} تقييم من المدرّسين", 13.sp, FontWeight.SemiBold, p.tx2)
            }
        }
        /* أزرار الملف: نفس الحجم والشكل (مثل تيليجرام) */
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val dmk = ChatApi.dmKey(a, uid)
            if (uid != a.uid) ProfAct(Ic.chat, "مراسلة", true, Modifier.weight(1f)) { nav.go(Route("room", dmk, name)) }
            if (uid != a.uid && Call.canCall(dmk, a)) ProfAct(Ic.phone, "اتصال", false, Modifier.weight(1f)) { Call.start(c, dmk, name, uid) }
            ProfAct(Ic.share, "مشاركة الحساب", false, Modifier.weight(1f)) { share = true }
        }
        Msg(msg, msg.startsWith("تم"))
    }
    if (share) FormSheet("مشاركة حساب $name", { share = false }) {
        val rooms = myRooms(a).filter { it != "d" && (it != "p" || a.role != "student") }
        ListCard(rooms.mapIndexed { i, g -> Row3(ChatApi.roomName(g), Ic.users, i, "إرسال للكروب", img = ChatApi.groupImg(g)) {
            share = false; scope.launch { val ok = withContext(Dispatchers.IO) { ChatApi.send(c, g, a, "👤 $name", pf = JSONObject().put("u", uid).put("n", name).put("g", grade).put("r", role)) } != null; msg = if (ok) "تم إرسال الحساب للكروب ✓" else "ما انرسل، تأكد من الإنترنت" }
        } } + listOf(Row3("خارج التطبيق", Ic.share, 7, "واتساب، تيليجرام...") { share = false; MediaDl.share(c, "$name — " + listOf(if (role == "teacher") "مدرّس" else "طالب", gradeName(grade)).filter { it.isNotEmpty() }.joinToString(" · ") + "\nثانوية الفارابي الأهلية للبنين") }))
    }
}

@Composable
private fun ProfAct(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, main: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(20.dp)
    Column(modifier.fillMaxHeight().clip(sh).then(if (main) Modifier.background(p.accB) else Modifier.background(p.gl2).border(1.dp, p.glb, sh)).clickable { onClick() }.padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, label, tint = if (main) Color.White else p.acc, modifier = Modifier.size(24.dp)); Spacer(Modifier.height(6.dp))
        T(label, 14.sp, FontWeight.ExtraBold, if (main) Color.White else p.tx, lines = 1)
    }
}

/* ===================== شنو الجديد: يطلع مرة وحدة بعد كل تحديث حتى يبين إن التحديث وصل ===================== */
@Composable
fun WhatsNew() {
    val c = LocalContext.current
    val ver = remember { appVersion(c) }
    var show by remember { mutableStateOf(!ver.startsWith("6.0.0") && Store.prefs(c).getString("seen_ver", "") != ver) }
    if (!show) return
    fun close() { Store.prefs(c).edit().putString("seen_ver", ver).apply(); show = false }
    FormSheet("تم التحديث ✓ نسخة " + ver.removeSuffix("-native"), { close() }) {
        listOf("🏷️ اسم التطبيق صار «تعليم الفارابي»", "🏫 صفحة المدرسة بتصميم جديد مثل فيسبوك: غلاف، صورة، تفاصيل، صور ومنشورات. وزر «المدرسة» صار بالشريط السفلي بدل «الملازم» (الملازم بالمزيد)", "💾 الإدارة: «النسخة الاحتياطية» تحفظ بيانات المدرسة بملف", "☑️ شارة التوثيق الزرقاء جنب أسماء المدرسين الموثّقين والإدارة", "🗓️ التاريخ بالأشهر العراقية (كانون الأول) والأرقام والوقت موحّدة", "✍️ تصحيح كتابة الأعداد: 3 أعضاء، 5 مشتركين، 4 تعليقات", "📅 «حصص اليوم» يكتب عطلة بدل حرف x بأيام العطلة", "🛡️ الإدارة: صفحة «قنوات المواد» للتوثيق والإيقاف المؤقت والحذف", "📢 تصميم جديد للقنوات: غلاف، تبويبات (المنشورات، الوسائط، الروابط)، وزر الإشعارات", "⚙️ المدرس يعدّل قناته: الصورة والاسم والوصف وتشغيل التعليقات والتفاعلات أو إطفاؤها", "📞 مكالمة صوتية بالمحادثات الخاصة", "👤 اضغط على اسم الطالب بالكروب حتى تشوف ملفه ومستواه", "↩️ الرد على أي رسالة (اسحبها أو اضغط عليها مطوّلاً)",
            "🔗 الروابط تنفتح بالضغط عليها", "ℹ️ اضغط على اسم الكروب فوق حتى تشوف معلومات الكروب", "🎤 البصمة بالكروبات صارت للإدارة والمدرسين فقط",
            "🛠️ تصليح الطلوع من التطبيق عند إرسال رسالة").forEach { T(it, 15.sp, FontWeight.SemiBold) }
        PrimaryBtn("تمام") { close() }
    }
}

/* ===================== شارة التوثيق الزرقاء (مثل P.vbadge بالنسخة القديمة) ===================== */
fun isVer(name: String) = name.isNotBlank() && Store.school?.teachers?.any { it.ver && Match.same(it.name, name) } == true

@Composable
fun VBadge(size: androidx.compose.ui.unit.Dp = 16.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF1D9BF0)), contentAlignment = Alignment.Center) {
        Icon(Ic.check, "حساب موثّق", tint = Color.White, modifier = Modifier.size(size * 0.72f))
    }
}
