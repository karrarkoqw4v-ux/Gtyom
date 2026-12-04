/* تعليم الفارابي: يشتغل بدون إنترنت (ملفات التطبيق فقط؛ بيانات القاعدة ما تنحفظ هنا) */
var C = 'afw-v2', F = ['./', 'index.html', 'app.css?v=2', 'app.js?v=2', 'admin.js?v=2', 'chat.js?v=2', 'more.js?v=2', 'call.js?v=2', 'settings.js?v=2', 'install.js?v=2', 'extra.js?v=2', 'logo.jpg', 'fonts/cairo_400.ttf', 'fonts/cairo_600.ttf', 'fonts/cairo_700.ttf', 'fonts/cairo_800.ttf', 'apple-touch-icon.png'];
self.addEventListener('install', function (e) { self.skipWaiting(); e.waitUntil(caches.open(C).then(function (c) { return c.addAll(F); })); });
self.addEventListener('activate', function (e) { e.waitUntil(caches.keys().then(function (k) { return Promise.all(k.filter(function (x) { return x !== C; }).map(function (x) { return caches.delete(x); })); }).then(function () { return self.clients.claim(); })); });
self.addEventListener('fetch', function (e) {
  var u = new URL(e.request.url); if (e.request.method !== 'GET' || u.origin !== location.origin) return;
  e.respondWith(fetch(e.request).then(function (r) { if (r.ok) { var c = r.clone(); caches.open(C).then(function (x) { x.put(e.request, c); }); } return r; }).catch(function () { return caches.match(e.request, { ignoreSearch: false }).then(function (m) { return m || caches.match('index.html'); }); }));
});
self.addEventListener('notificationclick', function (e) {
  e.notification.close(); var go = (e.notification.data || {}).go || '';
  e.waitUntil(self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(function (l) { if (l.length) { l[0].postMessage({ go: go }); return l[0].focus(); } return self.clients.openWindow('./'); }));
});
