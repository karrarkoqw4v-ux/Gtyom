package com.alfarabi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* =====================================================================
   الملازم: نفس مسارات الويب
   handouts/<id> = معلومات الملزمة، handout_files/<id>/c<i> = أجزاء الملف (base64 لكل 1MB)
   ===================================================================== */
data class Hd(val o: JSONObject) {
    val id get() = o.optString("id"); val name get() = o.optString("name"); val teacher get() = o.optString("teacher")
    val cat get() = o.optString("cat"); val cover get() = o.optString("cover"); val pages get() = o.optInt("pages")
    val size get() = o.optLong("size"); val chunks get() = o.optInt("chunks"); val upd get() = o.optLong("upd")
    val fv get() = o.optLong("fv").let { if (it > 0) it else upd }
    val by get() = o.opt("by")?.toString() ?: ""; val byName get() = o.optString("byName")
    val rates: List<Int> get() = o.optJSONObject("rat")?.let { r -> r.keys().asSequence().map { r.optInt(it) }.filter { it in 1..5 }.toList() } ?: emptyList()
    fun myRate(uid: String) = o.optJSONObject("rat")?.optInt("u" + Net.okKey(uid)) ?: 0
}

object Handouts {
    val CATS = listOf("ملزمة منهجية", "ملزمة اختبارات", "ملزمة مراجعة", "أسئلة وزارية", "أخرى")
    private const val CHUNK = 1024 * 1024

    fun list(c: Context): List<Hd>? {
        val t = Net.get(c, "handouts", timeout = 30000) ?: return null
        val o = Net.obj(t) ?: return emptyList()
        return o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.filter { it.optString("id").isNotEmpty() }.map { Hd(it) }.sortedByDescending { it.upd }.toList()
    }

    fun file(c: Context, h: Hd) = File(File(c.filesDir, "hd").apply { mkdirs() }, h.id + "_" + h.fv + ".pdf")

    /** ينزّل الملزمة (أو يستعمل النسخة المحفوظة بالجهاز) */
    fun download(c: Context, h: Hd, progress: (Float) -> Unit): File? {
        val f = file(c, h); if (f.exists() && f.length() > 0) return f
        f.parentFile?.listFiles()?.filter { it.name.startsWith(h.id + "_") }?.forEach { it.delete() }
        val tmp = File(f.path + ".part"); tmp.delete()
        try {
            tmp.outputStream().use { out ->
                for (i in 0 until h.chunks) {
                    var s: String? = null
                    for (t in 0..3) { s = Net.get(c, "handout_files/${h.id}/c$i", timeout = 60000); if (s != null && s.length > 2) break }
                    if (s == null || s.length < 3) return null
                    out.write(Base64.decode(org.json.JSONTokener(s).nextValue() as String, Base64.DEFAULT))
                    progress((i + 1f) / h.chunks)
                }
            }
            tmp.renameTo(f); return f
        } catch (_: Throwable) { tmp.delete(); return null }
    }

    fun rate(c: Context, h: Hd, uid: String, n: Int) = Net.put(c, "handouts/${h.id}/rat/u" + Net.okKey(uid), n.toString())

