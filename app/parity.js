/* مطابقة نسخة الآيفون لنسخة الأندرويد: إشراف الكروب، معلومات الكروب، الأعضاء، ملف المستخدم، فيديو/ملف بالمحادثة */
const lnk=s=>esc(s).replace(/(https?:\/\/[^\s<]+)/g,'<a href="$1" target="_blank" rel="noopener" style="color:var(--acc);font-weight:800">$1</a>');
const findLinks=t=>String(t||'').match(/https?:\/\/[^\s]+/g)||[];

/* ---------- الإشراف: كتم / منع صور / منع فيديو وملفات / طرد ---------- */
const ModR={r:{},t:null,
 key(){return sid(norm(A.name))},
 async load(){if(!ROOM||A.role=='admin'||route[0]!='room'){clearInterval(ModR.t);return}const rm=ROOM.room;const o=await G('mod/g'+okKey(rm)+'/'+ModR.key());if(!ROOM||ROOM.room!=rm)return;ModR.r=o&&typeof o=='object'?o:{};ModR.draw()},
 watch(){ModR.r={};clearInterval(ModR.t);if(A.role=='admin')return;ModR.load();ModR.t=setInterval(ModR.load,8000)},
 muted(){const u=+ModR.r.m||0;return u==-1||u>Date.now()},
 kicked(){return +ModR.r.k==1},
 noImg(){return +ModR.r.i==1},noVid(){return +ModR.r.v==1},
 until(){const u=+ModR.r.m||0;return u==-1?'حتى يفكّها الإداري':'حتى '+fmtTime(u)},
 draw(){const b=$('#modbar'),c=document.querySelector('.comp');if(!b||!c)return;
  if(ModR.kicked()){b.innerHTML=`<div class="banner" style="background:#C0392B">تم إخراجك من هذا الكروب</div>`;c.style.display='none';if(!ModR.warned){ModR.warned=1;alert('تم إخراجك من هذا الكروب');back()}return}
  ModR.warned=0;
  if(ModR.muted()){b.innerHTML=`<div class="banner" style="background:#D9822B">أنت مكتوم ${esc(ModR.until())}</div>`;c.style.display='none'}
  else{b.innerHTML='';c.style.display=''}
  const im=$('#attb');if(im)im.style.display=''},
 blocked(){if(A.role=='admin')return false;if(ModR.kicked()||ModR.muted()){alert(ModR.kicked()?'تم إخراجك من هذا الكروب':'أنت مكتوم '+ModR.until());return true}return false}
};

/* ---------- المرفقات: صورة بوصف، فيديو، ملف ---------- */
const Att={
 menu(){if(!ROOM||ModR.blocked())return;
  FS.open('إرفاق',`<div class="card tap" onclick="Att.img()"><div class="row">${bdg('image',1)}<div class="grow"><div class="b">صورة</div><div class="m">صورة وياها وصف</div></div></div></div><div class="card tap" onclick="Att.pick('vid','video/*')"><div class="row">${bdg('video',2)}<div class="grow"><div class="b">فيديو</div><div class="m">حتى 60 ميغا</div></div></div></div><div class="card tap" onclick="Att.pick('file','*/*')"><div class="row">${bdg('file',3)}<div class="grow"><div class="b">ملف</div><div class="m">PDF أو أي ملف · حتى 60 ميغا</div></div></div></div>`,async()=>true,'إغلاق')},
 img(){if(ModR.noImg()&&A.role!='admin'){FS.close();alert('ممنوع ترسل صور بهذا الكروب');return}
  FS.close();const i=document.createElement('input');i.type='file';i.accept='image/*';i.onchange=()=>{const f=i.files[0];if(!f)return;const im=new Image(),u=URL.createObjectURL(f);im.onload=()=>{const k=Math.min(1,1024/Math.max(im.width,im.height));const c=document.createElement('canvas');c.width=Math.round(im.width*k);c.height=Math.round(im.height*k);c.getContext('2d').drawImage(im,0,0,c.width,c.height);URL.revokeObjectURL(u);const d=c.toDataURL('image/jpeg',.72);Att.cap(d)};im.onerror=()=>alert('تعذّر فتح الصورة');im.src=u};i.click()},
 cap(d){const pre=($('#mi')||{}).value||'';FS.open('وصف الصورة',`<img src="${d}" style="width:100%;border-radius:16px;max-height:260px;object-fit:contain;background:#0001"><input id="fcap" placeholder="اكتب وصف الصورة" value="${esc(pre.trim())}" style="margin-top:10px">`,async()=>{const t=FS.v('fcap');if(!t)return FS.err('اكتب وصف للصورة حتى تنرسل');if(ModR.blocked())return true;const mi=$('#mi');if(mi)mi.value='';await sendRaw({img:d,t});return true},'إرسال')},
 pick(kind,acc){if(ModR.noVid()&&A.role!='admin'){FS.close();alert('ممنوع ترسل فيديو أو ملفات بهذا الكروب');return}
  FS.close();const i=document.createElement('input');i.type='file';i.accept=acc;i.onchange=async()=>{const f=i.files[0];if(!f||!ROOM)return;const bar=$('#recbar');const t=(($('#mi')||{}).value||'').trim();
   try{const md=await uploadMd(f,kind,p=>{if($('#recbar'))$('#recbar').innerHTML=`<div class="banner" style="background:var(--acc)">جاري الرفع ${Math.round(p*100)}%</div>`});if($('#recbar'))$('#recbar').innerHTML='';const mi=$('#mi');if(mi)mi.value='';await sendRaw({md,t})}catch(e){if(bar)bar.innerHTML=`<div class="banner" style="background:#C0392B">${esc(e.message||'تعذّر الرفع، تأكد من الإنترنت')}</div>`;setTimeout(()=>{if($('#recbar'))$('#recbar').innerHTML=''},3500)}};i.click()}
};

