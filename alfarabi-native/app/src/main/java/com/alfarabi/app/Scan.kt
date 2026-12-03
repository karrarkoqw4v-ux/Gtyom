package com.alfarabi.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** مسح الباركود: نفس تصميم النسخة القديمة (المسرح الأزرق، الأشرطة المتحركة، الزوايا الخضراء وخط المسح)
 *  ويقرأ من الكاميرا مباشرة أو من صورة بالجهاز */
@Composable
fun ScanCard(back: () -> Unit, onFound: (Student) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope(); val life = LocalLifecycleOwner.current; val p = P
    var live by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("اضغط «تشغيل الكاميرا» للبدء") }; var state by remember { mutableIntStateOf(0) } // 0 عادي، 1 نجاح، 2 خطأ
    var busy by remember { mutableStateOf(false) }
    val scanner = remember { BarcodeScanning.getClient() }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val pv = remember { PreviewView(c).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    fun stop() { try { provider?.unbindAll() } catch (_: Throwable) {}; live = false }
    DisposableEffect(Unit) { onDispose { try { provider?.unbindAll() } catch (_: Throwable) {}; scanner.close() } }

    fun onCode(raw: String) {
        if (busy || state == 1) return
        busy = true
        scope.launch {
            val st = withContext(Dispatchers.IO) { Auth.byCode(c, raw) }
            if (st == null) {
                state = 2; msg = "هذا الباركود غير موجود في قائمة الطلاب، لا يمكن الدخول"; vibrate(c, longArrayOf(0, 120, 60, 120))
                delay(2200); if (state == 2) { state = 0; msg = if (live) "وجّه الكاميرا نحو الباركود" else "اضغط «تشغيل الكاميرا» للبدء" }; busy = false
            } else {
                state = 1; msg = "تم التحقق بنجاح ✓"; vibrate(c, longArrayOf(0, 80)); stop(); delay(650); busy = false; onFound(st)
            }
        }
    }
    fun begin() {
        state = 0; msg = "جاري تشغيل الكاميرا..."
        val f = ProcessCameraProvider.getInstance(c)
        f.addListener({
            try {
                val pr = f.get(); provider = pr
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                val an = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                an.setAnalyzer(ContextCompat.getMainExecutor(c)) { px ->
                    val img = px.image
                    if (img == null || busy || state == 1) { px.close(); return@setAnalyzer }
                    scanner.process(InputImage.fromMediaImage(img, px.imageInfo.rotationDegrees))
                        .addOnSuccessListener { l -> l.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.let { onCode(it) } }
                        .addOnCompleteListener { px.close() }
                }
                pr.unbindAll(); pr.bindToLifecycle(life, CameraSelector.DEFAULT_BACK_CAMERA, preview, an)
                live = true; msg = "وجّه الكاميرا نحو الباركود"
            } catch (_: Throwable) { stop(); state = 2; msg = "تعذر تشغيل الكاميرا. جرّب اختيار صورة" }
        }, ContextCompat.getMainExecutor(c))
    }
    val camPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) begin() else { state = 2; msg = "لم يتم السماح للكاميرا. فعّل الإذن أو اختر صورة" }
    }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            msg = "جاري قراءة الصورة..."; state = 0
            try {
                scanner.process(InputImage.fromFilePath(c, uri))
                    .addOnSuccessListener { l -> val raw = l.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue; if (raw != null) onCode(raw) else { state = 2; msg = "لم أجد باركود في الصورة" } }
                    .addOnFailureListener { state = 2; msg = "لم أجد باركود في الصورة" }
            } catch (_: Throwable) { state = 2; msg = "لم أجد باركود في الصورة" }
        }
    }

    PageHead("مسح الباركود", "وجّه الكاميرا نحو الباركود وسيتم التحقق تلقائياً", { stop(); back() })
    // ===== المسرح =====
    val inf = rememberInfiniteTransition(label = "scan")
    val bar by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bar")
    val line by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "line")
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state) { if (state == 2) { repeat(3) { shake.animateTo(10f, tween(50)); shake.animateTo(-10f, tween(50)) }; shake.animateTo(0f, tween(50)) } }
    val glow = when (state) { 1 -> Color(0xFF34E0A1); 2 -> Color(0xFFEF4444); else -> Color(0x2EFFFFFF) }
    val sh = RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = 320.dp).fillMaxWidth().height(200.dp).graphicsLayer { translationX = shake.value }
            .shadow(if (state == 0) 14.dp else 24.dp, sh, ambientColor = glow, spotColor = if (state == 0) Color(0x590A285A) else glow)
            .clip(sh).background(Brush.linearGradient(listOf(Color(0xFF0B1D3A), Color(0xFF12315F)))).border(if (state == 0) 1.5.dp else 3.dp, glow, sh)) {
            if (live) AndroidView({ pv }, Modifier.fillMaxSize())
            else Row(Modifier.fillMaxSize().padding(horizontal = 34.dp), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 26) {
                    val w = when { i % 5 == 4 -> 2.dp; i % 4 == 3 -> 8.dp; i % 3 == 2 -> 3.dp; else -> 5.dp }
                    val ph = ((i % 2) * .12f + (if (i % 3 == 2) .27f else 0f) + (if (i % 5 == 4) .41f else 0f)) % 1f
                    val k = .55f + .45f * kotlin.math.abs(kotlin.math.sin(((bar + ph) * Math.PI).toFloat()))
                    Box(Modifier.width(w).fillMaxHeight(.52f * k).clip(RoundedCornerShape(2.dp)).background(Brush.verticalGradient(listOf(Color(0xFF7FD6FF), Color.White))))
                }
            }
            // الزوايا الخضراء
            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                val L = 30.dp.toPx(); val s = Stroke(4.dp.toPx(), cap = StrokeCap.Round); val g = Color(0xFF34E0A1); val r = 12.dp.toPx()
                fun corner(x: Float, y: Float, sx: Float, sy: Float) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(x, y + sy * L); lineTo(x, y + sy * r); quadraticBezierTo(x, y, x + sx * r, y); lineTo(x + sx * L, y)
                    }
                    drawPath(path, g, style = s)
                }
                corner(0f, 0f, 1f, 1f); corner(size.width, 0f, -1f, 1f); corner(0f, size.height, 1f, -1f); corner(size.width, size.height, -1f, -1f)
                if (state != 1) {
                    val y = size.height * (.1f + .8f * line)
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xA634E0A1), Color.Transparent)), Offset(size.width * .04f, y - 9.dp.toPx()), Size(size.width * .92f, 18.dp.toPx()))
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, g, Color.Transparent)), Offset(size.width * .04f, y - 1.5.dp.toPx()), Size(size.width * .92f, 3.dp.toPx()))
                }
            }
            if (state == 1) Box(Modifier.fillMaxSize().background(Color(0x5534E0A1)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0xFF16A36A)), contentAlignment = Alignment.Center) { T("✓", 34.sp, FontWeight.ExtraBold, Color.White) }
            }
        }
    }
    T(msg, 14.5.sp, FontWeight.Bold, when (state) { 1 -> Color(0xFF0B8060); 2 -> Color(0xFFDC2626); else -> p.tx2 }, Modifier.fillMaxWidth(), TextAlign.Center)
    if (!live && state != 1) PrimaryBtn("تشغيل الكاميرا") {
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) begin() else camPerm.launch(Manifest.permission.CAMERA)
    }
    if (state != 1) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.gl2).border(1.dp, p.glb, RoundedCornerShape(16.dp)).clickable {
        pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
    }.padding(14.dp), contentAlignment = Alignment.Center) { T("أو اختر صورة الباركود من الجهاز", 15.sp, FontWeight.ExtraBold, p.tx) }
}

fun vibrate(c: android.content.Context, pattern: LongArray) {
    try {
        val v = if (android.os.Build.VERSION.SDK_INT >= 31) (c.getSystemService(android.os.VibratorManager::class.java)).defaultVibrator else @Suppress("DEPRECATION") c.getSystemService(android.os.Vibrator::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1)) else @Suppress("DEPRECATION") v.vibrate(pattern, -1)
    } catch (_: Throwable) {}
}
