package com.alfarabi.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/** وسائط القنوات والمنشورات: تتخزن بأجزاء بمسار الملازم handout_files/<id>/c<i> (نفس الويب) */
object MediaDl {
    fun ext(md: JSONObject) = md.optString("n").substringAfterLast('.', "").lowercase().ifEmpty { when { md.optString("t").contains("video") -> "mp4"; md.optString("t").contains("pdf") -> "pdf"; else -> "jpg" } }
    fun file(c: Context, md: JSONObject) = File(File(c.cacheDir, "share").apply { mkdirs() }, "md_" + md.optString("id").replace(Regex("[^A-Za-z0-9_]"), "_") + "." + ext(md))
    fun get(c: Context, md: JSONObject, progress: (Float) -> Unit = {}): File? {
        val f = file(c, md); if (f.exists() && f.length() > 0) return f
        val n = md.optString("c").toIntOrNull() ?: md.optInt("c", 1).coerceAtLeast(1)
        val tmp = File(f.path + ".part"); tmp.delete()
        return try {
            tmp.outputStream().use { out ->
                for (i in 0 until n) {
                    var s: String? = null
                    for (t in 0..3) { s = Net.get(c, "handout_files/${md.optString("id")}/c$i", timeout = 60000); if (s != null && s.length > 2) break }
                    if (s == null || s.length < 3) return null
                    out.write(Base64.decode(org.json.JSONTokener(s).nextValue() as String, Base64.DEFAULT)); progress((i + 1f) / n)
                }
            }
            tmp.renameTo(f); f
        } catch (_: Throwable) { tmp.delete(); null }
    }
    /** فيديو أو ملف محفوظ داخل المنشور كـ data: */
    fun fromData(c: Context, key: String, data: String, ext: String): File? = try {
        val f = File(File(c.cacheDir, "share").apply { mkdirs() }, "dt_" + key.replace(Regex("[^A-Za-z0-9_]"), "_") + "." + ext)
        if (!f.exists()) f.writeBytes(Base64.decode(data.substringAfter(','), Base64.DEFAULT)); f
    } catch (_: Throwable) { null }
    fun open(c: Context, f: File, mime: String) {
        try {
            val u = androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".fp", f)
            c.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(u, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "فتح بواسطة").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {}
    }
    fun share(c: Context, text: String) {
        try { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "مشاركة").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {}
    }
}

/** عارض الصور والفيديو بملء الشاشة (تكبير بالإصبعين) */
object Viewer {
    var img by mutableStateOf<String?>(null)      // data: أو رابط أو مسار ملف
    var video by mutableStateOf<File?>(null)
}