/* ---------- فتح معلومات الغرفة أو ملف الشخص ---------- */
let UP={uid:'',name:''};
function openUser(uid,name){UP={uid:String(uid),name:name||''};go('page','user',String(uid))}
function openInfo(){if(!ROOM)return;const r=ROOM.room;if(!ROOM.dm){go('page','ginfo',r);return}
 const other=r.slice(1).split('~').find(x=>x!=uidOf(A));if(other&&other!='admin'&&!r.startsWith('dsup_'))openUser(other,ROOM.title)}

/* ---------- معلومات الكروب ---------- */
const GI={room:'',msgs:null,tab:'m'};
function gmeta(g){const o=grpOf(g);return{desc:o.desc||'',phones:list(o.phones).filter(p=>p&&p.v),links:list(o.links).filter(l=>l&&l.u)}}
function memCount(g0){const g=/^e[1-5]$/.test(g0)?g0.slice(1):g0;return stuList().filter(s=>gradeEq(s.grade,g)).length+teaList().filter(t=>String(t.grade||'').includes(g)).length}
function ginfoP(g){if(GI.room!=g){GI.room=g;GI.msgs=null;GI.tab='m';G('chat/g'+okKey(g),'?orderBy=%22%24key%22&limitToLast=300',30000).then(o=>{GI.msgs=Object.values(o||{}).filter(x=>x&&x.ts>0&&!x.del&&!x.dl).sort((a,b)=>b.ts-a.ts);if(route[1]=='ginfo'&&route[2]==g)render()})}
 const name=roomName(g),o=grpOf(g),mt=gmeta(g),all=GI.msgs||[];
 const media=all.filter(m=>m.img&&String(m.img).length>20),links=all.filter(m=>m.t).flatMap(m=>findLinks(m.t).map(u=>[u,m]));
 const posts=all.filter(m=>(m.r=='teacher'||m.r=='admin')&&((m.t||'').length>1||m.o||m.img));
 const tb=(k,l)=>`<button class="pill ${GI.tab==k?'on':''}" style="flex:1" onclick="GI.tab='${k}';render()">${l}</button>`;
 const qa=(i,l,f)=>`<div class="card tap center" style="flex:1;margin:0" onclick="${f}"><div style="color:var(--acc);display:flex;justify-content:center">${ic(i)}</div><div class="b" style="font-size:13px;margin-top:4px">${l}</div></div>`;
 let body='';
 if(GI.msgs===null)body=empty('جاري التحميل...');
 else if(GI.tab=='m')body=media.length?`<div style="display:grid;grid-template-columns:repeat(3,1fr);gap:4px">${media.slice(0,90).map(m=>`<img src="${esc(m.img)}" style="width:100%;aspect-ratio:1;object-fit:cover;border-radius:10px" onclick="viewImg(this.src)">`).join('')}</div>`:empty('لا توجد صور بالكروب بعد');
 else if(GI.tab=='l')body=(links.length||mt.links.length)?mt.links.map(l=>`<div class="card tap" onclick="window.open('${esc(l.u)}','_blank')"><div class="row">${bdg('link',3)}<div class="grow"><div class="b">${esc(l.t||l.u)}</div><div class="m">رابط الكروب · ${esc(l.u)}</div></div></div></div>`).join('')+links.slice(0,60).map(([u,m])=>`<div class="card tap" onclick="window.open('${esc(u)}','_blank')"><div class="row">${bdg('link',4)}<div class="grow"><div class="b" style="word-break:break-all">${esc(u)}</div><div class="m">${esc(m.n||'')} · ${agoTxt(m.ts)}</div></div></div></div>`).join(''):empty('لا توجد روابط بعد');
 else body=posts.length?posts.slice(0,40).map(m=>`<div class="card"><div class="row"><div class="grow"><div class="b">${esc(m.n||'')}${m.r=='admin'?' · الإدارة':' · مدرّس'}</div><div class="m3">${agoTxt(m.ts)}</div></div></div>${m.img&&String(m.img).length>20?`<img src="${esc(m.img)}" style="width:100%;border-radius:14px;margin-top:8px" onclick="viewImg(this.src)">`:''}${m.o?`<div class="b" style="margin-top:6px">${ic('poll')} ${esc(m.q||'')}</div>`:''}${m.t?`<div style="margin-top:6px;white-space:pre-wrap">${lnk(m.t)}</div>`:''}</div>`).join(''):empty('لا توجد منشورات من المدرّسين والإدارة بعد');
 return `<div class="head"><div class="bk" onclick="back()">${ic('back')}</div><div class="grow"></div>${A.role=='admin'?`<button class="pill" onclick="go('page','gmem','${esc(g)}')">إدارة الأعضاء</button>`:''}</div>
 <div class="center" style="margin-bottom:12px">${o.img&&String(o.img).length>20?`<img src="${esc(o.img)}" style="width:110px;height:110px;border-radius:50%;object-fit:cover" onclick="viewImg(this.src)">`:`<div class="bdg" style="width:110px;height:110px;border-radius:50%;margin:0 auto;font-size:40px">${ic('users')}</div>`}<h1 class="t" style="margin:10px 0 2px">${esc(name)}</h1><div class="m">كروب · ${memCount(g)} عضو</div></div>
 <div class="row" style="gap:10px;margin-bottom:12px">${qa('chat','المحادثة','back()')}${qa('image','الوسائط',"GI.tab='m';render()")}${qa('link','الروابط',"GI.tab='l';render()")}</div>
 <div class="card"><div class="m3" style="color:var(--acc);font-weight:800">الوصف</div>${mt.desc?`<div style="white-space:pre-wrap;margin-top:4px">${lnk(mt.desc)}</div>`:`<div class="m" style="margin-top:4px">لا يوجد وصف للكروب</div>`}</div>
 ${mt.phones.map(p=>`<div class="card tap" onclick="location.href='tel:${esc(String(p.v).replace(/[^0-9+]/g,''))}'"><div class="row">${bdg('phone',2)}<div class="grow"><div class="b">${esc(p.v)}</div><div class="m">${esc(p.t||'رقم الكروب')}</div></div><span style="color:var(--acc);font-weight:800">اتصال</span></div></div>`).join('')}
 <div class="row" style="gap:6px;margin:8px 0">${tb('m','الوسائط ('+media.length+')')}${tb('l','الروابط ('+(links.length+mt.links.length)+')')}${tb('p','المنشورات ('+posts.length+')')}</div>${body}`}

