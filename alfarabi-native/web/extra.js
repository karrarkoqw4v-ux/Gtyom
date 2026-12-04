/* تعليم الفارابي — بقية مميزات الأندرويد بالموقع: ملف المستخدم، المنشور المفرد، وسائط القنوات (أجزاء)، عارض الفيديو،
   معرفة حسابي (مسح باركود البطاقة)، الدخول بـ Face ID، الإشعارات أثناء فتح التطبيق، و«شنو الجديد» بعد كل تحديث */
(function () {
  'use strict';
  var K = window.AFW.K, V = K.V, DO = K.DO, U = K.U, S = K.S, I = K.I, esc = K.esc, D = document, W = window;
  function r() { K.render(); }

  /* ===================== ملف المستخدم (UserProfilePage) ===================== */
  var LVF = { 5: ['ممتاز', '#16A36A'], 4: ['جيد جداً', '#2E8BC0'], 3: ['جيد', '#6C63D9'], 2: ['متوسط', '#D9822B'], 1: ['ضعيف', '#C0392B'] };
  var UP = { uid: null, o: null };
  K.dmOther = function (room, a) { if (room.charAt(0) !== 'd' || room.indexOf('dsup_') === 0) return ''; var u = K.uid(a), o = room.slice(1).split('~').filter(function (x) { return x !== u; })[0] || ''; return o === 'admin' ? '' : o; };
  function dmKey(a, other) { return 'd' + [K.uid(a), String(other)].sort().join('~'); }
  V.user = function (a, b, arg) {
    var p = String(arg).split('¦'), uid = p[0], name0 = p.slice(1).join('¦');
    if (UP.uid !== uid) { UP.uid = uid; UP.o = null; K.get('accounts/a' + K.okKey(uid)).then(function (o) { if (UP.uid === uid) { UP.o = o && typeof o === 'object' ? o : {}; r(); } }); }
    var o = UP.o || {}, name = S(o, 'name') || name0, role = S(o, 'role'), sch = K.Store.school;
    var grade = S(o, 'grade') || ((sch && sch.students.filter(function (s) { return K.same(s.name, name); })[0]) || {}).grade || '';
    var evs = K.Store.recs.filter(function (x) { return x.k === 'ev' && K.same(name, S(x, 'n')); }), lvs = evs.map(function (x) { return +x.lv; }).filter(function (v) { return v >= 1 && v <= 5; });
    var lv = lvs.length ? Math.round(lvs.reduce(function (s, v) { return s + v; }, 0) / lvs.length) : 0;
    var ph = K.photo ? K.photo({ createdAt: uid, role: role }) : '', ver = role === 'admin' || (role === 'teacher' && sch && sch.teachers.some(function (t) { return t.ver && K.same(t.name, name); }));
    var roleTx = { student: 'طالب', teacher: 'مدرّس' + (S(o, 'subject') ? ' · ' + S(o, 'subject') : ''), parent: 'ولي أمر', admin: 'إدارة المدرسة' }[role] || (UP.o ? 'طالب' : '');
    var h = '<div><button class="circ gbtn tap" data-back style="width:44px;height:44px">' + I('back') + '</button></div>';
    h += '<div class="col" style="align-items:center;gap:4px"><div class="circ" style="width:112px;height:112px;overflow:hidden;font-size:46px;font-weight:800;color:#fff;background:linear-gradient(135deg,#2E86DE,#16A085);box-shadow:0 14px 30px rgba(0,0,0,.18)">' + (ph ? '<img src="' + esc(ph) + '" alt="" style="width:100%;height:100%;object-fit:cover">' : esc(name.trim().slice(0, 1))) + '</div>';
    h += '<div class="row" style="gap:8px;margin-top:10px;justify-content:center"><div class="b8 ctr" style="font-size:24px">' + esc(name) + '</div>' + (ver ? K.VB : '') + '</div><div class="t15 c2 b6">' + esc([roleTx, grade && role !== 'teacher' ? K.gradeName(grade) : ''].filter(Boolean).join(' · ')) + '</div></div>';
    if (role === 'student' || (!role && grade)) { var l = LVF[lv]; h += '<div class="gl"><div class="t13 b8 ca">المستوى بالمدرسة</div>' + (l ? '<div class="row" style="gap:10px;margin-top:6px"><span style="padding:6px 16px;border-radius:999px;font-size:18px;font-weight:800;color:' + l[1] + ';background:color-mix(in srgb,' + l[1] + ' 15%,transparent)">' + l[0] + '</span><span class="t13 c2 b6">حسب ' + evs.length + ' تقييم من المدرّسين</span></div>' : '<div class="t15 b6 c3">لم يتم تقييم الطالب بعد</div>') + '</div>'; }
    var acts = [], dk = dmKey(a, uid);
    if (uid !== K.uid(a)) acts.push(['chat', 'مراسلة', 1, 'go|room:' + dk + '¦' + name]);
    if (uid !== K.uid(a) && K.call && K.call.canCall(dk, a)) acts.push(['phone', 'اتصال', 0, 'call|' + dk + '|' + uid + '|' + name]);
    acts.push(['share', 'مشاركة الحساب', 0, 'ushare']);
    h += '<div class="pacts">' + acts.map(function (x) { return '<div class="tap ' + (x[2] ? 'on' : '') + '" data-do="' + esc(x[3]) + '">' + I(x[0]) + '<span>' + x[1] + '</span></div>'; }).join('') + '</div>' + K.umsg();
    U.up = { uid: uid, name: name, grade: grade, role: role };
    return h;
  };
  DO.ushare = function () {
    var a = K.Store.acc, x = U.up; if (!x) return;
    var rooms = (a.role === 'parent' ? ['p'] : a.role === 'admin' ? K.stageGrades(a).concat(['p']) : a.role === 'teacher' ? K.stageGrades(a) : [a.grade || '2']).filter(function (g) { return g !== 'p' || a.role !== 'student'; });
    K.openSheet(function () {
      return '<div class="b8" style="font-size:21px">مشاركة حساب ' + esc(x.name) + '</div>' + K.listCard(rooms.map(function (g, i) { return { t: K.chat ? K.chat.roomName(g) : K.gradeName(g), ic: 'users', ti: i, s: 'إرسال للكروب', do: 'ushareto|' + g }; }).concat([{ t: 'خارج التطبيق', ic: 'share', ti: 7, s: 'واتساب، تيليجرام...', do: 'ushareto|_' }]));
    });
  };
  DO.ushareto = function (g) {
    var a = K.Store.acc, x = U.up; K.closeSheet();
    if (g === '_') { var t = x.name + ' — ' + [x.role === 'teacher' ? 'مدرّس' : 'طالب', K.gradeName(x.grade)].filter(Boolean).join(' · ') + ' · ثانوية الفارابي'; if (navigator.share) navigator.share({ text: t }).catch(function () { }); else if (navigator.clipboard) navigator.clipboard.writeText(t).then(function () { K.toast('تم النسخ ✓'); }); r(); return; }
    var ts = Date.now(), j = { id: ts, u: K.uid(a), n: a.name, r: a.role, ts: ts, t: '👤 ' + x.name, pf: { u: x.uid, n: x.name, g: x.grade, r: x.role } };
    K.busy(K.put('chat/g' + K.okKey(g) + '/m' + ts, j), function (ok) { U.msg = ok ? 'تم إرسال الحساب للكروب' : 'ما انرسل، حاول مرة ثانية'; });
  };

  /* ===================== منشور المدرسة المفرد (PostPage) ===================== */
  V.post = function (a, b, id) {
    var rec = K.Store.recs.filter(function (x) { return String(x.id) === String(id) && x.k === 'p'; })[0];
    if (!rec && !U.pl) { U.pl = 1; K.refreshRecs().then(function () { r(); }); }
    return K.head('منشور المدرسة', '', b) + (rec ? K.schoolPost(rec, a) : K.empty('جاري تحميل المنشور...'));
  };

  /* ===================== وسائط القنوات والمنشورات بأجزاء (MediaDl) + عارض الفيديو ===================== */
  var MC = {}, MB = {};
  function mdGet(md, prog) {
    var id = S(md, 'id'); if (MC[id]) return Promise.resolve(MC[id]);
    if (MB[id]) return MB[id];
    var n = Math.max(1, parseInt(md.c, 10) || 1), parts = [], i = 0;
    function one(t) { return K.get('handout_files/' + id + '/c' + i, '', 60000).then(function (s) { if (typeof s === 'string' && s.length > 2) return s; if (t < 3) return one(t + 1); throw 0; }); }
    function next() {
      if (i >= n) { var type = S(md, 't') || (S(md, 'k') === 'vid' ? 'video/mp4' : S(md, 'k') === 'img' ? 'image/jpeg' : 'application/octet-stream'); var u = URL.createObjectURL(new Blob(parts, { type: type })); MC[id] = u; delete MB[id]; return u; }
      return one(0).then(function (s) { var b = atob(s.indexOf(',') > -1 && s.slice(0, 5) === 'data:' ? s.slice(s.indexOf(',') + 1) : s), a = new Uint8Array(b.length); for (var k = 0; k < b.length; k++) a[k] = b.charCodeAt(k); parts.push(a); i++; if (prog) prog(i / n); return next(); });
    }
    return (MB[id] = next().catch(function () { delete MB[id]; return null; }));
  }
  function viewer(kind, src) {
    var v = D.createElement('div'); v.id = 'vw'; v.className = 'vwx';
    v.innerHTML = (kind === 'vid' ? '<video src="' + esc(src) + '" controls autoplay playsinline></video>' : '<img src="' + esc(src) + '" alt="">') + '<button class="vwc" aria-label="إغلاق">' + I('x') + '</button>';
    v.querySelector('.vwc').onclick = function () { var vd = v.querySelector('video'); if (vd) vd.pause(); v.remove(); };
    D.body.appendChild(v);
  }
  K.viewer = viewer;
  DO.mdopen = function (id) {
    var md = (K.MDS || {})[id]; if (!md) return; var k = S(md, 'k'), pe = D.getElementById('mdp' + id);
    if (pe) { pe.hidden = false; pe.textContent = 'جاري التحميل 0%'; }
    mdGet(md, function (f) { var e = D.getElementById('mdp' + id); if (e) { e.hidden = false; e.textContent = 'جاري التحميل ' + Math.round(f * 100) + '%'; } }).then(function (u) {
      var e = D.getElementById('mdp' + id); if (e) { e.textContent = u ? (k === 'img' || k === 'vid' ? '' : 'اضغط للفتح') : 'تعذّر التحميل، تأكد من الإنترنت'; if (u && (k === 'img' || k === 'vid')) e.hidden = true; }
      if (!u) return;
      if (k === 'img' || k === 'vid') viewer(k, u);
      else { var aa = D.createElement('a'); aa.href = u; aa.download = S(md, 'n') || 'file'; aa.target = '_blank'; D.body.appendChild(aa); aa.click(); aa.remove(); }
    });
  };
  /* فيديو داخل المنشور: ضغطة تفتحه بملء الشاشة */
  D.addEventListener('click', function (e) { var vd = e.target.closest && e.target.closest('.post video,.md video'); if (vd && !D.getElementById('vw') && e.detail === 2) viewer('vid', vd.currentSrc || vd.src); }, true);

  /* ===================== معرفة حسابي: مسح باركود البطاقة (ScanCard) ===================== */
  var SC = { st: 0, msg: 'اضغط «تشغيل الكاميرا» للبدء', live: false, found: null, show: false, stream: null, busy: false, det: null, zx: null };
  function byCode(raw) {
    var t = String(raw || '').trim().toUpperCase().replace(/[٠-٩]/g, function (d) { return String(d.charCodeAt(0) - 1632); });
    if (!t) return Promise.resolve(null);
    function find(s) { var l = (s && s.students) || []; return l.filter(function (x) { return x.accountId.toUpperCase() === t || String(x.password).toUpperCase() === t; })[0] || l.filter(function (x) { var i = x.accountId.toUpperCase(); return i && new RegExp('(^|[^A-Z0-9])' + i.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '($|[^A-Z0-9])').test(t); })[0] || null; }
    var f = find(K.Store.school); return f ? Promise.resolve(f) : K.refreshSchool().then(function () { return find(K.Store.school); });
  }
  function zxing() {
    if (W.BarcodeDetector) { try { SC.det = SC.det || new BarcodeDetector(); return Promise.resolve('native'); } catch (e) { } }
    if (W.ZXing) return Promise.resolve('zx');
    return new Promise(function (ok, no) { var s = D.createElement('script'); s.src = 'https://cdn.jsdelivr.net/npm/@zxing/library@0.21.3/umd/index.min.js'; s.onload = function () { ok('zx'); }; s.onerror = no; D.head.appendChild(s); });
  }
  function onCode(raw) {
    if (SC.busy || SC.st === 1) return; SC.busy = true;
    byCode(raw).then(function (st) {
      if (!st) { SC.st = 2; SC.msg = 'هذا الباركود غير موجود في قائمة الطلاب، لا يمكن الدخول'; if (navigator.vibrate) navigator.vibrate([120, 60, 120]); K.render(); setTimeout(function () { if (SC.st === 2) { SC.st = 0; SC.msg = SC.live ? 'وجّه الكاميرا نحو الباركود' : 'اضغط «تشغيل الكاميرا» للبدء'; K.render(); } SC.busy = false; }, 2200); return; }
      SC.st = 1; SC.msg = 'تم التحقق بنجاح ✓'; camStop(); K.render(); setTimeout(function () { SC.busy = false; SC.found = st; K.Login.msg = ''; K.render(); }, 650);
    });
  }
  function camStop() { SC.live = false; if (SC.stream) SC.stream.getTracks().forEach(function (t) { t.stop(); }); SC.stream = null; if (SC.zx) { try { SC.zx.reset(); } catch (e) { } SC.zx = null; } }
  DO.scanstart = function () {
    SC.st = 0; SC.msg = 'جاري تشغيل الكاميرا...'; K.render();
    zxing().then(function (mode) {
      var vd = D.getElementById('scv'); if (!vd) return;
      if (mode === 'native') {
        navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } }).then(function (s) {
          SC.stream = s; vd.srcObject = s; vd.play(); SC.live = true; SC.msg = 'وجّه الكاميرا نحو الباركود'; K.render();
          (function loop() { if (!SC.live) return; var v2 = D.getElementById('scv'); if (v2 && v2.readyState >= 2) SC.det.detect(v2).then(function (l) { if (l && l[0]) onCode(l[0].rawValue); }).catch(function () { }); setTimeout(loop, 300); })();
        }, function () { SC.msg = 'اسمح بالكاميرا من إعدادات Safari حتى تمسح الباركود'; SC.st = 2; K.render(); });
      } else {
        SC.zx = new ZXing.BrowserMultiFormatReader(); SC.live = true; SC.msg = 'وجّه الكاميرا نحو الباركود'; K.render();
        SC.zx.decodeFromConstraints({ video: { facingMode: 'environment' } }, 'scv', function (res) { if (res) onCode(res.getText()); }).catch(function () { SC.live = false; SC.msg = 'اسمح بالكاميرا من إعدادات Safari حتى تمسح الباركود'; SC.st = 2; K.render(); });
      }
    }, function () { SC.msg = 'تعذّر تشغيل الماسح، تأكد من الإنترنت'; SC.st = 2; K.render(); });
  };
  DO.scanimg = function () {
    var i = D.createElement('input'); i.type = 'file'; i.accept = 'image/*';
    i.onchange = function () {
      var f = i.files && i.files[0]; if (!f) return; var u = URL.createObjectURL(f); SC.msg = 'جاري قراءة الصورة...'; K.render();
      zxing().then(function (mode) {
        if (mode === 'native') { var im = new Image(); im.onload = function () { SC.det.detect(im).then(function (l) { if (l && l[0]) onCode(l[0].rawValue); else { SC.st = 2; SC.msg = 'ما لكينا باركود بالصورة'; K.render(); } }); }; im.src = u; }
        else new ZXing.BrowserMultiFormatReader().decodeFromImageUrl(u).then(function (res) { onCode(res.getText()); }, function () { SC.st = 2; SC.msg = 'ما لكينا باركود بالصورة'; K.render(); });
      }, function () { SC.st = 2; SC.msg = 'تعذّر تشغيل الماسح، تأكد من الإنترنت'; K.render(); });
    };
    i.click();
  };
  DO.scanoff = function () { camStop(); SC.show = false; SC.st = 0; SC.msg = 'اضغط «تشغيل الكاميرا» للبدء'; K.render(); };
  DO.scanon = function () { SC.show = true; K.Login.msg = ''; K.render(); };
  DO.myshow = function () { SC.pw = !SC.pw; K.render(); };
  DO.myenter = function () {
    var st = SC.found, L = K.Login; if (!st) return;
    if (st.status === 'disabled' || st.status === 'inactive') { L.msg = 'نعتذر منك، تم إيقاف حسابك من إدارة المدرسة. يرجى التواصل مع الإدارة.'; K.render(); return; }
    L.busy = true; K.render();
    K.enter({ role: 'student', name: st.name, accountId: st.accountId, password: st.password, grade: st.grade }).then(function (res) { L.busy = false; if (res.acc) signIn(res.acc); else { L.msg = res.err; K.render(); } });
  };
  function signIn(acc) { var L = K.Login; SC.found = null; SC.show = false; K.Store.acc = acc; K.ls('afw_acc', JSON.stringify(acc)); L.f = {}; L.step = 'stage'; L.msg = ''; K.Nav.tab = 0; K.Nav.stack = []; K.render(true); K.refreshRecs().then(function () { K.render(); }); }
  K.myaccView = function () {
    var L = K.Login, h;
    if (SC.show && !SC.found) {
      h = K.head('مسح باركود البطاقة', 'وجّه الكاميرا نحو باركود بطاقة الطالب', 1).replace('data-back', 'data-do="scanoff"');
      h += '<div class="scs' + (SC.st === 1 ? ' ok' : SC.st === 2 ? ' bad' : '') + '"><video id="scv" playsinline muted></video>' + (SC.live ? '<i class="scl"></i>' : '<div class="scb">' + new Array(28).join('<b></b>') + '</div>') + '<span class="sk a"></span><span class="sk b"></span><span class="sk c"></span><span class="sk d"></span></div>';
      h += '<div class="msg' + (SC.st === 1 ? ' ok' : '') + '" style="' + (SC.st === 0 ? 'background:var(--gl2);color:var(--tx2)' : '') + '">' + esc(SC.msg) + '</div>';
      h += SC.live ? '<button class="prim" data-do="scanoff">إيقاف</button>' : '<button class="prim" data-do="scanstart">تشغيل الكاميرا</button><span class="chip gbtn ctr" style="padding:14px" data-do="scanimg">اختيار صورة الباركود من الجهاز</span>';
      return h;
    }
    h = K.head('معرفة حسابي', 'اختر طريقة التحقق من هويتك', 1);
    var st = SC.found;
    if (!st) {
      h += K.listCard([{ t: 'مسح باركود البطاقة', ic: 'scan', ti: 2, s: 'بالكاميرا أو من صورة بالجهاز', do: 'scanon' }, { t: 'الدخول بـ Face ID', ic: 'fp', ti: 3, s: bioAcc() ? bioAcc().name : 'فعّله أولاً من داخل حسابك: الإعدادات ← قفل التطبيق بـ Face ID', do: 'biologin' }]);
      h += '<div class="gl t14 b6 c2">لحماية حسابات الطلاب، ما تنعرض معلومات أي حساب بكتابة الاسم فقط.</div>' + (L.msg ? '<div class="msg">' + esc(L.msg) + '</div>' : '');
    } else {
      var row = function (k, v, x) { return '<div class="row" style="padding:4px 0"><div class="t14 b6 c2" style="width:110px">' + k + '</div><div class="f1 t15 b8">' + v + '</div>' + (x || '') + '</div>'; };
      h += '<div class="gl"><div class="t18 b8" style="color:#3E8A5A;margin-bottom:8px">تم التحقق ✓</div>' + row('الاسم الثلاثي', esc(st.name)) + row('الصف', esc(K.gradeName(st.grade))) + row('معرّف الحساب', esc(st.accountId)) + row('كلمة السر', SC.pw ? esc(st.password) : '••••••', '<span class="t14 b7 ca tap" style="padding:8px" data-do="myshow">' + (SC.pw ? 'إخفاء' : 'إظهار') + '</span>') + '</div>';
      h += (L.msg ? '<div class="msg">' + esc(L.msg) + '</div>' : '') + '<button class="prim" data-do="myenter"' + (L.busy ? ' disabled' : '') + '>' + (L.busy ? 'جاري التحقق...' : 'دخول لحسابي') + '</button>';
    }
    return h;
  };

  /* ===================== الدخول بـ Face ID (Bio.login) ===================== */
  function bioAcc() { try { var j = K.ls('afw_bio_acc'); return j && K.ls('afw_bio') ? JSON.parse(j) : null; } catch (e) { return null; } }
  K.bioAcc = bioAcc;
  /* تفعيل القفل يحفظ الحساب حتى ينفتح بالوجه من شاشة الدخول */
  var _bio = DO.bio;
  if (_bio) DO.bio = function () { var a = K.Store.acc, was = !!K.ls('afw_bio'); _bio(); if (was) K.ls('afw_bio_acc', null); else { var t = setInterval(function () { if (K.ls('afw_bio')) { clearInterval(t); K.ls('afw_bio_acc', JSON.stringify(a)); } }, 400); setTimeout(function () { clearInterval(t); }, 70000); } };
  DO.biologin = function () {
    var acc = bioAcc(), L = K.Login;
    if (!acc) { L.msg = 'فعّل Face ID أولاً من داخل حسابك: الإعدادات ← قفل التطبيق بـ Face ID'; K.render(); return; }
    var raw = atob(K.ls('afw_bio')), id = new Uint8Array(raw.length); for (var i = 0; i < raw.length; i++) id[i] = raw.charCodeAt(i);
    var ch = new Uint8Array(32); crypto.getRandomValues(ch);
    navigator.credentials.get({ publicKey: { challenge: ch, allowCredentials: [{ type: 'public-key', id: id }], userVerification: 'required', timeout: 60000 } })
      .then(function () { signIn(acc); }, function () { L.msg = 'ما انفتح بـ Face ID، حاول مرة ثانية'; K.render(); });
  };

  /* ===================== الإشعارات أثناء فتح التطبيق (بديل Sync + Notifier) ===================== */
  var NT = { rooms: [], at: 0, busy: false, last: {} };
  try { NT.last = JSON.parse(K.ls('afw_nt') || '{}') || {}; } catch (e) { }
  function saveNt() { try { K.ls('afw_nt', JSON.stringify(NT.last)); } catch (e) { } }
  function notify(title, body, go) {
    var shown = false;
    if (W.Notification && Notification.permission === 'granted' && D.visibilityState !== 'visible') {
      try { if (navigator.serviceWorker && navigator.serviceWorker.controller) navigator.serviceWorker.ready.then(function (g) { g.showNotification(title, { body: body, icon: 'icon-192.png', badge: 'icon-192.png', tag: go, data: { go: go } }); }); else new Notification(title, { body: body, icon: 'icon-192.png', tag: go }); shown = true; } catch (e) { }
    }
    if (!shown && D.visibilityState === 'visible') banner(title, body, go);
  }
  function banner(title, body, go) {
    var o = D.getElementById('ntb'); if (o) o.remove();
    o = D.createElement('div'); o.id = 'ntb'; o.className = 'gl tap';
    o.innerHTML = '<div class="row" style="gap:10px"><img src="icon-192.png" alt="" style="width:38px;height:38px;border-radius:10px"><div class="f1"><div class="t14 b8 one">' + esc(title) + '</div><div class="t13 c2 b6 one">' + esc(body) + '</div></div></div>';
    o.onclick = function () { o.remove(); if (go) { K.Nav.stack = [go]; K.clr(); K.render(true); } };
    D.body.appendChild(o); setTimeout(function () { if (o.parentNode) o.remove(); }, 5000);
  }
  if (navigator.serviceWorker) navigator.serviceWorker.addEventListener('message', function (e) { var g = e.data && e.data.go; if (g && K.Store.acc) { K.Nav.stack = [g]; K.clr(); K.render(true); } });
  function myGroups(a) { return a.role === 'parent' ? ['p'] : a.role === 'admin' ? K.stageGrades(a).concat(['p']) : a.role === 'teacher' ? K.stageGrades(a) : a.grade ? [a.grade] : []; }
  function scan() {
    var a = K.Store.acc; if (!a) return Promise.resolve();
    if (Date.now() - NT.at < 60000) return Promise.resolve(); NT.at = Date.now();
    var u = K.uid(a);
    return K.get('chat', '?shallow=true', 20000).then(function (o) {
      var dms = Object.keys(o || {}).filter(function (k) { return k.indexOf('gd') === 0 && (a.role === 'admin' ? k.indexOf('admin') > -1 || k.indexOf('gdsup_') === 0 : k.slice(2).split('~').indexOf(u) > -1 || k === 'gdsup_' + u); }).map(function (k) { return k.slice(1); }).slice(0, 25);
      NT.rooms = myGroups(a).concat(dms);
    });
  }
  function poll() {
    var a = K.Store.acc; if (!a || NT.busy) return; NT.busy = true;
    var open = K.chatRoomNow ? K.chatRoomNow() : null, top = K.Nav.stack[K.Nav.stack.length - 1] || '';
    scan().then(function () {
      return Promise.all(NT.rooms.map(function (room) {
        return K.get('chat/g' + K.okKey(room), '?orderBy=%22%24key%22&limitToLast=3', 10000).then(function (o) {
          if (!o) return; var l = Object.keys(o).map(function (k) { return o[k]; }).filter(function (m) { return m && +m.ts > 0 && m.c == null && !m.dl && !m.del; }).sort(function (x, y) { return x.ts - y.ts; });
          if (!l.length) return; var mx = +l[l.length - 1].ts, prev = NT.last[room];
          NT.last[room] = mx; if (prev == null) return;
          l.filter(function (m) { return +m.ts > prev && String(m.u) !== K.uid(a) && Date.now() - m.ts < 1800000; }).forEach(function (m) {
            if (D.visibilityState === 'visible' && top.indexOf('room:' + room) === 0) return;
            var grp = room.charAt(0) !== 'd', title = grp ? (K.chat ? K.chat.roomName(room) : 'كروب') : (room.indexOf('dsup_') === 0 ? 'الدعم' : S(m, 'n') || 'رسالة خاصة');
            var body = (grp ? S(m, 'n') + ': ' : '') + (S(m, 't') ? S(m, 't').slice(0, 120) : m.img ? '📷 صورة' : m.aud != null ? '🎤 رسالة صوتية' : m.o ? '📊 ' + S(m, 'q') : 'رسالة جديدة');
            notify(title, body, 'room:' + room + '¦' + title);
          });
        });
      })).then(function () {
        /* إعلانات المدرسة الجديدة */
        var anns = (K.annsFor ? K.annsFor(a) : []) || [], mx = 0; anns.forEach(function (x) { mx = Math.max(mx, +x.createdAt || +x.ts || 0); });
        var pa = NT.last._ann; NT.last._ann = Math.max(mx, pa || 0);
        if (pa != null && mx > pa) { var n = anns.filter(function (x) { return (+x.createdAt || +x.ts || 0) === mx; })[0]; if (n) notify('📣 إعلان جديد', S(n, 'title') || S(n, 'desc'), 'anns'); }
        saveNt();
      });
    }).then(function () { NT.busy = false; }, function () { NT.busy = false; });
  }
  setInterval(poll, 15000); setTimeout(poll, 3000);
  D.addEventListener('visibilitychange', function () { if (D.visibilityState === 'visible') setTimeout(poll, 500); });

  /* ===================== شنو الجديد (WhatsNew): يطلع مرة وحدة بعد كل تحديث ===================== */
  var NEWS = ['📲 صفحة تثبيت جديدة للآيفون خطوة بخطوة', '📞 مكالمات صوتية بالمحادثات الخاصة', '🎤 رسائل صوتية بالمحادثات', '🖼️ الصورة تنرسل ويا وصف', '🎨 تخصيص المحادثة: الألوان والخط والخلفية (حتى الخاص)', '👤 صورة الحساب والملف الشخصي', '🔒 قفل التطبيق والدخول بـ Face ID', '🪪 معرفة حسابي بمسح باركود البطاقة', '🎬 فتح الفيديو والملفات بالقنوات والمنشورات', '🔔 إشعارات الرسائل والإعلانات'];
  function whatsNew() {
    var v = K.WEBV; if (!/^\d+$/.test(v) || !K.Store.acc) return;
    var seen = K.ls('afw_seen_ver'); if (seen === v) return;
    if (!seen) { K.ls('afw_seen_ver', v); return; }
    K.openSheet(function () { return '<div class="b8" style="font-size:21px">تم التحديث ✓ نسخة 6.' + v + '</div><div class="col" style="gap:8px">' + NEWS.map(function (t) { return '<div class="t15 b6">' + esc(t) + '</div>'; }).join('') + '</div><button class="prim" data-do="wnok">تمام</button>'; });
  }
  DO.wnok = function () { K.ls('afw_seen_ver', K.WEBV); K.closeSheet(); r(); };
  setTimeout(whatsNew, 1500);
})();
