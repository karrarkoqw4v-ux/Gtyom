/* الأسئلة الوزارية + الملازم (رفع/تعديل/حذف/تقييم) + محادثة الأصدقاء + محادثاتك */

/* ---------- الأسئلة الوزارية ---------- */
const MN={items:null,key:'',pages:[],n:-1};
function ministryP(){if(MN.items===null){MN.items=[];G('ministry','',30000).then(o=>{MN.items=Object.entries(o||{}).filter(([k,v])=>v&&typeof v=='object').map(([k,v])=>({key:k,...v})).sort((a,b)=>(b.ts||0)-(a.ts||0));MN.loaded=1;if(route[1]=='ministry')render()})}
 const a=A;const l=MN.items.filter(m=>a.role=='admin'||a.role=='teacher'||!list(m.gr).length||list(m.gr).some(g=>gradeEq(a.grade,g)||String(g)==String(a.grade)));
 return head('الأسئلة الوزارية',a.grade?gradeName(a.grade):'',!isTab())+(!MN.loaded?empty('جاري التحميل...'):!l.length?empty('لا توجد أسئلة وزارية منشورة لصفك بعد'):l.map((m,i)=>`<div class="card tap" onclick="minOpen('${esc(m.key)}')"><div class="row">${bdg('book',i)}<div class="grow"><div class="b">${esc(m.t||'أسئلة وزارية')}</div><div class="m">${esc([m.s,m.by,list(m.pg).length+' صفحة'].filter(Boolean).join(' · '))}</div></div>${ic('chev','chev')}</div></div>`).join(''))}
function minOpen(k){MN.key=k;MN.pages=[];MN.n=-1;go('page','min',k);minLoad(k)}
async function minLoad(k){const m=(MN.items||[]).find(x=>x.key==k);MN.n=m?list(m.pg).length:0;if(route[1]=='min')render();for(let i=0;i<MN.n;i++){let d=null;for(let t=0;t<3&&!d;t++){const o=await G('ministry_img/'+k+'/'+i,'',60000);d=o&&o.d}if(MN.key!=k)return;MN.pages.push(d||'');if(route[1]=='min')render()}}
function minP(){const m=(MN.items||[]).find(x=>x.key==MN.key)||{};return head(m.t||'أسئلة وزارية',MN.n>0?MN.n+' صفحة':'',true)+(MN.n==0?empty('لا توجد صفحات'):'')+MN.pages.map((d,i)=>d?`<div class="card" style="padding:0;overflow:hidden"><img src="${esc(d)}" style="width:100%;display:block;background:#fff" onclick="viewImg(this.src)"></div>`:`<div class="card m">تعذّر تحميل الصفحة ${i+1}</div>`).join('')+(MN.n>0&&MN.pages.length<MN.n?empty('جاري تحميل الصفحات '+(MN.pages.length+1)+' من '+MN.n+'...'):'')}

