package com.alfarabi.app

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.viewinterop.AndroidView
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
    var mode by mutableStateOf("v")       // v = بالكاميرا، a = بالصوت فقط
    var camAsk by mutableIntStateOf(0)
    var up by mutableStateOf(false); var err by mutableStateOf("")
    var endText by mutableStateOf("")
    internal var web: WebView? = null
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
        this.room = room; cid = id; by = a.name; byUid = a.uid; host = true; mode = "v"; endText = ""; up = false; err = ""; st = "live"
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

    fun join(c: Context, m: String = "v") { if (st == "ring") { Notifier.cancel(c, "call"); mode = m; up = false; err = ""; st = "live" } }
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

    fun clear() { st = ""; room = ""; cid = 0; host = false; web = null }

    const val HTML = """<!doctype html><html dir="rtl" lang="ar"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{margin:0;height:100%;background:#0A0F16;color:#fff;font-family:system-ui,-apple-system,'Segoe UI',Tahoma,'Noto Color Emoji','Apple Color Emoji','Segoe UI Emoji',sans-serif;overflow:hidden}
#app{display:flex;flex-direction:column;height:100%}
#top{display:flex;align-items:center;gap:10px;padding:12px 14px 8px}
#top .t{flex:1;min-width:0}
#top b{display:block;font-size:15px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
#top small{color:#9fb1bd;font-size:12px}
.chip{display:flex;align-items:center;gap:6px;border:0;color:#fff;background:rgba(255,255,255,.09);border:1px solid rgba(255,255,255,.12);-webkit-backdrop-filter:blur(18px);backdrop-filter:blur(18px);padding:7px 12px;border-radius:20px;font-size:13px;font-weight:800;font-family:inherit}
.chip svg{width:17px;height:17px}
#grid.g2{grid-template-columns:1fr 1fr}#grid.g2 .tile{aspect-ratio:3/4}
.tile.tch{border-color:#E5B25D}
.live{background:#F0505A;color:#fff;font-size:11px;font-weight:800;padding:3px 9px;border-radius:20px;display:flex;align-items:center;gap:5px}
.live i{width:6px;height:6px;border-radius:50%;background:#fff;animation:bl 1.2s infinite}
@keyframes bl{50%{opacity:.25}}
#stage{flex:1;min-height:0;overflow-y:auto;padding:4px 12px 10px;display:flex;flex-direction:column;gap:10px}
#main{display:flex}
#grid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}
.tile{position:relative;background:linear-gradient(160deg,#17303A,#101B25);border-radius:16px;overflow:hidden;aspect-ratio:1/1;border:3px solid transparent;transition:border-color .15s,box-shadow .15s}
#main .tile{width:100%;aspect-ratio:16/11;border-radius:22px;border-color:#D9A441;box-shadow:0 0 0 4px rgba(217,164,65,.2)}
#grid .tag{display:none}
.tile.sp{border-color:#22C55E;box-shadow:0 0 0 3px rgba(34,197,94,.25)}
.tile video{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;background:#0b141c}
.tile.me video{transform:scaleX(-1)}
.tile.nov video{visibility:hidden}
.av{position:absolute;inset:0;display:none;align-items:center;justify-content:center}
.tile.nov .av{display:flex}
.av span{width:52px;height:52px;border-radius:50%;background:#1F8F74;display:flex;align-items:center;justify-content:center;font-size:24px;font-weight:800}
#main .av span{width:92px;height:92px;font-size:38px}
#main .nm b{font-size:14px}
.nm{position:absolute;bottom:8px;right:8px;left:8px;display:flex;align-items:center;gap:6px}
.nm b{font-size:12px;font-weight:800;background:rgba(0,0,0,.5);padding:3px 10px;border-radius:14px;max-width:100%;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.nm .tag{background:#1F8FFF;font-size:10.5px;padding:2px 8px;border-radius:10px;font-weight:800}
.ic{position:absolute;top:8px;left:8px;display:flex;gap:6px}
.ic div{width:28px;height:28px;border-radius:50%;background:rgba(0,0,0,.55);display:flex;align-items:center;justify-content:center}
.ic svg{width:16px;height:16px}
.hand{background:#F5B301!important}
#bar{display:flex;justify-content:space-around;align-items:center;gap:6px;padding:12px 10px calc(14px + env(safe-area-inset-bottom));background:rgba(255,255,255,.09);-webkit-backdrop-filter:blur(18px);backdrop-filter:blur(18px);border:1px solid rgba(255,255,255,.12);margin:0 12px 14px;border-radius:40px}
.b{width:56px;height:56px;border-radius:50%;border:0;background:rgba(255,255,255,.13);color:#fff;display:flex;align-items:center;justify-content:center;position:relative;transition:transform .12s}
.b:active{transform:scale(.9)}
.b svg{width:25px;height:25px}
.b.off{background:#fff;color:#0E1B26}
.b.on{background:#F5B301;color:#1a1200}
.b.end{background:#F0505A;width:62px;height:62px}
#bh{background:linear-gradient(135deg,#F5C75D,#E5A12D);color:#2a1a00}#bh.on{background:#fff}
.b .dot{position:absolute;top:6px;right:6px;width:10px;height:10px;border-radius:50%;background:#22C55E;display:none}
#chat{position:fixed;left:0;right:0;bottom:0;height:62%;background:#FFF6EC;color:#2B1B12;border-radius:24px 24px 0 0;transform:translateY(105%);transition:transform .25s;display:flex;flex-direction:column;z-index:5;box-shadow:0 -10px 40px rgba(0,0,0,.5)}
#chat.open{transform:none}
#chat h4{margin:0;padding:16px 18px 10px;font-size:17px;font-weight:800;display:flex;justify-content:space-between;align-items:center}
#msgs{flex:1;overflow-y:auto;padding:0 14px;display:flex;flex-direction:column;gap:8px}
.m{background:#fff;border-radius:16px;padding:8px 13px;max-width:85%;font-size:15px;font-weight:700;line-height:1.55;box-shadow:0 1px 3px rgba(0,0,0,.08)}
.m.em{font-size:34px;line-height:1.3;background:transparent;box-shadow:none;padding:2px 6px}
.m.t{border:2px solid #1DA1F2}
.m small{display:block;color:#C4573A;font-size:12.5px;font-weight:800}
.m.me{align-self:flex-start;background:linear-gradient(135deg,#E8825C,#C4573A);color:#fff}.m.me small{color:#ffe9dd}
#inp{display:flex;gap:8px;padding:10px 12px calc(10px + env(safe-area-inset-bottom))}
#inp input{flex:1;border:0;border-radius:24px;background:#fff;color:#2B1B12;padding:13px 18px;font-size:16px;outline:0;font-family:inherit;box-shadow:0 1px 3px rgba(0,0,0,.1)}
#inp button{width:48px;height:48px;border-radius:50%;border:0;background:linear-gradient(135deg,#E8825C,#C4573A);color:#fff;font-size:18px}
#fl{position:fixed;right:12px;left:12px;bottom:96px;display:flex;flex-direction:column;gap:6px;pointer-events:none;z-index:4}
#fl div{background:rgba(0,0,0,.62);border-radius:18px;padding:8px 14px;font-size:15px;font-weight:700;animation:fo 7s forwards}
#fl b{color:#F5B301;margin-left:6px}
@keyframes fo{0%,85%{opacity:1}100%{opacity:0}}
#pl{position:fixed;left:0;right:0;bottom:0;height:72%;background:#0F1320;border-radius:30px 30px 0 0;transform:translateY(105%);transition:transform .25s;display:flex;flex-direction:column;z-index:6;box-shadow:0 -10px 40px rgba(0,0,0,.6)}
#pl.open{transform:none}
#pl h4{margin:0;padding:16px 18px 10px;font-size:18px;font-weight:800;display:flex;justify-content:space-between;align-items:center}
#plist{flex:1;overflow-y:auto;padding:0 14px}
.pr{display:flex;align-items:center;gap:12px;padding:10px 4px;border-bottom:1px solid rgba(255,255,255,.08)}
.pr .a{width:44px;height:44px;border-radius:50%;background:#1F8F74;display:flex;align-items:center;justify-content:center;font-weight:800;font-size:19px;flex:none}
.pr .n{flex:1;min-width:0}.pr .n b{display:block;font-size:15.5px}.pr .n small{color:#8e8e93;font-size:12px;font-weight:600}
.pr button{border:0;border-radius:14px;padding:7px 13px;background:rgba(255,255,255,.12);color:#fff;font-weight:800;font-size:13px;font-family:inherit}
#pact{padding:10px 14px calc(14px + env(safe-area-inset-bottom));display:flex;gap:10px}
#pact button{flex:1;border:0;border-radius:18px;padding:14px;font-size:15px;font-weight:800;color:#fff;background:rgba(255,255,255,.12);font-family:inherit}
#pact .r{background:#F0505A}
.hb{margin:0 0 10px;border-radius:18px;padding:12px 14px;display:flex;align-items:center;gap:10px;background:rgba(255,255,255,.09);border:1px solid rgba(255,255,255,.12);font-weight:800;font-size:14.5px}.hb small{display:block;color:#9AA3B8;font-weight:600;font-size:12px;margin-top:2px}
#rx{display:flex;justify-content:space-between;margin:4px 14px 6px;padding:8px 14px;border-radius:26px;background:#fff;box-shadow:0 4px 16px rgba(0,0,0,.15);font-size:26px}
#rx span{padding:4px 6px}
#menu{position:fixed;inset:0;background:rgba(0,0,0,.6);display:none;align-items:flex-end;z-index:9}
#menu.open{display:flex}
#menu div{width:100%;background:#17232e;border-radius:24px 24px 0 0;padding:18px 16px calc(18px + env(safe-area-inset-bottom));display:flex;flex-direction:column;gap:10px}
#menu button{border:0;border-radius:16px;padding:15px;font-size:16px;font-weight:800;color:#fff;background:rgba(255,255,255,.12);font-family:inherit}
#menu .r{background:#F0505A}
#wait{text-align:center;color:#9fb1bd;padding:40px 10px;font-size:14px}
</style></head><body><div id="app">
<div id="top"><div class="live"><i></i>مباشر</div><div class="t"><b id="ttl">الدرس المباشر</b><small id="sub">جاري الاتصال…</small></div><span class="chip" id="wf" style="color:#2DD4A0"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M2 9a15 15 0 0 1 20 0M5.5 12.5a10 10 0 0 1 13 0M9 16a5 5 0 0 1 6 0"/></svg></span><button class="chip" onclick="vw()"><svg id="iv" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg></button><button class="chip" onclick="pp()"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="9" cy="8" r="3.5"/><path d="M2 20a7 7 0 0 1 14 0M16 4.5a3.5 3.5 0 0 1 0 7M22 20a7 7 0 0 0-4.5-6.5"/></svg><span id="cn">1</span></button></div>
<div id="fl"></div>
<div id="stage"><div id="main"></div><div id="grid"></div><div id="wait"></div></div>
<div id="bar">
<button class="b" id="bm" onclick="tm()"><svg id="im" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="9" y="3" width="6" height="12" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/></svg></button>
<button class="b" id="bc" onclick="tc()"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="6" width="14" height="12" rx="3"/><path d="M16 10l6-3v10l-6-3z"/></svg></button>
<button class="b" id="bh" onclick="th()"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M8 13V5a1.5 1.5 0 0 1 3 0v6M11 10V3.5a1.5 1.5 0 0 1 3 0V10M14 10V5a1.5 1.5 0 0 1 3 0v8M17 9a1.5 1.5 0 0 1 3 0v5a7 7 0 0 1-7 7h-1a6 6 0 0 1-5-3l-3-5a1.5 1.5 0 0 1 2.5-1.5L8 14"/></svg></button>
<button class="b" id="bx" onclick="tx()"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a8 8 0 0 1-11.6 7.1L3 21l1.9-5.4A8 8 0 1 1 21 12z"/></svg><span class="dot" id="dt"></span></button>
<button class="b end" onclick="lv()"><svg viewBox="0 0 24 24" fill="currentColor" style="transform:rotate(135deg)"><path d="M6.6 10.8a15 15 0 0 0 6.6 6.6l2.2-2.2a1 1 0 0 1 1-.25 11.4 11.4 0 0 0 3.6.6 1 1 0 0 1 1 1V20a1 1 0 0 1-1 1A17 17 0 0 1 3 4a1 1 0 0 1 1-1h3.5a1 1 0 0 1 1 1c0 1.25.2 2.45.6 3.6a1 1 0 0 1-.25 1z"/></svg></button>
</div>
<div id="chat"><h4><span>محادثة الدرس</span><span onclick="tx()" style="padding:4px 10px">✕</span></h4><div id="msgs"></div><div id="rx"><span onclick="rxn('👍')">👍</span><span onclick="rxn('❤️')">❤️</span><span onclick="rxn('😂')">😂</span><span onclick="rxn('😮')">😮</span><span onclick="rxn('👏')">👏</span><span onclick="rxn('🔥')">🔥</span></div><form id="inp" onsubmit="return sm()"><input id="mi" placeholder="اكتب رسالة…" autocomplete="off"><button type="submit">➤</button></form></div>
<div id="pl"><h4><span>المشاركون <small id="pc" style="color:#8e8e93;font-weight:700"></small></span><span onclick="pp()" style="padding:4px 10px">✕</span></h4><div id="plist"></div><div id="pact"></div></div>
<div id="menu"><div id="mn"></div></div>
</div><script>
var ME=null,LS=null,P={},peers={},seen={},ice={},last={},ana={},st={m:false,v:false,h:false},chatSeen={},unread=0,CFG={iceServers:[{urls:'stun:stun.l.google.com:19302'},{urls:'stun:stun1.l.google.com:19302'},{urls:'stun:stun.cloudflare.com:3478'}],bundlePolicy:'max-bundle'},actx=null,hb=0;
function put(p,o){AF.put(p,o===null?'null':JSON.stringify(o))}
function me(){return {n:ME.name,r:ME.host?'t':'s',m:st.m?1:0,v:st.v?1:0,h:st.h?1:0,t:{'.sv':'timestamp'}}}
function pub(){put('p/'+ME.uid,me())}
var T0=Date.now(),TT='';
setInterval(function(){var t=Math.floor((Date.now()-T0)/1000),e=document.getElementById('ttl');if(e&&TT)e.textContent=TT+' · '+('0'+Math.floor(t/60)).slice(-2)+':'+('0'+t%60).slice(-2)},1000);
var VID={width:{ideal:480},height:{ideal:360},frameRate:{ideal:15},facingMode:'user'},AUD={echoCancellation:true,noiseSuppression:true,autoGainControl:true};
window.onerror=function(m){try{AF.err(String(m))}catch(e){}};
async function go(j){try{AF.up()}catch(e){}ME=JSON.parse(j);var wv=ME.mode==='v';st.m=!ME.host;st.v=wv;
try{LS=await navigator.mediaDevices.getUserMedia({audio:AUD,video:wv?VID:false});if(wv&&!LS.getVideoTracks().length)st.v=false}
catch(e){try{LS=await navigator.mediaDevices.getUserMedia({audio:AUD});st.v=false}catch(e2){LS=null;st.m=true;st.v=false}}
if(LS){LS.getAudioTracks().forEach(function(t){t.enabled=!st.m});LS.getVideoTracks().forEach(function(t){t.enabled=st.v});watch('me',LS)}
TT=ME.title||'الدرس المباشر';document.getElementById('ttl').textContent=TT;pub();hb=setInterval(pub,4000);btn();render()}
function btn(){var m=document.getElementById('bm'),c=document.getElementById('bc'),h=document.getElementById('bh');
m.className='b'+(st.m?' off':'');c.className='b'+(st.v?'':' off');h.className='b'+(st.h?' on':'');
document.getElementById('im').innerHTML=st.m?'<rect x="9" y="3" width="6" height="12" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3M3 3l18 18"/>':'<rect x="9" y="3" width="6" height="12" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>'}
function emOnly(t){try{return new RegExp('^[\\s\\p{Extended_Pictographic}\\u200d\\ufe0f\\u20e3]+$','u').test(t)}catch(e){return false}}
var VIEW='s';
function vw(){VIEW=VIEW==='s'?'g':'s';render()}
function pp(){var e=document.getElementById('pl');e.classList.toggle('open');if(e.classList.contains('open'))plist()}
function rxn(e){var id=Date.now()+'_'+Math.floor(Math.random()*999);put('x/'+id,{u:ME.uid,n:ME.name,m:e,ts:Date.now()})}
function mu(u){sig(u,'m',{})}
function muAll(){for(var u in P)if(P[u].r!=='t')sig(u,'m',{})}
function plist(){if(!ME||!document.getElementById('pl').classList.contains('open'))return;var all={};for(var u in P)all[u]=P[u];all[ME.uid]=me();
var ids=Object.keys(all).sort(function(a,b){return (all[b].r==='t')-(all[a].r==='t')||(all[b].h||0)-(all[a].h||0)});
document.getElementById('pc').textContent='('+ids.length+')';
var hc=ids.filter(function(u){return u===ME.uid?st.h:all[u].h}).length;
document.getElementById('plist').innerHTML=(hc?'<div class="hb"><span style="font-size:22px">✋</span><div style="flex:1">'+hc+(hc>2?' طلاب رفعوا أيديهم':' رفع يده')+'<small>الأيدي المرفوعة تظهر أولاً</small></div></div>':'')+ids.map(function(u){var p=all[u],you=u===ME.uid,m=you?st.m:p.m,h=you?st.h:p.h;
return '<div class="pr"><div class="a">'+esc((p.n||'؟').trim().charAt(0))+'</div><div class="n"><b>'+esc((p.n||'')+(you?' (أنت)':''))+'</b><small>'+(p.r==='t'?'المدرّس · مضيف الحصة':h?'رفع يده ✋':m?'مكتوم':'متصل')+'</small></div>'+(ME.host&&!you&&p.r!=='t'&&!m?'<button onclick="mu(\''+u+'\')">كتم</button>':'')+(m?'<span style="color:#FF3B30">🔇</span>':'')+'</div>'}).join('');
document.getElementById('pact').innerHTML=ME.host?'<button onclick="muAll()">كتم الجميع</button><button class="r" onclick="pp();lv()">إنهاء</button>':'<button class="r" onclick="pp();lv()">مغادرة الدرس</button>'}
function tm(){st.m=!st.m;if(LS)LS.getAudioTracks().forEach(function(t){t.enabled=!st.m});btn();pub();render()}
function tc(){if(LS&&LS.getVideoTracks().length){st.v=!st.v;LS.getVideoTracks().forEach(function(t){t.enabled=st.v});btn();pub();render()}else{AF.cam()}}
async function addVideo(){try{var s=await navigator.mediaDevices.getUserMedia({video:VID});var t=s.getVideoTracks()[0];if(!LS)LS=new MediaStream();LS.addTrack(t);st.v=true;for(var u in peers){try{peers[u].pc.addTrack(t,LS);offer(u)}catch(e){}}btn();pub();render()}catch(e){}}
function th(){st.h=!st.h;btn();pub();render()}
function tx(){var c=document.getElementById('chat');c.classList.toggle('open');if(c.classList.contains('open')){unread=0;document.getElementById('dt').style.display='none';setTimeout(function(){var m=document.getElementById('msgs');m.scrollTop=m.scrollHeight},50)}}
function sm(){var i=document.getElementById('mi'),v=i.value.trim();if(v){var id=Date.now()+'_'+Math.floor(Math.random()*999);put('x/'+id,{u:ME.uid,n:ME.name,m:v,ts:Date.now()});i.value=''}return false}
function lv(){var h='<button onclick="AF.leave()">مغادرة الدرس</button>';if(ME.host)h='<button class="r" onclick="AF.endAll()">إنهاء الدرس للجميع</button>'+h;h+='<button onclick="document.getElementById(\'menu\').classList.remove(\'open\')">رجوع</button>';document.getElementById('mn').innerHTML=h;document.getElementById('menu').classList.add('open')}
function watch(u,s){try{actx=actx||new (window.AudioContext||window.webkitAudioContext)();if(!s.getAudioTracks().length||u==='me'&&false)return;var a=actx.createAnalyser();a.fftSize=256;actx.createMediaStreamSource(s).connect(a);ana[u]=a}catch(e){}}
setInterval(function(){var d=new Uint8Array(128);for(var u in ana){try{ana[u].getByteFrequencyData(d);var s=0;for(var i=0;i<d.length;i++)s+=d[i];var on=(s/d.length)>18;var key=u==='me'?ME.uid:u;var el=document.querySelector('[data-u="'+key+'"]');if(el){var muted=key===ME.uid?st.m:(P[key]&&P[key].m);el.classList.toggle('sp',on&&!muted)}}catch(e){}}},250);
function mk(u,p,isme){/* مربع مشارك */var d=document.createElement('div');d.className='tile'+(isme?' me':'');d.setAttribute('data-u',u);
d.innerHTML='<video autoplay playsinline '+(isme?'muted':'')+'></video><div class="av"><span></span></div><div class="ic"></div><div class="nm"></div>';
var v=d.querySelector('video');var s=isme?LS:(peers[u]&&peers[u].stream);if(s)v.srcObject=s;return d}
function fill(d,p,isme,u){var v=!!(isme?st.v:p.v);d.classList.toggle('nov',!v);d.querySelector('.av span').textContent=(p.n||'؟').trim().charAt(0);
var m=isme?st.m:!!p.m,h=isme?st.h:!!p.h,ic='';
if(m)ic+='<div><svg viewBox="0 0 24 24" fill="none" stroke="#ff8a80" stroke-width="2.2" stroke-linecap="round"><rect x="9" y="3" width="6" height="12" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3M3 3l18 18"/></svg></div>';
if(h)ic+='<div class="hand"><svg viewBox="0 0 24 24" fill="none" stroke="#1a1200" stroke-width="2.2" stroke-linecap="round"><path d="M8 13V5a1.5 1.5 0 0 1 3 0v6M11 10V3.5a1.5 1.5 0 0 1 3 0V10M14 10V5a1.5 1.5 0 0 1 3 0v8M17 9a1.5 1.5 0 0 1 3 0v5a7 7 0 0 1-7 7h-1a6 6 0 0 1-5-3l-3-5a1.5 1.5 0 0 1 2.5-1.5L8 14"/></svg></div>';
d.querySelector('.ic').innerHTML=ic;d.classList.toggle('tch',p.r==='t'&&!!d.parentNode&&d.parentNode.id==='grid');
d.querySelector('.nm').innerHTML='<b>'+esc((p.n||'')+(isme?' (أنت)':''))+'</b>'+(p.r==='t'?'<span class="tag">المدرّس</span>':'')}
function esc(s){return String(s).replace(/[&<>"]/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]})}
function render(){if(!ME)return;var all={};for(var u in P)all[u]=P[u];all[ME.uid]=me();
var ids=Object.keys(all);var host=null;ids.forEach(function(u){if(all[u].r==='t'&&(host===null||u===ME.uid))host=u});
var main=document.getElementById('main'),grid=document.getElementById('grid');
function sync(box,list){var have={};Array.prototype.forEach.call(box.children,function(e){have[e.getAttribute('data-u')]=e});
list.forEach(function(u){var e=have[u];if(!e){e=mk(u,all[u],u===ME.uid);box.appendChild(e)}else delete have[u];
var vv=e.querySelector('video');var s=u===ME.uid?LS:(peers[u]&&peers[u].stream);if(s&&vv.srcObject!==s)vv.srcObject=s;fill(e,all[u],u===ME.uid,u)});
for(var k in have)box.removeChild(have[k])}
var g2=VIEW==='g';grid.className=g2?'g2':'';sync(main,(!g2&&host)?[host]:[]);sync(grid,g2?ids:ids.filter(function(u){return u!==host}));plist();document.getElementById('cn').textContent=ids.length;var q='#2DD4A0';for(var u in peers){var cs=peers[u].pc.connectionState;if(cs==='failed'){q='#F0505A';break}if(cs==='connecting'||cs==='new'||cs==='disconnected')q='#E5B25D'}document.getElementById('wf').style.color=q;
var n=ids.length;document.getElementById('sub').textContent=n+(n>10||n<3&&n!==2?' مشارك':n===2?' مشاركان':' مشاركين');
document.getElementById('wait').textContent=host?'':'بانتظار انضمام المدرّس…'}
function peer(u){if(peers[u])return peers[u];var pc=new RTCPeerConnection(CFG),o={pc:pc,stream:null,q:[],rd:false};peers[u]=o;
if(LS)LS.getTracks().forEach(function(t){pc.addTrack(t,LS)});
pc.ontrack=function(e){o.stream=e.streams[0];if(!ana[u])watch(u,o.stream);render()};
pc.onicecandidate=function(e){if(e.candidate)sig(u,'i',e.candidate)};
pc.onconnectionstatechange=function(){if(pc.connectionState==='failed'&&ME.uid<u)offer(u)};
if(ME.uid<u)offer(u);return o}
async function offer(u){var o=peers[u];try{var f=await o.pc.createOffer();await o.pc.setLocalDescription(f);sig(u,'o',o.pc.localDescription)}catch(e){}}
function sig(to,k,d){var id=Date.now()+'_'+Math.floor(Math.random()*99999);put('s/'+id,{f:ME.uid,to:to,k:k,d:JSON.stringify(d)})}
async function onSig(id,s){if(seen[id])return;seen[id]=1;put('s/'+id,null);
if(s.k==='m'){if(P[s.f]&&P[s.f].r==='t'&&!st.m){st.m=true;if(LS)LS.getAudioTracks().forEach(function(t){t.enabled=false});btn();pub();render()}return}
var o=peer(s.f);try{var d=JSON.parse(s.d);
if(s.k==='o'){await o.pc.setRemoteDescription(d);o.rd=true;var a=await o.pc.createAnswer();await o.pc.setLocalDescription(a);sig(s.f,'a',o.pc.localDescription);fl(o)}
else if(s.k==='a'){await o.pc.setRemoteDescription(d);o.rd=true;fl(o)}
else if(s.k==='i'){if(o.rd)await o.pc.addIceCandidate(d);else o.q.push(d)}}catch(e){}}
function fl(o){var q=o.q;o.q=[];q.forEach(function(c){o.pc.addIceCandidate(c).catch(function(){})})}
function upd(n){if(!ME||!n)return;var now=Date.now(),p=n.p||{},np={};
for(var u in p){if(u===ME.uid)continue;var t=JSON.stringify(p[u].t);if(last[u]===undefined||last[u].t!==t)last[u]={t:t,at:now};if(now-last[u].at<25000)np[u]=p[u]}
for(var u in peers)if(!np[u]){try{peers[u].pc.close()}catch(e){}delete peers[u];delete ana[u]}
P=np;for(var u in np)peer(u);
var s=n.s||{};for(var id in s)if(s[id]&&s[id].to===ME.uid)onSig(id,s[id]);
var x=n.x||{},ks=Object.keys(x).sort(),box=document.getElementById('msgs'),add=false;
ks.forEach(function(k){if(chatSeen[k])return;chatSeen[k]=1;var m=x[k],me=m.u===ME.uid,em=emOnly(m.m||'')&&(m.m||'').length<=14,d=document.createElement('div');d.className='m'+(me?' me':'')+(em?' em':'');d.innerHTML=(em&&me?'':'<small>'+esc(m.n||'')+'</small>')+esc(m.m||'');box.appendChild(d);add=true;
if(!me&&!document.getElementById('chat').classList.contains('open')){unread++;document.getElementById('dt').style.display='block';var f=document.getElementById('fl'),g=document.createElement('div');g.innerHTML='<b>'+esc(m.n||'')+':</b>'+esc(m.m||'');f.appendChild(g);while(f.children.length>2)f.removeChild(f.firstChild);setTimeout(function(){if(g.parentNode)g.parentNode.removeChild(g)},7000)}});
if(add)box.scrollTop=box.scrollHeight;render()}
function stopAll(){try{clearInterval(hb)}catch(e){}for(var u in peers){try{peers[u].pc.close()}catch(e){}}try{LS&&LS.getTracks().forEach(function(t){t.stop()})}catch(e){}}
</script></body></html>"""
}

