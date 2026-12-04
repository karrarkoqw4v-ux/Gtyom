package com.alfarabi.app

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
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
    internal var web: WebView? = null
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
        this.room = room; peer = name; peerUid = uid; cid = System.currentTimeMillis(); role = "out"; st = "ring"; t0 = 0; muted = false; spk = false; endText = ""; cam = false; remoteVid = false
        pending.clear(); done.clear()
        Thread { ev(c, "cr") }.start()
    }

    fun incoming(room: String, name: String, uid: String, cid: Long) {
        if (active || done.contains("cr$cid")) return
        done.add("cr$cid")
        this.room = room; peer = name; peerUid = uid; this.cid = cid; role = "in"; st = "ring"; t0 = 0; muted = false; spk = false; endText = ""; cam = false; remoteVid = false
        pending.clear()
    }

    fun accept(c: Context) {
        if (st != "ring" || role != "in") return
        st = "conn"; t0 = System.currentTimeMillis()
        Notifier.cancel(c, "call")
        Thread { ev(c, "ca") }.start()
        js("go('in')")
    }

    fun decline(c: Context) { if (!active) return; val r = room; Thread { ev(c, "cd") }.start(); finish(c, "رفضت المكالمة"); room = r }

    fun hang(c: Context) {
        if (!active) return
        val d = if (t0 > 0) (System.currentTimeMillis() - t0) / 1000 else 0
        Thread { ev(c, "ce", JSONObject().put("dur", d)) }.start()
        finish(c, if (d > 0) "انتهت المكالمة" else "تم الإلغاء")
    }

    fun finish(c: Context, why: String) {
        js("end()")
        Notifier.cancel(c, "call")
        endText = why; st = "end"
        audio(c, false)
    }

    fun clear() { st = ""; room = ""; cid = 0; web = null }

    fun js(s: String) { web?.post { try { web?.evaluateJavascript(s, null) } catch (_: Throwable) {} } }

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
            "ca" -> if (role == "out" && st == "ring") { st = "conn"; t0 = System.currentTimeMillis(); js("go('out')") }
            "cd" -> if (active && st != "end") finish(c, "رفض المكالمة")
            "ce" -> if (active && st != "end") finish(c, "انتهت المكالمة")
            "co", "cn", "ci" -> js("inp('$t'," + JSONObject.quote(d) + ")")
        }
    }

    const val HTML = """<!doctype html><html><body style="margin:0;background:#000"><audio id="a" autoplay playsinline></audio><video id="rv" autoplay playsinline style="position:fixed;inset:0;width:100%;height:100%;object-fit:cover;display:none;background:#000"></video><video id="lv" autoplay playsinline muted style="position:fixed;top:70px;left:12px;width:96px;height:130px;object-fit:cover;border-radius:14px;display:none;transform:scaleX(-1);z-index:2;border:2px solid rgba(255,255,255,.4)"></video><script>
var pc=null,ms=null,q=[],ready=false,vt=null,CFG={iceServers:[{urls:'stun:stun.l.google.com:19302'},{urls:'stun:stun1.l.google.com:19302'},{urls:'stun:stun.cloudflare.com:3478'}],iceCandidatePoolSize:4,bundlePolicy:'max-bundle'};
function S(t,d){AF.sig(t,d?JSON.stringify(d):'')}
async function go(r){try{ms=await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:true,noiseSuppression:true,autoGainControl:true}})}catch(e){AF.state('mic');return}
pc=new RTCPeerConnection(CFG);ms.getTracks().forEach(function(t){pc.addTrack(t,ms)});
pc.ontrack=function(e){var a=document.getElementById('a');a.srcObject=e.streams[0];a.play().catch(function(){});if(e.track.kind==='video'){var v=document.getElementById('rv'),tk=e.track;v.srcObject=new MediaStream([tk]);function on(){v.style.display='block';v.play().catch(function(){});AF.vid(1)}function off(){v.style.display='none';AF.vid(0)}off();tk.onunmute=on;tk.onmute=off;tk.onended=off;if(!tk.muted)on()}};
pc.onnegotiationneeded=async function(){if(!ready)return;try{var o=await pc.createOffer();await pc.setLocalDescription(o);S('co',pc.localDescription)}catch(e){}};
pc.onicecandidate=function(e){if(e.candidate)S('ci',e.candidate)};
pc.onconnectionstatechange=function(){AF.state(pc.connectionState)};
if(r==='out'){var o=await pc.createOffer();await pc.setLocalDescription(o);S('co',pc.localDescription)}
setTimeout(function(){ready=true},1500);
var x=q;q=[];for(var i=0;i<x.length;i++)await inp(x[i][0],x[i][1])}
async function inp(t,d){if(!pc){q.push([t,d]);return}try{var o=JSON.parse(d);
if(t==='co'){await pc.setRemoteDescription(o);var a=await pc.createAnswer();await pc.setLocalDescription(a);S('cn',pc.localDescription)}
else if(t==='cn'){await pc.setRemoteDescription(o)}
else if(t==='ci'){if(pc.remoteDescription)await pc.addIceCandidate(o);else setTimeout(function(){pc&&pc.addIceCandidate(o).catch(function(){})},800)}}catch(e){}}
async function cam(on){try{if(on){var s=await navigator.mediaDevices.getUserMedia({video:{width:{ideal:480},height:{ideal:640},facingMode:'user'}});vt=s.getVideoTracks()[0];pc.addTrack(vt,s);var l=document.getElementById('lv');l.srcObject=s;l.style.display='block'}else{if(vt){vt.stop();pc.getSenders().forEach(function(x){if(x.track===vt)pc.removeTrack(x)});vt=null}document.getElementById('lv').style.display='none'}}catch(e){AF.state('nocam')}}
function mute(m){ms&&ms.getAudioTracks().forEach(function(t){t.enabled=!m})}
function end(){try{vt&&vt.stop()}catch(e){}try{pc&&pc.close()}catch(e){}try{ms&&ms.getTracks().forEach(function(t){t.stop()})}catch(e){}pc=null;ms=null;q=[]}
</script></body></html>"""
}

