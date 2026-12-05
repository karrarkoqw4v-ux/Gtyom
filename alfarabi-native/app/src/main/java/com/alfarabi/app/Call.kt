package com.alfarabi.app

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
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
 * مكالمة صوتية مباشرة بالمحادثات الخاصة فقط.
 * نفس إشارات النسخة القديمة (chat/g<غرفة>/m<id> بالحقل c): cr طلب، ca قبول، cd رفض، ce إنهاء، co/cn/ci تبادل WebRTC
 * حتى تشتغل المكالمة بين التطبيق الجديد والقديم. الصوت عبر WebRTC داخل WebView مخفي.
 */
object Call {
    var room by mutableStateOf("")
    var cid by mutableLongStateOf(0L)
    var role by mutableStateOf("")        // out / in
    var st by mutableStateOf("")          // "" / ring / conn / end
    var peer by mutableStateOf(""); var peerUid by mutableStateOf("")
    var t0 by mutableLongStateOf(0L)
    var muted by mutableStateOf(false); var spk by mutableStateOf(false)
    var endText by mutableStateOf("")
    var cam by mutableStateOf(false); var remoteVid by mutableStateOf(false)
    var min by mutableStateOf(false)
    var me: Account? = null
    internal val pending = ArrayList<Pair<String, String>>()
    internal val done = HashSet<String>()
    private var seq = 0
    val active get() = st.isNotEmpty()

    fun canCall(room: String, a: Account): Boolean = room.startsWith("d") && !room.startsWith("dsup_") && a.role != "admin" &&
        room.removePrefix("d").split("~").none { it == "admin" }

    fun ev(c: Context, type: String, extra: JSONObject? = null): Boolean {
        val a = me ?: Store.session(c) ?: return false
        val id = System.currentTimeMillis() * 1000 + (seq++ % 1000)
        val o = JSONObject().put("id", id).put("u", a.uid).put("n", a.name).put("c", type).put("cid", cid).put("ts", System.currentTimeMillis())
        extra?.keys()?.forEach { k -> o.put(k, extra.opt(k)) }
        return Net.put(c, "chat/g" + Net.okKey(room) + "/m$id", o.toString())
    }

    fun start(c: Context, room: String, name: String, uid: String) {
        if (active) return
        this.room = room; peer = name; peerUid = uid; cid = System.currentTimeMillis(); role = "out"; st = "ring"; t0 = 0; muted = false; spk = false; endText = ""; cam = false; remoteVid = false; min = false
        pending.clear(); done.clear()
        Thread { ev(c, "cr") }.start()
    }

    fun incoming(room: String, name: String, uid: String, cid: Long) {
        if (active || done.contains("cr$cid")) return
        done.add("cr$cid")
        this.room = room; peer = name; peerUid = uid; this.cid = cid; role = "in"; st = "ring"; t0 = 0; muted = false; spk = false; endText = ""; cam = false; remoteVid = false; min = false
        pending.clear()
    }

    fun accept(c: Context) {
        if (st != "ring" || role != "in") return
        st = "conn"; t0 = System.currentTimeMillis()
        Notifier.cancel(c, "call")
        Thread { ev(c, "ca") }.start()
        CallRtc.start(c, "in"); CallService.start(c)
    }

    fun decline(c: Context) { if (!active) return; val r = room; Thread { ev(c, "cd") }.start(); finish(c, "رفضت المكالمة"); room = r }

    fun hang(c: Context) {
        if (!active) return
        val d = if (t0 > 0) (System.currentTimeMillis() - t0) / 1000 else 0
        Thread { ev(c, "ce", JSONObject().put("dur", d)) }.start()
        finish(c, if (d > 0) "انتهت المكالمة" else "تم الإلغاء")
    }

    fun finish(c: Context, why: String) {
        CallRtc.end()
        Notifier.cancel(c, "call")
        endText = why; st = "end"
        audio(c, false)
    }

    fun clear() { st = ""; room = ""; cid = 0; min = false; CallRtc.end(); CallService.stop(app0) }

    var app0: Context? = null

    fun audio(c: Context, on: Boolean) {
        try {
            val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.mode = if (on) AudioManager.MODE_IN_COMMUNICATION else AudioManager.MODE_NORMAL
            @Suppress("DEPRECATION") am.isSpeakerphoneOn = on && spk
        } catch (_: Throwable) {}
    }