    /** صورة الغلاف من الصفحة الأولى (عرض 240) + عدد الصفحات */
    fun coverOf(f: File): Pair<String, Int> = try {
        ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                val n = r.pageCount
                val pg = r.openPage(0); val w = 240; val h = (w * pg.height.toFloat() / pg.width).toInt().coerceAtLeast(1)
                val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.WHITE)
                pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); pg.close()
                val out = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 60, out)
                ("data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)) to n
            }
        }
    } catch (_: Throwable) { "" to 0 }

    /** رفع ملزمة جديدة أو تحديث ملف موجودة */
    fun upload(c: Context, a: Account, uri: Uri, old: Hd?, name: String, teacher: String, cat: String, progress: (Float) -> Unit): String? {
        val f = File(c.cacheDir, "up.pdf")
        try { c.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { i.copyTo(it) } } ?: return "تعذّرت قراءة الملف" } catch (_: Throwable) { return "تعذّرت قراءة الملف" }
        if (f.length() > 300L * 1024 * 1024) return "حجم الملف أكبر من 300 ميغا"
        val (cover, pages) = coverOf(f)
        if (pages == 0) return "الملف ليس PDF صالح"
        val id = old?.id ?: ("h" + System.currentTimeMillis())
        val n = ((f.length() + CHUNK - 1) / CHUNK).toInt()
        f.inputStream().use { ins ->
            val buf = ByteArray(CHUNK)
            for (i in 0 until n) {
                var got = 0; while (got < CHUNK) { val r = ins.read(buf, got, CHUNK - got); if (r < 0) break; got += r }
                val body = JSONObject.quote(Base64.encodeToString(buf, 0, got, Base64.NO_WRAP))
                var ok = false; for (t in 0..2) { if (Net.put(c, "handout_files/$id/c$i", body, 300000)) { ok = true; break } }
                if (!ok) { if (old == null) Net.put(c, "handout_files/$id", "null"); return "تعذّر الرفع، تأكد من الإنترنت" }
                progress((i + 1f) / n)
            }
        }
        val now = System.currentTimeMillis()
        if (old != null) {
            for (i in n until old.chunks) Net.put(c, "handout_files/$id/c$i", "null")
            val o = JSONObject(old.o.toString()).put("chunks", n).put("pages", pages).put("size", f.length()).put("upd", now).put("fv", now)
            if (old.cover.isEmpty()) o.put("cover", cover)
            if (!Net.put(c, "handouts/$id", o.toString())) return "تعذّر حفظ معلومات الملزمة"
        } else {
            val meta = JSONObject().put("id", id).put("name", name).put("teacher", teacher).put("cat", cat).put("grade", "3").put("upd", now).put("fv", now)
                .put("cover", cover).put("pages", pages).put("size", f.length()).put("chunks", n).put("by", a.uid).put("byName", a.name)
            if (!Net.put(c, "handouts/$id", meta.toString())) return "تعذّر حفظ معلومات الملزمة"
            Store.addRec(c, JSONObject().put("id", now).put("k", "imp").put("ts", now).put("title", "📚 ملزمة جديدة")
                .put("body", name + (if (teacher.isNotEmpty()) " — إعداد: $teacher" else "")).put("from", a.name).put("role", a.role).put("uid", a.uid).put("hd", id))
        }
        File(c.filesDir, "hd").listFiles()?.filter { it.name.startsWith(id + "_") }?.forEach { it.delete() }
        f.copyTo(File(File(c.filesDir, "hd").apply { mkdirs() }, id + "_" + now + ".pdf"), true); f.delete()
        return null
    }

    fun editInfo(c: Context, h: Hd, name: String, teacher: String, cat: String): Boolean =
        Net.put(c, "handouts/${h.id}/name", Net.str(name)) && Net.put(c, "handouts/${h.id}/teacher", Net.str(teacher)) && Net.put(c, "handouts/${h.id}/cat", Net.str(cat))

    fun delete(c: Context, h: Hd): Boolean {
        val ok = Net.put(c, "handouts/${h.id}", "null")
        if (ok) { Net.put(c, "handout_files/${h.id}", "null", 60000); file(c, h).delete() }
        return ok
    }

    fun canEdit(a: Account, h: Hd) = a.role == "admin" || (a.role == "teacher" && (h.by == a.uid || (h.byName.isNotEmpty() && h.byName == a.name)))
}

private fun mb(n: Long) = if (n <= 0) "" else String.format(Locale.US, "%.1f MB", n / 1048576.0)