/* ---------- إدارة أعضاء الكروب (الإدارة): كتم، منع صور، منع فيديو وملفات، طرد ---------- */
const GM={room:'',mods:null,people:null};
function gmemP(g){if(GM.room!=g){GM.room=g;GM.mods=null;GM.people=null;Promise.all([G('mod/g'+okKey(g)),G('chat/g'+okKey(g),'?orderBy=%22%24key%22&limitToLast=200',30000)]).then(([m,c])=>{GM.mods=m||{};const seen=Object.values(c||{}).filter(x=>x&&x.r!='admin'&&x.n&&!x.c).map(x=>x.n);const gr=/^e[1-5]$/.test(g)?g.slice(1):g;const roster=/^[1-5]$/.test(gr)?stuList().filter(s=>gradeEq(s.grade,gr)).map(s=>s.name):[];const seenN=new Set();GM.people=[...roster,...seen].filter(n=>{const k=norm(n);if(seenN.has(k))return false;seenN.add(k);return true}).sort((a,b)=>a.localeCompare(b,'ar'));if(route[1]=='gmem'&&route[2]==g)render()})}
 return head('إدارة الأعضاء',roomName(g),true)+(GM.mods===null?empty('جاري التحميل…'):!GM.people.length?empty('ما بعد أعضاء حتى تدير صلاحياتهم'):GM.people.map((n,i)=>{const r=GM.mods[sid(norm(n))]||{};const mu=(+r.m||0)==-1||(+r.m||0)>Date.now();const st=[+r.k==1?'مطرود':'',mu?'مكتوم':'',+r.i==1?'بدون صور':'',+r.v==1?'بدون فيديو/ملفات':''].filter(Boolean).join(' · ');return `<div class="card tap" onclick="gmOpen(${i})"><div class="row">${bdg('user',i)}<div class="grow"><div class="b">${esc(n)}</div><div class="m">${esc(st||'بدون قيود')}</div></div>${ic('chev','chev')}</div></div>`}).join(''))}
