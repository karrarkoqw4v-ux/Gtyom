package com.alfarabi.app

import android.content.Context
import androidx.compose.runtime.*
import org.json.JSONObject
import org.webrtc.*
import java.util.concurrent.Executors

private open class CSdp : SdpObserver {
    override fun onCreateSuccess(d: SessionDescription) {}
    override fun onSetSuccess() {}
    override fun onCreateFailure(e: String?) {}
    override fun onSetFailure(e: String?) {}
}

/** محرك المكالمة الخاصة (صوت + كاميرا اختيارية) أصلي بدون HTML. الإشارات co/cn/ci بنفس صيغة النسخة القديمة. */
object CallRtc {
    var remote by mutableStateOf<VideoTrack?>(null)
    var local by mutableStateOf<VideoTrack?>(null)
    var egl: EglBase? = null
        private set
    private var factory: PeerConnectionFactory? = null
    private var adm: org.webrtc.audio.JavaAudioDeviceModule? = null
    private var pc: PeerConnection? = null
    private var aSrc: AudioSource? = null; private var aTr: AudioTrack? = null
    private var vSrc: VideoSource? = null; private var vTr: VideoTrack? = null
    private var cap: CameraVideoCapturer? = null; private var helper: SurfaceTextureHelper? = null
    private var capturing = false
    private var app: Context? = null
    private var ex = Executors.newSingleThreadExecutor()
    private var remoteSet = false
    private val ice = ArrayList<IceCandidate>()
    private val queue = ArrayList<Pair<String, String>>()
    @Volatile private var started = false
    @Volatile private var connectedAt = 0L

    private fun send(t: String, d: String) { val c = app ?: return; if (Call.active) Thread { Call.ev(c, t, JSONObject().put("d", d)) }.start() }