@Composable
fun HandoutsPage(a: Account, nav: Nav, back: (() -> Unit)?) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<Hd>?>(null) }; var cat by remember { mutableStateOf("") }; var tick by remember { mutableIntStateOf(0) }
    var form by remember { mutableStateOf(false) }; var editing by remember { mutableStateOf<Hd?>(null) }; var msg by remember { mutableStateOf("") }
    LaunchedEffect(tick) { val l = withContext(Dispatchers.IO) { Handouts.list(c) }; if (l != null) items = l else if (items == null) { items = emptyList(); msg = "تعذّر تحميل الملازم، تأكد من الإنترنت" } }
    val mgr = a.role == "admin" || a.role == "teacher"
    Scroll {
        PageHead("الملازم", "ملازم الثالث متوسط", back)
        if (mgr) AddBtn("إضافة ملزمة") { editing = null; form = true }
        Msg(msg, ok = msg.startsWith("تم"))
        val l = items
        if (l == null) Empty("جاري التحميل...")
        else {
            val cats = l.map { it.cat }.filter { it.isNotEmpty() }.distinct()
            if (cats.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("الكل", cat == "") { cat = "" }; cats.forEach { x -> Chip(x, cat == x) { cat = x } }
            }
            val shown = l.filter { cat.isEmpty() || it.cat == cat }
            if (shown.isEmpty()) Empty("لا توجد ملازم بعد")
            shown.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { h ->
                        Glass(Modifier.weight(1f), pad = 0.dp, onClick = { nav.go(Route("hd", h.id, h.name)) }) {
                            Box(Modifier.fillMaxWidth().aspectRatio(.78f).background(Color.White)) {
                                if (h.cover.isNotEmpty()) NetImage(h.cover, Modifier.fillMaxSize())
                                else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Ic.file, null, tint = P.acc, modifier = Modifier.size(48.dp)) }
                            }
                            Column(Modifier.padding(10.dp)) {
                                T(h.name, 15.sp, FontWeight.ExtraBold, lines = 2)
                                T(listOf(h.teacher, h.cat).filter { it.isNotEmpty() }.joinToString(" · "), 12.sp, FontWeight.SemiBold, P.tx2, lines = 2)
                                val r = h.rates
                                T(listOf(if (h.pages > 0) "${h.pages} صفحة" else "", if (r.isNotEmpty()) "★ " + String.format(Locale.US, "%.1f", r.average()) else "").filter { it.isNotEmpty() }.joinToString(" · "), 12.sp, FontWeight.Bold, P.acc)
                                if (Handouts.canEdit(a, h)) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(50)).clickable { editing = h; form = true }, contentAlignment = Alignment.Center) { Icon(Ic.edit, "تعديل", tint = P.tx2, modifier = Modifier.size(19.dp)) }
                                    DelIcon { scope.launch { val ok = withContext(Dispatchers.IO) { Handouts.delete(c, h) }; msg = if (ok) "تم حذف الملزمة" else "تعذّر الحذف"; tick++ } }
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    if (form) HandoutForm(a, editing, { form = false }) { m -> form = false; msg = m; tick++ }
}


