package com.alfarabi.app

import android.content.Context
import org.json.JSONObject

/**
 * تعديلات بسيطة بدون تنزيل تحديث: التطبيق يقرأ إعدادات من القاعدة (school/info/app) كل فترة ويطبّقها فوراً.
 * يشمل: قفل/فتح «تحكم الدراسي» (ctl:true يفتحه)، إشعار شريط بالرئيسية (banner)، إخفاء بطاقات (hide)،
 * ورسالة صيانة (maint). أي تغيير بالكود نفسه أو ميزة جديدة يحتاج تحديث APK عادي.
 */
object Remote {
    @Volatile var banner: Pair<String, String>? = null
    @Volatile var maint: String = ""
    @Volatile var hide: Set<String> = emptySet()
    @Volatile var rev = 0
    @Volatile var ai: String = ""

    private fun sp(c: Context) = c.getSharedPreferences("remote", Context.MODE_PRIVATE)

    fun restore(c: Context) { apply(Net.obj(sp(c).getString("cfg", null)), false) }

    /** يجيب الإعدادات من القاعدة؛ يرجّع true إذا تغيّر شي */
    fun refresh(c: Context): Boolean {
        val raw = Net.get(c, "school/info/app") ?: return false
        val o = Net.obj(raw)
        if (raw.trim() != "null") sp(c).edit().putString("cfg", raw).apply() else sp(c).edit().remove("cfg").apply()
        return apply(o, true)
    }

    private fun apply(o: JSONObject?, bump: Boolean): Boolean {
        val b = o?.optJSONObject("banner")?.takeIf { it.optBoolean("on", true) && it.optString("t").isNotBlank() }?.let { it.optString("t") to it.optString("d") }
        val h = o?.optJSONArray("hide")?.let { a -> (0 until a.length()).map { a.optString(it) }.toSet() } ?: emptySet()
        val m = o?.optString("maint") ?: ""
        val soon = !(o?.optBoolean("ctl", false) ?: false)
        val ch = b != banner || h != hide || m != maint || soon != Ctl.SOON
        ai = o?.optString("ai") ?: ""
        banner = b; hide = h; maint = m; Ctl.SOON = soon
        if (ch && bump) rev++
        return ch
    }
}