@Composable
fun ViewerOverlay() {
    val im = Viewer.img; val vd = Viewer.video
    if (im == null && vd == null) return
    androidx.activity.compose.BackHandler { Viewer.img = null; Viewer.video = null }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { } }) {
        if (im != null) {
            var bmp by remember(im) { mutableStateOf<Bitmap?>(null) }; var bad by remember(im) { mutableStateOf(false) }
            LaunchedEffect(im) { bmp = withContext(Dispatchers.IO) { Img.load(im) }; bad = bmp == null }
            var sc by remember(im) { mutableFloatStateOf(1f) }; var ox by remember(im) { mutableFloatStateOf(0f) }; var oy by remember(im) { mutableFloatStateOf(0f) }
            val b = bmp
            if (b != null) Image(b.asImageBitmap(), "الصورة", Modifier.fillMaxSize()
                .pointerInput(im) { detectTapGestures(onDoubleTap = { if (sc > 1f) { sc = 1f; ox = 0f; oy = 0f } else sc = 2.5f }) }
                .pointerInput(im) { detectTransformGestures { _, pan, zoom, _ -> sc = (sc * zoom).coerceIn(1f, 6f); if (sc > 1f) { ox += pan.x; oy += pan.y } else { ox = 0f; oy = 0f } } }
                .graphicsLayer(scaleX = sc, scaleY = sc, translationX = ox, translationY = oy), contentScale = ContentScale.Fit)
            else T(if (bad) "تعذّر فتح الصورة" else "جاري التحميل...", 15.sp, FontWeight.Bold, Color.White, Modifier.align(Alignment.Center))
        }
        if (vd != null) AndroidView({ ctx ->
            android.widget.VideoView(ctx).apply {
                val mc = android.widget.MediaController(ctx); mc.setAnchorView(this); setMediaController(mc)
                setVideoPath(vd.absolutePath); setOnPreparedListener { start() }
            }
        }, Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding())
        Box(Modifier.statusBarsPadding().padding(14.dp).size(46.dp).clip(CircleShape).background(Color(0x66FFFFFF)).clickable { Viewer.img = null; Viewer.video = null }, contentAlignment = Alignment.Center) {
            Icon(Ic.x, "إغلاق", tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

/** صور/فيديو/ملف المنشور: img (data:) أو md (أجزاء) أو vid أو media[] (منشورات المدرسة) */
@Composable
fun PostMedia(o: JSONObject) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var prog by remember { mutableStateOf<Float?>(null) }; var err by remember { mutableStateOf("") }
    val img = o.optString("img", "")
    if (img.startsWith("data:image") || img.startsWith("http"))
        NetImage(img, Modifier.fillMaxWidth().heightIn(max = 460.dp).clickable { Viewer.img = img }, crop = false, fill = true, desc = "صورة")
    val md = o.optJSONObject("md")
    if (md != null) {
        val k = md.optString("k"); val th = md.optString("th", "")
        fun openMd() {
            if (prog != null) return
            scope.launch {
                prog = 0f; err = ""
                val f = withContext(Dispatchers.IO) { MediaDl.get(c, md) { prog = it } }
                prog = null
                if (f == null) err = "تعذّر التحميل، تأكد من الإنترنت"
                else when (k) { "img" -> Viewer.img = f.absolutePath; "vid" -> Viewer.video = f; else -> MediaDl.open(c, f, md.optString("t").ifEmpty { "*/*" }) }
            }
        }
        var full by remember(md.optString("id")) { mutableStateOf<String?>(null) }
        if (k == "img") LaunchedEffect(md.optString("id")) { full = withContext(Dispatchers.IO) { MediaDl.get(c, md) }?.absolutePath }
        if (k == "img" || k == "vid") Box(Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 460.dp).background(Color(0x22000000)).clickable { val f = full; if (f != null) Viewer.img = f else openMd() }, contentAlignment = Alignment.Center) {
            val src = full ?: th
            if (src.isNotEmpty()) NetImage(src, Modifier.fillMaxWidth(), crop = false, fill = true, desc = "صورة")
            if (k == "vid") Box(Modifier.size(62.dp).clip(CircleShape).background(Color(0x88000000)), contentAlignment = Alignment.Center) { T("▶", 26.sp, FontWeight.Bold, Color.White) }
            prog?.let { Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0xAA000000)).padding(horizontal = 14.dp, vertical = 6.dp)) { T("جاري التحميل ${(it * 100).toInt()}%", 13.sp, FontWeight.Bold, Color.White) } }
        } else Row(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(18.dp)).background(p.field).clickable { openMd() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Badge(Ic.file, Tints[1].first, Tints[1].second, 40.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { T(md.optString("n").ifEmpty { "ملف" }, 14.5.sp, FontWeight.Bold, lines = 1); T(prog?.let { "جاري التحميل ${(it * 100).toInt()}%" } ?: fsz(md.optString("s").toLongOrNull() ?: 0), 12.sp, FontWeight.SemiBold, p.tx2) }
        }
        if (err.isNotEmpty()) T(err, 12.5.sp, FontWeight.Bold, p.acc, Modifier.padding(horizontal = 14.dp))
    }
    val vid = o.optString("vid", "")
    if (vid.isNotEmpty()) Box(Modifier.fillMaxWidth().height(200.dp).background(Color.Black).clickable {
        scope.launch { val f = withContext(Dispatchers.IO) { if (vid.startsWith("data:")) MediaDl.fromData(c, o.optString("id"), vid, "mp4") else null }; if (f != null) Viewer.video = f else try { c.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(vid))) } catch (_: Throwable) {} }
    }, contentAlignment = Alignment.Center) { Box(Modifier.size(62.dp).clip(CircleShape).background(Color(0x88FFFFFF)), contentAlignment = Alignment.Center) { T("▶", 26.sp, FontWeight.Bold, Color.White) } }
    // منشورات صفحة المدرسة: media = [{t:'i'|'v', d}]
    val media = Net.objs(o.opt("media"))
    if (media.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        media.forEachIndexed { i, m ->
            val d = m.optString("d")
            if (m.optString("t") == "v") Box(Modifier.fillMaxWidth().height(220.dp).background(Color.Black).clickable {
                scope.launch { val f = withContext(Dispatchers.IO) { if (d.startsWith("data:")) MediaDl.fromData(c, o.optString("id") + "_$i", d, "mp4") else null }; if (f != null) Viewer.video = f else try { c.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(d))) } catch (_: Throwable) {} }
            }, contentAlignment = Alignment.Center) { Box(Modifier.size(62.dp).clip(CircleShape).background(Color(0x88FFFFFF)), contentAlignment = Alignment.Center) { T("▶", 26.sp, FontWeight.Bold, Color.White) } }
            else NetImage(d, Modifier.fillMaxWidth().heightIn(max = 460.dp).clickable { Viewer.img = d }, crop = false, fill = true, desc = "صورة")
        }
    }
}

