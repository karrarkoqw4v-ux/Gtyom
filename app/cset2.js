/* إعدادات المحادثة لكل كروب (ألوان جاهزة، سمك الخط، إرجاع الافتراضي) + معلومات الحساب + الأجهزة المسجلة */
const WALLS2=[['غروب',['#FF9A5A','#FF4D8D','#5B2A86','#1C1235']],['محيط',['#35D4FF','#2B6FFF','#0B3A73','#06142B']],['غابة',['#7DFFB2','#1FAE6B','#0F5A3A','#06190F']],['ليل',['#8B6BFF','#3B2FB8','#241A5E','#0A0720']],['وردي',['#FFC2E0','#FF6FAE','#B3306F','#2B0B1D']],['صحراء',['#FFE29A','#E39A3A','#8A5A22','#241407']],['مجرة',['#FF5AD1','#4F6DF0','#160A33','#05030F']],['نعناع',['#B9FFE8','#2FD1B0','#127A73','#04201F']]];
const wallCss=i=>WALLS2[i]?`linear-gradient(180deg,${WALLS2[i][1].join(',')})`:'';
const csKey=r=>String(r||'').startsWith('d')?'d':String(r||'');
const csAll=()=>{const o=LS('af_chatst2',null);if(o)return o;const old=LS('af_chatst',{});return {}};
const csGet=r=>({...(csAll()[csKey(r)]||{})});
function csSave(r,s){const all=csAll();all[csKey(r)]=s;localStorage.setItem('af_chatst2',JSON.stringify(all))}
function csReset(r){const all=csAll();delete all[csKey(r)];localStorage.setItem('af_chatst2',JSON.stringify(all))}
applyChatSt=function(){const room=(typeof ROOM!='undefined'&&ROOM&&route[0]=='room')?ROOM.room:CS2.room&&route[1]=='cset1'?CS2.room:'';const s=room?csGet(room):{};const r=document.documentElement.style;const set=(k,v)=>v?r.setProperty(k,v):r.removeProperty(k);
 set('--mebub',s.bub);set('--chatbg',s.bg);set('--chattx',s.tx);set('--chatfs',s.fs?s.fs+'px':'');set('--chatfw',s.bold?'800':'');set('--chatwall',s.wall>=0?wallCss(s.wall):'')};
