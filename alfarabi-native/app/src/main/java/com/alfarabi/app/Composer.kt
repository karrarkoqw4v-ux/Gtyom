package com.alfarabi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * «منشور جديد» بنفس تصميم النسخة القديمة: شاشة داكنة كاملة بخطوات
 * اختيار (الكاميرا / منشور نصي / المسودات + المعرض) ← تجهيز (معاينة، تأثيرات، تدوير) ← الوصف ← النشر بشريط تقدّم.
 * الحالة محفوظة بكائن عام حتى ما تضيع إذا انعاد رسم الصفحة.
 */
class CItem(val t: String, val d: String, val f: Int = 0, val dur: Int = 0)

object Composer {
    var open by mutableStateOf(false)
    var step by mutableStateOf("pick")          // pick | edit | desc | text
    val items = mutableStateListOf<CItem>()
    var cur by mutableIntStateOf(0)
    var desc by mutableStateOf("")
    var pin by mutableStateOf(false)
    var tt by mutableStateOf(""); var tb by mutableIntStateOf(0); var tf by mutableIntStateOf(1); var ta by mutableStateOf("center"); var ts by mutableIntStateOf(28)
    var pub by mutableStateOf<Float?>(null); var pubT by mutableStateOf(""); var pubS by mutableStateOf("")
    var toast by mutableStateOf("")
    var onDone: (() -> Unit)? = null
    fun start(done: () -> Unit = {}) { reset(); onDone = done; open = true }
    fun reset() { step = "pick"; items.clear(); cur = 0; desc = ""; pin = false; tt = ""; tb = 0; tf = 1; ta = "center"; ts = 28; pub = null; toast = "" }
    fun close() { open = false; reset() }

    private fun sp(c: Context) = c.getSharedPreferences("post_drafts", Context.MODE_PRIVATE)
    fun drafts(c: Context): List<JSONObject> = try { val a = JSONArray(sp(c).getString("d", "[]")); (0 until a.length()).mapNotNull { a.optJSONObject(it) } } catch (_: Throwable) { emptyList() }
    fun saveDraft(c: Context): String {
        val imgs = items.filter { it.t == "i" }
        if (items.isNotEmpty() && imgs.isEmpty()) return "الفيديو لا يُحفظ في المسودات"
        val d = JSONObject().put("id", System.currentTimeMillis()).put("desc", desc).put("pin", pin).put("items", JSONArray(imgs.map { JSONObject().put("d", it.d).put("f", it.f) }))
        val l = listOf(d) + drafts(c)
        return try { sp(c).edit().putString("d", JSONArray(l.take(5)).toString()).apply(); if (imgs.size < items.size) "تم حفظ الصور فقط (الفيديو لا يُحفظ)" else "تم حفظ المسودة" } catch (_: Throwable) { "امتلأ التخزين، تعذّر حفظ المسودة" }
    }
    fun loadDraft(d: JSONObject) {
        items.clear(); desc = d.optString("desc"); pin = d.optBoolean("pin")
        d.optJSONArray("items")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { items.add(CItem("i", it.optString("d"), it.optInt("f"))) } }
        cur = 0; step = if (items.isEmpty()) "pick" else "edit"
    }
    fun delDraft(c: Context, id: Long) { sp(c).edit().putString("d", JSONArray(drafts(c).filter { it.optLong("id") != id }).toString()).apply() }
}

