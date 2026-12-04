package com.alfarabi.app

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * تحديث التطبيق نفسه (APK) تلقائياً: يقرأ ملف الإصدار الأخير من المستودع (alfarabi-native/apk/latest.json)،
 * وإذا كان أحدث من المثبّت يعرض نافذة «تحديث جديد»، يحمّله مع شريط تقدّم ويتحقق من البصمة (SHA-256) ثم يفتح التثبيت.
 * (أندرويد يشترط ضغطة المستخدم على «تثبيت»؛ لا يمكن التثبيت الصامت.)
 */
object Updater {
    /* النسخة الرسمية تتحدّث من قناة التحديث الرسمية، والتجريبية (.n) من قناتها المنفصلة */
    private val MANIFEST = "https://raw.githubusercontent.com/karrarkoqw4v-ux/Gtyom/claude/hala-yweuvu/" + (if (BuildConfig.OFFICIAL) "alfarabi/dist/latest.json" else "alfarabi-native/apk/latest.json")

    data class Info(val code: Long, val name: String, val url: String, val sha: String, val size: Long)

    fun currentCode(c: Context): Long = try {
        val i = c.packageManager.getPackageInfo(c.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) i.longVersionCode else @Suppress("DEPRECATION") i.versionCode.toLong()
    } catch (_: Throwable) { 0L }

    fun fetch(): Info? = try {
        val c = URL(MANIFEST + "?t=" + System.currentTimeMillis()).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 10000; c.useCaches = false
        if (c.responseCode != 200) null else {
            val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            Info(o.optLong("versionCode"), o.optString("versionName"), o.optString("url"), o.optString("sha256").lowercase(), o.optLong("size"))
        }
    } catch (_: Throwable) { null }

    fun apkFile(c: Context) = File(c.cacheDir, "update.apk")

    /** تحميل مع تقدّم؛ يرجّع الملف بعد التحقق من البصمة أو null عند الفشل */
    fun download(c: Context, info: Info, onProgress: (Int) -> Unit): File? = try {
        val f = apkFile(c); f.delete()
        val con = URL(info.url).openConnection() as HttpURLConnection
        con.connectTimeout = 10000; con.readTimeout = 20000; con.instanceFollowRedirects = true
        if (con.responseCode != 200) null else {
            val total = if (con.contentLengthLong > 0) con.contentLengthLong else info.size
            val md = MessageDigest.getInstance("SHA-256")
            var got = 0L; var last = -1
            con.inputStream.use { ins ->
                FileOutputStream(f).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = ins.read(buf); if (n < 0) break
                        out.write(buf, 0, n); md.update(buf, 0, n); got += n
                        if (total > 0) { val p = (got * 100 / total).toInt().coerceIn(0, 100); if (p != last) { last = p; onProgress(p) } }
                    }
                }
            }
            val sha = md.digest().joinToString("") { "%02x".format(it) }
            if (info.sha.isNotEmpty() && sha != info.sha) { f.delete(); null } else f
        }
    } catch (_: Throwable) { null }

    /** يفتح مثبّت النظام. false إذا يحتاج المستخدم يسمح «بتثبيت التطبيقات» لهذا التطبيق أولاً */
    fun install(a: Activity, f: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26 && !a.packageManager.canRequestPackageInstalls()) {
            try { a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName))) } catch (_: Throwable) {}
            return false
        }
        val u = FileProvider.getUriForFile(a, a.packageName + ".fp", f)
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        a.startActivity(i)
        return true
    }
}

/**
 * مهمة التنزيل: تعيش خارج الشاشات (ما تنقطع إذا تحدّثت الصفحة أو انتقلت لصفحة ثانية)،
 * تكمل من نفس النقطة إذا انقطع النت (Range)، ويقدر المستخدم يوقفها مؤقتاً ويرجّع يشغلها.
 */
object UpdateJob {
    var state by androidx.compose.runtime.mutableStateOf("")   // "" | down | paused | ready | fail
    var pct by androidx.compose.runtime.mutableIntStateOf(0)
    var got by androidx.compose.runtime.mutableLongStateOf(0L)
    var total by androidx.compose.runtime.mutableLongStateOf(0L)
    var info: Updater.Info? = null
    @Volatile private var run = 0

    private fun part(c: Context) = File(c.cacheDir, "update.part")

    fun start(c: Context, i: Updater.Info) {
        val app = c.applicationContext
        if (state == "down") return
        if (info?.code != i.code) { part(app).delete(); got = 0 }
        info = i; state = "down"; val my = ++run
        Thread {
            var tries = 0
            while (my == run) {
                val r = step(app, i, my)
                if (r == 1) { val f = finish(app, i); state = if (f != null) "ready" else "fail"; if (f == null) { part(app).delete(); got = 0; pct = 0 }; break }
                if (r == 2 || my != run) break // إيقاف مؤقت
                tries++; if (tries > 40) { state = "fail"; break }
                try { Thread.sleep(minOf(15000L, 2000L * tries)) } catch (_: InterruptedException) {}
            }
        }.also { it.isDaemon = true }.start()
    }
    fun pause() { run++; if (state == "down") state = "paused" }
    fun cancel(c: Context) { run++; part(c).delete(); got = 0; pct = 0; state = "" }

