package com.alfarabi.app

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationManager
import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.MessageDigest

/**
 * التحكم الدراسي: ولي الأمر يحدد وقت الدراسة والتطبيقات الممنوعة/المسموحة من جهازه، وجهاز الطالب ينفّذ.
 * التخزين بالقاعدة: ctl/s<معرّف الطالب>/{pin, cfg, apps, req, dev}
 *  - pin: رمز الوضع الآمن (6 أرقام، مملّح ومجزّأ)
 *  - cfg: {until: وقت انتهاء الدراسة بالميلي ثانية, dur: المدة, mode: deny|allow, ap: {حزمة: 1}}
 *  - apps: كل التطبيقات بجهاز الطالب (حتى المخفية) {حزمة: {n, h}}
 *  - req: طلبات السماح {r<ts>: {p, n, ts, st: p|a|i, u}}
 */
object Ctl {
    fun sp(c: Context) = c.getSharedPreferences("ctl", Context.MODE_PRIVATE)
    @Volatile private var gen = 0

    /** مفتاح الطالب: الطالب نفسه أو ابن ولي الأمر (بمطابقة الاسم بقائمة طلاب المدرسة) */
    fun keyOf(a: Account): String? {
        val nm = if (a.role == "student") a.name else if (a.role == "parent") a.child else ""
        if (nm.isEmpty()) return null
        val st = Store.school?.students?.firstOrNull { Match.sameStudentName(it.name, nm) }
        return "s" + Net.okKey((st?.accountId?.ifEmpty { null } ?: Match.sid(Match.norm(nm))).uppercase())
    }

    // ---------- الرمز ----------
    fun hash(pin: String, salt: String): String = MessageDigest.getInstance("SHA-256").digest((salt + ":" + pin + ":alfarabi").toByteArray()).joinToString("") { "%02x".format(it) }
    fun newSalt(): String = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
    fun pinOk(pin: String, p: JSONObject?): Boolean = p != null && pin.length == 6 && hash(pin, p.optString("s")) == p.optString("h")

    // ---------- حالة الجهاز (الطالب) ----------
    fun cfg(c: Context): JSONObject = Net.obj(sp(c).getString("cfg", null)) ?: JSONObject()
    fun pin(c: Context): JSONObject? = Net.obj(sp(c).getString("pin", null))
    /** التحكم موقوف عند الطلبة: ما يتفعّل ولا ينفّذ شي على أجهزتهم */
    const val ON_STUDENT = false
    /** الميزة مقفولة مؤقتاً: تظهر «قريباً» وإشعار من الجهاز عند الضغط */
    @Volatile @JvmField var SOON = true
    fun safe(c: Context) = ON_STUDENT && sp(c).getBoolean("safe", false)
    fun setSafe(c: Context, on: Boolean) = sp(c).edit().putBoolean("safe", on).apply()
    fun savePin(c: Context, j: JSONObject?) = sp(c).edit().putString("pin", j?.toString()).apply()
    fun active(c: Context) = ON_STUDENT && cfg(c).optLong("until") > System.currentTimeMillis()
    fun pass(c: Context) = sp(c).getLong("pass", 0) > System.currentTimeMillis()
    fun grantPass(c: Context, ms: Long = 120_000) = sp(c).edit().putLong("pass", System.currentTimeMillis() + ms).apply()
    fun allowedUntil(c: Context, pkg: String) = sp(c).getLong("ok_$pkg", 0)
    fun allowFor(c: Context, pkg: String, until: Long) = sp(c).edit().putLong("ok_$pkg", until).apply()

    /** هل التطبيق ممنوع حالياً؟ */
    fun blocked(c: Context, pkg: String): Boolean {
        if (!active(c) || essential(c, pkg)) return false
        if (allowedUntil(c, pkg) > System.currentTimeMillis()) return false
        val cf = cfg(c); val ap = cf.optJSONObject("ap")
        val mark = ap?.optInt(pkg, 0) == 1
        return if (cf.optString("mode", "allow") == "allow") !mark else mark
    }