/* ---------- الملازم ---------- */
const HDC=['ملزمة منهجية','ملزمة اختبارات','ملزمة مراجعة','أسئلة وزارية','أخرى'];
const HDS={cat:'',msg:''};
const hdCan=h=>A.role=='admin'||(A.role=='teacher'&&(String(h.by)==uidOf(A)||(h.byName&&h.byName==A.name)));
function hdRates(h){return Object.values(h.rat||{}).map(Number).filter(x=>x>=1&&x<=5)}
function handoutsP(){if(HD===null){HD=[];HDS.loaded=0;G('handouts','',30000).then(o=>{HD=Object.values(o||{}).filter(x=>x&&x.id).sort((a,b)=>(b.upd||0)-(a.upd||0));HDS.loaded=1;if(route[1]=='handouts')render()})}
 const mgr=A.role=='admin'||A.role=='teacher';const cats=[...new Set(HD.map(h=>h.cat).filter(Boolean))];const shown=HD.filter(h=>!HDS.cat||h.cat==HDS.cat);
 return head('الملازم','ملازم المدرّسين',!isTab())+(mgr?addBtn('إضافة ملزمة','hdForm()'):'')+(HDS.msg?`<div class="m" style="color:#3E8A5A;font-weight:700;margin:6px 0">${esc(HDS.msg)}</div>`:'')+
 (cats.length>1?`<div class="chips"><button class="pill ${HDS.cat==''?'on':''}" onclick="HDS.cat='';render()">الكل</button>${cats.map(c=>`<button class="pill ${HDS.cat==c?'on':''}" onclick="HDS.cat='${esc(c)}';render()">${esc(c)}</button>`).join('')}</div>`:'')+
 (!HDS.loaded?empty('جاري التحميل...'):!shown.length?empty('لا توجد ملازم بعد'):`<div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">${shown.map(h=>{const r=hdRates(h);const mine=(h.rat||{})['u'+okKey(uidOf(A))]||0;return `<div class="card" style="padding:0;overflow:hidden;margin:0"><div class="tap" onclick="openHd('${esc(h.id)}',this)" style="aspect-ratio:.78;background:#fff;display:flex;align-items:center;justify-content:center">${isImg(h.cover)?`<img src="${esc(h.cover)}" style="width:100%;height:100%;object-fit:cover">`:`<div style="color:var(--acc);width:48px">${ic('file')}</div>`}</div><div style="padding:10px"><div class="b" style="font-size:15px">${esc(h.name)}</div><div class="m" style="font-size:12px">${esc([h.teacher,h.cat].filter(Boolean).join(' · '))}</div><div class="m3 hdm" style="color:var(--acc);font-weight:700">${esc([h.pages?h.pages+' صفحة':'',r.length?'★ '+(r.reduce((a,b)=>a+b,0)/r.length).toFixed(1):''].filter(Boolean).join(' · '))}</div>
 ${A.role=='student'||A.role=='parent'?`<div style="color:var(--acc);font-size:22px;white-space:nowrap">${[1,2,3,4,5].map(n=>`<span onclick="hdRate('${esc(h.id)}',${n})">${n<=mine?'★':'☆'}</span>`).join('')}</div>`:''}
 ${hdCan(h)?`<div class="row" style="margin-top:4px"><span class="m3" style="color:var(--acc);font-weight:800;padding:6px" onclick="hdForm('${esc(h.id)}')">تعديل</span><span class="grow"></span><span class="m3" style="color:#C0392B;font-weight:800;padding:6px" onclick="hdDel('${esc(h.id)}')">حذف</span></div>`:''}</div></div>`}).join('')}</div>`)}
async function hdRate(id,n){const h=HD.find(x=>x.id==id);if(!h)return;h.rat=h.rat||{};h.rat['u'+okKey(uidOf(A))]=n;render();await PUT('handouts/'+id+'/rat/u'+okKey(uidOf(A)),n)}
async function hdDel(id){if(!confirm('حذف الملزمة؟'))return;const ok=await PUT('handouts/'+id,null);if(ok){PUT('handout_files/'+id,null);HD=HD.filter(x=>x.id!=id);HDS.msg='تم حذف الملزمة'}else HDS.msg='تعذّر الحذف';render()}
const HF={file:null};
function hdForm(id){const old=id?HD.find(x=>x.id==id):null;HF.file=null;HF.old=old;
 FS.open(old?'تعديل الملزمة':'إضافة ملزمة',`<input id="hn" placeholder="اسم الملزمة" value="${esc(old?old.name:'')}"><input id="ht" placeholder="إعداد (اسم المدرّس)" value="${esc(old?old.teacher||'':(A.role=='teacher'?A.name:''))}" style="margin-top:8px"><div class="sub" style="margin:8px 0 6px">النوع</div>${FS.chips('hc',HDC.map(x=>[x,x]),old?old.cat:HDC[0])}<div class="chips" style="margin-top:8px"><button type="button" class="pill" id="hfb" onclick="hdPick()">${old?'تحديث ملف PDF (اختياري)':'اختيار ملف PDF'}</button></div><div id="hdp" class="m" style="margin-top:6px"></div>`,hdSave,old?'حفظ':'رفع الملزمة')}