function gmOpen(i){const n=GM.people[i],k=sid(norm(n)),r=GM.mods[k]||{};const mu=(+r.m||0)==-1||(+r.m||0)>Date.now();
 const tg=(l,on,f,red)=>`<div class="row" style="margin:10px 0"><div class="grow b" style="${red?'color:#C0392B':''}">${l}</div><button class="pill ${on?'on':''}" onclick="${f}">${on?'مفعّل':'غير مفعّل'}</button></div>`;
 FS.open(n,`<div class="m" style="font-weight:800">كتم الرسائل${mu?' ('+((+r.m==-1)?'حتى يفكّها الإداري':'حتى '+fmtTime(+r.m))+')':''}</div><div class="chips" style="margin:8px 0"><button class="pill" onclick="gmSet(${i},'m',${Date.now()}+900000)">15 د</button><button class="pill" onclick="gmSet(${i},'m',${Date.now()}+3600000)">ساعة</button><button class="pill" onclick="gmSet(${i},'m',${Date.now()}+86400000)">يوم</button></div><div class="chips"><button class="pill ${mu&&+r.m==-1?'on':''}" onclick="gmSet(${i},'m',-1)">كتم مفتوح</button><button class="pill" onclick="gmSet(${i},'m',0)">إلغاء الكتم</button></div>${tg('منع إرسال الصور',+r.i==1,`gmSet(${i},'i',${+r.i==1?0:1})`)}${tg('منع الفيديو والملفات',+r.v==1,`gmSet(${i},'v',${+r.v==1?0:1})`)}${tg('طرد من الكروب',+r.k==1,`gmSet(${i},'k',${+r.k==1?0:1})`,1)}`,async()=>true,'تم')}
async function gmSet(i,f,v){const n=GM.people[i],k=sid(norm(n));const cur={...(GM.mods[k]||{}),n};cur[f]=v;const empty=!(+cur.m)&&!(+cur.i)&&!(+cur.v)&&!(+cur.k);if(empty)delete GM.mods[k];else GM.mods[k]=cur;FS.close();gmOpen(i);const ok=await PUT('mod/g'+okKey(GM.room)+'/'+k,empty?null:cur);if(!ok)alert('ما انحفظ، تأكد من الإنترنت');render();gmOpen(i)}

