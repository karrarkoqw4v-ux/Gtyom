/* تطبيق الفارابي — نسخة الويب بالتصميم الجديد (نفس بيانات وقاعدة تطبيق الأندرويد) */
const $=s=>document.querySelector(s);
const esc=s=>String(s==null?'':s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const ic=(n,c='')=>`<svg class="i ${c}" viewBox="0 0 24 24">${(IC[n]||[]).map(p=>`<path d="${p}"/>`).join('')}</svg>`;
const CANDS=['https://ssjjs-591e7-default-rtdb.firebaseio.com','https://ssjjs-591e7-default-rtdb.europe-west1.firebasedatabase.app','https://ssjjs-591e7-default-rtdb.asia-southeast1.firebasedatabase.app'];
let BASE=localStorage.getItem('af_base')||'';
const encp=p=>p.replace(/[^\x21-\x7e]|%/g,c=>encodeURIComponent(c)).replace(/%25/g,'%25');
const okKey=s=>String(s).replace(/[.#$\[\]\/]/g,'_');
async function tf(u,o,ms=12000){const c=new AbortController();const t=setTimeout(()=>c.abort(),ms);try{return await fetch(u,{...o,signal:c.signal,cache:'no-store'})}finally{clearTimeout(t)}}
async function base(){if(BASE)return BASE;for(const b of CANDS){try{const r=await tf(b+'/school/name.json',{},6000);if(r.ok){BASE=b;localStorage.setItem('af_base',b);return b}}catch(e){}}return ''}
async function G(path,q='',ms){const b=await base();if(!b)return null;try{const r=await tf(`${b}/${encp(path)}.json${q}`,{},ms);if(!r.ok)return null;return await r.json()}catch(e){return null}}
async function PUT(path,val){const b=await base();if(!b)return false;try{const r=await tf(`${b}/${encp(path)}.json`,{method:'PUT',body:JSON.stringify(val),headers:{'Content-Type':'application/json'}},20000);return r.ok}catch(e){return false}}
const list=x=>Array.isArray(x)?x.filter(v=>v!=null):(x&&typeof x==='object'?Object.keys(x).sort((a,b)=>(isNaN(a)?1e9:+a)-(isNaN(b)?1e9:+b)||(a<b?-1:1)).map(k=>x[k]).filter(v=>v!=null):[]);
/* ===== مطابقة الأسماء (نفس منطق التطبيق) ===== */
const norm=s=>(s||'').normalize('NFKC').replace(/[ً-ٟـٰ]/g,'').replace(/[أإآٱ]/g,'ا').replace(/ى/g,'ي').replace(/ة/g,'ه').replace(/\s+/g,' ').trim().toLowerCase();
function sid(str){let h=5381;for(let i=0;i<str.length;i++)h=((h<<5)+h+str.charCodeAt(i))|0;return (h>>>0).toString(36)}
function gradeEq(v,g){v=v||'';return v==g||(g=='1'&&/(الأول|الاول|اول)/.test(v))||(g=='2'&&v.includes('ثاني'))||(g=='3'&&v.includes('ثالث'))||(g=='4'&&/(الرابع|رابع)/.test(v))||(g=='5'&&/(الخامس|خامس)/.test(v))}
const tok=v=>norm(v).replace(/[ـ،؛,.!?؟\-_/]+/g,' ').split(/\s+/).filter(Boolean).sort();
const sameSt=(a,b)=>{const x=tok(a),y=tok(b);return x.length>=3&&x.join(' ')==y.join(' ')};
const nm=s=>(s||'').replace(/[\sً-ْ]/g,'').replace(/[أإآ]/g,'ا').replace(/ى/g,'ي').replace(/ة/g,'ه');
const same=(a,b)=>{a=nm(a);b=nm(b);return a.length>4&&b.length>4&&(a==b||a.includes(b)||b.includes(a))};
function subjKey(x){const n=norm(x);return n.includes('رياضيات')?'math':n.includes('عرب')?'ar':(n.includes('انكليز')||n.includes('انجليز'))?'en':n.includes('اسلام')?'is':n.includes('اجتماع')?'so':n.includes('احياء')?'bio':n.includes('فيزياء')?'phy':n.includes('كيمياء')?'chem':n.includes('اخلاق')?'eth':n.includes('رياض')?'sport':n}
const emailFor=(role,name,grade,subject,child)=>role+'.'+sid([role,norm(name),grade,subject,norm(child)].join('|'))+'@alfarabi.local';
const GN={1:'الأول متوسط',2:'الثاني متوسط',3:'الثالث متوسط',4:'الرابع العلمي',5:'الخامس العلمي'};const gradeName=g=>GN[g]||g||'';
const DAYS=['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس'];
const IQM=['كانون الثاني','شباط','آذار','نيسان','أيار','حزيران','تموز','آب','أيلول','تشرين الأول','تشرين الثاني','كانون الأول'];
const fmtDate=t=>{const d=new Date(t);return d.getDate()+' '+IQM[d.getMonth()]+' '+d.getFullYear()};
const fmtTime=t=>{const d=new Date(t);let h=d.getHours(),m=d.getMinutes();const ap=h>=12?'م':'ص';h=h%12||12;return h+':'+String(m).padStart(2,'0')+' '+ap};
const todayName=()=>['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة','السبت'][new Date().getDay()];
/* ===== الحالة ===== */
let A=null,SCHOOL=null,RECS=[],route=['tab','home'],tabIdx=0,dark=localStorage.getItem('af_dark')=='1';
const who=a=>a.role=='parent'?a.child:a.name;
const uidOf=a=>String(a.createdAt||a.name);
const stageGrades=a=>{const st=a.stage||'';const prep=st=='prep'||(!st&&['4','5'].includes(String(a.grade||'').slice(0,1)));let b=prep?['4','5']:['1','2','3'];if(a.role=='teacher')String(a.xg||'').split(',').map(x=>x.trim()).filter(x=>'12345'.includes(x)&&x).forEach(x=>b.push(x));return [...new Set(b)].sort()};
const teacherGrades=a=>String(a.grade||'').replace(/[^1-5]/g,'').split('').filter(Boolean);
async function loadSchool(){const o=await G('school');if(o){SCHOOL=o;localStorage.setItem('af_school',JSON.stringify(o))}else{try{SCHOOL=JSON.parse(localStorage.getItem('af_school')||'null')}catch(e){}}return SCHOOL}
async function loadRecs(){let o=await G('records','?orderBy=%22%24key%22&limitToLast=600');if(!o)return false;const ch=await G('records','?orderBy=%22k%22&equalTo=%22ch%22');if(ch)for(const k in ch)if(!o[k])o[k]=ch[k];RECS=Object.values(o).filter(x=>x&&typeof x==='object').sort((a,b)=>(b.ts||0)-(a.ts||0));return true}
const stuList=()=>list(SCHOOL&&SCHOOL.students),teaList=()=>list(SCHOOL&&SCHOOL.teachers);
const sid2=o=>String(o.accountId||o.accountID||o.id||'').trim();
/* ===== الدخول ===== */
async function enter(p){const em=emailFor(p.role,p.name,p.grade||'',p.subject||'',p.child||'');
 let all=await G('accounts','?orderBy=%22email%22&equalTo='+encodeURIComponent('"'+em+'"'));
 let found=all&&Object.values(all).find(x=>x&&x.email==em);
 if(!found){all=await G('accounts','',30000);if(all==null)return{err:'تعذّر الاتصال بقاعدة المدرسة، تأكد من الإنترنت'};found=Object.values(all||{}).find(x=>x&&x.email==em)}
 let acc;if(found){if(found.kicked)return{err:'هذا الحساب موقوف'};acc=found}
 else{const now=Date.now();acc={...p,email:em,fuid:'',pass:'',photo:'',createdAt:now};if(!(await PUT('accounts/a'+now,acc)))return{err:'تعذّر إنشاء الحساب، حاول مرة ثانية'}}
 return{acc}}
async function loginStudent(name,id,pw,grade){id=id.trim().toUpperCase();pw=pw.trim();
 const ex=stuList().some(s=>sid2(s).toUpperCase()==id&&norm(s.name)==norm(name));
 if(!ex&&norm(name).split(' ').filter(Boolean).length<3)return{err:'يرجى كتابة الاسم الثلاثي كاملاً'};
 if(!id)return{err:'يرجى إدخال معرّف الطالب'};if(!pw)return{err:'يرجى إدخال كلمة السر'};if(!grade)return{err:'يرجى اختيار الصف'};
 if(!SCHOOL)await loadSchool();if(!SCHOOL)return{err:'تعذّر الاتصال بقاعدة المدرسة، تأكد من الإنترنت'};
 const find=()=>{const ids=stuList().filter(s=>sid2(s).toUpperCase()==id);return[ids,ids.find(s=>gradeEq(s.grade,grade)&&String(s.password||'').trim().toUpperCase()==pw.toUpperCase()&&(sameSt(s.name,name)||norm(s.name)==norm(name)))]};
 let[ids,st]=find();if(!st){await loadSchool();[ids,st]=find()}
 if(!st)return{err:!ids.length?'المعرّف غير موجود في قائمة الطلاب. راجع المعرّف المكتوب.':!ids.some(s=>String(s.password||'').trim().toUpperCase()==pw.toUpperCase())?'كلمة السر غير صحيحة لهذا المعرّف.':!ids.some(s=>gradeEq(s.grade,grade))?'الصف المختار لا يطابق صف هذا المعرّف.':'الاسم لا يطابق الاسم المسجل لهذا المعرّف.'};
 if(st.status=='disabled'||st.status=='inactive')return{err:'نعتذر منك، تم إيقاف حسابك من إدارة المدرسة. يرجى التواصل مع الإدارة.'};
 return enter({role:'student',name:st.name,accountId:sid2(st),password:String(st.password||'').trim(),grade:st.grade})}
async function loginTeacher(name,id,grade,subject){id=id.trim().toUpperCase();
 if(!/^[A-Z][A-Z0-9]{3,7}$/.test(id))return{err:'اكتب معرّف حسابك الصحيح كما أعطته لك الإدارة'};
 if(norm(name).split(' ').filter(Boolean).length<3)return{err:'يرجى كتابة الاسم الثلاثي كاملاً'};if(!grade)return{err:'يرجى اختيار الصف'};if(!subject)return{err:'يرجى اختيار المادة الدراسية'};
 if(!SCHOOL)await loadSchool();const ok=()=>teaList().some(t=>norm(t.name)==norm(name)&&gradeEq(t.grade,grade)&&subjKey(t.subject)==subjKey(subject)&&sid2(t).toUpperCase()==id);
 if(!ok()){await loadSchool();if(!ok())return{err:'البيانات غير مطابقة لسجل المدرّسين، راجع الإدارة'}}
 if(teaList().some(t=>sid2(t).toUpperCase()==id&&(t.status=='disabled'||t.status=='inactive')))return{err:'نعتذر منك، تم إيقاف حسابك من إدارة المدرسة. يرجى التواصل مع الإدارة.'};
 return enter({role:'teacher',name:name.trim(),accountId:id,grade,subject})}
const codeN=x=>String(x||'').trim().toUpperCase().replace(/\s+/g,''),digs=x=>String(x||'').replace(/\D/g,'').replace(/^0+/,'');
async function parentNew(parent,child,grade,phone0,code){const phone=phone0.replace(/[^0-9]/g,'').replace(/^0+/,'');
 if(norm(parent).split(' ').filter(Boolean).length<2)return{err:'يرجى كتابة اسمك'};if(norm(child).split(' ').filter(Boolean).length<3)return{err:'يرجى كتابة اسم الابن الثلاثي كاملاً'};
 if(!grade)return{err:'يرجى اختيار صف الابن'};if(!/^7[0-9]{9}$/.test(phone))return{err:'رقم الهاتف غير صحيح، أكمل الرقم بعد 964+'};if(!codeN(code))return{err:'يرجى إدخال معرّف الابن أو كلمة السر'};
 if(!SCHOOL)await loadSchool();const nc=norm(child);
 if(!stuList().some(s=>norm(s.name)==nc&&gradeEq(s.grade,grade)))return{err:'لم يتم العثور على اسم الابن، تواصل مع الإدارة'};
 const match=s=>norm(s.name)==nc&&gradeEq(s.grade,grade)&&((s.password&&codeN(s.password)==codeN(code))||(sid2(s)&&(codeN(sid2(s))==codeN(code)||(digs(code).length>=2&&/^[A-Za-z]{0,2}\s?\d+$/.test(code.trim())&&digs(sid2(s))==digs(code)))));
 if(!stuList().some(match))return{err:'معرّف الابن أو كلمة السر غير صحيحة'};
 return enter({role:'parent',name:parent.trim(),child:child.trim(),grade,phone:'+964'+phone})}
async function parentPrev(child,pass){if(norm(child).split(' ').filter(Boolean).length<3)return{err:'يرجى كتابة اسم الابن الثلاثي كاملاً'};if(!pass.trim())return{err:'يرجى إدخال كلمة السر'};
 if(!SCHOOL)await loadSchool();const st=stuList().find(s=>sameSt(s.name,child)&&String(s.password||'').trim().toUpperCase()==pass.trim().toUpperCase());
 if(!st)return{err:stuList().some(s=>sameSt(s.name,child))?'كلمة السر غير صحيحة':'لم يتم العثور على اسم الابن'};
 const gr=['1','2','3','4','5'].find(g=>gradeEq(st.grade,g))||st.grade;const all=await G('accounts','?orderBy=%22role%22&equalTo=%22parent%22')||await G('accounts')||{};
 const m=Object.values(all).filter(x=>x&&x.role=='parent'&&norm(x.child)==norm(st.name)&&gradeEq(x.grade,gr));if(!m.length)return{err:'لا يوجد تسجيل سابق لولي أمر هذا الطالب، اختر «تسجيل جديد»'};
 const ex=m[0];return enter({role:'parent',name:ex.name,child:ex.child,grade:ex.grade,phone:ex.phone||''})}
/* ===== واجهة ===== */
const TINTS=[['#4aa3ff','#2d6cdf'],['#ffb23d','#f08a00'],['#34c78a','#1e9a62'],['#ff6a8a','#e03a67'],['#a07cff','#7a52e0'],['#2cc6d6','#12939f'],['#ff8a5c','#e0592b'],['#8896ad','#5a6882']];
const bdg=(n,i,s)=>`<div class="bdg ${s?'s':''}" style="background:linear-gradient(135deg,${TINTS[i%8][0]},${TINTS[i%8][1]})">${ic(n)}</div>`;
const head=(t,s,back)=>`<div class="head">${back?`<div class="bk" onclick="back()">${ic('back')}</div>`:''}<div class="grow"><h1 class="t">${esc(t)}</h1>${s?`<div class="sub" style="margin:0">${esc(s)}</div>`:''}</div></div>`;
const empty=t=>`<div class="empty">${esc(t)}</div>`;
function tabsFor(a){const T=(l,i,k)=>({l,i,k});return a.role=='teacher'?[T('الرئيسية','home','home'),T('الجدول','cal','sched'),T('المحادثات','chat','chats'),T('التحاضير','clip','plans'),T('المزيد','grid','more')]:[T('الرئيسية','home','home'),T('الجدول','cal','sched'),T('المحادثات','chat','chats'),T('الدرجات','star','grades'),T('المزيد','grid','more')]}
function go(r,...a){route=[r,...a];history.pushState({},'');render()}
function back(){if(history.state!==null&&route[0]!='tab'){history.back()}else{route=['tab',tabsFor(A)[tabIdx].k];render()}}
window.addEventListener('popstate',()=>{route=['tab',tabsFor(A||{role:'student'})[tabIdx].k];render()});
function setTab(i){tabIdx=i;route=['tab',tabsFor(A)[i].k];render()}
function tabbar(){return `<div class="tabbar"><div class="in">${tabsFor(A).map((t,i)=>`<div class="tab ${i==tabIdx&&route[0]=='tab'?'on':''}" onclick="setTab(${i})">${ic(t.i)}<span>${t.l}</span></div>`).join('')}</div></div>`}
const annsFor=a=>list(SCHOOL&&SCHOOL.info&&SCHOOL.info.announcements).filter(x=>x&&x.title).map(x=>({...x,ts:x.createdAt||x.ts||0})).sort((p,q)=>q.ts-p.ts).filter(x=>{const t=x.target||'all';return t=='all'||a.role=='admin'||t==a.grade||t==a.role||(a.role=='parent'&&t=='parents')||true});
function render(){const app=$('#app');if(!A){return renderLogin()}
 const [k,v,w]=route;let h='',pad=true;
 if(k=='tab'||k=='page'){h=page(v,w)}
 else if(k=='room'){h=roomView(v,w);pad=false}
 document.body.classList.toggle('dark',dark);
 app.innerHTML=`<div class="view ${pad?'':'nopad'}" id="vw">${h}</div>${k=='tab'?tabbar():''}`;
 if(k=='room')afterRoom();}
function page(key,arg){const a=A;switch(key){case'home':return home();case'sched':return sched();case'grades':return gradesP();case'absence':return absP();case'chats':return chatsP();case'anns':return annsP();case'more':return moreP();case'plans':return plansP();case'dms':return dmsP();case'elearn':return elearnP();case'handouts':return handoutsP();case'chan':return chanP();case'school':return schoolP();default:return head(key,'',true)+empty('قريباً')}}
const isTab=()=>route[0]=='tab';
function home(){const a=A;const g=a.role=='parent'?a.grade:(a.role=='teacher'?teacherGrades(a)[0]||'':a.grade);
 const d=todayName();const les=((SCHOOL&&SCHOOL.schedule&&((SCHOOL.schedule[g]||{}).days||{})[d])||[]);const ls=list(les).map(x=>String(x).trim()).filter(x=>x&&!['x','-','—','null','0'].includes(x.toLowerCase()));
 const hour=new Date().getHours();const greet=hour<12?'صباح الخير،':'مساء الخير،';
 const tiles=a.role=='teacher'?[['الجدول','cal','sched'],['التحاضير','clip','plans'],['الدرجات','star','grades'],['الغيابات','absent','absence'],['الإعلانات','mega','anns'],['المحادثات','chat','chats'],['الدراسة الإلكترونية','cap','elearn'],['الملازم','file','handouts'],['صفحة المدرسة','school','school']]:[['الجدول','cal','sched'],['الدرجات','star','grades'],['الغيابات','absent','absence'],['التحاضير','clip','plans'],['الإعلانات','mega','anns'],['المحادثات','chat','chats'],['الملازم','file','handouts'],['صفحة المدرسة','school','school']].concat(a.role=='student'?[['الدراسة الإلكترونية','cap','elearn']]:[]);
 const an=annsFor(a).slice(0,2);
 return `<div class="row" style="justify-content:space-between;margin-top:6px"><div class="bdg" style="background:linear-gradient(135deg,#E07F58,#C4573A);border-radius:50%;width:48px;height:48px;font-weight:800;font-size:20px">${esc((a.name||'؟').trim()[0])}</div><div class="pill" onclick="go('page','anns')">${ic('bell')}</div></div>
 <h1 class="t" style="font-size:34px;margin-top:14px">${greet}</h1><h1 class="t acc" style="font-size:34px;margin-top:0">${esc((a.name||'').trim().split(/\s+/)[0])}</h1>
 <div class="sub">${esc(d)} · ${esc({student:'طالب',teacher:'مدرّس',parent:'ولي أمر'}[a.role]||'')}${g?' · '+esc(gradeName(g)):''}</div>
 <div class="card tap" onclick="go('page','sched')"><div class="row">${bdg('cal',0,1)}<div class="grow"><div class="b" style="font-size:17px">حصص اليوم</div><div class="m">${esc(d)}${g?' · '+esc(gradeName(g)):''}</div></div>${ic('chev','chev')}</div>
 <div style="margin-top:10px">${ls.length?ls.map((s,i)=>`<div class="row" style="padding:4px 0"><div class="bdg" style="width:28px;height:28px;border-radius:50%;background:var(--field);color:var(--acc);box-shadow:none;font-weight:800;font-size:13px">${i+1}</div><div class="b" style="font-size:15px">${esc(s)}</div></div>`).join(''):`<div class="m">${d=='الجمعة'||d=='السبت'?'عطلة نهاية الأسبوع':'لا يوجد جدول منشور لهذا اليوم'}</div>`}</div></div>
 <div class="tiles">${tiles.map((t,i)=>`<div class="card tap" onclick="go('page','${t[2]}')">${bdg(t[1],i)}<div class="b">${t[0]}</div></div>`).join('')}</div>
 ${an.length?`<div class="sec">آخر الإعلانات</div>${an.map(annCard).join('')}`:''}`}
const annCard=x=>`<div class="card">${x.image&&String(x.image).length>8?`<img src="${esc(x.image)}" style="width:100%;border-radius:16px;margin-bottom:8px">`:''}<div class="b">${esc(x.title)}</div><div class="m" style="margin-top:2px">${esc(x.desc||x.description||'')}</div><div class="m3" style="margin-top:6px">${fmtDate(x.ts)}</div></div>`;
function annsP(){const l=annsFor(A);return head('الإعلانات','',!isTab())+(l.length?l.map(annCard).join(''):empty('لا توجد إعلانات'))}
function sched(){const a=A;const gs=a.role=='teacher'?teacherGrades(a):[a.grade];let g=window._sg||gs[0]||'1';
 const days=((SCHOOL&&SCHOOL.schedule&&(SCHOOL.schedule[g]||{}).days)||{});
 return head('الجدول الأسبوعي',gradeName(g),!isTab())+(a.role=='teacher'?`<div class="chips">${['1','2','3','4','5'].map(x=>`<button class="pill ${x==g?'on':''}" onclick="window._sg='${x}';render()">${gradeName(x)}</button>`).join('')}</div>`:'')+
 DAYS.map(d=>{const ls=list(days[d]).map(x=>String(x).trim()).filter(x=>x&&!['x','-','—','null','0'].includes(x.toLowerCase()));return `<div class="card"><div class="b" style="margin-bottom:6px">${d}${d==todayName()?' <span class="acc m">· اليوم</span>':''}</div>${ls.length?ls.map((s,i)=>`<div class="row" style="padding:4px 0"><div class="bdg" style="width:28px;height:28px;border-radius:50%;background:var(--field);color:var(--acc);box-shadow:none;font-weight:800;font-size:13px">${i+1}</div><div class="b" style="font-size:15px">${esc(s)}</div></div>`).join(''):`<div class="m">لا توجد حصص</div>`}</div>`}).join('')}
const recsOf=k=>RECS.filter(r=>r.k==k);
function gradesP(){const a=A;let l=recsOf('g').filter(r=>a.role=='teacher'?(norm(r.by)==norm(a.name)||teacherGrades(a).some(g=>gradeEq(r.gr,g))&&subjKey(r.s)==subjKey(a.subject)):same(who(a),r.n));
 const sub=window._sub||'';const subs=[...new Set(l.map(r=>r.s).filter(Boolean))];const sh=l.filter(r=>!sub||r.s==sub);
 return head('الدرجات',a.role=='teacher'?'درجات مادتك · '+(a.subject||''):'درجات '+who(a),!isTab())+(a.role=='teacher'?addBtn('نشر درجة','FS.grade()'):'')+(subs.length>1?`<div class="chips"><button class="pill ${!sub?'on':''}" onclick="window._sub='';render()">الكل</button>${subs.map(s=>`<button class="pill ${s==sub?'on':''}" onclick="window._sub='${esc(s)}';render()">${esc(s)}</button>`).join('')}</div>`:'')+
 (sh.length?sh.map(r=>{const v=String(r.v==null?'':r.v);const num=parseFloat(v.replace(/[٠-٩]/g,c=>c.charCodeAt(0)-1632));const col=isNaN(num)?'#C9633F':num>=50?'#3E8A5A':'#C0392B';
 return `<div class="card"><div class="row"><div style="width:58px;height:58px;border-radius:18px;background:${col}24;color:${col};font-weight:800;font-size:20px;display:flex;align-items:center;justify-content:center;flex:none">${esc(v)}</div><div class="grow"><div class="b">${esc(a.role=='teacher'?r.n:(r.s||'مادة'))}</div><div class="m">${esc([a.role=='teacher'?r.s:'',r.ex,r.nt].filter(Boolean).join(' · ')||fmtDate(r.ts))}</div>${r.by&&a.role!='teacher'?`<div class="m3">أ. ${esc(r.by)} · ${fmtDate(r.ts)}</div>`:''}</div>${a.role=='teacher'&&norm(r.by)==norm(a.name)?delBtn(r.id):''}</div></div>`}).join(''):empty('لا توجد درجات منشورة بعد'))}
function absP(){const a=A;const l=recsOf('a').filter(r=>a.role=='teacher'?teacherGrades(a).some(g=>gradeEq(r.gr,g)):same(who(a),r.n));
 return head('الغيابات',a.role=='teacher'?teacherGrades(a).map(gradeName).join('، '):who(a),!isTab())+(a.role=='teacher'?addBtn('تسجيل غياب','FS.absence()'):'')+(l.length?l.map(r=>`<div class="card"><div class="row">${bdg('absent',3,1)}<div class="grow"><div class="b">${esc(a.role=='teacher'?r.n:'غياب يوم '+(r.d||''))}</div><div class="m">${esc([a.role=='teacher'?r.d:'',r.by?'سجّله: '+r.by:'',fmtDate(r.ts)].filter(Boolean).join(' · '))}</div></div>${a.role=='teacher'&&norm(r.by)==norm(a.name)?delBtn(r.id):''}</div></div>`).join(''):empty(a.role=='teacher'?'لا توجد غيابات مسجلة':'لا توجد غيابات مسجلة 👏'))}
const teacherGradesOf=r=>{const g=A.role=='parent'?A.grade:A.grade;return gradeEq(r.gr,g)||!r.gr};
function schoolP(){const s=SCHOOL||{},inf=s.info||{};return head('صفحة المدرسة','',!isTab())+`<div class="card center"><img class="logo" style="margin-top:0" src="icon-192.png"><div class="b" style="font-size:20px">${esc(s.name||'ثانوية الفارابي الأهلية للبنين')}</div><div class="m">${esc(inf.bio||'')}</div></div>`+list(inf.phones).map(p=>{const v=typeof p=='object'?p.v:p,t=typeof p=='object'?p.t:'';return `<div class="card tap" onclick="location.href='tel:${esc(v)}'"><div class="row">${bdg('phone',2,1)}<div class="grow"><div class="b">${esc(t||'اتصال')}</div><div class="m">${esc(v)}</div></div></div></div>`}).join('')}
function elearnP(){const a=A;const gs=a.role=='student'?[a.grade].filter(Boolean):stageGrades(a);return head('الدراسة الإلكترونية','حصص ومحادثات الدراسة عن بعد',!isTab())+(gs.length?gs.map((g,i)=>`<div class="card tap" onclick="go('room','e${g}','${esc(roomName('e'+g))}')"><div class="row">${bdg('cap',i+2)}<div class="grow"><div class="b">${esc(roomName('e'+g))}</div><div class="m">${a.role=='student'?'كروب صفك':'كروب '+gradeName(g)}</div></div>${ic('chev','chev')}</div></div>`).join(''):empty('ما انحدد صفك بعد'))}
const roomName=g=>{const gr=SCHOOL&&SCHOOL.groups;let n=null;if(gr)n=(Array.isArray(gr)?gr[g]:gr[g])&&(Array.isArray(gr)?gr[g]:gr[g]).name;if(!n&&SCHOOL&&SCHOOL.elearn&&SCHOOL.elearn[g])n=SCHOOL.elearn[g].name;return n||(/^e[1-5]$/.test(g)?'الدراسة الإلكترونية · '+gradeName(g.slice(1)):g=='p'?'كروب ولي الأمر':g=='all'?'كروب الطلاب العام':'كروب '+gradeName(g))};
function chatsP(){const a=A;const rooms=a.role=='parent'?[['p','كروب ولي الأمر','أولياء أمور الطلاب والإدارة']]:a.role=='teacher'?teacherGrades(a).map(g=>[g,roomName(g),'طلاب '+gradeName(g)+' ومدرّسوه']):(a.grade?[[a.grade,roomName(a.grade),'زملاؤك ومدرّسو الصف']]:[]);
 const chs=recsOf('ch').filter(c=>c.o==uidOf(A)||(c.m&&c.m['u'+okKey(uidOf(A))])||c.s=='school'||!c.gr||gradeEq(a.grade,c.gr));
 return head('المحادثات','',!isTab())+rooms.map((r,i)=>`<div class="card tap" onclick="go('room','${r[0]}','${esc(r[1])}')"><div class="row">${bdg('users',i)}<div class="grow"><div class="b">${esc(r[1])}</div><div class="m">${esc(r[2])}</div></div>${ic('chev','chev')}</div></div>`).join('')+
 `<div class="card tap" onclick="go('page','elearn')"><div class="row">${bdg('cap',5)}<div class="grow"><div class="b">الدراسة الإلكترونية</div><div class="m">حصص مباشرة ومحادثة الدراسة عن بعد</div></div>${ic('chev','chev')}</div></div>`+
 (chs.length?`<div class="sec">القنوات</div>`+chs.map((c,i)=>`<div class="card tap" onclick="go('page','chan','${esc(c.id)}')"><div class="row">${bdg('channel',i+1)}<div class="grow"><div class="b">${esc(c.cn)}</div><div class="m">${esc([c.on,c.sj].filter(Boolean).join(' · '))}</div></div></div></div>`).join(''):'')+
 `<div class="card tap" onclick="go('page','dms')"><div class="row">${bdg('chat',4)}<div class="grow"><div class="b">المحادثات الخاصة</div><div class="m">${A.role=='teacher'?'المدرّسين والإدارة والدعم':'مدرّسو صفك والإدارة والدعم'}</div></div>${ic('chev','chev')}</div></div>`}
let PEOPLE=null;
function dmKey(a,other){return 'd'+[uidOf(a),String(other)].sort().join('~')}
function dmsP(){const a=A;if(PEOPLE===null){G('accounts','?orderBy=%22role%22&equalTo=%22teacher%22').then(o=>{PEOPLE=Object.values(o||{}).filter(x=>x&&x.role=='teacher'&&!x.kicked&&String(x.createdAt)!=uidOf(a));if(route[1]=='dms')render()});}
 const rows=[[dmKey(a,'admin'),'إدارة المدرسة','مراسلة خاصة مع الإدارة','shield'],['dsup_'+uidOf(a),'الدعم','مشكلة بالتطبيق أو بحسابك','info']];
 (PEOPLE||[]).sort((x,y)=>String(x.name).localeCompare(String(y.name),'ar')).forEach(t=>{if(a.role=='teacher'||!t.grade||teacherGrades(t).some(g=>gradeEq(a.role=='parent'?a.grade:a.grade,g)))rows.push([dmKey(a,String(t.createdAt||t.name)),t.name,[t.subject,gradeName(t.grade)].filter(Boolean).join(' · '),'teacher'])});
 return head('المحادثات الخاصة','',!isTab())+`<div class="sec" style="margin-top:4px">مراسلة جديدة · المدرّسين والإدارة</div>`+rows.map((r,i)=>`<div class="card tap" onclick="go('room','${esc(r[0])}','${esc(r[1])}')"><div class="row">${bdg(r[3],i)}<div class="grow"><div class="b">${esc(r[1])}</div><div class="m">${esc(r[2])}</div></div>${ic('chev','chev')}</div></div>`).join('')+(PEOPLE===null?empty('جاري تحميل المدرّسين...'):'')}
function moreP(){const a=A;return head('المزيد','',false)+`<div class="card"><div class="row"><div class="bdg" style="background:linear-gradient(135deg,#4aa3ff,#2d6cdf);border-radius:50%;width:54px;height:54px;font-weight:800;font-size:22px">${esc((a.name||'؟').trim()[0])}</div><div class="grow"><div class="b" style="font-size:18px">${esc(a.name)}</div><div class="m">${esc({student:'طالب',teacher:'مدرّس',parent:'ولي أمر'}[a.role]||'')}${a.grade?' · '+esc(gradeName(a.grade)):''}</div></div></div></div>`+
 [['المحادثات الخاصة','chat','dms',2],['الملازم','file','handouts',1],['الدراسة الإلكترونية','cap','elearn',4],['الجدول الأسبوعي','cal','sched',0],['الغيابات','absent','absence',3],['التحاضير','clip','plans',1],['الإعلانات','mega','anns',1],['صفحة المدرسة','school','school',5]].map(t=>`<div class="card tap" onclick="go('page','${t[2]}')"><div class="row">${bdg(t[1],t[3])}<div class="grow b">${t[0]}</div>${ic('chev','chev')}</div></div>`).join('')+
 `<div class="card tap" onclick="dark=!dark;localStorage.setItem('af_dark',dark?'1':'0');render()"><div class="row">${bdg('moon',7)}<div class="grow b">الوضع الداكن</div><div class="m">${dark?'مفعّل':'متوقف'}</div></div></div><div class="card tap" onclick="logout()"><div class="row">${bdg('out',3)}<div class="grow b" style="color:#c0392b">تسجيل الخروج</div></div></div>`}
function logout(){localStorage.removeItem('af_acc');A=null;route=['tab','home'];tabIdx=0;render()}
/* ===== غرفة المحادثة ===== */
let ROOM=null,ROOMTIMER=null;
function roomView(room,title){const dm=room[0]=='d';ROOM={room,title,msgs:[],last:0,dm};
 return `<div class="chathd"><div class="bk" style="width:40px;height:40px;border-radius:50%;display:flex;align-items:center;justify-content:center" onclick="back()">${ic('back')}</div><div class="bdg s" style="background:linear-gradient(135deg,#E07F58,#C4573A)">${ic(dm?'user':'users')}</div><div class="grow"><div class="b" style="font-size:16px">${esc(title)}</div><div class="m3" id="rsub">${dm?'محادثة خاصة':'كروب'}</div></div>
 ${dm&&A.role!='admin'&&!room.startsWith('dsup_')&&!room.split('~').includes('admin')&&room.slice(1).split('~').find(x=>x!=uidOf(A))?`<div class="bdg s" style="background:var(--field);color:var(--acc);box-shadow:none" onclick="Call.start('${esc(room)}','${esc(title)}','${esc(room.slice(1).split('~').find(x=>x!=uidOf(A)))}')">${ic('phone')}</div>`:''}${room.match(/^e[1-5]$/)&&A.role=='teacher'?`<div class="bdg s" style="background:var(--field);color:var(--acc);box-shadow:none" onclick="Live.start('${room}')">${ic('video')}</div>`:''}</div><div id="lvbn"></div>
 <div class="msgs" id="msgs">${empty('جاري التحميل...')}</div><div id="recbar"></div><div id="rpbar"></div><div class="comp"><button class="send" style="background:var(--field);color:var(--acc);box-shadow:none" onclick="pollForm()">${ic('poll')}</button><label class="send" style="background:var(--field);color:var(--acc);box-shadow:none">${ic('image')}<input type="file" accept="image/*" style="display:none" onchange="sendImg(this.files[0]);this.value=''"></label><input id="mi" placeholder="اكتب رسالة…" onkeydown="if(event.key=='Enter')sendMsg()"><button class="send" style="background:var(--field);color:var(--acc);box-shadow:none" onclick="recToggle()">${ic('mic')}</button><button class="send" onclick="sendMsg()">${ic('send')}</button></div>`}
function afterRoom(){pollRoom();clearInterval(ROOMTIMER);ROOMTIMER=setInterval(pollRoom,3000);if(ROOM&&/^e[1-5]$/.test(ROOM.room))Live.watch(ROOM.room)}
async function pollRoom(){if(!ROOM||route[0]!='room'){clearInterval(ROOMTIMER);return}const r=ROOM.room;const o=await G('chat/g'+okKey(r),'?orderBy=%22%24key%22&limitToLast=70',30000);if(!ROOM||ROOM.room!=r)return;const ms=Object.values(o||{}).filter(x=>x&&x.ts>0&&!x.del&&!(x.dl&&x.dby&&0)).sort((a,b)=>a.ts-b.ts);
 let votes=ROOM.votes||{};if(ms.some(m=>m.o)){votes=await G('votes/g'+okKey(r))||{};ROOM.votes=votes}const sig=ms.length+':'+(ms.length?ms[ms.length-1].ts:0)+':'+JSON.stringify(votes).length;if(ROOM.sig==sig&&ROOM.shown)return;ROOM.sig=sig;ROOM.shown=1;ROOM.byId=Object.fromEntries(ms.map(m=>[m.id,m]));const box=$('#msgs');if(!box)return;const atEnd=box.scrollHeight-box.scrollTop-box.clientHeight<120||!ROOM.first;ROOM.first=1;let lastDay=0;
 box.innerHTML=ms.length?ms.map(m=>{const me=String(m.u)==uidOf(A);let day=new Date(m.ts).toDateString(),dh='';if(day!=lastDay){lastDay=day;dh=`<div class="date">${fmtDate(m.ts)}</div>`}
  let body='';if(m.c=='ce'||m.c=='cd'){body=`<div class="m">${m.c=='cd'?'مكالمة مرفوضة':'مكالمة صوتية'+(m.dur?' · '+Math.floor(m.dur/60)+':'+String(m.dur%60).padStart(2,'0'):'')}</div>`}
  else if(m.c){return dh}else if(m.dl){body='<div class="m" style="font-style:italic">🚫 تم حذف هذه الرسالة</div>'}else{const vs=votes['m'+m.id]||{},mine=vs['u'+okKey(uidOf(A))],tot=Object.keys(vs).length;
  body=(m.rp?`<div style="border-right:3px solid var(--acc);background:#0000000d;border-radius:8px;padding:4px 8px;margin-bottom:4px;font-size:12.5px"><b style="color:var(--acc)">${esc(m.rp.n||'')}</b><div class="m" style="font-size:12.5px">${esc(String(m.rp.t||'').slice(0,90))}</div></div>`:'')+(m.pf?`<div class="b">👤 ${esc(m.pf.n||'')}</div>`:'')+(m.img&&String(m.img).length>20?`<img src="${esc(m.img)}" onclick="viewImg(this.src)">`:'')+(m.aud?`<audio controls preload="none" src="${esc(m.aud)}" style="max-width:220px;height:36px"></audio>`:'')+(m.o?`<div class="b">📊 ${esc(m.q||'')}</div>`+list(m.o).map((op,i)=>{const t=typeof op=='object'?op.t:op;const c=Object.values(vs).filter(x=>x==i).length;const pc=tot?Math.round(c*100/tot):0;return `<div onclick="vote('${m.id}',${i})" style="position:relative;margin:4px 0;padding:6px 10px;border-radius:10px;background:var(--field);overflow:hidden;color:var(--tx);font-weight:700;font-size:14px;${mine===i?'outline:2px solid var(--acc)':''}"><div style="position:absolute;inset:0;width:${pc}%;background:var(--acc);opacity:.18"></div><span style="position:relative">${esc(t)} · ${c}</span></div>`}).join(''):'')+(m.t?`<div style="white-space:pre-wrap">${esc(m.t)}</div>`:'')}
  return dh+`<div class="msg ${me?'me':''}" onclick="msgMenu('${m.id}')">${!me?`<div class="n" style="color:hsl(${(String(m.u).split('').reduce((a,c)=>a+c.charCodeAt(0),0)*47)%360} 55% 38%)">${esc(m.n||'')}${m.r=='teacher'?' · مدرّس':m.r=='admin'?' · الإدارة':''}</div>`:''}${body}<div class="tm">${m.ed&&!m.dl?'معدّلة · ':''}${fmtTime(m.ts)}</div></div>`}).join(''):empty('لا توجد رسائل بعد');
 if(atEnd)box.scrollTop=box.scrollHeight}
function viewImg(src){let e=$('#iv');if(!e){e=document.createElement('div');e.id='iv';e.style.cssText='position:fixed;inset:0;z-index:90;background:#000e;display:flex;align-items:center;justify-content:center';e.onclick=()=>e.remove();document.body.appendChild(e)}e.innerHTML=`<img src="${src}" style="max-width:100%;max-height:100%">`;document.body.appendChild(e)}
async function vote(id,i){if(!ROOM)return;await PUT('votes/g'+okKey(ROOM.room)+'/m'+id+'/u'+okKey(uidOf(A)),i);ROOM.sig='';pollRoom()}
async function sendRaw(extra){const ts=Date.now();const j={id:ts,u:uidOf(A),n:A.name,r:A.role,ts,t:'',...extra};if(ROOM.rp)j.rp=ROOM.rp;clearReply();const ok=await PUT('chat/g'+okKey(ROOM.room)+'/m'+ts,j);if(!ok)alert('ما انرسلت، حاول مرة ثانية');ROOM.sig='';pollRoom()}
function sendImg(f){if(!f||!ROOM)return;const im=new Image();const u=URL.createObjectURL(f);im.onload=()=>{const k=Math.min(1,1024/Math.max(im.width,im.height));const c=document.createElement('canvas');c.width=Math.round(im.width*k);c.height=Math.round(im.height*k);c.getContext('2d').drawImage(im,0,0,c.width,c.height);URL.revokeObjectURL(u);sendRaw({img:c.toDataURL('image/jpeg',.72)})};im.src=u}
let REC=null;
async function recToggle(){const bar=$('#recbar');if(REC){const r=REC;REC=null;r.stop();return}
 try{const st=await navigator.mediaDevices.getUserMedia({audio:true});const mt=['audio/mp4','audio/webm;codecs=opus','audio/webm'].find(t=>window.MediaRecorder&&MediaRecorder.isTypeSupported(t))||'';const mr=new MediaRecorder(st,mt?{mimeType:mt}:{});const ch=[];const t0=Date.now();mr.ondataavailable=e=>ch.push(e.data);
  mr.onstop=()=>{st.getTracks().forEach(t=>t.stop());clearInterval(tm);bar.innerHTML='';const d=Math.round((Date.now()-t0)/1000);if(d<1)return;const fr=new FileReader();fr.onload=()=>sendRaw({aud:fr.result,ad:d});fr.readAsDataURL(new Blob(ch,{type:mr.mimeType||mt||'audio/mp4'}))};
  mr.start();REC=mr;const tm=setInterval(()=>{if(!REC){clearInterval(tm);return}const d=Math.round((Date.now()-t0)/1000);bar.innerHTML=`<div class="banner" style="background:#E5484D" onclick="recToggle()"><span style="flex:1">● جاري التسجيل ${d}ث — اضغط للإرسال</span></div>`},500)}catch(e){alert('اسمح للموقع باستخدام الميكروفون')}}
async function sendMsg(){const i=$('#mi');const t=(i.value||'').trim();if(!t||!ROOM)return;i.value='';const ts=Date.now();const j={id:ts,u:uidOf(A),n:A.name,r:A.role,ts,t};if(ROOM.rp)j.rp=ROOM.rp;const ok=await PUT('chat/g'+okKey(ROOM.room)+'/m'+ts,j);if(!ok){i.value=t;alert('ما انرسلت، حاول مرة ثانية');return}clearReply();pollRoom()}
/* ===== الدخول (واجهة) ===== */
function renderLogin(){const app=$('#app');document.body.classList.toggle('dark',dark);const st=window._ls||{step:'roles'};
 const gsel=(id)=>`<select id="${id}"><option value="">اختر الصف</option>${['1','2','3','4','5'].map(g=>`<option value="${g}">${gradeName(g)}</option>`).join('')}</select>`;
 let h=`<img class="logo" src="icon-192.png"><h1 class="t center">ثانوية الفارابي</h1><div class="sub center">الأهلية للبنين · تسجيل الدخول</div>`;
 if(st.step=='roles')h+=[['student','طالب','user',0],['teacher','مدرّس','teacher',1],['parent','ولي أمر','users',2]].map(r=>`<div class="card tap" onclick="window._ls={step:'${r[0]}'};render()"><div class="row">${bdg(r[2],r[3])}<div class="grow b" style="font-size:18px">${r[1]}</div>${ic('chev','chev')}</div></div>`).join('');
 else{h+=`<div class="head"><div class="bk" onclick="window._ls={step:'roles'};render()">${ic('back')}</div><div class="b" style="font-size:20px">${{student:'دخول الطالب',teacher:'دخول المدرّس',parent:'دخول ولي الأمر'}[st.step]}</div></div>`;
  if(st.step=='student')h+=`<input id="f1" placeholder="الاسم الثلاثي"><input id="f2" placeholder="معرّف الطالب" autocapitalize="characters"><input id="f3" placeholder="كلمة السر" type="password">${gsel('f4')}`;
  if(st.step=='teacher')h+=`<input id="f1" placeholder="الاسم الثلاثي"><input id="f2" placeholder="معرّف المدرّس" autocapitalize="characters">${gsel('f4')}<input id="f3" placeholder="المادة الدراسية">`;
  if(st.step=='parent')h+=`<div class="chips"><button class="pill ${!st.prev?'on':''}" onclick="window._ls={step:'parent'};render()">تسجيل جديد</button><button class="pill ${st.prev?'on':''}" onclick="window._ls={step:'parent',prev:1};render()">دخول سابق</button></div>`+(st.prev?`<input id="f1" placeholder="اسم الابن الثلاثي"><input id="f3" placeholder="كلمة سر الابن" type="password">`:`<input id="f0" placeholder="اسمك"><input id="f1" placeholder="اسم الابن الثلاثي">${gsel('f4')}<input id="f5" placeholder="رقم الهاتف 7xxxxxxxxx" inputmode="numeric"><input id="f3" placeholder="معرّف الابن أو كلمة السر">`);
  h+=`<div class="err" id="err"></div><button class="btn" id="go" onclick="doLogin('${st.step}',${st.prev?1:0})">دخول</button>`}
 app.innerHTML=`<div class="view" style="padding-bottom:30px">${h}</div>`}
async function doLogin(role,prev){const v=id=>{const e=$('#'+id);return e?e.value:''};const b=$('#go');b.textContent='جاري الدخول…';b.disabled=true;$('#err').textContent='';let r;
 try{if(role=='student')r=await loginStudent(v('f1'),v('f2'),v('f3'),v('f4'));else if(role=='teacher')r=await loginTeacher(v('f1'),v('f2'),v('f4'),v('f3'));else r=prev?await parentPrev(v('f1'),v('f3')):await parentNew(v('f0'),v('f1'),v('f4'),v('f5'),v('f3'))}catch(e){r={err:'حدث خطأ، حاول مرة ثانية'}}
 if(r.err){$('#err').textContent=r.err;b.textContent='دخول';b.disabled=false;return}A=r.acc;localStorage.setItem('af_acc',JSON.stringify(A));await boot()}
async function boot(){route=['tab','home'];tabIdx=0;render();await Promise.all([loadSchool(),loadRecs(),loadPlans()]);if(A)render();Watch.start();setInterval(async()=>{if(A&&await loadRecs()&&isTab()&&['home','grades','absence','plans'].includes(route[1]))render()},60000)}
(async()=>{document.body.classList.toggle('dark',dark);try{A=JSON.parse(localStorage.getItem('af_acc')||'null')}catch(e){}try{SCHOOL=JSON.parse(localStorage.getItem('af_school')||'null')}catch(e){}if(A)boot();else{renderLogin();loadSchool()}if('serviceWorker' in navigator)navigator.serviceWorker.register('sw.js').catch(()=>{})})();

/* ===== القنوات والملازم ===== */
function chanP(){const id=route[2];const c=RECS.find(r=>r.k=='ch'&&String(r.id)==String(id));const posts=RECS.filter(r=>r.k=='cp'&&String(r.ch)==String(id)).sort((a,b)=>b.ts-a.ts);
 return head(c?c.cn:'القناة',c?[c.on,c.sj].filter(Boolean).join(' · '):'',true)+(posts.length?posts.map(p=>`<div class="card">${p.img&&(String(p.img).startsWith('data:image')||String(p.img).startsWith('http'))?`<img src="${esc(p.img)}" onclick="viewImg(this.src)" style="width:100%;border-radius:16px;margin-bottom:8px">`:''}<div style="white-space:pre-wrap;font-weight:600">${esc(p.t||'')}</div><div class="m3" style="margin-top:6px">${fmtDate(p.ts)}</div></div>`).join(''):empty('لا توجد منشورات بعد'))}
let HD=null;
function handoutsP(){if(HD===null){HD=[];G('handouts','',30000).then(o=>{HD=Object.values(o||{}).filter(x=>x&&x.id).sort((a,b)=>(b.upd||0)-(a.upd||0));if(route[1]=='handouts')render()})}
 return head('الملازم','ملازم المدرّسين',!isTab())+(HD.length?HD.map(h=>`<div class="card tap" onclick="openHd('${esc(h.id)}',this)"><div class="row">${h.cover&&String(h.cover).length>20?`<img src="${esc(h.cover)}" style="width:54px;height:72px;object-fit:cover;border-radius:10px">`:bdg('file',1)}<div class="grow"><div class="b">${esc(h.name)}</div><div class="m">${esc([h.teacher,h.cat].filter(Boolean).join(' · '))}</div><div class="m3">${h.pages?h.pages+' صفحة · ':''}${h.size?Math.round(h.size/1048576*10)/10+' ميغا':''}</div></div>${ic('chev','chev')}</div></div>`).join(''):empty('جاري التحميل...'))}
async function openHd(id,el){const h=HD.find(x=>x.id==id);if(!h)return;const m=el.querySelector('.m3');const parts=[];const w=window.open('','_blank');
 for(let i=0;i<(h.chunks||0);i++){let s=null;for(let t=0;t<4&&!s;t++)s=await G('handout_files/'+id+'/c'+i,'',60000);if(!s){if(w)w.close();alert('تعذّر تنزيل الملزمة');return}const bin=atob(s);const u=new Uint8Array(bin.length);for(let j=0;j<bin.length;j++)u[j]=bin.charCodeAt(j);parts.push(u);if(m)m.textContent='جاري التنزيل '+Math.round((i+1)*100/h.chunks)+'%'}
 const url=URL.createObjectURL(new Blob(parts,{type:'application/pdf'}));if(w)w.location=url;else location.href=url;if(m)m.textContent='تم'}

/* ===== خيارات الرسالة: رد، نسخ، تعديل، حذف + إنشاء تصويت ===== */
const prev=m=>m.dl?'رسالة محذوفة':m.t?m.t.slice(0,120):m.o?'📊 '+(m.q||''):m.img?'📷 صورة':m.aud?'🎤 رسالة صوتية':m.md?'ملف':'رسالة';
function clearReply(){if(ROOM)ROOM.rp=null;const b=$('#rpbar');if(b)b.innerHTML=''}
function msgMenu(id){const m=ROOM&&ROOM.byId&&ROOM.byId[id];if(!m||m.dl)return;const me=String(m.u)==uidOf(A),staff=A.role=='admin'||A.role=='teacher';
 const it=(l,f,c)=>`<div class="list it" style="padding:14px;border-bottom:1px solid #0001;font-weight:800;${c?'color:#C0392B':''}" onclick="${f}">${l}</div>`;
 FS.open('خيارات الرسالة',it('↩ رد',`FS.close();replyTo('${id}')`)+(m.t?it('📋 نسخ النص',`FS.close();navigator.clipboard&&navigator.clipboard.writeText(ROOM.byId['${id}'].t)`):'')+(me&&!m.aud&&!m.o&&m.t?it('✏️ تعديل الرسالة',`FS.close();editMsg('${id}')`):'')+((me||staff)?it('🗑 حذف الرسالة',`FS.close();delMsg('${id}')`,1):''),null);const b=$('#fb');if(b)b.remove()}
function replyTo(id){const m=ROOM.byId[id];ROOM.rp={id:m.id,n:m.n,t:prev(m)};$('#rpbar').innerHTML=`<div class="banner" style="background:var(--field);color:var(--tx);border-radius:0"><span style="flex:1"><b style="color:var(--acc)">رد على ${String(m.u)==uidOf(A)?'رسالتك':esc(m.n)}</b><div class="m" style="font-size:12.5px">${esc(ROOM.rp.t)}</div></span><span onclick="clearReply()" style="padding:6px;font-weight:800">✕</span></div>`;$('#mi').focus()}
function editMsg(id){const m=ROOM.byId[id];FS.open('تعديل الرسالة',`<textarea id="fem" style="min-height:100px">${esc(m.t)}</textarea>`,async()=>{const t=FS.v('fem');if(!t)return FS.err('اكتب الرسالة');const b='chat/g'+okKey(ROOM.room)+'/m'+m.id;const ok=await PUT(b+'/t',t)&&await PUT(b+'/ed',1);ROOM.sig='';pollRoom();return ok},'حفظ')}
function delMsg(id){const m=ROOM.byId[id];FS.open('حذف هذه الرسالة عند الجميع؟','',async()=>{const ok=await PUT('chat/g'+okKey(ROOM.room)+'/m'+m.id,{id:m.id,u:m.u,n:m.n,r:m.r,ts:m.ts,dl:(A.role=='admin'||A.role=='teacher')?2:1,dby:A.role});ROOM.sig='';pollRoom();return ok},'حذف')}
function pollForm(){FS.open('تصويت جديد',`<input id="pq" placeholder="السؤال"><input class="po" placeholder="الخيار 1" style="margin-top:8px"><input class="po" placeholder="الخيار 2" style="margin-top:8px"><input class="po" placeholder="الخيار 3 (اختياري)" style="margin-top:8px"><input class="po" placeholder="الخيار 4 (اختياري)" style="margin-top:8px">`,async()=>{const q=FS.v('pq'),o=[...document.querySelectorAll('.po')].map(x=>x.value.trim()).filter(Boolean);if(!q||o.length<2)return FS.err('اكتب السؤال وخيارين على الأقل');await sendRaw({q,o:o.map(t=>({t}))});return true},'إرسال التصويت')}