/** نفس تأثيرات النسخة القديمة (FIL) كمصفوفات ألوان */
val FILN = listOf("الأصلي", "أبيض وأسود", "قديم", "دافئ", "بارد", "حيوي")
fun filterMatrix(i: Int): ColorMatrix? = when (i) {
    1 -> ColorMatrix().apply { setSaturation(0f) }
    2 -> ColorMatrix(floatArrayOf(.393f, .769f, .189f, 0f, 0f, .349f, .686f, .168f, 0f, 0f, .272f, .534f, .131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
    3 -> ColorMatrix(floatArrayOf(1.12f, 0f, 0f, 0f, 8f, 0f, 1.02f, 0f, 0f, 4f, 0f, 0f, .86f, 0f, -6f, 0f, 0f, 0f, 1f, 0f))
    4 -> ColorMatrix(floatArrayOf(.92f, 0f, 0f, 0f, 0f, 0f, 1.02f, 0f, 0f, 4f, 0f, 0f, 1.14f, 0f, 10f, 0f, 0f, 0f, 1f, 0f))
    5 -> ColorMatrix().apply { setSaturation(1.8f); postConcat(ColorMatrix(floatArrayOf(1.1f, 0f, 0f, 0f, -12f, 0f, 1.1f, 0f, 0f, -12f, 0f, 0f, 1.1f, 0f, -12f, 0f, 0f, 0f, 1f, 0f))) }
    else -> null
}

object CImg {
    fun decode(d: String): Bitmap? = try { val b = Base64.decode(d.substringAfter(","), Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size) } catch (_: Throwable) { null }
    fun encode(b: Bitmap, q: Int = 74): String { val o = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, q, o); return "data:image/jpeg;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP) }
    fun rotate(d: String): String? = decode(d)?.let { encode(Bitmap.createBitmap(it, 0, 0, it.width, it.height, Matrix().apply { postRotate(90f) }, true)) }
    /** يثبّت التأثير بالصورة نفسها حتى تبين صح عند الكل */
    fun bake(d: String, f: Int): String { val m = filterMatrix(f) ?: return d; val b = decode(d) ?: return d
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(out).drawBitmap(b, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(m) }); return encode(out) }
    fun preview(d: String, f: Int, max: Int = 1080): androidx.compose.ui.graphics.ImageBitmap? {
        val b = decode(d) ?: return null
        val m = filterMatrix(f) ?: return b.asImageBitmap()
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(out).drawBitmap(b, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(m) }); return out.asImageBitmap()
    }
    fun video(c: Context, uri: Uri): Pair<String?, String> {
        val r = android.media.MediaMetadataRetriever()
        return try {
            r.setDataSource(c, uri)
            val ms = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
            if (ms > 61_000) return null to "الفيديو أطول من دقيقة (${ms / 1000} ثانية)، قصّه أولاً"
            val bytes = c.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null to "تعذّر قراءة الفيديو"
            if (bytes.size > 2_300_000) return null to "الفيديو كبير (${bytes.size / 1_000_000} ميجا)، اختر فيديو أصغر من 2 ميجا"
            ("data:video/mp4;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)) to "${(ms / 1000).toInt()}"
        } catch (_: Throwable) { null to "تعذّر قراءة الفيديو" } finally { try { r.release() } catch (_: Throwable) {} }
    }
    fun thumb(d: String): androidx.compose.ui.graphics.ImageBitmap? = try {
        val b = Base64.decode(d.substringAfter(","), Base64.DEFAULT)
        val f = java.io.File.createTempFile("v", ".mp4"); f.writeBytes(b)
        val r = android.media.MediaMetadataRetriever(); r.setDataSource(f.absolutePath)
        val bm = r.getFrameAtTime(100_000); r.release(); f.delete(); bm?.asImageBitmap()
    } catch (_: Throwable) { null }
}

private val DK = Color(0xFF0E0F13); private val DK2 = Color(0xFF1B1D24); private val DK3 = Color(0xFF2A2D36)
private val GRAD = Brush.linearGradient(listOf(Color(0xFF0AA6F5), Color(0xFF3F6FD6)))

@Composable
private fun TopBar(left: String, title: String, onLeft: () -> Unit, right: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(DK2).clickable { onLeft() }, contentAlignment = Alignment.Center) { T(left, 18.sp, FontWeight.ExtraBold, Color.White) }
        T(title, 17.sp, FontWeight.ExtraBold, Color.White, Modifier.weight(1f), TextAlign.Center)
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { right?.invoke() }
    }
}

@Composable
private fun PubBtn(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp).height(52.dp).clip(RoundedCornerShape(16.dp)).background(if (enabled) GRAD else SolidColor(DK3)).clickable(enabled) { onClick() }, contentAlignment = Alignment.Center) {
        T(text, 17.sp, FontWeight.ExtraBold, if (enabled) Color.White else Color(0x88FFFFFF))
    }
}

@Composable
private fun Thumb(it: CItem, mod: Modifier) {
    val bmp = remember(it.d, it.f) { if (it.t == "v") CImg.thumb(it.d) else CImg.preview(it.d, it.f, 300) }
    Box(mod.background(DK3), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (it.t == "v") T("▶ " + (it.dur / 60).toString() + ":" + (it.dur % 60).toString().padStart(2, '0'), 11.sp, FontWeight.ExtraBold, Color.White, Modifier.align(Alignment.BottomStart).padding(4.dp))
    }
}

