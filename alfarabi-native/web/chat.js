/* تعليم الفارابي — المحادثات بالموقع (نفس Chat.kt + ChatUI.kt): الكروبات، الخاص، الرد، الصور، الصوت، الأسئلة، التعديل، الحذف، البلاغات */
(function () {
  'use strict';
  var K = window.AFW.K, V = K.V, DO = K.DO, U = K.U, S = K.S, I = K.I, esc = K.esc, D = document;
  function r() { K.render(); }
  var NC = ['#E0533D', '#2E86DE', '#16A085', '#8E44AD', '#D35400', '#1E8449', '#C0397A', '#2C7DA0'];
  function jhash(s) { var h = 0; s = String(s); for (var i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) | 0; return h & 0x7fffffff; }
  function nameColor(u) { return NC[jhash(u) % NC.length]; }
  function uav(name, size, img) { var n = String(name || '؟').trim(); return '<div class="uav" style="width:' + size + 'px;height:' + size + 'px;font-size:' + Math.round(size * .42) + 'px;background:' + (img ? '#fff' : 'linear-gradient(135deg,' + nameColor(n) + ',' + nameColor(n + '1') + ')') + '">' + (img ? '<img src="' + esc(img) + '" alt="">' : esc(n.slice(0, 1))) + '</div>'; }
  function grp(g) { return (K.Store.school && K.Store.school.groups && K.Store.school.groups[g]) || {}; }
  function roomName(g) { var n = S(grp(g), 'name'); return n || (g === 'p' ? 'كروب ولي الأمر' : g === 'all' ? 'كروب الطلاب العام' : 'كروب ' + K.gradeName(g)); }
  function groupImg(g) { var i = S(grp(g), 'img'); return i.length > 8 ? i : ''; }
  function members(g) { var s = K.Store.school; return s ? s.students.filter(function (x) { return K.gradeEq(x.grade, g); }).length + s.teachers.filter(function (t) { return String(t.grade).indexOf(g) > -1; }).length : 0; }
  function dmKey(a, other) { return 'd' + [K.uid(a), String(other)].sort().join('~'); }
  function roleTag(x) { return { teacher: ' · مدرّس', admin: ' · الإدارة', parent: ' · ولي أمر' }[x] || ''; }
  function fmtTime(ts) { var d = new Date(+ts), h = d.getHours() % 12; return (h || 12) + ':' + ('0' + d.getMinutes()).slice(-2) + (d.getHours() < 12 ? ' ص' : ' م'); }
  function dayKey(ts) { var d = new Date(+ts); return d.getFullYear() * 1000 + Math.floor((d - new Date(d.getFullYear(), 0, 0)) / 864e5); }
  function dayLbl(ts) { var k = dayKey(ts); if (k === dayKey(Date.now())) return 'اليوم'; if (k === dayKey(Date.now() - 864e5)) return 'أمس'; var d = new Date(+ts); return K.AR_DAYS[d.getDay()] + '، ' + d.getDate() + ' ' + ['كانون الثاني', 'شباط', 'آذار', 'نيسان', 'أيار', 'حزيران', 'تموز', 'آب', 'أيلول', 'تشرين الأول', 'تشرين الثاني', 'كانون الأول'][d.getMonth()]; }
  function isVer(name) { var s = K.Store.school; return !!name && !!s && s.teachers.some(function (t) { return t.ver && K.same(t.name, name); }); }
  function linkTx(t) { return esc(t).replace(/(https?:\/\/[^\s<]+)/g, '<a class="lk" href="$1" target="_blank" rel="noopener">$1</a>'); }

  /* ===================== البيانات (نفس ChatApi) ===================== */
  function parse(o) {
    if (!o || !(+o.ts > 0) || o.del) return null;
    if (o.c != null) { var cv = S(o, 'c'); return cv === 'ce' || cv === 'cd' ? { id: +(o.id || o.ts), uid: S(o, 'u'), name: S(o, 'n'), ts: +o.ts, call: cv, ad: +o.dur || 0 } : null; }
    var rp = o.rp || {}, pf = o.pf || {};
    return { id: +(o.id || o.ts), uid: S(o, 'u'), name: S(o, 'n'), role: S(o, 'r'), ts: +o.ts, text: o.t == null ? '' : String(o.t), img: S(o, 'img'), aud: S(o, 'aud'), hasAud: o.aud != null, ad: +o.ad || 0,
      poll: o.o != null, q: S(o, 'q'), opts: K.list(o.o).map(function (x) { return x && typeof x === 'object' ? S(x, 't') : String(x); }), deleted: o.dl != null, edited: o.ed != null,
      rpId: +rp.id || 0, rpN: S(rp, 'n'), rpT: S(rp, 't'), pfU: S(pf, 'u'), pfN: S(pf, 'n'), pfG: S(pf, 'g') };
  }
  function parseAll(m) { var seen = {}, out = []; Object.keys(m || {}).forEach(function (k) { var x = parse(m[k]); if (x && !seen[x.id + '_' + x.ts]) { seen[x.id + '_' + x.ts] = 1; out.push(x); } }); return out.sort(function (a, b) { return a.ts - b.ts; }); }
  function preview(m) { return m.deleted ? 'رسالة محذوفة' : m.text ? m.text.slice(0, 120) : m.poll ? '📊 ' + m.q : m.img ? '📷 صورة' : m.hasAud ? '🎤 رسالة صوتية' : 'رسالة'; }
  function cpath(room) { return 'chat/g' + K.okKey(room); }
  var CR = { room: null, map: {}, votes: {}, loaded: false, err: '', sig: '', t: null, first: true };
  function cacheKey(room) { return 'afw_chat_' + K.okKey(room); }
  function openRoom(room) {
    if (CR.room === room) return;
    CR.room = room; CR.loaded = false; CR.err = ''; CR.votes = {}; CR.first = true; CR.map = {};
    try { var c = K.ls(cacheKey(room)); if (c) { CR.map = JSON.parse(c); CR.loaded = true; } } catch (e) { }
    CR.sig = JSON.stringify(CR.map); load();
    if (!CR.t) CR.t = setInterval(function () { if (!curRoom()) { clearInterval(CR.t); CR.t = null; CR.room = null; return; } if (D.visibilityState === 'visible') load(); }, 3000);
  }
  function curRoom() { var top = K.Nav.stack[K.Nav.stack.length - 1] || ''; if (top.indexOf('room:') !== 0) return null; return top.slice(5).split('¦')[0]; }
  function load() {
    var room = CR.room; if (!room) return;
    K.get(cpath(room), '?orderBy=%22%24key%22&limitToLast=80', 45000).then(function (o) {
      if (room !== CR.room) return;
      if (o === undefined) { if (!CR.loaded) { CR.err = 'تعذّر تحميل الرسائل، تأكد من الإنترنت'; upd(); } return; }
      o = o || {}; var sig = JSON.stringify(o); CR.loaded = true; CR.err = '';
      if (sig !== CR.sig) { CR.sig = sig; CR.map = o; try { K.ls(cacheKey(room), sig.length < 1500000 ? sig : null); } catch (e) { } upd(); }
      if (parseAll(CR.map).some(function (m) { return m.poll; })) K.get('votes/g' + K.okKey(room)).then(function (v) { if (v !== undefined && room === CR.room) { var s2 = JSON.stringify(v || {}); if (s2 !== JSON.stringify(CR.votes)) { CR.votes = v || {}; upd(); } } });
    });
  }
  function send(a, room, extra) {
    var ts = Date.now(), j = { id: ts, u: K.uid(a), n: a.name, r: a.role, ts: ts, t: extra.t || '' };
    if (extra.rp) j.rp = { id: extra.rp.id, n: extra.rp.name, t: preview(extra.rp) };
    if (extra.img) j.img = extra.img;
    if (extra.aud) { j.aud = extra.aud; j.ad = extra.ad || 0; }
    if (extra.opts) { j.q = extra.q; j.o = extra.opts.map(function (t) { return { t: t }; }); }
    CR.map['m' + ts] = j; upd(true);
    return K.put(cpath(room) + '/m' + ts, j).then(function (ok) { if (!ok) { delete CR.map['m' + ts]; CR.err = 'ما انرسلت الرسالة، حاول مرة ثانية'; upd(); } return ok; });
  }

  /* ===================== صفحة المحادثات (نفس ChatsPage) ===================== */
  var people = null, peopleFor = '', dms = [];
  function teacherGrades(t) { return [S(t, 'grade')].concat(S(t, 'xg').split(',').map(function (x) { return x.trim(); })).filter(Boolean); }
  function loadPeople(a) {
    var key = K.uid(a) + a.role; if (peopleFor === key) return; peopleFor = key; people = null;
    if (a.role === 'admin') {
      Promise.all([K.get('chat', '?shallow=true'), K.get('accounts', '', 30000)]).then(function (x) {
        dms = Object.keys(x[0] || {}).filter(function (k) { return k.indexOf('gd') === 0 && (k.indexOf('admin') > -1 || k.indexOf('gdsup_') === 0); }).map(function (k) { return k.slice(1); });
        people = Object.keys(x[1] || {}).map(function (k) { return x[1][k]; }).filter(function (o) { return o && typeof o === 'object'; }); r();
      });
      return;
    }
    K.get('accounts', '?orderBy=%22role%22&equalTo=%22teacher%22').then(function (o) { return o !== undefined ? o : K.get('accounts', '', 30000); }).then(function (o) {
      var g = a.grade; if (a.role === 'parent') { var st = (K.Store.school ? K.Store.school.students : []).filter(function (s) { return K.sameStudentName(s.name, a.child); })[0]; if (st) g = st.grade; }
      people = Object.keys(o || {}).map(function (k) { return o[k]; }).filter(function (t) { return t && t.role === 'teacher' && !t.kicked && String(t.createdAt) !== K.uid(a) && (a.role === 'teacher' || !S(t, 'grade') || teacherGrades(t).some(function (tg) { return tg.indexOf(g) > -1; })); });
      r();
    });
  }
  function rooms(a) {
    var l = [];
    if (a.role === 'parent') l.push(['p', 'كروب ولي الأمر', 'أولياء أمور الطلاب والإدارة', 2]);
    else if (a.role === 'teacher') K.stageGrades(a).forEach(function (g) { l.push([g, roomName(g), 'طلاب ' + K.gradeName(g) + ' ومدرّسوه', +g]); });
    else if (a.role === 'admin') { K.stageGrades(a).forEach(function (g) { l.push([g, roomName(g), 'طلاب ومدرّسو الصف', +g]); }); l.push(['p', 'كروب ولي الأمر', 'أولياء أمور الطلاب', 2]); }
    else if (a.grade) l.push([a.grade, roomName(a.grade), 'زملاؤك ومدرّسو الصف', 0]);
    return l;
  }
  function rk(key, title) { return 'room:' + key + '¦' + title; }
  V.chats = function (a, b) {
    loadPeople(a);
    var h = K.head('المحادثات', '', b) + K.listCard(rooms(a).map(function (x) { var im = groupImg(x[0]); return { t: x[1], ic: 'users', ti: x[3], s: x[2], go: esc(rk(x[0], x[1])), img: im || undefined }; }));
    var chs = K.channelsFor(a);
    if (chs.length) h += '<div class="t19 b8">القنوات</div>' + K.listCard(chs.map(function (ch, i) { return { t: S(ch, 'cn'), img: S(ch, 'img'), s: [S(ch, 'on'), S(ch, 'sj')].filter(Boolean).join(' · '), go: 'chan:' + ch.id }; }));
    if (a.role === 'admin') {
      h += '<div class="t19 b8">المحادثات الخاصة</div>';
      if (!people) h += K.empty('جاري التحميل...');
      else if (!dms.length) h += K.empty('لا توجد محادثات خاصة. تقدر تراسل أي شخص من «حسابات المستخدمين»');
      else h += K.listCard(dms.map(function (k, i) {
        var sup = k.indexOf('dsup_') === 0, other = sup ? k.slice(5) : (k.slice(1).split('~').filter(function (x) { return x !== 'admin'; })[0] || '');
        var acc = people.filter(function (p) { return String(p.createdAt) === other; })[0], nm = (acc ? S(acc, 'name') : 'مستخدم') + (sup ? ' · الدعم' : '');
        return { t: nm, ic: 'user', ti: i + 2, s: acc ? [K.roleName(acc.role), K.gradeName(S(acc, 'grade'))].filter(Boolean).join(' · ') : '', go: esc(rk(k, nm)) };
      }));
    } else {
      h += '<div class="t19 b8">' + (a.role === 'teacher' ? 'محادثة المدرّسين' : 'مراسلة المدرّسين والإدارة') + '</div>';
      var rows = [{ t: 'إدارة المدرسة', ic: 'shield', ti: 0, s: 'مراسلة خاصة مع الإدارة', go: esc(rk(dmKey(a, 'admin'), 'إدارة المدرسة')) }, { t: 'الدعم', ic: 'info', ti: 1, s: 'مشكلة بالتطبيق أو بحسابك', go: esc(rk('dsup_' + K.uid(a), 'الدعم')) }];
      if (a.role === 'student') rows.unshift({ t: 'محادثة الأصدقاء', ic: 'users', ti: 4, s: 'طلاب ' + K.gradeName(a.grade), go: 'friends' });
      if (people) people.slice().sort(function (x, y) { return S(x, 'name') < S(y, 'name') ? -1 : 1; }).forEach(function (t, i) { var other = t.createdAt != null ? String(t.createdAt) : S(t, 'name'); rows.push({ t: S(t, 'name'), ic: 'teacher', ti: i + 3, s: [S(t, 'subject'), K.gradeName(S(t, 'grade'))].filter(Boolean).join(' · '), go: esc(rk(dmKey(a, other), S(t, 'name'))) }); });
      h += K.listCard(rows); if (!people) h += K.empty('جاري تحميل المدرّسين...');
    }
    return h;
  };

  /* ===================== غرفة المحادثة (نفس ChatRoom + Bubble) ===================== */
  function bubble(m, a, prev, next, group) {
    var me = m.uid === K.uid(a), o = '';
    if (!prev || dayKey(prev.ts) !== dayKey(m.ts)) o += '<div class="dc"><span>' + dayLbl(m.ts) + '</span></div>';
    if (m.call) { var ok = m.call !== 'cd' && m.ad > 0; return o + '<div class="dc"><span style="color:var(--tx)">' + I('phone', 'width:16px;height:16px;vertical-align:middle;color:' + (ok ? '#16A36A' : '#E5484D')) + ' ' + (m.call === 'cd' ? (me ? 'رفضتَ المكالمة' : 'رُفضت المكالمة') : ok ? 'مكالمة صوتية · ' + Math.floor(m.ad / 60) + ':' + ('0' + m.ad % 60).slice(-2) : 'مكالمة فائتة') + ' · ' + fmtTime(m.ts) + '</span></div>'; }
    var joinPrev = prev && !prev.call && prev.uid === m.uid && dayKey(prev.ts) === dayKey(m.ts) && m.ts - prev.ts < 300000;
    var joinNext = next && !next.call && next.uid === m.uid && dayKey(next.ts) === dayKey(m.ts) && next.ts - m.ts < 300000;
    var b = '<div class="bb' + (joinNext ? '' : ' l') + '" data-do="mm|' + m.id + '" id="m' + m.id + '">';
    if (!me && group && !joinPrev) {
      var nc = nameColor(m.uid);
      b += '<div class="nm tap" data-go="user:' + esc(m.uid) + '¦' + esc(m.name) + '" style="color:' + nc + '">' + esc(m.name) + (m.role === 'admin' || (m.role === 'teacher' && isVer(m.name)) ? K.VB : '') + (m.role === 'teacher' || m.role === 'admin' ? '<span class="rtag" style="background:color-mix(in srgb,' + nc + ' 14%,transparent)">' + (m.role === 'admin' ? 'الإدارة' : 'مدرّس') + '</span>' : '') + '</div>';
    }
    if (m.rpId && !m.deleted) b += '<div class="rp" data-do="jump|' + m.rpId + '"><i></i><div><div class="b8 one">' + esc(m.rpN) + '</div><div class="one" style="opacity:.8">' + esc(m.rpT) + '</div></div></div>';
    if (m.deleted) b += '<div class="tx" style="opacity:.7">🚫 تم حذف هذه الرسالة</div>';
    else {
      if (m.img) b += '<img src="' + esc(m.img) + '" data-img="' + esc(m.img) + '" loading="lazy" alt="صورة">';
      if (m.hasAud && m.aud) { var vp = VP.id === String(m.id); b += '<div class="vc tap" data-do="vplay|' + m.id + '"><span class="pb">' + (vp ? '■' : '▶') + '</span><span>' + (vp ? 'جاري التشغيل...' : 'رسالة صوتية' + (m.ad > 0 ? ' · ' + Math.floor(m.ad / 60) + ':' + ('0' + m.ad % 60).slice(-2) : '')) + '</span></div>'; }
      if (m.poll) {
        var vv = CR.votes['m' + m.id] || {}, vals = Object.keys(vv).map(function (k) { return +vv[k]; }), tot = vals.filter(function (x) { return x >= 0 && x < m.opts.length; }).length, mine = vv['u' + K.okKey(K.uid(a))];
        b += '<div class="b8" style="font-size:15.5px">📊 ' + esc(m.q || 'سؤال') + '</div><div style="font-size:12px;opacity:.75">سؤال · ' + K.cnt(tot, 'صوت', 'أصوات') + (a.role === 'student' ? ' · اضغط على خيار للتصويت' : '') + '</div>';
        b += m.opts.map(function (t, i) { var n = vals.filter(function (x) { return x === i; }).length, pc = tot ? Math.round(n * 100 / tot) : 0; return '<div class="po"' + (a.role === 'student' ? ' data-do="vote|' + m.id + '|' + i + '"' : '') + '><div class="fill" style="width:' + pc + '%"></div><div class="r"><span class="f1">' + (mine != null && +mine === i ? '✓ ' : '') + esc(t) + '</span><span style="font-size:12.5px;opacity:.75">' + n + ' (' + pc + '%)</span></div></div>'; }).join('') + '<div style="height:4px"></div>';
      }
      if (m.pfU) b += '<div class="rp" style="padding:8px;gap:8px;align-items:center">' + uav(m.pfN, 40) + '<div><div class="b8">' + esc(m.pfN) + '</div><div style="font-size:12px;opacity:.8">👤 حساب' + (m.pfG ? ' · ' + K.gradeName(m.pfG) : '') + '</div></div></div>';
      else if (m.text) b += '<div class="tx">' + linkTx(m.text) + '</div>';
    }
    b += '<div class="mt">' + (m.edited && !m.deleted ? 'معدّلة ' : '') + fmtTime(m.ts) + (me && !m.deleted ? ' ✓✓' : '') + '</div></div>';
    return o + '<div class="mr ' + (me ? 'me' : 'ot') + '" style="margin-top:' + (joinPrev ? 2 : 8) + 'px">' + b + (!me && group ? (joinNext ? '<span style="width:34px;flex:none"></span>' : uav(m.name, 34)) : '') + '</div>';
  }
  function listHtml(a) {
    var room = CR.room, dm = room.charAt(0) === 'd', l = parseAll(CR.map).filter(function (m) { return !m.deleted; });
    if (!l.length) return '<div style="height:100%;display:grid;place-items:center;padding:24px"><div class="gl ctr col" style="align-items:center;gap:6px">' + (CR.loaded && !CR.err ? uav(roomTitle(room), 64, dm ? '' : groupImg(room) || K.logoSrc()) : '') + '<div class="t15 b8">' + esc(CR.err || (CR.loaded ? 'لا توجد رسائل بعد' : 'جاري التحميل...')) + '</div>' + (CR.loaded && !CR.err ? '<div class="c2 b6" style="font-size:13.5px">أرسل أول رسالة وابدأ المحادثة 👋</div>' : '') + '</div></div>';
    return l.map(function (m, i) { return bubble(m, a, l[i - 1], l[i + 1], !dm); }).join('') + (CR.err ? '<div class="t13 b7 ca" style="padding:4px 10px">' + esc(CR.err) + '</div>' : '');
  }
  var titles = {};
  function roomTitle(room) { return titles[room] || (room.charAt(0) === 'd' ? (room.indexOf('dsup_') === 0 ? 'الدعم' : room.indexOf('admin') > -1 && K.Store.acc && K.Store.acc.role !== 'admin' ? 'إدارة المدرسة' : 'محادثة خاصة') : roomName(room)); }
  function upd(toBottom) {
    var ml = D.getElementById('ml'), a = K.Store.acc; if (!ml || !a || !CR.room) return;
    var atB = ml.scrollHeight - ml.scrollTop - ml.clientHeight < 80, st = ml.scrollTop;
    ml.innerHTML = listHtml(a);
    var l = parseAll(CR.map), mineLast = l.length && l[l.length - 1].uid === K.uid(a);
    if (CR.first || atB || toBottom || mineLast) { ml.scrollTop = ml.scrollHeight; CR.first = false; } else ml.scrollTop = st;
    var sub = D.getElementById('rsub'); if (sub && CR.room.charAt(0) !== 'd') sub.textContent = !CR.loaded ? 'جاري التحميل...' : (members(CR.room) ? K.cnt(members(CR.room), 'عضو', 'أعضاء') : K.cnt(l.map(function (m) { return m.uid; }).filter(function (x, i, z) { return z.indexOf(x) === i; }).length, 'عضو', 'أعضاء'));
  }
  V.room = function (a, b, arg) {
    var p = String(arg).split('¦'), room = p[0]; if (p[1]) titles[room] = p[1];
    var dm = room.charAt(0) === 'd', title = roomTitle(room), keep = CR.room === room, ml0 = D.getElementById('ml'), st = ml0 ? ml0.scrollTop : 0;
    openRoom(room);
    var rp = U.rp ? parseAll(CR.map).filter(function (m) { return String(m.id) === String(U.rp); })[0] : null;
    var h = '<div class="room"><div class="rh"><button class="circ tap" style="width:44px;height:44px" data-back>' + I('back') + '</button><div class="row f1 tap" style="gap:10px"' + (!dm ? ' data-go="ginfo:' + esc(room) + '"' : K.dmOther && K.dmOther(room, a) ? ' data-go="user:' + esc(K.dmOther(room, a)) + '¦' + esc(title) + '"' : '') + '>' +
      (dm ? uav(title, 42, title === 'إدارة المدرسة' || title === 'الدعم' ? K.logoSrc() : '') : K.av(groupImg(room), 42)) + '<div class="f1"><div class="b8 one" style="font-size:16.5px">' + esc(title) + '</div><div class="c2 b6 one" style="font-size:12.5px" id="rsub">' +
      (dm ? (room.indexOf('dsup_') === 0 ? 'فريق الدعم · يرد بأقرب وقت' : 'محادثة خاصة') : CR.loaded ? K.cnt(members(room), 'عضو', 'أعضاء') : 'جاري التحميل...') + '</div></div></div>' +
      (dm && K.callBtn ? K.callBtn(a, room, title) : '') + (!dm ? '<button class="circ tap" style="width:40px;height:40px;color:var(--tx2)" data-go="ginfo:' + esc(room) + '">' + I('info') + '</button>' : '') + '</div>';
    h += '<div id="ml">' + listHtml(a) + '</div>';
    if (rp) h += '<div class="rpbar"><i></i>' + I('reply', 'color:var(--acc);width:20px') + '<div class="f1" style="padding:5px 0"><div class="t13 b8 ca one">رد على ' + (rp.uid === K.uid(a) ? 'رسالتك' : esc(rp.name)) + '</div><div class="t13 c2 one">' + esc(preview(rp)) + '</div></div><button class="circ tap" style="width:34px;height:34px" data-do="set|rp=">' + I('x', 'width:18px') + '</button></div>';
    var cv = canVoice(a, room);
    if (REC.on) h += '<div class="ib recb"><button class="circ tap" style="width:48px;height:48px;background:var(--gl2);color:#C0392B" data-do="recx">' + I('trash') + '</button><div class="f1 rect">● جاري التسجيل  <span id="rect">' + recTime() + '</span></div><button class="snd" data-do="recok">' + I('send') + '</button></div></div>';
    else h += '<div class="ib"><div class="box"><textarea data-v="ct" rows="1" placeholder="اكتب رسالة...">' + esc(U.ct || '') + '</textarea><button class="ab" data-do="attach">' + I('clip2') + '</button><button class="ab" data-do="cimg">' + I('image') + '</button></div>' + sndBtn(cv && !String(U.ct || '').trim()) + '</div></div>';
    setTimeout(function () { var ml = D.getElementById('ml'); if (!ml) return; if (keep && ml0 && !CR.first) ml.scrollTop = st; else { ml.scrollTop = ml.scrollHeight; if (CR.loaded) CR.first = false; } }, 0);
    return h;
  };
  V.room.flat = true; V.room.notb = true;
  D.addEventListener('input', function (e) { if (e.target.dataset && e.target.dataset.v === 'ct') { var t = e.target; t.style.height = 'auto'; t.style.height = Math.min(140, t.scrollHeight) + 'px'; var sb = D.querySelector('.ib .snd'), a0 = K.Store.acc; if (sb && a0 && CR.room) { var mic = canVoice(a0, CR.room) && !t.value.trim(); if ((sb.dataset.do === 'recst') !== mic) sb.outerHTML = sndBtn(mic); } } });
  D.addEventListener('keydown', function (e) { if (e.key === 'Enter' && !e.shiftKey && e.target.dataset && e.target.dataset.v === 'ct' && !/iPhone|iPad|Android/.test(navigator.userAgent)) { e.preventDefault(); DO.csend(); } });
  function rpMsg() { return U.rp ? parseAll(CR.map).filter(function (m) { return String(m.id) === String(U.rp); })[0] : null; }
  function canVoice(a, room) { return room.charAt(0) === 'd' || a.role === 'teacher' || a.role === 'admin'; }
  function sndBtn(mic) { return '<button class="snd" data-do="' + (mic ? 'recst' : 'csend') + '">' + I(mic ? 'mic' : 'send') + '</button>'; }
  /* ===================== الرسائل الصوتية (نفس Recorder + VoiceChip) ===================== */
  var REC = { on: false, mr: null, st: null, ch: [], t0: 0, tm: null, keep: false };
  function recTime() { var s = REC.on ? Math.floor((Date.now() - REC.t0) / 1000) : 0; return Math.floor(s / 60) + ':' + ('0' + s % 60).slice(-2); }
  function recMime() { var M = window.MediaRecorder; if (!M || !M.isTypeSupported) return ''; return ['audio/mp4', 'audio/aac', 'audio/webm;codecs=opus', 'audio/webm'].filter(function (t) { return M.isTypeSupported(t); })[0] || ''; }
  DO.recst = function () {
    if (REC.on) return;
    if (!navigator.mediaDevices || !window.MediaRecorder) { CR.err = 'جهازك ما يدعم التسجيل من الموقع'; upd(); return; }
    navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true } }).then(function (st) {
      var mt = recMime(), mr; try { mr = mt ? new MediaRecorder(st, { mimeType: mt, audioBitsPerSecond: 48000 }) : new MediaRecorder(st); } catch (e) { mr = new MediaRecorder(st); }
      REC.on = true; REC.mr = mr; REC.st = st; REC.ch = []; REC.t0 = Date.now(); REC.keep = false;
      mr.ondataavailable = function (e) { if (e.data && e.data.size) REC.ch.push(e.data); };
      mr.onstop = function () {
        var secs = Math.floor((Date.now() - REC.t0) / 1000), keep = REC.keep, ch = REC.ch, type = (mr.mimeType || mt || 'audio/mp4').split(';')[0];
        st.getTracks().forEach(function (t) { t.stop(); }); clearInterval(REC.tm); REC.on = false; REC.mr = null; K.render();
        if (!keep) return; if (secs < 1 || !ch.length) { CR.err = 'التسجيل قصير جداً'; upd(); return; }
        var fr = new FileReader(); fr.onload = function () {
          var d = String(fr.result).replace(/^data:[^;,]*/, 'data:' + type), a = K.Store.acc, rp = rpMsg(); U.rp = ''; CR.err = 'جاري إرسال الرسالة الصوتية...'; K.render();
          send(a, CR.room, { aud: d, ad: secs, rp: rp }).then(function (ok) { if (ok) { CR.err = ''; upd(true); } });
        }; fr.readAsDataURL(new Blob(ch, { type: type }));
      };
      mr.start(1000); REC.tm = setInterval(function () { var e = D.getElementById('rect'); if (e) e.textContent = recTime(); if (Date.now() - REC.t0 > 300000) DO.recok(); }, 500); K.render();
    }, function () { CR.err = 'تعذّر تشغيل المايكروفون، اسمح بالوصول من الإعدادات'; upd(); });
  };
  DO.recok = function () { if (REC.mr) { REC.keep = true; REC.mr.stop(); } };
  DO.recx = function () { if (REC.mr) { REC.keep = false; REC.mr.stop(); } };
  var VP = { id: '', au: null };
  function vstop() { if (VP.au) { try { VP.au.pause(); } catch (e) { } } VP.au = null; VP.id = ''; }
  DO.vplay = function (id) {
    var was = VP.id === String(id); vstop();
    if (!was) { var m = parseAll(CR.map).filter(function (x) { return String(x.id) === String(id); })[0]; if (m && m.aud) { var au = new Audio(m.aud); au.onended = au.onerror = function () { if (VP.au === au) { vstop(); upd(); } }; VP.au = au; VP.id = String(id); au.play().catch(function () { vstop(); CR.err = 'تعذّر تشغيل الرسالة الصوتية'; upd(); }); } }
    upd();
  };
  K.chatRoomNow = function () { return CR.room; };
  DO.csend = function () {
    var a = K.Store.acc, t = String(U.ct || '').trim(); if (!t) return;
    var rp = rpMsg(); U.ct = ''; U.rp = ''; K.render();
    send(a, CR.room, { t: t, rp: rp }).then(function (ok) { if (!ok) { U.ct = t; K.render(); } });
  };
  /* إرسال صورة: لازم وياها وصف قبل الإرسال */
  DO.cimg = function () {
    K.pickImg(1100, .78).then(function (l) {
      if (!l[0]) return; U.cimg = l[0]; U.icap = String(U.ct || '').trim(); U.fmsg = '';
      K.openSheet(function () {
        return '<div class="b8" style="font-size:21px">إرسال صورة</div><img src="' + esc(U.cimg) + '" alt="" style="width:100%;max-height:46vh;object-fit:contain;border-radius:18px;background:rgba(0,0,0,.05)">' +
          '<textarea class="area" data-v="icap" rows="2" placeholder="اكتب وصف للصورة (مطلوب)">' + esc(U.icap || '') + '</textarea>' + (U.fmsg ? '<div class="msg">' + esc(U.fmsg) + '</div>' : '') +
          '<div class="row" style="gap:10px"><button class="prim f1" data-do="cimgsend">إرسال</button><span class="chip gbtn ctr f1" style="padding:14px" data-do="close">إلغاء</span></div>';
      });
    });
  };
  DO.cimgsend = function () {
    var cap = String(U.icap || '').trim(); if (!cap) { U.fmsg = 'اكتب وصف للصورة أولاً حتى تنرسل'; K.render(); return; }
    var a = K.Store.acc, rp = rpMsg(), img = U.cimg; K.closeSheet(); U.cimg = ''; U.icap = ''; U.rp = ''; U.ct = ''; CR.err = 'جاري إرسال الصورة...'; K.render();
    send(a, CR.room, { img: img, t: cap, rp: rp }).then(function (ok) { if (ok) { CR.err = ''; upd(true); } });
  };
  DO.jump = function (id) { var el = D.getElementById('m' + id); if (el) { el.scrollIntoView({ behavior: 'smooth', block: 'center' }); el.style.outline = '3px solid var(--acc)'; setTimeout(function () { el.style.outline = ''; }, 1400); } };
  DO.vote = function (arg) {
    var p = arg.split('|'), a = K.Store.acc, k = 'u' + K.okKey(K.uid(a)), mk = 'm' + p[0], cur = (CR.votes[mk] || {})[k], nv = cur != null && +cur === +p[1] ? null : +p[1];
    CR.votes[mk] = CR.votes[mk] || {}; if (nv == null) delete CR.votes[mk][k]; else CR.votes[mk][k] = nv; upd();
    K.put('votes/g' + K.okKey(CR.room) + '/' + mk + '/' + k, nv).then(function (ok) { if (!ok) K.toast('ما انحفظ التصويت'); });
  };
  DO.attach = function () {
    var a = K.Store.acc, staff = a.role === 'teacher' || a.role === 'admin';
    K.openSheet(function () {
      return '<div class="b8" style="font-size:21px">إرسال</div>' + K.listCard([{ t: 'صورة من المعرض', ic: 'image', ti: 1, s: 'صورة تنرسل للمحادثة', do: 'att|img' }].concat(canVoice(a, CR.room) ? [{ t: 'رسالة صوتية', ic: 'mic', ti: 2, s: 'سجّل وأرسل', do: 'att|voice' }] : []).concat(staff ? [{ t: 'سؤال للطلبة', ic: 'poll', ti: 3, s: 'استطلاع بخيارات والطلبة يصوّتون', do: 'att|poll' }] : []));
    });
  };
  DO.att = function (k) {
    K.closeSheet();
    if (k === 'img') { DO.cimg(); return; }
    if (k === 'voice') { DO.recst(); return; }
    U.pq = ''; U.pn = 2; U.fmsg = '';
    K.openSheet(function () {
      var h = '<div class="b8" style="font-size:21px">سؤال للطلبة</div>' + K.uf('pq', 'اكتب السؤال', 'poll');
      for (var i = 0; i < U.pn; i++) h += K.uf('po' + i, 'الخيار ' + (i + 1), 'check');
      if (U.pn < 6) h += '<div>' + K.chipB('+ إضافة خيار', 'popt') + '</div>';
      return h + (U.fmsg ? '<div class="msg">' + esc(U.fmsg) + '</div>' : '') + K.ubtn('نشر السؤال', 'psend');
    });
  };
  DO.popt = function () { U.pn++; K.render(); };
  DO.psend = function () {
    var opts = []; for (var i = 0; i < U.pn; i++) { var v = String(U['po' + i] || '').trim(); if (v) opts.push(v); }
    var q = String(U.pq || '').trim(); if (!q || opts.length < 2) { U.fmsg = 'اكتب السؤال وخيارين على الأقل'; K.render(); return; }
    K.closeSheet(); for (var j = 0; j < 6; j++) delete U['po' + j]; K.render(); send(K.Store.acc, CR.room, { q: q, opts: opts });
  };

  /* خيارات الرسالة (نفس MsgMenu) */
  var REASONS = ['كلمة غير أخلاقية', 'كلام سيء', 'سب وشتم', 'إساءة لزميل أو تنمر', 'إساءة لمدرس', 'سخرية واستهزاء', 'تهديد أو تخويف', 'صور أو محتوى غير لائق', 'أخرى'];
  function curMsg() { return parseAll(CR.map).filter(function (m) { return String(m.id) === String(U.mid); })[0]; }
  DO.mm = function (id, el) {
    if (el && D.getSelection && String(D.getSelection()).length) return;
    var a = K.Store.acc, m = parseAll(CR.map).filter(function (x) { return String(x.id) === String(id); })[0]; if (!m || m.deleted) return;
    U.mid = id; U.mmode = 'menu'; U.fmsg = ''; U.why = ''; U.note = ''; U.et = m.text;
    K.openSheet(function () {
      var m2 = curMsg(); if (!m2) return '';
      var mine = m2.uid === K.uid(a), staff = a.role === 'teacher' || a.role === 'admin', fm = U.fmsg ? '<div class="msg">' + esc(U.fmsg) + '</div>' : '';
      if (U.mmode === 'edit') return '<div class="b8" style="font-size:21px">تعديل الرسالة</div>' + K.ua('et', 'اكتب الرسالة') + fm + K.ubtn('حفظ', 'medit');
      if (U.mmode === 'del') return '<div class="b8" style="font-size:21px">حذف هذه الرسالة عند الجميع؟</div>' + fm + '<div class="cf"><button class="on" data-do="mdel">' + (U.busy ? '...' : 'حذف') + '</button><button data-do="close">إلغاء</button></div>';
      if (U.mmode === 'done') return '<div class="b8" style="font-size:21px">وصل البلاغ ✓</div><div class="t15 c2">وصل البلاغ للإدارة والمدرس، شكراً لك.</div><button class="prim" data-do="close">تمام</button>';
      if (U.mmode === 'report') return '<div class="b8" style="font-size:21px">إبلاغ عن الرسالة</div><div style="border-radius:16px;background:var(--field);padding:12px"><div class="t13 b8 ca">' + esc(m2.name) + '</div><div class="b6" style="font-size:14.5px">' + esc((m2.text || (m2.img ? '[صورة]' : '[رسالة صوتية]')).slice(0, 300)) + '</div></div>' +
        '<div class="t15 b8">سبب البلاغ</div>' + K.cf('why', REASONS.map(function (x) { return [x, x]; }), U.why) + K.uf('note', 'اكتب ملاحظة (اختياري)', 'edit') + fm + K.ubtn('إرسال البلاغ', 'mrep') + '<div class="cf"><button data-do="close">لا أريد إرسال بلاغ</button></div>';
      var rows = [{ t: 'رد', ic: 'reply', ti: 4, x: 'reply' }];
      if (m2.text) rows.push({ t: 'نسخ النص', ic: 'file', ti: 1, x: 'copy' });
      if (mine && m2.img) rows.push({ t: 'تعديل الصورة', ic: 'image', ti: 2, x: 'eimg' });
      if (mine && !m2.hasAud && !m2.poll) rows.push({ t: 'تعديل الرسالة', ic: 'edit', ti: 3, x: 'edit' });
      if (mine || staff) rows.push({ t: 'حذف الرسالة', ic: 'trash', ti: 6, x: 'del' });
      if (!mine && a.role !== 'admin') rows.push({ t: 'إبلاغ عن الرسالة', ic: 'shield', ti: 0, x: 'report' });
      return '<div class="b8" style="font-size:21px">خيارات الرسالة</div>' + K.listCard(rows.map(function (x) { return { t: x.t, ic: x.ic, ti: x.ti, act: 'MM' + x.x, tr: ' ' }; })).replace(/data-act="MM(\w+)"/g, 'data-do="mact|$1"') + fm;
    });
  };
  DO.mact = function (x) {
    var m = curMsg(); if (!m) return;
    if (x === 'reply') { U.rp = String(m.id); K.closeSheet(); K.render(); var ta = D.querySelector('[data-v="ct"]'); if (ta) ta.focus(); }
    else if (x === 'copy') { try { navigator.clipboard.writeText(m.text); K.toast('تم النسخ'); } catch (e) { } K.closeSheet(); K.render(); }
    else if (x === 'eimg') K.pickImg(1100, 78).then(function (l) { if (!l[0]) return; K.put(cpath(CR.room) + '/m' + m.id + '/img', l[0]).then(function (ok) { return ok && K.put(cpath(CR.room) + '/m' + m.id + '/ed', 1); }).then(function (ok) { if (ok) { CR.map['m' + m.id].img = l[0]; CR.map['m' + m.id].ed = 1; K.closeSheet(); K.render(); } else { U.fmsg = 'ما انحفظ التعديل'; K.render(); } }); });
    else { U.mmode = x; U.fmsg = ''; K.render(); }
  };
  DO.medit = function () {
    var m = curMsg(), t = String(U.et || '').trim(); if (!m || (!t && !m.img)) return;
    K.busy(K.put(cpath(CR.room) + '/m' + m.id + '/t', t).then(function (ok) { return ok && K.put(cpath(CR.room) + '/m' + m.id + '/ed', 1); }), function (ok) { if (ok) { var o = CR.map['m' + m.id]; if (o) { o.t = t; o.ed = 1; } K.closeSheet(); } else U.fmsg = 'ما انحفظ التعديل'; });
  };
  DO.mdel = function () {
    var m = curMsg(), a = K.Store.acc; if (!m) return;
    var j = { id: m.id, u: m.uid, n: m.name, r: m.role, ts: m.ts, dl: a.role === 'admin' || a.role === 'teacher' ? 2 : 1, dby: a.role };
    K.busy(K.put(cpath(CR.room) + '/m' + m.id, j), function (ok) { if (ok) { CR.map['m' + m.id] = j; K.closeSheet(); } else U.fmsg = 'ما انحذفت، تأكد من الإنترنت'; });
  };
  DO.mrep = function () {
    var m = curMsg(), a = K.Store.acc; if (!m) return;
    if (!U.why) { U.fmsg = 'اختر سبب البلاغ'; K.render(); return; }
    if (K.Store.recs.some(function (x) { return x.k === 'rp' && S(x, 'ru') === K.uid(a) && S(x, 'mid') === String(m.id) && S(x, 'g') === CR.room; })) { U.fmsg = 'سبق وأبلغت عن هذه الرسالة'; K.render(); return; }
    var id = Date.now(), txt = m.text || (m.img ? '[صورة]' : m.hasAud ? '[رسالة صوتية]' : '');
    K.busy(K.addRec({ id: id, k: 'rp', ts: id, g: CR.room, gr: /^[1-5]$/.test(CR.room) ? CR.room : a.grade, mid: m.id, mt: txt.slice(0, 500), sn: m.name, su: m.uid, srole: m.role, rn: a.name, ru: K.uid(a), rr: a.role, why: U.why, nt: String(U.note || '').trim().slice(0, 200), st: 'new' }),
      function (ok) { if (ok) { U.fmsg = ''; U.mmode = 'done'; } else U.fmsg = 'ما وصل البلاغ، حاول مرة ثانية'; });
  };

  /* ===================== معلومات الكروب وتعديله (نفس GroupInfoPage / GroupEditPage) ===================== */
  function gPhones(g) { return K.list(grp(g).phones).filter(function (x) { return x && typeof x === 'object' && S(x, 'v'); }).map(function (x) { return [S(x, 't'), S(x, 'v')]; }); }
  function gLinks(g) { return K.list(grp(g).links).filter(function (x) { return x && typeof x === 'object' && S(x, 'u'); }).map(function (x) { return [S(x, 't'), S(x, 'u')]; }); }
  V.ginfo = function (a, b, g) {
    var name = roomName(g), desc = S(grp(g), 'desc'), tab = U.gt || '', l = parseAll(CR.room === g ? CR.map : {});
    var h = '<div class="row"><button class="circ gbtn tap" style="width:44px;height:44px" data-back>' + I('back') + '</button><div class="f1"></div>' + (a.role === 'admin' ? '<span class="chip gbtn" data-go="gedit:' + esc(g) + '">' + I('edit', 'width:16px;height:16px;vertical-align:middle') + ' تعديل</span>' : '') + '</div>';
    h += '<div class="col" style="align-items:center;gap:6px">' + K.av(groupImg(g), 110) + '<div class="b8 ctr" style="font-size:24px">' + esc(name) + '</div><div class="t14 c2">كروب · ' + K.cnt(members(g), 'عضو', 'أعضاء') + '</div></div>';
    h += '<div class="cf"><button data-back>' + I('chat', 'width:18px;height:18px;vertical-align:middle') + ' المحادثة</button><button class="' + (tab === 'm' ? 'on' : '') + '" data-do="set|gt=m">الوسائط</button><button class="' + (tab === 'l' ? 'on' : '') + '" data-do="set|gt=l">الروابط</button></div>';
    if (tab === 'm') { var im = l.filter(function (m) { return m.img && !m.deleted; }); return h + (im.length ? '<div class="grid3">' + im.reverse().map(function (m) { return '<img src="' + esc(m.img) + '" data-img="' + esc(m.img) + '" alt="صورة">'; }).join('') + '</div>' : K.empty('لا توجد وسائط بعد')); }
    if (tab === 'l') { var lk = []; l.forEach(function (m) { (m.text.match(/https?:\/\/\S+/g) || []).forEach(function (u) { lk.push([u, m]); }); }); var rows = gLinks(g).map(function (x, i) { return { t: x[0] || x[1], ic: 'link', ti: i, s: 'رابط الكروب · ' + x[1], act: 'url:' + x[1] }; }).concat(lk.reverse().slice(0, 60).map(function (x, i) { return { t: x[0], ic: 'link', ti: i + 1, s: x[1].name + ' · ' + K.ago(x[1].ts), act: 'url:' + x[0] }; })); return h + (rows.length ? K.listCard(rows) : K.empty('لا توجد روابط بعد')); }
    h += '<div class="gl"><div class="t13 b8 ca">الوصف</div>' + (desc ? '<div class="t15 b6 lh">' + K.linkify(desc) + '</div>' : '<div class="c3 b6" style="font-size:14.5px">لا يوجد وصف للكروب</div>') + '</div>';
    var rr = gPhones(g).map(function (x) { return { t: x[1], ic: 'phone', ti: 2, s: x[0] || 'رقم الكروب', act: 'tel:' + x[1], tr: '<span class="t13 b8 ca">اتصال</span>' }; }).concat(gLinks(g).map(function (x, i) { return { t: x[0] || x[1], ic: 'link', ti: i + 3, s: x[1], act: 'url:' + x[1] }; }));
    if (rr.length) h += K.listCard(rr);
    return h;
  };
  V.gedit = function (a, b, g) {
    var o = grp(g);
    if (!U.ginit) { U.ginit = 1; U.g_name = S(o, 'name') || roomName(g); U.g_desc = S(o, 'desc'); U.g_ph = gPhones(g); U.g_ln = gLinks(g); U.g_img = ''; }
    function row(t, v, act) { return '<div class="gl" style="padding:10px 14px"><div class="row"><div class="f1"><div class="t15 b7">' + esc(t) + '</div><div class="t14 c2 one">' + esc(v) + '</div></div>' + K.delIc(act, act) + '</div></div>'; }
    return K.head('تعديل الكروب', K.gradeName(g) || roomName(g), b) + '<div class="col tap" style="align-items:center;gap:4px" data-do="gimg">' + K.av(U.g_img || groupImg(g), 110) + '<div class="t13 c3 b6">اضغط على الصورة حتى تغيّرها</div></div>' +
      '<div class="gl col" style="gap:10px"><div class="t15 b8">الاسم والوصف</div>' + K.uf('g_name', 'اسم الكروب', 'users') + K.ua('g_desc', 'وصف الكروب') + '</div>' +
      '<div class="gl col" style="gap:10px"><div class="t15 b8">أرقام التواصل</div>' + U.g_ph.map(function (p, i) { return row(p[0] || 'رقم', p[1], 'gdp|' + i); }).join('') + K.uf('g_pt', 'اسم الرقم', 'info') + K.uf('g_pv', 'الرقم', 'phone', 'tel') + '<div>' + K.chipB('+ إضافة رقم', 'gap') + '</div></div>' +
      '<div class="gl col" style="gap:10px"><div class="t15 b8">الروابط</div>' + U.g_ln.map(function (p, i) { return row(p[0] || 'رابط', p[1], 'gdl|' + i); }).join('') + K.uf('g_lt', 'عنوان الرابط', 'info') + K.uf('g_lu', 'https://...', 'link', 'url') + '<div>' + K.chipB('+ إضافة رابط', 'gal') + '</div></div>' +
      K.umsg() + K.ubtn('حفظ', 'gsave|' + g);
  };
  DO.gimg = function () { K.pickImg(600, 75).then(function (l) { if (l[0]) { U.g_img = l[0]; r(); } }); };
  DO.gdp = function (i) { U.g_ph.splice(+i, 1); U.ask = ''; r(); };
  DO.gdl = function (i) { U.g_ln.splice(+i, 1); U.ask = ''; r(); };
  DO.gap = function () { var v = String(U.g_pv || '').trim(); if (/^[0-9+\s]{6,20}$/.test(v)) { U.g_ph.push([String(U.g_pt || '').trim(), v]); U.g_pt = ''; U.g_pv = ''; U.msg = ''; } else U.msg = 'اكتب رقماً صحيحاً'; r(); };
  DO.gal = function () { var u = String(U.g_lu || '').trim(); if (/^https?:\/\/\S+\.\S+/i.test(u)) { U.g_ln.push([String(U.g_lt || '').trim(), u]); U.g_lt = ''; U.g_lu = ''; U.msg = ''; } else U.msg = 'اكتب رابطاً صحيحاً يبدأ بـ https://'; r(); };
  DO.gsave = function (g) {
    var base = 'school/groups/' + K.okKey(g), n = String(U.g_name || '').trim();
    if (!n) { U.msg = 'اكتب اسم الكروب'; r(); return; }
    K.busy(K.put(base + '/name', n).then(function (o) { return o && K.put(base + '/desc', String(U.g_desc || '').trim()); }).then(function (o) { return o && K.put(base + '/phones', U.g_ph.map(function (p) { return { t: p[0], v: p[1] }; })); })
      .then(function (o) { return o && K.put(base + '/links', U.g_ln.map(function (p) { return { t: p[0], u: p[1] }; })); }).then(function (o) { return o && (U.g_img ? K.put(base + '/img', U.g_img) : true); }).then(function (o) { return o ? K.refreshSchool().then(function () { return true; }) : false; }),
      function (ok) { U.msg = ok ? 'تم حفظ الكروب' : 'ما انحفظ، تأكد من الإنترنت'; });
  };
  V.ad_groups = function (a, b) {
    return K.head('الكروبات', 'اختر الكروب حتى تعدّله', b) + K.listCard(K.stageGrades(a).concat(['p']).map(function (g, i) { var d = S(grp(g), 'desc'); return { t: roomName(g), ic: 'users', ti: i, s: (d || (g === 'p' ? 'أولياء الأمور' : K.gradeName(g))).slice(0, 60), go: 'gedit:' + g, img: groupImg(g) || undefined }; }));
  };

  /* ===================== بلاغات الطلبة (نفس ReportsPage) ===================== */
  var repLoaded = false;
  V.reports = function (a, b) {
    if (!repLoaded) { repLoaded = true; K.refreshRecs().then(function (ok) { if (ok) r(); }); }
    var l = K.Store.recs.filter(function (x) { return x.k === 'rp' && (a.role === 'admin' || !a.grade || S(x, 'gr').slice(0, 1) === String(a.grade).slice(0, 1)); }).sort(function (x, y) { return (+y.ts || 0) - (+x.ts || 0); });
    var h = K.head('بلاغات الطلبة', l.filter(function (x) { return S(x, 'st') === 'new'; }).length + ' بلاغ جديد', b);
    if (!l.length) h += K.empty('لا توجد بلاغات');
    return h + l.map(function (x) {
      var nw = S(x, 'st') === 'new';
      return '<div class="gl col" style="gap:6px"><div class="row"><div class="f1 t16 b8' + (nw ? ' red' : '') + '">' + esc(S(x, 'why')) + '</div><span class="t13 b7 c3" style="font-size:12px">' + (nw ? 'جديد' : 'تمت المراجعة') + '</span></div>' +
        '<div class="t13 c2">' + esc('المُبلَّغ عنه: ' + S(x, 'sn') + roleTag(S(x, 'srole')) + ' · ' + roomName(S(x, 'g') || S(x, 'gr'))) + '</div><div style="border-radius:14px;background:var(--field);padding:10px;font-size:14.5px">' + esc(S(x, 'mt')) + '</div>' +
        (S(x, 'nt') ? '<div class="t13 c2">ملاحظة: ' + esc(S(x, 'nt')) + '</div>' : '') + '<div class="row"><div class="f1 c3 b6" style="font-size:12px">' + esc('من ' + S(x, 'rn') + ' · ' + K.ago(+x.ts)) + '</div>' +
        (nw ? '<span class="t13 b8 ca tap" style="padding:6px" data-do="repdone|' + esc(x.id) + '">تمت المراجعة ✓</span>' : '') + (a.role === 'admin' ? K.delIc('r' + x.id, 'rdel|' + esc(x.id)) : '') + '</div></div>';
    }).join('');
  };
  DO.repdone = function (id) { var x = K.recById(id); K.setRec(id, 'st', 'done').then(function (ok) { if (ok && x) { x.st = 'done'; r(); } }); };
  DO.rdel = DO.rdel || function (id) { U.ask = ''; K.delRec(id).then(function () { r(); }); };

  K.chat = { roomName: roomName, groupImg: groupImg, dmKey: dmKey, uav: uav, nameColor: nameColor, rk: rk, fmtTime: fmtTime };
})();