/* ---------- ملف المستخدم ---------- */
const UPD={uid:'',o:null};
function userP(uid){if(UPD.uid!=uid){UPD.uid=uid;UPD.o=null;G('accounts/a'+okKey(uid)).then(o=>{UPD.o=o||{};if(route[1]=='user'&&route[2]==uid)render()})}
 const o=UPD.o,name=(o&&o.name)||UP.name||'',role=(o&&o.role)||'';const grade=(o&&o.grade)||(stuList().find(s=>norm(s.name)==norm(name))||{}).grade||'';
 const evs=RECS.filter(r=>r.k=='ev'&&norm(r.n)==norm(name));const vals=evs.map(e=>+e.lv).filter(x=>x>=1&&x<=5);const lv=vals.length?Math.round(vals.reduce((a,b)=>a+b,0)/vals.length):0;
 const L={5:['متفوق','#16A36A'],4:['شاطر','#2E8BC0'],3:['جيد','#6C63D9'],2:['متوسط','#D9822B'],1:['كسول','#C0392B']}[lv];
 const ver=(role=='admin')||(role=='teacher'&&teaList().some(t=>t.ver&&norm(t.name)==norm(name)));
 const dmk=dmKey(A,uid);const canCall=uid!=uidOf(A)&&A.role!='admin'&&role!='admin';
 const roleT=role=='student'?'طالب':role=='teacher'?'مدرّس'+(o.subject?' · '+o.subject:''):role=='parent'?'ولي أمر':role=='admin'?'إدارة المدرسة':(o?'':'جاري التحميل...');
 const act=(i,l,f,main)=>`<div class="card tap center" style="flex:1;margin:0;${main?'background:linear-gradient(135deg,var(--a1),var(--a2));color:#fff':''}" onclick="${f}"><div style="display:flex;justify-content:center;${main?'':'color:var(--acc)'}">${ic(i)}</div><div class="b" style="font-size:13px;margin-top:4px">${l}</div></div>`;
 return `<div class="head"><div class="bk" onclick="back()">${ic('back')}</div></div><div class="center" style="margin-bottom:12px"><div class="bdg" style="width:104px;height:104px;border-radius:50%;margin:0 auto;font-size:38px">${ic('user')}</div><h1 class="t" style="margin:10px 0 2px">${esc(name)}${ver?` <span style="display:inline-flex;vertical-align:middle;width:22px;height:22px;border-radius:50%;background:#1D9BF0;color:#fff;align-items:center;justify-content:center"><span style="width:13px;display:inline-block">${ic('check')}</span></span>`:''}</h1><div class="m">${esc([roleT,grade?gradeName(grade):''].filter(Boolean).join(' · '))}</div></div>
 ${role=='student'||(!role&&grade)?`<div class="card"><div class="m3" style="color:var(--acc);font-weight:800">المستوى بالمدرسة</div>${L?`<div class="row" style="margin-top:6px"><span style="background:${L[1]}26;color:${L[1]};font-weight:800;border-radius:99px;padding:5px 16px;font-size:17px">${L[0]}</span><div class="m grow" style="margin-right:10px">حسب ${evs.length} تقييم من المدرّسين</div></div>`:`<div class="m" style="margin-top:4px">لم يتم تقييم الطالب بعد</div>`}</div>`:''}
 <div class="row" style="gap:10px">${uid!=uidOf(A)?act('chat','مراسلة',`go('room','${esc(dmk)}','${esc(name)}')`,1):''}${canCall?act('phone','اتصال',`Call.start('${esc(dmk)}','${esc(name)}','${esc(uid)}')`):''}${act('share','مشاركة الحساب','shareUser()')}</div>`}
function myRooms(){const a=A;if(a.role=='admin')return['1','2','3','4','5'];if(a.role=='teacher')return teacherGrades(a);return a.grade?[a.grade]:[]}
function shareUser(){const rooms=myRooms();const name=UP.name||(UPD.o&&UPD.o.name)||'';
 FS.open('مشاركة حساب '+name,rooms.map((g,i)=>`<div class="card tap" onclick="shareTo('${esc(g)}')"><div class="row">${bdg('users',i)}<div class="grow"><div class="b">${esc(roomName(g))}</div><div class="m">إرسال للكروب</div></div></div></div>`).join('')+`<div class="card tap" onclick="shareOut()"><div class="row">${bdg('share',7)}<div class="grow"><div class="b">خارج التطبيق</div><div class="m">واتساب، تيليجرام...</div></div></div></div>`,async()=>true,'إغلاق')}