private class GBridge(val c: Context, val path: () -> String) {
    @JavascriptInterface fun put(p: String, j: String) { val base = path(); Thread { Net.put(c, "$base/$p", j) }.start() }
    @JavascriptInterface fun up() { android.os.Handler(android.os.Looper.getMainLooper()).post { GCall.up = true } }
    @JavascriptInterface fun err(m: String) { android.os.Handler(android.os.Looper.getMainLooper()).post { GCall.err = m.take(160) } }
    @JavascriptInterface fun cam() { android.os.Handler(android.os.Looper.getMainLooper()).post { GCall.camAsk++ } }
    @JavascriptInterface fun leave() { android.os.Handler(android.os.Looper.getMainLooper()).post { Store.session(c)?.let { GCall.leave(c, it) } } }
    @JavascriptInterface fun endAll() { android.os.Handler(android.os.Looper.getMainLooper()).post { Store.session(c)?.let { GCall.endAll(c, it) } } }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GroupCallOverlay(a: Account) {
    if (!GCall.active) return
    val c = LocalContext.current
    androidx.activity.compose.BackHandler { }
    var pendingMode by remember { mutableStateOf("v") }
    var ready by remember(GCall.cid) { mutableStateOf(false) }
    var loaded by remember(GCall.cid) { mutableStateOf(false) }
    var started by remember(GCall.cid) { mutableStateOf(false) }
    val perm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        if (GCall.st == "ring") GCall.join(c, pendingMode) else ready = true
    }
    val camPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { g ->
        if (g) GCall.web?.post { GCall.web?.evaluateJavascript("addVideo()", null) }
    }
    fun has(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(c, p) == android.content.pm.PackageManager.PERMISSION_GRANTED
    fun ok() = has(android.Manifest.permission.RECORD_AUDIO)
    val perms = arrayOf(android.Manifest.permission.RECORD_AUDIO, android.Manifest.permission.CAMERA)
    val permsA = arrayOf(android.Manifest.permission.RECORD_AUDIO)
    fun need() = if (GCall.mode == "a") permsA else perms
    /* ما نفتح الصفحة إلا بعد ما تنحسم الصلاحيات حتى ما يفشل الميكروفون/الكاميرا بأول لحظة */
    LaunchedEffect(GCall.cid, GCall.st) {
        if (GCall.st != "live") return@LaunchedEffect
        if (need().all { has(it) }) ready = true else { pendingMode = GCall.mode; perm.launch(need()) }
    }
    LaunchedEffect(GCall.camAsk) {
        if (GCall.camAsk == 0 || GCall.st != "live") return@LaunchedEffect
        if (has(android.Manifest.permission.CAMERA)) GCall.web?.post { GCall.web?.evaluateJavascript("addVideo()", null) } else camPerm.launch(android.Manifest.permission.CAMERA)
    }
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
    /* الاتصال شغال: نقرأ حالة الغرفة كل ثانية ونمررها للصفحة */
    LaunchedEffect(GCall.st, GCall.cid) {
        if (GCall.st != "live") return@LaunchedEffect
        val my = GCall.cid; val r = GCall.room; val path = "gcall/" + Net.okKey(r)
        try { val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager; am.mode = AudioManager.MODE_IN_COMMUNICATION; @Suppress("DEPRECATION") am.isSpeakerphoneOn = true } catch (_: Throwable) {}
        var n = 0
        try {
            while (GCall.st == "live" && GCall.cid == my) {
                val node = withContext(Dispatchers.IO) { Net.get(c, "$path/c$my") }
                if (node != null && node != "null") GCall.web?.post { try { GCall.web?.evaluateJavascript("upd($node)", null) } catch (_: Throwable) {} }
                if (n++ % 3 == 0 && !GCall.host) {
                    val cur = withContext(Dispatchers.IO) { Net.obj(Net.get(c, "$path/cur")) }
                    if (cur != null && (cur.optInt("end") == 1 || cur.optLong("cid") != my)) { GCall.web?.post { GCall.web?.evaluateJavascript("stopAll()", null) }; GCall.endText = "انتهى الدرس المباشر"; GCall.leave(c, a); break }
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
    /* لا ننتظر الصلاحيات للأبد: بعد 5 ثواني نبدأ بأي حال (الصفحة تتصرف إذا ما توفر ميكروفون/كاميرا) */
    LaunchedEffect(GCall.cid) { delay(5000); ready = true }
    LaunchedEffect(GCall.cid) { delay(10000); if (!GCall.up && GCall.err.isEmpty()) GCall.err = "لم تُحمَّل صفحة الدرس. حدّث Android System WebView من متجر Play ثم أعد المحاولة" }
    LaunchedEffect(ready, loaded) {
        if (ready && loaded && !started && GCall.st == "live") {
            started = true
            val init = JSONObject().put("uid", a.uid).put("name", a.name).put("host", GCall.host).put("mode", GCall.mode).put("title", ChatApi.roomName(GCall.room)).toString()
            GCall.web?.post { try { GCall.web?.evaluateJavascript("go(" + JSONObject.quote(init) + ")", null) } catch (_: Throwable) {} }
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF0A0F16)).pointerInput(Unit) { detectTapGestures { } }) {
        AndroidView({ ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true; settings.mediaPlaybackRequiresUserGesture = false; settings.domStorageEnabled = true
                setBackgroundColor(0xFF0A0F16.toInt())
                webChromeClient = object : WebChromeClient() { override fun onPermissionRequest(r: PermissionRequest) { r.grant(r.resources) } }
                val my = GCall.cid; val room = GCall.room
                addJavascriptInterface(GBridge(ctx.applicationContext) { "gcall/" + Net.okKey(room) + "/c$my" }, "AF")
                webViewClient = object : WebViewClient() { override fun onPageFinished(v: WebView, url: String?) { loaded = true } }
                loadDataWithBaseURL("https://call.alfarabi.app/", GCall.HTML, "text/html", "utf-8", null)
                GCall.web = this
            }
        }, Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), onRelease = { try { it.evaluateJavascript("stopAll()", null); it.destroy() } catch (_: Throwable) {}; if (GCall.web === it) GCall.web = null })
        if (!GCall.up || GCall.err.isNotEmpty()) Column(Modifier.fillMaxSize().background(Color(0xFF0A0F16)).statusBarsPadding().navigationBarsPadding().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            T(if (GCall.err.isEmpty()) "جاري الانضمام إلى الدرس…" else "تعذّر عرض شاشة الدرس", 20.sp, FontWeight.ExtraBold, Color.White)
            if (GCall.err.isNotEmpty()) { Spacer(Modifier.height(10.dp)); T(GCall.err, 13.sp, FontWeight.SemiBold, Color(0xFFFF8A80), align = androidx.compose.ui.text.style.TextAlign.Center) }
            Spacer(Modifier.height(24.dp))
            Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(Color(0xFFF0505A)).clickable { GCall.leave(c, a) }.padding(horizontal = 28.dp, vertical = 12.dp)) { T("خروج", 16.sp, FontWeight.ExtraBold, Color.White) }
        }
    }
}

@Composable
private fun GBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, bg: Color, rot: Float, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(bg).clickable { onClick() }, contentAlignment = Alignment.Center) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(32.dp).rotate(rot)) }
        Spacer(Modifier.height(8.dp)); T(label, 13.sp, FontWeight.Bold, Color(0xDDFFFFFF))
    }
}
