package com.alfarabi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack

private val GOLD = Color(0xFFE5B94A)
private val BG = Color(0xFF0A0F16)
private val CARD = Color(0xFF161C26)
private val GREEN = Color(0xFF2DD4A0)
private val RED = Color(0xFFF0505A)

private class Tile(val uid: String, val name: String, val teacher: Boolean, val muted: Boolean, val video: Boolean, val hand: Boolean, val speaking: Boolean, val track: VideoTrack?, val me: Boolean)

@Composable
fun RtcVideo(track: VideoTrack?, mirror: Boolean, modifier: Modifier) {
    val egl = GRtc.egl ?: return
    var view by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
    AndroidView({ ctx ->
        SurfaceViewRenderer(ctx).apply {
            init(egl.eglBaseContext, null); setEnableHardwareScaler(true)
            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL); setMirror(mirror); view = this
        }
    }, modifier, onRelease = { try { it.release() } catch (_: Throwable) {} })
    DisposableEffect(track, view) {
        val v = view; val t = track
        if (t != null && v != null) { try { t.addSink(v) } catch (_: Throwable) {} }
        onDispose { if (t != null && v != null) { try { t.removeSink(v) } catch (_: Throwable) {} } }
    }
}

@Composable
private fun TileView(t: Tile, modifier: Modifier, small: Boolean = false) {
    val ring = if (t.teacher) GOLD else if (t.speaking) GREEN else Color(0x22FFFFFF)
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(CARD).border(if (t.teacher || t.speaking) 2.5.dp else 1.dp, ring, RoundedCornerShape(16.dp))) {
        if (t.video && t.track != null) RtcVideo(t.track, t.me, Modifier.fillMaxSize())
        else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1E2733), Color(0xFF111821)))), contentAlignment = Alignment.Center) {
            Avatar("", t.name, if (small) 44.dp else 84.dp, logo = false)
        }
        Row(Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(50)).background(Color(0x99000000)).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (t.muted) { Icon(Ic.micOff, null, tint = RED, modifier = Modifier.size(13.dp)); Spacer(Modifier.width(4.dp)) }
            T((if (t.me) "أنت" else t.name) + if (t.teacher) " · المدرّس" else "", if (small) 10.sp else 12.sp, FontWeight.Bold, Color.White, lines = 1)
        }
        if (t.hand) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(28.dp).clip(CircleShape).background(GOLD), contentAlignment = Alignment.Center) { Icon(Ic.hand, null, tint = Color(0xFF3A2A00), modifier = Modifier.size(16.dp)) }
    }
}

@Composable
private fun RoundBtn(icon: ImageVector, label: String, bg: Color, tint: Color = Color.White, badge: Int = 0, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Box(Modifier.size(52.dp).clip(CircleShape).background(bg).clickable { onClick() }, contentAlignment = Alignment.Center) { Icon(icon, label, tint = tint, modifier = Modifier.size(24.dp)) }
            if (badge > 0) Box(Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(RED), contentAlignment = Alignment.Center) { T(if (badge > 9) "9+" else "$badge", 10.sp, FontWeight.ExtraBold, Color.White) }
        }
        Spacer(Modifier.height(3.dp)); T(label, 10.sp, FontWeight.Bold, Color(0xCCFFFFFF), lines = 1)
    }
}

