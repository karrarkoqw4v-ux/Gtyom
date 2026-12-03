/* af-trial.js — نسخة تجريبية للتصميم فقط: بيانات وهمية محلية، بدون أي اتصال بقاعدة المدرسة الحقيقية. */
(function () {
  'use strict';
  window.AF_TRIAL = 1;
  var NOP = function () { return Promise.reject(new TypeError('trial: offline')); };
  var rf = window.fetch;
  window.fetch = function (u) { try { if (/firebase|googleapis|supabase|workers\.dev/i.test(String(u && u.url || u))) return NOP(); } catch (e) {} return rf.apply(this, arguments); };
  var ES = window.EventSource;
  window.EventSource = function (u) { if (/firebase|supabase/i.test(String(u))) { var o = { readyState: 2, close: function () {}, addEventListener: function () {}, removeEventListener: function () {} }; setTimeout(function () { o.onerror && o.onerror({}); }, 50); return o; } return new ES(u); };
  var xo = XMLHttpRequest.prototype.open;
  XMLHttpRequest.prototype.open = function (m, u) { if (/firebase|supabase/i.test(String(u))) u = 'about:blank#trial'; return xo.apply(this, arguments); };
  try {
    var now = Date.now(), H = 3600000, D = 86400000;
    var me = { accountId: 'S222', grade: 1, name: 'محمد حسين علي', password: 'demo', status: 'active', department: 'middle', createdAt: now - 30 * D };
    var T = [['T01', 'حسن علي', 'الفيزياء'], ['T02', 'سعد كريم', 'الرياضيات'], ['T03', 'محمود جاسم', 'الكيمياء'], ['T04', 'حيدر عباس', 'اللغة العربية']].map(function (t) { return { accountId: t[0], name: t[1], subject: t[2], grade: 1, department: 'middle', status: 'active', createdAt: now - 60 * D, ver: 1, vu: 0 }; });
    var names = ['أحمد كريم حسن', 'علي ياسر محمد', 'مصطفى حيدر علي', 'يوسف عباس جاسم'];
    var st = [me].concat(names.map(function (n, i) { return { accountId: 'S30' + i, grade: 1, name: n, password: 'demo', status: 'active', department: 'middle', createdAt: now - 20 * D }; }));
    var days = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس'];
    var sub = ['عربي', 'رياضيات', 'فيزياء', 'كيمياء', 'انكليزي', 'اسلامية'];
    var dd = {}; days.forEach(function (d, i) { dd[d] = [0, 1, 2, 3, 4].map(function (k) { return sub[(i + k) % 6]; }); });
    var SD = { name: 'ثانوية الفارابي الأهلية للبنين', logo: '', students: st, teachers: T, groups: [null, { img: '', name: 'كروب الأول متوسط' }], info: { bio: 'تربية هادفة وتعليم متميز', links: [] }, schedule: [null, { cls: 'الأول متوسط', days: dd }] };
    var mk = function (i, n, r, t, ago, u) { var ts = now - ago; return { id: ts + i, n: n, r: r, t: t, ts: ts, u: u }; };
    var chat = { '1': [
      mk(1, 'حسن علي', 'teacher', 'السلام عليكم، الامتحان يوم السبت من الفصل الأول للثالث', 5 * H, 'T01'),
      mk(2, 'أحمد كريم حسن', 'student', 'أستاذ هل يشمل الفصل الرابع؟', 4.5 * H, 'S300'),
      mk(3, 'حسن علي', 'teacher', 'لا، فقط الفصول الثلاثة الأولى', 4 * H, 'T01'),
      mk(4, 'سعد كريم', 'teacher', 'تذكير: حل الواجب صفحة 52 قبل الأحد', 2 * H, 'T02'),
      mk(5, 'علي ياسر محمد', 'student', 'شكراً أستاذ', 1 * H, 'S301')] };
    var db = { accounts: [{ role: 'student', name: me.name, accountId: me.accountId, password: 'demo', grade: '1', email: 'student.trial@alfarabi.local', fuid: '', pass: '', photo: '', createdAt: now }] };
    var ls = localStorage;
    ls.setItem('alfarabi_school_v1', JSON.stringify(SD)); ls.setItem('alfarabi_chat_v2', JSON.stringify(chat)); ls.setItem('alfarabi_db_v1', JSON.stringify(db));
    if (location.hash !== '#login') { ls.setItem('alfarabi_session', 'student.trial@alfarabi.local'); ls.setItem('alfarabi_sess_acc', JSON.stringify(db.accounts[0])); } else { ls.removeItem('alfarabi_session'); ls.removeItem('alfarabi_sess_acc'); }
  } catch (e) {}
})();
