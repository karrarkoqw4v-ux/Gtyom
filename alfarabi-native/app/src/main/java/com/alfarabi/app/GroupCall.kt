package com.alfarabi.app

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * اتصال جماعي مباشر (درس إلكتروني بالفيديو) لكروب الدراسة الإلكترونية.
 * المدرّس يبدأ، الطلاب يوصلهم إشعار (رد / رفض). الصوت والفيديو WebRTC شبكة مباشرة بين المشاركين داخل WebView،
 * والإشارات والمحادثة والحضور عبر القاعدة: gcall/<غرفة>/cur و gcall/<غرفة>/c<cid>/{p,s,x}.
 */
object GCall {
    var st by mutableStateOf("")          // "" / ring / live
    var room by mutableStateOf(""); var cid by mutableLongStateOf(0L)
    var by by mutableStateOf(""); var byUid by mutableStateOf("")
    var host by mutableStateOf(false)
    var min by mutableStateOf(false)
    internal var app0: Context? = null
    var mode by mutableStateOf("v")       // v = بالكاميرا، a = بالصوت فقط
    var endText by mutableStateOf("")
    internal val seenC = HashSet<Long>()
    val active get() = st.isNotEmpty()

    fun canStart(room: String, a: Account) = isELearn(room) && a.role == "teacher"
    private fun base(room: String) = "gcall/" + Net.okKey(room)

    fun ev(c: Context, a: Account, room: String, cid: Long, type: String) {
        val id = System.currentTimeMillis() * 1000 + (cid % 1000)
        Net.put(c, "chat/g" + Net.okKey(room) + "/m$id", JSONObject().put("id", id).put("u", a.uid).put("n", a.name).put("c", type).put("cid", cid).put("ts", System.currentTimeMillis()).toString())
    }

    fun start(c: Context, a: Account, room: String) {
        if (active) return
        val id = System.currentTimeMillis()
        this.room = room; cid = id; by = a.name; byUid = a.uid; host = true; mode = "v"; endText = ""; st = "live"; min = false; app0 = c.applicationContext; CallService.start(c)
        seenC.add(id)
        Thread {
            Net.put(c, base(room) + "/cur", JSONObject().put("cid", id).put("uid", a.uid).put("n", a.name).put("at", id).put("end", 0).toString())
            ev(c, a, room, id, "gcr")
        }.start()
    }

    fun incoming(room: String, name: String, uid: String, cid: Long) {
        if (active || !seenC.add(cid)) return
        this.room = room; this.cid = cid; by = name; byUid = uid; host = false; endText = ""; st = "ring"
    }

    /** انضمام لدرس جارٍ من الشريط الأخضر بالكروب (حتى لو سبق وطلع منه) */
    fun joinable(a: Account, room: String, name: String, uid: String, cid: Long) {
        if (active) return
        this.room = room; this.cid = cid; by = name; byUid = uid; host = uid == a.uid; endText = ""; min = false; st = "ring"; seenC.add(cid)
    }

    fun join(c: Context, m: String = "v") { if (st == "ring") { Notifier.cancel(c, "call"); mode = m; min = false; app0 = c.applicationContext; st = "live"; CallService.start(c) } }
    fun decline(c: Context) { Notifier.cancel(c, "call"); clear() }

    fun leave(c: Context, a: Account) {
        val r = room; val id = cid
        Thread { Net.put(c, base(r) + "/c$id/p/" + a.uid, "null") }.start()
        clear()
    }

    fun endAll(c: Context, a: Account) {
        val r = room; val id = cid
        Thread {
            Net.put(c, base(r) + "/cur/end", "1")
            ev(c, a, r, id, "gce")
            Net.put(c, base(r) + "/c$id", "null")
        }.start()
        clear()
    }

    /** وصل حدث انتهاء من الخلفية */
    fun ended(id: Long) { if (cid == id && st.isNotEmpty() && !host) { endText = "انتهى الدرس المباشر"; clear() } }

    fun clear() { st = ""; room = ""; cid = 0; host = false; min = false; GRtc.stop(); CallService.stop(app0) }
}


