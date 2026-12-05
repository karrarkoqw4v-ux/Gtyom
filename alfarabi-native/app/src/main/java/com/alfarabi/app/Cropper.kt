package com.alfarabi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** قياسات جاهزة: الاسم + النسبة (عرض÷ارتفاع) */
val RATIO_SQUARE = listOf("مربع 1:1" to 1f)
val RATIO_COVER = listOf("غلاف عريض 3:1" to 3f, "عريض 16:9" to 16f / 9f, "أفقي 4:3" to 4f / 3f, "مربع 1:1" to 1f)

/** يختار صورة من المعرض ويفتح نافذة القص (تكبير/تحريك + اختيار القياس) ثم يرجع الصورة كنص data: */
@Composable
fun rememberCropPicker(ratios: List<Pair<String, Float>>, maxW: Int, onResult: (String) -> Unit): () -> Unit {
    var uri by remember { mutableStateOf<Uri?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) uri = u }
    uri?.let { u -> CropSheet(u, ratios, maxW, { uri = null }) { onResult(it); uri = null } }
    return { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

private fun decode(c: Context, uri: Uri): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    var sm = 1; while (maxOf(o.outWidth, o.outHeight) / sm > 2600) sm *= 2
    c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sm }) }
} catch (_: Throwable) { null }

private fun srcRect(b: Bitmap, w: Float, h: Float, zoom: Float, ox: Float, oy: Float): RectF {
    val k = maxOf(w / b.width, h / b.height) * zoom
    val sw = minOf(w / k, b.width.toFloat()); val sh = minOf(h / k, b.height.toFloat())
    val mx = (b.width - sw) / 2f; val my = (b.height - sh) / 2f
    val cx = b.width / 2f - (ox / k).coerceIn(-mx, mx); val cy = b.height / 2f - (oy / k).coerceIn(-my, my)
    return RectF(cx - sw / 2, cy - sh / 2, cx + sw / 2, cy + sh / 2)
}

@Composable
fun CropSheet(uri: Uri, ratios: List<Pair<String, Float>>, maxW: Int, cancel: () -> Unit, done: (String) -> Unit) {
    val c = LocalContext.current; val p = P
    val bmp by produceState<Bitmap?>(null, uri) { value = withContext(Dispatchers.IO) { decode(c, uri) } }
    var ri by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }; var ox by remember { mutableFloatStateOf(0f) }; var oy by remember { mutableFloatStateOf(0f) }
    var vw by remember { mutableFloatStateOf(1f) }; var vh by remember { mutableFloatStateOf(1f) }
    var msg by remember { mutableStateOf("") }
    val r = ratios[ri].second
    Dialog(cancel, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(Modifier.fillMaxSize().background(if (p.dark) Color(0xFF1B1713) else Color(0xFFFFFAF3)).statusBarsPadding().navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T("اختر القياس وحرّك الصورة", 20.sp, FontWeight.ExtraBold)
                if (ratios.size > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ratios.forEachIndexed { i, (n, _) -> Box(Modifier.weight(1f)) { ChipFill(n, ri == i) { ri = i; zoom = 1f; ox = 0f; oy = 0f } } }
                }
                val b = bmp
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    if (b == null) T("جاري التحميل...", 15.sp, FontWeight.SemiBold, p.tx2)
                    else Canvas(Modifier.fillMaxWidth().aspectRatio(r).clip(RoundedCornerShape(14.dp)).background(Color.Black).onSizeChanged { vw = it.width.toFloat().coerceAtLeast(1f); vh = it.height.toFloat().coerceAtLeast(1f) }
                        .pointerInput(b, ri) {
                            detectTransformGestures { _, pan, z, _ ->
                                zoom = (zoom * z).coerceIn(1f, 6f)
                                val k = maxOf(vw / b.width, vh / b.height) * zoom
                                val mx = maxOf(0f, (b.width * k - vw) / 2f); val my = maxOf(0f, (b.height * k - vh) / 2f)
                                ox = (ox + pan.x).coerceIn(-mx, mx); oy = (oy + pan.y).coerceIn(-my, my)
                            }
                        }) {
                        val rc = srcRect(b, vw, vh, zoom, ox, oy)
                        drawImage(b.asImageBitmap(), IntOffset(rc.left.toInt(), rc.top.toInt()), IntSize(rc.width().toInt().coerceAtLeast(1), rc.height().toInt().coerceAtLeast(1)),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    }
                }
                T("اسحب لتحريك الصورة وبإصبعين للتكبير والتصغير", 13.sp, FontWeight.SemiBold, p.tx2)
                Msg(msg)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        PrimaryBtn("تم") {
                            val bb = bmp ?: return@PrimaryBtn
                            try {
                                val rc = srcRect(bb, vw, vh, zoom, ox, oy)
                                val x = rc.left.toInt().coerceIn(0, bb.width - 1); val y = rc.top.toInt().coerceIn(0, bb.height - 1)
                                val w = rc.width().toInt().coerceIn(1, bb.width - x); val h = rc.height().toInt().coerceIn(1, bb.height - y)
                                val cr = Bitmap.createBitmap(bb, x, y, w, h)
                                val ow = minOf(maxW, w).coerceAtLeast(16); val oh = (ow / r).toInt().coerceAtLeast(16)
                                val sc = Bitmap.createScaledBitmap(cr, ow, oh, true)
                                val out = java.io.ByteArrayOutputStream(); sc.compress(Bitmap.CompressFormat.JPEG, 80, out)
                                done("data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
                            } catch (_: Throwable) { msg = "تعذّر قص الصورة" }
                        }
                    }
                    Box(Modifier.weight(1f)) { ChipFill("إلغاء", false) { cancel() } }
                }
            }
        }
    }
}
