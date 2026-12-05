// خادم وسيط صغير: يستقبل الصورة/النص من التطبيق ويستدعي نموذج الذكاء بمفتاح محفوظ هنا فقط (لا يوضع المفتاح داخل التطبيق)
const http = require('http');
const KEY = process.env.ANTHROPIC_API_KEY, MODEL = process.env.MODEL || 'claude-opus-4-5';
const GR = { 1: 'الأول المتوسط', 2: 'الثاني المتوسط', 3: 'الثالث المتوسط', 4: 'الرابع العلمي', 5: 'الخامس العلمي' };
const SYS = {
  math: g => `أنت مدرّس رياضيات عراقي خبير بمنهج وزارة التربية العراقية للصف ${GR[String(g).slice(0, 1)] || ''}. حلّ السؤال المصوّر بدقة تامة خطوة بخطوة وبالعربية، بنفس طريقة المنهج العراقي، وتأكد من صحة الجواب بالمراجعة قبل كتابته، واكتب الجواب النهائي بوضوح بالنهاية. إذا كان السؤال غير واضح في الصورة قل ذلك ولا تخمّن.`,
  translit: () => 'اكتب نطق النص الإنجليزي التالي بحروف عربية فقط (مثال: How are you → هاو آر يو) بحيث يقرأه الطالب العراقي لفظاً صحيحاً. اكتب النطق فقط بدون شرح.'
};
http.createServer(async (req, res) => {
  const cors = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'Content-Type', 'Content-Type': 'application/json' };
  if (req.method === 'OPTIONS') { res.writeHead(204, cors); return res.end(); }
  if (req.method !== 'POST') { res.writeHead(200, cors); return res.end('{"ok":true}'); }
  let body = ''; for await (const c of req) { body += c; if (body.length > 8e6) break; }
  try {
    const j = JSON.parse(body); if (!SYS[j.mode]) throw 0;
    const content = [];
    if (j.image) content.push({ type: 'image', source: { type: 'base64', media_type: 'image/jpeg', data: j.image } });
    content.push({ type: 'text', text: j.text || 'حلّ السؤال الظاهر بالصورة.' });
    const r = await fetch('https://api.anthropic.com/v1/messages', { method: 'POST', headers: { 'x-api-key': KEY, 'anthropic-version': '2023-06-01', 'content-type': 'application/json' },
      body: JSON.stringify({ model: MODEL, max_tokens: 3000, system: SYS[j.mode](j.grade), messages: [{ role: 'user', content }] }) });
    const o = await r.json(); const t = (o.content || []).map(x => x.text || '').join('').trim();
    if (!t) throw 0; res.writeHead(200, cors); res.end(JSON.stringify({ text: t }));
  } catch (e) { res.writeHead(500, cors); res.end('{"error":1}'); }
}).listen(process.env.PORT || 8080);
