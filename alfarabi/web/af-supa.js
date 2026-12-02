/* af-supa.js — دعم قاعدة بيانات Supabase بدل Firebase بدون تغيير باقي التطبيق.
   الفكرة: طبقة وسيطة تعترض طلبات Firebase (fetch و EventSource) وتحوّلها إلى دوال Supabase (rt_*)، فيشتغل كل التطبيق نفسه.
   الوضع الافتراضي: Firebase (لا يتغيّر شيء) إلى أن تفعّل من «الصيانة والتحديثات ← الانتقال إلى Supabase».
   مفتاح الاتصال العام (publishable) فقط يُستعمل هنا. المفتاح السري (secret) لا يوضع بالتطبيق أبداً. */
(function () {
  'use strict';
  var KEY = 'af_sb', RKEY = 'af_sb_r';
  var FB = /^https:\/\/[^\/]*(firebaseio\.com|firebasedatabase\.app)(\/[^?#]*)?(\?[^#]*)?/;

  /* ========= الطبقة الوسيطة: تُركَّب داخل كل نافذة (الرئيسية + الإطارات) ========= */
  function SHIM(win) {
    try {
      if (win.__afSupa) return; var LS = win.localStorage, cfg = null;
      function rd(k) { try { return JSON.parse(LS.getItem(k) || 'null'); } catch (e) { return null; } }
      cfg = rd('af_sb') || rd('af_sb_r');
      win.__afSupa = { cfg: cfg, on: !!(cfg && cfg.on && cfg.url && cfg.key) };
      if (!win.__afSupa.on) return;
      var URL0 = String(cfg.url).replace(/\/+$/, ''), KEY0 = cfg.key, DUAL = !!cfg.dual;
      var of = win.fetch.bind(win), OES = win.EventSource; win.__afOrigFetch = of;
      function rpc(fn, args, keep) {
        return of(URL0 + '/rest/v1/rpc/' + fn, { method: 'POST', cache: 'no-store', keepalive: !!keep, headers: { 'Content-Type': 'application/json', apikey: KEY0, Authorization: 'Bearer ' + KEY0 }, body: JSON.stringify(args) })
          .then(function (r) { return r.text().then(function (t) { var j = null; try { j = t ? JSON.parse(t) : null; } catch (e) { } if (!r.ok) { var m = (j && (j.message || j.hint)) || ('HTTP ' + r.status); var er = new Error(m); er.status = r.status; throw er; } return j; }); });
      }
      win.__afSupa.rpc = rpc;
      function parse(u) {
        var m = FB.exec(u); if (!m) return null; var p = (m[2] || '/').replace(/\.json$/, '').replace(/^\/+|\/+$/g, ''); var q = {};
        (m[3] || '').replace(/^\?/, '').split('&').forEach(function (kv) { if (!kv) return; var i = kv.indexOf('='); var k = decodeURIComponent(i < 0 ? kv : kv.slice(0, i)), v = i < 0 ? '' : decodeURIComponent(kv.slice(i + 1).replace(/\+/g, ' ')); q[k] = v; });
        try { p = p.split('/').map(function (s) { return decodeURIComponent(s); }).join('/'); } catch (e) { }
        return { p: p, q: q };
      }
      function jp(s) { try { return JSON.parse(s); } catch (e) { return s; } }
      function opts(q) {
        var o = {};
        if (q.shallow === 'true') o.shallow = true;
        if (q.orderBy) o.ob = jp(q.orderBy);
        if (q.limitToLast) o.last = +q.limitToLast; if (q.limitToFirst) o.first = +q.limitToFirst;
        if (q.startAt != null) o.start = jp(q.startAt); if (q.endAt != null) o.end = jp(q.endAt); if (q.equalTo != null) o.eq = jp(q.equalTo);
        if (o.ob && o.ob !== '$key') { if (o.start !== undefined) o.cstart = o.start; if (o.end !== undefined) o.cend = o.end; delete o.start; delete o.end; }
        return o;
      }
      function tree(p, res, o) {
        if (!res) return null;
        if ('doc' in res) return res.doc === undefined ? null : res.doc;
        if (res.keys) { if (!res.keys.length) return null; var s = {}; res.keys.forEach(function (k) { s[k] = true; }); return s; }
        var rows = res.rows || [], out = null, pre = p ? p + '/' : '';
        if (o && o.cstart !== undefined) rows = rows.filter(function (r) { var x = r[1] && r[1][o.ob]; return x !== undefined && x >= o.cstart; });
        if (o && o.cend !== undefined) rows = rows.filter(function (r) { var x = r[1] && r[1][o.ob]; return x !== undefined && x <= o.cend; });
        for (var i = 0; i < rows.length; i++) {
          var k = rows[i][0], v = rows[i][1];
          if (k === p) return v;
          var rel = k.slice(pre.length).split('/'); out = out || {}; var c = out;
          for (var j = 0; j < rel.length - 1; j++) { if (c[rel[j]] == null || typeof c[rel[j]] !== 'object') c[rel[j]] = {}; c = c[rel[j]]; }
          c[rel[rel.length - 1]] = v;
        }
        return out;
      }
      function resp(x, st) { return new win.Response(JSON.stringify(x === undefined ? null : x), { status: st || 200, headers: { 'Content-Type': 'application/json' } }); }
      function pid() { var A = '-0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ_abcdefghijklmnopqrstuvwxyz', t = Date.now(), s = '', i; for (i = 7; i >= 0; i--) { s = A.charAt(t % 64) + s; t = Math.floor(t / 64); } for (i = 0; i < 12; i++) s += A.charAt(Math.floor(Math.random() * 64)); return s; }
      var pollers = [];
      function kick() { pollers.forEach(function (f) { try { f(); } catch (e) { } }); }
      function handle(u, init) {
        var P = parse(u), m = String((init && init.method) || 'GET').toUpperCase(), body = init && init.body;
        var data = null; if (body != null && typeof body === 'string') { try { data = JSON.parse(body); } catch (e) { data = null; } }
        var done;
        if (m === 'GET') { var o = opts(P.q); done = rpc('rt_get', { p: P.p, o: o }).then(function (r) { return resp(tree(P.p, r, o)); }); }
        else if (m === 'PUT') done = rpc('rt_put', { p: P.p, val: data }, init && init.keepalive).then(function () { return resp(data); });
        else if (m === 'PATCH') done = rpc('rt_patch', { p: P.p, val: data }, init && init.keepalive).then(function () { return resp(data); });
        else if (m === 'DELETE') done = rpc('rt_put', { p: P.p, val: null }, init && init.keepalive).then(function () { return resp(null); });
        else if (m === 'POST') { var id = pid(); done = rpc('rt_put', { p: (P.p ? P.p + '/' : '') + id, val: data }).then(function () { return resp({ name: id }); }); }
        else done = Promise.resolve(resp(null));
        if (m !== 'GET') { done = done.then(function (r) { setTimeout(kick, 150); return r; }); if (DUAL) { try { of(u, init).catch(function () { }); } catch (e) { } } }
        return done.catch(function (e) { return resp({ error: String(e && e.message || e) }, e && e.status || 503); });
      }
      win.fetch = function (input, init) {
        try { var u = typeof input === 'string' ? input : (input && input.url); if (u && FB.test(u)) return handle(u, init || (input && typeof input === 'object' ? { method: input.method } : null)); } catch (e) { }
        return of(input, init);
      };
      /* بديل EventSource: استعلام دوري عن التغييرات */
      function ES(url) {
        var self = this, P = parse(url), L = { put: [], patch: [], 'keep-alive': [], open: [], error: [] }, closed = false, since = 0, started = false, busy = false, lastKA = 0, timer = null;
        self.readyState = 0; self.url = url;
        self.addEventListener = function (t, f) { (L[t] = L[t] || []).push(f); };
        self.removeEventListener = function (t, f) { L[t] = (L[t] || []).filter(function (x) { return x !== f; }); };
        self.close = function () { closed = true; self.readyState = 2; clearTimeout(timer); pollers = pollers.filter(function (x) { return x !== poll; }); };
        function emit(t, d) { var ev = { type: t, data: d }; (L[t] || []).forEach(function (f) { try { f(ev); } catch (e) { try { console.error(e); } catch (x) { } } }); var h = self['on' + t]; if (typeof h === 'function') { try { h(ev); } catch (e) { } } }
        function sched() { if (closed) return; clearTimeout(timer); timer = setTimeout(poll, win.document && win.document.hidden ? 9000 : 2500); }
        function poll() {
          if (closed || busy) return; busy = true; clearTimeout(timer);
          var ch = started ? rpc('rt_changes', { since: since, pfx: P.p, lim: 500 }) : Promise.resolve(null);
          (started ? ch : rpc('rt_changes', { since: 9223372036854775000, pfx: P.p, lim: 1 }).then(function (c) { since = +c.cur || 0; return rpc('rt_get', { p: P.p, o: {} }); }).then(function (r) { started = true; self.readyState = 1; emit('open', ''); emit('put', JSON.stringify({ path: '/', data: tree(P.p, r, {}) })); return null; }))
            .then(function (c) {
              if (c) {
                var pre = P.p ? P.p + '/' : '';
                (c.rows || []).forEach(function (r) { var k = r[1], rel; if (k === P.p) rel = '/'; else if (k.indexOf(pre) === 0) rel = '/' + k.slice(pre.length); else return; emit('put', JSON.stringify({ path: rel, data: r[3] ? null : r[2] })); });
                if (c.rows && c.rows.length) since = Math.max(since, +c.max || since); else since = Math.max(since, Math.min(+c.cur || since, since));
                if ((c.rows || []).length >= 500) { busy = false; return poll(); }
              }
              var now = Date.now(); if (now - lastKA > 12000) { lastKA = now; emit('keep-alive', 'null'); }
              busy = false; sched();
            }).catch(function (e) { busy = false; self.readyState = 0; emit('error', ''); clearTimeout(timer); timer = setTimeout(poll, 5000); });
        }
        pollers.push(poll); setTimeout(poll, 0);
      }
      win.EventSource = function (url, o) { if (FB.test(url)) return new ES(url); return new OES(url, o); };
      win.EventSource.prototype = OES.prototype; win.EventSource.CONNECTING = 0; win.EventSource.OPEN = 1; win.EventSource.CLOSED = 2;
    } catch (e) { try { console.warn('af-supa shim', e); } catch (x) { } }
  }
  window.__afSupaShim = SHIM;
  SHIM(window);

  /* الإطارات (المدرس/الطالب/الإدارة) تبنى من ADMIN_SRC: نضع الطبقة في رأسها */
  try {
    var n = 0, iv = setInterval(function () {
      n++; var s = window.ADMIN_SRC;
      if (typeof s === 'string') {
        clearInterval(iv);
        if (s.indexOf('/*af-supa-shim*/') < 0) {
          var tag = '<script>/*af-supa-shim*/(' + SHIM.toString() + ')(window)<\/script>', i = s.indexOf('<head>');
          if (i > -1) window.ADMIN_SRC = s.slice(0, i + 6) + tag + s.slice(i + 6);
        }
      } else if (n > 200) clearInterval(iv);
    }, 50);
  } catch (e) { }

  /* ========= التفعيل العام: يقرأ config/sb من Firebase ويحفظه محلياً (يسري عند التشغيل التالي) ========= */
  try {
    var PROJ = 'ssjjs-591e7-default-rtdb', C = ['https://' + PROJ + '.firebaseio.com', 'https://' + PROJ + '.europe-west1.firebasedatabase.app', 'https://' + PROJ + '.asia-southeast1.firebasedatabase.app'];
    setTimeout(function () {
      var raw = window.__afSupa && window.__afSupa.on ? null : null; void raw;
      var of = window.fetch; var done = 0;
      C.forEach(function (b) { of(b + '/config/sb.json', { cache: 'no-store' }).then(function (r) { return r.ok ? r.json() : null; }).then(function (j) { if (done || j === undefined) return; if (j && typeof j === 'object') { done = 1; try { if (j.on && j.url && j.key) localStorage.setItem(RKEY, JSON.stringify({ on: 1, url: j.url, key: j.key, dual: j.dual ? 1 : 0 })); else localStorage.removeItem(RKEY); } catch (e) { } } else if (j === null) { done = 1; try { if (!(window.__afSupa && window.__afSupa.on)) localStorage.removeItem(RKEY); } catch (e) { } } }).catch(function () { }); });
    }, 4000);
  } catch (e) { }

  /* ========= لوحة الإدارة: الانتقال إلى Supabase ========= */
  var DEPTH = { accounts: 2, records: 2, chat: 3, typing: 3, seen: 3, acc_dev: 3, devices: 3, fcm: 2, school: 2, ministry: 2, ministry_img: 3, handouts: 2, handout_files: 3, plans: 2, plansSeen: 2, votes: 3, stats: 3, updates: 2, ota: 2, ota_files: 3, ota_web: 2, site: 2, site_apk: 2, config: 2, usage: 2, usagesrc: 2, rat: 2, chk: 2, lastdev: 2, 'bots/def': 3, 'bots/usr': 3, 'bots/perm': 3, 'bots/in': 4, 'bots/out': 5 };
  var ROOTS = ['accounts', 'records', 'chat', 'typing', 'seen', 'acc_dev', 'devices', 'fcm', 'school', 'ministry', 'ministry_img', 'handouts', 'handout_files', 'plans', 'plansSeen', 'votes', 'stats', 'updates', 'ota', 'ota_files', 'ota_web', 'site', 'site_apk', 'config', 'usage', 'usagesrc', 'rat', 'chk', 'lastdev', 'bots'];
  function depthOf(p) { var best = 2, bl = -1; Object.keys(DEPTH).forEach(function (k) { if ((p === k || p.indexOf(k + '/') === 0) && k.length > bl) { bl = k.length; best = DEPTH[k]; } }); return best; }
  function strip(v) { if (Array.isArray(v)) return v.map(strip); if (v && typeof v === 'object') { var o = {}; Object.keys(v).forEach(function (k) { if (v[k] !== null && v[k] !== undefined) o[k] = strip(v[k]); }); return o; } return v; }
  function flatten(p, v, out) {
    if (v === null || v === undefined) return out;
    var d = depthOf(p), l = p.split('/').length;
    if (l >= d || typeof v !== 'object') { out.push({ k: p, v: strip(v) }); return out; }
    if (Array.isArray(v)) { v.forEach(function (x, i) { flatten(p + '/' + i, x, out); }); return out; }
    Object.keys(v).forEach(function (k) { flatten(p + '/' + k, v[k], out); }); return out;
  }
  function eq(a, b) { return JSON.stringify(canon(a)) === JSON.stringify(canon(b)); }
  function canon(v) { v = strip(v); if (Array.isArray(v)) { var o = {}; v.forEach(function (x, i) { if (x !== null && x !== undefined) o[i] = x; }); return canon(o); } if (v && typeof v === 'object') { var r = {}; Object.keys(v).sort().forEach(function (k) { r[k] = canon(v[k]); }); return r; } return v; }
  function cnt(v) { return v && typeof v === 'object' ? Object.keys(v).length : (v == null ? 0 : 1); }

  function fbBase() {
    var b = null; try { b = localStorage.getItem('alfarabi_fbbase_ssjjs'); } catch (e) { }
    if (b) return Promise.resolve(b);
    return new Promise(function (res, rej) { var left = C.length, won = 0; C.forEach(function (u) { origFetch()(u + '/school.json?shallow=true', { cache: 'no-store' }).then(function (r) { if (!r.ok) throw 1; if (!won) { won = 1; res(u); } }).catch(function () { if (--left <= 0 && !won) rej(new Error('تعذّر الوصول لقاعدة Firebase')); }); }); });
  }
  function origFetch() { return window.__afOrigFetch || window.fetch.bind(window); }

  window.afSupaMigrate = {
    flatten: flatten, depthOf: depthOf, eq: eq,
    cfg: function () { try { return JSON.parse(localStorage.getItem(KEY) || 'null'); } catch (e) { return null; } },
    save: function (c) { try { if (c) localStorage.setItem(KEY, JSON.stringify(c)); else localStorage.removeItem(KEY); } catch (e) { } }
  };

  function mk(doc) {
    var $ = function (s) { return doc.querySelector(s); };
    var esc = function (s) { return String(s == null ? '' : s).replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); };
    var c0 = window.afSupaMigrate.cfg() || {};
    var html = '<div class="afp-c" id="sbc"><h3>الانتقال إلى قاعدة Supabase</h3><p>تنقل كل بيانات المدرسة (الحسابات، الدرجات، الدردشة، التحاضير، الملازم...) من Firebase إلى Supabase، وتتحقق أنها وصلت كاملة. التطبيق يبقى على Firebase إلى أن تفعّل Supabase.</p>' +
      '<p style="font-size:12px;color:#6b7a90">قبل البدء: الصق ملف <b>schema.sql</b> بمحرر SQL في Supabase واضغط Run (مرة واحدة).</p>' +
      '<input id="sbu" dir="ltr" placeholder="https://xxxx.supabase.co" value="' + esc(c0.url || '') + '" style="width:100%;border:1.5px solid #cfdaed;border-radius:12px;padding:10px;font:inherit;margin:6px 0">' +
      '<input id="sbk" dir="ltr" placeholder="المفتاح العام sb_publishable_..." value="' + esc(c0.key || '') + '" style="width:100%;border:1.5px solid #cfdaed;border-radius:12px;padding:10px;font:inherit;margin:6px 0">' +
      '<p style="font-size:12px;color:#b4232f">لا تلصق المفتاح السري (secret) هنا أبداً — فقط المفتاح العام.</p>' +
      '<button class="afbtn" id="sbt" style="width:100%;margin:4px 0">1) اختبار الاتصال</button>' +
      '<button class="afbtn" id="sbm" style="width:100%;margin:4px 0">2) نقل كل البيانات من Firebase والتحقق</button>' +
      '<button class="afbtn" id="sbd" style="width:100%;margin:4px 0">تنزيل نسخة كاملة من البيانات (ملف JSON)</button>' +
      '<div style="margin:8px 0;padding:8px;border:1.5px dashed #cfdaed;border-radius:12px"><b style="font-size:13px">رفع ملف نسخة (JSON) ونقله كاملاً</b><input type="file" id="sbf" accept=".json,application/json" style="width:100%;margin:6px 0"><button class="afbtn" id="sbi" style="width:100%">نقل محتوى الملف إلى Supabase والتحقق</button></div>' +
      '<label style="display:flex;gap:8px;align-items:center;margin:8px 0;font-size:13px"><input type="checkbox" id="sbdual" ' + (c0.dual ? 'checked' : '') + '> كتابة مزدوجة (تكتب بالقاعدتين، أأمن أثناء الانتقال)</label>' +
      '<button class="afbtn" id="sbon" style="width:100%;margin:4px 0">3) تفعيل Supabase على هذا الجهاز فقط (تجربة)</button>' +
      '<button class="afbtn" id="sball" style="width:100%;margin:4px 0">4) تفعيل Supabase لكل الأجهزة</button>' +
      '<button class="afbtn" id="sboff" style="width:100%;margin:4px 0;background:#6b7a90">الرجوع إلى Firebase (هذا الجهاز + الكل)</button>' +
      '<div id="sbs" style="margin-top:8px;font-size:13px;line-height:1.9;white-space:pre-wrap"></div></div>';
    return { html: html, bind: function (root) {
      var q = function (s) { return root.querySelector(s); }, out = q('#sbs');
      function say(t, bad) { out.innerHTML = '<span style="color:' + (bad ? '#d9283d' : '#0b7a3b') + ';font-weight:700">' + esc(t) + '</span>'; }
      function log(t) { out.textContent += '\n' + t; out.scrollTop = out.scrollHeight; }
      function conf() { var u = q('#sbu').value.trim().replace(/\/+$/, ''), k = q('#sbk').value.trim(); if (!/^https:\/\/[a-z0-9-]+\.supabase\.co$/i.test(u)) { say('اكتب رابط المشروع بصيغة https://xxxx.supabase.co', 1); return null; } if (/secret|service_role/i.test(k) || /^sb_secret_/i.test(k)) { say('هذا مفتاح سري! ممنوع. استعمل المفتاح العام sb_publishable_ أو anon.', 1); q('#sbk').value = ''; return null; } if (!k) { say('اكتب المفتاح العام', 1); return null; } return { url: u, key: k, dual: q('#sbdual').checked ? 1 : 0 }; }
      function rpc(c, fn, args) { return origFetch()(c.url + '/rest/v1/rpc/' + fn, { method: 'POST', cache: 'no-store', headers: { 'Content-Type': 'application/json', apikey: c.key, Authorization: 'Bearer ' + c.key }, body: JSON.stringify(args || {}) }).then(function (r) { return r.text().then(function (t) { var j = null; try { j = t ? JSON.parse(t) : null; } catch (e) { } if (!r.ok) throw new Error((j && (j.message || j.hint)) || ('HTTP ' + r.status)); return j; }); }); }
      function ping(c) { return rpc(c, 'rt_ping').catch(function (e) { if (/rt_ping|schema cache|function/i.test(e.message)) throw new Error('الجداول غير منشأة: الصق schema.sql بمحرر SQL وشغّله أولاً'); throw e; }); }
      function fget(path) { return fbBase().then(function (b) { return origFetch()(b + path + '.json', { cache: 'no-store' }).then(function (r) { if (!r.ok) throw new Error('Firebase ' + r.status + ' ' + path); return r.json(); }); }); }
      function allFirebase(prog) {
        var tree = {}, i = 0;
        return fget('/.json?shallow=true').catch(function () { return null; }).then(function (sh) {
          var names = ROOTS.slice(); if (sh && typeof sh === 'object') Object.keys(sh).forEach(function (k) { if (names.indexOf(k) < 0) names.push(k); });
          function next() { if (i >= names.length) return tree; var n = names[i++]; prog && prog(n, i, names.length); return fget('/' + n).then(function (v) { if (v !== null) tree[n] = v; }).catch(function (e) { log('تخطّي ' + n + ': ' + e.message); }).then(next); }
          return next();
        });
      }
      function importTree(c, tree) {
        var docs = []; Object.keys(tree).forEach(function (k) { flatten(k, tree[k], docs); });
        var batches = [], cur = [], sz = 0; docs.forEach(function (d) { var s = JSON.stringify(d).length; if (cur.length && (sz + s > 1500000 || cur.length >= 400)) { batches.push(cur); cur = []; sz = 0; } cur.push(d); sz += s; }); if (cur.length) batches.push(cur);
        log('عدد الوثائق: ' + docs.length + ' بـ ' + batches.length + ' دفعة'); var i = 0, done = 0;
        function next() { if (i >= batches.length) return { docs: docs.length, tree: tree }; var b = batches[i++]; return rpc(c, 'rt_import', { docs: b }).then(function (n) { done += +n || 0; if (i % 5 === 0 || i === batches.length) log('تم ' + done + ' / ' + docs.length); return next(); }); }
        return Promise.resolve().then(next);
      }
      function verify(c, tree, nDocs) {
        log('التحقق: مقارنة كل قسم...'); var names = Object.keys(tree), i = 0, bad = [], ok = 0;
        function next() {
          if (i >= names.length) return rpc(c, 'rt_stats').then(function (st) { var tot = 0; Object.keys(st || {}).forEach(function (k) { tot += +st[k] || 0; }); return { bad: bad, ok: ok, remote: tot, local: nDocs }; });
          var n = names[i++], pre = n;
          return rpc(c, 'rt_get', { p: pre, o: {} }).then(function (r) {
            var got = null; if (r && r.rows) { got = {}; r.rows.forEach(function (x) { var rel = x[0].slice(pre.length + 1).split('/'), o = got; for (var j = 0; j < rel.length - 1; j++) { o[rel[j]] = o[rel[j]] || {}; o = o[rel[j]]; } o[rel[rel.length - 1]] = x[1]; }); } else if (r && 'doc' in r) got = r.doc;
            if (eq(got, tree[n])) ok++; else bad.push(n + ' (مصدر ' + cnt(tree[n]) + ' / وجهة ' + cnt(got) + ')');
          }).then(next);
        }
        return next();
      }
      function finish(res) {
        var v = res.v; if (v.bad.length) say('انتهى النقل لكن فيه فروقات بالأقسام: ' + v.bad.join('، ') + '\nأعد النقل (آمن، يحدّث ولا يكرّر).', 1);
        else say('✓ تم نقل كل البيانات والتحقق منها: ' + v.ok + ' قسم متطابق تماماً — ' + res.docs + ' وثيقة. تقدر تفعّل Supabase الآن.');
      }
      q('#sbt').onclick = function () { var c = conf(); if (!c) return; say('جاري الاختبار...'); ping(c).then(function (r) { say('✓ الاتصال شغال. وثائق حالياً: ' + (r.docs || 0)); }).catch(function (e) { say('فشل: ' + e.message, 1); }); };
      q('#sbm').onclick = function () {
        var c = conf(); if (!c) return; var b = this; b.disabled = true; say('جاري النقل من Firebase...');
        ping(c).then(function () { return allFirebase(function (n, i, t) { log('قراءة ' + n + ' (' + i + '/' + t + ')'); }); })
          .then(function (tree) { return importTree(c, tree); })
          .then(function (r) { return verify(c, r.tree, r.docs).then(function (v) { return { v: v, docs: r.docs }; }); })
          .then(function (res) { b.disabled = false; finish(res); window.afSupaMigrate.save(Object.assign({}, window.afSupaMigrate.cfg() || {}, { url: c.url, key: c.key, dual: c.dual, on: (window.afSupaMigrate.cfg() || {}).on ? 1 : 0 })); })
          .catch(function (e) { b.disabled = false; say('تعذّر النقل: ' + e.message, 1); });
      };
      q('#sbd').onclick = function () { var b = this; b.disabled = true; say('جاري تجميع البيانات...'); allFirebase(function (n, i, t) { log('قراءة ' + n + ' (' + i + '/' + t + ')'); }).then(function (tree) { var blob = new Blob([JSON.stringify({ app: 'alfarabi', ts: Date.now(), data: tree })], { type: 'application/json' }), a = doc.createElement('a'); a.href = URL.createObjectURL(blob); a.download = 'alfarabi-full-backup-' + new Date().toISOString().slice(0, 10) + '.json'; doc.body.appendChild(a); a.click(); setTimeout(function () { a.remove(); }, 500); b.disabled = false; say('✓ تم تنزيل الملف (' + Object.keys(tree).length + ' قسم)'); }).catch(function (e) { b.disabled = false; say('تعذّر: ' + e.message, 1); }); };
      q('#sbi').onclick = function () {
        var c = conf(); if (!c) return; var f = q('#sbf').files[0]; if (!f) return say('اختر ملف النسخة', 1); var b = this; b.disabled = true; say('جاري قراءة الملف...');
        f.text().then(function (t) { var j = JSON.parse(t); var tree = j && j.app === 'alfarabi' && j.data ? j.data : j; if (!tree || typeof tree !== 'object' || Array.isArray(tree)) throw new Error('صيغة الملف غير صحيحة'); return ping(c).then(function () { return importTree(c, tree); }); })
          .then(function (r) { return verify(c, r.tree, r.docs).then(function (v) { return { v: v, docs: r.docs }; }); })
          .then(function (res) { b.disabled = false; finish(res); }).catch(function (e) { b.disabled = false; say('تعذّر: ' + e.message, 1); });
      };
      q('#sbon').onclick = function () { var c = conf(); if (!c) return; ping(c).then(function () { window.afSupaMigrate.save({ on: 1, url: c.url, key: c.key, dual: c.dual }); say('✓ فُعّل على هذا الجهاز. سيُعاد التحميل...'); setTimeout(function () { try { (doc.defaultView.top || window).location.reload(); } catch (e) { location.reload(); } }, 900); }).catch(function (e) { say('لا يمكن التفعيل: ' + e.message, 1); }); };
      q('#sball').onclick = function () {
        var c = conf(); if (!c) return; var w = doc.defaultView || window; if (!w.confirm('تفعيل Supabase لكل الأجهزة؟ تأكد أن النقل تم والتحقق ✓. الأجهزة تتحول عند تشغيلها التالي.')) return;
        ping(c).then(function () { return fbBase(); }).then(function (b) { var body = JSON.stringify({ on: 1, url: c.url, key: c.key, dual: c.dual, ts: Date.now() }); return origFetch()(b + '/config/sb.json', { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: body }).then(function () { return rpc(c, 'rt_put', { p: 'config/sb', val: { on: 1, url: c.url, key: c.key, dual: c.dual, ts: Date.now() } }); }); })
          .then(function () { window.afSupaMigrate.save({ on: 1, url: c.url, key: c.key, dual: c.dual }); say('✓ تم التفعيل لكل الأجهزة. تتحول عند تشغيل التطبيق التالي.'); }).catch(function (e) { say('تعذّر: ' + e.message, 1); });
      };
      q('#sboff').onclick = function () { fbBase().then(function (b) { return origFetch()(b + '/config/sb.json', { method: 'DELETE' }); }).catch(function () { }).then(function () { try { localStorage.removeItem(KEY); localStorage.removeItem(RKEY); } catch (e) { } say('✓ رجع Firebase. سيُعاد التحميل...'); setTimeout(function () { try { (doc.defaultView.top || window).location.reload(); } catch (e) { location.reload(); } }, 900); }); };
    } };
  }
  /* نحتفظ بـ fetch الأصلي ليتجاوز الطبقة بأدوات النقل */
  (function () { var t = 0, iv = setInterval(function () { t++; if (window.__afSupa && window.__afSupa.on) { } clearInterval(iv); }, 10); })();

  var t2 = 0, iv2 = setInterval(function () {
    t2++; if (typeof window.afMaint !== 'function') { if (t2 > 400) clearInterval(iv2); return; }
    clearInterval(iv2); var orig = window.afMaint;
    window.afMaint = function (doc) {
      var r = orig.apply(this, arguments);
      setTimeout(function () {
        try {
          var anchor = doc.querySelector('#mst'); if (!anchor || doc.querySelector('#sbc')) return;
          var m = mk(doc), d = doc.createElement('div'); d.innerHTML = m.html; var card = d.firstChild; anchor.parentNode.insertBefore(card, anchor); m.bind(card.parentNode);
        } catch (e) { try { console.warn('af-supa panel', e); } catch (x) { } }
      }, 60);
      return r;
    };
  }, 50);
})();