@Composable
fun GroupCallOverlay(a: Account) {
    if (!GCall.active) return
    val c = LocalContext.current
    androidx.activity.compose.BackHandler { if (GCall.st == "live") GCall.min = true }
    var pendingMode by remember { mutableStateOf("v") }
    var ready by remember(GCall.cid) { mutableStateOf(false) }
    var started by remember(GCall.cid) { mutableStateOf(false) }
    val perm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        if (GCall.st == "ring") GCall.join(c, pendingMode) else ready = true
    }
    fun has(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(c, p) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val perms = arrayOf(android.Manifest.permission.RECORD_AUDIO, android.Manifest.permission.CAMERA)
    val permsA = arrayOf(android.Manifest.permission.RECORD_AUDIO)
    fun need() = if (GCall.mode == "a") permsA else perms
    LaunchedEffect(GCall.cid, GCall.st) {
        if (GCall.st != "live") return@LaunchedEffect
        if (need().all { has(it) }) ready = true else { pendingMode = GCall.mode; perm.launch(need()) }
    }
    LaunchedEffect(GCall.cid) { delay(5000); ready = true }
    /* رنين الوارد + إلغاء إذا انتهى قبل ما يرد */
    LaunchedEffect(GCall.st, GCall.cid) {
        if (GCall.st != "ring") return@LaunchedEffect
        val my = GCall.cid; val r = GCall.room
        val rt = try { RingtoneManager.getRingtone(c, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)) } catch (_: Throwable) { null }
        try { rt?.play() } catch (_: Throwable) {}
        val t0 = System.currentTimeMillis()
        try {
            while (GCall.st == "ring" && GCall.cid == my) {
                val cur = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "gcall/" + Net.okKey(r) + "/cur")) }
                if (cur != null && (cur.optInt("end") == 1 || cur.optLong("cid") != my)) { Notifier.cancel(c, "call"); GCall.clear(); break }
                if (System.currentTimeMillis() - t0 > 90_000) { Notifier.cancel(c, "call"); GCall.clear(); break }
                delay(2500)
            }
        } finally { try { rt?.stop() } catch (_: Throwable) {} }
    }
    /* بعد حسم الصلاحيات نشغّل المحرك الأصلي مرة وحدة */
    LaunchedEffect(ready) {
        if (ready && !started && GCall.st == "live") {
            started = true
            val wantVideo = GCall.mode == "v" && has(android.Manifest.permission.CAMERA)
            GRtc.start(c, a, "gcall/" + Net.okKey(GCall.room) + "/c" + GCall.cid, GCall.host, wantVideo)
        }
    }
    /* الاتصال شغال: نقرأ حالة الغرفة كل ثانية ونمررها للمحرك */
    LaunchedEffect(GCall.st, GCall.cid) {
        if (GCall.st != "live") return@LaunchedEffect
        val my = GCall.cid; val r = GCall.room; val path = "gcall/" + Net.okKey(r)
        try { val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager; am.mode = AudioManager.MODE_IN_COMMUNICATION; @Suppress("DEPRECATION") am.isSpeakerphoneOn = true } catch (_: Throwable) {}
        var n = 0
        try {
            while (GCall.st == "live" && GCall.cid == my) {
                val node = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "$path/c$my")) }
                if (node != null) GRtc.onNode(node)
                if (n++ % 3 == 0 && !GCall.host) {
                    val cur = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "$path/cur")) }
                    if (cur != null && (cur.optInt("end") == 1 || cur.optLong("cid") != my)) { GCall.endText = "انتهى الدرس المباشر"; GCall.leave(c, a); break }
                }
                delay(1000)
            }
        } finally { try { (c.getSystemService(Context.AUDIO_SERVICE) as AudioManager).mode = AudioManager.MODE_NORMAL } catch (_: Throwable) {} }
    }
    if (GCall.st == "ring") {
        val inf = rememberInfiniteTransition(label = "gp")
        val pulse by inf.animateFloat(1f, 1.3f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "s")
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3A2A5C), Color(0xFF1B1630), Color(0xFF0E0C1A)))).pointerInput(Unit) { detectTapGestures { } }) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(36.dp))
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Ic.lock, null, tint = Color(0xB3FFFFFF), modifier = Modifier.size(15.dp)); Spacer(Modifier.width(6.dp)); T("اتصال إلكتروني مشفّر", 14.sp, FontWeight.Bold, Color(0xB3FFFFFF)) }
                Spacer(Modifier.weight(.5f))
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.size(190.dp).scale(pulse).clip(CircleShape).background(Color(0xFFB59CFF).copy(alpha = (1.3f - pulse) * .45f)))
                    Box(Modifier.size(176.dp).clip(CircleShape).background(Color(0x22FFFFFF)))
                    Box(Modifier.size(150.dp).clip(CircleShape).border(3.dp, Color(0x33FFFFFF), CircleShape)) { Avatar("", "", 150.dp) }
                }
                Spacer(Modifier.height(26.dp))
                T(GCall.by, 30.sp, FontWeight.ExtraBold, Color.White, lines = 1)
                Spacer(Modifier.height(8.dp))
                T("حصة مباشرة · " + ChatApi.roomName(GCall.room), 16.sp, FontWeight.SemiBold, Color(0xCCFFFFFF), align = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                T("يتصل بك…", 16.sp, FontWeight.SemiBold, Color(0x99FFFFFF))
                Spacer(Modifier.weight(1f))
                T("اختر طريقة الانضمام", 14.sp, FontWeight.Bold, Color(0x99FFFFFF))
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    GBtn(Ic.phone, "رفض", Color(0xFFF0505A), 135f) { GCall.decline(c) }
                    GBtn(Ic.phone, "بالصوت", Color(0xFF1FA878), 0f) { pendingMode = "a"; if (has(android.Manifest.permission.RECORD_AUDIO)) GCall.join(c, "a") else perm.launch(permsA) }
                    GBtn(Ic.video, "بالكاميرا", Color(0xFF2DD4A0), 0f) { pendingMode = "v"; if (perms.all { has(it) }) GCall.join(c, "v") else perm.launch(perms) }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        return
    }
    if (!GCall.min) GroupLive(a)
}

@Composable
private fun GBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, bg: Color, rot: Float, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(bg).clickable { onClick() }, contentAlignment = Alignment.Center) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(32.dp).rotate(rot)) }
        Spacer(Modifier.height(8.dp)); T(label, 13.sp, FontWeight.Bold, Color(0xDDFFFFFF))
    }
}
