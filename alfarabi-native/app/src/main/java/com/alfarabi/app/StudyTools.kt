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
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.drawscope.DrawScope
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

class LB(val text: String, val r: Rect)

private suspend fun ocrLines(b: Bitmap): List<LB> = suspendCancellableCoroutine { k ->
    val r = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    r.process(InputImage.fromBitmap(b, 0)).addOnSuccessListener { t ->
        k.resume(t.textBlocks.flatMap { it.lines }.mapNotNull { l -> l.boundingBox?.let { LB(l.text.trim(), it) } }.filter { it.text.isNotBlank() }.sortedBy { it.r.top })
    }.addOnFailureListener { k.resume(emptyList()) }
}

private fun inPoly(x: Float, y: Float, p: List<Offset>): Boolean {
    var c = false; var j = p.size - 1
    for (i in p.indices) { if ((p[i].y > y) != (p[j].y > y) && x < (p[j].x - p[i].x) * (y - p[i].y) / (p[j].y - p[i].y) + p[i].x) c = !c; j = i }
    return c
}

/** المعاينة: كل شي مغوّش ما عدا الأسطر المحددة، وبالرياضيات تُكتب الإجابة بجنب كل سطر */
private fun buildPreview(b: Bitmap, sel: List<LB>, answers: List<String>?): Bitmap {
    val out = blurAll(b); val cv = android.graphics.Canvas(out)
    for (l in sel) { val r = Rect(l.r); r.inset(-10, -6); cv.save(); cv.clipRect(r); cv.drawBitmap(b, 0f, 0f, null); cv.restore() }
    if (answers != null) {
        val pt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD }
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E9A62.toInt() }
        sel.forEachIndexed { i, l ->
            val a = answers.getOrNull(i) ?: return@forEachIndexed; if (a.isBlank()) return@forEachIndexed
            val h = l.r.height().toFloat().coerceAtLeast(28f); pt.textSize = h * 0.8f
            val w = pt.measureText(a) + h * 0.7f
            val x = (l.r.left.toFloat()).coerceAtMost(b.width - w - 4f).coerceAtLeast(4f); val y = l.r.bottom + h * 0.15f
            cv.drawRoundRect(RectF(x, y, x + w, y + h * 1.05f), h * 0.3f, h * 0.3f, bg)
            cv.drawText(a, x + h * 0.35f, y + h * 0.82f, pt)
        }
    }
    return out
}