@Composable
fun GroupLive(a: Account) {
    val c = LocalContext.current
    var gallery by remember { mutableStateOf(true) }
    var sheet by remember { mutableStateOf("") }
    var seen by remember { mutableIntStateOf(0) }
    var secs by remember(GCall.cid) { mutableIntStateOf(0) }
    LaunchedEffect(GCall.cid) { while (true) { delay(1000); secs++ } }
    val camPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { g -> if (g) GRtc.setCamera(true) }
    fun toggleCam() {
        if (GRtc.camOn) GRtc.setCamera(false)
        else if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) GRtc.setCamera(true)
        else camPerm.launch(android.Manifest.permission.CAMERA)
    }
    val tiles = ArrayList<Tile>()
    tiles.add(Tile(a.uid, a.name, GCall.host, GRtc.micOff, GRtc.camOn, GRtc.hand, GRtc.meSpeaking, GRtc.localTrack, true))
    GRtc.peers.values.sortedWith(compareByDescending<GPeer> { it.teacher }.thenBy { it.name }).forEach { tiles.add(Tile(it.uid, it.name, it.teacher, it.muted, it.video, it.hand, it.speaking, it.track, false)) }
    tiles.sortByDescending { it.teacher }
    if (sheet == "chat") seen = GRtc.msgs.size
    val unread = (GRtc.msgs.size - seen).coerceAtLeast(0)
    val mm = "%02d:%02d".format(secs / 60, secs % 60)

    Box(Modifier.fillMaxSize().background(BG).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            /* الشريط العلوي */
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(RED)); Spacer(Modifier.width(6.dp))
                T("مباشر", 12.sp, FontWeight.ExtraBold, RED); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    T(ChatApi.roomName(GCall.room), 15.sp, FontWeight.ExtraBold, Color.White, lines = 1)
                    T(mm + " · " + tiles.size + " مشارك", 11.sp, FontWeight.SemiBold, Color(0x99FFFFFF))
                }
                Icon(Ic.wifi, null, tint = GREEN, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0x22FFFFFF)).clickable { GCall.min = true }, contentAlignment = Alignment.Center) { Icon(Ic.down, "تصغير", tint = Color.White, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0x22FFFFFF)).clickable { gallery = !gallery }, contentAlignment = Alignment.Center) { Icon(if (gallery) Ic.user else Ic.grid, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
            if (GRtc.error.isNotEmpty()) T(GRtc.error, 12.sp, FontWeight.Bold, Color(0xFFFF8A80), modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), align = TextAlign.Center)
            /* المنصة */
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp)) {
                if (tiles.size == 1) {
                    TileView(tiles[0], Modifier.fillMaxSize())
                    Column(Modifier.align(Alignment.Center).padding(top = 150.dp), horizontalAlignment = Alignment.CenterHorizontally) { T("بانتظار انضمام المشاركين…", 13.sp, FontWeight.SemiBold, Color(0x99FFFFFF)) }
                } else if (gallery) {
                    val cols = if (tiles.size <= 3) 1 else 2
                    val rows = tiles.chunked(cols)
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { r ->
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                r.forEach { TileView(it, Modifier.weight(1f).fillMaxHeight()) }
                                if (r.size < cols) Spacer(Modifier.weight((cols - r.size).toFloat()))
                            }
                        }
                    }
                } else {
                    val feat = tiles.firstOrNull { it.speaking && !it.me } ?: tiles.firstOrNull { it.teacher } ?: tiles[0]
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TileView(feat, Modifier.weight(1f).fillMaxWidth())
                        LazyRow(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tiles.filter { it.uid != feat.uid }) { TileView(it, Modifier.width(80.dp).fillMaxHeight(), small = true) }
                        }
                    }
                }
            }
            /* شريط الأزرار */
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundBtn(if (GRtc.micOff) Ic.micOff else Ic.mic, if (GRtc.micOff) "تشغيل" else "كتم", if (GRtc.micOff) RED else Color(0x33FFFFFF)) { GRtc.setMic(!GRtc.micOff) }
                RoundBtn(Ic.video, if (GRtc.camOn) "إيقاف" else "كاميرا", if (GRtc.camOn) Color(0x33FFFFFF) else RED) { toggleCam() }
                if (!GCall.host) RoundBtn(Ic.hand, "رفع يد", if (GRtc.hand) GOLD else Color(0x33FFFFFF), if (GRtc.hand) Color(0xFF3A2A00) else Color.White) { GRtc.toggleHand() }
                RoundBtn(Ic.chat, "محادثة", Color(0x33FFFFFF), badge = unread) { sheet = "chat" }
                RoundBtn(Ic.users, "الحضور", Color(0x33FFFFFF), badge = if (GCall.host) tiles.count { it.hand } else 0) { sheet = "people" }
                RoundBtn(Ic.phone, "خروج", RED) { sheet = "leave" }
            }
        }
        if (sheet.isNotEmpty()) Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { sheet = "" })
        if (sheet == "chat") ChatSheet(a) { sheet = "" }
        if (sheet == "people") PeopleSheet(tiles) { sheet = "" }
        if (sheet == "leave") Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(CARD).navigationBarsPadding().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (GCall.host) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(RED).clickable { GCall.endAll(c, a) }.padding(14.dp), contentAlignment = Alignment.Center) { T("إنهاء الدرس للجميع", 15.sp, FontWeight.ExtraBold, Color.White) }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x22FFFFFF)).clickable { GCall.leave(c, a) }.padding(14.dp), contentAlignment = Alignment.Center) { T("مغادرة الدرس", 15.sp, FontWeight.ExtraBold, Color.White) }
            Box(Modifier.fillMaxWidth().clickable { sheet = "" }.padding(10.dp), contentAlignment = Alignment.Center) { T("إلغاء", 14.sp, FontWeight.Bold, Color(0x99FFFFFF)) }
        }
    }
}

