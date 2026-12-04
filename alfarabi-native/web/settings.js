/* تعليم الفارابي — الإعدادات بالموقع (نفس SettingsPage + Settings2.kt): الملف الشخصي وصورته، الخصوصية، الأجهزة، الصلاحيات، تخصيص المحادثة، الصفوف الإضافية، قفل Face ID، التحديثات، المترجم */
(function () {
  'use strict';
  var K = window.AFW.K, V = K.V, DO = K.DO, U = K.U, S = K.S, I = K.I, esc = K.esc, D = document, W = window;
  function r() { K.render(); }
  function hex(n) { return '#' + n.toString(16).slice(2).toUpperCase(); }
  function ukey(a) { return 'accounts/a' + K.okKey(K.uid(a)); }

  /* ===================== صورة الحساب (accounts/a<uid>/photo) ===================== */
  var Photos = { m: {}, busy: {} };
  function photo(a) {
    var u = K.uid(a); if (a.role === 'admin') return '';
    if (Photos.m[u] == null) { Photos.m[u] = K.ls('afw_ph_' + u) || ''; if (!Photos.busy[u]) { Photos.busy[u] = 1; K.get(ukey(a) + '/photo').then(function (p) { p = typeof p === 'string' ? p : ''; if (p !== Photos.m[u]) { Photos.m[u] = p; try { K.ls('afw_ph_' + u, p || null); } catch (e) { } r(); } }); } }
    return Photos.m[u];
  }
  function bigAv(a, size) { var p = photo(a); return '<div class="circ accb b8" style="width:' + size + 'px;height:' + size + 'px;font-size:' + Math.round(size * .4) + 'px;overflow:hidden;box-shadow:0 14px 30px rgba(196,87,58,.3)">' + (p ? '<img src="' + esc(p) + '" alt="" style="width:100%;height:100%;object-fit:cover">' : esc(K.first(a).slice(0, 1))) + '</div>'; }
  DO.photo = function () {
    var a = K.Store.acc; if (!a || a.role === 'admin' || U.pbusy) return;
    K.pickImg(320, .78).then(function (l) {
      var d = l && l[0]; if (!d) return; U.pbusy = 1; U.pmsg = ''; r();
      K.put(ukey(a) + '/photo', d).then(function (ok) { U.pbusy = 0; if (ok) { Photos.m[K.uid(a)] = d; try { K.ls('afw_ph_' + K.uid(a), d); } catch (e) { } } else U.pmsg = 'ما تغيّرت الصورة، تأكد من الإنترنت'; r(); });
    });
  };
  K.photo = photo;

  /* ===================== حسابي (AccountPage + ProfilePhoto) ===================== */
  V.account = function (a, b) {
    var rows = [], ph = S(a, 'phone') || S(a, 'mobile');
    if (a.grade) rows.push({ t: 'الصف', ic: 'school', ti: 1, s: K.gradeName(a.grade), tr: ' ' });
    if (a.role === 'teacher' && a.subject) rows.push({ t: 'المادة', ic: 'book', ti: 2, s: a.subject, tr: ' ' });
    if (a.role === 'parent') { rows.push({ t: 'الابن', ic: 'users', ti: 3, s: a.child, tr: ' ' }); if (ph) rows.push({ t: 'الهاتف', ic: 'phone', ti: 4, s: ph, tr: ' ' }); }
    if (a.accountId) rows.push({ t: 'المعرّف', ic: 'id', ti: 5, s: a.accountId, tr: ' ' });
    var h = K.head('حسابي', '', b) + '<div class="col" style="align-items:center"><div' + (a.role !== 'admin' ? ' class="tap" data-do="photo"' : '') + '>' + bigAv(a, 96) + '</div>';
    if (a.role !== 'admin') h += '<div class="c2 b6" style="font-size:12.5px;margin-top:6px">' + (U.pbusy ? 'جاري رفع الصورة…' : 'اضغط على الصورة لتغييرها') + '</div>';
    if (U.pmsg) h += '<div class="msg">' + esc(U.pmsg) + '</div>';
    h += '<div style="height:10px"></div><div class="b8 ctr" style="font-size:22px">' + esc(a.name) + '</div><div class="t14 c2 b6">' + K.roleName(a.role) + '</div></div>';
    return h + (rows.length ? K.listCard(rows) : '');
  };

  /* ===================== الإعدادات (SettingsPage) ===================== */
  function xgNames(a) { return String(a.xg || '').split(',').map(function (x) { return x.trim(); }).filter(function (x) { return x && x !== a.grade; }).map(K.gradeName).join(' + '); }
  V.settings = function (a, b) {
    var dk = D.documentElement.classList.contains('dk'), h = K.head('الإعدادات', '', b);
    h += K.listCard([
      { t: 'الملف الشخصي', ic: 'user', ti: 1, s: a.name, go: 'account' },
      { t: 'الإعدادات والخصوصية', ic: 'lock', ti: 2, go: 'priv' },
      { t: 'الأجهزة المسجلة', ic: 'phone', ti: 4, go: 'devices' },
      { t: 'صلاحيات التطبيق', ic: 'shield', ti: 0, s: 'الإشعارات والكاميرا والمايك', go: 'appperm' },
      { t: 'الوضع الداكن', ic: 'moon', ti: 3, s: dk ? 'مفعّل' : 'متوقف', act: 'dark', tr: '<div class="toggle' + (dk ? ' on' : '') + '"></div>' }
    ]);
    var l = [{ t: 'إعدادات المحادثة', ic: 'chat', ti: 5, s: 'الألوان، الخط، الخلفية', go: 'cset' }];
    if (a.role === 'teacher') l.push({ t: 'الصفوف الإضافية', ic: 'school', ti: 6, s: xgNames(a), go: 'xgr' });
    h += K.listCard(l);
    if (a.role !== 'admin') h += bioRow(a);
    h += updCard();
    h += K.listCard([{ t: 'عن التطبيق', ic: 'info', ti: 5, s: 'ثانوية الفارابي · نسخة الآيفون ' + verTxt(), tr: ' ' }]);
    h += '<div class="gl lc"><div class="li tap" data-do="set|lo=1">' + K.bd('out', 6) + '<div class="f1"><div class="t16 b7">تسجيل الخروج</div></div>' + I('chev', 'color:var(--tx3);width:18px') + '</div></div>';
    if (U.lo) h += '<div class="gl"><div class="t17 b8">متأكد تريد تسجيل الخروج؟</div><div style="height:12px"></div><div class="row" style="gap:10px"><button class="prim f1" data-do="logout">خروج</button><span class="chip gbtn f1 ctr" style="padding:14px" data-do="set|lo=">إلغاء</span></div></div>';
    return h;
  };
  function verTxt() { return /^\d+$/.test(K.WEBV) ? '6.' + K.WEBV : '6.0'; }
  DO.logout = function () {
    var a = K.Store.acc; K.Store.acc = null; K.ls('afw_acc', null); K.ls('afw_bio', null); K.Nav.stack = []; K.Nav.tab = 0; K.Login.step = 'stage'; K.clr(); K.render(true);
    if (a) void 0;
  };

  /* --- بطاقة التحديث (UpdateCard): فحص يدوي لنسخة الموقع --- */
  var UPD = { st: '', at: 0 };
  function updCard() {
    var s = UPD.st, sub = s === 'chk' ? 'جاري الفحص...' : s === 'new' ? 'اكو تحديث جديد! اضغط على البطاقة اللي ظهرت تحت' : s === 'ok' ? 'عندك آخر نسخة ✓' : s === 'err' ? 'تعذّر الفحص، تأكد من الإنترنت' : 'النسخة الحالية ' + verTxt() + ' · التحديثات توصل تلقائياً';
    return '<div class="gl lc"><div class="li tap" data-do="updchk">' + K.bd('upd', 1) + '<div class="f1"><div class="t16 b7">تحديثات التطبيق</div><div class="t13 c2">' + esc(sub) + '</div></div>' + (s === 'chk' ? '<span class="spin" style="border-color:var(--acc);border-top-color:transparent"></span>' : '<span class="chip gbtn t13 b8">فحص</span>') + '</div></div>';
  }
  DO.updchk = function () {
    if (UPD.st === 'chk') return; UPD.st = 'chk'; r();
    K.checkUpd(true).then(function (x) { UPD.st = x == null ? (/^\d+$/.test(K.WEBV) ? 'err' : 'ok') : x ? 'new' : 'ok'; r(); });
  };

  /* ===================== قفل Face ID / بصمة (بديل BioRow) عبر WebAuthn ===================== */
  function b64(buf) { return btoa(String.fromCharCode.apply(null, new Uint8Array(buf))); }
  function unb64(s) { var b = atob(s), u = new Uint8Array(b.length); for (var i = 0; i < b.length; i++) u[i] = b.charCodeAt(i); return u; }
  function rnd(n) { var u = new Uint8Array(n); crypto.getRandomValues(u); return u; }
  function bioOk() { return !!(W.PublicKeyCredential && navigator.credentials && W.isSecureContext); }
  function bioRow(a) {
    var on = !!K.ls('afw_bio');
    return '<div class="gl lc"><div class="li tap" data-do="bio">' + K.bd('fp', 2) + '<div class="f1"><div class="t16 b7">قفل التطبيق بـ Face ID</div><div class="t13 c2">' + (on ? 'مفعّل على هذا الجهاز' : bioOk() ? 'يطلب وجهك أو بصمتك كل ما تفتح التطبيق' : 'جهازك أو المتصفح ما يدعم هذه الميزة') + '</div></div><div class="toggle' + (on ? ' on' : '') + '"></div></div></div>' + (U.bmsg ? '<div class="msg' + (/✓|إيقاف/.test(U.bmsg) ? ' ok' : '') + '">' + esc(U.bmsg) + '</div>' : '');
  }
  DO.bio = function () {
    var a = K.Store.acc; U.bmsg = '';
    if (K.ls('afw_bio')) { K.ls('afw_bio', null); U.bmsg = 'تم إيقاف قفل Face ID'; r(); return; }
    if (!bioOk()) { U.bmsg = 'جهازك أو المتصفح ما يدعم Face ID للمواقع'; r(); return; }
    navigator.credentials.create({ publicKey: { challenge: rnd(32), rp: { name: 'تعليم الفارابي' }, user: { id: rnd(16), name: a.name || 'user', displayName: a.name || 'user' }, pubKeyCredParams: [{ type: 'public-key', alg: -7 }, { type: 'public-key', alg: -257 }], authenticatorSelection: { authenticatorAttachment: 'platform', userVerification: 'required', residentKey: 'discouraged' }, timeout: 60000, attestation: 'none' } })
      .then(function (c) { K.ls('afw_bio', b64(c.rawId)); U.bmsg = 'تم تفعيل القفل ✓ راح يطلب Face ID كل ما تفتح التطبيق'; r(); }, function (e) { U.bmsg = e && e.name === 'NotAllowedError' ? 'تم الإلغاء' : 'تعذّر التفعيل على هذا الجهاز'; r(); });
  };
  var locked = false;
  function lockScreen() {
    if (locked || !K.ls('afw_bio') || !K.Store.acc || !bioOk()) return; locked = true;
    var o = D.createElement('div'); o.id = 'bl';
    o.innerHTML = '<div class="col" style="align-items:center;gap:14px;max-width:340px;width:100%;text-align:center"><img src="' + esc(K.logoSrc()) + '" alt="" style="width:88px;height:88px;border-radius:26px;object-fit:cover;box-shadow:0 14px 30px rgba(0,0,0,.18)"><div class="t19 b8">التطبيق مقفل</div><div class="t14 c2 b6">افتح بـ Face ID أو البصمة حتى تكمل</div><button class="prim" id="blu" style="width:100%">' + I('fp', 'width:22px;height:22px;vertical-align:middle') + ' فتح</button><span class="t13 b7 c2 tap" id="blo" style="padding:8px">تسجيل خروج</span><div class="t13 ca b7" id="blm"></div></div>';
    D.body.appendChild(o);
    function done() { o.remove(); locked = false; }
    function ask() {
      navigator.credentials.get({ publicKey: { challenge: rnd(32), allowCredentials: [{ type: 'public-key', id: unb64(K.ls('afw_bio')) }], userVerification: 'required', timeout: 60000 } })
        .then(done, function () { var m = D.getElementById('blm'); if (m) m.textContent = 'ما انفتح، حاول مرة ثانية'; });
    }
    D.getElementById('blu').onclick = ask;
    D.getElementById('blo').onclick = function () { done(); DO.logout(); };
  }
  var hiddenAt = 0;
  D.addEventListener('visibilitychange', function () { if (D.visibilityState === 'hidden') hiddenAt = Date.now(); else if (hiddenAt && Date.now() - hiddenAt > 60000) lockScreen(); });
  setTimeout(lockScreen, 0);

  /* ===================== الإعدادات والخصوصية (PrivacyPage) ===================== */
  V.priv = function (a, b) {
    var rows = [{ t: 'الاسم', ic: 'user', ti: 0, s: a.name, tr: ' ' }], id = a.accountId || K.uid(a), ph = S(a, 'phone') || S(a, 'mobile');
    if (id) rows.push({ t: 'معرّف الحساب', ic: 'id', ti: 1, s: id, tr: ' ' });
    rows.push({ t: 'نوع الحساب', ic: 'badge', ti: 2, s: K.roleName(a.role), tr: ' ' });
    if (a.grade) rows.push({ t: 'الصف', ic: 'school', ti: 3, s: K.gradeName(a.grade), tr: ' ' });
    if (a.subject) rows.push({ t: 'المادة', ic: 'book', ti: 4, s: a.subject, tr: ' ' });
    if (a.role === 'parent') { rows.push({ t: 'اسم الطالب المرتبط', ic: 'users', ti: 5, s: a.child || 'غير مسجل', tr: ' ' }); if (ph) rows.push({ t: 'رقم الهاتف', ic: 'phone', ti: 6, s: ph, tr: ' ' }); if (S(a, 'relation')) rows.push({ t: 'صلة القرابة', ic: 'user', ti: 7, s: S(a, 'relation'), tr: ' ' }); }
    return K.head('الإعدادات والخصوصية', 'معلومات الحساب للعرض فقط ولا يمكن تعديلها من هذه الصفحة', b) + K.listCard(rows) + '<div class="gl t14 b6 c2">🔒 كلمة السر يغيّرها الطالب من الإدارة فقط. إذا نسيتها راسل الدعم أو الإدارة.</div>';
  };

  /* ===================== الأجهزة المسجلة (Devices) ===================== */
  function devId() { var d = K.ls('afw_dev'); if (!d) { d = Array.prototype.map.call(rnd(8), function (x) { return ('0' + x.toString(16)).slice(-2); }).join(''); K.ls('afw_dev', d); } return d; }
  function devKind() {
    var ua = navigator.userAgent, st = W.matchMedia && W.matchMedia('(display-mode: standalone)').matches || navigator.standalone;
    var dev = /iPhone/.test(ua) ? 'آيفون' : /iPad|Macintosh/.test(ua) && 'ontouchend' in D ? 'آيباد' : /Android/.test(ua) ? 'هاتف Android' : /Mac/.test(ua) ? 'ماك' : /Windows/.test(ua) ? 'ويندوز' : 'جهاز';
    var os = (ua.match(/OS (\d+)_(\d+)/) || []); return dev + (os[1] ? ' · iOS ' + os[1] + '.' + os[2] : '') + ' · ' + (st ? 'التطبيق المثبّت' : 'المتصفح');
  }
  function devRegister(a) {
    if (!a || a.role === 'admin') return; var k = 'afw_devreg_' + K.uid(a), day = Math.floor(Date.now() / 864e5);
    if (+K.ls(k) === day) return;
    K.put(ukey(a) + '/devs/' + devId(), { k: devKind(), v: 'ويب ' + verTxt(), at: Date.now(), sdk: 0 }).then(function (ok) { if (ok) K.ls(k, String(day)); });
  }
  var DV = { l: null };
  function devLoad(a) { DV.l = null; return K.get(ukey(a) + '/devs').then(function (o) { DV.l = o && typeof o === 'object' ? Object.keys(o).map(function (k) { var x = o[k]; if (x && typeof x === 'object') { x._id = k; return x; } }).filter(Boolean).sort(function (x, y) { return (+y.at || 0) - (+x.at || 0); }) : []; r(); }); }
  V.devices = function (a, b) {
    if (!U.dvl) { U.dvl = 1; K.ls('afw_devreg_' + K.uid(a), null); devRegister(a); setTimeout(function () { devLoad(a); }, 600); }
    var h = K.head('الأجهزة المسجلة', 'الأجهزة اللي دخلت منها على حسابك', b), l = DV.l, me = devId();
    if (l == null) return h + K.empty('جاري التحميل...');
    if (!l.length) return h + K.listCard([{ t: devKind(), ic: 'phone', ti: 0, s: 'هذا الجهاز · ' + verTxt(), tr: ' ' }]);
    return h + K.listCard(l.map(function (d, i) { var mine = d._id === me; return { t: S(d, 'k'), ic: 'phone', ti: i, s: (mine ? 'هذا الجهاز · ' : '') + 'آخر دخول ' + K.ago(+d.at || 0) + ' · ' + S(d, 'v'), tr: mine ? ' ' : K.delIc('dv' + d._id, 'devdel|' + esc(d._id)) }; }));
  };
  DO.devdel = function (id) { var a = K.Store.acc; U.ask = ''; K.put(ukey(a) + '/devs/' + id, null).then(function () { devLoad(a); }); };

  /* ===================== صلاحيات التطبيق (AppPermPage) ===================== */
  var PM = { cam: '', mic: '' };
  function permQ(n) { if (navigator.permissions && navigator.permissions.query) navigator.permissions.query({ name: n }).then(function (s) { PM[n === 'camera' ? 'cam' : 'mic'] = s.state; r(); }, function () { }); }
  V.appperm = function (a, b) {
    if (!U.pq) { U.pq = 1; permQ('camera'); permQ('microphone'); }
    var N = W.Notification, np = N ? N.permission : 'x', inst = W.matchMedia && W.matchMedia('(display-mode: standalone)').matches || navigator.standalone;
    var rows = [
      { t: 'الإشعارات', ic: 'bell', ti: 0, do: 'pnotif', s: np === 'granted' ? '✅ مفعّلة' : np === 'denied' ? '❌ مرفوضة · فعّلها من إعدادات الآيفون' : np === 'x' ? (inst ? 'غير مدعومة بهذا الإصدار' : 'ثبّت التطبيق على الشاشة الرئيسية أولاً حتى تشتغل الإشعارات') : '❌ متوقفة · اضغط للتفعيل', tr: ' ' },
      { t: 'التثبيت على الشاشة الرئيسية', ic: 'upd', ti: 1, s: inst ? '✅ مثبّت كتطبيق' : 'من Safari: زر المشاركة ← إضافة إلى الشاشة الرئيسية', tr: ' ' },
      { t: 'الكاميرا', ic: 'scan', ti: 2, do: 'pcam', s: PM.cam === 'granted' ? '✅ مسموحة' : PM.cam === 'denied' ? '❌ مرفوضة · من إعدادات Safari' : 'للصور ومسح الباركود · اضغط للسماح', tr: ' ' },
      { t: 'المايكروفون', ic: 'mic', ti: 3, do: 'pmic', s: PM.mic === 'granted' ? '✅ مسموح' : PM.mic === 'denied' ? '❌ مرفوض · من إعدادات Safari' : 'للرسائل الصوتية والمكالمات · اضغط للسماح', tr: ' ' }
    ];
    return K.head('صلاحيات التطبيق', 'حتى توصلك الإشعارات والرسائل بوقتها', b) + K.listCard(rows);
  };
  DO.pnotif = function () { var N = W.Notification; if (N && N.permission === 'default') N.requestPermission().then(function () { r(); }); };
  function media(c) { if (!navigator.mediaDevices) return; navigator.mediaDevices.getUserMedia(c).then(function (s) { s.getTracks().forEach(function (t) { t.stop(); }); PM[c.video ? 'cam' : 'mic'] = 'granted'; r(); }, function () { PM[c.video ? 'cam' : 'mic'] = 'denied'; r(); }); }
  DO.pcam = function () { media({ video: true }); };
  DO.pmic = function () { media({ audio: true }); };

  /* ===================== إعدادات المحادثة (ChatSettingsPage + ChatCustom) ===================== */
  var WALLS = [['غروب', [0xFFFF9A5A, 0xFFFF4D8D, 0xFF5B2A86, 0xFF1C1235]], ['محيط', [0xFF35D4FF, 0xFF2B6FFF, 0xFF0B3A73, 0xFF06142B]], ['غابة', [0xFF7DFFB2, 0xFF1FAE6B, 0xFF0F5A3A, 0xFF06190F]], ['ليل', [0xFF8B6BFF, 0xFF3B2FB8, 0xFF241A5E, 0xFF0A0720]],
    ['وردي', [0xFFFFC2E0, 0xFFFF6FAE, 0xFFB3306F, 0xFF2B0B1D]], ['صحراء', [0xFFFFE29A, 0xFFE39A3A, 0xFF8A5A22, 0xFF241407]], ['مجرة', [0xFFFF5AD1, 0xFF4F6DF0, 0xFF160A33, 0xFF05030F]], ['نعناع', [0xFFB9FFE8, 0xFF2FD1B0, 0xFF127A73, 0xFF04201F]]];
  var BUBS = [0xFFCFE8FF, 0xFFD3F5E3, 0xFFFFDBE6, 0xFFE6DCFF, 0xFFFFE3CF, 0xFFF6F0B8, 0xFF3F5FD6, 0xFF1F8A5B, 0xFF7B3FA0, 0xFFC23B5A].map(hex);
  var BGS = [0xFFFFFFFF, 0xFFF4FAFF, 0xFFF4FFF9, 0xFFFFF6F9, 0xFFFAF7FF, 0xFFFFFAF5, 0xFF0F172A, 0xFF0F0F10, 0xFF1B1020].map(hex);
  var TXS = [0xFFFFFFFF, 0xFF0B3A5B, 0xFF16213A, 0xFF0E4A2F, 0xFF6A1030, 0xFF33176B, 0xFFFFE27A, 0xFF9DE0FF].map(hex);
  function wallCss(i) { var w = WALLS[i]; return w ? 'linear-gradient(180deg,' + w[1].map(hex).join(',') + ')' : ''; }
  function skey(room) { return room.charAt(0) === 'd' ? 'd' : room; }
  function stLoad(room) { room = skey(room); try { var o = JSON.parse(K.ls('afw_cs_' + room) || 'null'); if (o) { o.fs = Math.max(13, Math.min(26, +o.fs || 15)); if (o.wall == null) o.wall = -1; return o; } } catch (e) { } return { bub: '', bg: '', tx: '', bold: false, fs: 15, wall: -1 }; }
  function stSave(room, s) { K.ls('afw_cs_' + skey(room), JSON.stringify(s)); }
  function lum(h) { if (!h) return 0; var n = parseInt(h.slice(1), 16); return (0.299 * (n >> 16 & 255) + 0.587 * (n >> 8 & 255) + 0.114 * (n & 255)) / 255; }
  /* CSS خاص بالغرفة حسب تخصيص المستخدم */
  function roomCss(st, sel) {
    var c = '';
    if (st.wall >= 0 && WALLS[st.wall]) c += sel + ' #ml,' + sel + '.cprev{background:' + wallCss(st.wall) + '}';
    else if (st.bg) c += sel + ' #ml,' + sel + '.cprev{background:' + st.bg + '}';
    if (st.bub) c += sel + ' .me .bb{background:' + st.bub + ';color:' + (lum(st.bub) > .6 ? '#16213A' : '#fff') + '}';
    if (st.tx) c += sel + ' .bb{color:' + st.tx + '!important}';
    c += sel + ' .bb .tx{font-size:' + (st.fs + 1) + 'px;font-weight:' + (st.bold ? 800 : 400) + '}';
    return '<style>' + c + '</style>';
  }
  K.roomCss = function (room) { return roomCss(stLoad(room), '.room'); };
  var _room = V.room;
  if (_room) { V.room = function (a, b, arg) { var room = String(arg).split('¦')[0]; return K.roomCss(room) + _room(a, b, arg); }; V.room.flat = true; V.room.notb = true; }
  function myRooms(a) { return (a.role === 'parent' ? ['p'] : a.role === 'admin' ? K.stageGrades(a).concat(['p']) : a.role === 'teacher' ? K.stageGrades(a) : [a.grade || '2']).concat(['d']); }
  function dots(list, sel, k) { return '<div class="row" style="gap:8px;flex-wrap:wrap">' + list.map(function (c) { return '<span class="tap" data-do="cs|' + k + '=' + c + '" style="width:30px;height:30px;border-radius:50%;background:' + c + ';border:' + (sel === c ? '3px solid var(--acc)' : '1px solid var(--glb)') + ';box-sizing:border-box"></span>'; }).join('') + '</div>'; }
  V.cset = function (a, b, arg) {
    var rooms = myRooms(a), room = arg || (rooms.length === 1 ? rooms[0] : '');
    var cn0 = K.chat || { roomName: function (g) { return K.gradeName(g); }, groupImg: function () { return ''; } }, cn = { roomName: function (g) { return g === 'd' ? 'المحادثات الخاصة' : cn0.roomName(g); }, groupImg: function (g) { return g === 'd' ? '' : cn0.groupImg(g); } };
    if (!room) return K.head('إعدادات المحادثة', 'اختر الكروب اللي تريد تخصّصه', b) + K.listCard(rooms.map(function (g, i) { return g === 'd' ? { t: cn.roomName(g), ic: 'user', ti: i, s: 'كل محادثاتك الخاصة', go: 'cset:d' } : { t: cn.roomName(g), ic: 'users', ti: i, img: cn.groupImg(g) || null, go: 'cset:' + g }; }));
    var st = stLoad(room), me = K.uid(a);
    U.csr = room;
    var prev = '<div class="cprev" style="border-radius:24px;min-height:150px;padding:12px;background:var(--gl2)">' + roomCss(st, '.cpv') + '<div class="cpv" style="display:flex;flex-direction:column;gap:6px"><div class="mr ot"><div class="bb l"><div class="nm" style="color:#2E86DE">زميلك</div><div class="tx">هلا شلونك؟ 👋</div><div class="mt">' + (K.chat ? K.chat.fmtTime(Date.now()) : '') + '</div></div></div><div class="mr me"><div class="bb l"><div class="tx">تمام الحمد لله</div><div class="mt">' + (K.chat ? K.chat.fmtTime(Date.now()) : '') + ' ✓✓</div></div></div></div></div>';
    prev = prev.replace('class="cprev"', 'class="cprev cpv"');
    var h = K.head('تخصيص ' + cn.roomName(room), 'التغييرات تبين عندك فقط', b) + prev;
    h += '<div class="gl col" style="gap:12px">';
    h += '<div class="t15 b8">لون المحادثة</div>' + dots(BUBS, st.bub, 'bub');
    h += '<div class="t15 b8">لون الخلفية</div>' + dots(BGS, st.bg, 'bg');
    h += '<div class="t15 b8">لون الخط</div>' + dots(TXS, st.tx, 'tx');
    h += '<div class="t15 b8">سمك الخط</div><div class="cf"><button class="' + (!st.bold ? 'on' : '') + '" data-do="cs|bold=0">عادي</button><button class="' + (st.bold ? 'on' : '') + '" data-do="cs|bold=1">عريض</button></div>';
    h += '<div class="t15 b8">حجم الخط: ' + st.fs + '</div><div class="cf">' + [14, 16, 18, 20, 22, 24].map(function (s) { return '<button class="' + (st.fs === s ? 'on' : '') + '" data-do="cs|fs=' + s + '">' + s + '</button>'; }).join('') + '</div>';
    h += '<div class="t15 b8">خلفية المحادثة</div><div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px">' + WALLS.map(function (w, i) { return '<div class="tap" data-do="cs|wall=' + i + '" style="height:64px;border-radius:16px;background:' + wallCss(i) + ';display:flex;align-items:flex-end;justify-content:center;padding-bottom:4px;color:#fff;font-size:12px;font-weight:800;box-sizing:border-box' + (st.wall === i ? ';border:3px solid var(--acc)' : '') + '">' + w[0] + '</div>'; }).join('') + '</div>';
    h += '<span class="chip gbtn ctr" style="padding:12px" data-do="csreset">إرجاع الافتراضي</span></div>';
    return h;
  };
  DO.cs = function (arg) {
    var room = U.csr; if (!room) return; var st = stLoad(room), i = arg.indexOf('='), k = arg.slice(0, i), v = arg.slice(i + 1);
    if (k === 'bold') st.bold = v === '1'; else if (k === 'fs') st.fs = +v; else if (k === 'wall') st.wall = st.wall === +v ? -1 : +v; else if (k === 'bg') { st.bg = v; st.wall = -1; } else st[k] = v;
    stSave(room, st); r();
  };
  DO.csreset = function () { if (U.csr) K.ls('afw_cs_' + skey(U.csr), null); r(); };

  /* ===================== الصفوف الإضافية للمدرس (ExtraGradesPage) ===================== */
  V.xgr = function (a, b) {
    if (U.xs == null) U.xs = String(a.xg || '').split(',').map(function (x) { return x.trim(); }).filter(function (x) { return x && x !== a.grade; }).join(',');
    var sel = U.xs ? U.xs.split(',') : [];
    var h = K.head('الصفوف الإضافية', 'إذا تدرّس أكثر من صف، ضيف صفوفك حتى يشوفك طلابها بمحادثة المدرسين', b) + '<div class="gl col" style="gap:10px"><div class="t15 b8">صفك الأساسي: ' + esc(K.gradeName(a.grade)) + '</div>';
    h += ['1', '2', '3', '4', '5'].filter(function (g) { return g !== a.grade; }).map(function (g) { var on = sel.indexOf(g) > -1; return '<span class="chip ' + (on ? 'on' : 'gbtn') + ' ctr" style="padding:12px" data-do="xgt|' + g + '">' + (on ? '✓ ' : '') + esc(K.gradeName(g)) + '</span>'; }).join('');
    return h + K.umsg() + K.ubtn('حفظ', 'xgsave') + '</div>';
  };
  DO.xgt = function (g) { var s = U.xs ? U.xs.split(',') : []; s = s.indexOf(g) > -1 ? s.filter(function (x) { return x !== g; }) : s.concat([g]); U.xs = s.sort().join(','); U.msg = ''; r(); };
  DO.xgsave = function () {
    var a = K.Store.acc, v = U.xs || '';
    K.busy(K.put(ukey(a) + '/xg', v), function (ok) { if (ok) { a.xg = v; K.ls('afw_acc', JSON.stringify(a)); U.msg = 'تم الحفظ'; } else U.msg = 'ما انحفظ، تأكد من الإنترنت'; });
  };

  /* ===================== أدوات مفيدة للطلبة: المترجم (ToolsPage + Translate) ===================== */
  function translate(text, from, to) {
    var parts = [], cur = '';
    text.trim().split(/(?<=[.!?؟\n])/).forEach(function (s) { if (cur && cur.length + s.length < 400) cur += s; else { if (cur) parts.push(cur); cur = s; } }); if (cur) parts.push(cur);
    parts = parts.filter(function (p) { return p.trim(); });
    var out = [];
    return parts.reduce(function (p, s) { return p.then(function (ok) { if (!ok) return false; return fetch('https://api.mymemory.translated.net/get?q=' + encodeURIComponent(s.slice(0, 480)) + '&langpair=' + from + '|' + to).then(function (r0) { return r0.ok ? r0.json() : null; }).then(function (j) { var t = j && j.responseData && j.responseData.translatedText; if (!t || (j.responseStatus && +j.responseStatus !== 200)) return false; var e = D.createElement('textarea'); e.innerHTML = t; out.push(e.value); return true; }); }); }, Promise.resolve(true))
      .then(function (ok) { return ok ? out.join(' ').trim() : null; }, function () { return null; });
  }
  V.tools = function (a, b) {
    var dir = U.tdir || 'en', h = K.head('أدوات مفيدة للطلبة', 'المترجم', b) + '<div class="gl col" style="gap:10px"><div class="cf"><button class="' + (dir === 'en' ? 'on' : '') + '" data-do="set|tdir=en">إنجليزي ← عربي</button><button class="' + (dir === 'ar' ? 'on' : '') + '" data-do="set|tdir=ar">عربي ← إنجليزي</button></div>';
    h += '<textarea class="area" data-v="tin" rows="5" maxlength="3500" placeholder="اكتب أو الصق النص"' + (dir === 'en' ? ' dir="auto"' : '') + '>' + esc(U.tin || '') + '</textarea>' + K.umsg() + K.ubtn('ترجمة', 'trun') + '</div>';
    if (U.tout) h += '<div class="gl"><div class="t14 b7 c2">الترجمة</div><div class="b6" style="font-size:17px;user-select:text;-webkit-user-select:text;margin:6px 0 10px" dir="auto">' + esc(U.tout) + '</div><span class="chip gbtn" data-do="tcopy">نسخ</span></div>';
    return h;
  };
  DO.trun = function () {
    var t = (U.tin || '').trim(); if (!t) { U.msg = 'اكتب النص أولاً'; r(); return; }
    var en = (U.tdir || 'en') === 'en'; U.tout = '';
    K.busy(translate(t, en ? 'en' : 'ar', en ? 'ar' : 'en'), function (x) { if (x == null) U.msg = 'تعذّرت الترجمة، تأكد من الإنترنت'; else U.tout = x; });
  };
  DO.tcopy = function () { if (navigator.clipboard) navigator.clipboard.writeText(U.tout || '').then(function () { K.toast('تم النسخ ✓'); }); };

  /* تسجيل الجهاز تلقائياً مرة باليوم */
  setTimeout(function () { devRegister(K.Store.acc); }, 3000);
  D.addEventListener('visibilitychange', function () { if (D.visibilityState === 'visible') devRegister(K.Store.acc); });
})();