fun fsz(b: Long): String = when { b <= 0 -> ""; b < 1024 * 1024 -> "${b / 1024} ك.ب"; else -> "%.1f م.ب".format(java.util.Locale.US, b / 1048576f) }

/** التفاعلات مثل النسخة القديمة: تظهر بس المستخدمة مع العدد، وزر ➕ يفتح قائمة الإيموجيات */
@Composable
fun Reactions(set: List<String>, map: JSONObject?, uid: String, enabled: Boolean, onPick: (Int?) -> Unit) {
    val p = P
    val counts = IntArray(set.size); var mine: Int? = null
    map?.keys()?.forEach { k -> val v = map.optInt(k, -1); if (v in set.indices) { counts[v]++; if (k == "u" + Net.okKey(uid)) mine = v } }
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        set.indices.filter { counts[it] > 0 }.sortedByDescending { counts[it] }.forEach { i ->
            val on = mine == i
            Row(Modifier.height(34.dp).clip(RoundedCornerShape(50)).background(if (on) p.acc.copy(alpha = .22f) else p.field).border(1.5.dp, if (on) p.acc else Color.Transparent, RoundedCornerShape(50))
                .then(if (enabled) Modifier.clickable { onPick(if (on) null else i) } else Modifier).padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Text(set[i], fontSize = 17.sp); Spacer(Modifier.width(5.dp)); T(counts[i].toString(), 14.sp, FontWeight.ExtraBold, if (on) p.acc else p.tx2)
            }
        }
        if (enabled) Box(Modifier.height(34.dp).clip(RoundedCornerShape(50)).background(p.field).clickable { open = !open }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            T(if (open) "✕" else "＋ تفاعل", 13.sp, FontWeight.ExtraBold, p.tx2)
        }
    }
    if (open && enabled) Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(50)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(50)).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 2.dp)) {
        set.forEachIndexed { i, e -> Box(Modifier.size(42.dp).clip(CircleShape).background(if (mine == i) p.acc.copy(alpha = .2f) else Color.Transparent).clickable { open = false; onPick(if (mine == i) null else i) }, contentAlignment = Alignment.Center) { androidx.compose.material3.Text(e, fontSize = 23.sp) } }
    }
}

/** بطاقة نص ملوّن (منشورات المدرسة tp) */
val TBG = listOf(
    listOf(Color(0xFF0AA6F5), Color(0xFF3F6FD6)) to Color.White, listOf(Color(0xFF7F00FF), Color(0xFFE100FF)) to Color.White,
    listOf(Color(0xFFFF512F), Color(0xFFDD2476)) to Color.White, listOf(Color(0xFF11998E), Color(0xFF38EF7D)) to Color.White,
    listOf(Color(0xFFF7971E), Color(0xFFFFD200)) to Color(0xFF3A2A00), listOf(Color(0xFF141E30), Color(0xFF243B55)) to Color.White,
    listOf(Color(0xFF434343), Color(0xFF000000)) to Color.White, listOf(Color.White, Color.White) to Color(0xFF14213D)
)

