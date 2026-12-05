package com.alfarabi.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** الاتصال بقاعدة المدرسة (Firebase Realtime Database عبر REST) — نفس القاعدة اللي يستخدمها التطبيق الحالي */
object Net {
    private val CANDS = listOf(
        "https://ssjjs-591e7-default-rtdb.firebaseio.com",
        "https://ssjjs-591e7-default-rtdb.europe-west1.firebasedatabase.app",
        "https://ssjjs-591e7-default-rtdb.asia-southeast1.firebasedatabase.app"
    )
    @Volatile private var base: String? = null

    /** للاختبار فقط: توجيه الطلبات لخادم وهمي محلي بدل القاعدة الحقيقية */
    @Volatile var override: String? = null

    private fun call(url: String, method: String, body: String? = null, timeout: Int = 12000): String? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = maxOf(timeout, 12000); c.requestMethod = method; c.useCaches = false
        if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.use { it.write(body.toByteArray()) } }
        if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else null
    } catch (_: Throwable) { null }

    fun base(ctx: Context): String? {
        override?.let { return it }
        base?.let { return it }
        val p = Store.prefs(ctx)
        p.getString("base", null)?.takeIf { it.startsWith("https://ssjjs-591e7") }?.let { base = it; return it }
        for (b in CANDS) if (call("$b/school/name.json", "GET", null, 6000) != null) { p.edit().putString("base", b).apply(); base = b; return b }
        return null
    }

    /** ترميز الحروف العربية والمسافات بالمسار (أسماء الأيام مثلاً) */
    fun enc(path: String): String = buildString {
        for (b in path.toByteArray(Charsets.UTF_8)) { val i = b.toInt() and 0xff; if (i > 126 || i == 32 || i == '%'.code) append("%%%02X".format(i)) else append(i.toChar()) }
    }

    fun get(ctx: Context, path: String, query: String = "", timeout: Int = 12000): String? {
        val b = base(ctx) ?: return null
        return call("$b/${enc(path)}.json$query", "GET", null, timeout)
    }

    /** للفحص على القاعدة الحقيقية: يمنع أي كتابة */
    @Volatile var readOnly = false
    fun put(ctx: Context, path: String, json: String, timeout: Int = 12000): Boolean {
        if (readOnly) return false
        val b = base(ctx) ?: return false
        return call("$b/${enc(path)}.json", "PUT", json, timeout) != null
    }
    fun str(s: String) = JSONObject.quote(s)

    /** يرفع ملف بأجزاء (handout_files/<id>/c<i>) بالتوازي (5 اتصالات) بدل جزء جزء، حتى يكون الرفع أسرع بكثير */
    fun putChunks(c: Context, id: String, f: java.io.File, chunk: Int, progress: (Float) -> Unit): Boolean {
        val n = ((f.length() + chunk - 1) / chunk).toInt().coerceAtLeast(1)
        val done = java.util.concurrent.atomic.AtomicInteger(0); val fail = java.util.concurrent.atomic.AtomicBoolean(false)
        val pool = java.util.concurrent.Executors.newFixedThreadPool(minOf(5, n))
        try {
            val futs = (0 until n).map { i -> pool.submit(Runnable {
                if (fail.get()) return@Runnable
                val buf = ByteArray(chunk); var got = 0
                java.io.RandomAccessFile(f, "r").use { r -> r.seek(i.toLong() * chunk); while (got < chunk) { val k = r.read(buf, got, chunk - got); if (k < 0) break; got += k } }
                val body = JSONObject.quote(android.util.Base64.encodeToString(buf, 0, got, android.util.Base64.NO_WRAP))
                var ok = false
                for (t in 0..2) { if (fail.get()) break; if (put(c, "handout_files/$id/c$i", body, 300000)) { ok = true; break } }
                if (!ok) fail.set(true) else progress(done.incrementAndGet().toFloat() / n)
            }) }
            futs.forEach { try { it.get() } catch (_: Throwable) { fail.set(true) } }
        } finally { pool.shutdown() }
        return !fail.get()
    }

    /** بث مباشر (SSE) من القاعدة: يستدعي onEvent(نوع الحدث، المسار، البيانات) لين ما alive يرجع false أو ينقطع الاتصال */
    fun stream(ctx: Context, path: String, query: String, alive: () -> Boolean, onEvent: (String, String, Any?) -> Unit): Boolean {
        val b = base(ctx) ?: return false
        return try {
            val c = URL("$b/${enc(path)}.json$query").openConnection() as HttpURLConnection
            c.connectTimeout = 10000; c.readTimeout = 70000; c.setRequestProperty("Accept", "text/event-stream"); c.useCaches = false
            if (c.responseCode !in 200..299) { c.disconnect(); return false }
            val r = c.inputStream.bufferedReader(); var ev = ""
            while (alive()) {
                val line = r.readLine() ?: break
                if (line.startsWith("event:")) ev = line.substring(6).trim()
                else if (line.startsWith("data:") && (ev == "put" || ev == "patch")) {
                    try { val o = JSONObject(line.substring(5).trim()); onEvent(ev, o.optString("path", "/"), o.opt("data")) } catch (_: Throwable) {}
                } else if (ev == "cancel" || ev == "auth_revoked") break
            }
            try { c.disconnect() } catch (_: Throwable) {}
            true
        } catch (_: Throwable) { false }
    }

    fun q(s: String): String = URLEncoder.encode(s, "UTF-8")
    fun okKey(s: String) = s.replace(Regex("[.#$\\[\\]/]"), "_")

    fun obj(s: String?): JSONObject? = try { if (s == null || s == "null") null else JSONObject(s) } catch (_: Throwable) { null }

    /** Firebase يرجّع المصفوفات أحياناً ككائن بمفاتيح رقمية: نوحّدها لقائمة */
    fun list(x: Any?): List<Any> = when (x) {
        is JSONArray -> (0 until x.length()).mapNotNull { x.opt(it)?.takeIf { v -> v != JSONObject.NULL } }
        is JSONObject -> x.keys().asSequence().toList().sortedWith(compareBy({ it.toIntOrNull() ?: Int.MAX_VALUE }, { it })).mapNotNull { x.opt(it)?.takeIf { v -> v != JSONObject.NULL } }
        else -> emptyList()
    }
    fun objs(x: Any?): List<JSONObject> = list(x).filterIsInstance<JSONObject>()
}
