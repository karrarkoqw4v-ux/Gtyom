package com.alfarabi.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.util.LruCache
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.URL

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.loadTheme(this); Store.loadCached(this)
        try { androidx.work.WorkManager.getInstance(this).cancelUniqueWork("afn_check") } catch (_: Throwable) {}
        GuardWorker.schedule(this)
        AppState.startService(this); AppState.fromIntent(intent)
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
        applyBars()
        setContent {
            var dark by remember { mutableStateOf(Store.dark) }
            var acc by remember { mutableStateOf(Store.session(this)) }
            val den = androidx.compose.ui.platform.LocalDensity.current
            CompositionLocalProvider(LocalPal provides if (dark) DarkPal else LightPal, LocalLayoutDirection provides LayoutDirection.Rtl,
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(den.density, minOf(den.fontScale, 1f) * 0.85f)) {
                val a = acc
                var intro by rememberSaveable { mutableStateOf(false) }
                if (intro) IntroSplash { intro = false }
                else if (a == null) LoginFlow { acc = it; AppState.startService(this) }
                else AppShell(a, dark, onDark = { dark = it; Store.setDark(this, it); applyBars() }, onLogout = { AppState.stopService(this); Store.logout(this); acc = null })
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); AppState.fromIntent(intent) }
    override fun onResume() { super.onResume(); AppState.fg = true }
    override fun onPause() { super.onPause(); AppState.fg = false }

    private fun applyBars() {
        val s = if (Store.dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(s, s)
    }
}

/** تحديث البيانات بالخلفية: كل دقيقة، ويرجّع رقم نسخة حتى تتحدث الشاشات */
@Composable
fun rememberDataVersion(): Int {
    val c = LocalContext.current; var v by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            val ok = withContext(Dispatchers.IO) { val a = Store.refreshSchool(c); val b = Store.refreshRecs(c); a || b }
            if (ok) v++
            delay(60_000)
        }
    }
    return v
}

/** تحميل الصور (روابط أو data:) مع ذاكرة مؤقتة */
object Img {
    private val cache = LruCache<String, Bitmap>(40)
    fun load(src: String): Bitmap? {
        cache.get(src)?.let { return it }
        val b = try {
            if (src.startsWith("/")) { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(src, o); var sm = 1; while (maxOf(o.outWidth, o.outHeight) / sm > 2400) sm *= 2; BitmapFactory.decodeFile(src, BitmapFactory.Options().apply { inSampleSize = sm }) }
            else if (src.startsWith("data:")) { val raw = Base64.decode(src.substringAfter(","), Base64.DEFAULT); BitmapFactory.decodeByteArray(raw, 0, raw.size) }
            else if (src.startsWith("http")) URL(src).openStream().use { decodeSampled(it.readBytes()) } else null
        } catch (_: Throwable) { null }
        if (b != null) cache.put(src, b); return b
    }
    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        var s = 1; while (o.outWidth / s > 1400) s *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = s })
    }
}

@Composable
fun NetImage(src: String, modifier: Modifier, crop: Boolean = true, fill: Boolean = false, desc: String? = null) {
    var bmp by remember(src) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(src) { if (src.isNotEmpty()) bmp = withContext(Dispatchers.IO) { Img.load(src) } }
    /* fill: الصورة تاخذ عرض البطاقة كامل بنسبة أبعادها الحقيقية */
    bmp?.let { Image(it.asImageBitmap(), desc, if (fill && it.width > 0) modifier.aspectRatio(it.width.toFloat() / it.height) else modifier, contentScale = if (crop || fill) ContentScale.Crop else ContentScale.Fit) }
}