@Composable
private fun HandoutForm(a: Account, old: Hd?, dismiss: () -> Unit, done: (String) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(old?.name ?: "") }; var teacher by remember { mutableStateOf(old?.teacher ?: if (a.role == "teacher") a.name else "") }
    var cat by remember { mutableStateOf(old?.cat ?: Handouts.CATS[0]) }; var uri by remember { mutableStateOf<Uri?>(null) }
    var msg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var prog by remember { mutableFloatStateOf(-1f) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u -> if (u != null) uri = u }
    FormSheet(if (old != null) "تعديل الملزمة" else "إضافة ملزمة", { if (!busy) dismiss() }) {
        Field(name, { name = it }, "اسم الملزمة", Ic.file)
        Field(teacher, { teacher = it }, "إعداد (اسم المدرّس)", Ic.teacher)
        T("النوع", 14.sp, FontWeight.Bold, P.tx2)
        Handouts.CATS.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { x -> Box(Modifier.weight(1f)) { ChipFill(x, cat == x) { cat = x } } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
        SelectField(if (uri != null) "تم اختيار الملف ✓" else if (old != null) "تحديث ملف PDF (اختياري)" else "اختيار ملف PDF", uri != null, Ic.file) { picker.launch(arrayOf("application/pdf")) }
        if (prog >= 0) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(P.field)) { Box(Modifier.fillMaxWidth(prog.coerceIn(0.02f, 1f)).fillMaxHeight().background(P.accB)) }
            T("جاري الرفع ${(prog * 100).toInt()}% ... لا تغلق التطبيق", 13.sp, FontWeight.Bold, P.tx2)
        }
        Msg(msg)
        PrimaryBtn(if (old != null) "حفظ" else "رفع الملزمة", busy = busy) {
            if (name.isBlank()) { msg = "اكتب اسم الملزمة"; return@PrimaryBtn }
            if (old == null && uri == null) { msg = "اختر ملف PDF"; return@PrimaryBtn }
            busy = true; msg = ""
            scope.launch {
                val e = withContext(Dispatchers.IO) {
                    if (old != null && !Handouts.editInfo(c, old, name.trim(), teacher.trim(), cat)) return@withContext "تعذّر حفظ التعديلات"
                    val u = uri
                    if (u != null) Handouts.upload(c, a, u, old, name.trim(), teacher.trim(), cat) { p -> scope.launch { prog = p } } else null
                }
                busy = false; prog = -1f
                if (e == null) done(if (old != null) "تم حفظ التعديلات" else "تم رفع الملزمة بنجاح") else msg = e
            }
        }
    }
}

/** عارض الملزمة: ينزّلها مرة وحدة وبعدها تفتح بدون إنترنت */
@Composable
fun HandoutView(a: Account, id: String, title: String, back: () -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var h by remember { mutableStateOf<Hd?>(null) }; var file by remember { mutableStateOf<File?>(null) }
    var prog by remember { mutableFloatStateOf(0f) }; var err by remember { mutableStateOf("") }; var mine by remember { mutableIntStateOf(0) }
    LaunchedEffect(id) {
        val x = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "handouts/$id"))?.let { Hd(it) } }
        if (x == null || x.id.isEmpty()) { err = "هذي الملزمة انحذفت أو ما اكو إنترنت"; return@LaunchedEffect }
        h = x; mine = x.myRate(a.uid)
        val f = withContext(Dispatchers.IO) { Handouts.download(c, x) { p -> scope.launch { prog = p } } }
        if (f == null) err = "تعذّر تنزيل الملزمة، تأكد من الإنترنت" else file = f
    }
    val renderer = remember(file) { file?.let { f -> try { PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)) } catch (_: Throwable) { null } } }
    DisposableEffect(renderer) { onDispose { try { renderer?.close() } catch (_: Throwable) {} } }
    val lock = remember { Mutex() }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle(back); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { T(title.ifEmpty { h?.name ?: "ملزمة" }, 17.sp, FontWeight.ExtraBold, lines = 1); T(listOfNotNull(h?.teacher, h?.let { mb(it.size) }, renderer?.let { "${it.pageCount} صفحة" }).filter { it.isNotEmpty() }.joinToString(" · "), 12.5.sp, FontWeight.SemiBold, P.tx2, lines = 1) }
        }
        if (a.role == "student" || a.role == "parent") h?.let { x ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                T("قيّم الملزمة:", 14.sp, FontWeight.Bold, P.tx2); Spacer(Modifier.width(6.dp))
                (1..5).forEach { n -> T(if (n <= mine) "★" else "☆", 26.sp, FontWeight.Bold, P.acc, Modifier.clickable { mine = n; scope.launch { withContext(Dispatchers.IO) { Handouts.rate(c, x, a.uid, n) } } }.padding(horizontal = 2.dp)) }
            }
        }
        when {
            err.isNotEmpty() -> Box(Modifier.fillMaxSize().padding(16.dp)) { Empty(err) }
            renderer == null -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                Glass(Modifier.fillMaxWidth()) {
                    T("جاري تنزيل الملزمة ${(prog * 100).toInt()}%", 16.sp, FontWeight.ExtraBold, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(P.field)) { Box(Modifier.fillMaxWidth(prog.coerceIn(0.02f, 1f)).fillMaxHeight().background(P.accB)) }
                    Spacer(Modifier.height(6.dp)); T("بعد التنزيل تنفتح بدون إنترنت", 13.sp, FontWeight.SemiBold, P.tx2, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(List(renderer.pageCount) { it }) { _, i -> PdfPage(renderer, i, lock) }
            }
        }
    }
}

