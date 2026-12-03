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
        c.connectTimeout = 8000; c.readTimeout = timeout; c.requestMethod = method; c.useCaches = false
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

    fun get(ctx: Context, path: String, query: String = ""): String? {
        val b = base(ctx) ?: return null
        return call("$b/$path.json$query", "GET")
    }

    fun put(ctx: Context, path: String, json: String): Boolean {
        val b = base(ctx) ?: return false
        return call("$b/$path.json", "PUT", json) != null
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
