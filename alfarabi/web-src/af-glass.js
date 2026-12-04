/* af-glass.js — «زجاج مائي» (Liquid Glass) للأزرار والبطاقات على الآيفون/الآيباد، بألوان التطبيق الدافئة.
   طبقة CSS فقط فوق التصميم الحالي: لا تغيّر أي وظيفة. تعمل على iOS فقط (أو ?glass=1 للمعاينة). خاصة بموقع «تعليم الفارابي». */
(function () {
  'use strict';
  var W = window, D = document, ua = navigator.userAgent || '';
  var ios = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1);
  if (!ios && !/[?&]glass=1/.test(location.search)) return;
  D.documentElement.classList.add('afg');
  var dark = false; try { dark = localStorage.getItem('sk_theme') === 'n'; } catch (e) { }
  var bg = dark ? 'rgba(255,245,235,.10)' : 'rgba(255,252,247,.38)';
  var bd = dark ? 'rgba(255,255,255,.22)' : 'rgba(255,255,255,.95)';
  var hi = dark ? 'rgba(255,255,255,.28)' : 'rgba(255,255,255,.95)';
  var lo = dark ? 'rgba(255,255,255,.06)' : 'rgba(255,255,255,.45)';
  var sh = dark ? 'rgba(0,0,0,.35)' : 'rgba(150,80,45,.16)';
  var G = '-webkit-backdrop-filter:blur(28px) saturate(210%) brightness(1.04)!important;backdrop-filter:blur(28px) saturate(210%) brightness(1.04)!important;';
  /* لمعة علوية + حافة مضيئة + ظل ناعم = مظهر الماء/الزجاج */
  var LQ = G + 'background:' + bg + '!important;border:1px solid ' + bd + '!important;box-shadow:inset 0 1.5px 1px ' + hi + ',inset 0 -1.5px 2px ' + lo + ',inset 0 0 18px ' + lo + ',0 10px 28px ' + sh + '!important;';
  var P = 'html:root body ';
  var CSS = [
    /* واجهة التطبيق الجديدة */
    P + '.m3 .glass,' + P + '.m3 .cb.glass,' + P + '.m3 .grp,' + P + '.m3 .mini,' + P + '.m3 .wd,' + P + '.m3 .nt{' + LQ + '}',
    P + '.m3 .tab{' + LQ + 'background:' + (dark ? 'rgba(40,33,28,.42)' : 'rgba(255,252,247,.30)') + '!important;border-radius:34px!important}',
    P + '.m3 .tab .on,' + P + '.m3 .seg .on,' + P + '.m3 .chips .on{background:linear-gradient(180deg,rgba(240,150,110,.92),rgba(196,87,58,.92))!important;color:#fff!important;box-shadow:inset 0 1.5px 1px rgba(255,255,255,.7),inset 0 -2px 4px rgba(120,40,20,.25),0 6px 16px rgba(196,87,58,.35)!important}',
    P + '.m3 .seg,' + P + '.m3 .chips span:not(.on),' + P + '.m3 .in{' + LQ + '}',
    P + '.m3 .btn{background:linear-gradient(180deg,rgba(240,150,110,.95),rgba(196,87,58,.95))!important;border:1px solid rgba(255,255,255,.55)!important;box-shadow:inset 0 2px 1px rgba(255,255,255,.65),inset 0 -2px 4px rgba(120,40,20,.25),0 10px 24px rgba(196,87,58,.35)!important;' + G + '}',
    P + '.m3 .mid{box-shadow:inset 0 2px 1px rgba(255,255,255,.7),inset 0 -3px 6px rgba(120,40,20,.3),0 12px 28px rgba(196,87,58,.45)!important}',
    /* الواجهة القديمة (أزرار القائمة والشريط السفلي) */
    P + '.af-hq-btn{' + LQ + '}',
    P + '#sk-bar{' + LQ + 'background:' + (dark ? 'rgba(40,33,28,.40)' : 'rgba(255,252,247,.34)') + '!important;border-radius:34px!important}',
    P + '*:has(>.nb[data-v]){' + LQ + 'border-radius:30px!important}',
    P + '.nb.on{box-shadow:inset 0 1.5px 1px rgba(255,255,255,.6),0 6px 16px rgba(196,87,58,.3)!important}',
    /* ضغطة مائية */
    P + '.m3 .glass:active,' + P + '.m3 .btn:active,' + P + '.af-hq-btn:active,' + P + '.m3 .cb:active{transform:scale(.96);filter:brightness(1.06);transition:transform .15s}'
  ].join('\n');
  /* الآيفون يرسم الزجاج بسلاسة: نلغي «وضع الأداء» اللي يطفي الشفافية */
  function fx(d) { try { var h = d.documentElement; if (h.classList.contains('af-nofx')) h.classList.remove('af-nofx'); if (!h.__afg) { h.__afg = 1; new MutationObserver(function () { if (h.classList.contains('af-nofx')) h.classList.remove('af-nofx'); }).observe(h, { attributes: true, attributeFilter: ['class'] }); } } catch (e) { } }
  function addTo(d) { if (d) fx(d); try { if (!d || !d.head || d.getElementById('af-glass')) return; var s = d.createElement('style'); s.id = 'af-glass'; s.textContent = CSS; d.head.appendChild(s); } catch (e) { } }
  function later() { addTo(D); var st = D.getElementById('af-glass'); if (st && st.parentNode) st.parentNode.appendChild(st); }
  addTo(D); W.addEventListener('load', later); setTimeout(later, 1500);
  var tries = 0, dU = false, dA = false;
  var iv = setInterval(function () {
    tries++;
    try {
      if (!dU && typeof W.USER_CSS === 'string') { W.USER_CSS += '<style id="af-glass">' + CSS + '</style>'; dU = true; }
      if (!dA && typeof W.ADMIN_SRC === 'string') { W.ADMIN_SRC = W.ADMIN_SRC.replace('</head>', function () { return '<style id="af-glass">' + CSS + '</style></head>'; }); dA = true; }
      if (W.AFPerf && W.AFPerf.onUserDoc && !W.__afgPerf) { W.__afgPerf = 1; W.AFPerf.onUserDoc(addTo); }
      [].forEach.call(D.querySelectorAll('iframe'), function (f) { try { addTo(f.contentDocument); } catch (e) { } });
    } catch (e) { }
    if (tries > 200) clearInterval(iv);
  }, 150);
})();