@Composable
private fun PdfPage(r: PdfRenderer, i: Int, lock: Mutex) {
    var bmp by remember(i) { mutableStateOf<Bitmap?>(null) }
    val w = (LocalContext.current.resources.displayMetrics.widthPixels * 1.4f).toInt().coerceAtMost(1600)
    LaunchedEffect(i) {
        bmp = withContext(Dispatchers.IO) {
            lock.withLock {
                try { r.openPage(i).use { pg -> val h = (w * pg.height.toFloat() / pg.width).toInt(); Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b -> b.eraseColor(android.graphics.Color.WHITE); pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY) } } } catch (_: Throwable) { null }
            }
        }
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White)) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), "صفحة ${i + 1}", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
        else Box(Modifier.fillMaxWidth().aspectRatio(.707f), contentAlignment = Alignment.Center) { T("صفحة ${i + 1}", 14.sp, FontWeight.Bold, Color.Gray) }
    }
}

/* ===================== وسائط: صور مضغوطة وتسجيل صوت ===================== */
object Media {
    fun imageData(c: Context, uri: Uri, max: Int = 1024, q: Int = 72): String? = try {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        var sm = 1; while (maxOf(o.outWidth, o.outHeight) / sm > max * 2) sm *= 2
        val b0 = c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sm }) }!!
        val k = max.toFloat() / maxOf(b0.width, b0.height); val b = if (k < 1) Bitmap.createScaledBitmap(b0, (b0.width * k).toInt(), (b0.height * k).toInt(), true) else b0
        val out = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, q, out)
        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (_: Throwable) { null }
}

object Recorder {
    private var rec: android.media.MediaRecorder? = null; private var f: File? = null; private var t0 = 0L
    fun start(c: Context): Boolean = try {
        val file = File(c.cacheDir, "rec.m4a"); file.delete()
        @Suppress("DEPRECATION")
        val r = if (android.os.Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(c) else android.media.MediaRecorder()
        r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC); r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC); r.setAudioEncodingBitRate(48000); r.setAudioSamplingRate(22050)
        r.setOutputFile(file.absolutePath); r.prepare(); r.start()
        rec = r; f = file; t0 = System.currentTimeMillis(); true
    } catch (_: Throwable) { rec = null; false }

    /** يوقف ويرجّع (data:URL, الثواني) أو null إذا أُلغي/قصير */
    fun stop(keep: Boolean): Pair<String, Int>? {
        val r = rec ?: return null; rec = null
        val secs = ((System.currentTimeMillis() - t0) / 1000).toInt()
        try { r.stop() } catch (_: Throwable) { r.release(); return null }
        r.release()
        val file = f ?: return null
        if (!keep || secs < 1) { file.delete(); return null }
        val d = "data:audio/mp4;base64," + Base64.encodeToString(file.readBytes(), Base64.NO_WRAP); file.delete()
        return d to secs
    }
    val on get() = rec != null
    fun elapsed() = ((System.currentTimeMillis() - t0) / 1000).toInt()
}

fun fmtDay(ts: Long): String = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(ts))