    fun start(c: Context, role: String) {
        if (started) return
        started = true; app = c.applicationContext; remoteSet = false; ice.clear(); remote = null; local = null; connectedAt = 0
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
                val cfg = PeerConnection.RTCConfiguration(Turn.servers()); cfg.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN; cfg.bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
                val p = f.createPeerConnection(cfg, object : PeerConnection.Observer {
                    override fun onSignalingChange(s: PeerConnection.SignalingState?) {}
                    override fun onIceConnectionChange(s: PeerConnection.IceConnectionState?) {}
                    override fun onIceConnectionReceivingChange(b: Boolean) {}
                    override fun onIceGatheringChange(s: PeerConnection.IceGatheringState?) {}
                    override fun onIceCandidate(c: IceCandidate) { send("ci", JSONObject().put("candidate", c.sdp).put("sdpMid", c.sdpMid).put("sdpMLineIndex", c.sdpMLineIndex).toString()) }
                    override fun onIceCandidatesRemoved(c: Array<out IceCandidate>?) {}
                    override fun onAddStream(s: MediaStream?) {}
                    override fun onRemoveStream(s: MediaStream?) {}
                    override fun onDataChannel(d: DataChannel?) {}
                    override fun onRenegotiationNeeded() {}
                    override fun onTrack(t: RtpTransceiver) { val tr = t.receiver.track(); if (tr is VideoTrack) { remote = tr; if (connectedAt > 0) Call.remoteVid = true } }
                    override fun onConnectionChange(s: PeerConnection.PeerConnectionState) {
                        if (s == PeerConnection.PeerConnectionState.CONNECTED) connectedAt = System.currentTimeMillis()
                        if (s == PeerConnection.PeerConnectionState.FAILED && Call.st == "conn") android.os.Handler(android.os.Looper.getMainLooper()).post { val cc = app; if (cc != null) { Thread { Call.ev(cc, "ce", JSONObject().put("dur", 0)) }.start(); Call.finish(cc, "تعذّر الاتصال الصوتي") } }
                    }
                }) ?: return@execute
                pc = p
                val asrc = f.createAudioSource(MediaConstraints()); aSrc = asrc
                val at = f.createAudioTrack("a0", asrc); at.setEnabled(!Call.muted); aTr = at; p.addTrack(at, listOf("s0"))
                val vs = f.createVideoSource(false); vSrc = vs
                val vt = f.createVideoTrack("v0", vs); vt.setEnabled(false); vTr = vt; local = vt; p.addTrack(vt, listOf("s0"))
                if (role == "out") p.createOffer(object : CSdp() { override fun onCreateSuccess(d: SessionDescription) { p.setLocalDescription(CSdp(), d); send("co", sdpJson(d)) } }, MediaConstraints())
                val q = synchronized(queue) { val x = ArrayList(queue); queue.clear(); x }
                q.forEach { handle(it.first, it.second) }
                if (Call.cam) cameraOn()
            } catch (t: Throwable) { android.os.Handler(android.os.Looper.getMainLooper()).post { app?.let { Call.finish(it, "تعذّر تشغيل الاتصال") } } }
        }
    }

    private fun sdpJson(d: SessionDescription) = JSONObject().put("type", d.type.canonicalForm()).put("sdp", d.description).toString()

    fun input(t: String, d: String) {
        if (!started) { synchronized(queue) { queue.add(t to d) }; return }
        ex.execute { if (pc == null) synchronized(queue) { queue.add(t to d) } else handle(t, d) }
    }

    private fun flush() { val p = pc ?: return; ice.toList().forEach { p.addIceCandidate(it) }; ice.clear() }

    private fun handle(t: String, d: String) {
        val p = pc ?: return
        val o = try { JSONObject(d) } catch (_: Throwable) { return }
        when (t) {
            "co" -> p.setRemoteDescription(object : CSdp() {
                override fun onSetSuccess() { remoteSet = true; flush(); p.createAnswer(object : CSdp() { override fun onCreateSuccess(d2: SessionDescription) { p.setLocalDescription(CSdp(), d2); send("cn", sdpJson(d2)) } }, MediaConstraints()) }
            }, SessionDescription(SessionDescription.Type.OFFER, o.optString("sdp")))
            "cn" -> p.setRemoteDescription(object : CSdp() { override fun onSetSuccess() { remoteSet = true; flush() } }, SessionDescription(SessionDescription.Type.ANSWER, o.optString("sdp")))
            "ci" -> { val ic = IceCandidate(o.optString("sdpMid"), o.optInt("sdpMLineIndex"), o.optString("candidate")); if (remoteSet) p.addIceCandidate(ic) else ice.add(ic) }
        }
    }

    fun setMute(m: Boolean) { aTr?.setEnabled(!m) }
    fun setCam(on: Boolean) {
        if (!started) return
        ex.execute { if (on) cameraOn() else cameraOff(); send("cv", if (on) "1" else "0") }
    }

    private fun cameraOn() {
        val c = app ?: return; val e = egl ?: return; val vs = vSrc ?: return
        try {
            if (cap == null) {
                val en = Camera2Enumerator(c)
                val name = en.deviceNames.firstOrNull { en.isFrontFacing(it) } ?: en.deviceNames.firstOrNull() ?: run { Call.cam = false; return }
                val cp = en.createCapturer(name, null) ?: run { Call.cam = false; return }
                val h = SurfaceTextureHelper.create("ccap", e.eglBaseContext); cp.initialize(h, c, vs.capturerObserver); cap = cp; helper = h
            }
            if (!capturing) { cap?.startCapture(480, 640, 24); capturing = true }
            vTr?.setEnabled(true); send("cv", "1")
        } catch (_: Throwable) { Call.cam = false }
    }
    private fun cameraOff() { vTr?.setEnabled(false); try { if (capturing) cap?.stopCapture() } catch (_: Throwable) {}; capturing = false }

    fun end() {
        if (!started && factory == null) return
        started = false
        val p = pc; val cp = cap; val h = helper; val f = factory; val m = adm; val e = egl; val at = aTr; val asrc = aSrc; val vt = vTr; val vs = vSrc
        pc = null; cap = null; helper = null; factory = null; adm = null; egl = null; aTr = null; aSrc = null; vTr = null; vSrc = null
        capturing = false; remote = null; local = null; remoteSet = false; ice.clear(); synchronized(queue) { queue.clear() }
        Thread {
            try { p?.close(); p?.dispose() } catch (_: Throwable) {}
            try { cp?.stopCapture() } catch (_: Throwable) {}
            try { cp?.dispose() } catch (_: Throwable) {}
            try { h?.dispose() } catch (_: Throwable) {}
            try { at?.dispose(); asrc?.dispose(); vt?.dispose(); vs?.dispose() } catch (_: Throwable) {}
            try { f?.dispose() } catch (_: Throwable) {}
            try { m?.release() } catch (_: Throwable) {}
            try { e?.release() } catch (_: Throwable) {}
        }.start()
    }
}

/** خوادم STUN + TURN (للشبكات اللي ما تسمح بالاتصال المباشر مثل بيانات الموبايل) */
object Turn {
    fun servers(): List<PeerConnection.IceServer> = listOf(
        PeerConnection.IceServer.builder(listOf("stun:stun.l.google.com:19302", "stun:stun1.l.google.com:19302", "stun:stun.cloudflare.com:3478")).createIceServer(),
        PeerConnection.IceServer.builder(listOf("turn:openrelay.metered.ca:80", "turn:openrelay.metered.ca:443", "turn:openrelay.metered.ca:443?transport=tcp", "turns:openrelay.metered.ca:443?transport=tcp"))
            .setUsername("openrelayproject").setPassword("openrelayproject").createIceServer()
    )
}