private class CallBridge(val c: Context) {
    @JavascriptInterface fun sig(t: String, d: String) { if (Call.active) Thread { Call.ev(c, t, JSONObject().put("d", d)) }.start() }
    @JavascriptInterface fun vid(v: Int) { android.os.Handler(android.os.Looper.getMainLooper()).post { Call.remoteVid = v == 1 } }
    @JavascriptInterface fun state(s: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            if (s == "nocam") Call.cam = false else if (s == "mic") Call.hang(c) else if (s == "failed" && Call.st == "conn") { Thread { Call.ev(c, "ce", JSONObject().put("dur", 0)) }.start(); Call.finish(c, "تعذّر الاتصال الصوتي") }
        }
    }
}

/** شاشة المكالمة بملء الشاشة (فوق كل شي) */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CallOverlay(a: Account) {
    SideEffect { Call.me = a }
    if (!Call.active) return
    val c = LocalContext.current
    androidx.activity.compose.BackHandler { }
    val micPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) Call.hang(c) else if (Call.role == "in") Call.accept(c)
    }
    fun camPerm() = androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val camLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (ok && Call.st == "conn") { Call.cam = true; Call.js("cam(true)") } }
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
        AndroidView({ ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true; settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() { override fun onPermissionRequest(r: PermissionRequest) { r.grant(r.resources) } }
                addJavascriptInterface(CallBridge(ctx.applicationContext), "AF")
                loadDataWithBaseURL("https://call.alfarabi.app/", Call.HTML, "text/html", "utf-8", null)
                Call.web = this
            }
        }, if (Call.cam || Call.remoteVid) Modifier.fillMaxSize() else Modifier.size(1.dp).graphicsLayer(alpha = 0f), onRelease = { try { it.destroy() } catch (_: Throwable) {}; if (Call.web === it) Call.web = null })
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
                        if (Call.st == "conn") { if (camPerm()) { Call.cam = !Call.cam; Call.js("cam(${Call.cam})") } else camLauncher.launch(android.Manifest.permission.CAMERA) }
                    }
                    CallBtn(Ic.mic, if (Call.muted) "إلغاء الكتم" else "كتم", if (Call.muted) Color.White else Color(0x26FFFFFF), fg = if (Call.muted) Color(0xFF0E1B26) else Color.White, small = true) { Call.muted = !Call.muted; Call.js("mute(${Call.muted})") }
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
