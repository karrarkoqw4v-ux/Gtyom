/* af-sched2.js — الجدول الأسبوعي: (1) المرحلة الإعدادية تعرض صفوفها فقط (الرابع والخامس العلمي) والمتوسطة صفوفها فقط، للمدرس والإدارة.
   (2) الدوام (صباحي/ظهري) وأوقات الحصص (بداية الدوام، مدة الحصة، الاستراحة) تُضبط من الإدارة لكل صف ولكل يوم، وتظهر للطالب بكل حصة.
   الافتراضي كما كان: الأحد والاثنين ظهري (13:00)، والثلاثاء إلى الخميس صباحي (08:00)، حصة 45 دقيقة، استراحة 10 دقائق بعد الحصة الثالثة. */
(function () {
  'use strict';

  /* ======================= المستخدم (طالب/مدرس/ولي أمر) ======================= */
  try {
    var src = window.userMain && window.userMain.toString();
    if (false && src) {
      var n0 = 0;
      var r = function (a, b) { if (src.indexOf(a) < 0) { try { console.warn('af-sched2 miss: ' + a.slice(0, 60)); } catch (e) { } return; } src = src.split(a).join(b); n0++; };
      /* دالتا الدوام والأوقات بحسب إعدادات الصف */
      var oldShift = "function shiftOf(day){return (day==='الأحد'||day==='الاثنين')?'ظهري':'صبحي'}";
      var oldTimes = "function times(n,day){var sh=shiftOf(day),st=sh==='ظهري'?'13:00':'08:00',len=45,br=10,p=st.split(':'),t=(+p[0])*60+(+p[1]||0),o=[];for(var i=0;i<n;i++){o.push([t,t+len]);t+=len+(i===2?br:0)}return o}";
      var newFns = "function schCfg(g){var c=(SD.info&&SD.info.sched2&&SD.info.sched2[String(g)])||{};return{sh:c.sh||{},ms:c.ms||'08:00',as:c.as||'13:00',len:+c.len||45,brk:(c.brk==null||c.brk==='')?10:+c.brk}}\n" +
        "function shiftOf(day,g){var c=schCfg(g),k=c.sh[day];if(k==='m')return 'صباحي';if(k==='a')return 'ظهري';return (day==='الأحد'||day==='الاثنين')?'ظهري':'صباحي'}\n" +
        "function times(n,day,g){var c=schCfg(g),sh=shiftOf(day,g),st=sh==='ظهري'?c.as:c.ms,len=c.len,br=c.brk,p=String(st).split(':'),t=(+p[0])*60+(+p[1]||0),o=[];for(var i=0;i<n;i++){o.push([t,t+len]);t+=len+(i===2?br:0)}return o}";
      if (src.indexOf(oldShift) > -1 && src.indexOf(oldTimes) > -1) { r(oldShift, 'function __s0(){}'); r(oldTimes, newFns); }
      else { try { console.warn('af-sched2: shift/times not found'); } catch (e) { } }
      r("small>'+esc(FULL[cur]||'')+(td?' — دوام '+shiftOf(td):' — أقرب دوام الأحد (ظهري)')", "small>'+esc(FULL[cur]||'')+(td?' — دوام '+shiftOf(td,cur):' — أقرب دوام الأحد ('+shiftOf('الأحد',cur)+')')");
      r("var a=dayList(cur,day),tt=times(a.length,day),isT=day===td;", "var a=dayList(cur,day),tt=times(a.length,day,cur),isT=day===td;");
      r("'<small>دوام '+shiftOf(day)+' — '+a.length+' حصص</small></header>'", "'<small>دوام '+shiftOf(day,cur)+' — '+a.length+' حصص'+(tt.length?' — '+hm(tt[0][0])+' إلى '+hm(tt[tt.length-1][1]):'')+'</small></header>'");
      /* المرحلة: صفوف المرحلة فقط للمدرس */
      r("function gradeChips(cur,attr){return '<div class=\"qs-ch\">'+G5.map(function(g){", "function __stage(){var pr=(P.document&&P.document.body.classList.contains('prep-section'))||String(U.grade)==='4'||String(U.grade)==='5';return pr?['4','5']:['1','2','3']}\nfunction gradeChips(cur,attr){return '<div class=\"qs-ch\">'+__stage().map(function(g){");
      r("if(G5.indexOf(cur)<0)cur='1';\n var td=todayName(),body='';", "if(G5.indexOf(cur)<0)cur='1';\n if(staff&&__stage().indexOf(cur)<0)cur=__stage()[0];\n var td=todayName(),body='';");
      window.userMain = (0, eval)('(' + src + ')');
      window.__afS2 = n0;
    }
  } catch (e) { try { console.warn('af-sched2 user', e); } catch (x) { } }

  /* ======================= الإدارة ======================= */
  var ADMIN = function () {
    var DN = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس'];
    function stage() { var s = ''; try { s = localStorage.getItem('alfarabi_admin_section') || (parent.localStorage && parent.localStorage.getItem('alfarabi_admin_section')) || ''; } catch (e) { } return s === 'prep' ? ['4', '5'] : ['1', '2', '3']; }
    var _vs = V.schedule;
    V.schedule = function () { _vs.apply(this, arguments); setTimeout(enhance, 30); };
    function curG() { var on = document.querySelector('.chip.on'); return on && on.dataset.g ? on.dataset.g : null; }
    function enhance() {
      var sc = document.querySelector('#afsv'); if (!sc) return;
      var g = curG(); if (!g) return;
      var old = document.getElementById('afsx'); if (old && old.dataset.g === g) return; if (old) old.remove();
      SD.info = SD.info || {}; SD.info.sched2 = SD.info.sched2 || {};
      var c0 = SD.info.sched2[g] || {}, sh = c0.sh || {};
      function dflt(d) { return (d === 'الأحد' || d === 'الاثنين') ? 'a' : 'm'; }
      var box = document.createElement('div'); box.id = 'afsx'; box.dataset.g = g;
      box.innerHTML = '<style>#afsx{background:#fff;border:1.5px solid #cfe3f7;border-radius:20px;padding:12px;margin:10px 0}#afsx h4{margin:0 0 6px;font-size:15px;color:#14213d}#afsx .p{font-size:12px;color:#6b7a90;margin:0 0 8px;line-height:1.7}' +
        '#afsx .d{display:flex;align-items:center;gap:8px;margin:5px 0}#afsx .d b{width:70px;font-size:14px}#afsx .d button{flex:1;height:36px;border-radius:10px;border:1.5px solid #cfe3f7;background:#f6f9fd;font:inherit;font-weight:700;color:#33476b}#afsx .d button.on{background:#1d7fc4;border-color:#1d7fc4;color:#fff}' +
        '#afsx .t{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin:8px 0}#afsx .t label{font-size:12px;color:#33476b;font-weight:700;display:block}#afsx .t input{width:100%;box-sizing:border-box;margin-top:3px;height:38px;border:1.5px solid #e1e8f4;border-radius:10px;padding:0 8px;font:inherit;background:#f6f9fd}</style>' +
        '<h4>الدوام وأوقات الحصص — ' + (GN[g] || '') + '</h4><p class="p">اختر دوام كل يوم (صباحي أو ظهري)، وحدّد بداية الدوام ومدة الحصة. تظهر للطلاب بجانب كل حصة.</p>' +
        DN.map(function (d) { var cur = sh[d] || dflt(d); return '<div class="d" data-d="' + d + '"><b>' + d + '</b><button type="button" data-k="m" class="' + (cur === 'm' ? 'on' : '') + '">صباحي</button><button type="button" data-k="a" class="' + (cur === 'a' ? 'on' : '') + '">ظهري</button></div>'; }).join('') +
        '<div class="t"><label>بداية الدوام الصباحي<input type="time" id="s2m" value="' + (c0.ms || '08:00') + '"></label><label>بداية الدوام الظهري<input type="time" id="s2a" value="' + (c0.as || '13:00') + '"></label>' +
        '<label>مدة الحصة (دقيقة)<input type="number" id="s2l" min="10" max="120" value="' + (c0.len || 45) + '"></label><label>استراحة بعد الحصة 3 (دقيقة)<input type="number" id="s2b" min="0" max="60" value="' + (c0.brk == null || c0.brk === '' ? 10 : c0.brk) + '"></label></div>' +
        '<button class="bt" id="s2s" type="button">حفظ الدوام والأوقات</button>';
      sc.parentNode.insertBefore(box, sc.nextSibling);
      box.onclick = function (e) {
        var b = e.target.closest('.d button'); if (b) { var row = b.parentNode; row.querySelectorAll('button').forEach(function (x) { x.classList.toggle('on', x === b); }); return; }
        if (e.target.closest('#s2s')) {
          var o = { sh: {}, ms: box.querySelector('#s2m').value || '08:00', as: box.querySelector('#s2a').value || '13:00', len: +box.querySelector('#s2l').value || 45, brk: +box.querySelector('#s2b').value };
          if (isNaN(o.brk)) o.brk = 10;
          box.querySelectorAll('.d').forEach(function (r) { var on = r.querySelector('button.on'); o.sh[r.dataset.d] = on ? on.dataset.k : dflt(r.dataset.d); });
          SD.info.sched2[g] = o; try { save(); toast('تم حفظ دوام وأوقات ' + (GN[g] || '') + ' ✓'); } catch (er) { toast('تعذّر الحفظ'); }
        }
      };
    }
    new MutationObserver(function () { clearTimeout(enhance.t); enhance.t = setTimeout(enhance, 60); }).observe(document.body, { childList: true, subtree: true });
  };
  try {
    var t = 0, iv = setInterval(function () {
      t++;
      var s = window.ADMIN_SRC;
      if (typeof s === 'string') {
        var a = '\nhome();\n})();', i = s.lastIndexOf(a);
        if (i > -1 && s.indexOf('/* ===== af-sched2 ===== */') < 0) window.ADMIN_SRC = s.slice(0, i) + '\n/* ===== af-sched2 ===== */\n(' + ADMIN.toString() + ')();\n' + s.slice(i);
        clearInterval(iv);
      } else if (t > 100) clearInterval(iv);
    }, 100);
  } catch (e) { }
})();