async function shareTo(g){FS.close();const o=UPD.o||{},name=UP.name||o.name||'',ts=Date.now();const ok=await PUT('chat/g'+okKey(g)+'/m'+ts,{id:ts,u:uidOf(A),n:A.name,r:A.role,ts,t:'👤 '+name,pf:{u:UP.uid,n:name,g:o.grade||'',r:o.role||''}});alert(ok?'تم إرسال الحساب للكروب':'ما انرسل، تأكد من الإنترنت')}
function shareOut(){FS.close();const o=UPD.o||{},name=UP.name||o.name||'';const t=name+' — '+[o.role=='teacher'?'مدرّس':'طالب',o.grade?gradeName(o.grade):''].filter(Boolean).join(' · ')+'\nثانوية الفارابي الأهلية';if(navigator.share)navigator.share({text:t}).catch(()=>{});else{navigator.clipboard&&navigator.clipboard.writeText(t);alert('تم نسخ بيانات الحساب')}}

/* ---------- ربط الصفحات الجديدة ---------- */
const _pageX0=pageX;
pageX=function(key){if(key=='ginfo')return ginfoP(route[2]);if(key=='gmem')return gmemP(route[2]);if(key=='user')return userP(route[2]);return _pageX0(key)};

/* ---------- الإعلانات: لطالب محدد + صورة (مثل الأندرويد) ---------- */
const AN={img:'',st:''};
function adAnn(){AN.img='';AN.st='';const gs=stageGrades(A);const opts=[['all','كل الطلاب'],...gs.map(g=>[g,gradeName(g)]),['student','طالب محدد']];
 FS.open('إعلان جديد',`<input id="at" placeholder="عنوان الإعلان"><textarea id="ad" placeholder="وصف وتفاصيل الإعلان" style="margin-top:8px;min-height:110px"></textarea><div class="sub" style="margin:8px 0 6px">لمن الإعلان؟</div>${FS.chips('atg',opts,'all')}<div id="ast"></div><div id="aim"></div><div class="chips" style="margin-top:8px"><button type="button" class="pill" onclick="anImg()">+ إضافة صورة (اختياري)</button></div>`,async()=>{const t=FS.v('at'),d=FS.v('ad');if(!t||!d)return FS.err('اكتب عنوان الإعلان والتفاصيل');const target=FS.sel('atg')||'all';const st=($('#ans')||{}).value||'';if(target=='student'&&!st)return FS.err('اختر الطالب المستهدف');const now=Date.now();const j={id:now,title:t,desc:d,image:AN.img,target,student:target=='student'?st:'',targetLabel:target=='student'?st:(opts.find(o=>o[0]==target)||[])[1],createdAt:now};const e=await editList('school/info/announcements',l=>{l.push(j);return null});if(e)return FS.err(e);AD.msg='تم نشر الإعلان';render();return true},'نشر الإعلان');
 const box=$('#atg');if(box)box.addEventListener('click',()=>setTimeout(anStu,0));anStu()}
function anStu(){const e=$('#ast');if(!e)return;if(FS.sel('atg')!='student'){e.innerHTML='';return}const gs=stageGrades(A);const names=stuList().filter(s=>gs.some(g=>gradeEq(s.grade,g))).map(s=>s.name).sort((a,b)=>a.localeCompare(b,'ar'));const cur=($('#ans')||{}).value||'';e.innerHTML=`<select id="ans" style="margin-top:8px"><option value="">اختيار الطالب</option>${names.map(n=>`<option ${n==cur?'selected':''}>${esc(n)}</option>`).join('')}</select>`}
function anImg(){fileData(700,d=>{AN.img=d;const e=$('#aim');if(e)e.innerHTML=`<img src="${d}" style="width:100%;border-radius:16px;margin-top:8px;max-height:150px;object-fit:cover">`})}

/* ---------- الجدول: حصة إضافية + نشر إعلان سريع ---------- */
const _asp0=adSchedP;
adSchedP=function(){const h=_asp0();return h.replace('<button class="btn" onclick="adSaveSched()">',`<div class="chips" style="margin:8px 0"><button class="pill" onclick="adAddCell()">+ حصة إضافية</button><button class="pill" onclick="adAnn()">نشر إعلان</button></div><button class="btn" onclick="adSaveSched()">`)};
function adAddCell(){const cs=document.querySelectorAll('.cl');if(cs.length>=8)return;const last=cs[cs.length-1];const row=document.createElement('div');row.className='row';row.style.margin='6px 0';row.innerHTML=`<input class="cl" list="sl" placeholder="الحصة ${cs.length+1}" style="flex:1">`;last.parentNode.after(row)}