const _render1=render;
render=function(){_render1.apply(this,arguments);applyChatSt()};
const CS2={room:''};
const csRooms=()=>{const a=A;const l=a.role=='parent'?['p']:a.role=='admin'?[...stageGrades(a),'p']:a.role=='teacher'?stageGrades(a):[a.grade||'2'];return[...l,'d']};
const csName=g=>g=='d'?'المحادثات الخاصة':roomName(g);
function csetP(){const rooms=csRooms();if(rooms.length==1&&!CS2.room)CS2.room=rooms[0];if(!CS2.room)return head('إعدادات المحادثة','اختر الكروب اللي تريد تخصّصه',true)+rooms.map((g,i)=>`<div class="card tap" onclick="CS2.room='${esc(g)}';render()"><div class="row">${bdg(g=='d'?'user':'users',i)}<div class="grow"><div class="b">${esc(csName(g))}</div><div class="m">${g=='d'?'كل محادثاتك الخاصة':''}</div></div>${ic('chev','chev')}</div></div>`).join('');
 const r=CS2.room,s=csGet(r);const dots=(k,arr)=>`<div class="chips" style="gap:8px">${arr.map(c=>`<span onclick="csSet('${k}','${c}')" style="width:32px;height:32px;border-radius:50%;background:${c};border:${s[k]==c?'3px solid var(--acc)':'1px solid #0003'};display:inline-block"></span>`).join('')}</div>`;
 const bg=s.wall>=0?wallCss(s.wall):s.bg||'var(--gl2)';const solo=rooms.length==1;
 return `<div class="head"><div class="bk" onclick="${solo?'back()':"CS2.room='';render()"}">${ic('back')}</div><div class="grow"><h1 class="t">تخصيص ${esc(csName(r))}</h1><div class="sub" style="margin:0">التغييرات تبين عندك فقط</div></div></div>
 <div style="padding:12px;border-radius:24px;background:${bg};min-height:150px;display:flex;flex-direction:column;gap:6px"><div class="msg" style="align-self:flex-start;${s.tx?'color:'+s.tx:''};${s.fs?'font-size:'+s.fs+'px':''};${s.bold?'font-weight:800':''}">هلا شلونك؟</div><div class="msg me" style="align-self:flex-end;${s.bub?'background:'+s.bub:''};${s.tx?'color:'+s.tx:''};${s.fs?'font-size:'+s.fs+'px':''};${s.bold?'font-weight:800':''}">تمام الحمد لله</div></div>
 <div class="card" style="margin-top:12px"><div class="b">لون المحادثة</div>${dots('bub',BUBS.slice(0,5))}${dots('bub',BUBS.slice(5))}<div class="b" style="margin-top:10px">لون الخلفية</div>${dots('bg',BGS.slice(0,5))}${dots('bg',BGS.slice(5))}<div class="b" style="margin-top:10px">لون الخط</div>${dots('tx',TXS.slice(0,4))}${dots('tx',TXS.slice(4))}
 <div class="b" style="margin-top:10px">سمك الخط</div><div class="chips"><button class="pill ${!s.bold?'on':''}" style="flex:1" onclick="csSet('bold',false)">عادي</button><button class="pill ${s.bold?'on':''}" style="flex:1" onclick="csSet('bold',true)">عريض</button></div>
 <div class="b" style="margin-top:10px">حجم الخط: ${s.fs||16}</div><div class="chips">${[14,16,18,20,22,24].map(n=>`<button class="pill ${(s.fs||16)==n?'on':''}" style="flex:1" onclick="csSet('fs',${n})">${n}</button>`).join('')}</div>
 <div class="b" style="margin-top:10px">خلفية المحادثة</div><div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px">${WALLS2.map((w,i)=>`<div onclick="csSet('wall',${s.wall==i?-1:i})" style="height:64px;border-radius:16px;background:${wallCss(i)};display:flex;align-items:flex-end;justify-content:center;color:#fff;font-weight:800;font-size:12px;padding-bottom:4px;${s.wall==i?'outline:3px solid var(--acc)':''}">${w[0]}</div>`).join('')}</div>
 <button class="pill" style="margin-top:12px;width:100%" onclick="csReset('${esc(r)}');render()">إرجاع الافتراضي</button></div>`}
function csSet(k,v){const r=CS2.room;const s=csGet(r);if(k=='bg')s.wall=-1;if(k=='wall'&&v>=0){}if(v===''||v===undefined||(k=='wall'&&v<0)){delete s[k]}else s[k]=v;if(k=='bold'&&!v)delete s.bold;csSave(r,s);render()}

/* ---------- معلومات الحساب (للعرض) ---------- */
function privP(){const a=A,p=LS('af_priv',{dm:true,seen:true,photo:true});const t=(k,l,s,i)=>rowL(l,i,2,s,`setPriv('${k}')`,toggle(p[k]!==false,`setPriv('${k}')`));
 const id=a.accountId||a.id||uidOf(a);const info=[['الاسم','user',a.name],['معرّف الحساب','id',id],['نوع الحساب','badge',roleNm(a)],['الصف','school',a.grade?gradeName(a.grade):''],['المادة','book',a.subject||''],...(a.role=='parent'?[['اسم الطالب المرتبط','users',a.child||'غير مسجل'],['رقم الهاتف','phone',a.phone||a.mobile||''],['صلة القرابة','user',a.relation||'']]:[])].filter(x=>x[2]);
 const last=PL;
 return head('الإعدادات والخصوصية','معلومات الحساب للعرض فقط ولا يمكن تعديلها من هذه الصفحة',true)+listC(info.map(([l,i,v],k)=>rowL(l,i,k,String(v),null,'')).concat(last?[rowL('آخر دخول','refresh',9,fmtDate(last)+' · '+fmtTime(last),null,'')]:[]))+
 `<div class="sec">الخصوصية</div>`+listC([t('dm','السماح بالمحادثات الخاصة','يكدر الزملاء يراسلونك','chat'),t('seen','إظهار «تمت المشاهدة»','يعرفون إنك شفت رسالتهم','eye'),t('photo','إظهار صورتي','لباقي الطلاب والمدرسين','user')])+`<div class="card m">كلمة السر يغيّرها الطالب من الإدارة فقط. إذا نسيتها راسل الدعم أو الإدارة.</div>`}

