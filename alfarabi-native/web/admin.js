/* تعليم الفارابي — لوحة الإدارة بالموقع (نفس Admin.kt + Admin2.kt بتطبيق الأندرويد) */
(function () {
  'use strict';
  var K = window.AFW.K, V = K.V, DO = K.DO, U = K.U, S = K.S, I = K.I, esc = K.esc, render = K.render;
  function r() { K.render(); }
  function sg(a) { return K.stageGrades(a); }
  function stageLabel(a) { return a.stage === 'prep' ? 'القسم الإعدادي' : 'القسم المتوسط'; }
  function gEq(x, g) { return K.gradeEq(x, g) || String(x) === g; }
  function initG(a) { if (U.g == null || sg(a).indexOf(U.g) < 0) U.g = sg(a)[0]; return U.g; }
  function q(x) { return !U.q || K.norm(x).indexOf(K.norm(U.q)) > -1; }

  var ITEMS = [['الطلاب', 'users', 'ad_st'], ['المدرّسين', 'teacher', 'ad_te'], ['الحسابات النشطة والموقوفة', 'lock2', 'ad_status'],
    ['الجدول الأسبوعي', 'cal', 'ad_sched'], ['الإعلانات المدرسية', 'mega', 'ad_ann'], ['العطل والدوام', 'cal', 'ad_days'],
    ['درجات الامتحانات', 'star', 'ad_rec:g'], ['غيابات الطلبة', 'absent', 'ad_rec:a'], ['تحاضير الدروس', 'clip', 'ad_rec:lp'],
    ['الملازم', 'file', 'handouts'], ['الأسئلة الوزارية', 'book', 'ministry'], ['توثيق حسابات المدرسين', 'badge', 'ad_ver'],
    ['حسابات المستخدمين', 'id', 'ad_acc'], ['صفحة المدرسة', 'school', 'ad_page'], ['منشورات المدرسة', 'image', 'ad_posts'], ['الكروبات (الصورة والوصف والروابط)', 'users', 'ad_groups'],
    ['قنوات المواد', 'channel', 'ad_ch'], ['بلاغات الطلبة', 'shield', 'reports'], ['مستوى الطلاب', 'star', 'ad_level'], ['النسخة الاحتياطية', 'down', 'ad_backup'], ['بيانات دخول الإدارة', 'key', 'ad_pass']];

  function stageSwitch(a) {
    var cur = a.stage === 'prep' ? 'prep' : 'mid';
    return '<div class="sw">' + [['mid', 'القسم المتوسط'], ['prep', 'القسم الإعدادي']].map(function (x) { return '<button class="' + (cur === x[0] ? 'on' : '') + '" data-do="stage|' + x[0] + '">' + x[1] + '</button>'; }).join('') + '</div>';
  }
  DO.stage = function (k) { var a = K.Store.acc; if (a.stage === k) return; a.stage = k; K.ls('afw_acc', JSON.stringify(a)); K.ls('afw_stage', k === 'prep' ? 'prep' : 'mid'); U.g = null; r(); };

  /* ===================== الرئيسية ===================== */
  V.adminHome = function (a) {
    var s = K.Store.school, g = sg(a);
    var st = (s ? s.students : []).filter(function (x) { return g.some(function (y) { return K.gradeEq(x.grade, y); }); });
    var te = (s ? s.teachers : []).filter(function (x) { return g.some(function (y) { return K.gradeEq(x.grade, y); }); });
    var h = '<div class="row" style="padding-top:6px">' + K.bd('shield', 0, 46) + '<div class="f1"></div><button class="circ gbtn tap" data-go="anns">' + I('bell') + '</button></div>';
    h += '<div><div class="big">' + K.greet() + '</div><div class="big ca">إدارة المدرسة</div><div class="t15 c2">' + esc(K.today() + ' · ' + stageLabel(a)) + '</div></div>';
    h += stageSwitch(a);
    h += '<div class="st3">' + [[st.length, 'طالب', 'ad_st'], [te.length, 'مدرّس', 'ad_te'], [st.filter(K.stopped).length + te.filter(K.stopped).length, 'موقوف', 'ad_status']].map(function (x) { return '<div class="gl tap" data-go="' + x[2] + '"><div class="ca b8" style="font-size:26px;line-height:1.3">' + x[0] + '</div><div class="t14 b7 c2">' + x[1] + '</div></div>'; }).join('') + '</div>';
    g.forEach(function (gr) {
      var n = st.filter(function (x) { return K.gradeEq(x.grade, gr); }).length;
      h += '<div class="gl tap" style="padding:14px" data-go="room:' + gr + '"><div class="row">' + K.bd('users', +gr || 0, 40) + '<div class="f1"><div class="t16 b8">' + K.gradeName(gr) + '</div><div class="t13 c2">' + K.cnt(n, 'طالب', 'طلاب') + ' · كروب الصف</div></div>' + I('chev', 'color:var(--tx3);width:18px') + '</div></div>';
    });
    h += '<div class="t19 b8">اختصارات</div><div class="tiles">' + ITEMS.slice(0, 6).map(function (t, i) { return '<div class="gl tap" data-go="' + t[2] + '">' + K.bd(t[1], i) + '<div class="t15 b8">' + t[0] + '</div></div>'; }).join('') + '</div>';
    return h;
  };
  V.manage = function (a, b) {
    return K.head('لوحة الإدارة', stageLabel(a), b) + stageSwitch(a) + K.listCard(ITEMS.map(function (t, i) { return { t: t[0], ic: t[1], ti: i, go: t[2] }; }));
  };

  /* ===================== الطلاب والمدرّسين ===================== */
  function people(a, b, teachers) {
    var g = initG(a), s = K.Store.school;
    var all = (s ? (teachers ? s.teachers : s.students) : []).filter(function (x) { return gEq(x.grade, g); });
    var l = all.filter(function (x) { return q(x.name) || (U.q && x.accountId.indexOf(U.q.trim().toUpperCase()) > -1); }).sort(function (x, y) { return x.name < y.name ? -1 : 1; });
    var h = K.head(teachers ? 'المدرّسين' : 'الطلاب', K.gradeName(g), b) + K.ugp('g', sg(a)) + K.addBtn(teachers ? 'إضافة مدرّس' : 'إضافة طالب', 'person|' + (teachers ? 't' : 's')) +
      K.uf('q', 'ابحث بالاسم أو المعرّف', 'user', '', ' data-live') + K.umsg() + K.cnum(l.length);
    if (!l.length) h += K.empty(teachers ? 'لا يوجد مدرّسين بهذا الصف' : 'لا يوجد طلاب بهذا الصف');
    h += l.map(function (x) {
      return '<div class="gl" style="padding:12px"><div class="row"><div class="f1 tap" data-do="person|' + (teachers ? 't' : 's') + '|' + esc(x.accountId) + '"><div class="t16 b8">' + esc(x.name) + (K.stopped(x) ? '  ⛔' : '') + '</div><div class="t13 c2">' +
        esc([teachers ? x.subject : '', 'المعرّف: ' + x.accountId, !teachers ? 'كلمة السر: ' + x.password : ''].filter(Boolean).join(' · ')) + '</div></div>' + K.delIc('p' + x.accountId, 'pdel|' + (teachers ? 't' : 's') + '|' + esc(x.accountId)) + '</div></div>';
    }).join('');
    return h;
  }
  V.ad_st = function (a, b) { return people(a, b, false); };
  V.ad_te = function (a, b) { return people(a, b, true); };
  DO.pdel = function (arg) {
    var p = arg.split('|'), teachers = p[0] === 't', id = p[1], s = K.Store.school, x = (teachers ? s.teachers : s.students).filter(function (y) { return y.accountId === id; })[0];
    U.ask = '';
    K.editList(teachers ? 'school/teachers' : 'school/students', function (l) { for (var i = l.length - 1; i >= 0; i--) if (String(S(l[i], 'accountId')).toUpperCase() === id.toUpperCase() && (!x || K.norm(S(l[i], 'name')) === K.norm(x.name))) l.splice(i, 1); return null; })
      .then(function (e) { U.msg = e || 'تم الحذف'; r(); });
  };
  DO.person = function (arg) {
    var p = arg.split('|'), teachers = p[0] === 't', a = K.Store.acc, g = U.g, s = K.Store.school;
    var old = p[1] ? (teachers ? s.teachers : s.students).filter(function (y) { return y.accountId === p[1]; })[0] : null;
    U.f_old = old ? old.accountId : ''; U.f_name = old ? old.name : ''; U.f_sub = old && teachers ? old.subject : '';
    U.f_id = old ? old.accountId : (teachers ? K.newId('M', 4) : K.newId(K.PREFIX[g] || 'S', 3));
    U.f_pw = old && old.password ? old.password : K.digits(6); U.fmsg = '';
    K.openSheet(function () {
      return '<div class="t19 b8" style="font-size:21px">' + (old ? 'تعديل ' : 'إضافة ') + (teachers ? 'مدرّس' : 'طالب') + ' · ' + K.gradeName(g) + '</div>' +
        K.uf('f_name', teachers ? 'اسم المدرّس الثلاثي أو الرباعي' : 'اسم الطالب الثلاثي أو الرباعي', 'user') +
        (teachers ? K.selF(U.f_sub || 'المادة التي يدرّسها', !!U.f_sub, 'book', 'psub') : '') +
        K.uf('f_id', 'معرّف الحساب', 'id', '', ' style="text-transform:uppercase"') + (!teachers ? K.uf('f_pw', 'كلمة السر', 'lock') : '') +
        (U.fmsg ? '<div class="msg">' + esc(U.fmsg) + '</div>' : '') + K.ubtn(old ? 'حفظ التعديل' : 'إضافة', 'psave|' + (teachers ? 't' : 's'));
    });
  };
  DO.psub = function () { K.pick('مواد ' + K.gradeName(U.g), K.subjectsFor(U.g), U.f_sub, function (v) { U.f_sub = v; r(); }); };
  DO.psave = function (arg) {
    var teachers = arg === 't', g = U.g, oldId = U.f_old || '', n = String(U.f_name || '').trim().replace(/\s+/g, ' '), id = String(U.f_id || '').trim().toUpperCase(), pw = String(U.f_pw || '').trim(), sub = U.f_sub || '';
    var e = n.split(' ').length < 3 ? 'أدخل الاسم الثلاثي أو الرباعي.' : teachers && !sub ? 'اختر المادة الدراسية.' : !teachers && !/^[A-Z][A-Z0-9]{3,7}$/.test(id) ? 'المعرّف يبدأ بحرف إنجليزي كبير ويتكون من أحرف وأرقام إنجليزية.'
      : teachers && id !== oldId.toUpperCase() && !/^M[A-Z0-9]{3,7}$/.test(id) ? 'معرّف المدرّس يبدأ بحرف M.' : K.idTaken(id, oldId) ? 'معرّف الحساب مستخدم مسبقاً.' : !teachers && !pw ? 'اكتب كلمة السر.' : '';
    if (e) { U.fmsg = e; r(); return; }
    K.busy(K.editList(teachers ? 'school/teachers' : 'school/students', function (l) {
      var ix = -1; if (oldId) l.forEach(function (x, i) { if (String(S(x, 'accountId')).toUpperCase() === oldId.toUpperCase()) ix = i; });
      if (l.some(function (x, i) { return i !== ix && K.norm(S(x, 'name')) === K.norm(n) && S(x, 'grade') === g; })) return teachers ? 'هذا المدرّس موجود مسبقاً لهذا الصف.' : 'هذا الطالب مسجل مسبقاً في الصف نفسه.';
      var gi = +g, dep = gi <= 3 ? 'middle' : 'prep';
      if (ix >= 0) { var o = l[ix]; o.name = n; o.grade = gi; o.accountId = id; o.department = dep; if (teachers) o.subject = sub; else o.password = pw; }
      else { var nw = { name: n, grade: gi, accountId: id, status: 'active', createdAt: Date.now(), department: dep }; if (teachers) nw.subject = sub; else nw.password = pw; l.push(nw); }
      return null;
    }), function (err) {
      if (err) U.fmsg = err; else { K.closeSheet(); U.msg = (oldId ? 'تم حفظ التعديل: ' : 'تمت الإضافة: ') + n + ' · المعرّف ' + id + (!teachers ? ' · كلمة السر ' + pw : ''); }
    });
  };

  /* ===================== الحسابات النشطة / الموقوفة ===================== */
  V.ad_status = function (a, b) {
    var g = sg(a), s = K.Store.school || { students: [], teachers: [] }, active = U.act !== '0';
    var rows = s.students.map(function (x) { return [false, x]; }).concat(s.teachers.map(function (x) { return [true, x]; }))
      .filter(function (p) { return g.some(function (y) { return gEq(p[1].grade, y); }) && K.stopped(p[1]) !== active; })
      .filter(function (p) { return q(p[1].name) || (U.q && p[1].accountId.indexOf(U.q.trim().toUpperCase()) > -1); });
    var h = K.head('الحسابات', 'إيقاف أو إرجاع حسابات الطلاب والمدرّسين', b) + K.cf('act', [['1', 'النشطة'], ['0', 'الموقوفة']], active ? '1' : '0') + K.uf('q', 'ابحث بالاسم أو المعرّف', 'user', '', ' data-live') + K.umsg() + K.cnum(rows.length);
    if (!rows.length) h += K.empty(active ? 'لا توجد حسابات' : 'لا توجد حسابات موقوفة');
    return h + rows.map(function (p) {
      var x = p[1];
      return '<div class="gl" style="padding:12px"><div class="row"><div class="f1"><div class="t16 b8">' + esc(x.name) + '</div><div class="t13 c2">' + esc((p[0] ? 'مدرّس' : 'طالب') + ' · ' + K.gradeName(x.grade) + ' · ' + x.accountId) + '</div></div>' +
        '<span class="minib ' + (active ? 'red bgred' : 'grn bggrn') + '" data-do="stflip|' + (p[0] ? 't' : 's') + '|' + esc(x.accountId) + '">' + (active ? 'إيقاف' : 'إرجاع') + '</span></div></div>';
    }).join('');
  };
  DO.stflip = function (arg) {
    var p = arg.split('|'), active = U.act !== '0', s = K.Store.school, x = (p[0] === 't' ? s.teachers : s.students).filter(function (y) { return y.accountId === p[1]; })[0];
    K.editList(p[0] === 't' ? 'school/teachers' : 'school/students', function (l) {
      var o = l.filter(function (y) { return String(S(y, 'accountId')).toUpperCase() === p[1].toUpperCase(); })[0]; if (!o) return 'الحساب غير موجود';
      o.status = active ? 'disabled' : 'active'; o.statusChangedAt = Date.now(); return null;
    }).then(function (e) { U.msg = e || (active ? 'تم إيقاف حساب ' : 'تم إرجاع حساب ') + (x ? x.name : ''); r(); });
  };

  /* ===================== الجدول الأسبوعي ===================== */
  V.ad_sched = function (a, b) {
    var g = initG(a); if (!U.d) U.d = K.DAYS5[0];
    var key = g + '|' + U.d;
    if (U.sk !== key) { U.sk = key; var cur = ((K.Store.school && K.Store.school.schedule[g]) || {})[U.d] || []; U.cells = cur.slice(); while (U.cells.length < 6) U.cells.push(''); U.cells.forEach(function (v, i) { U['c' + i] = v; }); }
    var h = K.head('الجدول الأسبوعي', K.gradeName(g), b) + K.ugp('g', sg(a)) + K.cf('d', K.DAYS5.map(function (d) { return [d, d]; }), U.d);
    h += U.cells.map(function (v, i) { return '<div class="row" style="gap:6px"><div class="f1">' + K.uf('c' + i, 'الحصة ' + (i + 1), 'book') + '</div><button class="circ tap" style="width:46px;height:46px;border-radius:14px;background:var(--field);color:var(--acc)" data-do="scpick|' + i + '">' + I('down', 'width:20px') + '</button></div>'; }).join('');
    if (U.cells.length < 8) h += '<div>' + K.chipB('+ حصة إضافية', 'scadd') + '</div>';
    return h + K.umsg() + K.ubtn('حفظ جدول ' + U.d, 'scsave');
  };
  function syncCells() { U.cells = U.cells.map(function (v, i) { return U['c' + i] == null ? v : U['c' + i]; }); }
  DO.scadd = function () { syncCells(); U.cells.push(''); r(); };
  DO.scpick = function (i) { syncCells(); K.pick('مواد ' + K.gradeName(U.g), K.subjectsFor(U.g), U.cells[+i], function (v) { U.cells[+i] = v; U['c' + i] = v; r(); }); };
  DO.scsave = function () {
    syncCells(); var g = U.g, d = U.d, l = U.cells.map(function (x) { return String(x).trim(); });
    while (l.length && !l[l.length - 1]) l.pop(); while (l.length < 5) l.push('');
    K.busy(K.get('school/schedule/' + g + '/cls').then(function (c) { return c ? true : K.put('school/schedule/' + g + '/cls', K.gradeName(g)); }).then(function () { return K.save('school/schedule/' + g + '/days/' + d, l); }),
      function (ok) { U.msg = ok ? 'تم حفظ جدول ' + d + ' لـ ' + K.gradeName(g) : 'ما انحفظ، تأكد من الإنترنت'; U.sk = ''; });
  };

  /* ===================== الإعلانات ===================== */
  V.ad_ann = function (a, b) {
    var anns = (K.Store.school && K.Store.school.anns) || [];
    var h = K.head('الإعلانات المدرسية', '', b) + K.addBtn('نشر إعلان', 'annform') + K.umsg();
    if (!anns.length) h += K.empty('لا توجد إعلانات');
    return h + anns.map(function (n, i) { return '<div style="position:relative">' + K.annCard(n) + '<div style="position:absolute;top:8px;left:8px;border-radius:999px;background:var(--gl2)">' + K.delIc('n' + i, 'anndel|' + i) + '</div></div>'; }).join('');
  };
  DO.anndel = function (i) {
    var n = K.Store.school.anns[+i]; U.ask = '';
    K.editList('school/info/announcements', function (l) { for (var j = l.length - 1; j >= 0; j--) if (String(l[j].id) === n.id && S(l[j], 'title') === n.title) l.splice(j, 1); return null; }).then(function (e) { U.msg = e || 'تم حذف الإعلان'; r(); });
  };
  DO.annform = function () {
    var a = K.Store.acc; U.n_t = ''; U.n_d = ''; U.n_tg = 'all'; U.n_st = ''; U.n_img = ''; U.fmsg = '';
    K.openSheet(function () {
      var opts = [['all', 'كل الطلاب']].concat(sg(a).map(function (g) { return [g, K.gradeName(g)]; })).concat([['student', 'طالب محدد']]);
      return '<div class="b8" style="font-size:21px">إعلان جديد</div>' + K.uf('n_t', 'عنوان الإعلان', 'mega') + K.ua('n_d', 'وصف وتفاصيل الإعلان') + '<div class="t14 b7 c2">لمن الإعلان؟</div>' + K.cf('n_tg', opts, U.n_tg) +
        (U.n_tg === 'student' ? K.selF(U.n_st || 'اختيار الطالب', !!U.n_st, 'user', 'annst') : '') +
        (U.n_img ? '<img src="' + esc(U.n_img) + '" style="width:100%;height:150px;object-fit:cover;border-radius:18px">' : '') +
        '<div>' + K.chipB(U.n_img ? 'تغيير الصورة' : '+ إضافة صورة (اختياري)', 'annimg') + '</div>' + (U.fmsg ? '<div class="msg">' + esc(U.fmsg) + '</div>' : '') + K.ubtn('نشر الإعلان', 'annsave');
    });
  };
  DO.annst = function () { var a = K.Store.acc; K.pick('الطلاب', ((K.Store.school || {}).students || []).filter(function (x) { return sg(a).some(function (g) { return K.gradeEq(x.grade, g); }); }).map(function (x) { return x.name; }).sort(), U.n_st, function (v) { U.n_st = v; r(); }); };
  DO.annimg = function () { K.pickImg(700, 65).then(function (l) { if (l[0]) { U.n_img = l[0]; r(); } }); };
  DO.annsave = function () {
    var a = K.Store.acc, t = String(U.n_t || '').trim(), d = String(U.n_d || '').trim(), tg = U.n_tg;
    if (!t || !d) { U.fmsg = 'اكتب عنوان الإعلان والتفاصيل'; r(); return; }
    if (tg === 'student' && !U.n_st) { U.fmsg = 'اختر الطالب المستهدف'; r(); return; }
    var now = Date.now(), label = tg === 'student' ? U.n_st : tg === 'all' ? 'كل الطلاب' : K.gradeName(tg);
    var j = { id: now, title: t, desc: d, image: U.n_img || '', target: tg, student: U.n_st || '', targetLabel: label, createdAt: now };
    K.busy(K.editList('school/info/announcements', function (l) { l.push(j); return null; }), function (e) { if (e) U.fmsg = e; else { K.closeSheet(); U.msg = 'تم نشر الإعلان'; } });
  };

  /* ===================== العطل والدوام ===================== */
  V.ad_days = function (a, b) {
    var days = (K.Store.school && K.Store.school.days) || {};
    return K.head('العطل والدوام', 'حدد اليوم عطلة حتى لا يظهر جدول ذلك اليوم للطلاب', b) + K.umsg() + K.DAYS5.map(function (d, i) {
      var hol = days[d] && days[d][0] === 'holiday'; if (U['dn' + i] == null) U['dn' + i] = days[d] ? days[d][1] : '';
      return '<div class="gl" style="padding:14px"><div class="row"><div class="f1 t18 b8' + (hol ? ' ca' : '') + '">' + d + '</div><span class="t14 b7 c2">' + (hol ? 'عطلة' : 'دوام') + '</span>' + K.toggle(hol, 'day|' + i + '|' + (hol ? 0 : 1)) + '</div>' +
        (hol ? '<div style="height:8px"></div>' + K.uf('dn' + i, 'ملاحظة (اختياري) ثم اضغط حفظ', 'info') + '<div style="height:6px"></div>' + K.chipB('حفظ الملاحظة', 'day|' + i + '|1|n') : '') + '</div>';
    }).join('');
  };
  DO.day = function (arg) {
    var p = arg.split('|'), d = K.DAYS5[+p[0]], on = p[1] === '1';
    K.save('school/info/schoolDays/' + d, { status: on ? 'holiday' : 'work', note: String(U['dn' + p[0]] || '').trim() }).then(function (ok) { U.msg = ok ? (p[2] ? 'تم حفظ ملاحظة ' : 'تم حفظ حالة ') + d : 'ما انحفظ، تأكد من الإنترنت'; r(); });
  };

  /* ===================== توثيق المدرّسين ===================== */
  V.ad_ver = function (a, b) {
    if (U.vd == null) U.vd = '7';
    var l = ((K.Store.school && K.Store.school.teachers) || []).filter(function (x) { return sg(a).some(function (g) { return K.gradeEq(x.grade, g); }); }).sort(function (x, y) { return x.name < y.name ? -1 : 1; });
    var h = K.head('توثيق الحسابات', 'علامة التوثيق تظهر بجانب اسم المدرّس', b) + '<div class="t14 b7 c2">مدة التوثيق</div>' + '<div class="cf">' + [['1', 'يوم'], ['7', 'أسبوع'], ['30', 'شهر'], ['365', 'سنة'], ['0', 'دائم']].map(function (o) { return '<button class="' + (U.vd === o[0] ? 'on' : '') + '" data-do="set|vd=' + o[0] + '">' + o[1] + '</button>'; }).join('') + '</div>' + K.umsg();
    if (!l.length) h += K.empty('لا يوجد مدرّسين');
    return h + l.map(function (t) { return '<div class="gl" style="padding:12px"><div class="row"><div class="f1"><div class="t16 b8' + (t.ver ? ' ca' : '') + '">' + esc(t.name) + (t.ver ? ' ✔' : '') + '</div><div class="t13 c2">' + esc(t.subject + ' · ' + K.gradeName(t.grade)) + '</div></div>' + K.toggle(t.ver, 'ver|' + esc(t.accountId) + '|' + (t.ver ? 0 : 1)) + '</div></div>'; }).join('');
  };
  DO.ver = function (arg) {
    var p = arg.split('|'), on = p[1] === '1', days = +U.vd, t = K.Store.school.teachers.filter(function (x) { return x.accountId === p[0]; })[0];
    K.editList('school/teachers', function (l) { var x = l.filter(function (y) { return String(S(y, 'accountId')).toUpperCase() === p[0].toUpperCase(); })[0]; if (!x) return 'غير موجود'; if (on) { x.ver = 1; x.vu = days === 0 ? 0 : Date.now() + days * 86400000; } else { delete x.ver; delete x.vu; } return null; })
      .then(function (e) { U.msg = e || (on ? 'تم توثيق ' : 'تمت إزالة توثيق ') + (t ? t.name : ''); r(); });
  };

  /* ===================== صفحة المدرسة ===================== */
  V.ad_page = function (a, b) {
    var s = K.Store.school || { name: '', bio: '', phones: [], phoneLabels: [], links: [] };
    if (!U.pinit) { U.pinit = 1; U.p_name = s.name; U.p_bio = s.bio; U.phones = s.phones.map(function (v, i) { return [s.phoneLabels[i] || '', v]; }).filter(function (x) { return x[1]; }); U.links = s.links.slice(); }
    function row(t, v, act) { return '<div class="gl" style="padding:10px 14px"><div class="row"><div class="f1"><div class="t15 b7">' + esc(t) + '</div><div class="t14 c2 one">' + esc(v) + '</div></div>' + K.delIc(act, act) + '</div></div>'; }
    return K.head('صفحة المدرسة', 'تعديل الاسم والوصف وأرقام الهاتف والروابط', b) + '<div>' + K.chipB('تغيير صورة المدرسة', 'plogo') + '</div>' + K.uf('p_name', 'اسم المدرسة', 'school') + K.ua('p_bio', 'وصف المدرسة') +
      '<div class="t17 b8">أرقام الهاتف</div>' + U.phones.map(function (p, i) { return row(p[0] || 'هاتف', p[1], 'pdph|' + i); }).join('') + K.uf('p_pt', 'اسم الرقم (مثل: الإدارة)', 'info') + K.uf('p_pv', 'الرقم', 'phone', 'tel') + '<div>' + K.chipB('+ إضافة رقم', 'paddph') + '</div>' +
      '<div class="t17 b8">الروابط</div>' + U.links.map(function (l, i) { return row(l[0] || 'رابط', l[1], 'pdln|' + i); }).join('') + K.uf('p_lt', 'عنوان الرابط', 'info') + K.uf('p_lu', 'https://...', 'link', 'url') + '<div>' + K.chipB('+ إضافة رابط', 'paddln') + '</div>' +
      K.umsg() + K.ubtn('حفظ', 'psv');
  };
  DO.pdph = function (i) { U.phones.splice(+i, 1); U.ask = ''; r(); };
  DO.pdln = function (i) { U.links.splice(+i, 1); U.ask = ''; r(); };
  DO.paddph = function () { var v = String(U.p_pv || '').trim(); if (/^[0-9+\s]{6,20}$/.test(v)) { U.phones.push([String(U.p_pt || '').trim(), v]); U.p_pt = ''; U.p_pv = ''; U.msg = ''; } else U.msg = 'اكتب رقماً صحيحاً'; r(); };
  DO.paddln = function () { var u = String(U.p_lu || '').trim(); if (/^https?:\/\/\S+\.\S+/i.test(u)) { U.links.push([String(U.p_lt || '').trim(), u]); U.p_lt = ''; U.p_lu = ''; U.msg = ''; } else U.msg = 'اكتب رابطاً صحيحاً يبدأ بـ https://'; r(); };
  DO.plogo = function () { K.pickImg(700, 70).then(function (l) { if (!l[0]) return; U.msg = 'جاري رفع الصورة...'; r(); K.save('school/logo', l[0]).then(function (ok) { U.msg = ok ? 'تم تغيير صورة المدرسة' : 'تعذّر رفع الصورة'; r(); }); }); };
  DO.psv = function () {
    var n = String(U.p_name || '').trim(); if (n.length < 3) { U.msg = 'اكتب اسم المدرسة'; r(); return; }
    K.busy(K.put('school/name', n).then(function (o1) { return o1 && K.put('school/info/bio', String(U.p_bio || '').trim()); }).then(function (o2) { return o2 && K.put('school/info/phones', U.phones.map(function (p) { return { t: p[0], v: p[1] }; })); })
      .then(function (o3) { return o3 && K.save('school/info/links', U.links.map(function (l) { return { t: l[0], u: l[1] }; })); }), function (ok) { U.msg = ok ? 'تم حفظ صفحة المدرسة' : 'ما انحفظ، تأكد من الإنترنت'; });
  };

  /* ===================== حسابات المستخدمين ===================== */
  V.ad_acc = function (a, b) {
    if (!U.role) U.role = 'student';
    if (!U.accs && !U.accl) { U.accl = 1; K.get('accounts', '', 30000).then(function (o) { U.accs = Object.keys(o || {}).map(function (k) { var x = o[k]; if (x && typeof x === 'object') x._k = k; return x; }).filter(function (x) { return x && typeof x === 'object'; }); r(); }); }
    var h = K.head('حسابات المستخدمين', 'كل من سجّل دخول بالتطبيق', b) + K.cf('role', [['student', 'الطلاب'], ['teacher', 'المدرّسين'], ['parent', 'أولياء الأمور']], U.role) + K.uf('q', 'ابحث بالاسم', 'user', '', ' data-live') + K.umsg();
    if (!U.accs) return h + K.empty('جاري التحميل...');
    var rows = U.accs.filter(function (x) { return x.role === U.role && (sg(a).some(function (g) { return K.gradeEq(S(x, 'grade'), g); }) || !S(x, 'grade')); }).filter(function (x) { return q(S(x, 'name') + ' ' + S(x, 'child')); }).sort(function (x, y) { return S(x, 'name') < S(y, 'name') ? -1 : 1; });
    h += K.cnum(rows.length); if (!rows.length) h += K.empty('لا توجد حسابات');
    return h + rows.slice(0, 300).map(function (x) {
      var other = x.createdAt != null ? String(x.createdAt) : S(x, 'name');
      return '<div class="gl" style="padding:12px"><div class="t16 b8">' + esc(S(x, 'name')) + (x.kicked ? '  ⛔' : '') + '</div><div class="t13 c2">' + esc([K.gradeName(S(x, 'grade')), S(x, 'subject'), S(x, 'child') ? 'ولي أمر: ' + S(x, 'child') : '', S(x, 'phone')].filter(Boolean).join(' · ')) + '</div><div style="height:8px"></div><div class="row" style="gap:8px">' +
        K.chipB('مراسلة', 'go|room:d' + ['admin', other].sort().join('~')) + K.chipB(x.kicked ? 'إرجاع الحساب' : 'إيقاف الحساب', 'kick|' + esc(x._k)) + '</div></div>';
    }).join('');
  };
  DO.kick = function (k) {
    var x = U.accs.filter(function (y) { return y._k === k; })[0]; if (!x) return;
    K.put('accounts/' + k + '/kicked', x.kicked ? null : true).then(function (ok) { if (ok) { if (x.kicked) delete x.kicked; else x.kicked = true; U.msg = 'تم ' + (x.kicked ? 'إيقاف ' : 'إرجاع ') + S(x, 'name'); } else U.msg = 'ما انحفظ'; r(); });
  };

  /* ===================== السجلات (درجات/غيابات/تحاضير) ===================== */
  V.ad_rec = function (a, b, kind) {
    var g = initG(a), title = kind === 'g' ? 'درجات الامتحانات' : kind === 'a' ? 'غيابات الطلبة' : 'تحاضير الدروس';
    var l = K.Store.recs.filter(function (x) { return x.k === kind && gEq(S(x, 'gr'), g); }).filter(function (x) { return q(S(x, 'n') + ' ' + S(x, 'title') + ' ' + S(x, 'by') + ' ' + S(x, 's')); });
    var h = K.head(title, K.gradeName(g), b) + K.ugp('g', sg(a)) + K.uf('q', 'بحث بالطالب أو المدرّس أو المادة', 'user', '', ' data-live') + K.cnum(l.length);
    if (!l.length) h += K.empty('لا توجد سجلات لهذا الصف');
    return h + l.slice(0, 200).map(function (x) {
      return '<div class="gl" style="padding:12px"><div class="row">' + (kind === 'g' ? '<div style="width:52px;height:52px;border-radius:16px;background:var(--field);display:grid;place-items:center;font-size:18px;font-weight:800;color:var(--acc);flex:none">' + esc(S(x, 'v')) + '</div>' : '') +
        '<div class="f1"><div class="t16 b8">' + esc(kind === 'lp' ? S(x, 'title') : S(x, 'n')) + '</div><div class="t13 c2">' + esc([S(x, 's'), S(x, 'ex'), kind === 'a' ? 'يوم ' + S(x, 'd') : '', S(x, 'by') ? 'أ. ' + S(x, 'by') : '', K.fmtDate(x.ts)].filter(function (z) { return z && z.trim(); }).join(' · ')) + '</div>' +
        (kind === 'lp' && S(x, 'd') ? '<div class="t14 c2" style="display:-webkit-box;-webkit-line-clamp:4;-webkit-box-orient:vertical;overflow:hidden">' + esc(S(x, 'd')) + '</div>' : '') + '</div>' + K.delIc('r' + x.id, 'rdel|' + esc(x.id)) + '</div></div>';
    }).join('');
  };
  DO.rdel = function (id) { U.ask = ''; K.delRec(id).then(function (ok) { if (!ok) U.msg = 'ما انحذف، تأكد من الإنترنت'; r(); }); };

  /* ===================== بيانات دخول الإدارة ===================== */
  V.ad_pass = function (a, b) {
    if (U.em == null) U.em = a.email || '';
    return K.head('بيانات دخول الإدارة', 'تغيير البريد أو كلمة السر لحسابك', b) + '<div class="gl col" style="gap:12px">' + K.uf('em', 'البريد الإلكتروني', 'user', 'email') + K.uf('nw', 'كلمة السر الجديدة (اتركها فارغة إذا ما تريد تغيّرها)', 'lock', 'password') +
      K.uf('nw2', 'تأكيد كلمة السر الجديدة', 'lock', 'password') + K.uf('cur', 'كلمة السر الحالية', 'key', 'password') + '</div>' + K.umsg() + K.ubtn('حفظ', 'passv');
  };
  DO.passv = function () {
    if ((U.nw || '') !== (U.nw2 || '')) { U.msg = 'كلمتا السر الجديدتان غير متطابقتين'; r(); return; }
    if (!U.cur) { U.msg = 'اكتب كلمة السر الحالية'; r(); return; }
    K.busy(K.AdminAuth.change(K.Store.acc, U.cur, U.em || '', U.nw || ''), function (e) { U.msg = e || 'تم حفظ بيانات الدخول. الأجهزة الثانية راح تطلب تسجيل دخول جديد.'; if (!e) { U.cur = ''; U.nw = ''; U.nw2 = ''; } });
  };

  /* ===================== منشورات المدرسة ===================== */
  function isPin(x) { return S(x, 'pin') === '1' || S(x, 'pin') === 'true'; }
  V.ad_posts = function (a, b) {
    var posts = K.Store.recs.filter(function (x) { return x.k === 'p'; }).sort(function (x, y) { return (+y.ts || 0) - (+x.ts || 0); });
    var h = K.head('منشورات المدرسة', 'تظهر بصفحة المدرسة لكل المستخدمين', b) +
      '<div class="row tap" style="border-radius:24px;padding:18px;background:linear-gradient(135deg,#0AA6F5,#3F6FD6);color:#fff" data-do="compose"><div style="width:46px;height:46px;border-radius:14px;background:rgba(255,255,255,.2);display:grid;place-items:center;font-size:26px;font-weight:800">＋</div><div class="f1"><div class="t18 b8">منشور جديد</div><div class="t13 b6" style="opacity:.87">صور أو منشور نصي ملوّن</div></div></div>' +
      K.umsg() + '<div class="t18 b8">المنشورات (' + posts.length + ')</div>';
    if (!posts.length) h += K.empty('لا توجد منشورات بعد');
    return h + posts.slice(0, 40).map(function (x) {
      var pin = isPin(x);
      return '<div class="gl" style="padding:12px"><div class="row" style="gap:8px"><div class="f1"><div class="t15 b7" style="display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden">' + (pin ? '📌 ' : '') + esc(S(x, 't') || 'منشور صور') + '</div><div class="c2 b6" style="font-size:12.5px">' +
        esc(K.ago(+x.ts) + ' · ' + (x.likes ? Object.keys(x.likes).length : 0) + ' إعجاب · ' + K.list(x.media).length + ' وسائط') + '</div></div><span class="minib ca" style="background:var(--field);font-size:12.5px" data-do="ppin|' + esc(x.id) + '">' + (pin ? 'إلغاء التثبيت' : 'تثبيت') + '</span>' + K.delIc('r' + x.id, 'rdel|' + esc(x.id)) + '</div></div>';
    }).join('');
  };
  DO.ppin = function (id) { var x = K.recById(id); if (!x) return; var y = JSON.parse(JSON.stringify(x)); y.pin = isPin(x) ? 0 : 1; K.addRec(y).then(function (ok) { U.msg = ok ? 'تم' : 'ما انحفظ'; r(); }); };

  /* محرّر المنشورات (نفس Composer: صور + نص، أو منشور نصي ملوّن) */
  var TBG = [['#0AA6F5', '#3F6FD6', '#fff'], ['#7F00FF', '#E100FF', '#fff'], ['#FF512F', '#DD2476', '#fff'], ['#11998E', '#38EF7D', '#fff'], ['#F7971E', '#FFD200', '#3A2A00'], ['#141E30', '#243B55', '#fff'], ['#434343', '#000000', '#fff'], ['#fff', '#fff', '#14213D']];
  DO.compose = function () {
    U.c_mode = 'm'; U.c_t = ''; U.c_imgs = []; U.c_pin = ''; U.c_b = '0'; U.fmsg = '';
    K.openSheet(function () {
      var h = '<div class="b8" style="font-size:21px">منشور جديد</div>' + K.cf('c_mode', [['m', 'صور ونص'], ['t', 'منشور نصي ملوّن']], U.c_mode);
      if (U.c_mode === 't') {
        var bg = TBG[+U.c_b] || TBG[0];
        h += '<div style="min-height:200px;border-radius:20px;display:grid;place-items:center;padding:18px;background:linear-gradient(135deg,' + bg[0] + ',' + bg[1] + ')"><textarea data-v="c_t" placeholder="بماذا تفكر؟" style="width:100%;min-height:140px;text-align:center;font-size:24px;font-weight:800;color:' + bg[2] + ';resize:none">' + esc(U.c_t) + '</textarea></div>' +
          '<div class="row" style="gap:8px;flex-wrap:wrap">' + TBG.map(function (c, i) { return '<span class="tap" data-do="set|c_b=' + i + '" style="width:34px;height:34px;border-radius:50%;background:linear-gradient(135deg,' + c[0] + ',' + c[1] + ');border:' + (String(i) === U.c_b ? '3px solid var(--acc)' : '1px solid var(--sep)') + '"></span>'; }).join('') + '</div>';
      } else {
        h += K.ua('c_t', 'اكتب وصف المنشور...') + (U.c_imgs.length ? '<div class="grid3">' + U.c_imgs.map(function (s, i) { return '<div style="position:relative"><img src="' + esc(s) + '" style="width:100%;aspect-ratio:1;object-fit:cover;border-radius:10px"><span class="tap" data-do="cdel|' + i + '" style="position:absolute;top:4px;left:4px;width:26px;height:26px;border-radius:50%;background:rgba(0,0,0,.6);color:#fff;display:grid;place-items:center;font-size:14px">✕</span></div>'; }).join('') + '</div>' : '') +
          (U.c_imgs.length < 6 ? '<div>' + K.chipB('+ إضافة صور (حتى 6)', 'cimg') + '</div>' : '');
      }
      h += '<div class="row"><div class="f1 t15 b7">تثبيت المنشور بأعلى الصفحة</div>' + K.toggle(U.c_pin === '1', 'set|c_pin=' + (U.c_pin === '1' ? '' : '1')) + '</div>';
      return h + (U.fmsg ? '<div class="msg">' + esc(U.fmsg) + '</div>' : '') + K.ubtn('نشر', 'cpub');
    });
  };
  DO.cimg = function () { K.pickImg(1280, 72, 6 - U.c_imgs.length).then(function (l) { U.c_imgs = U.c_imgs.concat(l).slice(0, 6); r(); }); };
  DO.cdel = function (i) { U.c_imgs.splice(+i, 1); r(); };
  DO.cpub = function () {
    var t = String(U.c_t || '').trim(), ts = Date.now(), rec = { id: ts, k: 'p', ts: ts, pin: U.c_pin === '1' ? 1 : 0 };
    if (U.c_mode === 't') { if (!t) { U.fmsg = 'اكتب نص المنشور'; r(); return; } rec.t = t; rec.tp = { f: 0, b: +U.c_b, a: 1, s: 26 }; rec.media = []; }
    else { if (!t && !U.c_imgs.length) { U.fmsg = 'اكتب وصفاً أو اختر صورة'; r(); return; } rec.t = t; rec.media = U.c_imgs.map(function (d) { return { t: 'i', d: d, f: 0, ov: [] }; }); }
    K.busy(K.addRec(rec), function (ok) { if (ok) { K.closeSheet(); U.msg = 'تم النشر'; K.toast('تم النشر ✓'); } else U.fmsg = 'ما انحفظ المنشور، تأكد من الإنترنت'; });
  };

  /* ===================== قنوات المواد ===================== */
  V.ad_ch = function (a, b) {
    var all = K.Store.recs.filter(function (x) { return x.k === 'ch'; }).sort(function (x, y) { return (+y.ts || 0) - (+x.ts || 0); }), f = U.f || '0';
    var l = f === '1' ? all.filter(function (x) { return S(x, 'vf') === '1' || K.isSys(x); }) : f === '2' ? all.filter(function (x) { return S(x, 'ps') === '1'; }) : all;
    var h = K.head('قنوات المواد', 'كل قنوات المدرسين بمكان واحد', b) + K.cf('f', [['0', 'الكل (' + all.length + ')'], ['1', 'الموثّقة'], ['2', 'الموقوفة (' + all.filter(function (x) { return S(x, 'ps') === '1'; }).length + ')']], f) + K.umsg();
    if (!l.length) h += '<div class="t15 c2 ctr" style="padding:20px">ماكو قنوات هنا</div>';
    return h + l.map(function (ch) {
      var vf = S(ch, 'vf') === '1' || K.isSys(ch), ps = S(ch, 'ps') === '1';
      var o = '<div class="gl"><div class="row tap" data-go="chan:' + esc(ch.id) + '">' + K.av(S(ch, 'img'), 50) + '<div class="f1"><div class="row" style="gap:5px"><div class="t16 b8 one">' + esc(S(ch, 'cn')) + '</div>' + (vf ? K.VB : '') + '</div><div class="t13 c2">' + esc([S(ch, 'on'), S(ch, 'gr') ? K.gradeName(S(ch, 'gr')) : '', K.cnt(ch.m ? Object.keys(ch.m).length : 0, 'مشترك', 'مشتركين')].filter(Boolean).join(' · ')) + '</div></div>' +
        (ps ? '<span class="pill red bgred b8">موقوفة</span>' : '') + '</div>';
      if (!K.isSys(ch)) o += '<div class="cf" style="margin-top:10px"><button data-do="chflip|' + esc(ch.id) + '|vf">' + (S(ch, 'vf') === '1' ? 'إلغاء التوثيق' : 'توثيق ✔') + '</button><button data-do="chflip|' + esc(ch.id) + '|ps">' + (ps ? 'تشغيل' : 'إيقاف مؤقت') + '</button><button class="red" data-do="chdel|' + esc(ch.id) + '">' + (U.sure === String(ch.id) ? 'متأكد؟' : 'حذف') + '</button></div>';
      return o + '</div>';
    }).join('');
  };
  DO.chflip = function (arg) { var p = arg.split('|'), ch = K.recById(p[0]); if (!ch) return; var on = S(ch, p[1]) !== '1'; K.setRec(ch.id, p[1], on ? '1' : null).then(function (ok) { if (ok) { if (on) ch[p[1]] = '1'; else delete ch[p[1]]; U.msg = ''; } else U.msg = 'ما انحفظ، تأكد من الإنترنت'; r(); }); };
  DO.chdel = function (id) { if (U.sure !== id) { U.sure = id; r(); return; } K.delRec(id).then(function (ok) { U.sure = ''; if (!ok) U.msg = 'ما انحذفت'; r(); }); };

  /* ===================== النسخة الاحتياطية ===================== */
  V.ad_backup = function (a, b) {
    var s = K.Store.school || { students: [], teachers: [], schedule: {} };
    return K.head('النسخة الاحتياطية', 'احفظ نسخة من بيانات المدرسة بملف', b) + '<div class="gl col" style="gap:8px"><div class="t15 b8">تشمل النسخة</div>' +
      ['👨‍🎓 ' + K.cnt(s.students.length, 'طالب', 'طلاب'), '👨‍🏫 ' + K.cnt(s.teachers.length, 'مدرّس', 'مدرّسين'), '📅 الجدول الأسبوعي (' + K.cnt(Object.keys(s.schedule).length, 'صف', 'صفوف') + ')', '📢 الإعلانات والعطل والكروبات'].map(function (x) { return '<div class="c2 b6" style="font-size:14.5px">' + x + '</div>'; }).join('') +
      '<div class="t13 b7 red">الملف بيه كلمات سر الطلاب، فاحفظه بمكان أمين ولا تنشره.</div></div>' + K.umsg() + K.ubtn('حفظ ومشاركة النسخة', 'bkup');
  };
  DO.bkup = function () {
    K.busy(K.get('school', '', 30000), function (o) {
      if (!o) { U.msg = 'ما گدرنا نجيب البيانات، تأكد من الإنترنت'; return; }
      var d = new Date(), name = 'alfarabi-backup-' + d.getFullYear() + '-' + ('0' + (d.getMonth() + 1)).slice(-2) + '-' + ('0' + d.getDate()).slice(-2) + '.json', t = JSON.stringify(o);
      U.msg = 'تم تجهيز النسخة ✓ (' + Math.round(t.length / 1024) + ' ك.ب)';
      var blob = new Blob([t], { type: 'application/json' });
      try { var f = new File([blob], name, { type: 'application/json' }); if (navigator.canShare && navigator.canShare({ files: [f] })) { navigator.share({ files: [f], title: 'حفظ النسخة' }).catch(function () { }); return; } } catch (e) { }
      var u = URL.createObjectURL(blob), x = document.createElement('a'); x.href = u; x.download = name; document.body.appendChild(x); x.click(); x.remove(); setTimeout(function () { URL.revokeObjectURL(u); }, 4000);
    });
  };
})();