/** تُرسم فوق كل شي داخل AppShell */
@Composable
fun ComposerOverlay(a: Account) {
    DisposableEffect(a.uid) { onDispose { Composer.close() } }
    if (!Composer.open) return
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    fun toast(s: String) { Composer.toast = s }
    LaunchedEffect(Composer.toast) { if (Composer.toast.isNotEmpty()) { delay(2200); Composer.toast = "" } }
    BackHandler {
        when {
            Composer.pub != null -> {}
            Composer.step == "desc" -> Composer.step = "edit"
            Composer.step == "edit" -> Composer.step = "pick"
            Composer.step == "text" -> Composer.step = "pick"
            else -> Composer.close()
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            var bad = 0
            uris.forEachIndexed { i, u ->
                if (Composer.items.size >= 50) { toast("الحد الأقصى 50 عنصراً بالمنشور"); return@forEachIndexed }
                val type = c.contentResolver.getType(u) ?: ""
                if (type.startsWith("video")) {
                    if (Composer.items.any { it.t == "v" }) { toast("يسمح بفيديو واحد فقط بالمنشور"); return@forEachIndexed }
                    val (d, info) = withContext(Dispatchers.IO) { CImg.video(c, u) }
                    if (d == null) toast(info) else Composer.items.add(CItem("v", d, 0, info.toIntOrNull() ?: 0))
                } else {
                    if (uris.size > 1) toast("جاري تجهيز الصور (${i + 1}/${uris.size})")
                    val d = withContext(Dispatchers.IO) { Media.imageData(c, u, 1080, 74) }
                    if (d == null) bad++ else Composer.items.add(CItem("i", d))
                }
            }
            if (bad > 0) toast("تعذّر قراءة $bad من الملفات")
        }
    }
    val camFile = remember { java.io.File(java.io.File(c.cacheDir, "share").apply { mkdirs() }, "cam.jpg") }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) scope.launch { val d = withContext(Dispatchers.IO) { Media.imageData(c, Uri.fromFile(camFile), 1080, 74) }; if (d != null) { Composer.items.add(CItem("i", d)); Composer.cur = Composer.items.lastIndex } }
    }
    var drafts by remember { mutableStateOf<List<JSONObject>?>(null) }
    var gear by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(DK).statusBarsPadding().navigationBarsPadding().imePadding().clickable(enabled = false) {}) {
        when (Composer.step) {
            "pick" -> Column(Modifier.fillMaxSize()) {
                TopBar("✕", "منشور جديد", { Composer.close() }) { Box(Modifier.size(40.dp).clip(CircleShape).background(DK2).clickable { gear = true }, contentAlignment = Alignment.Center) { T("⚙", 18.sp, FontWeight.Bold, Color.White) } }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(Triple("📷", "الكاميرا", listOf(Color(0xFF0AA6F5), Color(0xFF3F6FD6))), Triple("Aa", "منشور نصي", listOf(Color(0xFFA24BFF), Color(0xFFFF4B9A))), Triple("🗂", "المسودات", listOf(Color(0xFFFF9A3C), Color(0xFFFF5E62)))).forEach { (ic, l, g) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(DK2).clickable {
                            when (l) {
                                "الكاميرا" -> try { cam.launch(androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".fp", camFile)) } catch (_: Throwable) { toast("تعذّر فتح الكاميرا") }
                                "منشور نصي" -> Composer.step = "text"
                                else -> drafts = Composer.drafts(c)
                            }
                        }.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(g)), contentAlignment = Alignment.Center) { T(ic, 20.sp, FontWeight.ExtraBold, Color.White) }
                            Spacer(Modifier.height(8.dp)); T(l, 13.5.sp, FontWeight.Bold, Color.White)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("المعرض", 16.sp, FontWeight.ExtraBold, Color.White, Modifier.weight(1f))
                    if (Composer.items.isNotEmpty()) T("إزالة الكل", 13.sp, FontWeight.Bold, Color(0xFFFF6B6B), Modifier.clickable { Composer.items.clear() })
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 2.dp)) {
                    val cells = listOf<CItem?>(null) + Composer.items
                    cells.chunked(3).forEachIndexed { r, row ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            row.forEachIndexed { j, it ->
                                val idx = r * 3 + j - 1
                                if (it == null) Box(Modifier.weight(1f).aspectRatio(1f).background(DK2).clickable { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { T("＋", 34.sp, FontWeight.Bold, Color.White); T("إضافة صور/فيديو", 11.5.sp, FontWeight.Bold, Color(0xAAFFFFFF)) }
                                }
                                else Box(Modifier.weight(1f).aspectRatio(1f).clickable { Composer.items.removeAt(idx) }) {
                                    Thumb(it, Modifier.fillMaxSize())
                                    Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(Color(0xFF0AA6F5)).border(2.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) { T("${idx + 1}", 12.sp, FontWeight.ExtraBold, Color.White) }
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().background(DK2).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(if (Composer.items.isNotEmpty()) "تم تحديد ${Composer.items.size} (اضغط للإزالة)" else "الفيديو حتى دقيقة واحدة", 13.sp, FontWeight.SemiBold, Color(0xBBFFFFFF), Modifier.weight(1f))
                    Box(Modifier.clip(RoundedCornerShape(50)).background(if (Composer.items.isNotEmpty()) GRAD else SolidColor(DK3)).clickable(Composer.items.isNotEmpty()) { Composer.cur = 0; Composer.step = "edit" }.padding(horizontal = 20.dp, vertical = 10.dp)) {
                        T("التالي ‹", 15.sp, FontWeight.ExtraBold, Color.White)
                    }
                }
            }
            "edit" -> Column(Modifier.fillMaxSize()) {
                TopBar("›", "تجهيز المنشور", { Composer.step = "pick" }) { Box(Modifier.size(40.dp).clip(CircleShape).background(DK2).clickable { toast(Composer.saveDraft(c)) }, contentAlignment = Alignment.Center) { T("💾", 16.sp, FontWeight.Bold, Color.White) } }
                val m = Composer.items.getOrNull(Composer.cur)
                Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
                    if (m != null) {
                        val bmp = remember(m.d, m.f) { if (m.t == "v") CImg.thumb(m.d) else CImg.preview(m.d, m.f) }
                        if (bmp != null) Image(bmp, "معاينة", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        if (m.t == "v") Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0x88000000)), contentAlignment = Alignment.Center) { T("▶", 26.sp, FontWeight.Bold, Color.White) }
                    }
                }
                if (Composer.items.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Composer.items.forEachIndexed { i, x -> Thumb(x, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).border(if (i == Composer.cur) 2.dp else 0.dp, Color(0xFF0AA6F5), RoundedCornerShape(10.dp)).clickable { Composer.cur = i }) }
                }
                if (m != null && m.t == "i") {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FILN.forEachIndexed { i, n ->
                            Column(Modifier.clickable { Composer.items[Composer.cur] = CItem(m.t, m.d, i, m.dur) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                val tb = remember(m.d, i) { CImg.preview(m.d, i, 160) }
                                Box(Modifier.size(62.dp).clip(RoundedCornerShape(12.dp)).border(if (m.f == i) 2.dp else 0.dp, Color(0xFF0AA6F5), RoundedCornerShape(12.dp))) { if (tb != null) Image(tb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                                T(n, 11.5.sp, FontWeight.Bold, if (m.f == i) Color(0xFF59C3FF) else Color(0xCCFFFFFF))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("⟳" to "تدوير", "🗑" to "حذف").forEach { (ic, l) ->
                            Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(DK2).clickable {
                                if (l == "تدوير") scope.launch { withContext(Dispatchers.IO) { CImg.rotate(m.d) }?.let { Composer.items[Composer.cur] = CItem("i", it, m.f) } }
                                else { Composer.items.removeAt(Composer.cur); Composer.cur = 0; if (Composer.items.isEmpty()) Composer.step = "pick" }
                            }.padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { T(ic, 16.sp, FontWeight.Bold, Color.White); Spacer(Modifier.width(6.dp)); T(l, 14.sp, FontWeight.Bold, Color.White) }
                        }
                    }
                }
                PubBtn("التالي") { Composer.step = "desc" }
            }
            "desc" -> Column(Modifier.fillMaxSize()) {
                TopBar("›", "وصف المنشور", { Composer.step = "edit" })
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { Composer.items.forEach { Thumb(it, Modifier.size(78.dp).clip(RoundedCornerShape(12.dp))) } }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().heightIn(min = 150.dp).clip(RoundedCornerShape(18.dp)).background(DK2).padding(14.dp)) {
                        if (Composer.desc.isEmpty()) T("اكتب وصف المنشور...", 16.sp, FontWeight.SemiBold, Color(0x77FFFFFF))
                        BasicTextField(Composer.desc, { Composer.desc = it.take(600) }, Modifier.fillMaxWidth(), cursorBrush = SolidColor(Color(0xFF0AA6F5)), textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color.White))
                    }
                    T("${Composer.desc.length}/600", 12.sp, FontWeight.Bold, Color(0x99FFFFFF), Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.End)
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(DK2).clickable { Composer.pin = !Composer.pin }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        T("📌 تثبيت المنشور بأعلى الصفحة", 15.sp, FontWeight.Bold, Color.White, Modifier.weight(1f)); Toggle(Composer.pin) { Composer.pin = it }
                    }
                }
                PubBtn("نشر") { publish(c, scope, null) }
            }
            "text" -> {
                val bg = TBG.getOrElse(Composer.tb) { TBG[0] }
                Column(Modifier.fillMaxSize()) {
                    TopBar("›", "منشور نصي", { Composer.step = "pick" })
                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(bg.first)).padding(22.dp), contentAlignment = Alignment.Center) {
                        if (Composer.tt.isEmpty()) T("اكتب نصك هنا...", Composer.ts.sp, FontWeight.ExtraBold, bg.second.copy(alpha = .6f), Modifier.fillMaxWidth(), TextAlign.Center)
                        BasicTextField(Composer.tt, { Composer.tt = it.take(400) }, Modifier.fillMaxWidth(), cursorBrush = SolidColor(bg.second),
                            textStyle = TextStyle(fontFamily = Cairo, fontWeight = if (Composer.tf == 1) FontWeight.ExtraBold else FontWeight.Medium, fontSize = Composer.ts.sp, color = bg.second,
                                textAlign = when (Composer.ta) { "right" -> TextAlign.Right; "left" -> TextAlign.Left; else -> TextAlign.Center }))
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TBG.forEachIndexed { i, b -> Box(Modifier.size(34.dp).clip(CircleShape).background(Brush.linearGradient(b.first)).border(if (i == Composer.tb) 3.dp else 1.dp, if (i == Composer.tb) Color.White else Color(0x44FFFFFF), CircleShape).clickable { Composer.tb = i }) }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(0 to "عادي", 1 to "ثخين").forEach { (i, l) -> Box(Modifier.clip(RoundedCornerShape(50)).background(if (Composer.tf == i) Color.White else DK2).clickable { Composer.tf = i }.padding(horizontal = 16.dp, vertical = 8.dp)) { T(l, 14.sp, if (i == 1) FontWeight.ExtraBold else FontWeight.Medium, if (Composer.tf == i) DK else Color.White) } }
                        Spacer(Modifier.weight(1f))
                        listOf("right" to "⇥", "center" to "≡", "left" to "⇤").forEach { (k, l) -> Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (Composer.ta == k) Color.White else DK2).clickable { Composer.ta = k }, contentAlignment = Alignment.Center) { T(l, 16.sp, FontWeight.ExtraBold, if (Composer.ta == k) DK else Color.White) } }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sz = listOf(20, 24, 28, 34, 40)
                        listOf("A−" to -1, "A+" to 1).forEach { (l, d) -> Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(DK2).clickable { val i = (sz.indexOf(Composer.ts).coerceAtLeast(0) + d).coerceIn(0, sz.lastIndex); Composer.ts = sz[i] }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T(l, 16.sp, FontWeight.ExtraBold, Color.White) } }
                    }
                    PubBtn("نشر", Composer.tt.isNotBlank()) {
                        publish(c, scope, JSONObject().put("f", Composer.tf).put("b", Composer.tb).put("a", Composer.ta).put("s", Composer.ts))
                    }
                }
            }
        }
        // قائمة الإعدادات (⚙)
        if (gear) Box(Modifier.fillMaxSize().background(Color(0x88000000)).clickable { gear = false }, contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(DK2).clickable(enabled = false) {}.padding(18.dp)) {
                T("إعدادات المنشور", 17.sp, FontWeight.ExtraBold, Color.White); Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(DK3).clickable { Composer.pin = !Composer.pin }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { T("📌 تثبيت المنشور", 15.sp, FontWeight.Bold, Color.White, Modifier.weight(1f)); Toggle(Composer.pin) { Composer.pin = it } }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(DK3).clickable { gear = false; toast(Composer.saveDraft(c)) }.padding(14.dp)) { T("💾 حفظ كمسودة", 15.sp, FontWeight.Bold, Color.White) }
            }
        }
        // المسودات
        drafts?.let { ds ->
            Box(Modifier.fillMaxSize().background(Color(0x88000000)).clickable { drafts = null }, contentAlignment = Alignment.BottomCenter) {
                Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(DK2).clickable(enabled = false) {}.padding(18.dp).verticalScroll(rememberScrollState())) {
                    T("المسودات", 17.sp, FontWeight.ExtraBold, Color.White); Spacer(Modifier.height(10.dp))
                    if (ds.isEmpty()) T("لا توجد مسودات محفوظة", 14.sp, FontWeight.SemiBold, Color(0xAAFFFFFF))
                    ds.forEach { d ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(DK3).clickable { Composer.loadDraft(d); drafts = null }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            val first = d.optJSONArray("items")?.optJSONObject(0)
                            if (first != null) Thumb(CItem("i", first.optString("d"), first.optInt("f")), Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) { T(d.optString("desc").ifEmpty { "بدون وصف" }, 14.5.sp, FontWeight.Bold, Color.White, lines = 1); T("${d.optJSONArray("items")?.length() ?: 0} صورة · " + ago(d.optLong("id")), 12.sp, FontWeight.SemiBold, Color(0x99FFFFFF)) }
                            T("حذف", 13.sp, FontWeight.Bold, Color(0xFFFF6B6B), Modifier.clickable { Composer.delDraft(c, d.optLong("id")); drafts = Composer.drafts(c) }.padding(8.dp))
                        }
                    }
                }
            }
        }
        // شريط تقدّم النشر
        Composer.pub?.let { v ->
            val shown by animateFloatAsState(v, tween(500), label = "pub")
            Box(Modifier.fillMaxSize().background(Color(0xCC000000)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
                Column(Modifier.padding(30.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(DK2).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    T(if (v >= 1f) "✅" else "📤", 40.sp, FontWeight.Bold)
                    T(Composer.pubT, 18.sp, FontWeight.ExtraBold, Color.White); Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(DK3)) { Box(Modifier.fillMaxHeight().fillMaxWidth(shown.coerceIn(0f, 1f)).clip(RoundedCornerShape(50)).background(GRAD)) }
                    Spacer(Modifier.height(8.dp)); T("${(shown * 100).toInt()}%", 15.sp, FontWeight.ExtraBold, Color(0xFF59C3FF))
                    T(Composer.pubS, 13.sp, FontWeight.SemiBold, Color(0xAAFFFFFF), align = TextAlign.Center)
                }
            }
        }
        if (Composer.toast.isNotEmpty()) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 90.dp).clip(RoundedCornerShape(50)).background(Color(0xEE2A2D36)).padding(horizontal = 18.dp, vertical = 10.dp)) { T(Composer.toast, 14.sp, FontWeight.Bold, Color.White) }
    }
}

