/* af-grades2.js — إصلاح الدرجات: (1) المدرس ما عاد ينمنع إذا الاسم مو حرفياً بقائمة الطلاب: يختار من قائمة (الطلاب المسجلين + حسابات الطلاب)
   وإذا ما لقى الاسم يسأله «تحفظ بهذا الاسم؟» بدل ما يرفض بصمت. (2) كل درجة تحمل معرّف الطالب sid، ويستلمها الطالب/ولي الأمر بالمعرّف أو بتطابق ذكي للاسم
   (ترتيب الأسماء وزيادة الاسم الثالث ما تفرق)، فتصل الدرجات حتى لو الاسم مكتوب بصيغة مختلفة. */
(function () {
  'use strict';

  /* ---------- أدوات مشتركة ---------- */
  function nz(s) { return String(s == null ? '' : s).replace(/[ً-ٟـ]/g, '').replace(/[أإآٱ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه').replace(/\s+/g, ' ').trim().toLowerCase(); }
  var STOP = { 'بن': 1, 'ابن': 1, 'ال': 1, 'ابو': 1, 'ام': 1, 'عبد': 0 };
  function toks(s) { return nz(s).split(' ').filter(function (t) { return t && t.length > 1 && !STOP[t]; }); }
  /* تطابق ذكي: مطابقة تامة، أو احتواء (أكثر من 4 حروف)، أو تشارك كلمتين فأكثر (الاسم الأول والثاني) */
  function match(a, b) {
    var x = nz(a), y = nz(b); if (!x || !y) return false;
    if (x === y) return true;
    if (x.length > 4 && y.length > 4 && (x.indexOf(y) > -1 || y.indexOf(x) > -1)) return true;
    var ta = toks(a), tb = toks(b); if (ta.length < 2 || tb.length < 2) return false;
    var c = 0; ta.forEach(function (t) { if (tb.indexOf(t) > -1) c++; });
    return c >= 2 && c >= Math.min(ta.length, tb.length) - 1;
  }
  function sidOf(a) { return String(a.createdAt || a.name); }
  /* قائمة طلاب الصف: المسجلون بقائمة المدرسة + حسابات الطلاب بنفس الصف (بدون تكرار) */
  function studentsOf(g, roster, accts) {
    var out = [], g0 = String(g);
    (roster || []).forEach(function (s) { if (s && (g0 === '*' || String(s.grade) === g0) && s.name) out.push({ name: s.name, sid: '', gr: String(s.grade) }); });
    (accts || []).forEach(function (a) {
      if (!a || a.role !== 'student' || a.kicked || (g0 !== '*' && String(a.grade) !== g0) || !a.name) return;
      var hit = out.filter(function (o) { return match(o.name, a.name); })[0];
      if (hit) { if (!hit.sid) hit.sid = sidOf(a); } else out.push({ name: a.name, sid: sidOf(a), gr: String(a.grade) });
    });
    return out;
  }
  function find(typed, g, roster, accts) {
    var L = studentsOf(g, roster, accts), n = nz(typed);
    var ex = L.filter(function (o) { return nz(o.name) === n; })[0]; if (ex) return ex;
    var m = L.filter(function (o) { return match(o.name, typed); });
    if (m.length === 1) return m[0];
    if (!m.length && String(g) !== '*') return find(typed, '*', roster, accts);
    if (m.length > 1) { var best = m.slice().sort(function (p, q) { return Math.abs(nz(p.name).length - n.length) - Math.abs(nz(q.name).length - n.length); })[0]; return best; }
    return null;
  }
  function accts() { try { return (JSON.parse(localStorage.getItem('alfarabi_db_v1') || '{}').accounts) || []; } catch (e) { return []; } }
  window.afNameMatch = match;
  window.afStudentsOf = studentsOf;
  window.afFindStudent = find;
  window.afCanon = function (typed, g) { var r = []; try { r = (window.SD && window.SD.students) || []; } catch (e) { } var s = find(typed, g, r, accts()); return s ? s.name : ''; };
  window.afGr = function (typed, g) { var r = []; try { r = (window.SD && window.SD.students) || []; } catch (e) { } var s = find(typed, g, r, accts()); return s && s.gr || ''; };
  window.afSid = function (typed, g) { var r = []; try { r = (window.SD && window.SD.students) || []; } catch (e) { } var s = find(typed, g, r, accts()); return s && s.sid || ''; };

  /* ---------- تعديل واجهة المستخدم (طالب/مدرس/ولي أمر) ---------- */
  try {
    var src = window.userMain && window.userMain.toString();
    if (src) {
      var n0 = 0;
      function r(a, b) { if (src.indexOf(a) < 0) { try { console.warn('af-grades2 miss: ' + a.slice(0, 60)); } catch (e) { } return; } src = src.split(a).join(b); n0++; }
      /* وصول الدرجة للطالب/ولي الأمر: بالمعرّف أو بتطابق ذكي */
      r("function rel(r){if(U.role==='teacher'||U.role==='admin')return true;return same(U.role==='parent'?U.child:U.name,r.n)}",
        "function rel(r){if(U.role==='teacher'||U.role==='admin')return true;var me=U.role==='parent'?U.child:U.name;if(U.role==='student'&&r.sid&&String(r.sid)===String(uid))return true;return same(me,r.n)||P.afNameMatch(me,r.n)}");
      /* قائمة الأسماء المقترحة للمدرس: طلاب القائمة + حسابات الطلاب */
      r("$('gl').innerHTML=SD.students.filter(function(s){return String(s.grade)===g1}).map(function(s){return '<option value=\"'+esc(s.name)+'\">'}).join('')",
        "$('gl').innerHTML=P.afStudentsOf(g1,SD.students,DB().accounts).map(function(s){return '<option value=\"'+esc(s.name)+'\">'}).join('')");
      /* بدل الرفض الصامت: نبحث بذكاء، وإذا ما لقينا نسأل المدرس */
      r("var st=SD.students.filter(function(s){return String(s.grade)===g1&&P._nn(s.name)===P._nn(n)})[0];if(!st)return toast('هذا الاسم غير موجود ضمن طلاب '+GN[g1]);",
        "var st=P.afFindStudent(n,g1,SD.students,DB().accounts);if(!st){if(!confirm('الاسم «'+n+'» غير موجود بقائمة طلاب '+GN[g1]+'. تحفظ الدرجة بهذا الاسم؟ (ما تظهر للطالب إلا إذا طابق اسم حسابه)'))return;st={name:n,sid:''}}");
      r("P.addRec({id:id,k:'g',gr:g1,n:st.name,s:U.subject,", "P.addRec({id:id,k:'g',gr:g1,n:st.name,sid:st.sid||'',s:U.subject,");
      /* إشعار الطالب/ولي الأمر */
      r("(a.role==='parent'&&same(a.child,st.name))||(a.role==='student'&&same(a.name,st.name))", "(a.role==='parent'&&(same(a.child,st.name)||P.afNameMatch(a.child,st.name)))||(a.role==='student'&&(same(a.name,st.name)||P.afNameMatch(a.name,st.name)||(st.sid&&String(a.createdAt||a.name)===String(st.sid))))");
      r("toast('تم النشر وإرسال الإشعار لولي الأمر')", "toast(st.sid?'تم النشر ووصلت الدرجة للطالب ✓':'تم الحفظ (الاسم غير مربوط بحساب طالب، تظهر إذا طابق اسمه)')");
      var k = src.lastIndexOf('}');
      /* لا حاجة لإضافة كود: كل التعديلات استبدالات */
      window.userMain = (0, eval)('(' + src + ')');
      window.__afG2 = n0;
    }
  } catch (e) { try { console.warn('af-grades2 user', e); } catch (x) { } }

  /* ---------- تعديل واجهة الإدارة: ربط الدرجة بالطالب وإشعاره ---------- */
  try {
    var t = 0, iv = setInterval(function () {
      t++;
      var s = window.ADMIN_SRC;
      if (typeof s === 'string') {
        clearInterval(iv);
        function ra(a, b) { if (s.indexOf(a) < 0) { try { console.warn('af-grades2 admin miss: ' + a.slice(0, 60)); } catch (e) { } return; } s = s.split(a).join(b); }
        ra("P.addRec({id:Date.now(),k:'g',gr:g0,n:n,s:s,v:v,", "var __cn=(P.afCanon&&P.afCanon(n,g0))||'',__sid=(P.afSid&&P.afSid(n,g0))||'',__gr=(P.afGr&&P.afGr(n,g0))||g0;if(__cn)n=__cn;P.addRec({id:Date.now(),sid:__sid,k:'g',gr:__gr,n:n,s:s,v:v,");
        ra("(a.role==='student'&&nn(a.name)===nn(n))||(a.role==='parent'&&nn(a.child)===nn(n))", "(a.role==='student'&&(nn(a.name)===nn(n)||(P.afNameMatch&&P.afNameMatch(a.name,n))||(__sid&&String(a.createdAt||a.name)===String(__sid))))||(a.role==='parent'&&(nn(a.child)===nn(n)||(P.afNameMatch&&P.afNameMatch(a.child,n))))");
        window.ADMIN_SRC = s;
      } else if (t > 100) clearInterval(iv);
    }, 100);
  } catch (e) { }
})();