    private var launcherPkg: String? = null
    fun essential(c: Context, pkg: String): Boolean {
        if (pkg == c.packageName || pkg == "android" || pkg.startsWith("com.android.systemui") || pkg.contains("inputmethod") || pkg.contains("keyboard")) return true
        if (pkg in setOf("com.android.phone", "com.android.dialer", "com.google.android.dialer", "com.android.server.telecom", "com.samsung.android.dialer", "com.android.emergency", "com.samsung.android.incallui", "com.android.incallui")) return true
        if (launcherPkg == null) launcherPkg = try { c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName } catch (_: Throwable) { null } ?: ""
        return pkg == launcherPkg
    }

    fun label(c: Context, pkg: String): String = try { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString() } catch (_: Throwable) { pkg }

    /** كل التطبيقات بالجهاز حتى المخفية (بدون أيقونة تشغيل) */
    fun installedApps(c: Context): JSONObject {
        val pm = c.packageManager; val out = JSONObject()
        val launch = HashSet<String>()
        try { pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).forEach { launch.add(it.activityInfo.packageName) } } catch (_: Throwable) {}
        try {
            for (ai in pm.getInstalledApplications(0)) {
                if (ai.packageName == c.packageName) continue
                val sys = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0
                val vis = ai.packageName in launch
                if (sys && !vis) { if (pm.getLaunchIntentForPackage(ai.packageName) == null && !ai.packageName.contains("browser") ) { /* خدمات النظام الصرفة ما تنعرض */ continue } }
                out.put(ai.packageName, JSONObject().put("n", pm.getApplicationLabel(ai).toString()).put("h", if (vis) 0 else 1).put("s", if (sys) 1 else 0))
            }
        } catch (_: Throwable) {}
        return out
    }

    fun a11yOn(c: Context): Boolean = try {
        val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        s.contains(c.packageName + "/" + GuardService::class.java.name) || s.contains(ComponentName(c, GuardService::class.java).flattenToString())
    } catch (_: Throwable) { false }
    fun adminOn(c: Context): Boolean = try { (c.getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager).isAdminActive(ComponentName(c, ParentAdmin::class.java)) } catch (_: Throwable) { false }

    // ---------- المزامنة بالخلفية ----------
    fun start(c: Context) {
        val app = c.applicationContext; val my = ++gen
        Thread { loop(app, my) }.also { it.isDaemon = true }.start()
    }

    private fun loop(c: Context, my: Int) {
        var lastUp = 0L
        while (my == gen) {
            val a = Store.session(c)
            val key = a?.let { keyOf(it) }
            var fast = false
            if (a != null && key != null) try {
                if (a.role == "student" && !ON_STUDENT) {
                    /* تنظيف أي إعداد قديم وإلغاء حماية الحذف */
                    sp(c).edit().clear().apply()
                    try { (c.getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager).removeActiveAdmin(ComponentName(c, ParentAdmin::class.java)) } catch (_: Throwable) {}
                } else if (a.role == "student") {
                    Net.obj(Net.get(c, "ctl/$key/cfg"))?.let { sp(c).edit().putString("cfg", it.toString()).apply() }
                    val pj = Net.obj(Net.get(c, "ctl/$key/pin")); if (pj != null) savePin(c, pj)
                    val sf = Net.get(c, "ctl/$key/safe"); if (sf != null) setSafe(c, sf.trim() == "1")
                    if (System.currentTimeMillis() - lastUp > 10 * 60_000L && safe(c)) {
                        if (Net.put(c, "ctl/$key/apps", installedApps(c).toString(), 30000)) lastUp = System.currentTimeMillis()
                    }
                    if (safe(c)) Net.put(c, "ctl/$key/dev", JSONObject().put("ts", System.currentTimeMillis()).put("a", if (a11yOn(c)) 1 else 0).put("d", if (adminOn(c)) 1 else 0).toString())
                    // متابعة طلبات السماح المعلّقة
                    val pend = sp(c).getStringSet("pend", emptySet())!!.toMutableSet()
                    for (id in pend.toList()) {
                        val r = Net.obj(Net.get(c, "ctl/$key/req/$id")) ?: continue
                        val st = r.optString("st")
                        if (st == "a") { allowFor(c, r.optString("p"), r.optLong("u")); pend.remove(id); sp(c).edit().putStringSet("pend", pend).apply() }
                        else if (st == "i") { pend.remove(id); sp(c).edit().putStringSet("pend", pend).apply() }
                    }
                    fast = active(c) || pend.isNotEmpty()
                } else if (a.role == "parent") {
                    val req = Net.obj(Net.get(c, "ctl/$key/req"))
                    if (req != null) {
                        val seen = sp(c).getStringSet("seen", emptySet())!!.toMutableSet()
                        req.keys().forEach { id ->
                            val r = req.optJSONObject(id) ?: return@forEach
                            if (r.optString("st") == "p" && System.currentTimeMillis() - r.optLong("ts") < 3_600_000 && seen.add(id)) {
                                notifyParent(c, "طلب سماح من ابنك", "يطلب استخدام «" + r.optString("n") + "»")
                            }
                        }
                        sp(c).edit().putStringSet("seen", seen).apply()
                    }
                }
            } catch (_: Throwable) {}
            try { Thread.sleep(if (fast) 4000 else 20000) } catch (_: InterruptedException) {}
        }
    }

    fun notifyParent(c: Context, title: String, text: String) {
        try {
            val m = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val i = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("kind", "ctl").putExtra("tag", "ctl")
            val pi = android.app.PendingIntent.getActivity(c, 4242, i, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, Notifier.CH_MSG) else @Suppress("DEPRECATION") Notification.Builder(c)
            m.notify(4242, b.setSmallIcon(R.drawable.ic_stat_school).setContentTitle(title).setContentText(text).setContentIntent(pi).setAutoCancel(true).build())
        } catch (_: Throwable) {}
    }

    /** طلب سماح من الطالب */
    fun request(c: Context, pkg: String, name: String): Boolean {
        val a = Store.session(c) ?: return false; val key = keyOf(a) ?: return false
        val ts = System.currentTimeMillis(); val id = "r$ts"
        val ok = Net.put(c, "ctl/$key/req/$id", JSONObject().put("p", pkg).put("n", name).put("ts", ts).put("st", "p").put("by", a.name).toString())
        if (ok) sp(c).edit().putStringSet("pend", (sp(c).getStringSet("pend", emptySet()) ?: emptySet()) + id).putString("lastreq", id).apply()
        return ok
    }
    fun lastReq(c: Context): String = sp(c).getString("lastreq", "") ?: ""
    fun reqStatus(c: Context, id: String): JSONObject? {
        val a = Store.session(c) ?: return null; val key = keyOf(a) ?: return null
        return Net.obj(Net.get(c, "ctl/$key/req/$id"))
    }
}

