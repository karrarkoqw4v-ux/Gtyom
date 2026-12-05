package com.alfarabi.app

import android.content.Context
import androidx.compose.runtime.*
import org.json.JSONObject
import org.webrtc.*
import java.util.concurrent.Executors

/** مشارك بالدرس المباشر (حالته تتحدّث من القاعدة، وفيديوه من اتصال WebRTC مباشر) */
class GPeer(val uid: String) {
    var name by mutableStateOf("")
    var teacher by mutableStateOf(false)
    var muted by mutableStateOf(true)
    var video by mutableStateOf(false)
    var hand by mutableStateOf(false)
    var speaking by mutableStateOf(false)
    var conn by mutableStateOf("new")
    var track by mutableStateOf<VideoTrack?>(null)
    internal var pc: PeerConnection? = null
    internal val pendingIce = ArrayList<IceCandidate>()
    internal var remoteSet = false
    internal var okAt = System.currentTimeMillis()
}

class GMsg(val id: String, val uid: String, val name: String, val text: String, val ts: Long, val teacher: Boolean)

private open class Sdp : SdpObserver {
    override fun onCreateSuccess(d: SessionDescription) {}
    override fun onSetSuccess() {}
    override fun onCreateFailure(e: String?) {}
    override fun onSetFailure(e: String?) {}
}

/**
 * محرك الدرس المباشر (أصلي بدون HTML): اتصال WebRTC مباشر بين كل زوج مشاركين.
 * الإشارات والحضور والمحادثة عبر القاعدة: gcall/<غرفة>/c<cid>/{p,s,x} (نفس المسارات القديمة).
 */
object GRtc {
    val peers = mutableStateMapOf<String, GPeer>()
    val msgs = mutableStateListOf<GMsg>()
    var micOff by mutableStateOf(true)
    var camOn by mutableStateOf(false)
    var hand by mutableStateOf(false)
    var meSpeaking by mutableStateOf(false)
    var localTrack by mutableStateOf<VideoTrack?>(null)
    var error by mutableStateOf("")
    var egl: EglBase? = null
        private set

    private var factory: PeerConnectionFactory? = null
    private var adm: org.webrtc.audio.JavaAudioDeviceModule? = null
    private var audioSrc: AudioSource? = null
    private var audioTrack: AudioTrack? = null
    private var vSrc: VideoSource? = null
    private var vTrack: VideoTrack? = null
    private var capturer: CameraVideoCapturer? = null
    private var helper: SurfaceTextureHelper? = null
    private var capturing = false
    private var app: Context? = null
    private var me: Account? = null
    private var host = false
    private var path = ""
    @Volatile private var running = false
    private var ex = Executors.newSingleThreadExecutor()
    private val seenSig = HashSet<String>()
    private val seenMsg = HashSet<String>()
    private val beats = HashMap<String, Pair<String, Long>>()

    private fun put(sub: String, json: String) { val c = app ?: return; val p = path; Thread { try { Net.put(c, "$p/$sub", json) } catch (_: Throwable) {} }.start() }