function hdPick(){const i=document.createElement('input');i.type='file';i.accept='application/pdf,.pdf';i.onchange=()=>{const f=i.files[0];if(!f)return;HF.file=f;const b=$('#hfb');if(b){b.textContent='تم اختيار الملف ✓ '+f.name;b.classList.add('on')}};i.click()}
async function hdChunks(id,f,prog){const CH=1024*1024,n=Math.max(1,Math.ceil(f.size/CH));let done=0,fail=false,next=0;const one=async i=>{const buf=new Uint8Array(await f.slice(i*CH,(i+1)*CH).arrayBuffer());let s='';for(let j=0;j<buf.length;j+=0x8000)s+=String.fromCharCode.apply(null,buf.subarray(j,j+0x8000));let ok=false;for(let t=0;t<3&&!ok&&!fail;t++)ok=await PUT('handout_files/'+id+'/c'+i,btoa(s));if(!ok){fail=true;return}done++;prog(done/n)};
 await Promise.all(Array.from({length:Math.min(5,n)},async()=>{while(next<n&&!fail)await one(next++)}));return fail?0:n}
async function pdfPages(f){if(f.size>60*1024*1024)return 0;try{const t=new TextDecoder('latin1').decode(new Uint8Array(await f.arrayBuffer()));const m=t.match(/\/Type\s*\/Page[^s]/g);return m?m.length:0}catch(e){return 0}}
async function hdSave(){const old=HF.old,name=FS.v('hn'),teacher=FS.v('ht'),cat=FS.sel('hc')||HDC[0];if(!name)return FS.err('اكتب اسم الملزمة');const f=HF.file;if(!old&&!f)return FS.err('اختر ملف PDF');
 if(f){if(f.size>300*1024*1024)return FS.err('حجم الملف أكبر من 300 ميغا');const head=new TextDecoder('latin1').decode(new Uint8Array(await f.slice(0,5).arrayBuffer()));if(!head.startsWith('%PDF'))return FS.err('الملف ليس PDF صالح')}
 const now=Date.now();let id=old?old.id:'h'+now;
 if(f){const p=$('#hdp');const n=await hdChunks(id,f,x=>{if($('#hdp'))$('#hdp').textContent='جاري الرفع '+Math.round(x*100)+'% ... لا تغلق الصفحة'});if(!n){if(!old)PUT('handout_files/'+id,null);return FS.err('تعذّر الرفع، تأكد من الإنترنت')}
  const pages=await pdfPages(f);
  if(old){for(let i=n;i<(old.chunks||0);i++)await PUT('handout_files/'+id+'/c'+i,null);const o={...old,name,teacher,cat,chunks:n,pages:pages||old.pages||0,size:f.size,upd:now,fv:now};if(!await PUT('handouts/'+id,o))return FS.err('تعذّر حفظ معلومات الملزمة');Object.assign(old,o)}
  else{const meta={id,name,teacher,cat,grade:'3',upd:now,fv:now,cover:'',pages,size:f.size,chunks:n,by:uidOf(A),byName:A.name};if(!await PUT('handouts/'+id,meta))return FS.err('تعذّر حفظ معلومات الملزمة');HD.unshift(meta);PUT('records/r'+now,{id:now,k:'imp',ts:now,title:'ملزمة جديدة',body:name+(teacher?' — إعداد: '+teacher:''),from:A.name,role:A.role,uid:uidOf(A),hd:id})}}
 else{if(!(await PUT('handouts/'+id+'/name',name)&&await PUT('handouts/'+id+'/teacher',teacher)&&await PUT('handouts/'+id+'/cat',cat)))return FS.err('تعذّر حفظ التعديلات');Object.assign(old,{name,teacher,cat})}
 HDS.msg=old?'تم حفظ التعديلات':'تم رفع الملزمة بنجاح';render();return true}

