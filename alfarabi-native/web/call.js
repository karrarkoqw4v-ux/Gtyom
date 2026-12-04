/* تعليم الفارابي — المكالمات الصوتية بالموقع (نفس Call.kt): نفس إشارات chat/g<غرفة>/m<id> بالحقل c
   cr طلب، ca قبول، cd رفض، ce إنهاء، co/cn/ci تبادل WebRTC — حتى تشتغل المكالمة بين الآيفون والأندرويد */
(function () {
  'use strict';
  var K = window.AFW.K, DO = K.DO, I = K.I, esc = K.esc, D = document, W = window;
  var CFG = { iceServers: [{ urls: 'stun:stun.l.google.com:19302' }, { urls: 'stun:stun1.l.google.com:19302' }, { urls: 'stun:stun.cloudflare.com:3478' }], iceCandidatePoolSize: 4, bundlePolicy: 'max-bundle' };
  var C = { room: '', cid: 0, role: '', st: '', peer: '', peerUid: '', t0: 0, muted: false, endText: '', done: {}, seq: 0, pc: null, ms: null, q: [], poll: null, start: 0, tick: null, ring: null };
  function me() { return K.Store.acc; }
  function okRtc() { return !!(W.RTCPeerConnection && navigator.mediaDevices && navigator.mediaDevices.getUserMedia); }
  function canCall(room, a) { return room.charAt(0) === 'd' && room.indexOf('dsup_') !== 0 && a.role !== 'admin' && room.slice(1).split('~').indexOf('admin') < 0; }
  function otherOf(room, a) { var u = K.uid(a); return room.slice(1).split('~').filter(function (x) { return x !== u; })[0] || ''; }
  K.callBtn = function (a, room, title) {
    var o = otherOf(room, a); if (!canCall(room, a) || !o || !okRtc()) return '';
    return '<button class="circ tap" style="width:44px;height:44px;background:color-mix(in srgb,var(--acc) 12%,transparent);color:var(--acc)" data-do="call|' + esc(room) + '|' + esc(o) + '|' + esc(title) + '">' + I('phone') + '</button>';
  };
  function ev(type, extra) {
    var a = me(); if (!a) return Promise.resolve(false);
    var id = Date.now() * 1000 + (C.seq++ % 1000), o = { id: id, u: K.uid(a), n: a.name, c: type, cid: C.cid, ts: Date.now() };
    if (extra) for (var k in extra) o[k] = extra[k];
    return K.put('chat/g' + K.okKey(C.room) + '/m' + id, o);
  }
  function S(t, d) { if (C.st) ev(t, { d: d ? JSON.stringify(d) : '' }); }

  /* ===================== WebRTC (نفس HTML المخفي بالأندرويد) ===================== */
  function mic() { if (C.ms) return Promise.resolve(C.ms); return navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true, autoGainControl: true } }).then(function (s) { C.ms = s; return s; }); }
  function go(r) {
    return mic().then(function (ms) {
      if (!C.st || C.st === 'end') { stopMedia(); return; }
      var pc = C.pc = new RTCPeerConnection(CFG);
      ms.getTracks().forEach(function (t) { pc.addTrack(t, ms); });
      pc.ontrack = function (e) { var au = D.getElementById('cau'); if (au) { au.srcObject = e.streams[0]; au.play().catch(function () { }); } };
      pc.onicecandidate = function (e) { if (e.candidate) S('ci', e.candidate.toJSON ? e.candidate.toJSON() : e.candidate); };
      pc.onconnectionstatechange = function () { if (pc.connectionState === 'failed' && C.st === 'conn') { ev('ce', { dur: 0 }); finish('تعذّر الاتصال الصوتي'); } };
      var p = r === 'out' ? pc.createOffer().then(function (o) { return pc.setLocalDescription(o); }).then(function () { S('co', pc.localDescription.toJSON ? pc.localDescription.toJSON() : pc.localDescription); }) : Promise.resolve();
      return p.then(function () { var x = C.q; C.q = []; return x.reduce(function (pp, it) { return pp.then(function () { return inp(it[0], it[1]); }); }, Promise.resolve()); });
    }, function () { hang(); K.toast('اسمح بالمايكروفون حتى تشتغل المكالمة'); });
  }
  function inp(t, d) {
    var pc = C.pc; if (!pc) { C.q.push([t, d]); return Promise.resolve(); }
    var o; try { o = JSON.parse(d); } catch (e) { return Promise.resolve(); }
    if (t === 'co') return pc.setRemoteDescription(o).then(function () { return pc.createAnswer(); }).then(function (a) { return pc.setLocalDescription(a); }).then(function () { S('cn', pc.localDescription.toJSON ? pc.localDescription.toJSON() : pc.localDescription); }).catch(function () { });
    if (t === 'cn') return pc.setRemoteDescription(o).catch(function () { });
    if (t === 'ci') { if (pc.remoteDescription) return pc.addIceCandidate(o).catch(function () { }); setTimeout(function () { if (C.pc) C.pc.addIceCandidate(o).catch(function () { }); }, 800); }
    return Promise.resolve();
  }
  function stopMedia() { try { if (C.pc) C.pc.close(); } catch (e) { } try { if (C.ms) C.ms.getTracks().forEach(function (t) { t.stop(); }); } catch (e) { } C.pc = null; C.ms = null; C.q = []; }

  /* ===================== الحالة (start / incoming / accept / decline / hang) ===================== */
  function reset(room, name, uid, cid, role) { C.room = room; C.peer = name; C.peerUid = uid; C.cid = cid; C.role = role; C.st = 'ring'; C.t0 = 0; C.muted = false; C.endText = ''; C.q = []; C.start = Date.now(); }
  DO.call = function (arg) {
    var p = arg.split('|'); if (C.st || !me()) return;
    reset(p[0], p.slice(2).join('|') || 'مكالمة', p[1], Date.now(), 'out'); C.done = {};
    show(); mic().then(function () { ev('cr'); }, function () { finish('اسمح بالمايكروفون حتى تشتغل المكالمة'); });
    loop();
  };
  function incoming(room, name, uid, cid) {
    if (C.st || C.done['cr' + cid]) return; C.done['cr' + cid] = 1;
    reset(room, name, uid, cid, 'in'); show(); loop();
    if (D.visibilityState !== 'visible' && W.Notification && Notification.permission === 'granted') try { new Notification('مكالمة صوتية واردة', { body: name, tag: 'call', icon: 'apple-touch-icon.png' }); } catch (e) { }
  }
  function accept() { if (C.st !== 'ring' || C.role !== 'in') return; C.st = 'conn'; C.t0 = Date.now(); ev('ca'); go('in'); draw(); }
  function decline() { if (!C.st) return; ev('cd'); finish('رفضت المكالمة'); }
  function hang() { if (!C.st || C.st === 'end') return; var d = C.t0 ? Math.floor((Date.now() - C.t0) / 1000) : 0; ev('ce', { dur: d }); finish(d > 0 ? 'انتهت المكالمة' : 'تم الإلغاء'); }
  function finish(why) { stopMedia(); ringStop(); C.endText = why; C.st = 'end'; draw(); setTimeout(clear, 1600); }
  function clear() { C.st = ''; C.room = ''; C.cid = 0; clearInterval(C.tick); C.tick = null; var o = D.getElementById('call'); if (o) o.remove(); }
  function onEvent(o) {
    var t = String(o.c || ''), d = o.d == null ? '' : String(o.d);
    if (t === 'ca') { if (C.role === 'out' && C.st === 'ring') { C.st = 'conn'; C.t0 = Date.now(); ringStop(); go('out'); draw(); } }
    else if (t === 'cd') { if (C.st && C.st !== 'end') finish('رفض المكالمة'); }
    else if (t === 'ce') { if (C.st && C.st !== 'end') finish('انتهت المكالمة'); }
    else if (t === 'co' || t === 'cn' || t === 'ci') inp(t, d);
  }
  /* الإشارات: نقرأ أحداث المكالمة كل نص ثانية */
  function loop() {
    var my = C.cid, a = me(), busy = false;
    clearInterval(C.poll);
    C.poll = setInterval(function () {
      if (C.cid !== my || !C.st || C.st === 'end') { clearInterval(C.poll); return; }
      if (C.st === 'ring' && Date.now() - C.start > 45000) { if (C.role === 'out') hang(); else finish('مكالمة فائتة'); return; }
      if (busy) return; busy = true;
      K.get('chat/g' + K.okKey(C.room), '?orderBy=%22%24key%22&limitToLast=40', 8000).then(function (o) {
        busy = false; if (!o || C.cid !== my) return;
        Object.keys(o).map(function (k) { return o[k]; }).filter(function (e) { return e && +e.cid === my && String(e.u) !== K.uid(a) && e.c != null; })
          .sort(function (x, y) { return +x.id - +y.id; }).forEach(function (e) { var k = String(e.id); if (!C.done[k]) { C.done[k] = 1; onEvent(e); } });
      }, function () { busy = false; });
    }, 500);
  }

  /* ===================== رنين بـ WebAudio ===================== */
  var AC = null;
  function actx() { try { AC = AC || new (W.AudioContext || W.webkitAudioContext)(); if (AC.state === 'suspended') AC.resume(); } catch (e) { } return AC; }
  D.addEventListener('touchend', function () { actx(); }, { once: true, passive: true });
  function tone(f1, f2, dur) { var c = actx(); if (!c) return; [f1, f2].forEach(function (f) { var o = c.createOscillator(), g = c.createGain(); o.frequency.value = f; g.gain.setValueAtTime(0, c.currentTime); g.gain.linearRampToValueAtTime(.08, c.currentTime + .05); g.gain.setValueAtTime(.08, c.currentTime + dur - .05); g.gain.linearRampToValueAtTime(0, c.currentTime + dur); o.connect(g); g.connect(c.destination); o.start(); o.stop(c.currentTime + dur); }); }
  function ringStart() { ringStop(); var f = function () { if (C.st !== 'ring') return ringStop(); if (C.role === 'in') { tone(880, 660, .4); setTimeout(function () { if (C.st === 'ring') tone(880, 660, .4); }, 500); } else tone(440, 480, 1.2); }; f(); C.ring = setInterval(f, C.role === 'in' ? 2000 : 3000); }
  function ringStop() { clearInterval(C.ring); C.ring = null; }

  /* ===================== شاشة المكالمة بملء الشاشة ===================== */
  function show() {
    var o = D.getElementById('call'); if (o) o.remove();
    o = D.createElement('div'); o.id = 'call'; D.body.appendChild(o);
    o.addEventListener('click', function (e) { var b = e.target.closest('[data-c]'); if (!b) return; e.stopPropagation(); var k = b.dataset.c; if (k === 'acc') { actx(); accept(); } else if (k === 'dec') decline(); else if (k === 'end') hang(); else if (k === 'mute') { C.muted = !C.muted; if (C.ms) C.ms.getAudioTracks().forEach(function (t) { t.enabled = !C.muted; }); draw(); } });
    draw(); ringStart();
    clearInterval(C.tick); C.tick = setInterval(function () { if (C.st === 'conn') { var e = D.getElementById('cst'); if (e) e.textContent = status(); } }, 500);
  }
  function status() { if (C.st === 'ring') return C.role === 'in' ? 'مكالمة صوتية واردة...' : 'يرن...'; if (C.st === 'conn') { var s = C.t0 ? Math.floor((Date.now() - C.t0) / 1000) : 0; return s === 0 ? 'جاري الاتصال...' : Math.floor(s / 60) + ':' + ('0' + s % 60).slice(-2); } return C.endText; }
  function btn(k, ic, label, bg, fg, small, rot) { var s = small ? 60 : 72; return '<div class="col" style="align-items:center;gap:8px"><button data-c="' + k + '" style="width:' + s + 'px;height:' + s + 'px;border-radius:50%;border:0;background:' + bg + ';color:' + (fg || '#fff') + ';display:grid;place-items:center">' + I(ic, 'width:' + (small ? 26 : 32) + 'px;height:' + (small ? 26 : 32) + 'px' + (rot ? ';transform:rotate(135deg)' : '')) + '</button><span style="font-size:13px;font-weight:700;color:rgba(255,255,255,.87)">' + label + '</span></div>'; }
  function draw() {
    var o = D.getElementById('call'); if (!o) return;
    var photo = K.photo ? K.photo({ createdAt: C.peerUid, role: '' }) : '', n = String(C.peer || '؟').trim();
    var h = '<audio id="cau" autoplay playsinline></audio><div class="ct">' + I('lock', 'width:14px;height:14px') + ' مكالمة صوتية · ثانوية الفارابي</div><div style="flex:.6"></div>';
    h += '<div class="cav' + (C.st === 'ring' ? ' rg' : '') + '"><div class="ci">' + (photo ? '<img src="' + esc(photo) + '" alt="">' : esc(n.slice(0, 1))) + '</div></div>';
    h += '<div class="cn">' + esc(n) + '</div><div class="cs' + (C.st === 'end' ? ' e' : '') + '" id="cst">' + esc(status()) + '</div><div style="flex:1"></div>';
    if (C.st === 'ring' && C.role === 'in') h += '<div class="cb">' + btn('dec', 'phone', 'رفض', '#E5484D', '', false, true) + btn('acc', 'phone', 'رد', '#22C55E') + '</div>';
    else if (C.st !== 'end') h += '<div class="cb gl2">' + btn('mute', 'mic', C.muted ? 'إلغاء الكتم' : 'كتم', C.muted ? '#fff' : 'rgba(255,255,255,.15)', C.muted ? '#0E1B26' : '#fff', true) + btn('end', 'phone', 'إنهاء', '#E5484D', '', false, true) + '</div>';
    var au = D.getElementById('cau'), src = au && au.srcObject;
    o.innerHTML = h; if (src) { au = D.getElementById('cau'); au.srcObject = src; au.play().catch(function () { }); }
  }

  /* ===================== استقبال المكالمات (بديل Sync): نراقب محادثاتي الخاصة ===================== */
  var MY = { rooms: [], at: 0, busy: false, seen: {} };
  function scanRooms() {
    var a = me(); if (!a || a.role === 'admin') return Promise.resolve();
    if (Date.now() - MY.at < 20000) return Promise.resolve(); MY.at = Date.now();
    var u = K.uid(a);
    return K.get('chat', '?shallow=true', 20000).then(function (o) { if (!o) return; MY.rooms = Object.keys(o).filter(function (k) { return k.indexOf('gd') === 0 && k.indexOf('gdsup_') !== 0 && k.slice(2).split('~').indexOf(u) > -1; }).map(function (k) { return k.slice(1); }).slice(0, 20); });
  }
  function watch() {
    var a = me(); if (!a || a.role === 'admin' || C.st || MY.busy || D.visibilityState !== 'visible' || !okRtc()) return;
    MY.busy = true;
    scanRooms().then(function () {
      return Promise.all(MY.rooms.map(function (room) {
        return K.get('chat/g' + K.okKey(room), '?orderBy=%22%24key%22&limitToLast=6', 8000).then(function (o) {
          if (!o) return; var l = Object.keys(o).map(function (k) { return o[k]; }).filter(function (e) { return e && e.c != null; });
          var ended = {}; l.forEach(function (e) { if (e.c === 'ca' || e.c === 'cd' || e.c === 'ce') ended[String(e.cid)] = 1; });
          l.forEach(function (e) { if (e.c === 'cr' && !ended[String(e.cid)] && String(e.u) !== K.uid(a) && Date.now() - (+e.ts || 0) <= 45000) incoming(room, String(e.n || 'مكالمة'), String(e.u), +e.cid); });
        });
      }));
    }).then(function () { MY.busy = false; }, function () { MY.busy = false; });
  }
  setInterval(watch, 4000); setTimeout(watch, 2500);
  K.call = { canCall: canCall, state: function () { return C; } };
})();
