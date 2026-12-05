package com.alfarabi.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

/** خدمة الذكاء (حل الرياضيات الدقيق + قراءة النص بحروف عربية): تتصل بخادم وسيط تحدده الإدارة بالقاعدة school/info/app/ai */
object Ai {
    fun url(): String = Remote.ai
    fun on() = url().startsWith("http")
    fun ask(mode: String, grade: String, text: String, jpeg: ByteArray?): String? {
        if (!on()) return null
        val j = JSONObject().put("mode", mode).put("grade", grade).put("text", text)
        if (jpeg != null) j.put("image", android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP))
        val conn = (URL(url()).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 90000
            setRequestProperty("Content-Type", "application/json")
        }
        return try {
            conn.outputStream.use { it.write(j.toString().toByteArray()) }
            if (conn.responseCode != 200) null else JSONObject(conn.inputStream.bufferedReader().readText()).optString("text").ifBlank { null }
        } catch (_: Throwable) { null } finally { conn.disconnect() }
    }
}

/** قراءة صوتية بصوت بشري (أصوات جوجل الموجودة بالجهاز) بسرعة يختارها الطالب */
class Speaker(c: Context) {
    private var ready = false
    private var tts: TextToSpeech? = null
    init { tts = TextToSpeech(c.applicationContext) { ready = it == TextToSpeech.SUCCESS } }
    fun say(text: String, lang: String, rate: Float, female: Boolean): Boolean {
        val t = tts ?: return false; if (!ready) return false
        val loc = if (lang == "ar") Locale("ar") else Locale.US
        if (t.setLanguage(loc) < 0) return false
        t.setSpeechRate(rate); t.setPitch(if (female) 1.08f else 0.92f)
        try {
            val vs = t.voices?.filter { it.locale.language == loc.language && !it.isNetworkConnectionRequired }.orEmpty()
            val pref = vs.firstOrNull { v -> val n = v.name.lowercase(); if (female) (n.contains("tpf") || n.contains("sfg") || n.contains("female")) else (n.contains("iom") || n.contains("iog") || n.contains("male") && !n.contains("female")) }
            if (pref != null) t.voice = pref
        } catch (_: Throwable) {}
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "af"); return true
    }
    fun stop() { tts?.stop() }
    fun close() { try { tts?.stop(); tts?.shutdown() } catch (_: Throwable) {} }
}

private fun loadBmp(c: Context, uri: Uri): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    var sm = 1; while (maxOf(o.outWidth, o.outHeight) / sm > 2400) sm *= 2
    var b = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sm }) }
    val rot = try { c.contentResolver.openInputStream(uri)?.use { android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) } ?: 1 } catch (_: Throwable) { 1 }
    val deg = when (rot) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
    if (b != null && deg != 0f) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(deg) }, true)
    b
} catch (_: Throwable) { null }

private fun blurAll(src: Bitmap): Bitmap {
    val s = Bitmap.createScaledBitmap(src, maxOf(4, src.width / 24), maxOf(4, src.height / 24), true)
    val big = Bitmap.createScaledBitmap(s, src.width, src.height, true)
    val out = big.copy(Bitmap.Config.ARGB_8888, true); android.graphics.Canvas(out).drawColor(0x66000000)
    return out
}
private fun jpeg(b: Bitmap, q: Int = 85): ByteArray { val o = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, q, o); return o.toByteArray() }

private suspend fun ocr(b: Bitmap): String = suspendCancellableCoroutine { k ->
    val r = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    r.process(InputImage.fromBitmap(b, 0)).addOnSuccessListener { k.resume(it.text.trim()) }.addOnFailureListener { k.resume("") }
}

