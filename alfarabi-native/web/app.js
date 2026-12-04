/* تعليم الفارابي — نسخة الآيفون (تطبيق ويب قابل للتثبيت). نفس تصميم ومنطق تطبيق الأندرويد الأصلي (Kotlin)، نفس قاعدة المدرسة. */
(function () {
  'use strict';
  var W = window, D = document, LS = W.localStorage;

  /* ===================== الشبكة (نفس Net.kt) ===================== */
  var CANDS = ['https://ssjjs-591e7-default-rtdb.firebaseio.com', 'https://ssjjs-591e7-default-rtdb.europe-west1.firebasedatabase.app', 'https://ssjjs-591e7-default-rtdb.asia-southeast1.firebasedatabase.app'];
  var BASE = null;
  function ls(k, v) { try { if (v === undefined) return LS.getItem(k); if (v === null) LS.removeItem(k); else LS.setItem(k, v); } catch (e) { return null; } }
  function call(url, method, body, ms) {
    var ctl = W.AbortController ? new AbortController() : null, t = setTimeout(function () { ctl && ctl.abort(); }, ms || 15000);
    return fetch(url, { method: method || 'GET', body: body, cache: 'no-store', headers: body ? { 'Content-Type': 'application/json' } : undefined, signal: ctl ? ctl.signal : undefined })
      .then(function (r) { clearTimeout(t); return r.ok ? r.text() : null; }, function () { clearTimeout(t); return null; });
  }
  function base() {
    if (BASE) return Promise.resolve(BASE);
    var s = ls('afw_base'); if (s && s.indexOf('https://ssjjs-591e7') === 0) { BASE = s; return Promise.resolve(s); }
    var i = 0;
    function next() { if (i >= CANDS.length) return Promise.resolve(null); var b = CANDS[i++]; return call(b + '/school/name.json', 'GET', null, 7000).then(function (t) { if (t != null) { BASE = b; ls('afw_base', b); return b; } return next(); }); }
    return next();
  }
  function enc(p) { return p.split('/').map(encodeURIComponent).join('/'); }
  function get(path, q, ms) { return base().then(function (b) { return b ? call(b + '/' + enc(path) + '.json' + (q || ''), 'GET', null, ms) : null; }).then(function (t) { try { return t == null ? undefined : JSON.parse(t); } catch (e) { return undefined; } }); }
  function put(path, v) { return base().then(function (b) { return b ? call(b + '/' + enc(path) + '.json', 'PUT', JSON.stringify(v)) : null; }).then(function (t) { return t != null; }); }
  function okKey(s) { return String(s).replace(/[.#$\[\]\/]/g, '_'); }
  function list(x) { if (Array.isArray(x)) return x.filter(function (v) { return v != null; }); if (x && typeof x === 'object') return Object.keys(x).sort(function (a, b) { var na = +a, nb = +b; if (!isNaN(na) && !isNaN(nb)) return na - nb; return a < b ? -1 : 1; }).map(function (k) { return x[k]; }).filter(function (v) { return v != null; }); return []; }
  function objs(x) { return list(x).filter(function (v) { return v && typeof v === 'object'; }); }
  function S(o, k) { var v = o && o[k]; return v == null || v === 'null' ? '' : String(v); }

  /* ===================== مطابقة الأسماء (نفس Match بالأندرويد والويب) ===================== */
  function norm(s) { return String(s || '').normalize('NFKC').replace(/[ً-ٟـٰ]/g, '').replace(/[أإآٱ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه').replace(/\s+/g, ' ').trim().toLowerCase(); }
  function sid(str) { var h = 5381; for (var i = 0; i < str.length; i++) h = ((h << 5) + h + str.charCodeAt(i)) | 0; return (h >>> 0).toString(36); }
  function gradeEq(v, g) { v = String(v || ''); return v === g || (g === '1' && /(الأول|الاول|اول)/.test(v)) || (g === '2' && v.indexOf('ثاني') > -1) || (g === '3' && v.indexOf('ثالث') > -1) || (g === '4' && /(الرابع|رابع)/.test(v)) || (g === '5' && /(الخامس|خامس)/.test(v)); }
  function tok(v) { return norm(v).replace(/[ـ،؛,.!?؟\-_/]+/g, ' ').split(/\s+/).filter(Boolean).sort(); }
  function sameStudentName(a, b) { var x = tok(a), y = tok(b); return x.length >= 3 && x.join(' ') === y.join(' '); }
  function subjKey(x) { var n = norm(x); return n.indexOf('رياضيات') > -1 ? 'math' : n.indexOf('عرب') > -1 ? 'ar' : (n.indexOf('انكليز') > -1 || n.indexOf('انجليز') > -1) ? 'en' : n.indexOf('اسلام') > -1 ? 'is' : n.indexOf('اجتماع') > -1 ? 'so' : n.indexOf('احياء') > -1 ? 'bio' : n.indexOf('فيزياء') > -1 ? 'phy' : n.indexOf('كيمياء') > -1 ? 'chem' : n.indexOf('اخلاق') > -1 ? 'eth' : n.indexOf('رياض') > -1 ? 'sport' : n; }
  function nm(s) { return String(s || '').replace(/[\sً-ْ]/g, '').replace(/[أإآ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه'); }
  function same(a0, b0) { var a = nm(a0), b = nm(b0); return a.length > 4 && b.length > 4 && (a === b || a.indexOf(b) > -1 || b.indexOf(a) > -1); }
  function emailFor(role, name, grade, subject, child) { return role + '.' + sid([role, norm(name), grade, subject, norm(child)].join('|')) + '@alfarabi.local'; }

  /* ===================== البيانات (نفس Store) ===================== */
  var GN = { '1': 'الأول متوسط', '2': 'الثاني متوسط', '3': 'الثالث متوسط', '4': 'الرابع العلمي', '5': 'الخامس العلمي' };
  function gradeName(g) { return GN[g] || g || ''; }
  var DAYS5 = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس'], AR_DAYS = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت'];
  var IQ_MONTHS = ['كانون الثاني', 'شباط', 'آذار', 'نيسان', 'أيار', 'حزيران', 'تموز', 'آب', 'أيلول', 'تشرين الأول', 'تشرين الثاني', 'كانون الأول'];
  var Store = { school: null, recs: [], acc: null };
  function parseSchool(o) {
    o = o || {}; var info = o.info || {};
    var students = objs(o.students).map(function (s) { return { name: S(s, 'name'), accountId: (S(s, 'accountId') || S(s, 'accountID') || S(s, 'id')).trim(), password: S(s, 'password').trim(), grade: S(s, 'grade'), status: S(s, 'status') }; });
    var now = Date.now();
    var teachers = objs(o.teachers).map(function (t) { return { name: S(t, 'name'), accountId: (S(t, 'accountId') || S(t, 'account_id') || S(t, 'id')).trim(), grade: S(t, 'grade'), subject: S(t, 'subject'), status: S(t, 'status'), ver: +t.ver === 1 && (!+t.vu || +t.vu > now) }; });
    var sched = {}, sc = o.schedule;
    if (Array.isArray(sc)) { var j = {}; sc.forEach(function (v, i) { if (v) j[i] = v; }); sc = j; }
    if (sc && typeof sc === 'object') Object.keys(sc).forEach(function (g) { var days = sc[g] && sc[g].days; if (!days) return; var m = {}; Object.keys(days).forEach(function (d) { m[d] = list(days[d]).map(function (x) { return String(x).trim(); }).filter(function (x) { return x && ['x', '-', '—', 'null', '0'].indexOf(x.toLowerCase()) < 0; }); }); sched[g] = m; });
    var anns = objs(info.announcements).map(function (a) { return { id: S(a, 'id'), title: S(a, 'title'), desc: S(a, 'desc') || S(a, 'description'), image: S(a, 'image'), target: S(a, 'target') || 'all', targetLabel: S(a, 'targetLabel'), ts: +(a.createdAt || a.ts || 0) }; }).sort(function (a, b) { return b.ts - a.ts; });
    var ph = list(info.phones);
    var days = {}; if (info.schoolDays) Object.keys(info.schoolDays).forEach(function (k) { var d = info.schoolDays[k] || {}; days[k] = [S(d, 'status'), S(d, 'note')]; });
    return { name: S(o, 'name') || 'ثانوية الفارابي الأهلية للبنين', logo: S(o, 'logo'), students: students, teachers: teachers, schedule: sched, anns: anns,
      phones: ph.map(function (p) { return typeof p === 'object' ? S(p, 'v') : String(p); }), phoneLabels: ph.map(function (p) { return typeof p === 'object' ? S(p, 't') : ''; }),
      days: days, bio: S(info, 'bio'), links: objs(info.links).map(function (l) { return [S(l, 't'), S(l, 'u')]; }), cover: S(info, 'cover'), loc: info.loc ? S(info.loc, 't') : '' };
  }
  function parseRecs(o) { return Object.keys(o || {}).map(function (k) { return o[k]; }).filter(function (r) { return r && typeof r === 'object'; }).sort(function (a, b) { return (+b.ts || 0) - (+a.ts || 0); }); }
  function loadCached() {
    try { var s = ls('afw_school'); if (s) Store.school = parseSchool(JSON.parse(s)); } catch (e) { }
    try { var r = ls('afw_recs'); if (r) Store.recs = parseRecs(JSON.parse(r)); } catch (e) { }
    try { var a = ls('afw_acc'); if (a) Store.acc = JSON.parse(a); } catch (e) { }
  }
  function refreshSchool() { return get('school', '', 30000).then(function (o) { if (!o) return false; Store.school = parseSchool(o); try { ls('afw_school', JSON.stringify(o)); } catch (e) { } return true; }); }
  function refreshRecs() {
    return get('records', '?orderBy=%22%24key%22&limitToLast=600', 30000).then(function (o) {
      if (o === undefined) return false; o = o || {};
      return get('records', '?orderBy=%22k%22&equalTo=%22ch%22').then(function (ch) { if (ch) Object.keys(ch).forEach(function (k) { if (!o[k]) o[k] = ch[k]; }); Store.recs = parseRecs(o); try { ls('afw_recs', JSON.stringify(o)); } catch (e) { } return true; });
    });
  }

  /* ===================== الدخول (نفس Auth.kt) ===================== */
  var STOP = 'نعتذر منك، تم إيقاف حسابك من إدارة المدرسة. يرجى التواصل مع الإدارة.';
  function school() { return Store.school && Store.school.students.length ? Promise.resolve(Store.school) : refreshSchool().then(function () { return Store.school; }); }
  function enter(p) {
    var em = emailFor(p.role, p.name, p.grade || '', p.subject || '', p.child || '');
    return get('accounts', '?orderBy=%22email%22&equalTo=' + encodeURIComponent('"' + em + '"')).then(function (o) { return o !== undefined ? o : get('accounts', '', 30000); }).then(function (o) {
      if (o === undefined) return { err: 'تعذّر الاتصال بقاعدة المدرسة، تأكد من الإنترنت' };
      var found = null; Object.keys(o || {}).some(function (k) { var x = o[k]; if (x && x.email === em) { found = x; return true; } return false; });
      if (found) {
        if (found.kicked) return { err: 'هذا الحساب موقوف' };
        if (p.role === 'parent' && p.phone && found.phone !== p.phone) { found.phone = p.phone; put('accounts/a' + okKey(found.createdAt), found); }
        return { acc: found };
      }
      var now = Date.now(), acc = Object.assign({}, p, { email: em, fuid: '', pass: '', photo: '', createdAt: now });
      return put('accounts/a' + now, acc).then(function (ok) { return ok ? { acc: acc } : { err: 'تعذّر إنشاء الحساب، حاول مرة ثانية' }; });
    });
  }
  var Auth = {
    student: function (name, id0, pw0, grade) {
      var id = id0.trim().toUpperCase(), pw = pw0.trim();
      var exactShort = Store.school && Store.school.students.some(function (s) { return s.accountId.toUpperCase() === id && norm(s.name) === norm(name); });
      if (!exactShort && norm(name).split(' ').filter(Boolean).length < 3) return Promise.resolve({ err: 'يرجى كتابة الاسم الثلاثي كاملاً' });
      if (!id) return Promise.resolve({ err: 'يرجى إدخال معرّف الطالب' });
      if (!pw) return Promise.resolve({ err: 'يرجى إدخال كلمة السر' });
      if (!grade) return Promise.resolve({ err: 'يرجى اختيار الصف' });
      function pick(sc) { var ids = sc.students.filter(function (s) { return s.accountId.toUpperCase() === id; }); return { ids: ids, st: ids.filter(function (s) { return gradeEq(s.grade, grade) && s.password.toUpperCase() === pw.toUpperCase() && (sameStudentName(s.name, name) || norm(s.name) === norm(name)); })[0] }; }
      return school().then(function (sc) {
        if (!sc) return { err: 'تعذّر الاتصال بقاعدة المدرسة، تأكد من الإنترنت' };
        var r = pick(sc);
        return (r.st ? Promise.resolve(r) : refreshSchool().then(function (ok) { return ok ? pick(Store.school) : r; })).then(function (r) {
          if (!r.st) return { err: !r.ids.length ? 'المعرّف غير موجود في قائمة الطلاب. راجع المعرّف المكتوب.' : !r.ids.some(function (s) { return s.password.toUpperCase() === pw.toUpperCase(); }) ? 'كلمة السر غير صحيحة لهذا المعرّف.' : !r.ids.some(function (s) { return gradeEq(s.grade, grade); }) ? 'الصف المختار لا يطابق صف هذا المعرّف.' : 'الاسم لا يطابق الاسم المسجل لهذا المعرّف.' };
          if (r.st.status === 'disabled' || r.st.status === 'inactive') return { err: STOP };
          return enter({ role: 'student', name: r.st.name, accountId: r.st.accountId, password: r.st.password, grade: r.st.grade });
        });
      });
    },
    teacher: function (name, id0, grade, subject) {
      var id = id0.trim().toUpperCase();
      if (!/^[A-Z][A-Z0-9]{3,7}$/.test(id)) return Promise.resolve({ err: 'اكتب معرّف حسابك الصحيح كما أعطته لك الإدارة' });
      if (norm(name).split(' ').filter(Boolean).length < 3) return Promise.resolve({ err: 'يرجى كتابة الاسم الثلاثي كاملاً' });
      if (!grade) return Promise.resolve({ err: 'يرجى اختيار الصف' });
      if (!subject) return Promise.resolve({ err: 'يرجى اختيار المادة الدراسية' });
      function ok(s) { return s && s.teachers.some(function (t) { return norm(t.name) === norm(name) && gradeEq(t.grade, grade) && subjKey(t.subject) === subjKey(subject) && t.accountId.toUpperCase() === id; }); }
      return school().then(function (sc) { return ok(sc) ? true : refreshSchool().then(function (r) { return r && ok(Store.school); }); }).then(function (good) {
        if (!good) return { err: 'البيانات غير مطابقة لسجل المدرّسين، راجع الإدارة' };
        if (Store.school.teachers.some(function (t) { return t.accountId.toUpperCase() === id && (t.status === 'disabled' || t.status === 'inactive'); })) return { err: STOP };
        return enter({ role: 'teacher', name: name.trim(), accountId: id, grade: grade, subject: subject });
      });
    },
    parentNew: function (parent, child, grade, phone0, code) {
      var phone = phone0.replace(/[^0-9]/g, '').replace(/^0+/, ''), cn = function (x) { return x.trim().toUpperCase().replace(/\s+/g, ''); }, dg = function (x) { return x.replace(/\D/g, '').replace(/^0+/, ''); };
      if (norm(parent).split(' ').filter(Boolean).length < 2) return Promise.resolve({ err: 'يرجى كتابة اسمك' });
      if (norm(child).split(' ').filter(Boolean).length < 3) return Promise.resolve({ err: 'يرجى كتابة اسم الابن الثلاثي كاملاً' });
      if (!grade) return Promise.resolve({ err: 'يرجى اختيار صف الابن' });
      if (!/^7[0-9]{9}$/.test(phone)) return Promise.resolve({ err: 'رقم الهاتف غير صحيح، أكمل الرقم بعد 964+' });
      if (!cn(code)) return Promise.resolve({ err: 'يرجى إدخال معرّف الابن أو كلمة السر' });
      var nc = norm(child);
      function named(s) { return s && s.students.some(function (st) { return norm(st.name) === nc && gradeEq(st.grade, grade); }); }
      function match(st) { return norm(st.name) === nc && gradeEq(st.grade, grade) && ((st.password && cn(st.password) === cn(code)) || (st.accountId && (cn(st.accountId) === cn(code) || (dg(code).length >= 2 && /^[A-Za-z]{0,2}\s?\d+$/.test(code.trim()) && dg(st.accountId) === dg(code))))); }
      return school().then(function (sc) { return named(sc) ? true : refreshSchool().then(function (r) { return r && named(Store.school); }); }).then(function (ok) {
        if (!ok) return { err: 'لم يتم العثور على اسم الابن، تواصل مع الإدارة' };
        if (!Store.school.students.some(match)) return { err: 'معرّف الابن أو كلمة السر غير صحيحة' };
        return enter({ role: 'parent', name: parent.trim(), child: child.trim(), grade: grade, phone: '+964' + phone });
      });
    },
    parentPrev: function (child, pass, me) {
      if (norm(child).split(' ').filter(Boolean).length < 3) return Promise.resolve({ err: 'يرجى كتابة اسم الابن الثلاثي كاملاً' });
      if (!pass.trim()) return Promise.resolve({ err: 'يرجى إدخال كلمة السر' });
      function find(s) { return s && s.students.filter(function (st) { return sameStudentName(st.name, child) && st.password.trim().toUpperCase() === pass.trim().toUpperCase(); })[0]; }
      return school().then(function (sc) { return find(sc) || refreshSchool().then(function (r) { return r ? find(Store.school) : null; }); }).then(function (st) {
        if (!st) return { err: Store.school && Store.school.students.some(function (s) { return sameStudentName(s.name, child); }) ? 'كلمة السر غير صحيحة' : 'لم يتم العثور على اسم الابن' };
        var gr = ['1', '2', '3', '4', '5'].filter(function (g) { return gradeEq(st.grade, g); })[0] || st.grade;
        return get('accounts', '?orderBy=%22role%22&equalTo=%22parent%22').then(function (o) { return o !== undefined ? o : get('accounts', '', 30000); }).then(function (o) {
          if (o === undefined) return { err: 'تعذّر الاتصال بقاعدة المدرسة' };
          var all = Object.keys(o || {}).map(function (k) { return o[k]; }).filter(function (x) { return x && x.role === 'parent' && norm(x.child) === norm(st.name) && gradeEq(x.grade, gr); });
          if (!all.length) return { err: 'لا يوجد تسجيل سابق لولي أمر هذا الطالب، اختر «تسجيل جديد»' };
          var ex = all[0];
          if (all.length > 1) { var n = norm(me); ex = all.filter(function (x) { var xn = norm(x.name); return n && (xn === n || xn.indexOf(n) > -1 || n.indexOf(xn) > -1); })[0]; if (!ex) return { err: 'هذا الطالب مسجّل له أكثر من ولي أمر. اكتب اسمك بالحقل الأخير حتى ندخلك لحسابك.' }; }
          return enter({ role: 'parent', name: ex.name, child: ex.child, grade: ex.grade, phone: ex.phone });
        });
      });
    }
  };
  var SUBJECTS = { '1': ['اللغة العربية', 'اللغة الإنكليزية', 'التربية الإسلامية', 'الاجتماعيات', 'الأحياء', 'الفيزياء', 'الكيمياء', 'الرياضيات', 'التربية الأخلاقية', 'التربية الرياضية'], '3': ['اللغة العربية والأدب', 'اللغة الإنكليزية', 'التربية الإسلامية', 'الاجتماعيات', 'الأحياء', 'الفيزياء', 'الكيمياء', 'الرياضيات'], '4': ['اللغة العربية والأدب', 'اللغة الإنكليزية', 'التربية الإسلامية', 'الأحياء', 'الفيزياء', 'الكيمياء', 'الرياضيات'] };
  SUBJECTS['2'] = SUBJECTS['1']; SUBJECTS['5'] = SUBJECTS['4'];
  function subjectsFor(g) { var b = SUBJECTS[g] || [], ex = (Store.school ? Store.school.teachers : []).filter(function (t) { return gradeEq(t.grade, g); }).map(function (t) { return t.subject.trim(); }).filter(Boolean); ex.forEach(function (e) { if (!b.some(function (x) { return subjKey(x) === subjKey(e); }) && b.indexOf(e) < 0) b = b.concat([e]); }); return b; }

  /* ===================== أدوات العرض ===================== */
  var IC = {
    home: ['M3 10.5L12 3l9 7.5', 'M5 9.5V20a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9.5'], cal: ['M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z', 'M4 10h16', 'M8 2v4', 'M16 2v4', 'M8 14h3', 'M8 17h6'],
    chat: ['M21 12a8 8 0 0 1-11.6 7.1L4 20.5l1.4-4.9A8 8 0 1 1 21 12z', 'M8.5 11h7', 'M8.5 14.5h4'], star: ['M12 3l2.8 5.7 6.2.9-4.5 4.4 1.1 6.2L12 17.3 6.4 20.2l1.1-6.2L3 9.6l6.2-.9z'],
    grid: ['M4 4h6v6H4z', 'M14 4h6v6h-6z', 'M4 14h6v6H4z', 'M14 14h6v6h-6z'], bell: ['M6 8a6 6 0 1 1 12 0c0 7 3 8 3 8H3s3-1 3-8', 'M10 20a2 2 0 0 0 4 0'], back: ['M9 6l6 6-6 6'], chev: ['M15 6l-6 6 6 6'],
    user: ['M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z', 'M4 21a8 8 0 0 1 16 0'], users: ['M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z', 'M2 21a7 7 0 0 1 14 0', 'M16 3.5a4 4 0 0 1 0 7.5', 'M22 21a7 7 0 0 0-4.5-6.5'],
    book: ['M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2z', 'M4 19V21', 'M8 7h7', 'M8 11h5'], clip: ['M9 4h6a1 1 0 0 1 1 1v1H8V5a1 1 0 0 1 1-1z', 'M8 5H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2', 'M8 12h8', 'M8 16h5'],
    absent: ['M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z', 'M12 7v5l3 2'], mega: ['M3 11v2a1 1 0 0 0 1 1h3l5 4V6L7 10H4a1 1 0 0 0-1 1z', 'M16 9a4 4 0 0 1 0 6', 'M19 6a8 8 0 0 1 0 12'],
    gear: ['M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z', 'M19.4 15a1.6 1.6 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.6 1.6 0 0 0-1.8-.3 1.6 1.6 0 0 0-1 1.5V21a2 2 0 0 1-4 0v-.1a1.6 1.6 0 0 0-1-1.5 1.6 1.6 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.6 1.6 0 0 0 .3-1.8 1.6 1.6 0 0 0-1.5-1H3a2 2 0 0 1 0-4h.1a1.6 1.6 0 0 0 1.5-1 1.6 1.6 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.6 1.6 0 0 0 1.8.3H9a1.6 1.6 0 0 0 1-1.5V3a2 2 0 0 1 4 0v.1a1.6 1.6 0 0 0 1 1.5 1.6 1.6 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.6 1.6 0 0 0-.3 1.8V9a1.6 1.6 0 0 0 1.5 1H21a2 2 0 0 1 0 4h-.1a1.6 1.6 0 0 0-1.5 1z'],
    out: ['M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4', 'M10 17l-5-5 5-5', 'M5 12h11'], moon: ['M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z'],
    school: ['M3 21h18', 'M5 21V9l7-5 7 5v12', 'M10 21v-5h4v5', 'M10 11h4'], phone: ['M5 4h3l2 5-2.5 1.5a11 11 0 0 0 6 6L15 14l5 2v3a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z'],
    info: ['M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z', 'M12 11v5', 'M12 8h.01'], id: ['M3 6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z', 'M9 11a2 2 0 1 0 0-4 2 2 0 0 0 0 4z', 'M6 16a3 3 0 0 1 6 0', 'M14 9h4', 'M14 13h3'],
    lock: ['M5 11h14v10H5z', 'M8 11V7a4 4 0 0 1 8 0v4'], teacher: ['M3 4h18v12H3z', 'M8 20h8', 'M12 16v4', 'M7 8h6', 'M7 11h4'], shield: ['M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z'],
    check: ['M5 12.5l4.5 4.5L19 7'], plus: ['M12 5v14', 'M5 12h14'], image: ['M4 5h16v14H4z', 'M4 16l5-5 4 4 3-3 4 4', 'M15.5 9a1.5 1.5 0 1 0 0-.01'],
    channel: ['M4 9v6', 'M8 7v10', 'M4 12h4l9-6v12l-9-6', 'M20 10v4'], file: ['M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z', 'M14 3v5h5', 'M9 13h6', 'M9 17h4'],
    share: ['M4 12v7a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-7', 'M12 3v12', 'M8 7l4-4 4 4'], like: ['M7 10v12', 'M15 5.88L14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88z'],
    link: ['M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71', 'M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71'], badge: ['M12 3l2.4 1.8 3-.2.9 2.8 2.5 1.7-1 2.9 1 2.9-2.5 1.7-.9 2.8-3-.2L12 21l-2.4-1.8-3 .2-.9-2.8-2.5-1.7 1-2.9-1-2.9 2.5-1.7.9-2.8 3 .2z', 'M8.5 12l2.5 2.5 4.5-5'],
    down: ['M6 9l6 6 6-6'], x: ['M6 6l12 12', 'M18 6L6 18'], refresh: ['M21 12a9 9 0 1 1-3-6.7', 'M21 4v5h-5']
  };
  function I(n, st) { return '<svg class="i" viewBox="0 0 24 24"' + (st ? ' style="' + st + '"' : '') + '>' + (IC[n] || []).map(function (d) { return '<path d="' + d + '"/>'; }).join('') + '</svg>'; }
  var TINTS = [['#E07F58', '#C4573A'], ['#5B8DEF', '#3F5FC4'], ['#4FB286', '#2E8B63'], ['#B07CE8', '#7D4FC4'], ['#F2B544', '#D9822B'], ['#4CB8C4', '#2B8C9A'], ['#E86A8A', '#C4456A'], ['#8A9BB0', '#5E6E82']];
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function bd(ic, ti, size) { var t = TINTS[ti % TINTS.length]; return '<div class="bd" style="background:linear-gradient(135deg,' + t[0] + ',' + t[1] + ')' + (size ? ';width:' + size + 'px;height:' + size + 'px;border-radius:' + Math.round(size * .32) + 'px' : '') + '">' + I(ic) + '</div>'; }
  function cnt(n, one, many) { return (n >= 3 && n <= 10) ? n + ' ' + many : n + ' ' + one; }
  function fmtDate(ts) { if (!ts) return ''; var d = new Date(+ts); return d.getDate() + ' ' + IQ_MONTHS[d.getMonth()] + ' ' + d.getFullYear(); }
  function ago(ts) {
    var s = Math.floor((Date.now() - ts) / 1000);
    if (s < 60) return 'الآن';
    if (s < 3600) { var m = Math.floor(s / 60); return m === 1 ? 'قبل دقيقة' : m === 2 ? 'قبل دقيقتين' : 'قبل ' + cnt(m, 'دقيقة', 'دقائق'); }
    if (s < 86400) { var h = Math.floor(s / 3600); return h === 1 ? 'قبل ساعة' : h === 2 ? 'قبل ساعتين' : 'قبل ' + cnt(h, 'ساعة', 'ساعات'); }
    var d = Math.floor(s / 86400); return d === 1 ? 'قبل يوم' : d === 2 ? 'قبل يومين' : d < 7 ? 'قبل ' + d + ' أيام' : fmtDate(ts);
  }
  function linkify(t) { return esc(t).replace(/(https?:\/\/[^\s<]+)/g, '<a class="lnk" href="$1" target="_blank" rel="noopener">$1</a>').replace(/\n/g, '<br>'); }
  function more(t, size) {
    var long = t.length > 260 || (t.match(/\n/g) || []).length > 6, id = 'm' + Math.random().toString(36).slice(2, 8);
    return '<div class="lh b6" style="font-size:' + (size || 15) + 'px"><span id="' + id + 's">' + linkify(long ? t.slice(0, 240).trim() + '…' : t) + '</span>' + (long ? '<span id="' + id + 'f" hidden>' + linkify(t) + '</span><div class="ca b8 t14 tap" data-more="' + id + '" style="padding:4px 0">عرض المزيد</div>' : '') + '</div>';
  }
  function today() { return AR_DAYS[new Date().getDay()]; }
  function greet() { return new Date().getHours() < 12 ? 'صباح الخير،' : 'مساء الخير،'; }
  function first(a) { return (a.name || '').trim().split(/\s+/)[0] || ''; }
  function roleName(r) { return { student: 'طالب', teacher: 'مدرّس', parent: 'ولي أمر', admin: 'الإدارة' }[r] || ''; }
  function who(a) { return a.role === 'parent' ? a.child : a.name; }
  function uid(a) { return a.createdAt != null && a.createdAt !== '' ? String(a.createdAt) : a.name; }
  function logoSrc() { return (Store.school && Store.school.logo) || 'logo.jpg'; }
  function av(img, size, isLogo) { return '<div class="av' + (img ? '' : ' lg') + '" style="width:' + size + 'px;height:' + size + 'px"><img src="' + esc(img || logoSrc()) + '" alt="" loading="lazy"></div>'; }
  var VB = '<span class="vb">' + I('check') + '</span>';
  function stageGrades(a) { var g = a.grade || ''; return ['1', '2', '3'].indexOf(g) > -1 ? ['1', '2', '3'] : ['4', '5'].indexOf(g) > -1 ? ['4', '5'] : [g]; }
  function head(title, sub, back) { return '<div style="padding:8px 0 6px">' + (back ? '<button class="circ gbtn tap" data-back style="width:44px;height:44px;margin-bottom:14px">' + I('back') + '</button>' : '') + '<div class="h1">' + esc(title) + '</div>' + (sub ? '<div class="t15 c2">' + esc(sub) + '</div>' : '') + '</div>'; }
  function empty(t) { return '<div class="gl ctr t15 c2">' + esc(t) + '</div>'; }
  function listCard(rows) { return '<div class="gl lc">' + rows.map(function (r, i) { return '<div class="li tap" ' + (r.go ? 'data-go="' + r.go + '"' : r.act ? 'data-act="' + r.act + '"' : '') + '>' + (r.img != null ? av(r.img, 44) : bd(r.ic, r.ti)) + '<div class="f1"><div class="t16 b7">' + esc(r.t) + '</div>' + (r.s ? '<div class="t13 c2">' + esc(r.s) + '</div>' : '') + '</div>' + (r.tr || I('chev', 'color:var(--tx3);width:18px')) + '</div>' + (i < rows.length - 1 ? '<div class="sp"></div>' : ''); }).join('') + '</div>'; }

  /* ===================== التنقّل ===================== */
  var Nav = { tab: 0, stack: [] };
  function tabsFor(a) {
    if (a.role === 'teacher') return [['الرئيسية', 'home', 'home'], ['الجدول', 'cal', 'sched'], ['المحادثات', 'chat', 'chats'], ['التحاضير', 'clip', 'plans'], ['المزيد', 'grid', 'more']];
    return [['الرئيسية', 'home', 'home'], ['الجدول', 'cal', 'sched'], ['المحادثات', 'chat', 'chats'], ['الدرجات', 'star', 'grades'], ['المزيد', 'grid', 'more']];
  }
  function go(r) { Nav.stack.push(r); render(true); }
  function back() { if (Nav.stack.length) Nav.stack.pop(); else if (Nav.tab) Nav.tab = 0; render(true); }
  W.addEventListener('popstate', function () { if (Store.acc && (Nav.stack.length || Nav.tab)) { back(); history.pushState(0, ''); } else if (!Store.acc && Login.step !== 'stage') { Login.back(); history.pushState(0, ''); } });

  /* ===================== الشاشات ===================== */
  var V = {};
  V.home = function (a) {
    var g = a.grade, h = '<div class="row" style="padding-top:6px"><div class="circ accb tap b8 t19" data-go="account">' + esc(first(a).slice(0, 1)) + '</div><div class="f1"></div><button class="circ gbtn tap" data-go="anns">' + I('bell') + '</button></div>';
    h += '<div><div class="big">' + greet() + '</div><div class="big ca">' + esc(first(a)) + '</div><div class="t15 c2">' + esc(today() + ' · ' + roleName(a.role) + (g ? ' · ' + gradeName(g) : '') + (a.role === 'teacher' && a.subject ? ' · ' + a.subject : '')) + '</div>' + (a.role === 'parent' && a.child ? '<div class="t14 c2">ولي أمر الطالب: ' + esc(a.child) + '</div>' : '') + '</div>';
    h += todayCard(g);
    var tiles = a.role === 'teacher' ? [['الجدول', 'cal', 'sched'], ['التحاضير', 'clip', 'plans'], ['الدرجات', 'star', 'grades'], ['الغيابات', 'absent', 'absence'], ['الإعلانات', 'mega', 'anns'], ['صفحة المدرسة', 'school', 'school']]
      : [['الدرجات', 'star', 'grades'], ['الغيابات', 'absent', 'absence'], ['التحاضير', 'clip', 'plans'], ['الإعلانات', 'mega', 'anns'], ['المحادثات', 'chat', 'chats'], ['القنوات', 'channel', 'channels'], ['صفحة المدرسة', 'school', 'school']];
    h += '<div class="tiles">' + tiles.map(function (t, i) { return '<div class="gl tap" data-go="' + t[2] + '">' + bd(t[1], i) + '<div class="t16 b8">' + t[0] + '</div></div>'; }).join('') + '</div>';
    var an = annsFor(a); if (an.length) h += '<div class="t19 b8">آخر الإعلانات</div>' + an.slice(0, 2).map(annCard).join('');
    return h;
  };
  function todayCard(g) {
    var day = today(), ls = ((Store.school && Store.school.schedule[g]) || {})[day] || [], hol = Store.school && Store.school.days[day];
    var h = '<div class="gl tap" data-go="sched"><div class="row">' + bd('cal', 0, 40) + '<div class="f1"><div class="t17 b8">حصص اليوم</div><div class="t13 c2">' + esc(day + (g ? ' · ' + gradeName(g) : '')) + '</div></div>' + I('chev', 'color:var(--tx3);width:20px') + '</div><div style="height:10px"></div>';
    if (hol && hol[0] === 'holiday') h += '<div class="t15 b8 ca">عطلة' + (hol[1] ? ' — ' + esc(hol[1]) : '') + '</div>';
    else if (!ls.length) h += '<div class="t14 c2">' + (day === 'الجمعة' || day === 'السبت' ? 'عطلة نهاية الأسبوع' : 'لا يوجد جدول منشور لهذا اليوم') + '</div>';
    else h += ls.map(function (s, i) { return '<div class="row" style="padding:4px 0;gap:10px"><div class="num" style="width:28px;height:28px">' + (i + 1) + '</div><div class="t15 b7">' + esc(s) + '</div></div>'; }).join('');
    return h + '</div>';
  }
  function annsFor(a) { var all = Store.school ? Store.school.anns : []; if (a.role === 'teacher') return all; return all.filter(function (n) { return n.target === 'all' || !n.target || gradeEq(a.grade, n.target) || n.target === a.grade || (n.target === 'student' && same(n.targetLabel, who(a))); }); }
  function annCard(n) { return '<div class="gl ann" style="padding:0">' + (n.image ? '<img src="' + esc(n.image) + '" data-img="' + esc(n.image) + '" alt="صورة">' : '') + '<div style="padding:16px"><div class="row" style="gap:10px">' + bd('mega', 0, 34) + '<div class="f1"><div class="b8" style="font-size:16.5px">' + esc(n.title) + '</div><div class="c3 b6" style="font-size:12.5px">' + esc([n.targetLabel, fmtDate(n.ts)].filter(Boolean).join(' · ')) + '</div></div></div>' + (n.desc ? '<div style="height:8px"></div>' + more(n.desc) : '') + '</div></div>'; }
  V.anns = function (a, b) {
    var l = annsFor(a), imp = Store.recs.filter(function (r) { return r.k === 'imp'; }).slice(0, 20);
    return head('الإعلانات', 'إعلانات وتبليغات المدرسة', b) + (!l.length && !imp.length ? empty('لا توجد إعلانات حالياً') : '') + imp.map(function (r) { return annCard({ title: S(r, 'title'), desc: S(r, 'body'), image: S(r, 'img'), targetLabel: S(r, 'from'), ts: r.ts }); }).join('') + l.map(annCard).join('');
  };
  V.sched = function (a, b) {
    var sc = (Store.school && Store.school.schedule[a.grade]) || {}, td = today(), h = head('الجدول الأسبوعي', gradeName(a.grade), b);
    if (!Object.keys(sc).length) return h + empty('لا يوجد جدول منشور لهذا الصف بعد');
    return h + DAYS5.map(function (d) {
      var ls = sc[d] || [], on = d === td;
      return '<div class="gl"><div class="row"><div class="f1 b8 t19' + (on ? ' ca' : '') + '">' + d + '</div>' + (on ? '<span class="pill accb">اليوم</span>' : '<span class="t13 c3">' + ls.length + ' حصص</span>') + '</div><div style="height:8px"></div>' +
        (ls.length ? ls.map(function (s, i) { return '<div class="row" style="padding:5px 0"><div class="num' + (on ? ' on' : '') + '">' + (i + 1) + '</div><div class="b7" style="font-size:15.5px">' + esc(s) + '</div></div>'; }).join('') : '<div class="t14 c2">لا توجد حصص</div>') + '</div>';
    }).join('');
  };
  var gradeSub = '';
  V.grades = function (a, b) {
    var l = Store.recs.filter(function (r) { return r.k === 'g'; }).filter(function (r) { return a.role === 'teacher' ? norm(S(r, 'by')) === norm(a.name) || (stageGrades(a).some(function (g) { return gradeEq(S(r, 'gr'), g); }) && subjKey(S(r, 's')) === subjKey(a.subject)) : same(who(a), S(r, 'n')); });
    var subs = []; l.forEach(function (r) { var s = S(r, 's'); if (s && subs.indexOf(s) < 0) subs.push(s); });
    var h = head('الدرجات', a.role === 'teacher' ? 'درجات مادتك · ' + a.subject : 'درجات ' + who(a), b);
    if (subs.length > 1) h += '<div class="chips"><span class="chip ' + (gradeSub ? 'gbtn' : 'on') + '" data-sub="">الكل</span>' + subs.map(function (s) { return '<span class="chip ' + (gradeSub === s ? 'on' : 'gbtn') + '" data-sub="' + esc(s) + '">' + esc(s) + '</span>'; }).join('') + '</div>';
    var sh = l.filter(function (r) { return !gradeSub || S(r, 's') === gradeSub; });
    if (!sh.length) h += empty('لا توجد درجات منشورة بعد');
    return h + sh.map(function (r) {
      var v = S(r, 'v'), n = parseFloat(v.replace(/[٠-٩]/g, function (c) { return c.charCodeAt(0) - 1632; })), col = isNaN(n) ? 'var(--acc)' : n >= 50 ? '#3E8A5A' : '#C0392B';
      return '<div class="gl" style="padding:14px"><div class="row"><div style="width:58px;height:58px;border-radius:18px;display:grid;place-items:center;font-size:20px;font-weight:800;color:' + col + ';background:color-mix(in srgb,' + col + ' 14%,transparent)">' + esc(v) + '</div><div class="f1"><div class="t16 b8 one">' + esc(a.role === 'teacher' ? S(r, 'n') : (S(r, 's') || 'مادة')) + '</div><div class="t13 c2">' + esc([a.role === 'teacher' ? S(r, 's') : '', S(r, 'ex'), S(r, 'nt')].filter(Boolean).join(' · ') || fmtDate(r.ts)) + '</div>' + (S(r, 'by') && a.role !== 'teacher' ? '<div class="c3 b6 one" style="font-size:12px">أ. ' + esc(S(r, 'by')) + ' · ' + fmtDate(r.ts) + '</div>' : '') + '</div></div></div>';
    }).join('');
  };
  V.absence = function (a, b) {
    var l = Store.recs.filter(function (r) { return r.k === 'a'; }).filter(function (r) { return a.role === 'teacher' ? stageGrades(a).some(function (g) { return gradeEq(S(r, 'gr'), g); }) : same(who(a), S(r, 'n')); });
    return head('الغيابات', a.role === 'teacher' ? stageGrades(a).map(gradeName).join('، ') : who(a), b) + (!l.length ? empty(a.role === 'teacher' ? 'لا توجد غيابات مسجلة' : 'لا توجد غيابات مسجلة 👏') : '') + l.map(function (r) {
      return '<div class="gl" style="padding:14px"><div class="row">' + bd('absent', 6, 40) + '<div class="f1"><div class="t16 b8 one">' + esc(a.role === 'teacher' ? S(r, 'n') : 'غياب يوم ' + S(r, 'd')) + '</div><div class="t13 c2">' + esc([a.role === 'teacher' ? S(r, 'd') : '', S(r, 'by') ? 'سجّله: ' + S(r, 'by') : '', fmtDate(r.ts)].filter(Boolean).join(' · ')) + '</div></div></div></div>';
    }).join('');
  };
  var plansExtra = [];
  V.plans = function (a, b) {
    var now = Date.now(), ids = {}, all = [];
    Store.recs.filter(function (r) { return r.k === 'lp'; }).concat(plansExtra).forEach(function (r) { if (!ids[r.id]) { ids[r.id] = 1; all.push(r); } });
    all = all.filter(function (r) { return !+r.exp || +r.exp > now; }).sort(function (x, y) { return (+y.ts || 0) - (+x.ts || 0); });
    var isT = a.role === 'teacher', myG = a.grade;
    if (a.role === 'parent') { var st = (Store.school ? Store.school.students : []).filter(function (s) { return sameStudentName(s.name, a.child); })[0]; if (st) myG = st.grade; }
    var l = all.filter(function (r) { return isT ? S(r, 'tid') === uid(a) || norm(S(r, 'by')) === norm(a.name) : (S(r, 'gr').slice(0, 1) === String(myG).slice(0, 1) || gradeEq(myG, S(r, 'gr').slice(0, 1))); });
    function left(exp) { var h = Math.floor((exp - Date.now()) / 3600000); return !exp ? '' : h < 1 ? 'ينتهي خلال أقل من ساعة' : h < 24 ? 'باقي ' + h + ' ساعة' : 'باقي ' + Math.floor(h / 24) + ' يوم'; }
    return head('تحاضير الدروس', isT ? 'منشوراتي · ' + a.subject : gradeName(myG), b) + (!l.length ? empty('لا توجد تحاضير منشورة حالياً') : '') + l.map(function (r) {
      return '<div class="gl"><div class="row">' + bd('clip', 3, 42) + '<div class="f1"><div class="t17 b8">' + esc(S(r, 'title') || 'تحضير') + '</div><div class="t13 c2">' + esc([S(r, 's'), S(r, 'by') ? 'الأستاذ ' + S(r, 'by') : '', isT ? gradeName(S(r, 'gr').slice(0, 1)) : ''].filter(Boolean).join(' · ')) + '</div></div></div>' + (S(r, 'd') ? '<div style="height:10px"></div>' + more(S(r, 'd'), 15.5) : '') + '<div class="c3 b6" style="font-size:12.5px;margin-top:8px">' + esc([ago(+r.ts), left(+r.exp || 0), +r.ed ? 'معدّل' : ''].filter(Boolean).join(' · ')) + '</div></div>';
    }).join('');
  };
  V.more = function (a) {
    var h = head('المزيد', '', null) + '<div class="gl tap" data-go="account" style="padding:14px"><div class="row"><div class="circ accb b8" style="width:54px;height:54px;font-size:22px">' + esc(first(a).slice(0, 1)) + '</div><div class="f1"><div class="t17 b8 one">' + esc(a.name) + '</div><div class="c2 b6" style="font-size:13.5px">' + esc(roleName(a.role) + (a.grade ? ' · ' + gradeName(a.grade) : '')) + '</div></div>' + I('chev', 'color:var(--tx3);width:20px') + '</div></div>';
    var items = [['الجدول الأسبوعي', 'cal', 'sched'], ['الغيابات', 'absent', 'absence']];
    if (a.role === 'teacher') items.push(['الدرجات', 'star', 'grades'], ['التحاضير', 'clip', 'plans']); else items.push(['التحاضير', 'clip', 'plans']);
    items.push(['الإعلانات', 'mega', 'anns'], ['القنوات', 'channel', 'channels'], ['صفحة المدرسة', 'school', 'school']);
    h += listCard(items.map(function (t, i) { return { t: t[0], ic: t[1], ti: i, go: t[2] }; }));
    h += listCard([{ t: 'الدعم', ic: 'phone', ti: 6, go: 'support' }, { t: 'الإعدادات', ic: 'gear', ti: 7, go: 'settings' }]);
    return h;
  };
  V.account = function (a, b) {
    var rows = [];
    if (a.grade) rows.push({ t: 'الصف', ic: 'school', ti: 1, s: gradeName(a.grade), tr: ' ' });
    if (a.role === 'teacher' && a.subject) rows.push({ t: 'المادة', ic: 'book', ti: 2, s: a.subject, tr: ' ' });
    if (a.role === 'parent' && a.child) rows.push({ t: 'الابن', ic: 'user', ti: 3, s: a.child, tr: ' ' });
    if (a.accountId) rows.push({ t: 'المعرّف', ic: 'id', ti: 4, s: a.accountId, tr: ' ' });
    return head('حسابي', '', b) + '<div class="col" style="align-items:center"><div class="circ accb b8" style="width:110px;height:110px;font-size:44px;box-shadow:0 14px 30px rgba(196,87,58,.35)">' + esc(first(a).slice(0, 1)) + '</div><div style="height:10px"></div><div class="b8 ctr" style="font-size:22px">' + esc(a.name) + '</div><div class="t14 c2">' + roleName(a.role) + '</div></div>' + (rows.length ? listCard(rows) : '');
  };
  V.settings = function (a, b) {
    var dk = D.documentElement.classList.contains('dk');
    return head('الإعدادات', '', b) + listCard([{ t: 'الوضع الليلي', ic: 'moon', ti: 3, act: 'dark', tr: '<div class="toggle' + (dk ? ' on' : '') + '"></div>' }, { t: 'تحديث البيانات', ic: 'refresh', ti: 2, act: 'refresh', s: 'جلب آخر الجداول والدرجات والمنشورات' }]) +
      listCard([{ t: 'تسجيل الخروج', ic: 'out', ti: 6, act: 'logout' }]) + '<div class="ctr t13 c3">تعليم الفارابي · نسخة الآيفون</div>';
  };
  V.support = function (a, b) {
    var s = Store.school || { phones: [], phoneLabels: [] };
    return head('الدعم', 'تواصل ويّا إدارة المدرسة', b) + (s.phones.filter(Boolean).length ? listCard(s.phones.filter(Boolean).map(function (p, i) { return { t: p, ic: 'phone', ti: 2, s: s.phoneLabels[i] || 'اتصال بالمدرسة', act: 'tel:' + p }; })) : empty('لا توجد أرقام منشورة'));
  };

  /* --- صفحة المدرسة بطابع فيسبوك (نفس SchoolPage بالأندرويد) --- */
  var EMS = ['👍', '❤️', '😆', '😢', '😡'], TBG = [[['#0AA6F5', '#3F6FD6'], '#fff'], [['#7F00FF', '#E100FF'], '#fff'], [['#FF512F', '#DD2476'], '#fff'], [['#11998E', '#38EF7D'], '#fff'], [['#F7971E', '#FFD200'], '#3A2A00'], [['#141E30', '#243B55'], '#fff'], [['#434343', '#000000'], '#fff'], [['#fff', '#fff'], '#14213D']];
  function media(r, t) { var out = objs(r.media).filter(function (m) { return m.t === t; }).map(function (m) { return S(m, 'd'); }); if (t === 'i' && S(r, 'img').length > 8) out.push(S(r, 'img')); return out.filter(Boolean); }
  function postMedia(r) {
    var h = '', ims = media(r, 'i'), vs = media(r, 'v'); if (S(r, 'vid')) vs.push(S(r, 'vid'));
    if (ims.length || vs.length) h += '<div class="md">' + ims.map(function (s) { return '<img src="' + esc(s) + '" data-img="' + esc(s) + '" loading="lazy" alt="صورة">'; }).join('') + vs.map(function (s) { return '<video src="' + esc(s) + '" controls playsinline preload="metadata"></video>'; }).join('') + '</div>';
    var md = r.md; if (md && S(md, 'th') && !ims.length) h += '<div class="md"><img src="' + esc(S(md, 'th')) + '" alt="صورة"></div>';
    return h;
  }
  function schoolPost(r, a) {
    var key = 'u' + okKey(uid(a)), likes = r.likes || {}, mine = likes[key] != null ? +likes[key] : -1, counts = [0, 0, 0, 0, 0];
    Object.keys(likes).forEach(function (k) { var v = +likes[k]; if (v >= 0 && v < 5) counts[v]++; });
    var tot = counts.reduce(function (x, y) { return x + y; }, 0), nc = list(r.comments).reduce(function (n, c) { return n + 1 + list(c && c.rp).length; }, 0), sh = r.shares ? Object.keys(r.shares).length : 0;
    var pin = S(r, 'pin') === '1' || S(r, 'pin') === 'true', t = S(r, 't'), tp = r.tp;
    var h = '<div class="gl post"><div class="ph row" style="gap:10px">' + av('', 44) + '<div class="f1"><div class="row" style="gap:5px"><div class="b8 one" style="font-size:15.5px">' + esc(Store.school ? Store.school.name : 'ثانوية الفارابي') + '</div>' + VB + '</div><div class="c3 b6" style="font-size:12.5px">' + (pin ? '📌 مثبّت · ' : '') + ago(+r.ts) + '</div></div></div>';
    if (tp && t) { var bg = TBG[+tp.b || 0] || TBG[0]; h += '<div class="tc" style="background:linear-gradient(135deg,' + bg[0][0] + ',' + bg[0][1] + ');color:' + bg[1] + ';font-size:' + Math.max(14, Math.min(40, +tp.s || 26)) + 'px">' + esc(t) + '</div>'; }
    else if (t) h += '<div class="tx">' + more(t) + '</div>';
    h += postMedia(r);
    if (tot || nc || sh) h += '<div class="sum">' + (tot ? '<span class="ems">' + [0, 1, 2, 3, 4].sort(function (x, y) { return counts[y] - counts[x]; }).filter(function (i) { return counts[i]; }).slice(0, 3).map(function (i) { return '<span>' + EMS[i] + '</span>'; }).join('') + '</span>&nbsp;&nbsp;' + tot : '') + '<span class="f1"></span>' + [nc ? nc + ' تعليق' : '', sh ? sh + ' مشاركة' : ''].filter(Boolean).join('  ·  ') + '</div>';
    h += '<div class="acts"><button data-like="' + esc(r.id) + '"' + (mine >= 0 ? ' style="color:var(--acc)"' : '') + '>' + (mine >= 0 ? '<span style="font-size:19px">' + EMS[mine] + '</span>' + ['أعجبني', 'أحببته', 'أضحكني', 'أحزنني', 'أغضبني'][mine] : I('like') + 'أعجبني') + '</button><button data-cm="' + esc(r.id) + '">' + I('chat') + 'تعليق</button><button data-share="' + esc(r.id) + '">' + I('share') + 'مشاركة</button></div></div>';
    return h;
  }
  var schoolTab = 'p';
  V.school = function (a, b) {
    var s = Store.school || { name: 'ثانوية الفارابي الأهلية للبنين', students: [], teachers: [], phones: [], phoneLabels: [], links: [], anns: [] };
    var posts = Store.recs.filter(function (r) { return r.k === 'p'; }).sort(function (x, y) { var px = S(x, 'pin') === '1' || S(x, 'pin') === 'true', py = S(y, 'pin') === '1' || S(y, 'pin') === 'true'; return px !== py ? (py ? 1 : -1) : (+y.ts || 0) - (+x.ts || 0); });
    var imgs = [], vids = posts.filter(function (r) { return media(r, 'v').length || S(r, 'vid'); }); posts.forEach(function (r) { imgs = imgs.concat(media(r, 'i')); });
    var phones = s.phones.filter(Boolean), links = s.links.filter(function (l) { return l[1]; }), ns = s.students.length, nt = s.teachers.length;
    function info(ic, t, sub, act) { return '<div class="info' + (act ? ' tap' : '') + '"' + (act ? ' data-act="' + esc(act) + '"' : '') + '>' + I(ic) + '<div class="f1"><div class="t15 b6"' + (act && !sub ? ' style="color:var(--fb)"' : '') + '>' + esc(t) + '</div>' + (sub ? '<div class="t13 c3 b6 one">' + esc(sub) + '</div>' : '') + '</div></div>'; }
    function hd(t, more, tab) { return '<div class="row"><div class="f1 t19 b8">' + t + '</div>' + (more ? '<span class="t15 b6 tap" style="color:var(--fb);padding:6px" data-stab="' + tab + '">' + more + '</span>' : '') + '</div>'; }
    function details(full) {
      var h = '<div style="padding:16px">' + hd(full ? 'نظرة عامة' : 'التفاصيل') + '<div style="height:4px"></div>' + info('info', 'الصفحة · مدرسة ثانوية أهلية');
      if (full && s.bio) h += '<div class="t15 b6 lh" style="padding:8px 0">' + linkify(s.bio) + '</div>';
      if (s.loc) h += info('school', s.loc, 'العنوان');
      h += info('users', cnt(ns, 'طالب', 'طلاب') + ' · ' + cnt(nt, 'مدرّس', 'مدرّسين'));
      (full ? phones : phones.slice(0, 1)).forEach(function (p, i) { h += info('phone', p, s.phoneLabels[i] || 'اتصال بالمدرسة', 'tel:' + p); });
      (full ? links : links.slice(0, 1)).forEach(function (l) { h += info('link', l[0] || l[1], l[0] ? l[1] : '', 'url:' + l[1]); });
      if (!full) h += '<div style="height:6px"></div><div class="fbb tap" data-stab="a">عرض المزيد عن المدرسة</div>';
      return h + '</div>';
    }
    function grid(l, n) { return '<div class="grid3">' + l.slice(0, n).map(function (x) { return '<img src="' + esc(x) + '" data-img="' + esc(x) + '" loading="lazy" alt="صورة">'; }).join('') + '</div>'; }
    function plist(l, e) { return (!l.length ? '<div style="padding:16px">' + empty(e) + '</div>' : '') + l.slice(0, 30).map(function (r) { return '<div style="padding:5px 10px">' + schoolPost(r, a) + '</div>'; }).join(''); }
    var h = '<div style="position:relative"><div class="cover">' + (s.cover ? '<img src="' + esc(s.cover) + '" data-img="' + esc(s.cover) + '" alt="الغلاف">' : '<div class="c1"></div><div class="c2"></div><div class="ci">' + I('school') + '</div>') + '</div>' + (b ? '<button class="bk tap" data-back>' + I('back') + '</button>' : '') + '<div class="pp">' + av('', 132) + '</div></div>';
    h += '<div style="padding:8px 16px 14px;display:flex;flex-direction:column;gap:6px"><div class="row" style="gap:6px"><div class="b8" style="font-size:25px;line-height:1.4">' + esc(s.name) + '</div><span class="vb" style="width:22px;height:22px">' + I('check') + '</span></div>';
    h += '<div class="t15 c2"><b class="b8" style="color:var(--tx)">' + ns + '</b> ' + (ns >= 3 && ns <= 10 ? 'طلاب' : 'طالب') + '  ·  <b class="b8" style="color:var(--tx)">' + nt + '</b> ' + (nt >= 3 && nt <= 10 ? 'مدرّسين' : 'مدرّس') + '  ·  <b class="b8" style="color:var(--tx)">' + posts.length + '</b> ' + (posts.length >= 3 && posts.length <= 10 ? 'منشورات' : 'منشور') + '</div>';
    if (s.bio) h += '<div class="t15 b6">' + linkify(s.bio.split('\n')[0].slice(0, 140)) + '</div>';
    h += '<div class="row" style="gap:8px;margin-top:4px">' + (phones.length ? '<div class="fbb main f1 tap" data-act="tel:' + esc(phones[0]) + '">' + I('phone') + 'اتصال</div>' : '<div class="fbb main f1 tap" data-stab="a">' + I('info') + 'حول المدرسة</div>') + '<div class="fbb f1 tap" data-act="shareschool">' + I('share') + 'مشاركة</div><div class="fbb tap" style="width:42px;padding:0" data-stab="a">' + I('info') + '</div></div></div>';
    h += '<div class="hr"></div><div class="ftabs">' + [['p', 'المنشورات'], ['a', 'حول'], ['i', 'الصور'], ['v', 'الفيديوهات']].map(function (t) { return '<button class="' + (schoolTab === t[0] ? 'on' : '') + '" data-stab="' + t[0] + '">' + t[1] + '</button>'; }).join('') + '</div><div class="sep8"></div>';
    if (schoolTab === 'a') { h += details(true); if (s.anns.length) h += '<div class="sep8"></div><div style="padding:16px;display:flex;flex-direction:column;gap:10px">' + hd('إعلانات المدرسة') + s.anns.slice(0, 5).map(annCard).join('') + '</div>'; }
    else if (schoolTab === 'i') h += '<div style="padding:12px;display:flex;flex-direction:column;gap:10px">' + hd('الصور') + (imgs.length ? grid(imgs, 60) : empty('لا توجد صور بعد')) + '</div>';
    else if (schoolTab === 'v') h += '<div style="padding:14px 16px 4px">' + hd('الفيديوهات') + '</div>' + plist(vids, 'لا توجد فيديوهات بعد');
    else { h += details(false); if (imgs.length) h += '<div class="sep8"></div><div style="padding:16px;display:flex;flex-direction:column;gap:10px">' + hd('الصور', 'عرض الكل', 'i') + grid(imgs, 6) + '</div>'; h += '<div class="sep8"></div><div style="padding:14px 16px 4px">' + hd('المنشورات') + '</div>' + plist(posts, 'لا توجد منشورات بعد'); }
    return h;
  };
  V.school.flat = true;

  /* --- القنوات (نفس Channels.kt) --- */
  function isMember(ch, a) { return !!(ch.m && ch.m['u' + okKey(uid(a))]); }
  function isSys(ch) { return S(ch, 'sys') === 'true' || S(ch, 'sys') === '1' || S(ch, 's') === 'school'; }
  function channelsFor(a) { return Store.recs.filter(function (r) { return r.k === 'ch'; }).filter(function (ch) { var g = S(ch, 'gr'); return S(ch, 'o') === uid(a) || isMember(ch, a) || S(ch, 's') === 'school' || !g || (a.role !== 'parent' && gradeEq(a.grade, g)) || g === a.grade; }).sort(function (x, y) { return ((S(y, 's') === 'school') - (S(x, 's') === 'school')) || (isMember(y, a) - isMember(x, a)) || ((+y.ts || 0) - (+x.ts || 0)); }); }
  V.channels = function (a, b) {
    var l = channelsFor(a);
    return head('القنوات', 'قنوات المواد والمدرسة', b) + (!l.length ? empty('لا توجد قنوات بعد') : listCard(l.map(function (ch) { var last = Store.recs.filter(function (r) { return r.k === 'cp' && S(r, 'ch') === ch.id; })[0]; return { t: S(ch, 'cn') || 'قناة', img: S(ch, 'img'), s: last ? (S(last, 't') || 'صورة').split('\n')[0].slice(0, 60) : (S(ch, 'cd') || cnt(ch.m ? Object.keys(ch.m).length : 0, 'مشترك', 'مشتركين')), go: 'chan:' + ch.id, tr: (isSys(ch) || S(ch, 'vf') === '1' ? VB : '') + I('chev', 'color:var(--tx3);width:18px') }; })));
  };
  var chanTab = 0;
  V.chan = function (a, b, id) {
    var ch = Store.recs.filter(function (r) { return r.id == id && r.k === 'ch'; })[0]; if (!ch) return head('القناة', '', b) + empty('القناة غير موجودة');
    var posts = Store.recs.filter(function (r) { return r.k === 'cp' && S(r, 'ch') === String(id); }), name = S(ch, 'cn') || 'قناة', slug = S(ch, 's');
    var med = posts.filter(function (r) { return /^(data:image|http)/.test(S(r, 'img')); }), links = []; posts.forEach(function (r) { (S(r, 't').match(/https?:\/\/\S+/g) || []).forEach(function (u) { if (links.indexOf(u) < 0) links.push(u); }); });
    var h = '<div style="position:relative"><div class="ch-cover"><div class="c1 cover" style="position:absolute;width:150px;height:150px;border-radius:50%;background:rgba(255,255,255,.14);left:-40px;bottom:-40px"></div></div><button class="bk tap" data-back>' + I('back') + '</button><div style="position:absolute;bottom:-44px;right:18px;width:92px;height:92px;border-radius:50%;background:var(--w1);padding:4px">' + av(S(ch, 'img'), 84) + '</div></div>';
    h += '<div style="padding:52px 18px 10px;display:flex;flex-direction:column;gap:6px"><div class="row" style="gap:6px"><div class="b8" style="font-size:22px">' + esc(name) + '</div>' + (isSys(ch) || S(ch, 'vf') === '1' ? '<span class="vb" style="width:20px;height:20px">' + I('check') + '</span>' : '') + '</div>';
    var meta = [slug ? 'c.m/' + slug : '', S(ch, 'gr') ? gradeName(S(ch, 'gr')) : '', S(ch, 'on')].filter(Boolean); if (meta.length) h += '<div class="c2 b6" style="font-size:13.5px">' + esc(meta.join(' · ')) + '</div>';
    if (S(ch, 'cd')) h += '<div class="t15 b6">' + linkify(S(ch, 'cd')) + '</div>';
    h += '<div class="row c2 b7" style="gap:16px;font-size:13.5px"><span>' + cnt(ch.m ? Object.keys(ch.m).length : 0, 'مشترك', 'مشتركين') + '</span><span>' + cnt(posts.length, 'منشور', 'منشورات') + '</span><span>' + cnt(med.length, 'صورة', 'صور') + '</span></div></div>';
    if (S(ch, 'ps') === '1') h += '<div style="padding:0 16px 10px"><div class="msg">القناة موقوفة مؤقتاً من الإدارة</div></div>';
    h += '<div class="seg">' + ['المنشورات', 'الوسائط', 'الروابط'].map(function (t, i) { return '<button class="' + (chanTab === i ? 'on' : '') + '" data-ctab="' + i + '">' + t + '</button>'; }).join('') + '</div><div style="padding:12px;display:flex;flex-direction:column;gap:10px">';
    if (chanTab === 1) h += med.length ? '<div class="grid3">' + med.map(function (r) { return '<img src="' + esc(S(r, 'img')) + '" data-img="' + esc(S(r, 'img')) + '" alt="صورة">'; }).join('') + '</div>' : empty('لا توجد وسائط بعد');
    else if (chanTab === 2) h += links.length ? listCard(links.map(function (u) { return { t: u.replace(/^https?:\/\//, '').slice(0, 40), ic: 'link', ti: 1, act: 'url:' + u }; })) : empty('لا توجد روابط بعد');
    else h += (!posts.length ? empty('لا توجد منشورات بعد') : '') + posts.slice(0, 40).map(function (r) {
      var rx = r.rx || {}, c = {}; Object.keys(rx).forEach(function (k) { var e = rx[k]; c[e] = (c[e] || 0) + 1; });
      return '<div class="gl post"><div class="ph row" style="gap:10px">' + av(S(ch, 'img'), 40) + '<div class="f1"><div class="b8 one t15">' + esc(name) + '</div><div class="c3 b6" style="font-size:12.5px">' + ago(+r.ts) + (r.vw ? ' · 👁 ' + Object.keys(r.vw).length : '') + '</div></div></div>' + (S(r, 't') ? '<div class="tx">' + more(S(r, 't')) + '</div>' : '') + postMedia(r) + (Object.keys(c).length ? '<div class="sum" style="gap:6px">' + Object.keys(c).map(function (e) { return '<span class="pill gbtn">' + esc(e) + ' ' + c[e] + '</span>'; }).join('') + '</div>' : '') + '</div>';
    }).join('');
    return h + '</div>';
  };
  V.chan.flat = true;
  V.chats = function (a, b) {
    var l = channelsFor(a).slice(0, 6);
    return head('المحادثات', 'القنوات وجروبات الصف', b) + '<div class="t17 b8">القنوات</div>' + (l.length ? listCard(l.map(function (ch) { return { t: S(ch, 'cn') || 'قناة', img: S(ch, 'img'), s: S(ch, 'cd') || cnt(ch.m ? Object.keys(ch.m).length : 0, 'مشترك', 'مشتركين'), go: 'chan:' + ch.id }; })) : empty('لا توجد قنوات بعد')) +
      '<div class="gl t14 c2 lh">💬 محادثات الجروبات والرسائل الخاصة: نكملها بالتحديث الجاي لنسخة الآيفون. لحد ذاك تكدر تستخدمها من تطبيق الأندرويد أو الموقع.</div>';
  };

  /* ===================== تسجيل الدخول (نفس LoginFlow) ===================== */
  var Login = { step: 'stage', stage: ls('afw_stage') || '', f: {}, msg: '', busy: false, pmode: 'new',
    back: function () { this.step = ['roles'].indexOf(this.step) > -1 ? 'stage' : this.step === 'stage' ? 'stage' : 'roles'; this.msg = ''; render(true); } };
  function fld(k, hint, ic, type) { return '<label class="fld">' + I(ic) + '<input data-f="' + k + '" placeholder="' + hint + '" value="' + esc(Login.f[k] || '') + '"' + (type ? ' type="' + type + '"' : '') + ' autocomplete="off"></label>'; }
  function gradePick(k, grades) { return '<div class="col" style="gap:8px"><div class="t14 b7 c2">الصف</div><div class="gp">' + grades.map(function (g) { var p = gradeName(g).split(' '); return '<button class="' + (Login.f[k] === g ? 'on' : '') + '" data-gp="' + k + ':' + g + '"><b>' + p[0] + '</b><small>' + (p.slice(1).join(' ')) + '</small></button>'; }).join('') + '</div></div>'; }
  function roleRow(t, s, ic, ti, step) { return '<div class="gl tap" style="padding:14px" data-step="' + step + '"><div class="row" style="gap:14px">' + bd(ic, ti, 50) + '<div class="f1"><div class="t18 b8">' + t + '</div><div class="c2 b6" style="font-size:13.5px">' + s + '</div></div>' + I('chev', 'color:var(--tx3);width:20px') + '</div></div>'; }
  function loginView() {
    var L = Login, grades = L.stage === 'prep' ? ['4', '5'] : ['1', '2', '3'], h = '', msg = L.msg ? '<div class="msg">' + esc(L.msg) + '</div>' : '';
    var btn = function (t) { return msg + '<button class="prim" data-login' + (L.busy ? ' disabled' : '') + '>' + (L.busy ? 'جاري التحقق...' : t) + '</button>'; };
    if (L.step === 'stage') {
      h = '<div style="height:16px"></div><div class="col" style="align-items:center"><div class="av lg" style="width:108px;height:108px;border:4px solid #fff;box-shadow:0 14px 30px rgba(0,0,0,.18)"><img src="logo.jpg" alt=""></div></div>' +
        '<div class="h1 ctr" style="line-height:42px">ثانوية الفارابي الأهلية</div><div class="t15 c2 ctr">أهلاً بك، اختر مرحلتك الدراسية</div>' +
        roleRow('المرحلة المتوسطة', 'الأول · الثاني · الثالث متوسط', 'school', 0, 'stage:mid') + roleRow('المرحلة الإعدادية', 'الرابع العلمي · الخامس العلمي', 'book', 1, 'stage:prep') +
        '<div class="gl t13 c2 lh ctr">الإدارة: لوحة الإدارة متوفرة بتطبيق الأندرويد</div>';
    } else if (L.step === 'roles') {
      h = head(L.stage === 'prep' ? 'المرحلة الإعدادية' : 'المرحلة المتوسطة', 'اختر نوع حسابك', 1) + roleRow('طالب', 'ادخل بمعرّفك وكلمة السر', 'user', 0, 'student') + roleRow('مدرّس', 'ادخل بمعرّف المدرّس ومادتك', 'teacher', 1, 'teacher') + roleRow('ولي أمر', 'تابع درجات وغيابات ابنك', 'users', 2, 'parent');
    } else if (L.step === 'student') {
      h = head('دخول الطالب', 'اكتب بياناتك كما أعطتها لك الإدارة', 1) + '<div class="gl col" style="gap:12px">' + fld('name', 'الاسم الثلاثي', 'user') + fld('id', 'معرّف الطالب', 'id') + fld('pw', 'كلمة السر', 'lock', 'password') + gradePick('g', grades) + '</div>' + btn('دخول');
    } else if (L.step === 'teacher') {
      var sub = L.f.sub || '';
      h = head('دخول المدرّس', 'اكتب بياناتك كما بسجل الإدارة', 1) + '<div class="gl col" style="gap:12px">' + fld('name', 'الاسم الثلاثي', 'user') + fld('id', 'معرّف المدرّس', 'id') + gradePick('g', grades) +
        '<div class="fld tap" data-subpick>' + I('book') + '<div class="f1 t15 ' + (sub ? 'b8' : 'b6 c3') + '">' + esc(sub || 'اختيار المادة') + '</div>' + I('down', 'color:var(--tx3);width:18px') + '</div></div>' + btn('دخول');
    } else if (L.step === 'parent') {
      h = head('دخول ولي الأمر', 'تابع ابنك من حسابك', 1) + '<div class="chips"><span class="chip ' + (L.pmode === 'new' ? 'on' : 'gbtn') + '" data-pmode="new">تسجيل جديد</span><span class="chip ' + (L.pmode === 'prev' ? 'on' : 'gbtn') + '" data-pmode="prev">مسجّل سابقاً</span></div>';
      h += L.pmode === 'new' ? '<div class="gl col" style="gap:12px">' + fld('pn', 'اسمك (ولي الأمر)', 'user') + fld('ch', 'اسم الابن الثلاثي', 'users') + gradePick('g', grades) + fld('ph', 'رقم الهاتف بعد 964+', 'phone', 'tel') + fld('code', 'معرّف الابن أو كلمة السر', 'id') + '</div>'
        : '<div class="gl col" style="gap:12px">' + fld('ch', 'اسم الابن الثلاثي', 'users') + fld('pw', 'كلمة سر الابن', 'lock', 'password') + fld('me', 'اسمك (إذا للطالب أكثر من ولي أمر)', 'user') + '</div>';
      h += btn('دخول');
    }
    return h;
  }
  function doLogin() {
    var L = Login, f = L.f, p;
    if (L.step === 'student') p = Auth.student(f.name || '', f.id || '', f.pw || '', f.g || '');
    else if (L.step === 'teacher') p = Auth.teacher(f.name || '', f.id || '', f.g || '', f.sub || '');
    else if (L.pmode === 'new') p = Auth.parentNew(f.pn || '', f.ch || '', f.g || '', f.ph || '', f.code || '');
    else p = Auth.parentPrev(f.ch || '', f.pw || '', f.me || '');
    L.busy = true; L.msg = ''; render();
    p.then(function (r) { L.busy = false; if (r.acc) { Store.acc = r.acc; ls('afw_acc', JSON.stringify(r.acc)); L.f = {}; L.step = 'stage'; Nav.tab = 0; Nav.stack = []; render(true); refreshRecs().then(function () { render(); }); } else { L.msg = r.err; render(); } }, function () { L.busy = false; L.msg = 'صار خطأ، حاول مرة ثانية'; render(); });
  }

  /* ===================== الرسم والأحداث ===================== */
  var app = D.getElementById('app');
  function sheet(title, items, sel, cb) {
    var s = D.createElement('div'); s.className = 'sheet';
    s.innerHTML = '<div><div class="t19 b8" style="margin-bottom:10px">' + esc(title) + '</div>' + listCard(items.map(function (t, i) { return { t: t, ic: 'book', ti: i, act: 'pick:' + i, tr: t === sel ? I('check', 'color:var(--acc)') : ' ' }; })) + '</div>';
    s.addEventListener('click', function (e) { var x = e.target.closest('[data-act]'); if (x) { cb(items[+x.dataset.act.split(':')[1]]); } s.remove(); });
    D.body.appendChild(s);
  }
  function render(scrollTop) {
    var a = Store.acc, h, flat = false;
    if (!a) { h = '<div class="pg' + (scrollTop ? ' an' : '') + '">' + loginView() + '</div>'; app.innerHTML = h; var tb0 = D.getElementById('tb'); if (tb0) tb0.remove(); var tf0 = D.getElementById('tbf'); if (tf0) tf0.remove(); if (scrollTop) W.scrollTo(0, 0); return; }
    var tabs = tabsFor(a), top = Nav.stack[Nav.stack.length - 1], key = top || tabs[Nav.tab][2], arg = '';
    if (key.indexOf(':') > 0) { arg = key.slice(key.indexOf(':') + 1); key = key.slice(0, key.indexOf(':')); }
    var fn = V[key] || V.home; flat = !!fn.flat;
    h = fn(a, top ? true : null, arg);
    app.innerHTML = '<div class="pg' + (flat ? ' flat' : '') + (scrollTop ? ' an' : '') + '">' + h + '</div>';
    var tb = D.getElementById('tb');
    if (!tb) { var f = D.createElement('div'); f.id = 'tbf'; D.body.appendChild(f); tb = D.createElement('nav'); tb.id = 'tb'; D.body.appendChild(tb); }
    tb.innerHTML = tabs.map(function (t, i) { return '<button class="' + (!top && i === Nav.tab ? 'on' : '') + '" data-tab="' + i + '"><div class="ic">' + I(t[1]) + '</div><span>' + t[0] + '</span></button>'; }).join('');
    if (scrollTop) W.scrollTo(0, 0);
  }
  D.addEventListener('input', function (e) { var k = e.target.dataset && e.target.dataset.f; if (k) Login.f[k] = e.target.value; });
  D.addEventListener('click', function (e) {
    var t = e.target.closest('[data-tab],[data-go],[data-back],[data-step],[data-gp],[data-login],[data-subpick],[data-pmode],[data-act],[data-more],[data-img],[data-stab],[data-ctab],[data-sub],[data-like],[data-share],[data-cm]');
    if (!t) return; var d = t.dataset;
    if (d.tab != null) { Nav.stack = []; Nav.tab = +d.tab; render(true); }
    else if (d.go) go(d.go);
    else if (d.back != null) { if (Store.acc) back(); else Login.back(); }
    else if (d.step) { if (d.step.indexOf('stage:') === 0) { Login.stage = d.step.slice(6); ls('afw_stage', Login.stage); Login.step = 'roles'; } else Login.step = d.step; Login.msg = ''; Login.f = {}; render(true); }
    else if (d.gp) { var p = d.gp.split(':'); if (Login.f[p[0]] !== p[1]) Login.f.sub = ''; Login.f[p[0]] = p[1]; render(); }
    else if (d.login != null) doLogin();
    else if (d.subpick != null) { if (!Login.f.g) { Login.msg = 'اختر الصف أولاً حتى تطلع مواده'; render(); return; } sheet('مواد ' + gradeName(Login.f.g), subjectsFor(Login.f.g), Login.f.sub, function (s) { Login.f.sub = s; Login.msg = ''; render(); }); }
    else if (d.pmode) { Login.pmode = d.pmode; Login.msg = ''; render(); }
    else if (d.more) { var s = D.getElementById(d.more + 's'), f = D.getElementById(d.more + 'f'); var open = f.hidden; f.hidden = !open; s.hidden = open; t.textContent = open ? 'عرض أقل' : 'عرض المزيد'; }
    else if (d.img) { var v = D.createElement('div'); v.id = 'vw'; v.innerHTML = '<img src="' + esc(d.img) + '" alt="">'; v.onclick = function () { v.remove(); }; D.body.appendChild(v); }
    else if (d.stab) { schoolTab = d.stab; render(); }
    else if (d.ctab) { chanTab = +d.ctab; render(); }
    else if (d.sub != null) { gradeSub = d.sub; render(); }
    else if (d.share || d.act === 'shareschool') { var tx = (Store.school ? Store.school.name : '') + (d.share ? '\n\n' + S(Store.recs.filter(function (r) { return r.id == d.share; })[0], 't') : ''); if (navigator.share) navigator.share({ text: tx.trim() }).catch(function () { }); }
    else if (d.like || d.cm) { toast('التفاعل والتعليق بالتحديث الجاي لنسخة الآيفون'); }
    else if (d.act) {
      var x = d.act;
      if (x.indexOf('tel:') === 0) location.href = x;
      else if (x.indexOf('url:') === 0) W.open(x.slice(4), '_blank');
      else if (x === 'dark') { var dk = !D.documentElement.classList.contains('dk'); D.documentElement.classList.toggle('dk', dk); ls('afw_dark', dk ? '1' : '0'); setMeta(); render(); }
      else if (x === 'refresh') { toast('جاري التحديث...'); Promise.all([refreshSchool(), refreshRecs()]).then(function (r) { toast(r[0] || r[1] ? 'تم التحديث ✓' : 'تعذّر التحديث، تأكد من الإنترنت'); render(); }); }
      else if (x === 'logout') { if (confirm('تسجيل الخروج من هذا الجهاز؟')) { Store.acc = null; ls('afw_acc', null); Nav.stack = []; Nav.tab = 0; Login.step = 'stage'; render(true); } }
    }
  });
  function toast(t) { var o = D.getElementById('toast'); if (o) o.remove(); o = D.createElement('div'); o.id = 'toast'; o.textContent = t; o.style.cssText = 'position:fixed;left:16px;right:16px;bottom:calc(env(safe-area-inset-bottom,0px) + 100px);z-index:60;text-align:center;font-weight:700;font-size:14px;padding:12px 16px;border-radius:18px;background:rgba(43,36,32,.88);color:#fff;-webkit-backdrop-filter:blur(12px);backdrop-filter:blur(12px);max-width:560px;margin:0 auto'; D.body.appendChild(o); setTimeout(function () { o.remove(); }, 2600); }
  function setMeta() { var m = D.querySelector('meta[name=theme-color]'); if (m) m.content = D.documentElement.classList.contains('dk') ? '#1D1A17' : '#F5EFE4'; }

  /* ===================== التشغيل ===================== */
  if (ls('afw_dark') === '1') D.documentElement.classList.add('dk'); setMeta();
  loadCached(); render(true); history.pushState(0, '');
  refreshSchool().then(function (ok) { if (ok) render(); });
  if (Store.acc) refreshRecs().then(function (ok) { if (ok) render(); });
  setInterval(function () { if (Store.acc && D.visibilityState === 'visible') refreshRecs().then(function (ok) { if (ok && !D.querySelector('input:focus,.sheet,#vw')) render(); }); }, 60000);
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(function () { });
  W.AFW = { Store: Store, render: render, Auth: Auth };
})();