/** أب الجهاز: مدير جهاز حتى ما ينحذف التطبيق بدون إلغاء التنشيط (وإلغاء التنشيط محمي بالرمز) */
class ParentAdmin : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence = "الوضع الآمن مفعّل. إيقافه يتطلب رمز ولي الأمر."
}

/** خدمة إمكانية الوصول: تراقب التطبيق الأمامي وتمنع الممنوع وتحمي حذف/إيقاف التطبيق بالرمز */
class GuardService : AccessibilityService() {
    private var last = ""; private var lastAt = 0L

    override fun onServiceConnected() { super.onServiceConnected(); if (Ctl.ON_STUDENT) Ctl.start(this) else try { disableSelf() } catch (_: Throwable) {} }
    override fun onInterrupt() {}

    private val danger = listOf("uninstall", "إلغاء التثبيت", "الغاء التثبيت", "إزالة", "حذف", "force stop", "إيقاف إجباري", "ايقاف اجباري", "disable", "تعطيل", "deactivate", "إلغاء التنشيط", "device admin", "مشرف الجهاز", "تطبيقات مشرف", "use service", "استخدام الخدمة", "turn off", "إيقاف", "clear data", "مسح البيانات", "storage", "التخزين", "permissions", "الأذونات")
    private val sysPk = setOf("com.android.settings", "com.google.android.packageinstaller", "com.android.packageinstaller", "com.google.android.permissioncontroller", "com.android.permissioncontroller", "com.samsung.android.packageinstaller", "com.miui.packageinstaller", "com.samsung.accessibility", "com.android.vending", "com.coloros.safecenter", "com.huawei.systemmanager", "com.samsung.android.lool", "com.miui.securitycenter")

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        e ?: return
        if (!Ctl.ON_STUDENT) return
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && e.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName) return
        // الحماية من الحذف والإيقاف
        if (Ctl.safe(this) && !Ctl.pass(this) && (pkg in sysPk || pkg == launcherPkg())) {
            if (guardScreen()) { lock(); gate(); return }
        }
        // منع التطبيقات وقت الدراسة
        if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && Ctl.blocked(this, pkg)) {
            val now = System.currentTimeMillis()
            if (pkg == last && now - lastAt < 800) return
            last = pkg; lastAt = now
            startActivity(Intent(this, BlockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra("pkg", pkg).putExtra("n", Ctl.label(this, pkg)))
        }
    }

    private var lp: String? = null
    private fun launcherPkg(): String { if (lp == null) lp = try { packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName } catch (_: Throwable) { null } ?: ""; return lp!! }

    /** الشاشة الحالية تعرض اسم التطبيق ويا خيار خطير (حذف/إيقاف/صلاحيات/إلغاء تنشيط) */
    private fun guardScreen(): Boolean {
        val root = rootInActiveWindow ?: return false
        val txt = StringBuilder(); collect(root, txt, 0)
        val t = txt.toString().lowercase()
        if (!(t.contains("تعليم الفارابي") || t.contains("alfarabi") || t.contains(packageName))) return false
        return danger.any { t.contains(it) }
    }
    private fun collect(n: AccessibilityNodeInfo?, sb: StringBuilder, d: Int) {
        if (n == null || d > 14 || sb.length > 6000) return
        n.text?.let { sb.append(it).append('|') }; n.contentDescription?.let { sb.append(it).append('|') }
        for (i in 0 until n.childCount) collect(n.getChild(i), sb, d + 1)
    }
    private fun lock() { performGlobalAction(GLOBAL_ACTION_HOME) }
    private fun gate() { startActivity(Intent(this, PinGateActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
}

/** شاشة المنع: صورة الفارابي + «لا يمكنك استخدام التطبيق فقط الدراسة» + خروج / طلب سماح */
class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra("pkg") ?: ""; val nm = intent.getStringExtra("n") ?: pkg
        setContent {
            CompositionLocalProvider(LocalPal provides LightPal, LocalLayoutDirection provides LayoutDirection.Rtl) {
                val c = this; val scope = rememberCoroutineScope()
                var st by remember { mutableStateOf(if (Ctl.sp(c).getStringSet("pend", emptySet())!!.isNotEmpty()) "wait" else "") }
                LaunchedEffect(st) {
                    while (st == "wait") {
                        delay(3000)
                        if (Ctl.allowedUntil(c, pkg) > System.currentTimeMillis()) { finish(); return@LaunchedEffect }
                        val r = withContext(Dispatchers.IO) { Ctl.reqStatus(c, Ctl.lastReq(c)) }
                        if (r?.optString("st") == "i") st = "no"
                    }
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF5EFE4), Color(0xFFF0C4A8))))) {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(120.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Avatar("", "", 112.dp, logo = true) }
                        Spacer(Modifier.height(20.dp))
                        T("تعليم الفارابي", 28.sp, FontWeight.ExtraBold, Color(0xFF2B2420), align = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        T("«$nm»", 17.sp, FontWeight.Bold, Color(0xFFC9633F), align = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        T("لا يمكنك استخدام التطبيق فقط الدراسة", 19.sp, FontWeight.ExtraBold, Color(0xFF2B2420), align = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        when (st) {
                            "wait" -> T("تم إرسال الطلب لولي الأمر… انتظر حتى موافقته", 15.sp, FontWeight.Bold, Color(0xFF5A4A40), align = TextAlign.Center)
                            "no" -> T("ولي الأمر تجاهل الطلب", 15.sp, FontWeight.Bold, Color(0xFFC0392B), align = TextAlign.Center)
                            "err" -> T("ما انرسل الطلب، تأكد من الإنترنت", 15.sp, FontWeight.Bold, Color(0xFFC0392B), align = TextAlign.Center)
                        }
                        Spacer(Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.weight(1f)) { ChipFill("خروج", false) { goHome() } }
                            Box(Modifier.weight(1f)) { PrimaryBtn(if (st == "wait") "بانتظار الموافقة" else "طلب سماح") {
                                if (st == "wait") return@PrimaryBtn
                                scope.launch { st = if (withContext(Dispatchers.IO) { Ctl.request(c, pkg, nm) }) "wait" else "err" }
                            } }
                        }
                    }
                }
            }
        }
    }
    private fun goHome() { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish() }
    @Deprecated("") override fun onBackPressed() { goHome() }
}