/** ماسح القراءة / ماسح الرياضيات: التقاط أو اختيار صورة ← تحديد السؤال بالإصبع ← تغويش ما حوله ← قراءة وترجمة أو حل */
@Composable
fun StudyScanner(a: Account, mode: String, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val p = P
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    var pts by remember { mutableStateOf(listOf<Offset>()) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var done by remember { mutableStateOf<Bitmap?>(null) }
    var crop by remember { mutableStateOf<Bitmap?>(null) }
    var text by remember { mutableStateOf("") }; var tr by remember { mutableStateOf("") }; var sol by remember { mutableStateOf("") }; var ar by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf(0.9f) }; var female by remember { mutableStateOf(true) }
    val spk = remember { Speaker(c) }
    DisposableEffect(Unit) { onDispose { spk.close() } }
    val camFile = remember { File(c.cacheDir, "share").apply { mkdirs() }.let { File(it, "scan.jpg") } }
    val camUri = remember { FileProvider.getUriForFile(c, c.packageName + ".fp", camFile) }
    fun reset() { bmp = null; pts = emptyList(); done = null; crop = null; text = ""; tr = ""; sol = ""; ar = ""; msg = "" }
    fun setImg(b: Bitmap?) { reset(); if (b == null) msg = "ما قدرت أفتح الصورة" else bmp = b }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) scope.launch { setImg(withContext(Dispatchers.IO) { loadBmp(c, u) }) } }
    val shot = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) scope.launch { setImg(withContext(Dispatchers.IO) { loadBmp(c, camUri) }) } }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) shot.launch(camUri) else msg = "فعّل إذن الكاميرا أو اختر صورة من المعرض" }
    fun openCam() { if (ContextCompat.checkSelfPermission(c, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) shot.launch(camUri) else perm.launch(Manifest.permission.CAMERA) }

    /** التحويل من إحداثيات الشاشة إلى إحداثيات الصورة (الصورة معروضة بحجم يلائم المربع) */
    fun finish(whole: Boolean) {
        val b = bmp ?: return
        val k = minOf(box.width.toFloat() / b.width, box.height.toFloat() / b.height)
        val ox = (box.width - b.width * k) / 2f; val oy = (box.height - b.height * k) / 2f
        val path = Path()
        if (whole || pts.size < 8) path.addRect(0f, 0f, b.width.toFloat(), b.height.toFloat(), Path.Direction.CW)
        else { pts.forEachIndexed { i, o -> val x = ((o.x - ox) / k).coerceIn(0f, b.width.toFloat()); val y = ((o.y - oy) / k).coerceIn(0f, b.height.toFloat()); if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }; path.close() }
        val r = RectF(); path.computeBounds(r, true); r.inset(-12f, -12f)
        val l = r.left.toInt().coerceAtLeast(0); val t = r.top.toInt().coerceAtLeast(0)
        val w = (r.width().toInt()).coerceAtMost(b.width - l).coerceAtLeast(8); val h = (r.height().toInt()).coerceAtMost(b.height - t).coerceAtLeast(8)
        val prev = blurAll(b); android.graphics.Canvas(prev).apply { save(); clipPath(path); drawBitmap(b, 0f, 0f, null); restore() }
        done = prev
        val sharp = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888); android.graphics.Canvas(sharp).apply { drawColor(Color.WHITE); save(); clipPath(path); drawBitmap(b, 0f, 0f, null); restore() }
        val cr = Bitmap.createBitmap(sharp, l, t, w, h); crop = cr
        busy = "ocr"; msg = ""
        scope.launch {
            if (mode == "math") {
                if (!Ai.on()) { busy = ""; msg = "حل الأسئلة بالذكاء ينتظر تفعيل الإدارة للخدمة"; return@launch }
                busy = "solve"
                val r = withContext(Dispatchers.IO) { Ai.ask("math", a.grade, "", jpeg(cr)) }
                busy = ""; if (r == null) msg = "تعذّر الحل، تأكد من الإنترنت وحاول مرة ثانية" else sol = r
            } else {
                val t0 = withContext(Dispatchers.Default) { ocr(cr) }
                busy = ""; if (t0.isBlank()) msg = "ما لقيت نص إنجليزي بالتحديد، حدّد المكان بشكل أوضح" else text = t0
            }
        }
    }

    Scroll {
        PageHead(if (mode == "math") "ماسح الرياضيات" else "ماسح القراءة", if (mode == "math") "صوّر السؤال أو المسألة وحدّده بإصبعك" else "صوّر السؤال وحدّده بإصبعك ثم اضغط اقرأ لي", { spk.stop(); back() })
        if (bmp == null) {
            Glass(Modifier.fillMaxWidth()) {
                T("اختر الصورة", 16.sp, FontWeight.ExtraBold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) { PrimaryBtn("📷 تصوير") { openCam() } }
                    Box(Modifier.weight(1f)) { PrimaryBtn("🖼 من المعرض") { pick.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } }
                }
            }
            Msg(msg)
            return@Scroll
        }
        val b = bmp!!
        if (done == null) {
            T("ارسم بإصبعك حول السؤال المطلوب", 14.sp, FontWeight.Bold, p.tx2)
            Box(Modifier.fillMaxWidth().aspectRatio(b.width.toFloat() / b.height).clip(RoundedCornerShape(20.dp)).background(p.field).onSizeChanged { box = it }
                .pointerInput(Unit) { detectDragGestures(onDragStart = { pts = listOf(it) }, onDrag = { ch, _ -> ch.consume(); pts = pts + ch.position }) }) {
                androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    if (pts.size > 1) drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }, p.acc, style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ChipFill("مسح التحديد", false) { pts = emptyList() } }
                Box(Modifier.weight(1f)) { ChipFill("الصورة كاملة", false) { finish(true) } }
                Box(Modifier.weight(1f)) { ChipFill("صورة أخرى", false) { reset() } }
            }
            PrimaryBtn("تم التحديد") { if (pts.size < 8) msg = "ارسم حول السؤال أولاً أو اختر «الصورة كاملة»" else finish(false) }
            Msg(msg)
            return@Scroll
        }
        androidx.compose.foundation.Image(done!!.asImageBitmap(), null, Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { ChipFill("إعادة التحديد", false) { done = null; crop = null; text = ""; tr = ""; sol = ""; ar = ""; msg = ""; pts = emptyList() } }
            Box(Modifier.weight(1f)) { ChipFill("صورة أخرى", false) { reset() } }
        }
        if (busy.isNotEmpty()) Glass(Modifier.fillMaxWidth()) { T(if (busy == "solve") "جاري حل السؤال..." else "جاري قراءة النص...", 15.sp, FontWeight.Bold, p.acc) }
        Msg(msg)
        if (mode == "math" && sol.isNotEmpty()) Glass(Modifier.fillMaxWidth()) {
            T("الحل", 14.sp, FontWeight.Bold, p.tx2)
            androidx.compose.foundation.text.selection.SelectionContainer { T(sol, 17.sp, FontWeight.SemiBold) }
        }
        if (mode != "math" && text.isNotEmpty()) {
            Glass(Modifier.fillMaxWidth()) {
                T("النص المقروء (تقدر تعدّله)", 14.sp, FontWeight.Bold, p.tx2)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.field).padding(12.dp)) {
                    BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), cursorBrush = SolidColor(p.acc), textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = p.tx))
                }
                Spacer(Modifier.height(10.dp))
                T("سرعة القراءة", 13.sp, FontWeight.Bold, p.tx2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(0.6f to "بطيء", 0.9f to "عادي", 1.25f to "سريع").forEach { (v, l) -> Box(Modifier.weight(1f)) { ChipFill(l, rate == v) { rate = v } } } }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Box(Modifier.weight(1f)) { ChipFill("صوت أنثى", female) { female = true } }; Box(Modifier.weight(1f)) { ChipFill("صوت رجل", !female) { female = false } } }
                Spacer(Modifier.height(10.dp))
                PrimaryBtn("🔊 اقرأ لي") { if (!spk.say(text, "en", rate, female)) msg = "صوت القراءة غير جاهز، جرّب بعد ثانية أو ثبّت صوت إنجليزي من إعدادات الجهاز" }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { ChipFill("ترجمة للعربي", false) {
                        busy = "tr"; scope.launch { val r = withContext(Dispatchers.IO) { Translate.run(text, "en", "ar") }; busy = ""; if (r == null) msg = "تعذّرت الترجمة، تأكد من الإنترنت" else tr = r } } }
                    Box(Modifier.weight(1f)) { ChipFill("بحروف عربية", false) {
                        if (!Ai.on()) { msg = "قراءة اللفظ بالعربي تنتظر تفعيل الإدارة للخدمة" } else { busy = "ar"; scope.launch { val r = withContext(Dispatchers.IO) { Ai.ask("translit", a.grade, text, null) }; busy = ""; if (r == null) msg = "تعذّر، حاول مرة ثانية" else ar = r } } } }
                }
            }
            if (tr.isNotEmpty()) Glass(Modifier.fillMaxWidth()) {
                T("الترجمة", 14.sp, FontWeight.Bold, p.tx2)
                androidx.compose.foundation.text.selection.SelectionContainer { T(tr, 17.sp, FontWeight.SemiBold) }
                Spacer(Modifier.height(8.dp))
                ChipFill("🔊 اقرأ الترجمة بالعربي", false) { if (!spk.say(tr, "ar", rate, female)) msg = "صوت عربي غير مثبّت بالجهاز" }
            }
            if (ar.isNotEmpty()) Glass(Modifier.fillMaxWidth()) {
                T("اللفظ بحروف عربية", 14.sp, FontWeight.Bold, p.tx2)
                androidx.compose.foundation.text.selection.SelectionContainer { T(ar, 17.sp, FontWeight.SemiBold) }
                Spacer(Modifier.height(8.dp))
                ChipFill("🔊 اقرأ", false) { if (!spk.say(ar, "ar", rate, female)) msg = "صوت عربي غير مثبّت بالجهاز" }
            }
        }
    }
}
