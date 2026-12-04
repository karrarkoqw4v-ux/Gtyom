#!/bin/sh
# يبني موقع التثبيت «تعليم الفارابي» (للآيفون وأي متصفح) بألوان التطبيق الجديد + أزرار زجاج مائي على الآيفون.
# نسخة منفصلة: لا يغيّر alfarabi/web ولا dist/latest.json ولا أي نشر رسمي.
cd "$(dirname "$0")" || exit 1
OUT="${1:-site-taleem}"
T=$(mktemp -d)
cp -r www web-src make-web.sh "$T"/ && mkdir -p "$T/dist" && cp dist/*.apk "$T/dist/" 2>/dev/null
(cd "$T" && sh make-web.sh >/dev/null) || exit 1
rm -rf "$OUT" && cp -r "$T/web" "$OUT" && rm -rf "$T"
cp web-src/af-glass.js "$OUT"/
python3 - "$OUT" <<'P'
import json,re,sys
o=sys.argv[1]
NAME='تعليم الفارابي'
# شاشة التثبيت: الأزرق ← القرميدي الدافئ مثل التطبيق
p=o+'/af-landing.js'; s=open(p,encoding='utf8').read()
for a,b in [('#0aa6f5','#e07f58'),('#2a7de1','#c4573a'),('#2f6fe0','#c4573a'),('#2563eb','#c4573a'),('#38bdf8','#f0a07c'),('#1288c4','#c4573a'),('#4f46e5','#c4573a'),
    ('rgba(10,166,245','rgba(224,127,88'),('rgba(20,110,230','rgba(196,87,58'),('rgba(127,211,255','rgba(240,196,168'),('rgba(30,100,170','rgba(150,80,45'),('rgba(20,33,61','rgba(60,35,20'),
    ('#243556','#4a3a30'),('#0f1a33','#211a16'),('#1f2a44','#4a3a30'),('#c3d4ea','#ecd3c2'),('#eaf6ff','#fbeee3'),('#e1e8f4','#ecdccd'),('#f6f9fd','#fffaf3'),('#cfe6fb','#f3dccb'),
    ('#b8c6df','#e0c8b5'),('#eef2f9','#f6ece2'),('#5a6b8c','#7a6a5e'),('#51647e','#7a6a5e'),('#6b7a98','#8a7a6c'),('#14213d','#2b2420')]: s=s.replace(a,b)
R='html:root body #afl#afl#afl#afl '
FIX=[R+'.ds{position:relative;z-index:2;background:rgba(255,250,243,.92);color:#2b2420!important;border-radius:18px;padding:10px 14px;margin:10px 12px 0;box-shadow:0 6px 18px rgba(120,60,30,.12);font-weight:700}',
 R+'small,'+R+'p:not(.ds),'+R+'li,'+R+'.cap2,'+R+'h4,'+R+'.fc small,'+R+'.sh2 small{color:#4a3c33!important;opacity:1!important}',
 R+'b,'+R+'h3,'+R+'h2,'+R+'.sn{color:#2b2420!important}']
s=s.replace("'#afl{contain:layout paint;","'"+"',\n    '".join(FIX)+"',\n    '#afl{contain:layout paint;",1)
s=s.replace("'#afl{contain:layout paint;","'html:root body #afl#afl#afl#afl .bt.a .t,html:root body #afl#afl#afl#afl .bt.a .t *,html:root body #afl#afl#afl#afl .bt.i .t,html:root body #afl#afl#afl#afl .bt.i .t *{color:#fff!important}',\n    '#afl{contain:layout paint;",1)
open(p,'w',encoding='utf8').write(s)
m=json.load(open(o+'/manifest.json',encoding='utf8'))
m.update(name=NAME,short_name=NAME,description='تطبيق ثانوية الفارابي الأهلية للبنين',theme_color='#e07f58',background_color='#f5efe4')
json.dump(m,open(o+'/manifest.json','w',encoding='utf8'),ensure_ascii=False,indent=2)
p=o+'/index.html'; s=open(p,encoding='utf8').read()
s=s.replace('<meta name="theme-color" content="#0aa6f5">','<meta name="theme-color" content="#f5efe4">',1)
s=re.sub(r'<meta name="apple-mobile-web-app-title" content="[^"]*">','<meta name="apple-mobile-web-app-title" content="'+NAME+'">',s)
s=s.replace('<title>ثانوية الفارابي</title>','<title>'+NAME+'</title>',1)
assert 'af-ios.js"></script>' in s
s=s.replace('af-ios.js"></script>','af-ios.js"></script>\n  <script src="af-glass.js"></script>',1)
open(p,'w',encoding='utf8').write(s)
P
echo "$OUT"