/** شاشة الرمز: تطلع قبل ما أحد يحذف التطبيق أو يدخل معلوماته أو يوقف الحماية */
class PinGateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalPal provides LightPal, LocalLayoutDirection provides LayoutDirection.Rtl) {
                var pin by remember { mutableStateOf("") }; var err by remember { mutableStateOf("") }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF5EFE4), Color(0xFFF0C4A8))))) {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(96.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Avatar("", "", 90.dp, logo = true) }
                        Spacer(Modifier.height(16.dp))
                        T("رمز ولي الأمر", 24.sp, FontWeight.ExtraBold, Color(0xFF2B2420))
                        T("اكتب الرمز المكوّن من 6 أرقام للمتابعة", 14.sp, FontWeight.SemiBold, Color(0xFF5A4A40), align = TextAlign.Center)
                        Spacer(Modifier.height(18.dp))
                        PinDots(pin)
                        if (err.isNotEmpty()) { Spacer(Modifier.height(8.dp)); T(err, 14.sp, FontWeight.Bold, Color(0xFFC0392B)) }
                        Spacer(Modifier.height(18.dp))
                        PinPad(onDigit = { d ->
                            if (pin.length < 6) pin += d
                            if (pin.length == 6) {
                                if (Ctl.pinOk(pin, Ctl.pin(this@PinGateActivity))) { Ctl.grantPass(this@PinGateActivity); finish() } else { err = "الرمز غير صحيح"; pin = "" }
                            }
                        }, onDel = { if (pin.isNotEmpty()) pin = pin.dropLast(1) })
                        Spacer(Modifier.weight(1f))
                        ChipFill("رجوع", false) { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish() }
                    }
                }
            }
        }
    }
    @Deprecated("") override fun onBackPressed() { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish() }
}

@Composable
fun PinDots(pin: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in 0 until 6) Box(Modifier.size(18.dp).clip(CircleShape).background(if (i < pin.length) Color(0xFFC9633F) else Color(0x33000000)))
    }
}

@Composable
fun PinPad(onDigit: (String) -> Unit, onDel: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "⌫")).forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                r.forEach { k ->
                    Box(Modifier.size(66.dp).clip(CircleShape).background(if (k.isEmpty()) Color.Transparent else Color(0xCCFFFFFF))
                        .then(if (k.isEmpty()) Modifier else Modifier.clickableNoRipple { if (k == "⌫") onDel() else onDigit(k) }), contentAlignment = Alignment.Center) {
                        if (k.isNotEmpty()) T(k, 26.sp, FontWeight.ExtraBold, Color(0xFF2B2420))
                    }
                }
            }
        }
    }
}

fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.then(Modifier.clickable(interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(), indication = null) { onClick() })
