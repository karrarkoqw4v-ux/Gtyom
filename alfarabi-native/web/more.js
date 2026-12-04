/* تعليم الفارابي — باقي صفحات التطبيق بالموقع: نماذج المدرّس، التفاعل والتعليقات، القنوات، الملازم، الوزاريات، التقييم، مستوى الطالب، الأصدقاء */
(function () {
  'use strict';
  var K = window.AFW.K, V = K.V, DO = K.DO, U = K.U, S = K.S, I = K.I, esc = K.esc, D = document;
  function r() { K.render(); }
  function fm() { return U.fmsg ? '<div class="msg">' + esc(U.fmsg) + '</div>' : ''; }
  function title(t) { return '<div class="b8" style="font-size:21px">' + esc(t) + '</div>'; }
  function myG(a) { var g = String(a.grade || '').slice(0, 1), sg = K.stageGrades(a); return sg.indexOf(g) > -1 ? g : sg[0]; }

  /* ===================== نماذج المدرّس (نفس GradeForm / AbsenceForm / PlanForm) ===================== */
  DO.tform = function (arg) {
    var p = arg.split('|'), k = p[0], a = K.Store.acc; U.fmsg = '';
    if (k === 'g' || k === 'a') {
      U.t_g = myG(a); U.t_st = ''; U.t_ex = ''; U.t_v = ''; U.t_nt = ''; var td = K.today(); U.t_d = K.DAYS5.indexOf(td) > -1 ? td : 'الأحد';
      K.openSheet(function () {
        var h = title((k === 'g' ? 'نشر درجة · ' : 'تسجيل غياب · ') + a.subject) + '<div class="t14 b7 c2">الصف</div>' + K.ugp('t_g', K.stageGrades(a)) + K.selF(U.t_st || 'اختيار الطالب', !!U.t_st, 'user', 'tst');
        if (k === 'g') h += K.uf('t_ex', 'نوع الامتحان (مثلاً: الشهر الأول)', 'clip') + K.uf('t_v', 'الدرجة', 'star', 'text', ' inputmode="decimal" maxlength="6"') + K.uf('t_nt', 'ملاحظة (اختياري)', 'info');
        else h += '<div class="t14 b7 c2">اليوم</div>' + K.cf('t_d', K.DAYS5.map(function (d) { return [d, d]; }), U.t_d);
        return h + fm() + K.ubtn(k === 'g' ? 'نشر الدرجة' : 'تسجيل الغياب', 'tsave|' + k);
      });
      return;
    }
    var old = p[1] ? K.Store.recs.concat([]).filter(function (x) { return String(x.id) === p[1]; })[0] : null;
    U.t_old = p[1] || ''; U.t_title = old ? S(old, 'title') : ''; U.t_desc = old ? S(old, 'd') : '';
    var gs = ['4', '5'].indexOf(String(a.grade).slice(0, 1)) > -1 ? ['4', '5'] : ['1', '2', '3'];
    U.t_g = old ? S(old, 'gr').slice(0, 1) : String(a.grade || '').slice(0, 1); U.t_h = old && +old.hrs ? String(+old.hrs) : '24';
    K.openSheet(function () {
      return title(U.t_old ? 'تعديل التحضير' : 'تحضير جديد') + K.uf('t_title', 'عنوان الموضوع', 'clip') + K.ua('t_desc', 'اكتب الموضوع كاملاً: ما سيقرؤه الطلاب والتفاصيل...', 5) +
        '<div class="t15 b8">الصف</div><div class="chips">' + gs.map(function (g) { return K.chipB(K.gradeName(g), 'set|t_g=' + g, U.t_g === g); }).join('') + '</div>' +
        '<div class="t15 b8">مدة النشر</div><div class="chips">' + [['24', '24 ساعة'], ['48', '48 ساعة'], ['72', '72 ساعة'], ['168', 'أسبوع']].map(function (x) { return K.chipB(x[1], 'set|t_h=' + x[0], U.t_h === x[0]); }).join('') + '</div>' +
        fm() + K.ubtn(U.t_old ? 'حفظ التعديل' : 'نشر التحضير', 'tsave|lp');
    });
  };
  DO.tst = function () { K.pick('طلاب ' + K.gradeName(U.t_g), K.studentsOf(U.t_g), U.t_st, function (v) { U.t_st = v; r(); }); };
  var oldSet = DO.set; DO.set = function (arg) { if (arg.indexOf('t_g=') === 0 && U.t_g !== arg.slice(4)) U.t_st = ''; oldSet(arg); };
  DO.tsave = function (k) {
    var a = K.Store.acc, id = Date.now();
    if (k === 'g' || k === 'a') {
      if (!U.t_st) { U.fmsg = 'اختر الطالب'; r(); return; }
      if (k === 'g' && !String(U.t_v || '').trim()) { U.fmsg = 'اكتب الدرجة'; r(); return; }
      var rec = k === 'g' ? { id: id, k: 'g', gr: U.t_g, n: U.t_st, s: a.subject, v: String(U.t_v).trim(), nt: String(U.t_nt || '').trim(), ex: String(U.t_ex || '').trim(), ts: id, by: a.name } : { id: id, k: 'a', gr: U.t_g, n: U.t_st, d: U.t_d, ts: id, by: a.name };
      K.busy(K.addRec(rec), function (ok) { if (ok) { K.closeSheet(); U.msg = k === 'g' ? 'تم نشر الدرجة' : 'تم تسجيل الغياب'; } else U.fmsg = k === 'g' ? 'ما انحفظت، تأكد من الإنترنت' : 'ما انحفظ، تأكد من الإنترنت'; });
      return;
    }
    var t = String(U.t_title || '').trim(), d = String(U.t_desc || '').trim();
    if (!t || !d) { U.fmsg = 'اكتب العنوان والتحضير'; r(); return; }
    if (!U.t_g) { U.fmsg = 'حدد الصف'; r(); return; }
    var old = U.t_old ? K.Store.recs.filter(function (x) { return String(x.id) === U.t_old; })[0] : null, h = +U.t_h;
    var o = old ? JSON.parse(JSON.stringify(old)) : { id: id, k: 'lp', ts: id, s: a.subject, by: a.name, tid: K.uid(a) };
    o.gr = U.t_g; o.title = t; o.d = d; o.hrs = h; o.exp = id + h * 3600000; if (old) o.ed = id;
    K.busy(K.savePlan(o), function (ok) { if (ok) { K.closeSheet(); U.msg = old ? 'تم حفظ التعديل' : 'تم نشر التحضير'; } else U.fmsg = 'ما انحفظ، تأكد من الإنترنت'; });
  };

  /* ===================== تقييم الطلاب (نفس EvalsPage) ===================== */
  var LV = [[5, 'ممتاز', '#16A36A'], [4, 'جيد جداً', '#2E8BC0'], [3, 'جيد', '#6C63D9'], [2, 'متوسط', '#D9822B'], [1, 'ضعيف', '#C0392B']];
  function lvOf(n) { return LV.filter(function (x) { return x[0] === +n; })[0]; }
  V.evals = function (a, b) {
    if (!U.e_g) U.e_g = myG(a);
    var mine = K.Store.recs.filter(function (x) { return x.k === 'ev' && (S(x, 'tid') === K.uid(a) || K.norm(S(x, 'by')) === K.norm(a.name)); }).slice(0, 30);
    var h = K.head('تقييم الطلاب', a.subject, b) + '<div class="gl col" style="gap:10px"><div class="t14 b7 c2">الصف</div>' + K.ugp('e_g', K.stageGrades(a)) + K.selF(U.e_st || 'اختر الطالب', !!U.e_st, 'user', 'est') +
      '<div class="t15 b8">مستوى الطالب</div><div class="cf">' + LV.map(function (l) { var on = +U.e_lv === l[0]; return '<button data-do="set|e_lv=' + l[0] + '" style="background:' + (on ? l[2] : 'color-mix(in srgb,' + l[2] + ' 13%,transparent)') + ';color:' + (on ? '#fff' : l[2]) + ';border:0;font-size:12.5px">' + l[1] + '</button>'; }).join('') + '</div>' +
      K.uf('e_nt', 'ملاحظة (اختياري)', 'info') + K.umsg() + K.ubtn('حفظ التقييم', 'esave') + '</div><div class="t18 b8">تقييماتي</div>';
    if (!mine.length) h += K.empty('ما قيّمت أي طالب بعد');
    return h + mine.map(function (x) { var l = lvOf(x.lv); return '<div class="gl" style="padding:12px"><div class="row"><div class="f1"><div class="b8" style="font-size:15.5px">' + esc(S(x, 'n')) + '</div><div class="t13 b6" style="color:' + (l ? l[2] : 'var(--tx2)') + '">' + esc(K.gradeName(S(x, 'gr').slice(0, 1)) + ' · ' + (l ? l[1] : '—') + (S(x, 'nt') ? ' · ' + S(x, 'nt') : '')) + '</div></div>' + K.delIc('r' + x.id, 'rdel|' + esc(x.id)) + '</div></div>'; }).join('');
  };
  DO.est = function () { K.pick('طلاب ' + K.gradeName(U.e_g), K.studentsOf(U.e_g), U.e_st, function (v) { U.e_st = v; r(); }); };
  DO.esave = function () {
    var a = K.Store.acc; if (!U.e_st) { U.msg = 'اختر الطالب'; r(); return; } if (!+U.e_lv) { U.msg = 'اختر مستوى الطالب'; r(); return; }
    var id = Date.now();
    K.busy(K.addRec({ id: id, k: 'ev', ts: id, gr: U.e_g, n: U.e_st, s: a.subject, lv: +U.e_lv, nt: String(U.e_nt || '').trim(), by: a.name, tid: K.uid(a) }), function (ok) { if (ok) { U.msg = ''; U.e_st = ''; U.e_lv = ''; U.e_nt = ''; } else U.msg = 'ما انحفظ، تأكد من الإنترنت'; });
  };

  /* ===================== تفاصيل الطالب / مستوى الطلاب (نفس KidPage + AdminLevel) ===================== */
  function kidHtml(child, g) {
    var R = K.Store.recs, tab = U.kt || 'today', h = '<div class="gl"><div class="row">' + K.chat.uav(child, 48) + '<div><div class="t18 b8">' + esc(child || '—') + '</div><div class="c2 b6" style="font-size:13.5px">' + K.gradeName(g) + '</div></div></div></div>';
    h += K.cf('kt', [['today', 'اليوم'], ['grades', 'الدرجات'], ['lessons', 'الدروس'], ['level', 'المستوى']], tab);
    if (tab === 'today') {
      var td = K.today(), subs = ((K.Store.school && K.Store.school.schedule[g]) || {})[td] || [];
      var abs = R.filter(function (x) { return x.k === 'a' && K.same(child, S(x, 'n')) && S(x, 'd') === td && Date.now() - (+x.ts || 0) < 7 * 864e5; });
      if (K.DAYS5.indexOf(td) < 0) return h + K.empty('اليوم عطلة، الدوام يرجع يوم الأحد');
      h += '<div class="gl t16 b8" style="color:' + (abs.length ? '#C0392B' : '#16A36A') + '">' + (abs.length ? '❌ غائب اليوم' : '✅ ما مسجّل غياب اليوم') + '</div>';
      return h + (subs.length ? K.listCard(subs.map(function (s, i) { return { t: 'الحصة ' + (i + 1), ic: 'book', ti: i, s: s, tr: ' ' }; })) : K.empty('لا يوجد جدول لهذا اليوم'));
    }
    if (tab === 'grades') { var gs = R.filter(function (x) { return x.k === 'g' && K.same(child, S(x, 'n')); }); return h + (gs.length ? gs.map(function (x) { return '<div class="gl" style="padding:12px"><div class="row"><div class="f1"><div class="b8" style="font-size:15.5px">' + esc(S(x, 's')) + '</div><div class="c2 b6" style="font-size:12.5px">' + esc([S(x, 'ex'), K.fmtDate(x.ts)].filter(Boolean).join(' · ')) + '</div></div><div class="ca b8" style="font-size:20px">' + esc(S(x, 'v')) + '</div></div></div>'; }).join('') : K.empty('لا توجد درجات بعد')); }
    if (tab === 'lessons') { var ps = R.filter(function (x) { return x.k === 'lp' && S(x, 'gr').slice(0, 1) === String(g).slice(0, 1) && (!+x.exp || +x.exp > Date.now()); }); return h + (ps.length ? ps.map(function (x) { return '<div class="gl" style="padding:12px"><div class="b8" style="font-size:15.5px">' + esc(S(x, 'title')) + '</div><div class="c2 b6" style="font-size:12.5px">' + esc(S(x, 's') + ' · الأستاذ ' + S(x, 'by')) + '</div>' + (S(x, 'd') ? K.more(S(x, 'd'), 14.5) : '') + '</div>'; }).join('') : K.empty('لا توجد دروس منشورة حالياً')); }
    var ev = R.filter(function (x) { return x.k === 'ev' && K.same(child, S(x, 'n')); });
    if (!ev.length) return h + K.empty('ما في تقييمات من المدرسين بعد');
    var vs = ev.map(function (x) { return +x.lv; }).filter(function (n) { return n >= 1 && n <= 5; }), avg = vs.length ? Math.round(vs.reduce(function (s, n) { return s + n; }, 0) / vs.length) : 0, l = lvOf(avg);
    h += '<div class="gl"><div class="t14 c2">المستوى العام</div><div class="b8" style="font-size:22px;color:' + (l ? l[2] : 'var(--tx)') + '">' + (l ? l[1] : '—') + '  ' + '⭐'.repeat(Math.max(0, Math.min(5, avg))) + '</div></div>';
    return h + ev.map(function (x) { var y = lvOf(x.lv); return '<div class="gl" style="padding:12px"><div class="b8" style="font-size:15.5px;color:' + (y ? y[2] : 'var(--tx)') + '">' + esc((S(x, 's') || 'تقييم') + ' · ' + (y ? y[1] : '')) + '</div><div class="c2 b6" style="font-size:12.5px">' + esc('الأستاذ ' + S(x, 'by') + (S(x, 'nt') ? ' · ' + S(x, 'nt') : '') + ' · ' + K.ago(+x.ts)) + '</div></div>'; }).join('');
  }
  V.kid = function (a, b) {
    var child = K.who(a), g = a.grade;
    if (a.role === 'parent') { var st = (K.Store.school ? K.Store.school.students : []).filter(function (s) { return K.sameStudentName(s.name, a.child); })[0]; if (st) g = st.grade; }
    return K.head('تفاصيل الطالب', '', b) + kidHtml(child, g);
  };
  V.ad_level = function (a, b) {
    if (!U.l_g) U.l_g = K.stageGrades(a)[0];
    if (U.l_st) return '<div class="row"><button class="circ gbtn tap" style="width:44px;height:44px" data-do="set|l_st=">' + I('back') + '</button></div><div class="h1">تفاصيل الطالب</div>' + kidHtml(U.l_st, U.l_g);
    return K.head('مستوى الطلاب', 'اختر الطالب حتى تشوف مستواه', b) + '<div class="gl col" style="gap:10px"><div class="t14 b7 c2">الصف</div>' + K.ugp('l_g', K.stageGrades(a)) + K.selF('اختر الطالب', false, 'user', 'lst') + '</div>';
  };
  DO.lst = function () { K.pick('طلاب ' + K.gradeName(U.l_g), K.studentsOf(U.l_g), '', function (v) { U.l_st = v; U.kt = 'today'; r(); }); };

  /* ===================== إنشاء قناة مادة (نفس MakeChannelPage) ===================== */
  V.mkch = function (a, b) {
    if (U.k_cn == null) U.k_cn = (a.subject || '') + (a.grade ? ' - ' + K.gradeName(a.grade) : '');
    var own = K.Store.recs.filter(function (x) { return x.k === 'ch' && S(x, 'o') === K.uid(a); });
    return K.head('إنشاء قناة مادة', 'قناة لطلابك تنشر بيها الواجبات والصور', b) + '<div class="gl col" style="gap:10px"><div class="row tap" data-do="kimg">' + (U.k_img ? K.av(U.k_img, 64) : K.av('', 64)) + '<div class="t14 c2 b6">اضغط على الصورة لاختيار صورة القناة</div></div>' +
      K.uf('k_cn', 'اسم القناة', 'channel', '', ' maxlength="40"') + K.uf('k_cd', 'وصف القناة', 'info', '', ' maxlength="160"') + K.uf('k_s', 'رابط القناة (حروف إنكليزية) c.m/', 'id', '', ' maxlength="30" dir="ltr"') + K.umsg() + K.ubtn('إنشاء القناة', 'ksave') + '</div>' +
      (own.length ? '<div class="t18 b8">قنواتي</div>' + K.listCard(own.map(function (ch) { return { t: S(ch, 'cn'), img: S(ch, 'img'), s: K.cnt(ch.m ? Object.keys(ch.m).length : 0, 'مشترك', 'مشتركين'), go: 'chan:' + ch.id }; })) : '');
  };
  DO.kimg = function () { K.pickImg(300, 80).then(function (l) { if (l[0]) { U.k_img = l[0]; r(); } }); };
  DO.ksave = function () {
    var a = K.Store.acc, cn = String(U.k_cn || '').trim(), slug = String(U.k_s || '').toLowerCase().replace(/[^a-z0-9_]/g, '').slice(0, 30);
    if (!cn) { U.msg = 'اكتب اسم القناة'; r(); return; }
    if (slug.length < 3) { U.msg = 'اكتب رابط القناة (3 حروف إنكليزية على الأقل)'; r(); return; }
    if (K.Store.recs.some(function (x) { return x.k === 'ch' && S(x, 's') === slug; })) { U.msg = 'هذا الرابط مستخدم، اختر غيره'; r(); return; }
    var id = Date.now(), m = {}; m['u' + K.okKey(K.uid(a))] = K.uid(a);
    var j = { id: id, k: 'ch', ts: id, cn: cn, cd: String(U.k_cd || '').trim(), s: slug, o: K.uid(a), on: a.name, sj: a.subject || '', gr: String(a.grade || '').slice(0, 1), m: m }; if (U.k_img) j.img = U.k_img;
    K.busy(K.addRec(j), function (ok) { if (ok) { K.Nav.stack.pop(); K.go('chan:' + id); } else U.msg = 'ما انحفظت، تأكد من الإنترنت'; });
  };

  /* ===================== الدعم (نفس SupportPage) ===================== */
  V.support = function (a, b) {
    return K.head('الدعم', 'تواصل ويانا', b) + K.listCard([{ t: 'مراسلة الدعم', ic: 'chat', ti: 0, s: 'مشكلة بالتطبيق أو بحسابك', go: esc(K.chat.rk('dsup_' + K.uid(a), 'الدعم')) },
      { t: 'صفحة المدرسة (فيسبوك)', ic: 'school', ti: 1, act: 'url:https://www.facebook.com/share/1CUhXi7Ktz/' }, { t: 'حساب التيك توك', ic: 'star', ti: 2, act: 'url:https://www.tiktok.com/@alfarabyhs?_r=1&_t=ZS-9Aox0sbicBZ' }, { t: 'حساب المعاونة (واتساب)', ic: 'phone', ti: 3, act: 'url:https://wa.me/9647800188441' }]);
  };

  /* ===================== محادثة الأصدقاء (نفس FriendsPage) ===================== */
  var fr = null, frFor = '';
  V.friends = function (a, b) {
    if (frFor !== K.uid(a)) { frFor = K.uid(a); fr = null; K.get('accounts', '?orderBy=%22grade%22&equalTo=%22' + a.grade + '%22').then(function (o) { return o !== undefined ? o : K.get('accounts', '', 30000); }).then(function (o) { fr = o === undefined ? 'fail' : Object.keys(o || {}).map(function (k) { return o[k]; }).filter(function (x) { return x && x.role === 'student' && !x.kicked && S(x, 'grade') === a.grade && (x.createdAt != null ? String(x.createdAt) : S(x, 'name')) !== K.uid(a); }).sort(function (x, y) { return S(x, 'name') < S(y, 'name') ? -1 : 1; }); r(); }); }
    var h = K.head('محادثة الأصدقاء', 'أصدقاؤك في ' + K.gradeName(a.grade) + ' فقط', b);
    if (fr === 'fail') return h + '<div class="gl ctr col" style="gap:10px"><div class="t15 c2">ما گدرنا نحمّل، تأكد من الإنترنت</div><button class="prim" data-do="frretry">إعادة المحاولة</button></div>';
    if (!fr) return h + K.empty('جاري التحميل...');
    if (!fr.length) return h + K.empty('ما في طلاب مسجّلين بصفك بعد');
    var l = fr.filter(function (x) { return !U.q || S(x, 'name').indexOf(String(U.q).trim()) > -1; });
    return h + (fr.length > 6 ? K.uf('q', 'ابحث بالاسم', 'user', '', ' data-live') : '') + K.listCard(l.map(function (s, i) { var other = s.createdAt != null ? String(s.createdAt) : S(s, 'name'); return { t: S(s, 'name'), ic: 'user', ti: i, s: K.gradeName(S(s, 'grade')), go: esc(K.chat.rk(K.chat.dmKey(a, other), S(s, 'name'))) }; }));
  };
  DO.frretry = function () { frFor = ''; r(); };

  /* ===================== الأسئلة الوزارية (نفس MinistryPage / MinistryView) ===================== */
  var minL = null, minLoading = false, minPages = {};
  function loadMin() { if (minL || minLoading) return; minLoading = true; K.get('ministry').then(function (o) { minLoading = false; minL = Object.keys(o || {}).map(function (k) { var x = o[k]; return x && typeof x === 'object' ? { key: k, o: x } : null; }).filter(Boolean).sort(function (x, y) { return (+y.o.ts || 0) - (+x.o.ts || 0); }); r(); }); }
  V.ministry = function (a, b) {
    loadMin(); var h = K.head('الأسئلة الوزارية', K.gradeName(a.grade), b);
    if (!minL) return h + K.empty('جاري التحميل...');
    var l = minL.filter(function (m) { var gr = K.list(m.o.gr).map(String); return a.role === 'teacher' || a.role === 'admin' || !gr.length || gr.some(function (g) { return K.gradeEq(a.grade, g) || g === a.grade; }); });
    if (!l.length) return h + K.empty('لا توجد أسئلة وزارية منشورة لصفك بعد');
    return h + K.listCard(l.map(function (m, i) { return { t: S(m.o, 't') || 'أسئلة وزارية', ic: 'book', ti: i, s: [S(m.o, 's'), S(m.o, 'by'), K.list(m.o.pg).length + ' صفحة'].filter(Boolean).join(' · '), go: 'min:' + esc(m.key) }; }));
  };
  V.min = function (a, b, key) {
    loadMin(); var m = minL ? minL.filter(function (x) { return x.key === key; })[0] : null, n = m ? K.list(m.o.pg).length : -1, P = minPages[key] || (minPages[key] = []);
    var h = K.head(m ? S(m.o, 't') || 'أسئلة وزارية' : 'أسئلة وزارية', n > 0 ? n + ' صفحة' : '', b);
    if (!m) return h + K.empty(minL ? 'لا توجد صفحات' : 'جاري التحميل...');
    if (!n) return h + K.empty('لا توجد صفحات');
    if (!P.busy && P.length < n) { P.busy = true; (function next(i) { if (i >= n) { P.busy = false; return; } K.get('ministry_img/' + key + '/' + i).then(function (o) { P[i] = o && o.d ? String(o.d) : ''; r(); next(i + 1); }); })(P.length); }
    for (var i = 0; i < P.length; i++) h += '<div class="gl" style="padding:0;overflow:hidden">' + (P[i] ? '<img src="' + esc(P[i]) + '" data-img="' + esc(P[i]) + '" style="width:100%;display:block" alt="صورة">' : '<div class="t14 c2" style="padding:16px">تعذّر تحميل الصفحة ' + (i + 1) + '</div>') + '</div>';
    if (P.length < n) h += K.empty('جاري تحميل الصفحات ' + (P.length + 1) + ' من ' + n + '...');
    return h;
  };

  /* ===================== الملازم (نفس HandoutsPage / HandoutView) ===================== */
  var CATS = ['ملزمة منهجية', 'ملزمة اختبارات', 'ملزمة مراجعة', 'أسئلة وزارية', 'أخرى'], hds = null, hdLoading = false, hdBlobs = {};
  function loadHd(force) { if ((hds && !force) || hdLoading) return; hdLoading = true; K.get('handouts', '', 30000).then(function (o) { hdLoading = false; if (o === undefined) { if (!hds) hds = 'fail'; r(); return; } hds = Object.keys(o || {}).map(function (k) { return o[k]; }).filter(function (x) { return x && x.id; }).sort(function (x, y) { return (+y.upd || 0) - (+x.upd || 0); }); r(); }); }
  function canEdit(a, h) { return a.role === 'admin' || (a.role === 'teacher' && (String(h.by) === K.uid(a) || (S(h, 'byName') && S(h, 'byName') === a.name))); }
  function rates(h) { var o = h.rat || {}; return Object.keys(o).map(function (k) { return +o[k]; }).filter(function (n) { return n >= 1 && n <= 5; }); }
  function mb(n) { return n > 0 ? (n / 1048576).toFixed(1) + ' MB' : ''; }
  V.handouts = function (a, b) {
    loadHd(); var mgr = a.role === 'admin' || a.role === 'teacher', h = K.head('الملازم', 'ملازم الثالث متوسط', b) + (mgr ? K.addBtn('إضافة ملزمة', 'hform') : '') + K.umsg();
    if (hds === 'fail') return h + '<div class="gl ctr col" style="gap:10px"><div class="t15 c2">ما گدرنا نحمّل، تأكد من الإنترنت</div><button class="prim" data-do="hdre">إعادة المحاولة</button></div>';
    if (!hds) return h + K.empty('جاري التحميل...');
    var cats = CATS.filter(function (c) { return hds.some(function (x) { return S(x, 'cat') === c; }); });
    if (cats.length > 1) h += '<div class="chips">' + K.chipB('الكل', 'set|hc=', !U.hc) + cats.map(function (c) { return K.chipB(c, 'set|hc=' + c, U.hc === c); }).join('') + '</div>';
    var l = hds.filter(function (x) { return !U.hc || S(x, 'cat') === U.hc; });
    if (!l.length) return h + K.empty('لا توجد ملازم بعد');
    return h + l.map(function (x) {
      var rs = rates(x), avg = rs.length ? (rs.reduce(function (s, n) { return s + n; }, 0) / rs.length).toFixed(1) : '';
      return '<div class="gl" style="padding:12px"><div class="row tap" data-go="hd:' + esc(x.id) + '">' + (S(x, 'cover') ? '<img src="' + esc(S(x, 'cover')) + '" style="width:64px;height:86px;object-fit:cover;border-radius:10px;background:#fff;flex:none" alt="">' : K.bd('file', 3, 64)) +
        '<div class="f1"><div class="t16 b8">' + esc(S(x, 'name')) + '</div><div class="t13 c2">' + esc([S(x, 'cat'), S(x, 'teacher') ? 'إعداد: ' + S(x, 'teacher') : ''].filter(Boolean).join(' · ')) + '</div><div class="c3 b6" style="font-size:12.5px">' + esc([+x.pages ? x.pages + ' صفحة' : '', mb(+x.size), avg ? '⭐ ' + avg : ''].filter(Boolean).join(' · ')) + '</div></div></div>' +
        (canEdit(a, x) ? '<div class="row" style="justify-content:flex-end;gap:4px"><span class="t13 b8 ca tap" style="padding:6px" data-do="hform|' + esc(x.id) + '">تعديل</span>' + K.delIc('h' + x.id, 'hdel|' + esc(x.id)) + '</div>' : '') + '</div>';
    }).join('');
  };
  DO.hdre = function () { hds = null; loadHd(true); r(); };
  DO.hdel = function (id) { U.ask = ''; K.put('handouts/' + id, null).then(function (ok) { if (ok) { K.put('handout_files/' + id, null); hds = hds.filter(function (x) { return x.id !== id; }); } U.msg = ok ? 'تم حذف الملزمة' : 'تعذّر الحذف'; r(); }); };
  DO.hform = function (id) {
    var old = id ? hds.filter(function (x) { return x.id === id; })[0] : null;
    U.h_old = id || ''; U.h_name = old ? S(old, 'name') : ''; U.h_t = old ? S(old, 'teacher') : ''; U.h_cat = old ? S(old, 'cat') || CATS[0] : CATS[0]; U.h_file = null; U.fmsg = ''; U.h_prog = '';
    K.openSheet(function () {
      return title(U.h_old ? 'تعديل الملزمة' : 'إضافة ملزمة') + K.uf('h_name', 'اسم الملزمة', 'file') + K.uf('h_t', 'اسم المدرّس (إعداد)', 'teacher') + '<div class="t14 b7 c2">النوع</div>' + K.cf('h_cat', CATS.map(function (c) { return [c, c]; }), U.h_cat) +
        '<div>' + K.chipB(U.h_file ? '📄 ' + U.h_file.name + ' · ' + mb(U.h_file.size) : (U.h_old ? 'تحديث ملف PDF (اختياري)' : '+ اختيار ملف PDF'), 'hpick') + '</div>' + (U.h_prog ? '<div class="t13 b7 c2">' + esc(U.h_prog) + '</div>' : '') + fm() + K.ubtn(U.h_old ? 'حفظ' : 'رفع الملزمة', 'hsave');
    });
  };
  DO.hpick = function () { var i = D.createElement('input'); i.type = 'file'; i.accept = 'application/pdf,.pdf'; i.onchange = function () { var f = i.files && i.files[0]; if (!f) return; if (f.size > 300 * 1048576) { U.fmsg = 'حجم الملف أكبر من 300 ميغا'; r(); return; } U.h_file = f; U.fmsg = ''; r(); }; i.click(); };
  function b64(buf) { var s = '', u = new Uint8Array(buf), n = 0x8000; for (var i = 0; i < u.length; i += n) s += String.fromCharCode.apply(null, u.subarray(i, i + n)); return btoa(s); }
  function pdfPages(buf) { try { var t = new TextDecoder('latin1').decode(new Uint8Array(buf)), m = t.match(/\/Type\s*\/Page[^s]/g); return m ? m.length : 0; } catch (e) { return 0; } }
  DO.hsave = function () {
    var a = K.Store.acc, name = String(U.h_name || '').trim(), teacher = String(U.h_t || '').trim(), cat = U.h_cat, old = U.h_old ? hds.filter(function (x) { return x.id === U.h_old; })[0] : null, f = U.h_file;
    if (!name) { U.fmsg = 'اكتب اسم الملزمة'; r(); return; }
    if (!old && !f) { U.fmsg = 'اختر ملف PDF'; r(); return; }
    var job;
    if (!f) job = Promise.all([K.put('handouts/' + old.id + '/name', name), K.put('handouts/' + old.id + '/teacher', teacher), K.put('handouts/' + old.id + '/cat', cat)]).then(function (x) { return x.every(Boolean) ? null : 'ما انحفظ'; });
    else job = f.arrayBuffer().then(function (buf) {
      var pages = pdfPages(buf); if (!pages && !/^%PDF/.test(new TextDecoder('latin1').decode(new Uint8Array(buf.slice(0, 5))))) return 'الملف ليس PDF صالح';
      var id = old ? old.id : 'h' + Date.now(), CH = 1048576, n = Math.ceil(buf.byteLength / CH), i = 0;
      function next() {
        if (i >= n) return Promise.resolve(true);
        U.h_prog = 'جاري الرفع ' + Math.round(i * 100 / n) + '% ... لا تغلق الصفحة'; r();
        return K.put('handout_files/' + id + '/c' + i, b64(buf.slice(i * CH, (i + 1) * CH))).then(function (ok) { if (!ok) return false; i++; return next(); });
      }
      return next().then(function (ok) {
        if (!ok) { if (!old) K.put('handout_files/' + id, null); return 'تعذّر الرفع، تأكد من الإنترنت'; }
        var now = Date.now(), meta;
        if (old) { for (var j = n; j < (+old.chunks || 0); j++) K.put('handout_files/' + id + '/c' + j, null); meta = JSON.parse(JSON.stringify(old)); meta.chunks = n; meta.pages = pages; meta.size = buf.byteLength; meta.upd = now; meta.fv = now; meta.name = name; meta.teacher = teacher; meta.cat = cat; }
        else meta = { id: id, name: name, teacher: teacher, cat: cat, grade: '3', upd: now, fv: now, cover: '', pages: pages, size: buf.byteLength, chunks: n, by: K.uid(a), byName: a.name };
        return K.put('handouts/' + id, meta).then(function (ok2) {
          if (!ok2) return 'تعذّر حفظ معلومات الملزمة';
          if (!old) K.addRec({ id: now, k: 'imp', ts: now, title: '📚 ملزمة جديدة', body: name + (teacher ? ' — إعداد: ' + teacher : ''), from: a.name, role: a.role, uid: K.uid(a), hd: id });
          delete hdBlobs[id]; return null;
        });
      });
    });
    K.busy(job, function (e) { U.h_prog = ''; if (e) U.fmsg = e; else { K.closeSheet(); U.msg = old ? 'تم حفظ الملزمة' : 'تم رفع الملزمة'; hds = null; loadHd(true); } });
  };
  V.hd = function (a, b, id) {
    loadHd(); var x = hds && hds !== 'fail' ? hds.filter(function (y) { return y.id === id; })[0] : null;
    var h = K.head(x ? S(x, 'name') : 'الملزمة', x ? [S(x, 'cat'), S(x, 'teacher') ? 'إعداد: ' + S(x, 'teacher') : ''].filter(Boolean).join(' · ') : '', b);
    if (!x) return h + K.empty(hds ? 'الملزمة غير موجودة' : 'جاري التحميل...');
    var my = (x.rat || {})['u' + K.okKey(K.uid(a))] || 0;
    h += '<div class="gl row" style="gap:4px"><span class="t14 b7 c2">قيّم الملزمة:</span>' + [1, 2, 3, 4, 5].map(function (n) { return '<span class="tap" style="font-size:24px;opacity:' + (n <= my ? 1 : .3) + '" data-do="hrate|' + esc(id) + '|' + n + '">⭐</span>'; }).join('') + '</div>';
    var bl = hdBlobs[id];
    if (bl && bl.url) return h + '<a class="prim" style="display:grid;place-items:center;text-decoration:none" href="' + bl.url + '" target="_blank" rel="noopener">📖 فتح الملزمة</a><iframe src="' + bl.url + '" style="width:100%;height:75vh;border:0;border-radius:18px;background:#fff" title="الملزمة"></iframe>';
    if (bl && bl.err) return h + '<div class="msg">' + esc(bl.err) + '</div><button class="prim" data-do="hdl|' + esc(id) + '">إعادة المحاولة</button>';
    if (bl) return h + '<div class="gl ctr col" style="gap:6px"><div class="t16 b8">جاري تنزيل الملزمة ' + bl.p + '%</div><div class="t13 c2">لا تطلع من الصفحة</div></div>';
    return h + '<button class="prim" data-do="hdl|' + esc(id) + '">📥 تنزيل وفتح الملزمة' + (+x.size ? ' (' + mb(+x.size) + ')' : '') + '</button>';
  };
  DO.hrate = function (arg) { var p = arg.split('|'), a = K.Store.acc, x = hds.filter(function (y) { return y.id === p[0]; })[0]; if (!x) return; x.rat = x.rat || {}; x.rat['u' + K.okKey(K.uid(a))] = +p[1]; r(); K.put('handouts/' + p[0] + '/rat/u' + K.okKey(K.uid(a)), +p[1]); };
  DO.hdl = function (id) {
    var x = hds.filter(function (y) { return y.id === id; })[0]; if (!x) return; var n = +x.chunks || 0, parts = [], st = hdBlobs[id] = { p: 0 }; r();
    (function next(i, tries) {
      if (i >= n) { st.url = URL.createObjectURL(new Blob(parts, { type: 'application/pdf' })); r(); return; }
      K.get('handout_files/' + id + '/c' + i, '', 60000).then(function (s) {
        if (typeof s !== 'string' || s.length < 3) { if (tries < 3) return next(i, tries + 1); st.err = 'تعذّر التنزيل، تأكد من الإنترنت'; delete st.p; r(); return; }
        var bin = atob(s), u = new Uint8Array(bin.length); for (var j = 0; j < bin.length; j++) u[j] = bin.charCodeAt(j); parts.push(u);
        st.p = Math.round((i + 1) * 100 / n); r(); next(i + 1, 0);
      });
    })(0, 0);
  };

  /* ===================== التفاعل والتعليقات على منشورات المدرسة (نفس SchoolPost / PostComments) ===================== */
  function myKey(a) { return 'u' + K.okKey(K.uid(a)); }
  DO.like = function (id, el, pickV) {
    var a = K.Store.acc, x = K.recById(id); if (!x) return; var k = myKey(a); x.likes = x.likes || {};
    var cur = x.likes[k] != null ? +x.likes[k] : -1, nv = pickV != null ? (cur === pickV ? null : pickV) : (cur >= 0 ? null : 0);
    if (nv == null) delete x.likes[k]; else x.likes[k] = nv; r();
    K.setRec(id, 'likes/' + k, nv).then(function (ok) { if (!ok) K.toast('ما انحفظ التفاعل'); });
  };
  DO.react = function (id) { var EM = ['👍', '❤️', '😆', '😢', '😡']; K.openSheet(function () { return title('تفاعل') + '<div class="row" style="justify-content:space-around;font-size:38px">' + EM.map(function (e, i) { return '<span class="tap" data-do="react2|' + id + '|' + i + '">' + e + '</span>'; }).join('') + '</div>'; }); };
  DO.react2 = function (arg) { var p = arg.split('|'); K.closeSheet(); DO.like(p[0], null, +p[1]); };
  D.addEventListener('contextmenu', function (e) { var t = e.target.closest('[data-like]'); if (t && K.Store.acc) { e.preventDefault(); DO.react(t.dataset.like); } });
  function cmList(x) { return K.objs(x.comments).sort(function (p, q) { return (+p.ts || 0) - (+q.ts || 0); }); }
  DO.cm = function (id) {
    var a = K.Store.acc; U.cid = id; U.cmt = ''; U.crp = ''; U.fmsg = '';
    K.openSheet(function () {
      var x = K.recById(U.cid); if (!x) return ''; var admin = a.role === 'admin', l = cmList(x), rpx = U.crp ? l.filter(function (c) { return String(c.id) === U.crp; })[0] : null;
      function one(c, reply, parent) {
        var del = String(c.u) === K.uid(a) || admin;
        return '<div class="row" style="align-items:flex-start;gap:8px;' + (reply ? 'padding-right:40px' : '') + '">' + (+c.a === 1 ? K.av('', 34) : K.chat.uav(S(c, 'n'), 34)) + '<div class="f1"><div style="border-radius:18px;background:var(--field);padding:8px 12px;display:inline-block;max-width:100%"><div class="t13 b8 ca">' + esc(S(c, 'n')) + (+c.a === 1 ? ' ✔️' : '') + '</div>' + (S(c, 'to') ? '<div class="c3 b7" style="font-size:11.5px">رداً على ' + esc(S(c, 'to')) + '</div>' : '') + '<div class="t15 b6" style="white-space:pre-wrap">' + esc(S(c, 't')) + '</div></div>' +
          '<div class="row" style="gap:0"><span class="c3 b6" style="font-size:11.5px;padding:6px">' + K.ago(+c.ts) + '</span>' + (!reply ? '<span class="c2 b8 tap" style="font-size:12.5px;padding:6px" data-do="set|crp=' + c.id + '">رد</span>' : '') + (del ? '<span class="red b8 tap" style="font-size:12.5px;padding:6px" data-do="cdel2|' + c.id + '|' + (parent ? parent.id : '') + '">حذف</span>' : '') + '</div></div></div>';
      }
      var h = title('التعليقات') + (!l.length ? '<div class="t14 c2">لا توجد تعليقات، كن أول من يعلّق</div>' : '') + l.map(function (c) { return one(c, false, null) + K.objs(c.rp).sort(function (p, q) { return (+p.ts || 0) - (+q.ts || 0); }).map(function (y) { return one(y, true, c); }).join(''); }).join('');
      if (rpx) h += '<div class="row"><div class="f1 t13 b7 ca">رداً على ' + esc(S(rpx, 'n')) + '</div><span class="t13 b7 c2 tap" style="padding:6px" data-do="set|crp=">إلغاء ✕</span></div>';
      return h + K.uf('cmt', rpx ? 'اكتب ردّك...' : 'اكتب تعليقاً...', 'chat') + fm() + K.ubtn('إرسال', 'csend2');
    });
  };
  DO.csend2 = function () {
    var a = K.Store.acc, x = K.recById(U.cid), t = String(U.cmt || '').trim(); if (!x || !t) return;
    var admin = a.role === 'admin', id = Date.now(), o = { id: id, u: K.uid(a), n: admin ? (K.Store.school ? K.Store.school.name : 'الإدارة') : a.name, t: t, ts: id, a: admin ? 1 : 0 };
    var parent = U.crp ? cmList(x).filter(function (c) { return String(c.id) === U.crp; })[0] : null; if (parent) o.to = S(parent, 'n');
    var path = parent ? 'comments/c' + parent.id + '/rp/c' + id : 'comments/c' + id;
    U.cmt = ''; U.crp = '';
    K.busy(K.setRec(x.id, path, o), function (ok) {
      if (!ok) { U.cmt = t; U.fmsg = 'ما انرسل التعليق'; return; } U.fmsg = '';
      x.comments = x.comments && typeof x.comments === 'object' && !Array.isArray(x.comments) ? x.comments : {};
      if (parent) { var pk = 'c' + parent.id; x.comments[pk] = x.comments[pk] || parent; x.comments[pk].rp = x.comments[pk].rp || {}; x.comments[pk].rp['c' + id] = o; } else x.comments['c' + id] = o;
    });
  };
  DO.cdel2 = function (arg) {
    var p = arg.split('|'), x = K.recById(U.cid); if (!x) return; var path = p[1] ? 'comments/c' + p[1] + '/rp/c' + p[0] : 'comments/c' + p[0];
    K.setRec(x.id, path, null).then(function (ok) { if (!ok) return; if (p[1]) { var par = x.comments && x.comments['c' + p[1]]; if (par && par.rp) delete par.rp['c' + p[0]]; } else if (x.comments) delete x.comments['c' + p[0]]; r(); });
  };

  /* ===================== القناة (نفس ChannelPage): الانضمام، النشر، التفاعل، التعليقات ===================== */
  var RX = ['👍', '❤️', '🔥', '😂', '😮', '😢', '🎉', '👏'];
  var baseChan = V.chan;
  V.chan = function (a, b, id) {
    var ch = K.Store.recs.filter(function (x) { return String(x.id) === String(id) && x.k === 'ch'; })[0];
    var h = baseChan(a, b, id); if (!ch) return h;
    var k = myKey(a), owner = S(ch, 'o') === K.uid(a) || a.role === 'admin', member = K.isMember(ch, a) || K.isSys(ch) || (a.role === 'student' && a.grade && S(ch, 'gr') === a.grade) || owner;
    var noRx = S(ch, 'nr') === '1', noCm = S(ch, 'nc') === '1', paused = S(ch, 'ps') === '1';
    var bar = '';
    if (!member) bar = '<div style="padding:0 16px 10px"><button class="prim" data-do="chjoin|' + esc(id) + '">الانضمام للقناة</button></div>';
    else if (owner && !paused) bar = '<div style="padding:0 12px 10px"><div class="gl col" style="gap:8px;padding:12px">' + K.ua('cpt', 'اكتب منشوراً للقناة...', 2) + (U.cpimg ? '<img src="' + esc(U.cpimg) + '" style="width:100%;max-height:220px;object-fit:cover;border-radius:14px">' : '') + '<div class="row" style="gap:8px">' + K.chipB(U.cpimg ? 'تغيير الصورة' : '+ صورة', 'cpimg') + '<div class="f1"></div><button class="minib accb" data-do="cppub|' + esc(id) + '">' + (U.busy ? '...' : 'نشر') + '</button></div>' + (U.msg ? '<div class="msg">' + esc(U.msg) + '</div>' : '') + '</div></div>';
    h = h.replace('<div class="seg">', bar + '<div class="seg">');
    // ربط كل منشور بأزرار التفاعل والتعليق
    var posts = K.Store.recs.filter(function (x) { return x.k === 'cp' && S(x, 'ch') === String(id); });
    if (K.chanTabVal() === 0) {
      posts.slice(0, 40).forEach(function (p) {
        var rx = p.rx || {}, mine = rx[k], nc = K.Store.recs.filter(function (c) { return c.k === 'cc' && S(c, 'cp') === String(p.id) && S(c, 'ch') === String(id); }).length;
        var add = '<div style="padding:0 14px 10px">' + (!noRx ? '<div class="chips" style="gap:4px">' + RX.map(function (e, i) { var n = Object.keys(rx).filter(function (q) { return +rx[q] === i; }).length; return '<span class="chip ' + (mine != null && +mine === i ? 'on' : 'gbtn') + '" style="padding:4px 10px"' + (member ? ' data-do="crx|' + p.id + '|' + i + '"' : '') + '>' + e + (n ? ' ' + n : '') + '</span>'; }).join('') + '</div>' : '') +
          '<div class="row c3 b6" style="font-size:12.5px;gap:6px;margin-top:6px">' + I('eye', 'width:16px;height:16px') + K.cnt(p.vw ? Object.keys(p.vw).length : 0, 'مشاهدة', 'مشاهدات') + (nc ? ' · ' + K.cnt(nc, 'تعليق', 'تعليقات') : '') + '<span class="f1"></span>' + (!noCm ? '<span class="b8 ca tap" data-do="ccm|' + p.id + '">تعليق</span>' : '') + (owner ? K.delIc('r' + p.id, 'rdel|' + p.id) : '') + '</div></div>';
        h = h.replace('<!--cp' + p.id + '-->', add);
      });
    }
    // تسجيل مشاهدة
    var unseen = posts.filter(function (p) { return !(p.vw && p.vw[k]); }).slice(0, 15);
    if (unseen.length && member) unseen.forEach(function (p) { p.vw = p.vw || {}; p.vw[k] = 1; K.setRec(p.id, 'vw/' + k, 1); });
    return h;
  };
  V.chan.flat = true;
  DO.chjoin = function (id) { var a = K.Store.acc, ch = K.recById(id), k = myKey(a); K.setRec(id, 'm/' + k, K.uid(a)).then(function (ok) { if (ok && ch) { ch.m = ch.m || {}; ch.m[k] = K.uid(a); r(); } else K.toast('تعذّر الانضمام'); }); };
  DO.cpimg = function () { K.pickImg(1280, 80).then(function (l) { if (l[0]) { U.cpimg = l[0]; r(); } }); };
  DO.cppub = function (id) {
    var t = String(U.cpt || '').trim(), im = U.cpimg || ''; if (!t && !im) return;
    var ch = K.recById(id), pid = Date.now(), j = { id: pid, k: 'cp', ch: ch ? ch.id : id, ts: pid, t: t }; if (im) j.img = im;
    K.busy(K.addRec(j), function (ok) { if (ok) { U.cpt = ''; U.cpimg = ''; U.msg = ''; } else U.msg = 'ما انتشر المنشور، حاول مرة ثانية'; });
  };
  DO.crx = function (arg) { var p = arg.split('|'), a = K.Store.acc, x = K.recById(p[0]), k = myKey(a); if (!x) return; x.rx = x.rx || {}; var nv = x.rx[k] != null && +x.rx[k] === +p[1] ? null : +p[1]; if (nv == null) delete x.rx[k]; else x.rx[k] = nv; r(); K.setRec(p[0], 'rx/' + k, nv).then(function (ok) { if (!ok) K.toast('ما انحفظ التفاعل'); }); };
  DO.ccm = function (pid) {
    var a = K.Store.acc; U.ccp = pid; U.cct = ''; U.fmsg = '';
    K.openSheet(function () {
      var p = K.recById(U.ccp); if (!p) return ''; var ch = K.recById(S(p, 'ch')), owner = ch && (S(ch, 'o') === K.uid(a) || a.role === 'admin');
      var l = K.Store.recs.filter(function (c) { return c.k === 'cc' && S(c, 'cp') === String(p.id); }).sort(function (x, y) { return (+x.ts || 0) - (+y.ts || 0); });
      return title('التعليقات') + (!l.length ? '<div class="t14 c2">لا توجد تعليقات بعد</div>' : '') + l.map(function (c) { return '<div class="row" style="align-items:flex-start;gap:8px">' + K.chat.uav(S(c, 'n'), 34) + '<div class="f1"><div style="border-radius:18px;background:var(--field);padding:8px 12px"><div class="t13 b8 ca">' + esc(S(c, 'n')) + esc({ teacher: ' · مدرّس', admin: ' · الإدارة', parent: ' · ولي أمر' }[S(c, 'ro')] || '') + '</div><div class="t15 b6" style="white-space:pre-wrap">' + esc(S(c, 't')) + '</div></div><div class="row" style="gap:0"><span class="c3 b6" style="font-size:11.5px;padding:6px">' + K.ago(+c.ts) + '</span>' + (S(c, 'u') === K.uid(a) || owner ? '<span class="red b8 tap" style="font-size:12.5px;padding:6px" data-do="rdel|' + c.id + '">حذف</span>' : '') + '</div></div></div>'; }).join('') +
        K.uf('cct', 'اكتب تعليقاً...', 'chat') + fm() + K.ubtn('إرسال', 'ccsend');
    });
  };
  DO.ccsend = function () {
    var a = K.Store.acc, p = K.recById(U.ccp), t = String(U.cct || '').trim(); if (!p || !t) return; var ch = K.recById(S(p, 'ch')), id = Date.now();
    U.cct = '';
    K.busy(K.addRec({ id: id, k: 'cc', ts: id, ch: ch ? ch.id : S(p, 'ch'), cp: p.id, cn: ch ? S(ch, 'cn') : '', n: a.name, ro: a.role, u: K.uid(a), to: ch ? S(ch, 'o') : '', t: t }), function (ok) { if (!ok) { U.cct = t; U.fmsg = 'ما انرسل التعليق'; } else U.fmsg = ''; });
  };

  /* ===================== المزيد حسب الدور (نفس MorePage) ===================== */
  V.more = function (a) {
    var h = K.head('المزيد', '', null) + '<div class="gl tap" data-go="account" style="padding:14px"><div class="row">' + (a.role === 'admin' ? K.av('', 54) : K.meAv(a, 54, 22)) + '<div class="f1"><div class="t17 b8 one">' + esc(a.name) + '</div><div class="c2 b6" style="font-size:13.5px">' + esc(K.roleName(a.role) + (a.grade ? ' · ' + K.gradeName(a.grade) : '')) + '</div></div>' + I('chev', 'color:var(--tx3);width:20px') + '</div></div>';
    var items;
    if (a.role === 'admin') items = [['لوحة الإدارة', 'shield', 'manage'], ['الإعلانات', 'mega', 'anns'], ['الملازم', 'file', 'handouts'], ['الأسئلة الوزارية', 'book', 'ministry'], ['بلاغات الطلبة', 'shield', 'reports']];
    else {
      items = [['الجدول الأسبوعي', 'cal', 'sched'], ['الغيابات', 'absent', 'absence']];
      if (a.role === 'teacher') items.push(['الدرجات', 'star', 'grades'], ['التحاضير', 'clip', 'plans'], ['تقييم الطلاب', 'badge', 'evals'], ['إنشاء قناة مادة', 'channel', 'mkch'], ['بلاغات الطلبة', 'shield', 'reports']);
      else items.push(['التحاضير', 'clip', 'plans'], ['تفاصيل الطالب', 'star', 'kid'], ['القنوات', 'channel', 'channels']);
      items.push(['الإعلانات', 'mega', 'anns'], ['الملازم', 'file', 'handouts'], ['الأسئلة الوزارية', 'book', 'ministry'], ['صفحة المدرسة', 'school', 'school']);
    }
    h += K.listCard(items.map(function (t, i) { return { t: t[0], ic: t[1], ti: i, go: t[2] }; }));
    if (a.role !== 'admin') h += K.listCard([{ t: 'أدوات مفيدة للطلبة', ic: 'book', ti: 4, s: 'المترجم', go: 'tools' }]);
    return h + K.listCard([{ t: 'الدعم', ic: 'phone', ti: 6, go: 'support' }, { t: 'الإعدادات', ic: 'gear', ti: 7, go: 'settings' }]);
  };
})();
