/* af-ui4.js — غرفة المحادثة الحقيقية بالتصميم الجديد (زجاجي دافئ فاتح/داكن) + نقل الجلد لواجهة الإدارة */
(function () {
  'use strict';
  var dark = false; try { dark = localStorage.getItem('sk_theme') === 'n'; } catch (e) {}
  var P = 'html:root body:not(#za):not(#zb):not(#zc) ';
  var c = dark ? { bg: 'linear-gradient(165deg,#221c18 0%,#1b1714 55%,#241a15 100%)', gl: 'rgba(255,255,255,.08)', gb: 'rgba(255,255,255,.12)', tx: '#f3ece4', mu: '#b4a89c', ot: 'rgba(255,255,255,.09)', nm: '#f0a07c', pill: 'rgba(40,33,28,.86)' }
    : { bg: 'linear-gradient(165deg,#f8f1e6 0%,#f5efe4 45%,#f6e3d3 100%)', gl: 'rgba(255,255,255,.72)', gb: 'rgba(255,255,255,.9)', tx: '#2a211c', mu: '#8a7a6c', ot: 'rgba(255,255,255,.82)', nm: '#c8643f', pill: 'rgba(255,255,255,.86)' };
  var A = '#e07f58', A2 = '#c8643f';
  var css = [
    P + '#ch,' + P + '#ch .ch-m,' + P + '#ch #cl{background:' + c.bg + '!important;background-image:' + c.bg + '!important;color:' + c.tx + '!important}',
    P + '#ch .ch-h{background:transparent!important;border:0!important;box-shadow:none!important;padding-top:calc(env(safe-area-inset-top,0px) + 10px)!important}',
    P + '#ch .ch-h .ch-c{background:' + c.gl + '!important;border:1px solid ' + c.gb + '!important;color:' + c.tx + '!important;box-shadow:0 6px 18px rgba(120,70,40,.10)!important;backdrop-filter:blur(14px);-webkit-backdrop-filter:blur(14px)}',
    P + '#ch .ch-h .ch-c svg{stroke:' + c.tx + '!important;color:' + c.tx + '!important}',
    P + '#ch .ch-p{background:' + c.gl + '!important;border:1px solid ' + c.gb + '!important;box-shadow:0 6px 18px rgba(120,70,40,.10)!important;backdrop-filter:blur(14px);-webkit-backdrop-filter:blur(14px)}',
    P + '#ch .ch-p .tx b{color:' + c.tx + '!important;font-weight:800!important}',
    P + '#ch .ch-p .tx small,' + P + '#ch #hs{color:' + c.mu + '!important}',
    P + '#ch .r,' + P + '#ch .r.me{background:transparent!important;background-image:none!important;box-shadow:none!important;border:0!important}',
    P + '#ch .r .bb{background:' + c.ot + '!important;color:' + c.tx + '!important;border:1px solid ' + c.gb + '!important;border-radius:20px!important;box-shadow:0 4px 14px rgba(120,70,40,.08)!important}',
    P + '#ch .r.me .bb{background:linear-gradient(135deg,' + A + ',' + A2 + ')!important;color:#fff!important;border:0!important;box-shadow:0 6px 16px rgba(200,100,63,.28)!important}',
    P + '#ch .r .bb .bn span:first-child{color:' + c.nm + '!important}',
    P + '#ch .r .bb .bd{background:rgba(224,127,88,.16)!important;color:' + A2 + '!important;border:0!important}',
    P + '#ch .r .bb .tm,' + P + '#ch .r .bb .tm span{color:' + c.mu + '!important}',
    P + '#ch .r.me .bb .tm *,' + P + '#ch .r.me .bb .tm,' + P + '#ch .r.me .bb .tm span,' + P + '#ch .r.me .bb .tm svg{color:rgba(255,255,255,.85)!important;stroke:rgba(255,255,255,.85)!important}',
    P + '#ch .r.me .bb a{color:#fff!important}',
    P + '#ch .r .dl{background:' + c.gl + '!important;border:1px solid ' + c.gb + '!important;color:' + c.mu + '!important}',
    P + '#ch .r .dl svg{stroke:' + c.mu + '!important}',
    P + '#ch .em{color:' + c.mu + '!important}',
    P + '#ch .ch-i{background:transparent!important;border:0!important;box-shadow:none!important}',
    P + '#ch .ch-pill{background:' + c.pill + '!important;border:1px solid ' + c.gb + '!important;box-shadow:0 8px 24px rgba(120,70,40,.14)!important;backdrop-filter:blur(16px);-webkit-backdrop-filter:blur(16px)}',
    P + '#ch .ch-pill #ci,' + P + '#ch .ch-pill .aci{color:' + c.tx + '!important}',
    P + '#ch .ch-pill .aci:empty:before{color:' + c.mu + '!important}',
    P + '#ch .ch-pill .ch-c svg,' + P + '#ch .ch-pill #cplus svg{stroke:' + c.mu + '!important;color:' + c.mu + '!important}',
    P + '#ch #cs,' + P + '#ch .ch-s{background:linear-gradient(135deg,' + A + ',' + A2 + ')!important;border:0!important;box-shadow:0 6px 16px rgba(200,100,63,.35)!important}',
    P + '#ch #cs svg{stroke:#fff!important;color:#fff!important}',
    P + '#ch .ldm{background:' + c.gl + '!important;color:' + c.tx + '!important;border:1px solid ' + c.gb + '!important;border-radius:16px!important}'
  ];
  css.push(
    P + '.afp{background:' + c.bg + '!important;color:' + c.tx + '!important;animation:none!important}',
    P + '.afp .afp-h{background:transparent!important;flex-wrap:wrap!important;padding:calc(14px + env(safe-area-inset-top,0px)) 16px 4px!important;border:0!important;box-shadow:none!important}',
    P + '.afp .afp-b{width:44px!important;height:44px!important;border-radius:50%!important;background:' + c.gl + '!important;border:1px solid ' + c.gb + '!important;color:' + c.tx + '!important;box-shadow:0 6px 18px rgba(120,70,40,.10)!important;display:grid!important;place-items:center!important;font-size:24px!important}',
    P + '.afp .afp-h h2{flex-basis:100%!important;font-size:30px!important;font-weight:800!important;margin:14px 4px 4px!important;color:' + c.tx + '!important}',
    P + '.afp .afp-s{padding:8px 16px 40px!important;display:flex!important;flex-direction:column!important;gap:14px!important;overflow-y:auto!important}',
    P + '.afp .afp-c{background:' + c.gl + '!important;border:1px solid ' + c.gb + '!important;border-radius:24px!important;padding:16px!important;box-shadow:0 6px 20px rgba(120,70,40,.08)!important;color:' + c.tx + '!important}',
    P + '.afp .afp-c h3{font-size:16.5px!important;font-weight:800!important;color:' + c.tx + '!important;margin:0 0 10px!important}',
    P + '.afp .afp-c p,' + P + '.afp .afp-c small{font-size:13.5px!important;line-height:1.7!important;color:' + c.mu + '!important}',
    P + '.afp .afp-c b{font-size:16px!important;color:' + c.tx + '!important}',
    P + '.afp .afs{display:flex!important;flex-wrap:wrap!important;gap:8px!important}',
    P + '.afp .afs button{border:1px solid ' + c.gb + '!important;background:' + c.ot + '!important;color:' + c.tx + '!important;border-radius:999px!important;padding:9px 16px!important;font-weight:700!important}',
    P + '.afp .afs button.on{background:linear-gradient(135deg,' + A + ',' + A2 + ')!important;color:#fff!important;border-color:transparent!important;box-shadow:0 6px 14px rgba(200,100,63,.28)!important}',
    P + '.aftog{background:' + (dark ? 'rgba(255,255,255,.16)' : 'rgba(43,36,32,.16)') + '!important}',
    P + '.aftog.on{background:linear-gradient(135deg,' + A + ',' + A2 + ')!important}',
    P + '.afp input,' + P + '.afp textarea,' + P + '.afp select{background:' + c.ot + '!important;border:1px solid ' + c.gb + '!important;border-radius:16px!important;color:' + c.tx + '!important}',
    P + '.afp .afmsg{border-radius:14px!important}'
  );
  if (!dark) css.push(
    P + '.cx.tg,' + P + '.tg-cmw{--bg:#f5efe4;--pill:rgba(255,255,255,.88);--bub:rgba(255,255,255,.86);--bub2:#fff4ea;--tx:#2a211c;--mut:#8a7a6c;--ac:#c8643f;--lnk:#c8643f;--btn:#e07f58;--line:rgba(43,36,32,.1);--chip:rgba(255,255,255,.75);--me:#e07f58}',
    P + '.cx.tg{background:' + c.bg + '!important}',
    P + '.cx.tg .tg-m{background:transparent!important;background-image:none!important}'
  );
  css = css.join('\n');

  function stickFix() {
    var D = document, stick = true, force = 0;
    try { if (window.frameElement && window.frameElement.id === 'chatFrame') { var z = D.createElement('style'); z.textContent = '#sk-bar,#m3host{display:none!important}'; (D.head || D.documentElement).appendChild(z); } } catch (e) {}
    function cl() { return D.getElementById('cl'); }
    function bottom() { var l = cl(); if (l && (stick || Date.now() < force)) l.scrollTop = l.scrollHeight; }
    D.addEventListener('scroll', function (e) { var l = e.target; if (l && l.id === 'cl' && Date.now() > force) stick = l.scrollHeight - l.scrollTop - l.clientHeight < 140; }, true);
    D.addEventListener('load', function (e) { var t = e.target; if (t && t.tagName === 'IMG' && t.closest && t.closest('#cl')) bottom(); }, true);
    function sent() { force = Date.now() + 3000; stick = true; [60, 300, 900, 1800].forEach(function (ms) { setTimeout(bottom, ms); }); }
    D.addEventListener('click', function (e) { if (e.target && e.target.closest && e.target.closest('#cs')) sent(); }, true);
    D.addEventListener('keydown', function (e) { if (e.key === 'Enter' && e.target && e.target.id === 'ci') sent(); }, true);
    if (!window.__af4dark) { var M = { '#232d36': 'rgba(255,255,255,.82)', '#26323c': 'rgba(255,255,255,.82)', '#1f272e': 'rgba(255,255,255,.82)', '#1a232b': 'rgba(255,255,255,.86)', '#171c22': 'rgba(255,255,255,.86)', '#161c20': 'rgba(255,255,255,.86)', '#11161b': 'rgba(255,255,255,.9)', '#151515': 'rgba(255,255,255,.9)', '#1d6fd6': '#c8643f', '#17382a': 'rgba(111,207,143,.2)', '#43201f': 'rgba(255,123,123,.16)' };
      var fixT = function () { var st = D.getElementById('af-tgch-css'); if (!st || st.__af4) return; st.__af4 = 1; var t = st.textContent; Object.keys(M).forEach(function (k) { t = t.split(k).join(M[k]); }); st.textContent = t; };
      fixT(); setInterval(fixT, 1500); }
    var mo = new MutationObserver(function () { if (stick) bottom(); });
    setInterval(function () { var l = cl(); if (l && !l.__af4) { l.__af4 = 1; stick = true; mo.observe(l, { childList: true }); setTimeout(bottom, 80); } }, 600);
  }
  var add = '<style id="af-ui4">' + css + '</style><script>window.__af4dark=' + (dark ? 1 : 0) + ';(' + stickFix.toString() + ')()<\/script>';
  window.USER_CSS = (window.USER_CSS || '') + add;
  /* نفس طبقة التصميم الجديد لواجهة الإدارة (af-skin + af-ui2 + af-ui3 + هذا الملف) */
  try { var U = window.USER_CSS, i = U.indexOf('<style id="af-skin">'); window.SKIN_HEAD = i >= 0 ? U.slice(i) : add; } catch (e) { window.SKIN_HEAD = add; }
})();
