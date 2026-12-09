/* رصد درجات الصف كله + تسجيل غياب الصف بلمسة (نفس الأندرويد) */
const CS={g:'',names:[],extra:[],vals:{},ab:[],d:'الأحد'};
const csGrades=()=>teacherGrades(A);
function csStu(g){return stuList().filter(x=>gradeEq(x.grade,g)).map(x=>x.name).sort((a,b)=>a.localeCompare(b,'ar'))}
function csInit(){const gs=csGrades();CS.g=gs.includes(String(A.grade||'').slice(0,1))?String(A.grade).slice(0,1):gs[0];CS.extra=[];CS.vals={};CS.ab=[];CS.d=['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس'].includes(todayName())?todayName():'الأحد'}
const csChips=f=>`<div class="chips">${csGrades().map(x=>`<button class="pill ${x==CS.g?'on':''}" onclick="CS.g='${x}';CS.vals={};CS.extra=[];CS.ab=[];${f}()">${gradeName(x)}</button>`).join('')}</div>`;
function gradeSheet(){csInit();gsDraw(true)}
function gsDraw(first){const names=[...csStu(CS.g),...CS.extra.filter(n=>!csStu(CS.g).includes(n))];const filled=names.filter(n=>String(CS.vals[n]||'').trim()).length;
 const exv=first?'':FS.v('gex');
 const body=csChips('gsDraw')+`<input id="gex" placeholder="نوع الامتحان (مثلاً: الشهر الأول)" value="${esc(exv)}"><div class="m" style="margin:8px 4px">${names.length?names.length+' طالب · اكتب درجة كل طالب (الفارغ ما ينشر)':'لا يوجد طلاب بهذا الصف'}</div>
 <div style="border-radius:18px;background:var(--field);padding:4px 0">${names.map((n,i)=>`<div class="row" style="padding:6px 12px"><span class="m" style="width:24px">${i+1}</span><div class="grow b" style="font-size:14.5px">${esc(n)}</div><input inputmode="decimal" style="width:86px;text-align:center;font-weight:800;color:var(--acc)" placeholder="—" value="${esc(CS.vals[n]||'')}" oninput="CS.vals[${JSON.stringify(n).replace(/"/g,'&quot;')}]=this.value.replace(/[^0-9.٠-٩]/g,'');gsCnt()"></div>`).join('')}</div>
 <div class="b" style="margin:12px 4px 6px;color:var(--acc)">إضافة طالب غير موجود بالقائمة</div><div class="row" style="gap:8px"><input id="gan" placeholder="اسم الطالب" class="grow"><input id="gav" inputmode="decimal" placeholder="—" style="width:86px;text-align:center"><button class="pill" onclick="gsAdd()">＋</button></div>`;
 FS.open('رصد الدرجات · '+(A.subject||''),body,gsSave,'نشر الدرجات ('+filled+')');}
function gsCnt(){const names=[...csStu(CS.g),...CS.extra];const n=names.filter(x=>String(CS.vals[x]||'').trim()).length;const b=$('#fb');if(b)b.textContent='نشر الدرجات ('+n+')'}
function gsAdd(){const n=FS.v('gan'),v=FS.v('gav');if(!n||!v){$('#fe').textContent='اكتب اسم الطالب ودرجته';return}if(!CS.extra.includes(n))CS.extra.push(n);CS.vals[n]=v;gsDrawKeep()}
function gsDrawKeep(){const ex=FS.v('gex');gsDraw(false);const e=$('#gex');if(e)e.value=ex}
async function gsSave(){const names=[...csStu(CS.g),...CS.extra];const list=names.filter(n=>String(CS.vals[n]||'').trim());if(!list.length){FS.err('اكتب درجة طالب واحد على الأقل');return null}
 const ex=FS.v('gex'),base=Date.now();let ok=true;for(let i=0;i<list.length;i++){const id=base+i;const r={id,k:'g',gr:CS.g,n:list[i],s:A.subject||'',v:String(CS.vals[list[i]]).trim(),nt:'',ex,ts:id,by:A.name};if(!(await FS.publish(r)))ok=false}
 if(!ok){FS.err('بعض الدرجات ما انحفظت، تأكد من الإنترنت');return null}return true}
function rollCall(){csInit();rcDraw()}
function rcDraw(){const names=csStu(CS.g);const days=['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس'];
 const body=csChips('rcDraw')+`<div class="chips">${days.map(x=>`<button class="pill ${x==CS.d?'on':''}" onclick="CS.d='${x}';rcDraw()">${x}</button>`).join('')}</div>
 <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin:8px 0"><div class="card" style="margin:0;text-align:center"><div style="font-size:22px;font-weight:800;color:#2E9E62">${names.length-CS.ab.length}</div><div class="m">حاضر</div></div><div class="card" style="margin:0;text-align:center"><div style="font-size:22px;font-weight:800;color:#D03A2E">${CS.ab.length}</div><div class="m">غائب</div></div></div>
 <button class="pill" style="width:100%;color:#2E9E62" onclick="CS.ab=[];rcDraw()">الكل حاضر</button>
 <div style="border-radius:18px;background:var(--field);margin-top:8px">${names.map((n,i)=>{const ab=CS.ab.includes(n);return `<div class="row" style="padding:7px 12px;${ab?'background:#D03A2E12':''}"><span class="m" style="width:24px">${i+1}</span><div class="grow b" style="font-size:14.5px">${esc(n)}</div><button class="pill" style="${!ab?'background:#2E9E62;color:#fff':''}" onclick="rcSet(${i},0)">حاضر</button><button class="pill" style="margin-right:6px;${ab?'background:#D03A2E;color:#fff':''}" onclick="rcSet(${i},1)">غائب</button></div>`}).join('')}</div>`;
 FS.open('تسجيل الغياب · '+(A.subject||''),body,rcSave,CS.ab.length?'حفظ الغياب ('+CS.ab.length+' غائب)':'الكل حاضر · لا يوجد غياب')}
function rcSet(i,a){const n=csStu(CS.g)[i];CS.ab=CS.ab.filter(x=>x!=n);if(a)CS.ab.push(n);rcDraw()}
async function rcSave(){if(!CS.ab.length)return true;const base=Date.now();let ok=true;for(let i=0;i<CS.ab.length;i++){const id=base+i;const r={id,k:'a',gr:CS.g,n:CS.ab[i],d:CS.d,ts:id,by:A.name};if(!(await FS.publish(r)))ok=false}
 if(!ok){FS.err('بعض السجلات ما انحفظت، تأكد من الإنترنت');return null}return true}