    /** حدث من الطرف الثاني */
    fun onEvent(c: Context, o: JSONObject) {
        val t = o.optString("c"); val d = o.optString("d")
        when (t) {
            "ca" -> if (role == "out" && st == "ring") { st = "conn"; t0 = System.currentTimeMillis(); CallRtc.start(c, "out"); CallService.start(c) }
            "cd" -> if (active && st != "end") finish(c, "رفض المكالمة")
            "ce" -> if (active && st != "end") finish(c, "انتهت المكالمة")
            "co", "cn", "ci" -> CallRtc.input(t, d)
            "cv" -> remoteVid = d == "1"
        }
    }

}

/** شاشة المكالمة بملء الشاشة (فوق كل شي) */
@Composable
fun CallOverlay(a: Account) {
    val c0 = LocalContext.current.applicationContext
    SideEffect { Call.me = a; Call.app0 = c0 }
    if (!Call.active || Call.min) return
    val c = LocalContext.current
    androidx.activity.compose.BackHandler { if (Call.st == "conn") Call.min = true }
    val micPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) Call.hang(c) else if (Call.role == "in") Call.accept(c)
    }
    fun camPerm() = androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val camLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (ok && Call.st == "conn") { Call.cam = true; CallRtc.setCam(true) } }
    fun hasMic() = androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
    LaunchedEffect(Call.cid) { if (Call.role == "out" && !hasMic()) micPerm.launch(android.Manifest.permission.RECORD_AUDIO) }
    /* الإشارات: نقرأ أحداث المكالمة كل نص ثانية */
    LaunchedEffect(Call.cid) {
        val my = Call.cid; val start = System.currentTimeMillis()
        Call.audio(c, true)
        while (Call.cid == my && Call.active && Call.st != "end") {
            val o = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "chat/g" + Net.okKey(Call.room), "?orderBy=%22%24key%22&limitToLast=40", 8000)) }
            o?.keys()?.asSequence()?.mapNotNull { o.optJSONObject(it) }?.filter { it.optLong("cid") == my && it.opt("u")?.toString() != a.uid && it.has("c") }?.sortedBy { it.optLong("id") }?.forEach { e ->
                val k = e.optString("id"); if (Call.done.add(k)) Call.onEvent(c, e)
            }
            if (Call.st == "ring" && System.currentTimeMillis() - start > 45_000) { if (Call.role == "out") Call.hang(c) else Call.finish(c, "مكالمة فائتة") }
            delay(500)
        }
    }
    /* رنين */
    LaunchedEffect(Call.st, Call.role) {
        if (Call.st != "ring") return@LaunchedEffect
        if (Call.role == "in") {
            val r = try { RingtoneManager.getRingtone(c, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)) } catch (_: Throwable) { null }
            try { r?.play() } catch (_: Throwable) {}
            try { while (Call.st == "ring") delay(300) } finally { try { r?.stop() } catch (_: Throwable) {} }
        } else {
            val tg = try { ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70) } catch (_: Throwable) { null }
            try { while (Call.st == "ring") { tg?.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1200); delay(3000) } } finally { try { tg?.release() } catch (_: Throwable) {} }
        }
    }
    LaunchedEffect(Call.st) { if (Call.st == "end") { delay(1600); Call.clear() } }
    var secs by remember { mutableIntStateOf(0) }
    LaunchedEffect(Call.st, Call.t0) { while (Call.st == "conn") { secs = ((System.currentTimeMillis() - Call.t0) / 1000).toInt(); delay(500) } }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF16302B), Color(0xFF0E1B26), Color(0xFF0A0F16)))).pointerInput(Unit) { detectTapGestures { } }) {
        if (Call.remoteVid && CallRtc.remote != null) RtcVideo(CallRtc.remote, false, Modifier.fillMaxSize())
        if (Call.cam && CallRtc.local != null) RtcVideo(CallRtc.local, true, Modifier.padding(top = 70.dp, start = 12.dp).size(96.dp, 130.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)))
        if (Call.st == "conn") Box(Modifier.statusBarsPadding().padding(12.dp).size(40.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable { Call.min = true }.align(Alignment.TopEnd), contentAlignment = Alignment.Center) { Icon(Ic.down, "تصغير", tint = Color.White, modifier = Modifier.size(22.dp)) }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.lock, null, tint = Color(0x99FFFFFF), modifier = Modifier.size(14.dp)); Spacer(Modifier.width(6.dp))
                T("مكالمة صوتية · ثانوية الفارابي", 13.sp, FontWeight.SemiBold, Color(0x99FFFFFF))
            }
            val vidOn = Call.cam || Call.remoteVid
            if (vidOn) Spacer(Modifier.height(8.dp)) else Spacer(Modifier.weight(.6f))
            /* الصورة مع موجات تنبض أثناء الرنين */
            val inf = rememberInfiniteTransition(label = "p")
            val pulse by inf.animateFloat(1f, 1.35f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "s")
            if (!vidOn) Box(contentAlignment = Alignment.Center) {
                if (Call.st == "ring") {
                    Box(Modifier.size(150.dp).scale(pulse).clip(CircleShape).background(Color(0xFF25D59A).copy(alpha = (1.35f - pulse) * .5f)))
                    Box(Modifier.size(150.dp).scale(1f + (pulse - 1f) * .5f).clip(CircleShape).background(Color(0xFF25D59A).copy(alpha = .12f)))
                }
                Box(Modifier.size(132.dp).clip(CircleShape).border(3.dp, Color(0x33FFFFFF), CircleShape)) { UserAvatar(Call.peerUid, Call.peer, 132.dp) }
            }
            Spacer(Modifier.height(22.dp))
            T(Call.peer, 28.sp, FontWeight.ExtraBold, Color.White, lines = 1)
            Spacer(Modifier.height(6.dp))
            T(when (Call.st) {
                "ring" -> if (Call.role == "in") "مكالمة صوتية واردة..." else "يرن..."
                "conn" -> if (secs == 0) "جاري الاتصال..." else "%d:%02d".format(java.util.Locale.US, secs / 60, secs % 60)
                else -> Call.endText
            }, 17.sp, FontWeight.SemiBold, if (Call.st == "end") Color(0xFFFF8A80) else Color(0xCCFFFFFF))
            Spacer(Modifier.weight(1f))
            if (Call.st == "ring" && Call.role == "in") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CallBtn(Ic.phone, "رفض", Color(0xFFE5484D), rot = 135f) { Call.decline(c) }
                    CallBtn(Ic.phone, "رد", Color(0xFF22C55E)) { if (hasMic()) Call.accept(c) else micPerm.launch(android.Manifest.permission.RECORD_AUDIO) }
                }
            } else if (Call.st != "end") {
                Row(Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(36.dp)).background(Color(0x1AFFFFFF)).padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CallBtn(Ic.video, if (Call.cam) "إيقاف الكاميرا" else "كاميرا", if (Call.cam) Color.White else Color(0x26FFFFFF), fg = if (Call.cam) Color(0xFF0E1B26) else Color.White, small = true) {
                        if (Call.st == "conn") { if (camPerm()) { Call.cam = !Call.cam; CallRtc.setCam(Call.cam) } else camLauncher.launch(android.Manifest.permission.CAMERA) }
                    }
                    CallBtn(Ic.mic, if (Call.muted) "إلغاء الكتم" else "كتم", if (Call.muted) Color.White else Color(0x26FFFFFF), fg = if (Call.muted) Color(0xFF0E1B26) else Color.White, small = true) { Call.muted = !Call.muted; CallRtc.setMute(Call.muted) }
                    CallBtn(Ic.phone, "إنهاء", Color(0xFFE5484D), rot = 135f) { Call.hang(c) }
                    CallBtn(Ic.speaker, "السماعة", if (Call.spk) Color.White else Color(0x26FFFFFF), fg = if (Call.spk) Color(0xFF0E1B26) else Color.White, small = true) { Call.spk = !Call.spk; Call.audio(c, true) }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CallBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, bg: Color, fg: Color = Color.White, rot: Float = 0f, small: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(if (small) 60.dp else 72.dp).clip(CircleShape).background(bg).clickable { onClick() }, contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = fg, modifier = Modifier.size(if (small) 26.dp else 32.dp).rotate(rot))
        }
        Spacer(Modifier.height(8.dp)); T(label, 13.sp, FontWeight.Bold, Color(0xDDFFFFFF))
    }
}