private fun publish(c: Context, scope: kotlinx.coroutines.CoroutineScope, tp: JSONObject?) {
    if (Composer.pub != null) return
    if (tp == null && Composer.items.isEmpty() && Composer.desc.isBlank()) { Composer.toast = "اكتب وصفاً أو اختر صورة أو فيديو"; return }
    val ts = System.currentTimeMillis()
    Composer.pub = 0.06f; Composer.pubT = "جاري النشر..."; Composer.pubS = "تجهيز المنشور"
    scope.launch {
        val r = JSONObject().put("id", ts).put("k", "p").put("ts", ts).put("pin", if (Composer.pin) 1 else 0)
        if (tp != null) r.put("t", Composer.tt.trim()).put("tp", tp).put("media", JSONArray())
        else {
            r.put("t", Composer.desc.trim())
            val list = Composer.items.toList(); val arr = JSONArray()
            list.forEachIndexed { i, m ->
                Composer.pubS = if (m.t == "v") "تجهيز الفيديو..." else "تجهيز الصور (${i + 1}/${list.size})"
                val d = if (m.t == "i") withContext(Dispatchers.Default) { CImg.bake(m.d, m.f) } else m.d
                arr.put(JSONObject().put("t", m.t).put("d", d).put("f", 0).put("ov", JSONArray()))
                Composer.pub = 0.06f + .5f * (i + 1) / list.size
            }
            r.put("media", arr)
        }
        Composer.pub = .7f; Composer.pubS = "حفظ المنشور"
        val ok = withContext(Dispatchers.IO) { Store.addRec(c, r) }
        if (!ok) { Composer.pub = null; Composer.toast = "ما انحفظ المنشور، تأكد من الإنترنت"; return@launch }
        Composer.pub = .94f; Composer.pubS = "جاري إرساله لكل من لديه التطبيق..."
        delay(700)
        Composer.pub = 1f; Composer.pubT = "تم النشر"; Composer.pubS = "تم النشر ووصل إلى كل من لديه التطبيق"
        delay(1200)
        val done = Composer.onDone; Composer.close(); done?.invoke()
    }
}