@Composable
private fun BoxScope.PeopleSheet(tiles: List<Tile>, close: () -> Unit) {
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.65f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(CARD).navigationBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("الحضور (" + tiles.size + ")", 17.sp, FontWeight.ExtraBold, Color.White, modifier = Modifier.weight(1f))
            if (GCall.host) Box(Modifier.clip(RoundedCornerShape(50)).background(RED).clickable { GRtc.muteAll() }.padding(horizontal = 14.dp, vertical = 6.dp)) { T("كتم الجميع", 12.sp, FontWeight.ExtraBold, Color.White) }
            Spacer(Modifier.width(8.dp)); Icon(Ic.x, null, tint = Color.White, modifier = Modifier.size(24.dp).clickable { close() })
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tiles) { t ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x14FFFFFF)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar("", t.name, 38.dp, logo = false); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { T(if (t.me) t.name + " (أنت)" else t.name, 14.sp, FontWeight.Bold, Color.White, lines = 1); if (t.teacher) T("المدرّس", 11.sp, FontWeight.SemiBold, GOLD) }
                    if (t.hand) Icon(Ic.hand, null, tint = GOLD, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Icon(if (t.muted) Ic.micOff else Ic.mic, null, tint = if (t.muted) RED else GREEN, modifier = Modifier.size(20.dp).clickable(enabled = GCall.host && !t.me && !t.muted) { GRtc.mute(t.uid) })
                    Spacer(Modifier.width(8.dp)); Icon(Ic.video, null, tint = if (t.video) GREEN else Color(0x66FFFFFF), modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ChatSheet(a: Account, close: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val ls = rememberLazyListState()
    LaunchedEffect(GRtc.msgs.size) { if (GRtc.msgs.isNotEmpty()) ls.animateScrollToItem(GRtc.msgs.size - 1) }
    val cream = Color(0xFFFFF8E7); val ink = Color(0xFF2B2418)
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.7f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(cream).navigationBarsPadding().imePadding().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("محادثة الدرس", 17.sp, FontWeight.ExtraBold, ink, modifier = Modifier.weight(1f))
            Icon(Ic.x, null, tint = ink, modifier = Modifier.size(24.dp).clickable { close() })
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), state = ls, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GRtc.msgs.toList()) { m ->
                val mine = m.uid == a.uid
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.Start else Alignment.End) {
                    T(m.name + if (m.teacher) " · المدرّس" else "", 10.sp, FontWeight.Bold, if (m.teacher) Color(0xFF9A6B00) else Color(0xFF8A7F6A))
                    Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (mine) Color(0xFFFFE9A8) else Color.White).padding(horizontal = 12.dp, vertical = 7.dp)) { T(m.text, 14.sp, FontWeight.SemiBold, ink, big = true) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("👍", "👏", "😂", "❤️", "🙏", "🔥").forEach { e -> Box(Modifier.clip(CircleShape).background(Color.White).clickable { GRtc.sendChat(e) }.padding(8.dp)) { T(e, 20.sp) } }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 16.dp, vertical = 11.dp)) {
                if (text.isEmpty()) T("اكتب رسالة…", 14.sp, FontWeight.SemiBold, Color(0xFFA89F8A))
                BasicTextField(text, { text = it }, textStyle = TextStyle(fontFamily = Cairo, fontSize = 14.sp, color = ink), cursorBrush = SolidColor(ink), modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(44.dp).clip(CircleShape).background(GOLD).clickable { if (text.isNotBlank()) { GRtc.sendChat(text); text = "" } }, contentAlignment = Alignment.Center) { Icon(Ic.send, null, tint = Color(0xFF3A2A00), modifier = Modifier.size(20.dp)) }
        }
    }
}