    fun start(c: Context, a: Account, basePath: String, isHost: Boolean, wantVideo: Boolean) {
        stop()
        app = c.applicationContext; me = a; host = isHost; path = basePath; running = true; error = ""
        seenSig.clear(); seenMsg.clear(); beats.clear(); peers.clear(); msgs.clear()
        micOff = !isHost; camOn = false; hand = false; meSpeaking = false
        ex = Executors.newSingleThreadExecutor()
        ex.execute {
            try {
                val ctx = app ?: return@execute
                PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(ctx).createInitializationOptions())
                val e = EglBase.create(); egl = e
                val m = org.webrtc.audio.JavaAudioDeviceModule.builder(ctx).createAudioDeviceModule(); adm = m
                val f = PeerConnectionFactory.builder().setAudioDeviceModule(m)
                    .setVideoEncoderFactory(DefaultVideoEncoderFactory(e.eglBaseContext, true, true))
                    .setVideoDecoderFactory(DefaultVideoDecoderFactory(e.eglBaseContext)).createPeerConnectionFactory()
                factory = f
                val asrc = f.createAudioSource(MediaConstraints()); audioSrc = asrc
                val at = f.createAudioTrack("a0", asrc); at.setEnabled(!micOff); audioTrack = at
                val vs = f.createVideoSource(false); vSrc = vs
                val vt = f.createVideoTrack("v0", vs); vt.setEnabled(false); vTrack = vt
                localTrack = vt
                if (wantVideo) cameraOn()
                publish()
            } catch (t: Throwable) { error = "تعذّر تشغيل محرك الاتصال: " + (t.message ?: t.javaClass.simpleName) }
        }
        Thread { while (running) { publish(); try { Thread.sleep(4000) } catch (_: InterruptedException) {} } }.also { it.isDaemon = true }.start()
        Thread { while (running) { try { Thread.sleep(800) } catch (_: InterruptedException) {}; stats() } }.also { it.isDaemon = true }.start()
    }

    private fun publish() {
        val a = me ?: return
        val o = JSONObject().put("n", a.name).put("r", if (host) "t" else "s").put("m", if (micOff) 1 else 0).put("v", if (camOn) 1 else 0).put("h", if (hand) 1 else 0)
            .put("t", JSONObject().put(".sv", "timestamp"))
        put("p/" + a.uid, o.toString())
    }

    /* ======== أدوات المستخدم ======== */
    fun setMic(off: Boolean) { micOff = off; audioTrack?.setEnabled(!off); publish() }
    fun toggleHand() { hand = !hand; publish() }

    fun setCamera(on: Boolean) { ex.execute { if (on) cameraOn() else cameraOff(); publish() } }

    private fun cameraOn() {
        val c = app ?: return; val e = egl ?: return; val vs = vSrc ?: return
        try {
            if (capturer == null) {
                val en = Camera2Enumerator(c)
                val name = en.deviceNames.firstOrNull { en.isFrontFacing(it) } ?: en.deviceNames.firstOrNull()
                if (name == null) { camOn = false; return }
                val cap = en.createCapturer(name, null) ?: run { camOn = false; return }
                val h = SurfaceTextureHelper.create("gcap", e.eglBaseContext)
                cap.initialize(h, c, vs.capturerObserver); capturer = cap; helper = h
            }
            if (!capturing) { capturer?.startCapture(640, 480, 24); capturing = true }
            vTrack?.setEnabled(true); camOn = true
        } catch (t: Throwable) { camOn = false; error = "تعذّر تشغيل الكاميرا" }
    }

    private fun cameraOff() {
        vTrack?.setEnabled(false)
        try { if (capturing) capturer?.stopCapture() } catch (_: Throwable) {}
        capturing = false; camOn = false
    }

    fun sendChat(text: String) {
        val a = me ?: return; val t = text.trim(); if (t.isEmpty()) return
        val id = System.currentTimeMillis().toString() + "_" + (Math.random() * 999).toInt()
        seenMsg.add(id)
        msgs.add(GMsg(id, a.uid, a.name, t, System.currentTimeMillis(), host))
        put("x/$id", JSONObject().put("u", a.uid).put("n", a.name).put("m", t).put("ts", System.currentTimeMillis()).toString())
    }

    fun mute(uid: String) = sig(uid, "m", "{}")
    fun muteAll() { peers.values.filter { !it.teacher }.forEach { sig(it.uid, "m", "{}") } }

    /* ======== حالة الغرفة من القاعدة (تُستدعى كل ثانية) ======== */
    fun onNode(n: JSONObject) { if (!running) return; ex.execute { try { process(n) } catch (_: Throwable) {} } }

    private fun process(n: JSONObject) {
        val a = me ?: return; val now = System.currentTimeMillis()
        val p = n.optJSONObject("p") ?: JSONObject()
        val alive = HashSet<String>()
        p.keys().asSequence().toList().forEach { uid ->
            if (uid == a.uid) return@forEach
            val o = p.optJSONObject(uid) ?: return@forEach
            val beat = o.opt("t")?.toString() ?: ""
            val old = beats[uid]
            if (old == null || old.first != beat) beats[uid] = beat to now
            if (now - (beats[uid]?.second ?: now) > 25000) return@forEach
            alive.add(uid)
            val pe = peers.getOrPut(uid) { GPeer(uid) }
            pe.name = o.optString("n"); pe.teacher = o.optString("r") == "t"; pe.muted = o.optInt("m") == 1; pe.video = o.optInt("v") == 1; pe.hand = o.optInt("h") == 1
            ensure(pe)
        }
        peers.keys.toList().forEach { if (it !in alive) closePeer(it) }
        n.optJSONObject("s")?.let { s ->
            s.keys().asSequence().toList().sorted().forEach { id ->
                val o = s.optJSONObject(id) ?: return@forEach
                if (o.optString("to") == a.uid && seenSig.add(id)) { put("s/$id", "null"); handleSig(o) }
            }
        }
        n.optJSONObject("x")?.let { x ->
            x.keys().asSequence().toList().sorted().forEach { id ->
                if (!seenMsg.add(id)) return@forEach
                val m = x.optJSONObject(id) ?: return@forEach
                val u = m.optString("u")
                msgs.add(GMsg(id, u, m.optString("n"), m.optString("m"), m.optLong("ts"), peers[u]?.teacher == true))
            }
        }
    }

    /* ======== اتصالات WebRTC ======== */
    private fun ensure(pe: GPeer) {
        if (pe.pc != null) return
        val f = factory ?: return; val a = me ?: return
        val cfg = PeerConnection.RTCConfiguration(Turn.servers())
        cfg.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        cfg.bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
        val pc = f.createPeerConnection(cfg, object : PeerConnection.Observer {
            override fun onSignalingChange(s: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(s: PeerConnection.IceConnectionState?) {}
            override fun onIceConnectionReceivingChange(b: Boolean) {}
            override fun onIceGatheringChange(s: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(c: IceCandidate) { sig(pe.uid, "i", JSONObject().put("m", c.sdpMid).put("l", c.sdpMLineIndex).put("c", c.sdp).toString()) }
            override fun onIceCandidatesRemoved(c: Array<out IceCandidate>?) {}
            override fun onAddStream(s: MediaStream?) {}
            override fun onRemoveStream(s: MediaStream?) {}
            override fun onDataChannel(d: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onTrack(t: RtpTransceiver) { val tr = t.receiver.track(); if (tr is VideoTrack) pe.track = tr }
            override fun onConnectionChange(s: PeerConnection.PeerConnectionState) {
                pe.conn = s.name
                if (s == PeerConnection.PeerConnectionState.FAILED && a.uid < pe.uid) ex.execute { offer(pe) }
            }
        }) ?: return
        audioTrack?.let { pc.addTrack(it, listOf("s0")) }
        vTrack?.let { pc.addTrack(it, listOf("s0")) }
        pe.pc = pc
        if (a.uid < pe.uid) offer(pe)
    }

    private fun offer(pe: GPeer) {
        val pc = pe.pc ?: return
        pc.createOffer(object : Sdp() {
            override fun onCreateSuccess(d: SessionDescription) { pc.setLocalDescription(Sdp(), d); sig(pe.uid, "o", sdpJson(d)) }
        }, MediaConstraints())
    }

    private fun sdpJson(d: SessionDescription) = JSONObject().put("t", d.type.canonicalForm()).put("s", d.description).toString()

    private fun flush(pe: GPeer) { val pc = pe.pc ?: return; pe.pendingIce.toList().forEach { pc.addIceCandidate(it) }; pe.pendingIce.clear() }

    private fun handleSig(o: JSONObject) {
        val from = o.optString("f"); val k = o.optString("k")
        val d = try { JSONObject(o.optString("d")) } catch (_: Throwable) { JSONObject() }
        if (k == "m") { if (peers[from]?.teacher == true && !micOff) { micOff = true; audioTrack?.setEnabled(false); publish() }; return }
        val pe = peers.getOrPut(from) { GPeer(from) }
        ensure(pe)
        val pc = pe.pc ?: return
        when (k) {
            "o" -> pc.setRemoteDescription(object : Sdp() {
                override fun onSetSuccess() {
                    pe.remoteSet = true; flush(pe)
                    pc.createAnswer(object : Sdp() {
                        override fun onCreateSuccess(d2: SessionDescription) { pc.setLocalDescription(Sdp(), d2); sig(from, "a", sdpJson(d2)) }
                    }, MediaConstraints())
                }
            }, SessionDescription(SessionDescription.Type.OFFER, d.optString("s")))
            "a" -> pc.setRemoteDescription(object : Sdp() { override fun onSetSuccess() { pe.remoteSet = true; flush(pe) } },
                SessionDescription(SessionDescription.Type.ANSWER, d.optString("s")))
            "i" -> { val ic = IceCandidate(d.optString("m"), d.optInt("l"), d.optString("c")); if (pe.remoteSet) pc.addIceCandidate(ic) else pe.pendingIce.add(ic) }
        }
    }

    private fun sig(to: String, k: String, d: String) {
        val a = me ?: return
        val id = System.currentTimeMillis().toString() + "_" + (Math.random() * 99999).toInt()
        put("s/$id", JSONObject().put("f", a.uid).put("to", to).put("k", k).put("d", d).toString())
    }

    private fun closePeer(uid: String) {
        val pe = peers.remove(uid) ?: return
        try { pe.pc?.close(); pe.pc?.dispose() } catch (_: Throwable) {}
        pe.pc = null
    }

    /* ======== من يتكلم الآن (مستوى الصوت من إحصائيات الاتصال) ======== */
    private fun stats() {
        val a = me
        if (a != null) peers.values.toList().forEach { pe ->
            if (pe.conn == "CONNECTED") pe.okAt = System.currentTimeMillis()
            else if (a.uid < pe.uid && pe.pc != null && System.currentTimeMillis() - pe.okAt > 15000) { pe.okAt = System.currentTimeMillis(); pe.remoteSet = false; pe.pendingIce.clear(); ex.execute { offer(pe) } }
        }
        peers.values.toList().forEach { pe ->
            try {
                pe.pc?.getStats(RTCStatsCollectorCallback { rep ->
                    var lvl = 0.0; var mine = 0.0
                    for (s in rep.statsMap.values) {
                        if (s.type == "inbound-rtp" && s.members["kind"] == "audio") lvl = maxOf(lvl, (s.members["audioLevel"] as? Double) ?: 0.0)
                        if (s.type == "media-source" && s.members["kind"] == "audio") mine = maxOf(mine, (s.members["audioLevel"] as? Double) ?: 0.0)
                    }
                    pe.speaking = lvl > 0.02 && !pe.muted
                    meSpeaking = mine > 0.02 && !micOff
                })
            } catch (_: Throwable) {}
        }
    }

    fun stop() {
        if (!running && factory == null) return
        running = false
        val pcs = peers.values.mapNotNull { it.pc }; peers.clear(); msgs.clear()
        val cap = capturer; val h = helper; val f = factory; val m = adm; val e = egl
        val at = audioTrack; val asrc = audioSrc; val vt = vTrack; val vs = vSrc
        capturer = null; helper = null; factory = null; adm = null; egl = null; audioTrack = null; audioSrc = null; vTrack = null; vSrc = null
        capturing = false; camOn = false; localTrack = null; micOff = true; hand = false
        Thread {
            try { pcs.forEach { try { it.close(); it.dispose() } catch (_: Throwable) {} } } catch (_: Throwable) {}
            try { cap?.stopCapture() } catch (_: Throwable) {}
            try { cap?.dispose() } catch (_: Throwable) {}
            try { h?.dispose() } catch (_: Throwable) {}
            try { at?.dispose(); asrc?.dispose(); vt?.dispose(); vs?.dispose() } catch (_: Throwable) {}
            try { f?.dispose() } catch (_: Throwable) {}
            try { m?.release() } catch (_: Throwable) {}
            try { e?.release() } catch (_: Throwable) {}
        }.start()
    }
}
