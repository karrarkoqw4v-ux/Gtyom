/* تعليم الفارابي — صفحة التثبيت: إذا الموقع مفتوح بالمتصفح (مو مثبّت) تطلع صفحة كاملة تشرح التثبيت خطوة بخطوة */
(function () {
  'use strict';
  var D = document, W = window, ua = navigator.userAgent;
  var st = W.matchMedia && W.matchMedia('(display-mode: standalone)').matches || navigator.standalone === true;
  var ios = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1);
  var safari = ios && !/CriOS|FxiOS|EdgiOS|OPiOS|GSA\//.test(ua);
  var skip = 0; try { skip = +localStorage.getItem('afw_ins_skip') || 0; } catch (e) { }
  var bip = null;
  W.addEventListener('beforeinstallprompt', function (e) { e.preventDefault(); bip = e; var b = D.getElementById('instgo'); if (b) b.hidden = false; });
  /* صفحة التثبيت للآيفون فقط (الأندرويد عنده التطبيق) */
  if (!ios || st || Date.now() - skip < 7 * 864e5) return;
  var share = '<svg viewBox="0 0 24 24" class="i"><path d="M12 3v12"/><path d="M8 7l4-4 4 4"/><path d="M5 12v7a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-7"/></svg>';
  var plus = '<svg viewBox="0 0 24 24" class="i"><rect x="4" y="4" width="16" height="16" rx="4"/><path d="M12 8v8M8 12h8"/></svg>';
  var ok = '<svg viewBox="0 0 24 24" class="i"><path d="M5 12l5 5 9-10"/></svg>';
  var feats = [['💬', 'المحادثات والكروبات'], ['📞', 'مكالمات صوتية'], ['🎤', 'رسائل صوتية'], ['📊', 'الدرجات والغيابات'], ['🗓️', 'الجدول الأسبوعي'], ['📚', 'الملازم والوزاري'], ['📣', 'الإعلانات والقنوات'], ['🔒', 'قفل Face ID']];
  var steps = ios ? [
    [share, 'اضغط زر المشاركة', safari ? 'الزر اللي بيه سهم لفوك ⬆︎ بشريط سفاري تحت' : 'افتح هذا الرابط بـ <b>Safari</b> أولاً، بعدين اضغط زر المشاركة ⬆︎'],
    [plus, 'اختار «إضافة إلى الشاشة الرئيسية»', 'نزّل بالقائمة شوية إذا ما بيّن'],
    [ok, 'اضغط «إضافة»', 'يطلع أيقونة «تعليم الفارابي» على شاشتك، افتح منها']
  ] : [
    [plus, 'اضغط زر «تثبيت التطبيق»', 'أو من قائمة المتصفح ⋮ اختار «تثبيت التطبيق» / «إضافة إلى الشاشة الرئيسية»'],
    [ok, 'وافق على التثبيت', 'يطلع أيقونة «تعليم الفارابي» على شاشتك، افتح منها']
  ];
  var h = '<div class="ip">' +
    '<div class="ihero"><img src="apple-touch-icon.png" alt=""><div class="ititle">تعليم الفارابي</div><div class="isub">ثانوية الفارابي الأهلية للبنين</div></div>' +
    '<div class="gl istep"><div class="t17 b8" style="margin-bottom:6px">ثبّت التطبيق على ' + (ios ? 'آيفونك' : 'جهازك') + '</div>' +
    steps.map(function (s, i) { return '<div class="irow"><div class="inum">' + (i + 1) + '</div><div class="f1"><div class="t15 b8">' + s[1] + '</div><div class="t13 c2 b6">' + s[2] + '</div></div><div class="iic">' + s[0] + '</div></div>'; }).join('') +
    '<button class="prim" id="instgo" hidden style="margin-top:8px">تثبيت التطبيق</button></div>' +
    '<div class="gl"><div class="t15 b8" style="margin-bottom:10px">مميزات التطبيق</div><div class="ifeat">' + feats.map(function (f) { return '<div><span>' + f[0] + '</span>' + f[1] + '</div>'; }).join('') + '</div></div>' +
    '<span class="ilater tap" id="instskip">متابعة بالمتصفح بدون تثبيت</span>' +
    (ios ? '<div class="iarrow">' + share + '<span>زر المشاركة هنا</span></div>' : '') + '</div>';
  var o = D.createElement('div'); o.id = 'inst'; o.innerHTML = h; D.body.appendChild(o);
  if (bip) D.getElementById('instgo').hidden = false;
  D.getElementById('instgo').onclick = function () { if (!bip) return; bip.prompt(); bip.userChoice.then(function (c) { if (c && c.outcome === 'accepted') o.remove(); }); };
  D.getElementById('instskip').onclick = function () { try { localStorage.setItem('afw_ins_skip', String(Date.now())); } catch (e) { } o.remove(); };
  W.addEventListener('appinstalled', function () { o.remove(); });
})();