/* ---------- الأجهزة المسجلة (تنحفظ على الحساب مثل الأندرويد) ---------- */
const PL=LS('af_lastlogin',0);if(!sessionStorage.getItem('af_s')){sessionStorage.setItem('af_s','1');localStorage.setItem('af_lastlogin',JSON.stringify(Date.now()))}
const DV={list:null};
function devKind(){const ua=navigator.userAgent;const nm=/iPhone/.test(ua)?'iPhone':/iPad/.test(ua)?'iPad':/Android/.test(ua)?'هاتف Android':/Windows/.test(ua)?'كمبيوتر Windows':/Mac/.test(ua)?'Mac':'جهاز';const br=/CriOS/.test(ua)?'Chrome':/FxiOS/.test(ua)?'Firefox':/Edg/.test(ua)?'Edge':/Safari/.test(ua)?'Safari':'متصفح';return nm+' · '+br+(matchMedia('(display-mode: standalone)').matches?' (تطبيق مثبّت)':'')}
function devId(){let d=localStorage.getItem('af_devid');if(!d){d=Math.random().toString(36).slice(2,10)+Date.now().toString(36);localStorage.setItem('af_devid',d)}return d.slice(0,16)}
async function devRegister(){if(!A||A.role=='admin')return;const day=Math.floor(Date.now()/86400000);if(LS('af_devreg_'+uidOf(A),0)==day)return;const ok=await PUT('accounts/a'+okKey(uidOf(A))+'/devs/'+okKey(devId()),{k:devKind(),v:'ويب',at:Date.now()});if(ok)localStorage.setItem('af_devreg_'+uidOf(A),JSON.stringify(day))}
function devicesP(){if(DV.list===null){DV.list=[];DV.loaded=0;devRegister().then(()=>G('accounts/a'+okKey(uidOf(A))+'/devs')).then(o=>{DV.list=Object.entries(o||{}).filter(([k,v])=>v&&typeof v=='object').map(([k,v])=>({...v,_id:k})).sort((a,b)=>(b.at||0)-(a.at||0));DV.loaded=1;if(route[1]=='devices')render()})}
 const me=okKey(devId());
 return head('الأجهزة المسجلة','الأجهزة اللي دخلت منها على حسابك',true)+(!DV.loaded&&A.role!='admin'?empty('جاري التحميل...'):(DV.list.length?listC(DV.list.map((d,i)=>{const mine=d._id==me;return `<div class="row" style="padding:12px 14px">${bdg('phone',i)}<div class="grow" style="margin-right:10px"><div class="b">${esc(d.k||'جهاز')}</div><div class="m">${mine?'هذا الجهاز · ':''}آخر دخول ${agoTxt(d.at||Date.now())}</div></div>${mine?'':`<span style="color:#C0392B;font-weight:800;padding:8px" onclick="devDel('${esc(d._id)}')">حذف</span>`}</div>`})):listC([rowL(devKind(),'phone',4,'هذا الجهاز · مسجّل دخول الآن',null,'')])))+`<div class="card tap" onclick="logout()"><div class="row">${bdg('out',3)}<div class="grow b" style="color:#c0392b">تسجيل الخروج من هذا الجهاز</div></div></div>`}
async function devDel(id){await PUT('accounts/a'+okKey(uidOf(A))+'/devs/'+id,null);DV.list=DV.list.filter(d=>d._id!=id);render()}