    /** 1 = اكتمل، 2 = توقف بطلب المستخدم، 0 = انقطع (نعيد المحاولة) */
    private fun step(c: Context, i: Updater.Info, my: Int): Int = try {
        val f = part(c); val have = if (f.exists()) f.length() else 0L
        val con = URL(i.url).openConnection() as HttpURLConnection
        con.connectTimeout = 15000; con.readTimeout = 30000; con.instanceFollowRedirects = true; con.useCaches = false
        if (have > 0) con.setRequestProperty("Range", "bytes=$have-")
        val code = con.responseCode
        val append = code == 206
        if (code != 200 && code != 206) 0 else {
            val len = con.contentLengthLong
            total = if (append && len > 0) have + len else if (len > 0) len else i.size
            var g = if (append) have else 0L; got = g
            con.inputStream.use { ins ->
                java.io.FileOutputStream(f, append).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (my != run) return@use
                        val n = ins.read(buf); if (n < 0) break
                        out.write(buf, 0, n); g += n; got = g
                        if (total > 0) pct = (g * 100 / total).toInt().coerceIn(0, 100)
                    }
                }
            }
            if (my != run) 2 else if (total <= 0 || g >= total) 1 else 0
        }
    } catch (_: Throwable) { if (my != run) 2 else 0 }

    private fun finish(c: Context, i: Updater.Info): File? {
        val f = part(c)
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { ins -> val b = ByteArray(64 * 1024); while (true) { val n = ins.read(b); if (n < 0) break; md.update(b, 0, n) } }
        val sha = md.digest().joinToString("") { "%02x".format(it) }
        if (i.sha.isNotEmpty() && sha != i.sha) return null
        val out = Updater.apkFile(c); out.delete(); return if (f.renameTo(out)) out else null
    }
}

/** بطاقة التحديث: تفحص وتنزّل (مع إيقاف/تشغيل) وتثبّت نسخة أحدث */
@androidx.compose.runtime.Composable
fun UpdateCard(auto: Boolean = false) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var info by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(UpdateJob.info) }
    var state by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(if (auto) "" else "idle") }
    fun check() {
        if (!auto || state.isNotEmpty()) state = "checking"
        scope.launch {
            val i = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Updater.fetch() }
            info = i
            state = when { i == null -> if (auto) "" else "fail"; i.code > Updater.currentCode(c) -> "new"; else -> if (auto) "" else "latest" }
        }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (auto && UpdateJob.state.isEmpty()) check() }
    val job = UpdateJob.state
    val st = if (job.isNotEmpty() && job != "fail") job else if (job == "fail" && state == "new") "jfail" else state
    // انتهى التنزيل: نفتح التثبيت مباشرة مرة وحدة
    androidx.compose.runtime.LaunchedEffect(job) { if (job == "ready") (c as? android.app.Activity)?.let { Updater.install(it, Updater.apkFile(c)) } }
    if (st.isEmpty()) return
    val p = P
    val mb = { b: Long -> "%.1f".format(java.util.Locale.US, b / 1048576f) }
    Glass(androidx.compose.ui.Modifier.fillMaxWidth(), pad = 14.dp) {
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Badge(Ic.upd, Tints[2].first, Tints[2].second, 40.dp); androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width(12.dp))
            androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.weight(1f)) {
                T(when (st) { "new" -> "تحديث جديد متوفر"; "latest" -> "تطبيقك محدّث"; "fail" -> "تعذّر فحص التحديثات"; "jfail" -> "توقف التنزيل"; "checking" -> "جاري الفحص..."; "down" -> "جاري التنزيل ${UpdateJob.pct}%"; "paused" -> "التنزيل متوقف مؤقتاً ${UpdateJob.pct}%"; "ready" -> "التحديث جاهز للتثبيت"; else -> "تحديث التطبيق" }, 16.sp, androidx.compose.ui.text.font.FontWeight.ExtraBold)
                T(when (st) {
                    "down", "paused" -> mb(UpdateJob.got) + " من " + mb(UpdateJob.total) + " م.ب · الإصدار " + (UpdateJob.info?.name ?: "")
                    "new", "ready" -> "الإصدار " + ((UpdateJob.info ?: info)?.name ?: "") + ((UpdateJob.info ?: info)?.size?.takeIf { it > 0 }?.let { " · " + mb(it) + " م.ب" } ?: "")
                    "fail" -> "تأكد من الإنترنت وحاول مرة ثانية"; "jfail" -> "تأكد من الإنترنت واضغط «متابعة التنزيل»"
                    else -> "الإصدار الحالي " + appVersion(c) }, 13.sp, androidx.compose.ui.text.font.FontWeight.SemiBold, p.tx2)
            }
        }
        if (st == "down" || st == "paused") {
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(10.dp))
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxWidth().height(8.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(p.field)) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxHeight().fillMaxWidth(UpdateJob.pct / 100f).clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(p.accB))
            }
        }
        androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(10.dp))
        when (st) {
            "new" -> PrimaryBtn("تنزيل وتثبيت") { (info ?: return@PrimaryBtn).let { UpdateJob.start(c, it) } }
            "jfail" -> PrimaryBtn("متابعة التنزيل") { (UpdateJob.info ?: info)?.let { UpdateJob.state = ""; UpdateJob.start(c, it) } }
            "down" -> androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f)) { ChipFill("⏸ إيقاف مؤقت", false) { UpdateJob.pause() } }
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f)) { ChipFill("✕ إلغاء", false) { UpdateJob.cancel(c) } }
            }
            "paused" -> androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f)) { PrimaryBtn("▶ متابعة") { UpdateJob.info?.let { UpdateJob.start(c, it) } } }
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f)) { ChipFill("✕ إلغاء", false) { UpdateJob.cancel(c) } }
            }
            "ready" -> PrimaryBtn("تثبيت") { (c as? android.app.Activity)?.let { Updater.install(it, Updater.apkFile(c)) } }
            "checking" -> {}
            else -> Chip("فحص التحديثات", false) { check() }
        }
    }
}