/** ماسح القراءة / الرياضيات: كاميرا شغّالة؛ تحدّد بإصبعك أو «تحديد ذكي» يكتشف الأسطر ويحدد أماكنها؛ ثم قراءة وترجمة أو حل مع كتابة الإجابة بجنب السؤال */
@Composable
fun StudyScanner(grade: String, mode: String, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val life = LocalLifecycleOwner.current; val p = P
    var gal by remember { mutableStateOf<Bitmap?>(null) }
    val pts = remember { mutableStateListOf<Offset>() }          // يُقرأ داخل الرسم فقط حتى ما تنعاد تركيبة الشاشة مع كل حركة
    var box by remember { mutableStateOf(IntSize.Zero) }
    var phase by remember { mutableIntStateOf(0) }               // 0 كاميرا، 1 اختيار الأسطر، 2 النتيجة
    var frozen by remember { mutableStateOf<Bitmap?>(null) }
    var lines by remember { mutableStateOf<List<LB>>(emptyList()) }
    val sel = remember { mutableStateListOf<Int>() }
    var shown by remember { mutableStateOf<Bitmap?>(null) }
    var text by remember { mutableStateOf("") }; var tr by remember { mutableStateOf("") }; var sol by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf(0.9f) }; var female by remember { mutableStateOf(true) }
    var camOk by remember { mutableStateOf(ContextCompat.checkSelfPermission(c, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val spk = remember { Speaker(c) }
    val pv = remember { PreviewView(c).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; scaleType = PreviewView.ScaleType.FILL_CENTER } }
    fun stopCam() { try { provider?.unbindAll() } catch (_: Throwable) {} }
    DisposableEffect(Unit) { onDispose { spk.close(); try { provider?.unbindAll() } catch (_: Throwable) {} } }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> camOk = ok; if (!ok) msg = "فعّل إذن الكاميرا أو اختر صورة من المعرض" }
    LaunchedEffect(camOk, phase, gal) {
        if (camOk && phase == 0 && gal == null) {
            val f = ProcessCameraProvider.getInstance(c)
            f.addListener({
                try { val pr = f.get(); provider = pr; pr.unbindAll()
                    pr.bindToLifecycle(life, CameraSelector.DEFAULT_BACK_CAMERA, Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) })
                } catch (_: Throwable) { msg = "تعذّر تشغيل الكاميرا، اختر صورة من المعرض" }
            }, ContextCompat.getMainExecutor(c))
        }
    }
    LaunchedEffect(Unit) { if (!camOk) perm.launch(Manifest.permission.CAMERA) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) scope.launch { val b = withContext(Dispatchers.IO) { loadBmp(c, u) }; if (b == null) msg = "ما قدرت أفتح الصورة" else { stopCam(); gal = b; pts.clear(); msg = "" } }
    }
    fun restart() { phase = 0; frozen = null; shown = null; lines = emptyList(); sel.clear(); pts.clear(); text = ""; tr = ""; sol = ""; msg = ""; busy = "" }

    /** النتيجة: نص الأسطر المحددة ثم قراءة أو حل (الحل برمجي بدون إنترنت) */
    fun finishSel() {
        val b = frozen ?: return
        val chosen = sel.sorted().mapNotNull { lines.getOrNull(it) }
        if (chosen.isEmpty()) { msg = "ما تحدد أي سطر، اضغط على الأسطر أو ارسم حولها"; return }
        msg = ""; phase = 2; tr = ""
        if (mode == "math") {
            val per = chosen.map { l -> val cl = MathSolver.clean(l.text); if (cl.isBlank()) "" else MathSolver.solve(cl) }
            val answers = per.map { MathSolver.short(it) }
            text = chosen.map { MathSolver.clean(it.text) }.filter { it.isNotBlank() }.joinToString("\n")
            sol = per.filter { it.isNotBlank() }.joinToString("\n\n──────\n\n")
            if (text.isBlank()) { text = chosen.joinToString("\n") { it.text }; msg = "ما لقيت معادلة واضحة بالتحديد، صحّح النص بالحقل واضغط حل" }
            shown = buildPreview(b, chosen, answers)
        } else {
            text = chosen.joinToString("\n") { it.text }; sol = ""
            shown = buildPreview(b, chosen, null)
        }
    }

    /** يثبّت اللقطة ويكتشف الأسطر؛ إذا كان المستخدم رسم حول السؤال تتحدد الأسطر داخله تلقائياً */
    fun capture() {
        val src: Bitmap = gal ?: pv.bitmap ?: run { msg = "الكاميرا لسه ما اشتغلت، انتظر ثانية"; return }
        val b = src.copy(Bitmap.Config.ARGB_8888, false)
        val k = b.width.toFloat() / box.width.coerceAtLeast(1)
        val poly = pts.map { Offset(it.x * k, it.y * k) }
        stopCam(); frozen = b; sel.clear(); msg = ""; busy = "جاري قراءة الصفحة..."; phase = 1
        scope.launch {
            val ls = withContext(Dispatchers.Default) { ocrLines(b) }
            lines = ls; busy = ""
            if (ls.isEmpty()) { msg = "ما قدرت أقرأ شي، قرّب الكاميرا وخلّي الإضاءة أحسن"; return@launch }
            if (poly.size >= 8) {
                ls.forEachIndexed { i, l -> if (inPoly(l.r.exactCenterX(), l.r.exactCenterY(), poly)) sel.add(i) }
                if (sel.isNotEmpty()) finishSel()
            }
            pts.clear()
        }
    }

    Scroll {
        PageHead(if (mode == "math") "ماسح الرياضيات" else "ماسح القراءة", when (phase) { 0 -> "حدّد السؤال بإصبعك أو اضغط تحديد ذكي"; 1 -> "اضغط على الأسطر المطلوبة أو ارسم حولها"; else -> "تم تثبيت التحديد" }, { spk.stop(); back() })
        if (phase == 0) {
            val ratio = gal?.let { it.width.toFloat() / it.height } ?: 0.75f
            Box(Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(22.dp)).background(androidx.compose.ui.graphics.Color.Black).onSizeChanged { box = it }
                .pointerInput(gal) { detectDragGestures(onDragStart = { pts.clear(); pts.add(it) }, onDrag = { ch, _ -> ch.consume(); val l = pts.lastOrNull(); if (l == null || (ch.position - l).getDistance() > 8f) pts.add(ch.position) }) }) {
                if (gal != null) androidx.compose.foundation.Image(gal!!.asImageBitmap(), null, Modifier.fillMaxSize())
                else if (camOk) AndroidView({ pv }, Modifier.fillMaxSize())
                else T("الكاميرا غير مفعّلة", 15.sp, FontWeight.Bold, androidx.compose.ui.graphics.Color.White, Modifier.align(Alignment.Center))
                Canvas(Modifier.fillMaxSize()) { drawLasso(pts) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ChipFill("مسح التحديد", false) { pts.clear() } }
                Box(Modifier.weight(1f)) { ChipFill(if (gal != null) "الكاميرا" else "من المعرض", false) { if (gal != null) { gal = null; pts.clear() } else pick.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { PrimaryBtn("تحديد ذكي") { pts.clear(); capture() } }
                Box(Modifier.weight(1f)) { PrimaryBtn("حفظ") { if (pts.size < 8) msg = "حدّد السؤال بإصبعك أولاً أو اضغط تحديد ذكي" else capture() } }
            }
            Msg(msg)
            return@Scroll
        }
        val fb = frozen
        if (phase == 1 && fb != null) {
            Box(Modifier.fillMaxWidth().aspectRatio(fb.width.toFloat() / fb.height).clip(RoundedCornerShape(22.dp)).onSizeChanged { box = it }
                .pointerInput(lines) {
                    detectTapGestures { o -> val k = fb.width.toFloat() / box.width.coerceAtLeast(1); val x = o.x * k; val y = o.y * k
                        val i = lines.indexOfFirst { it.r.contains(x.toInt(), y.toInt()) || (Math.abs(it.r.centerY() - y) < it.r.height() * 0.7f && x in it.r.left - 20f..it.r.right + 20f) }
                        if (i >= 0) { if (sel.contains(i)) sel.remove(i) else sel.add(i) } }
                }
                .pointerInput(lines) { detectDragGestures(onDragStart = { pts.clear(); pts.add(it) }, onDrag = { ch, _ -> ch.consume(); val l = pts.lastOrNull(); if (l == null || (ch.position - l).getDistance() > 8f) pts.add(ch.position) },
                    onDragEnd = { val k = fb.width.toFloat() / box.width.coerceAtLeast(1); val poly = pts.map { Offset(it.x * k, it.y * k) }
                        if (poly.size >= 8) lines.forEachIndexed { i, l -> if (inPoly(l.r.exactCenterX(), l.r.exactCenterY(), poly) && !sel.contains(i)) sel.add(i) }; pts.clear() }) }) {
                androidx.compose.foundation.Image(fb.asImageBitmap(), null, Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    val k = size.width / fb.width
                    lines.forEachIndexed { i, l ->
                        val on = sel.contains(i)
                        drawRoundRect(if (on) p.acc.copy(alpha = .22f) else androidx.compose.ui.graphics.Color(0x22FFFFFF), androidx.compose.ui.geometry.Offset(l.r.left * k - 4, l.r.top * k - 3), androidx.compose.ui.geometry.Size(l.r.width() * k + 8, l.r.height() * k + 6), androidx.compose.ui.geometry.CornerRadius(8f))
                        drawRoundRect(if (on) p.acc else androidx.compose.ui.graphics.Color(0xFFFFFFFF), androidx.compose.ui.geometry.Offset(l.r.left * k - 4, l.r.top * k - 3), androidx.compose.ui.geometry.Size(l.r.width() * k + 8, l.r.height() * k + 6), androidx.compose.ui.geometry.CornerRadius(8f), style = Stroke(width = if (on) 4f else 2f))
                    }
                    drawLasso(pts)
                }
            }
            if (busy.isNotEmpty()) T(busy, 15.sp, FontWeight.Bold, p.acc)
            T(if (sel.isEmpty()) "اضغط على الأسطر أو ارسم حولها حتى تحددها" else cnt(sel.size, "سطر محدد", "أسطر محددة"), 14.sp, FontWeight.SemiBold, p.tx2, modifier = Modifier.fillMaxWidth(), align = androidx.compose.ui.text.style.TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                SmallChip("تحديد الكل", false) { sel.clear(); sel.addAll(lines.indices) }
                SmallChip("مسح التحديد", false) { sel.clear() }
                SmallChip("تصوير جديد", false) { restart(); gal = null }
            }
            PrimaryBtn(if (sel.isEmpty()) "تم" else "تم · استخراج النص") { finishSel() }
            Msg(msg)
            return@Scroll
        }
        shown?.let { androidx.compose.foundation.Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { ChipFill("تعديل التحديد", false) { phase = 1; text = ""; tr = ""; sol = ""; msg = "" } }
            Box(Modifier.weight(1f)) { ChipFill("تصوير جديد", false) { restart(); gal = null } }
        }
        if (busy.isNotEmpty()) Glass(Modifier.fillMaxWidth()) { T(busy, 15.sp, FontWeight.Bold, p.acc) }
        Msg(msg)
        if (mode == "math") {
            Glass(Modifier.fillMaxWidth()) {
                T("المعادلة المقروءة (صحّحها إذا القراءة غلط)", 14.sp, FontWeight.Bold, p.tx2)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.field).padding(12.dp)) {
                    BasicTextField(text, { text = it }, Modifier.fillMaxWidth(), cursorBrush = SolidColor(p.acc), textStyle = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = p.tx))
                }
                Spacer(Modifier.height(10.dp))
                PrimaryBtn("حل") { sol = MathSolver.solve(text) }
            }
            if (sol.isNotEmpty()) Glass(Modifier.fillMaxWidth()) {
                T("الحل", 14.sp, FontWeight.Bold, p.tx2)
                androidx.compose.foundation.text.selection.SelectionContainer { T(sol, 17.sp, FontWeight.SemiBold) }
            }
        } else {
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
                PrimaryBtn("اقرأ لي") { if (!spk.say(text, "en", rate, female)) msg = "صوت القراءة غير جاهز، جرّب بعد ثانية أو ثبّت صوت إنجليزي من إعدادات الجهاز" }
                Spacer(Modifier.height(8.dp))
                ChipFill("ترجمة للعربي", false) {
                    busy = "جاري الترجمة..."; scope.launch { val r = withContext(Dispatchers.IO) { Translate.run(text, "en", "ar") }; busy = ""; if (r == null) msg = "تعذّرت الترجمة، تأكد من الإنترنت" else tr = r } }
            }
            if (tr.isNotEmpty()) Glass(Modifier.fillMaxWidth()) {
                T("الترجمة", 14.sp, FontWeight.Bold, p.tx2)
                androidx.compose.foundation.text.selection.SelectionContainer { T(tr, 17.sp, FontWeight.SemiBold) }
                Spacer(Modifier.height(8.dp))
                ChipFill("اقرأ الترجمة بالعربي", false) { if (!spk.say(tr, "ar", rate, female)) msg = "صوت عربي غير مثبّت بالجهاز" }
            }
        }
    }
}

private fun DrawScope.drawLasso(pts: List<Offset>) {
    if (pts.size < 2) return
    val path = androidx.compose.ui.graphics.Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y) }
    drawPath(path, androidx.compose.ui.graphics.Color(0x88000000), style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, androidx.compose.ui.graphics.Color.White, style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** صفحة اختيار الماسح من شاشة الدخول (بدون تسجيل دخول) */
@Composable
fun PublicScanner(back: () -> Unit) {
    var m by remember { mutableStateOf("") }
    if (m.isNotEmpty()) { StudyScanner("", m) { m = "" }; return }
    PageHead("ماسح الدراسة", "بدون تسجيل دخول", back)
    ButtonList(listOf(Row3("ماسح القراءة", Ic.scan, 0, "يقرأ السؤال ويترجمه") { m = "read" }, Row3("ماسح الرياضيات", Ic.star, 2, "يحل المعادلات ويكتب الجواب بجنب السؤال") { m = "math" }))
}