@Composable
fun TextCard(t: String, tp: JSONObject) {
    val bg = TBG.getOrElse(tp.optInt("b", 0)) { TBG[0] }
    Box(Modifier.fillMaxWidth().heightIn(min = 220.dp).background(Brush.linearGradient(bg.first)).padding(22.dp), contentAlignment = Alignment.Center) {
        T(t, (tp.optInt("s", 26).coerceIn(14, 40)).sp, FontWeight.ExtraBold, bg.second, Modifier.fillMaxWidth(),
            when (tp.optString("a")) { "right" -> TextAlign.Right; "left" -> TextAlign.Left; else -> TextAlign.Center })
    }
}

/** نص طويل يطوى مع «عرض المزيد» */
@Composable
fun MoreText(t: String, size: androidx.compose.ui.unit.TextUnit = 15.sp) {
    var open by remember(t) { mutableStateOf(false) }
    val long = t.length > 260 || t.count { it == '\n' } > 6
    LinkText(if (long && !open) t.take(240).trimEnd() + "…" else t, size, FontWeight.SemiBold)
    if (long) T(if (open) "عرض أقل" else "عرض المزيد", 14.sp, FontWeight.ExtraBold, P.acc, Modifier.clickable { open = !open }.padding(vertical = 4.dp))
}

fun ago(ts: Long): String {
    val s = (System.currentTimeMillis() - ts) / 1000
    return when { s < 60 -> "الآن"; s < 3600 -> (s / 60).toInt().let { if (it == 1) "قبل دقيقة" else if (it == 2) "قبل دقيقتين" else "قبل " + cnt(it, "دقيقة", "دقائق") }; s < 86400 -> (s / 3600).toInt().let { if (it == 1) "قبل ساعة" else if (it == 2) "قبل ساعتين" else "قبل " + cnt(it, "ساعة", "ساعات") }
        else -> { val d = s / 86400; if (d == 1L) "قبل يوم" else if (d == 2L) "قبل يومين" else if (d < 7) "قبل $d أيام" else fmtDate(ts) } }
}

/** صفحة التعليقات (لمنشورات القنوات: سجلات k='cc') */
@Composable
fun ChannelComments(a: Account, ch: Rec, post: Rec, dismiss: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var tick by remember { mutableIntStateOf(0) }; var text by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    tick.let { }
    val list = Store.recs.filter { it.k == "cc" && it.s("ch") == ch.id && it.s("cp") == post.id }.sortedBy { it.ts }
    FormSheet("التعليقات · ${list.size}", dismiss) {
        if (list.isEmpty()) T("لا توجد تعليقات، كن أول من يعلّق", 14.sp, FontWeight.SemiBold, p.tx2)
        list.forEach { r ->
            Row(verticalAlignment = Alignment.Top) {
                Avatar("", r.s("n"), 36.dp, logo = false); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(p.field).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    T(r.s("n") + roleTag(r.s("ro")), 13.sp, FontWeight.ExtraBold, p.acc); T(r.s("t"), 15.sp, FontWeight.SemiBold); T(ago(r.ts), 11.sp, FontWeight.SemiBold, p.tx3)
                }
                if (r.s("u") == a.uid || a.role == "admin" || isOwner(ch, a)) DelIcon { scope.launch { withContext(Dispatchers.IO) { Store.delRec(c, r.id) }; tick++ } }
            }
        }
        Field(text, { text = it }, "اكتب تعليقاً...", Ic.chat)
        Msg(msg)
        PrimaryBtn("إرسال التعليق") {
            val t = text.trim(); if (t.isEmpty()) return@PrimaryBtn
            val id = System.currentTimeMillis(); text = ""
            scope.launch {
                val ok = withContext(Dispatchers.IO) { Store.addRec(c, JSONObject().put("id", id).put("k", "cc").put("ts", id).put("ch", ch.o.opt("id")).put("cp", post.o.opt("id")).put("cn", ch.s("cn"))
                    .put("n", a.name).put("ro", a.role).put("u", a.uid).put("to", ch.s("o")).put("t", t)) }
                if (ok) { msg = ""; tick++ } else { text = t; msg = "ما انرسل التعليق" }
            }
        }
    }
}
