/* af-ui2.js — الواجهة الجديدة (الرئيسية بويدجت، شريط سفلي بزر محادثات مركزي، قائمة محادثات، المزيد).
   تُبنى فوق الوظائف الحالية: كل بطاقة/صف يستدعي نفس الأزرار والصفحات الأصلية (مخفية)، فتبقى البيانات والعمليات حقيقية. */
(function () {
  'use strict';
  var CSS = [
    '.nav{display:none!important}',
    '#sk-bar{position:fixed;right:14px;left:14px;bottom:calc(14px + env(safe-area-inset-bottom,0px));height:68px;border-radius:34px;display:flex;align-items:center;justify-content:space-around;padding:0 8px;z-index:20;background:rgba(30,24,21,.82);border:1px solid rgba(255,255,255,.11);-webkit-backdrop-filter:blur(26px);backdrop-filter:blur(26px);box-shadow:0 14px 40px rgba(0,0,0,.5);direction:rtl}',
    '#sk-bar button{flex:1;background:none;border:0;color:#a99c91;display:flex;flex-direction:column;align-items:center;gap:3px;font:700 11.5px inherit;font-family:inherit;cursor:pointer;padding:6px 0}',
    '#sk-bar button svg{width:23px;height:23px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round}',
    '#sk-bar button.on{color:#e07f58}',
    '#sk-bar button.mid{flex:none;width:60px;height:60px;margin-top:-26px;border-radius:50%;background:linear-gradient(135deg,#e07f58,#c4573a);color:#fff;box-shadow:0 10px 26px rgba(196,87,58,.55);justify-content:center}#sk-bar button.mid span{display:none}#sk-bar button.mid svg{width:27px;height:27px}',
    '#sk-home,#sk-home h1,#sk-home .sub{text-align:right;direction:rtl}#sk-home .ic,#sk-home .quick .ic{display:grid!important;place-items:center!important}#sk-home .ic svg{margin:0!important}#sk-home .nt{display:flex;gap:12px;align-items:flex-start;cursor:pointer}#sk-home .nt b{font-size:16px;display:block}#sk-home .nt p{font-size:14px;color:#a99c91;line-height:1.6;margin:0}#sk-home .nt .ic{width:38px;height:38px;border-radius:12px}'+
    '#sk-home{display:flex;flex-direction:column;gap:14px;padding:4px 2px 120px;color:#f4ede5}',
    '#sk-home .top{display:flex;align-items:center;justify-content:space-between}',
    '#sk-home .av{width:46px;height:46px;border-radius:50%;background:linear-gradient(135deg,#e07f58,#c4573a);display:grid;place-items:center;font-weight:800;font-size:19px;color:#fff}',
    '#sk-home .bell{width:44px;height:44px;border-radius:50%;background:rgba(255,255,255,.1);border:1px solid rgba(255,255,255,.11);display:grid;place-items:center;color:#f4ede5}#sk-home .bell svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round}',
    '#sk-home h1{font-size:34px;font-weight:800;line-height:1.25;margin:6px 0 0;color:#f4ede5}#sk-home .sub{font-size:15px;color:#a99c91;margin-top:-6px}',
    '#sk-home .w{background:rgba(255,255,255,.075);border:1px solid rgba(255,255,255,.11);border-radius:26px;padding:16px 18px;-webkit-backdrop-filter:blur(22px);backdrop-filter:blur(22px);box-shadow:0 12px 34px rgba(0,0,0,.3)}',
    '#sk-home .next{display:flex;align-items:center;gap:16px;cursor:pointer}#sk-home .next .ring{width:68px;height:68px;border-radius:50%;background:conic-gradient(#e07f58 var(--p,0%),rgba(255,255,255,.12) 0);display:grid;place-items:center;flex:none}#sk-home .next .ring i{width:54px;height:54px;border-radius:50%;background:#1d1714;display:grid;place-items:center;font-style:normal;font-weight:800;font-size:16px}',
    '#sk-home .next small{display:block;color:#a99c91;font-size:13px}#sk-home .next b{font-size:23px;display:block}',
    '#sk-home .g2{display:grid;grid-template-columns:1fr 1fr;gap:14px}',
    '#sk-home .mini{display:flex;flex-direction:column;gap:8px;min-height:118px;cursor:pointer;text-align:right;font-family:inherit;color:inherit}',
    '#sk-home .mini .ic,#sk-home .row .ic{width:42px;height:42px;border-radius:14px;display:grid;place-items:center;color:#fff;flex:none}#sk-home .ic svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round}',
    '#sk-home .mini b{font-size:19px;margin-top:auto}#sk-home .mini small{color:#a99c91;font-size:13px}',
    '#sk-home .quick{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}#sk-home .quick button{background:none;border:0;color:#f4ede5;font:700 12.5px inherit;font-family:inherit;display:flex;flex-direction:column;align-items:center;gap:6px;cursor:pointer}#sk-home .quick .ic{width:58px;height:58px;border-radius:19px}',
    '.skp{position:fixed;inset:0;z-index:18;overflow-y:auto;padding:calc(18px + env(safe-area-inset-top,0px)) 16px 120px;background:radial-gradient(120% 60% at 85% 100%,rgba(224,127,88,.4),transparent 60%),#13100e;color:#f4ede5;direction:rtl;display:none}.skp.on{display:block}',
    '.skp .srch svg{width:20px;height:20px;fill:none;stroke:#a99c91;stroke-width:2;stroke-linecap:round;flex:none}',
    '.skp h2{font-size:34px;font-weight:800;margin:6px 0 14px}',
    '.skp .srch{height:48px;border-radius:24px;background:rgba(255,255,255,.07);border:1px solid rgba(255,255,255,.11);display:flex;align-items:center;gap:10px;padding:0 16px;color:#a99c91;margin-bottom:14px}.skp .srch input{flex:1;background:none;border:0;outline:0;color:#f4ede5;font:600 15px inherit;font-family:inherit}',
    '.skp .grp{background:rgba(255,255,255,.075);border:1px solid rgba(255,255,255,.11);border-radius:26px;overflow:hidden;margin-bottom:14px}',
    '.skp .row{display:flex;align-items:center;gap:13px;padding:12px 14px;border-bottom:1px solid rgba(255,255,255,.08);cursor:pointer}.skp .row:last-child{border:0}',
    '.skp .cav{width:50px;height:50px;border-radius:50%;display:grid;place-items:center;color:#fff;font-weight:800;font-size:19px;flex:none}',
    '.skp .row .m{flex:1;min-width:0}.skp .row .m b{display:block;font-size:17px}.skp .row .m span{display:block;font-size:13.5px;color:#a99c91;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.skp .row .r{font-size:12px;color:#a99c91;align-self:flex-start;margin-top:6px}',
    '.skp .ic{width:42px;height:42px;border-radius:14px;display:grid;place-items:center;color:#fff;flex:none}.skp .ic svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round}',
    '.skp .fl{font-size:13px;color:#a99c91;font-weight:700;margin:6px 6px 8px}.skp .chv{color:#a99c91;width:16px;height:16px;fill:none;stroke:currentColor;stroke-width:2;transform:scaleX(-1)}',
    '.c1{background:linear-gradient(135deg,#e07f58,#c4573a)}.c2{background:linear-gradient(135deg,#5aa6a0,#3a827d)}.c3{background:linear-gradient(135deg,#9b7bb0,#74558f)}.c4{background:linear-gradient(135deg,#e3a94c,#c98424)}.c5{background:linear-gradient(135deg,#d9728a,#b04566)}.c6{background:linear-gradient(135deg,#6ab38a,#3f8a63)}.c7{background:linear-gradient(135deg,#8f8478,#6a6055)}'
  ,'html:root body.sk-h:not(#za):not(#zb):not(#zc) #card>:not(#sk-home){display:none!important}html:root body:not(#za):not(#zb):not(#zc) .burger{display:none!important}html:root body:not(#za):not(#zb):not(#zc) .skp .srch input{background:none!important;border:0!important;box-shadow:none!important}html:root body:not(#za):not(#zb):not(#zc) #sk-home .w{background:rgba(255,255,255,.075)!important;border:1px solid rgba(255,255,255,.11)!important;min-height:0!important}html:root body:not(#za):not(#zb):not(#zc) #sk-home .mini{min-height:118px!important}html:root body:not(#za):not(#zb):not(#zc) #sk-home .mini b,html:root body:not(#za):not(#zb):not(#zc) #sk-home .next b{color:#f4ede5!important}'
  ,'html:root body:not(#za):not(#zb):not(#zc) .app{justify-content:flex-start!important;align-items:stretch!important;padding:calc(16px + env(safe-area-inset-top,0px)) 16px 120px!important}','html:root body:not(#za):not(#zb):not(#zc) .card{width:100%!important;max-width:none!important;padding:0!important;background:transparent!important;border:0!important;box-shadow:none!important}','html:root body:not(#za):not(#zb):not(#zc) .card>.back{position:static!important;width:42px!important;height:42px!important;border-radius:50%!important;margin:0 0 6px!important;display:grid!important;place-items:center!important;float:none!important}','html:root body:not(#za):not(#zb):not(#zc) .card>.title{font-size:34px!important;font-weight:800!important;text-align:right!important;margin:4px 0 4px!important;line-height:1.25!important;color:#f4ede5!important}','html:root body:not(#za):not(#zb):not(#zc) .card>.subtitle{font-size:15.5px!important;text-align:right!important;color:#a99c91!important;margin:0 0 12px!important}','html:root body:not(#za):not(#zb):not(#zc) .afab,.afabs div,.sc .li,.sc .tc,.sc .box{background:rgba(255,255,255,.075)!important;border:1px solid rgba(255,255,255,.11)!important;border-radius:22px!important;box-shadow:none!important;-webkit-backdrop-filter:blur(22px);backdrop-filter:blur(22px)}','html:root body:not(#za):not(#zb):not(#zc) .afab b,.afabs b,.afabs div{color:#f4ede5!important}.afab small,.afabs small{color:#a99c91!important}','html:root body:not(#za):not(#zb):not(#zc) .option{border-radius:0!important;border:0!important;border-bottom:1px solid rgba(255,255,255,.08)!important;background:transparent!important;min-height:58px!important;margin:0!important;box-shadow:none!important}','html:root body:not(#za):not(#zb):not(#zc) .sc:has(>.option){background:rgba(255,255,255,.075)!important;border:1px solid rgba(255,255,255,.11)!important;border-radius:22px!important;overflow:hidden}'
  ,'html:root body:not(#za):not(#zb):not(#zc) .sc{max-height:none!important;height:auto!important} html:root body:not(#za):not(#zb):not(#zc) main.app{overflow-y:auto!important;overflow-x:hidden!important;height:100%!important;max-height:100%!important;-webkit-overflow-scrolling:touch!important;overscroll-behavior:contain!important;touch-action:pan-y!important} html:root body:not(#za):not(#zb):not(#zc) main.app>.card{flex:none!important;flex-shrink:0!important;align-self:flex-start!important;animation:none!important;transition:none!important;height:auto!important;min-height:0!important;max-height:none!important;padding-bottom:130px!important} html:root body:not(#za):not(#zb):not(#zc) main.app>.card .sc{overflow:visible!important}'
  ,'html:root body:not(#za):not(#zb):not(#zc) .card{overflow:visible!important;max-height:none!important;height:auto!important}'
  ,'html:root body:not(#za):not(#zb):not(#zc) .logo,html:root body:not(#za):not(#zb):not(#zc) .card .logo,html:root body:not(#za):not(#zb):not(#zc) .hbn img{display:none!important}'
  ,'.option.skd{display:flex!important;align-items:center;gap:13px;padding:11px 14px!important;min-height:60px!important;direction:rtl;text-align:right;font-size:17px!important;font-weight:700!important}.option.skd .sq{width:36px;height:36px;border-radius:11px;display:grid;place-items:center;color:#fff;flex:none;box-shadow:inset 0 1px 0 rgba(255,255,255,.35)}.option.skd .sq svg{width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round}.option.skd .opt-text,.option.skd span:not(.sq){flex:1}'
  ,'body::before,body::after{content:"";position:fixed;left:0;right:0;height:44px;z-index:19;pointer-events:none}body::before{top:0;background:linear-gradient(#13100e,transparent)}body::after{bottom:0;background:linear-gradient(transparent,#13100e)}'
  ,'.skp .chips{display:flex;flex-wrap:nowrap;gap:6px;overflow-x:auto;margin-bottom:12px}.skp .chips span{background:rgba(255,255,255,.07);border:1px solid rgba(255,255,255,.1);border-radius:22px;padding:8px 13px;font-size:14.5px;font-weight:700;white-space:nowrap;color:#a99c91}.skp .chips span.on{background:linear-gradient(135deg,#e07f58,#c4573a);border-color:transparent;color:#fff}.skp .tl .p{display:flex;align-items:center;gap:12px;padding:12px 14px;border-bottom:1px solid rgba(255,255,255,.08)}.skp .tl .p:last-child{border:0}.skp .tl .n{width:32px;height:32px;border-radius:50%;background:rgba(255,255,255,.12);display:grid;place-items:center;font-weight:800;font-size:15px}.skp .tl .p.now .n{background:linear-gradient(135deg,#e07f58,#c4573a);color:#fff}.skp .tl b{font-size:17px;flex:1}.skp .tl span.t{font-size:13px;color:#a99c91}.skp .sw2{display:flex;justify-content:space-between;align-items:center}'
  ].join('\n');
  CSS = (window.skT || function (x) { return x; })(CSS);
  function run() {
    var P = {
      home: 'M3 11l9-8 9 8M5 10v10h5v-6h4v6h5V10', cal: 'M4 6h16v14H4zM4 10h16M8 3v4M16 3v4', chat: 'M4 5h16v11H9l-5 4z', chart: 'M5 20V10M12 20V4M19 20v-7', menu: 'M4 7h16M4 12h16M4 17h16',
      bell: 'M6 16V11a6 6 0 0112 0v5l2 2H4zM10 20a2 2 0 004 0', user: 'M12 12a4 4 0 100-8 4 4 0 000 8zM4 21c0-4 4-6 8-6s8 2 8 6', users: 'M9 11a3.5 3.5 0 100-7 3.5 3.5 0 000 7zM2 20c0-3.5 3-5 7-5s7 1.5 7 5M17 4a3.5 3.5 0 010 7M18 15c2.5.5 4 2 4 5',
      no: 'M12 3a9 9 0 100 18 9 9 0 000-18zM5.6 5.6l12.8 12.8', book: 'M4 5a2 2 0 012-2h13v16H6a2 2 0 00-2 2zM4 19V5', file: 'M7 3h7l5 5v13H7zM14 3v5h5M10 13h6M10 17h6', gear: 'M12 9a3 3 0 100 6 3 3 0 000-6zM4 12h2M18 12h2M12 4v2M12 18v2', school: 'M3 10l9-6 9 6M5 10v9h14v-9M9 19v-5h6v5',
      search: 'M11 4a7 7 0 100 14 7 7 0 000-14zM21 21l-5-5', chv: 'M9 6l6 6-6 6', info: 'M12 3a9 9 0 100 18 9 9 0 000-18zM12 11v5M12 8h.01', ch: 'M4 6h16M4 12h16M4 18h10', key: 'M15 8a4 4 0 11-3 6.5L4 21v-3h3v-2h2l2-2', phone: 'M8 3h8a1 1 0 011 1v16a1 1 0 01-1 1H8a1 1 0 01-1-1V4a1 1 0 011-1zM11 18h2', shield: 'M12 3l8 3v6c0 5-4 8-8 9-4-1-8-4-8-9V6z', bell2: 'M6 16V11a6 6 0 0112 0v5l2 2H4zM10 20a2 2 0 004 0', sun: 'M12 8a4 4 0 100 8 4 4 0 000-8zM12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.5 1.5M17.5 17.5L19 19M5 19l1.5-1.5M17.5 6.5L19 5', sync: 'M20 11a8 8 0 00-14-4M4 4v4h4M4 13a8 8 0 0014 4M20 20v-4h-4', lock: 'M6 11h12v10H6zM9 11V8a3 3 0 016 0v3', star: 'M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z'
    };
    var ic = function (n, c) { return '<svg class="' + (c || '') + '" viewBox="0 0 24 24"><path d="' + P[n] + '"/></svg>'; };
    var D = document, W = window, par = null; try { par = W.parent; } catch (e) {}
    var get = function (k) { try { return W[k] || (par && par[k]); } catch (e) { return null; } };
    function esc(s) { return String(s == null ? '' : s).replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); }
    function click(sel) { var e = D.querySelector(sel); if (e) { e.click(); return true; } return false; }
    function closePages() { [].forEach.call(D.querySelectorAll('.skp'), function (p) { p.classList.remove('on'); }); }
    function setOn(k) { [].forEach.call(D.querySelectorAll('#sk-bar button'), function (b) { b.classList.toggle('on', b.dataset.k === k); }); }
    var DAYS = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت'];
    function dayRows() {
      try {
        var SD = get('SD') || {}, CUR = get('CUR') || {}; var g = String(CUR.grade || '1');
        var cls = (SD.schedule || []).filter(Boolean).find(function (x, i) { return String(x.grade || '') === g || (x.cls || '').indexOf(['', 'الأول', 'الثاني', 'الثالث'][+g] || '#') === 0; });
        if (!cls) cls = (SD.schedule || [])[+g];
        var d = DAYS[new Date().getDay()]; return cls && cls.days && cls.days[d] ? cls.days[d] : [];
      } catch (e) { return []; }
    }
    function bar() {
      if (D.getElementById('sk-bar')) return;
      var b = D.createElement('div'); b.id = 'sk-bar';
      b.innerHTML = '<button data-k="home">' + ic('home') + '<span>الرئيسية</span></button><button data-k="sch">' + ic('cal') + '<span>الجدول</span></button><button class="mid" data-k="chat" aria-label="المحادثات">' + ic('chat') + '<span>المحادثات</span></button><button data-k="grd">' + ic('chart') + '<span>الدرجات</span></button><button data-k="more">' + ic('menu') + '<span>المزيد</span></button>';
      D.body.appendChild(b);
      b.addEventListener('click', function (e) {
        var t = e.target.closest('button'); if (!t) return; var k = t.dataset.k; closePages();
        if (k === 'home') { click('.nb[data-v=home]'); setOn('home'); }
        else if (k === 'sch') { page('sch'); setOn('sch'); }
        else if (k === 'grd') { click('.nb[data-v=home]'); setTimeout(function () { click('.af-hq-btn[data-hq=grades]'); }, 60); setOn('grd'); }
        else if (k === 'chat') { page('chats'); setOn('chat'); }
        else if (k === 'more') { page('more'); setOn('more'); }
      });
      setOn('home');
    }
    function page(id) {
      var p = D.getElementById('skp-' + id);
      if (!p) { p = D.createElement('div'); p.id = 'skp-' + id; p.className = 'skp'; D.body.appendChild(p); }
      p.innerHTML = id === 'chats' ? chatsHtml() : id === 'sch' ? schHtml() : moreHtml();
      p.classList.add('on'); p.scrollTop = 0; wire(p);
    }
    function av(c, t) { return '<div class="cav ' + c + '">' + esc(t) + '</div>'; }
    function lastMsg(g) {
      try { var c = JSON.parse(localStorage.getItem('alfarabi_chat_v2') || '{}'); var a = c[g]; if (Array.isArray(a) && a.length) { var m = a[a.length - 1]; return { t: (m.n ? m.n + ': ' : '') + (m.t || '📎'), ts: m.ts }; } } catch (e) {} return null;
    }
    function tm(ts) { if (!ts) return ''; var d = new Date(ts), n = new Date(); return d.toDateString() === n.toDateString() ? (('0' + d.getHours()).slice(-2) + ':' + ('0' + d.getMinutes()).slice(-2)) : (d.getDate() + '/' + (d.getMonth() + 1)); }
    function chatsHtml() {
      var SD = get('SD') || {}, CUR = get('CUR') || {}, g = String(CUR.grade || '1');
      var GN = { '1': 'الأول متوسط', '2': 'الثاني متوسط', '3': 'الثالث متوسط', '4': 'الرابع علمي', '5': 'الخامس علمي' };
      var gname = 'كروب ' + (GN[g] || '').replace('متوسط', 'متوسط');
      var lm = lastMsg(g), T = (SD.teachers || []).filter(function (t) { return t && String(t.grade) === g; });
      var h = '<h2>المحادثات</h2><div class="srch">' + ic('search', '') + '<input id="skq" placeholder="ابحث في المحادثات"></div>';
      h += '<div class="fl">مثبّتة</div><div class="grp">';
      h += '<div class="row" data-a="school">' + av('c7', 'ف') + '<div class="m"><b>' + esc(SD.name || 'ثانوية الفارابي') + '</b><span>صفحة المدرسة · الإعلانات والتبليغات</span></div></div>';
      h += '<div class="row" data-a="group">' + av('c1', (GN[g] || '1')[0] === 'ا' ? ('أ ث ر'.split(' ')[+g - 1] || '٤') : g) + '<div class="m"><b>' + esc(gname) + '</b><span>' + esc(lm ? lm.t : 'ابدأ المحادثة') + '</span></div><div class="r">' + tm(lm && lm.ts) + '</div></div></div>';
      h += '<div class="fl">المدرسون</div><div class="grp" id="skt">';
      if (!T.length) h += '<div class="row" data-a="teachers">' + av('c3', 'م') + '<div class="m"><b>محادثة المدرسين</b><span>افتح قائمة المدرسين</span></div></div>';
      T.forEach(function (t, i) { h += '<div class="row" data-a="teacher" data-n="' + esc(t.name) + '">' + av('c' + (2 + i % 5), (t.name || ' ').replace(/^(أ\.|الأستاذ)\s*/, '')[0]) + '<div class="m"><b>أ. ' + esc(t.name) + '</b><span>' + esc(t.subject || '') + '</span></div></div>'; });
      h += '</div><div class="fl">قنوات</div><div class="grp"><div class="row" data-a="channels"><div class="ic c4">' + ic('book') + '</div><div class="m"><b>قنوات المادة</b><span>الملازم والشروحات</span></div></div></div>';
      return h;
    }
    var TM = ['08:00 - 08:45', '08:45 - 09:30', '09:30 - 10:15', '10:25 - 11:10', '11:10 - 11:55', '11:55 - 12:40', '12:40 - 13:25'];
    function schHtml(day) {
      var SD = get('SD') || {}, CUR = get('CUR') || {}, g = String(CUR.grade || '1');
      var GN = { '1': 'الأول متوسط', '2': 'الثاني متوسط', '3': 'الثالث متوسط', '4': 'الرابع علمي', '5': 'الخامس علمي' };
      var cls = (SD.schedule || []).filter(Boolean).find(function (x) { return (x.cls || '').indexOf(['', 'الأول', 'الثاني', 'الثالث', 'الرابع', 'الخامس'][+g] || '#') === 0; }) || (SD.schedule || [])[+g] || {};
      var today = DAYS[new Date().getDay()], d = day || (DAYS.slice(0, 5).indexOf(today) >= 0 ? today : 'الأحد');
      var rows = (cls.days && cls.days[d]) || [], hr = new Date().getHours() * 60 + new Date().getMinutes(), cur = -1;
      if (d === today) rows.forEach(function (r, i) { var t = (TM[i] || '').split(' - '); if (t.length > 1) { var a = t[0].split(':'), b = t[1].split(':'); if (hr >= a[0] * 60 + +a[1] && hr < b[0] * 60 + +b[1]) cur = i; } });
      var h = '<h2>جدول الأسبوع</h2><div class="fl" style="font-size:15px;margin:-8px 6px 12px">' + (GN[g] || '') + '</div><div class="chips" id="skd">' + DAYS.slice(0, 5).map(function (x) { return '<span data-d="' + x + '" class="' + (x === d ? 'on' : '') + '">' + x + '</span>'; }).join('') + '</div>';
      h += '<div class="fl">' + (rows.length ? rows.length + ' حصص · 08:00 إلى ' + (TM[rows.length - 1] || '').split(' - ')[1] : 'لا توجد حصص') + '</div><div class="grp tl">';
      rows.forEach(function (r, i) { h += '<div class="p ' + (i === cur ? 'now' : '') + '"><div class="n">' + (i + 1) + '</div><b>' + esc(r) + '</b><span class="t">' + (TM[i] || '') + '</span></div>'; });
      return h + '</div>';
    }
    function moreHtml() {
      var CUR = get('CUR') || {}; var nm = CUR.name || '';
      var R = function (a, c, i, t, s) { return '<div class="row" data-a="' + a + '"><div class="ic ' + c + '">' + ic(i) + '</div><div class="m"><b>' + t + '</b>' + (s ? '<span>' + s + '</span>' : '') + '</div>' + ic('chv', 'chv') + '</div>'; };
      return '<h2>المزيد</h2><div class="grp"><div class="row" data-a="settings">' + av('c1', nm[0] || 'ط') + '<div class="m"><b>' + esc(nm) + '</b><span>ملفي الشخصي</span></div>' + ic('chv', 'chv') + '</div></div>' +
        '<div class="grp">' + R('absence', 'c5', 'no', 'غيابات الطلبة', 'سجل الغيابات') + R('plans', 'c3', 'file', 'تحاضير الدروس') + R('channels', 'c4', 'book', 'قنوات المادة') + R('group', 'c1', 'users', 'كروب الطلاب') + R('school', 'c2', 'school', 'صفحة المدرسة') + '</div>' +
        '<div class="grp">' + R('settings', 'c7', 'gear', 'الإعدادات') + R('theme', 'c3', 'gear', 'المظهر', window.__skL ? 'الحالي: فاتح · اضغط للداكن' : 'الحالي: داكن · اضغط للفاتح') + '</div>';
    }
    function wire(p) {
      var q = p.querySelector('#skq'); if (q) q.oninput = function () { var v = q.value.trim(); [].forEach.call(p.querySelectorAll('.row'), function (r) { r.style.display = !v || r.textContent.indexOf(v) >= 0 ? '' : 'none'; }); };
      p.onclick = function (e) {
        var ch = e.target.closest('#skd span'); if (ch) { p.innerHTML = schHtml(ch.dataset.d); wire(p); return; }
        var th = e.target.closest('[data-a=theme]'); if (th) { try { localStorage.setItem('sk_theme', (window.__skL ? 'n' : 'm')); (par || W).location.reload(); } catch (x) {} return; }
        var r = e.target.closest('.row'); if (!r) return; var a = r.dataset.a; p.classList.remove('on');
        var home = function (cb) { click('.nb[data-v=home]'); setTimeout(cb, 80); };
        if (a === 'school') click('.nb[data-v=school]'); else if (a === 'group') click('.nb[data-v=students]'); else if (a === 'channels') click('.nb[data-v=parents]'); else if (a === 'settings') click('.nb[data-v=settings]');
        else if (a === 'absence') home(function () { click('.af-hq-btn[data-hq=absence]'); }); else if (a === 'plans') home(function () { click('.af-hq-btn[data-hq=plans]'); });
        else if (a === 'teachers' || a === 'teacher') {
          var n = r.dataset.n; home(function () { click('.af-hq-btn[data-hq=chat]'); setTimeout(function () { var t = [].filter.call(D.querySelectorAll('.tc'), function (x) { return n && x.textContent.indexOf(n) >= 0; })[0]; if (t) t.click(); }, 500); });
        }
        setOn('chat');
      };
    }
    function lmHome() {
      var g = String((get('CUR') || {}).grade || '1'), m = lastMsg(g);
      if (!m) return '';
      return '<div class="w nt" data-q="students"><div class="ic c4">' + ic('chat') + '</div><div style="flex:1"><b>آخر رسالة في كروب صفك</b><p>' + esc(m.t) + '</p></div></div>';
    }
    var MAP = [['مسح', 'c5', 'no'], ['تنظيف', 'c7', 'file'], ['البوت', 'c2', 'ch'], ['الملف الشخصي', 'b6', 'user'], ['الأجهزة', 'c1', 'phone'], ['صلاحية حسابي', 'c5', 'shield'], ['الخصوصية', 'c7', 'shield'], ['المحادثة', 'c6', 'chat'], ['صلاحيات التطبيق', 'c3', 'shield'], ['الإشعارات', 'c5', 'bell2'], ['المظهر', 'c4', 'sun'], ['الاتصال', 'c2', 'sync'], ['الأمان', 'c7', 'lock'], ['وزارية', 'c4', 'book'], ['قناة', 'c4', 'book'], ['الصيانة', 'c2', 'sync'], ['التحديثات', 'c2', 'sync'], ['إعدادات الصفحة', 'c1', 'school'], ['اسم المدرسة', 'c1', 'school'], ['منشورات', 'c5', 'file'], ['الإعلانات', 'c5', 'bell'], ['العطل', 'c3', 'star'], ['مراحل', 'c4', 'school'], ['توثيق', 'c6', 'shield'], ['إضافة طالب', 'c6', 'user'], ['المدرسين', 'c3', 'users'], ['الحسابات', 'c6', 'users'], ['ملازم', 'c4', 'book'], ['تنظيف', 'c7', 'file'], ['مسح', 'c5', 'no'], ['الجدول', 'c3', 'star'], ['الدرجات', 'c6', 'file'], ['الغيابات', 'c5', 'no'], ['البوت', 'c2', 'ch'], ['حذف', 'c5', 'no'], ['تعديل', 'c1', 'file'], ['نسخ', 'c1', 'file']];
    function decor() {
      [].forEach.call(D.querySelectorAll('.option:not(.skd)'), function (o) {
        if (o.closest('#sheet')) return;
        var tx = (o.textContent || '').trim(), m = MAP.filter(function (x) { return tx.indexOf(x[0]) >= 0; })[0] || ['', 'c7', 'gear'];
        var cls = m[1] === 'b6' ? 'c7' : m[1];
        o.classList.add('skd');
        var s = D.createElement('div'); s.className = 'sq ' + cls; s.innerHTML = ic(m[2]);
        o.insertBefore(s, o.firstChild);
        [].forEach.call(o.querySelectorAll('.opt-text,span'), function (e) { if (e.children.length === 0) e.textContent = e.textContent.replace(/^[^\u0600-\u06FFa-zA-Z0-9]+/, ''); });
      });
    }
    function pc(c) { var m = /rgba?\(([^)]+)\)/.exec(c || ''); if (!m) return null; var p = m[1].split(/[ ,\/]+/).map(parseFloat); return { r: p[0], g: p[1], b: p[2], a: p.length > 3 && !isNaN(p[3]) ? p[3] : 1 }; }
    function isBlue(x) { return x && x.a > 0.25 && x.b > x.r + 40 && x.b >= x.g - 10; }
    function blues() {
      var all = D.querySelectorAll('body *'), n = 0;
      for (var i = 0; i < all.length && n < 600; i++) {
        var e = all[i], tg = e.tagName; if (tg === 'svg' || tg === 'path' || tg === 'SCRIPT' || tg === 'STYLE' || e.__skb) continue;
        var cs = getComputedStyle(e); if (cs.display === 'none') continue; e.__skb = 1; n++;
        var bg = pc(cs.backgroundColor), co = pc(cs.color), bd = pc(cs.borderTopColor);
        if (isBlue(bg) && cs.backgroundImage.indexOf('url(') < 0) { var lt = (0.299 * bg.r + 0.587 * bg.g + 0.114 * bg.b) / 255; e.style.setProperty('background', lt < 0.62 ? 'linear-gradient(135deg,#e07f58,#c4573a)' : 'rgba(201,99,63,.14)', 'important'); }
        if (cs.backgroundImage.indexOf('gradient') >= 0 && /rgb\((1?\d|[2-9]\d), ?(1[0-9]\d|[89]\d), ?2\d\d\)/.test(cs.backgroundImage) && !e.classList.contains('skd')) e.style.setProperty('background', 'linear-gradient(135deg,#e07f58,#c4573a)', 'important');
        if (isBlue(co)) e.style.setProperty('color', '#c9633f', 'important');
        if (isBlue(bd) && cs.borderTopWidth !== '0px') e.style.setProperty('border-color', 'rgba(201,99,63,.45)', 'important');
      }
    }
    function home() {
      var card = D.getElementById('card'); if (!card) return;
      var hasH = card.querySelector('.hbn'); var sk = D.getElementById('sk-home');
      if (!hasH) { if (sk) sk.remove(); D.body.classList.remove('sk-h'); return; }
      if (sk) return;
      var CUR = get('CUR') || {}, nm = (CUR.name || '').split(' ')[0] || '';
      var hr = new Date().getHours(), gr = hr < 12 ? 'صباح الخير' : hr < 18 ? 'مساء الخير' : 'مساء النور';
      var rows = dayRows(), GN = { '1': 'الأول متوسط', '2': 'الثاني متوسط', '3': 'الثالث متوسط', '4': 'الرابع علمي', '5': 'الخامس علمي' };
      var done = rows.length ? Math.min(rows.length, Math.max(0, hr - 7)) : 0;
      var el = D.createElement('div'); el.id = 'sk-home';
      el.innerHTML = '<div class="top"><div class="av">' + esc((nm || 'ط')[0]) + '</div><div class="bell" data-q="bell">' + ic('bell') + '</div></div>' +
        '<h1>' + gr + '، ' + esc(nm) + '</h1><div class="sub">' + DAYS[new Date().getDay()] + ' · ' + (GN[String(CUR.grade || '1')] || '') + '</div>' +
        '<div class="w next" data-q="schedule"><div class="ring" style="--p:' + (rows.length ? Math.round(done / rows.length * 100) : 0) + '%"><i>' + done + '/' + rows.length + '</i></div><div><small>' + (rows.length ? 'حصصك اليوم' : 'لا توجد حصص اليوم') + '</small><b>' + esc(rows[Math.min(done, rows.length - 1)] || 'الجدول الأسبوعي') + '</b><small>اضغط لعرض الجدول كاملاً</small></div></div>' +
        '<div class="g2"><div class="w mini" data-q="absence"><div class="ic c5">' + ic('no') + '</div><b>الغيابات</b><small>سجل الحضور</small></div><div class="w mini" data-q="grades"><div class="ic c6">' + ic('chart') + '</div><b>الدرجات</b><small>درجات الامتحانات</small></div></div>' +
        '<div class="w"><div class="quick"><button data-q="schedule"><div class="ic c1">' + ic('cal') + '</div>الجدول</button><button data-q="plans"><div class="ic c3">' + ic('file') + '</div>التحاضير</button><button data-q="parents"><div class="ic c4">' + ic('book') + '</div>القنوات</button><button data-q="students"><div class="ic c2">' + ic('users') + '</div>الكروب</button></div></div>' + lmHome();
      card.appendChild(el); D.body.classList.add('sk-h');
      el.addEventListener('click', function (e) {
        var t = e.target.closest('[data-q]'); if (!t) return; var q = t.dataset.q;
        if (q === 'bell') { page('chats'); setOn('chat'); }
        else if (q === 'parents' || q === 'students') click('.nb[data-v=' + q + ']'); else click('.af-hq-btn[data-hq=' + q + ']');
      });
    }
    var tmr = 0; function tick() { clearTimeout(tmr); tmr = setTimeout(function () { try { bar(); home(); decor(); blues(); var onHome = D.querySelector('.nb[data-v=home].on'); } catch (e) {} }, 80); }
    new MutationObserver(tick).observe(D.body, { childList: true, subtree: true }); tick(); setInterval(tick, 1500);
    
  }
  try {
    window.USER_CSS = (window.USER_CSS || '') + '<style id="af-ui2">' + CSS + '</style><script>(' + run.toString() + ')()<\/script>';
  } catch (e) {}
})();