/* ---------- محادثة الأصدقاء + محادثاتك ---------- */
const FR={list:null,fail:0,q:''};
function friendsP(){if(FR.list===null){FR.list=[];FR.loaded=0;G('accounts','?orderBy=%22grade%22&equalTo=%22'+encodeURIComponent(A.grade)+'%22',30000).then(o=>{FR.list=Object.values(o||{}).filter(x=>x&&x.role=='student'&&!x.kicked&&String(x.grade)==String(A.grade)&&String(x.createdAt||x.name)!=uidOf(A));FR.loaded=1;if(route[1]=='friends')render()})}
 const l=FR.list.filter(s=>!FR.q||norm(s.name).includes(norm(FR.q))).sort((a,b)=>String(a.name).localeCompare(String(b.name),'ar'));
 return head('محادثة الأصدقاء','أصدقاؤك في '+gradeName(A.grade)+' فقط',true)+(FR.list.length>6?`<input placeholder="ابحث بالاسم" value="${esc(FR.q)}" oninput="FR.q=this.value;frDraw()" style="margin-bottom:8px">`:'')+`<div id="frl">${frRows(l)}</div>`}
function frRows(l){return !FR.loaded?empty('جاري التحميل...'):!l.length?empty('ما في طلاب مسجّلين بصفك بعد'):l.map((s,i)=>`<div class="card tap" onclick="go('room','${esc(dmKey(A,String(s.createdAt||s.name)))}','${esc(s.name)}')"><div class="row">${bdg('user',i)}<div class="grow"><div class="b">${esc(s.name)}</div><div class="m">${esc(gradeName(s.grade))}</div></div>${ic('chev','chev')}</div></div>`).join('')}
function frDraw(){const e=$('#frl');if(e)e.innerHTML=frRows(FR.list.filter(s=>!FR.q||norm(s.name).includes(norm(FR.q))).sort((a,b)=>String(a.name).localeCompare(String(b.name),'ar')))}
/* محادثاتك: الأشخاص اللي راسلتهم (آخر رسالة لكل محادثة خاصة) */
const DMT={map:null,t:0};
function dmThreads(cands){if(DMT.map&&Date.now()-DMT.t<30000)return;DMT.t=Date.now();Promise.all(cands.map(async k=>{const o=await G('chat/g'+okKey(k[0]),'?orderBy=%22%24key%22&limitToLast=1',20000);const m=Object.values(o||{}).filter(x=>x&&x.ts&&!x.c)[0];return m?[k[0],m]:null})).then(r=>{DMT.map=Object.fromEntries(r.filter(Boolean));if(route[1]=='dms')render()})}
const _dms0=dmsP;
dmsP=function(){let h=_dms0();const a=A;if(PEOPLE===null)return h;
 const cands=[[dmKey(a,'admin'),'إدارة المدرسة','shield'],['dsup_'+uidOf(a),'الدعم','info']];(PEOPLE||[]).forEach(t=>{if(a.role=='teacher'||!t.grade||teacherGrades(t).some(g=>gradeEq(a.grade,g)))cands.push([dmKey(a,String(t.createdAt||t.name)),t.name,'teacher'])});
 dmThreads(cands);
 let extra='';if(a.role=='student')extra+=`<div class="card tap" onclick="go('page','friends')"><div class="row">${bdg('users',4)}<div class="grow"><div class="b">محادثة الأصدقاء</div><div class="m">طلاب ${esc(gradeName(a.grade))}</div></div>${ic('chev','chev')}</div></div>`;
 if(DMT.map){const mine=cands.filter(k=>DMT.map[k[0]]).sort((x,y)=>DMT.map[y[0]].ts-DMT.map[x[0]].ts);
  extra+=`<div class="sec" style="margin-top:4px">محادثاتك</div>`+(mine.length?mine.map((k,i)=>{const m=DMT.map[k[0]];return `<div class="card tap" onclick="go('room','${esc(k[0])}','${esc(k[1])}')"><div class="row">${bdg(k[2],i)}<div class="grow"><div class="b">${esc(k[1])}</div><div class="m">${m.u==uidOf(a)?'أنت: ':''}${esc(prev(m))}</div></div><div class="m3">${fmtTime(m.ts)}</div></div></div>`}).join(''):'<div class="m" style="margin:6px 4px">ما راسلت أحد بعد. اختر شخصاً من القائمة تحت لبدء محادثة</div>')}
 else extra+=empty('جاري تحميل محادثاتك...');
 return h.replace('<div class="sec" style="margin-top:4px">',extra+'<div class="sec" style="margin-top:4px">')};

const _pageX1=pageX;
pageX=function(key){if(key=='friends')return friendsP();if(key=='min')return minP();return _pageX1(key)};