/** الشريط الأخضر تحت رأس المحادثة: الدرس/المكالمة جارية، اضغط للانضمام أو للرجوع */
@Composable
fun LiveBanner(a: Account, room: String) {
    val c = LocalContext.current
    var cur by remember(room) { mutableStateOf<org.json.JSONObject?>(null) }
    val elearn = isELearn(room)
    LaunchedEffect(room, GCall.st) {
        if (!elearn) return@LaunchedEffect
        while (true) {
            if (GCall.active) { cur = null } else {
                val o = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val cu = Net.obj(Net.get(c, "gcall/" + Net.okKey(room) + "/cur"))
                    if (cu == null || cu.optInt("end") == 1 || cu.optLong("cid") == 0L) null else {
                        val ps = Net.obj(Net.get(c, "gcall/" + Net.okKey(room) + "/c" + cu.optLong("cid") + "/p"))
                        val now = System.currentTimeMillis()
                        val alive = ps != null && ps.keys().asSequence().any { (ps.optJSONObject(it)?.optLong("t") ?: 0L) > now - 45000 }
                        if (alive) cu else null
                    }
                }
                cur = o
            }
            delay(5000)
        }
    }
    val mineGroup = GCall.active && GCall.room == room && GCall.min
    val mineCall = Call.active && Call.room == room && Call.min
    val show = mineGroup || mineCall || (cur != null && !GCall.active)
    if (!show) return
    val txt = if (mineGroup) "الدرس المباشر جارٍ — اضغط للرجوع" else if (mineCall) "المكالمة جارية — اضغط للرجوع" else "درس مباشر جارٍ — اضغط للانضمام"
    Row(Modifier.fillMaxWidth().background(Color(0xFF1FA878)).clickable {
        if (mineGroup) GCall.min = false else if (mineCall) Call.min = false
        else cur?.let { GCall.joinable(a, room, it.optString("n"), it.optString("uid"), it.optLong("cid")) }
    }.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.video, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        T(txt, 13.5.sp, FontWeight.ExtraBold, Color.White, modifier = Modifier.weight(1f))
        T(if (mineGroup || mineCall) "رجوع" else "انضمام", 13.sp, FontWeight.ExtraBold, Color.White)
    }
}

/** كبسولة خضراء صغيرة أعلى الشاشة للرجوع للمكالمة المصغّرة من أي صفحة */
@Composable
fun MinPill() {
    val g = GCall.active && GCall.min; val k = Call.active && Call.min
    if (!g && !k) return
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp), contentAlignment = Alignment.TopCenter) {
        Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1FA878)).clickable { if (g) GCall.min = false else Call.min = false }.padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.phone, null, tint = Color.White, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(8.dp))
            T(if (g) "الدرس المباشر جارٍ · رجوع" else "المكالمة جارية · " + Call.peer, 13.sp, FontWeight.ExtraBold, Color.White)
        }
    }
}
