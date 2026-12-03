/* af-skin.js — الهوية الجديدة (داكن + قرميدي زجاجي). طبقة CSS فوق التصميم الحالي بدون تغيير وظائف التطبيق.
   تُحقن في: صفحة الدخول (الوثيقة الرئيسية) + واجهة الطالب/المدرس/ولي الأمر (iframe المستخدم). واجهة الإدارة لا تُمَسّ. */
(function () {
  'use strict';
  var LIGHT = true; try { LIGHT = localStorage.getItem('sk_theme') !== 'n'; } catch (e) {}
  var BGL = 'radial-gradient(120% 60% at 90% 0%,#f8dcc4 0,transparent 55%),radial-gradient(90% 50% at 0% 30%,#e9d6b8 0,transparent 55%),radial-gradient(100% 60% at 80% 100%,#f0c4a8 0,transparent 60%),#f5efe4';
  function T(css) {
    if (!LIGHT) return css;
    var R = [
      [/radial-gradient\(120% 70% at 85% 100%,rgba\(224,127,88,\.55\),transparent 60%\),radial-gradient\(90% 55% at 10% 0%,rgba\(150,70,40,\.35\),transparent 60%\),#13100e/g, BGL],
      [/radial-gradient\(120% 60% at 85% 100%,rgba\(224,127,88,\.4\d?\),transparent 60%\),#13100e/g, BGL],
      [/#13100e/g, '#f5efe4'], [/#1d1714/g, '#fffaf3'], [/#f4ede5/g, '#2b2420'], [/#a99c91/g, 'rgba(43,36,32,.62)'], [/#d6c8bd/g, '#2b2420'],
      [/(?<!135deg,)#e07f58/g, '#c9633f'], [/#f0a483/g, '#c9633f'],
      [/rgba\(30,24,21,\.82\)/g, 'rgba(255,252,247,.72)'], [/rgba\(32,26,23,\.9\d?\)/g, 'rgba(255,250,243,.96)'], [/rgba\(40,32,28,\.95\)/g, 'rgba(255,250,243,.97)'],
      [/rgba\(255,255,255,\.07\)/g, 'rgba(255,252,247,.78)'], [/rgba\(255,255,255,\.075\)/g, 'rgba(255,252,247,.58)'], [/rgba\(255,255,255,\.085\)/g, 'rgba(255,252,247,.58)'],
      [/rgba\(255,255,255,\.12\)/g, 'rgba(255,252,247,.78)'], [/rgba\(255,255,255,\.11\)/g, 'rgba(255,255,255,.85)'], [/rgba\(255,255,255,\.1\)/g, 'rgba(255,255,255,.7)'], [/rgba\(255,255,255,\.08\)/g, 'rgba(43,36,32,.1)'],
      [/rgba\(0,0,0,\.55\)/g, 'rgba(0,0,0,.4)'], [/rgba\(0,0,0,\.(3|35|45|5)\)/g, 'rgba(60,40,20,.16)']
    ];
    R.forEach(function (r) { css = css.replace(r[0], r[1]); });
    return css;
  }
  window.skT = T; window.skLight = LIGHT;

  var V = ':root{--sk-bg:#13100e;--sk-tx:#f4ede5;--sk-mu:#a99c91;--sk-ac:#e07f58;--sk-ac2:#c4573a;--sk-gl:rgba(255,255,255,.075);--sk-gl2:rgba(255,255,255,.12);--sk-bd:rgba(255,255,255,.11);--sk-grad:linear-gradient(135deg,#e07f58,#c4573a);--sk-field:rgba(255,255,255,.07)}';
  var BG = 'html,body{background:#13100e!important;color:var(--sk-tx)}' +
    '.bg{background:radial-gradient(120% 70% at 85% 100%,rgba(224,127,88,.55),transparent 60%),radial-gradient(90% 55% at 10% 0%,rgba(150,70,40,.35),transparent 60%),#13100e!important;filter:none!important}' +
    '.bg-tint{background:transparent!important}';
  /* ===== واجهة المستخدم (داخل iframe) ===== */
  var U = V + BG +
    ':root{--text:#f4ede5;--muted:#a99c91;--glass:rgba(255,255,255,.075);--glass-border:rgba(255,255,255,.11);--blue:#e07f58;--blue-dark:#c4573a;--link:#f0a483;--radius:26px}' +
    'body{color:var(--sk-tx)!important}' +
    '.card,.hbn,.rows .rw,.li,.tc,.chip,.back,.sheet,.drawer,.burger,.option,.fd,.mw,.box,.bx{-webkit-backdrop-filter:blur(22px) saturate(1.2);backdrop-filter:blur(22px) saturate(1.2)}' +
    '.card:not(:has(> .hbn)){background:var(--sk-gl)!important;border:1px solid var(--sk-bd)!important;box-shadow:0 18px 50px rgba(0,0,0,.35)!important}' +
    /* بطاقة الترحيب */
    '.hbn::before,.hbn::after{display:none!important}.card:has(> .hbn){padding-bottom:130px!important}' +
    '.af-hq-grid{display:grid!important;grid-template-columns:1fr 1fr!important;gap:14px!important}' +
    '.af-hq-btn[data-hq="chat"]{display:none!important}.rows{display:none!important}' +
    '.af-hq-btn{min-height:150px!important;align-items:flex-start!important;justify-content:space-between!important;flex-direction:column!important;padding:18px!important;text-align:right!important}' +
    '.af-hq-btn[data-hq="schedule"]{grid-column:1/-1!important;background:var(--sk-grad)!important;border:0!important;min-height:132px!important;box-shadow:0 18px 44px rgba(196,87,58,.45)!important}' +
    '.af-hq-btn[data-hq="schedule"] b,.af-hq-btn[data-hq="schedule"] small{color:#fff!important}.af-hq-btn[data-hq="schedule"] .af-hq-ic{background:rgba(255,255,255,.22)!important;box-shadow:none!important}' +
    '.af-hq-btn b{font-size:19px!important}.af-hq-btn small{font-size:13px!important}' +
    '.hbn{background:transparent!important;box-shadow:none!important;border:0!important;padding:6px 4px 14px!important}.hbn b{font-size:26px!important;line-height:1.3!important}.hbn small{font-size:15px!important;opacity:.8}.hbn span{display:none!important}.hbn-i{border:2px solid rgba(255,255,255,.18)!important}' +
    '.hbn b,.hbn small{color:var(--sk-tx)!important}' +
    /* أزرار الشبكة */
    '.af-hq-btn{background:var(--sk-gl)!important;border:1px solid var(--sk-bd)!important;box-shadow:0 10px 30px rgba(0,0,0,.28)!important;color:var(--sk-tx)!important;border-radius:26px!important}' +
    '.af-hq-btn b{color:var(--sk-tx)!important}.af-hq-btn small{color:var(--sk-mu)!important}' +
    '.af-hq-ic{background:var(--sk-grad)!important;box-shadow:0 8px 20px rgba(196,87,58,.4)!important;border-radius:16px!important}' +
    '.af-hq-btn[data-hq="absence"] .af-hq-ic{background:linear-gradient(135deg,#d9728a,#b04566)!important}' +
    '.af-hq-btn[data-hq="grades"] .af-hq-ic{background:linear-gradient(135deg,#6ab38a,#3f8a63)!important}' +
    '.af-hq-btn[data-hq="plans"] .af-hq-ic{background:linear-gradient(135deg,#a58bc9,#7658a0)!important}' +
    '.af-hq-btn[data-hq="schedule"] .af-hq-ic{background:linear-gradient(135deg,#e3a94c,#c98424)!important}' +
    '.af-hq-btn[data-hq="chat"] .af-hq-ic{background:var(--sk-grad)!important}' +
    '.rows .rw{background:var(--sk-gl)!important;border:1px solid var(--sk-bd)!important;color:var(--sk-mu)!important}.rows .rw span{color:var(--sk-tx)!important}' +
    /* القوائم والرقائق */
    '.li,.tc{background:var(--sk-gl)!important;border:1px solid var(--sk-bd)!important;color:var(--sk-tx)!important;box-shadow:none!important}' +
    '.li small,.tc small{color:var(--sk-mu)!important}' +
    '.chip{background:var(--sk-gl)!important;color:var(--sk-mu)!important;border:1px solid var(--sk-bd)!important}.chip.on{background:var(--sk-grad)!important;color:#fff!important;border-color:transparent!important}' +
    '.back,.burger{background:var(--sk-gl2)!important;border:1px solid var(--sk-bd)!important;color:var(--sk-tx)!important;box-shadow:none!important}.burger i{background:var(--sk-tx)!important}.back svg{stroke:var(--sk-tx)!important}' +
    /* الأوراق السفلية والقائمة الجانبية */
    '.sheet,.drawer{background:rgba(32,26,23,.94)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)!important}.sheet h2,.drawer h2{color:var(--sk-tx)!important}' +
    '.option,.sheet .option,.drawer .option,.sc .option{background:var(--sk-gl)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)!important}' +
    '.overlay{background:rgba(0,0,0,.55)!important}' +
    'input,textarea,select{background:rgba(255,255,255,.07)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)!important}input::placeholder,textarea::placeholder{color:var(--sk-mu)!important}' +
    'h1,h2,h3,h4,b,strong,label{color:inherit}' +
    '.sc,.list{color:var(--sk-tx)}' +
    /* الشريط السفلي: كبسولة زجاجية + زر محادثات مركزي */
    '.nav{background:rgba(30,24,21,.82)!important;border:1px solid var(--sk-bd)!important;box-shadow:0 14px 40px rgba(0,0,0,.5)!important;-webkit-backdrop-filter:blur(26px);backdrop-filter:blur(26px);border-radius:34px!important}' +
    '.nb{background:transparent!important;color:var(--sk-mu)!important;box-shadow:none!important}.nb svg{stroke:currentColor}' +
    '.nb.on{background:var(--sk-grad)!important;color:#fff!important;box-shadow:0 8px 22px rgba(196,87,58,.45)!important}' +
    '.nb[data-v="school"]{display:none!important}' +
    '.nb.sk-chat{background:var(--sk-grad)!important;color:#fff!important;width:58px!important;min-width:58px!important;height:58px!important;border-radius:50%!important;margin-top:-22px;box-shadow:0 10px 26px rgba(196,87,58,.55)!important;flex:none!important;padding:0!important}.nb.sk-chat span{display:none}' +
    '.nb.sk-chat svg{width:26px!important;height:26px!important;stroke:#fff!important}' +
    '.card:has(> .back){background:transparent!important;border:0!important;box-shadow:none!important;-webkit-backdrop-filter:none;backdrop-filter:none}' +
    '.title,.subtitle,h1.title{color:var(--sk-tx)!important}.subtitle,.sub{color:var(--sk-mu)!important}' +
    '.tc,.tc b,.tc .tn,.tc span,.li b,.li span,.opt-text,.option span{color:var(--sk-tx)!important}.tc small,.tc .tn{color:var(--sk-mu)!important}' +
    '.fd,.fd input,.bt.ghost{background:var(--sk-gl)!important;color:var(--sk-tx)!important}' +
    '.bt{background:var(--sk-grad)!important;color:#fff!important;border:0!important}' +
    '.sp{background:radial-gradient(120% 60% at 85% 100%,rgba(224,127,88,.45),transparent 60%),#13100e!important;color:var(--sk-tx)!important}' +
    '.sp-h{background:transparent!important}.sp-lg{border:4px solid #fff!important;box-shadow:0 10px 26px rgba(120,70,40,.22)!important;background-color:#fff!important;background-size:cover!important;background-position:center!important}.sp-h h1,.sp-h b,.sp-mt,.sp-mt *{color:var(--sk-tx)!important}.sp-i{background:var(--sk-gl2)!important;color:var(--sk-tx)!important}' +
    '.sp-top,.sp-sc{background:transparent!important;color:var(--sk-tx)!important}.sp-cv:not([style*=url]){background:var(--sk-grad)!important}' +
    '.sp-d,.sp-p{background:var(--sk-gl)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)!important;box-shadow:none!important;border-radius:22px!important}.sp-bd,.sp-tabs,.sp-mt,.sp-bt{background:transparent!important;border:0!important;box-shadow:none!important;color:var(--sk-tx)!important}.sp-sc>.sp-bio,.sp-sc>.sp-dm{display:none!important}.sp-h,.sp-mt{text-align:center!important;justify-content:center!important}.sp-tabs{border-radius:22px!important;background:var(--sk-gl)!important;border:1px solid var(--sk-bd)!important;margin:8px 12px!important}' +
    '.sp-sc *,.sp-top *{color:inherit}.sp-sc h3,.sp-sc b,.sp-sc strong{color:var(--sk-tx)!important}.sp-sc a{color:#f0a483!important}' +
    '.sp-b{background:var(--sk-grad)!important;color:#fff!important}.sp-b.g{background:var(--sk-gl2)!important;color:var(--sk-tx)!important}' +
    '.sp-tabs button{background:transparent!important;color:var(--sk-mu)!important}.sp-tabs button.on{background:var(--sk-grad)!important;color:#fff!important}' +
    '.toast{background:rgba(40,32,28,.95)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)}' +
    /* المحادثة: فقاعات قرميدية */
    '#ch,#gi{background:#13100e!important}.ch-m .me,.ch-m .m.me,.bub.me{background:var(--sk-grad)!important;color:#fff!important}';

  /* ===== شاشة الدخول (الوثيقة الرئيسية) ===== */
  var L = V +
    'html,body{background:#13100e!important}' +
    'body{color:var(--sk-tx)!important}' +
    '.bg{background:radial-gradient(120% 70% at 85% 100%,rgba(224,127,88,.55),transparent 60%),radial-gradient(90% 55% at 10% 0%,rgba(150,70,40,.35),transparent 60%),#13100e!important;filter:none!important}.bg-tint{background:transparent!important}' +
    '.card{background:var(--sk-gl)!important;border:1px solid var(--sk-bd)!important;box-shadow:0 24px 60px rgba(0,0,0,.45)!important;-webkit-backdrop-filter:blur(26px);backdrop-filter:blur(26px);color:var(--sk-tx)!important}' +
    '.title,.card h1,.card h2,.card h3,.card b{color:var(--sk-tx)!important}.hint,.card p,.card small,.card label,.card span{color:var(--sk-mu)}' +
    '.logo{background:#fff!important}' +
    '.btn-primary,.btn-prim,.btn,#studentBtn,#teacherBtn,#parentBtn,#adminBtn{background:var(--sk-grad)!important;color:#fff!important;border:0!important;box-shadow:0 12px 28px rgba(196,87,58,.45)!important}' +
    '#lvlMid,#lvlPrep,#schoolAdminBtn,#myAccBtn,.role-btn{background:var(--sk-gl)!important;border:1px solid var(--sk-bd)!important;box-shadow:0 10px 30px rgba(0,0,0,.3)!important;color:var(--sk-tx)!important;-webkit-backdrop-filter:blur(20px);backdrop-filter:blur(20px)}' +
    '#lvlMid *,#lvlPrep *,#schoolAdminBtn *,#myAccBtn *{color:inherit!important}#lvlMid small,#lvlPrep small,#schoolAdminBtn small,#myAccBtn small,#lvlMid span:not(:first-child){color:var(--sk-mu)!important}' +
    '#lvlMid{background:var(--sk-grad)!important;border:0!important;color:#fff!important}#lvlMid small,#lvlMid span{color:rgba(255,255,255,.85)!important}' +
    'input,select,textarea{background:rgba(255,255,255,.07)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)!important}input::placeholder{color:var(--sk-mu)!important}' +
    '.field{background:rgba(255,255,255,.07)!important;border:1px solid var(--sk-bd)!important}.field input{background:transparent!important;border:0!important}' +
    '#lvlMid *{color:#fff!important}' +
    '.field,.field *{color:var(--sk-tx)}.field svg{stroke:var(--sk-mu)!important}' +
    '.grade{background:var(--sk-gl)!important;color:var(--sk-mu)!important;border:1px solid var(--sk-bd)!important}.grade.on{background:var(--sk-grad)!important;color:#fff!important;border-color:transparent!important}' +
    '.sheet,.drawer,.sc{background:rgba(32,26,23,.95)!important;color:var(--sk-tx)!important}.option{background:var(--sk-gl)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)!important}' +
    '.support-link{background:var(--sk-gl)!important;color:var(--sk-tx)!important;border:1px solid var(--sk-bd)!important}' +
    '.ver,.version{color:var(--sk-mu)!important}' +
    /* ===== إعادة بناء مظهر الدخول بحسب التصميم المعتمد ===== */
    '.app{justify-content:flex-start!important;align-items:stretch!important;padding:calc(18px + env(safe-area-inset-top,0px)) 16px 24px!important}' +
    '.card,.card.compact{background:transparent!important;border:0!important;box-shadow:none!important;-webkit-backdrop-filter:none!important;backdrop-filter:none!important;width:100%!important;max-width:none!important;padding:0!important;display:flex;flex-direction:column;gap:14px}' +
    '.card[hidden]{display:none!important}' +
    '.card>.back{position:static!important;align-self:flex-start;width:42px!important;height:42px!important;border-radius:50%!important;display:grid!important;place-items:center;margin:0!important;background:var(--sk-gl2)!important;border:1px solid var(--sk-bd)!important;box-shadow:0 4px 14px rgba(0,0,0,.08)!important}' +
    '.logo{position:relative!important;top:auto!important;left:auto!important;right:auto!important;transform:none!important;width:100px!important;height:100px!important;border-radius:50%!important;margin:0 auto!important;background:var(--sk-gl2)!important;border:1px solid var(--sk-bd)!important;box-shadow:0 8px 28px rgba(0,0,0,.12)!important;display:grid;place-items:center;overflow:hidden;flex:none}' +
    '.logo img{width:100%!important;height:100%!important;object-fit:contain!important;border-radius:50%!important;padding:12px;background:#fff}' +
    '.title,.card h1{font-size:34px!important;font-weight:800!important;line-height:1.25!important;text-align:right!important;margin:0!important;letter-spacing:-.3px}' +
    '#loginCard>.title,#loginCard>.subtitle{text-align:right!important}' +
    '.subtitle,.hint{font-size:15.5px!important;line-height:1.8!important;text-align:right!important;color:var(--sk-mu)!important;margin:-8px 0 0!important}' +
    '.hint{margin:0!important}' +
    '.form{display:flex!important;flex-direction:column;gap:12px;margin:0!important}' +
    '.field{height:54px!important;border-radius:18px!important;background:var(--sk-field)!important;border:1px solid rgba(43,36,32,.1)!important;padding:0 16px!important;display:flex!important;align-items:center;gap:10px;box-shadow:none!important}' +
    '.field:focus-within{border-color:var(--sk-ac)!important;box-shadow:0 0 0 4px rgba(201,99,63,.2)!important}' +
    '.field input,.field select{font-size:16.5px!important;height:100%!important;flex:1;min-width:0}' +
    '.btn-primary,button.btn-primary{height:54px!important;border-radius:27px!important;background:var(--sk-grad)!important;color:#fff!important;font-size:17px!important;font-weight:800!important;box-shadow:0 10px 24px rgba(196,87,58,.35),inset 0 1px 0 rgba(255,255,255,.3)!important;width:100%!important;border:0!important}' +
    '.lvl{gap:0!important;border-radius:22px;overflow:hidden;background:var(--sk-gl)!important;border:1px solid var(--sk-bd);box-shadow:0 8px 28px rgba(0,0,0,.08);-webkit-backdrop-filter:blur(26px);backdrop-filter:blur(26px)}' +
    '.lvlbtn{background:transparent!important;color:var(--sk-tx)!important;box-shadow:none!important;border:0!important;border-bottom:1px solid rgba(43,36,32,.1)!important;border-radius:0!important;margin:0!important;padding:11px 14px!important;min-height:64px;gap:13px!important;position:relative}' +
    '.lvlbtn:last-child{border-bottom:0!important}.lvlbtn::after{display:none!important}' +
    '.lvlbtn::before{content:"";position:absolute;left:16px;top:50%;width:8px;height:8px;border-left:2px solid var(--sk-mu);border-bottom:2px solid var(--sk-mu);transform:translateY(-50%) rotate(45deg)}' +
    '.lvlbtn .lvl-ico{width:36px!important;height:36px!important;border-radius:11px!important;background:linear-gradient(135deg,#e07f58,#c4573a)!important;color:#fff!important;display:grid;place-items:center;flex:none}' +
    '.lvlbtn .lvl-ico svg{width:20px;height:20px;stroke:#fff!important}' +
    '.lvlbtn.prep-lvl .lvl-ico{background:linear-gradient(135deg,#e3a94c,#c98424)!important}' +
    '.lvlbtn .lvl-t{font-size:17px!important;font-weight:700!important;color:var(--sk-tx)!important;line-height:1.4;flex:1}.lvlbtn .lvl-t small{display:block;font-size:13.5px!important;font-weight:500;color:var(--sk-mu)!important}' +
    '#schoolAdminBtn .lvl-ico{background:linear-gradient(135deg,#8f8478,#6a6055)!important}' +
    '#myAccBtn,#schoolAdminBtn{border:1px solid var(--sk-bd)!important;border-radius:22px!important;background:var(--sk-gl)!important;box-shadow:0 8px 28px rgba(0,0,0,.08)!important;margin-top:0!important}' +
    '#myAccBtn .lvl-ico{background:linear-gradient(135deg,#d9667a,#b4405a)!important}' +
    '#myAccMenu .lvlbtn,#myAccMenu .lvl-ico{background-image:none}' +
    '.sup,.about-app{position:fixed!important;bottom:calc(18px + env(safe-area-inset-bottom,0px))!important;top:auto!important;height:48px!important;width:calc(50% - 22px)!important;border-radius:27px!important;background:var(--sk-gl2)!important;border:1px solid var(--sk-bd)!important;color:var(--sk-tx)!important;font-size:17px!important;font-weight:800!important;box-shadow:none!important;display:flex!important;align-items:center;justify-content:center}.sup{left:16px!important;right:auto!important}.about-app{right:16px!important;left:auto!important}' +
    '.bottom-link,.bottom-link a,.hint a,a{color:var(--sk-ac)!important;font-weight:700}' +
    '.s-label{font-size:13px;font-weight:700;color:var(--sk-mu)!important;margin:0 6px!important}' +
    '.s-grades{display:flex;flex-wrap:wrap;gap:8px}.grade{border-radius:22px!important;padding:8px 16px!important;font-size:15px!important;font-weight:700!important}' +
    '.error,.s-status,.t-status{text-align:right}' +
    '.welcome{justify-content:center;min-height:calc(100vh - 80px);align-items:center;text-align:center;gap:16px}' +
    '.welcome .wl-logo{width:130px!important;height:130px!important;border-radius:50%!important;margin:0 auto!important}' +
    '.welcome .wl-glow,.welcome .wl-hi,.welcome .wl-bar{display:none!important}' +
    '.welcome .wl-t,.welcome .wl-s{background:none!important;-webkit-text-fill-color:currentColor!important;color:var(--sk-tx)!important;text-align:center!important;animation:none!important;opacity:1!important}' +
    '.welcome .wl-t{font-size:30px!important;font-weight:800!important;margin:0!important}.welcome .wl-s{font-size:16px!important;font-weight:500!important;color:var(--sk-mu)!important;margin:0!important}' +
    '.welcome .wl-go{width:calc(100% - 32px)!important;position:absolute;bottom:0}' +
    '.card:not(#studentCard):not(#teacherCard):not(#parentCard):not(#adminCard):not(#loginCard):not(.welcome)>.logo{display:none!important}.lvlbtn,.lvl{opacity:1!important;filter:none!important;animation:none!important}' +
    '#lvlMid{background:transparent!important;border:0!important;color:var(--sk-tx)!important}#lvlMid .lvl-t,#lvlMid *{color:var(--sk-tx)!important}#lvlMid .lvl-t small{color:var(--sk-mu)!important}#lvlMid .lvl-ico,#lvlMid .lvl-ico *{color:#fff!important;stroke:#fff!important}#lvlMid small,#lvlMid span{color:inherit}' +
    '#lvlMid span.lvl-t:not(:first-child){color:var(--sk-tx)!important}#lvlMid span.lvl-t:not(:first-child) small{color:var(--sk-mu)!important}.logo img{width:72%!important;height:72%!important;object-fit:contain!important;padding:0!important;border-radius:0!important}' +
    'body::before,body::after{content:"";position:fixed;left:0;right:0;height:44px;z-index:3;pointer-events:none}body::before{top:0;background:linear-gradient(#13100e,transparent)}body::after{bottom:0;background:linear-gradient(transparent,#13100e)}' +
    '.pv-stage,.pv-steps,.pv-msg{color:var(--sk-tx)!important}' +
    '#afDev{background:rgba(20,14,10,.45)!important}#afDev .s{background:var(--sk-bg)!important;color:var(--sk-tx)!important;border-radius:30px 30px 0 0!important;border:1px solid var(--sk-bd)!important;box-shadow:0 -14px 40px rgba(0,0,0,.25)!important}' +
    '#afDev .ic{background:var(--sk-grad)!important;box-shadow:0 10px 24px rgba(196,87,58,.35)!important;border-radius:22px!important}#afDev h3{color:var(--sk-tx)!important}#afDev p{color:var(--sk-mu)!important}' +
    '#afDev .inf{background:var(--sk-gl2)!important;border:1px solid var(--sk-bd)!important;color:var(--sk-tx)!important;border-radius:20px!important}#afDev .inf span{color:var(--sk-mu)!important}#afDev .inf b.g{color:#4f9a6a!important}#afDev .inf b.r{color:var(--sk-ac2)!important}' +
    '#afDev input{background:var(--sk-field)!important;border:1px solid var(--sk-bd)!important;color:var(--sk-tx)!important;border-radius:18px!important}' +
    '#afDev .ok{background:var(--sk-grad)!important;box-shadow:0 10px 22px rgba(196,87,58,.3)!important;border-radius:22px!important}#afDev .ok:active{transform:scale(.97)!important}#afDev .no{color:var(--sk-mu)!important}#afDev .pg{background:var(--sk-gl2)!important}' +
    '#afUpdO{background:rgba(20,14,10,.45)!important}#afUpdC{background:var(--sk-bg)!important;color:var(--sk-tx)!important;border-radius:30px 30px 0 0!important;border:1px solid var(--sk-bd)!important}' +
    '#afUpdC h3 button{background:var(--sk-gl2)!important;color:var(--sk-tx)!important}#afUpdC .r{background:var(--sk-gl2)!important;border:1px solid var(--sk-bd)!important;border-radius:18px!important}' +
    '#afUpdC .st{background:var(--sk-gl2)!important;color:var(--sk-ac2)!important;border-radius:18px!important}#afUpdC .st.ok{color:#4f9a6a!important}#afUpdC .st.err{color:#c0392b!important}' +
    '#afUpdC .pb div{background:var(--sk-grad)!important}#afUpdC .go{background:var(--sk-grad)!important;border-radius:22px!important;box-shadow:0 10px 22px rgba(196,87,58,.3)!important}' +
    '#afUpdC h4,#afUpdC li small,#afUpdC .ft{color:var(--sk-mu)!important}#afUpdC li{border-color:var(--sk-bd)!important}#afUpdBtn{display:none!important}' +
    '.sheet,.dlg,.modal{border-radius:30px!important}' ;

  /* رفع الأولوية: يتفوق على طبقات الأنماط المتأخرة (AFX_HEAD وغيرها) */
  function up(css, pre) {
    return css.replace(/([^{}]+)\{([^{}]*)\}/g, function (m, sel, body) {
      var out = sel.split(',').map(function (x) {
        x = x.trim();
        if (x === 'html' || x === 'body' || x === ':root') return x === 'body' ? 'html:root:root:root body' : 'html:root:root:root';
        if (/^html\b/.test(x)) return x;
        return pre + ' ' + x;
      }).join(',');
      return out + '{' + body + '}';
    });
  }
  U = up(U, 'html:root body:not(#zz):not(#zy):not(#zx)'); L = up(L, 'html:root body:not(#zz):not(#zy):not(#zx)');
  /* ===== حقن ===== */
  function main() {
    try {
      if (document.getElementById('af-skin-main')) return;
      var s = document.createElement('style'); s.id = 'af-skin-main'; s.textContent = T(L); (document.head || document.documentElement).appendChild(s);
      (function fixW() { var t = document.querySelector('.wl-t'), u = document.querySelector('.wl-s'), g = document.getElementById('wlGo'); if (t) { t.textContent = 'ترحب بكم'; u.textContent = 'الفارابي الأهلية الإلكترونية'; g.textContent = 'اضغط للدخول'; } else setTimeout(fixW, 100); })();
      var m = document.querySelector('meta[name=theme-color]'); if (m) m.setAttribute('content', LIGHT ? '#f5efe4' : '#13100e');
    } catch (e) {}
  }
  main();
  try {
    window.USER_CSS = (window.USER_CSS || '') + '<style id="af-skin">' + T(U) + '</style>';
  } catch (e) {}
  /* زر المحادثات المركزي بالشريط السفلي: يُنفَّذ داخل iframe المستخدم */
  function inFrame() {
    function rgba(c) { var m = /rgba?\(([^)]+)\)/.exec(c || ''); if (!m) return null; var p = m[1].split(/[ ,\/]+/).map(parseFloat); return { r: p[0], g: p[1], b: p[2], a: p.length > 3 && !isNaN(p[3]) ? p[3] : 1 }; }
    function lum(x) { return (0.299 * x.r + 0.587 * x.g + 0.114 * x.b) / 255; }
    var busy = 0, tm = 0;
    function fix() {
      if (busy || window.__skL) return; busy = 1;
      try {
        var all = document.body.querySelectorAll('*');
        for (var i = 0; i < all.length; i++) {
          var e = all[i], tg = e.tagName;
          if (tg === 'svg' || tg === 'path' || tg === 'IMG' || tg === 'SCRIPT' || tg === 'STYLE' || e.closest('#ch,#gi,.nav,.hbn')) continue;
          var cs = getComputedStyle(e); if (cs.display === 'none') continue;
          var bg = rgba(cs.backgroundColor);
          if (bg && bg.a >= 0.45 && lum(bg) > 0.72 && cs.backgroundImage === 'none') { e.style.setProperty('background-color', 'rgba(255,255,255,.085)', 'important'); e.style.setProperty('border-color', 'rgba(255,255,255,.12)', 'important'); }
          else if (cs.backgroundImage.indexOf('gradient') >= 0 && /rgb\(2[0-5]\d, 2[0-5]\d, 2[0-5]\d\)/.test(cs.backgroundImage) && !/(228|224|196|217|106|165)/.test(cs.backgroundImage.slice(0, 60))) { e.style.setProperty('background', 'rgba(255,255,255,.085)', 'important'); }
        }
        for (var j = 0; j < all.length; j++) {
          var t = all[j], tn = t.tagName;
          if (tn === 'svg' || tn === 'path' || tn === 'IMG' || tn === 'SCRIPT' || tn === 'STYLE' || t.closest('#ch,#gi,.nav,.hbn,.sk-chat,.bt,.sp-b,.nb.on,.chip.on,button.on')) continue;
          var c2 = getComputedStyle(t); if (c2.display === 'none') continue;
          var col = rgba(c2.color);
          if (col && lum(col) < 0.5 && c2.webkitTextFillColor !== 'transparent') {
            var has = false; for (var k = 0; k < t.childNodes.length; k++) if (t.childNodes[k].nodeType === 3 && t.childNodes[k].nodeValue.trim()) { has = true; break; }
            if (has || tn === 'INPUT' || tn === 'TEXTAREA') t.style.setProperty('color', lum(col) < 0.3 ? '#f4ede5' : '#d6c8bd', 'important');
          }
        }
      } catch (e) {}
      busy = 0;
    }
    function sched() { clearTimeout(tm); tm = setTimeout(fix, 180); }
    var n = 0, iv = setInterval(function () {
      n++;
      try {
        var nav = document.getElementById('nav');
        if (nav && !nav.querySelector('.sk-chat')) {
          var b = document.createElement('button'); b.className = 'nb sk-chat'; b.setAttribute('aria-label', 'المحادثات');
          b.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5h16v11H9l-5 4z"/></svg><span>المحادثات</span>';
          b.addEventListener('click', function (e) { e.preventDefault(); e.stopPropagation(); var q = document.querySelector('.af-hq-btn[data-hq=chat]'); if (q) q.click(); });
          var kids = nav.querySelectorAll('.nb'); nav.insertBefore(b, kids[2] || null);
        }
        if (n === 1 || !window.__skObs) {
          window.__skObs = new MutationObserver(sched); window.__skObs.observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['class', 'style'] });
        }
      } catch (e) {}
      if (n > 200) clearInterval(iv);
    }, 400);
  }
  try { window.USER_CSS += '<script>window.__skL=' + (LIGHT ? 1 : 0) + ';(' + inFrame.toString() + ')()<\/script>'; } catch (e) {}
})();
