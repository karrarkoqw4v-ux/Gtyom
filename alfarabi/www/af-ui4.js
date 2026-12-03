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
  ].join('\n');
  var add = '<style id="af-ui4">' + css + '</style>';
  window.USER_CSS = (window.USER_CSS || '') + add;
  /* نفس طبقة التصميم الجديد لواجهة الإدارة (af-skin + af-ui2 + af-ui3 + هذا الملف) */
  try { var U = window.USER_CSS, i = U.indexOf('<style id="af-skin">'); window.SKIN_HEAD = i >= 0 ? U.slice(i) : add; } catch (e) { window.SKIN_HEAD = add; }
})();
