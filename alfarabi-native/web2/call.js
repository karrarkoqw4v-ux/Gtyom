/* المكالمات الخاصة (صوت + كاميرا اختيارية) — نفس إشارات تطبيق الأندرويد: chat/g<غرفة>/m<id> بالحقل c: cr/ca/cd/ce + co/cn/ci/cv */
const Call={st:'',room:'',cid:0,role:'',peer:'',peerUid:'',t0:0,muted:false,cam:false,rvid:false,pc:null,stream:null,cstream:null,rstream:null,ice:[],rs:false,done:{},timer:null,tick:null,seq:0,q:[],end:'',
 get active(){return !!this.st},
 ev(type,extra){const id=Date.now()*1000+(this.seq++%1000);return PUT('chat/g'+okKey(this.room)+'/m'+id,{id,u:uidOf(A),n:A.name,c:type,cid:this.cid,ts:Date.now(),...(extra||{})})},
 start(room,name,uid){if(this.active||Live.on)return;this.reset();Object.assign(this,{room,peer:name,peerUid:uid,cid:Date.now(),role:'out',st:'ring'});this.ev('cr');this.loop();this.draw();this.ringTone(true)},
 incoming(room,name,uid,cid){if(this.active||this.done['cr'+cid]||Live.on)return;this.done['cr'+cid]=1;this.reset();Object.assign(this,{room,peer:name,peerUid:uid,cid,role:'in',st:'ring'});this.loop();this.draw()},
 reset(){this.muted=false;this.cam=false;this.rvid=false;this.end='';this.ice=[];this.rs=false;this.q=[];this.t0=0},
 loop(){clearInterval(this.timer);const my=this.cid,st0=Date.now();this.timer=setInterval(async()=>{if(this.cid!=my||!this.active||this.st=='end'){clearInterval(this.timer);return}
   const o=await G('chat/g'+okKey(this.room),'?orderBy=%22%24key%22&limitToLast=40',8000);Object.values(o||{}).filter(x=>x&&x.cid==my&&String(x.u)!=uidOf(A)&&x.c).sort((a,b)=>a.id-b.id).forEach(e=>{if(!this.done[e.id]){this.done[e.id]=1;this.onEvent(e)}});
   if(this.st=='ring'&&Date.now()-st0>45000){if(this.role=='out')this.hang();else this.finish('مكالمة فائتة')}},700)},
 async accept(){if(this.st!='ring'||this.role!='in')return;this.st='conn';this.t0=Date.now();this.ev('ca');this.ringTone(false);await this.rtc('in');this.draw()},
 decline(){const r=this.room;this.ev('cd');this.finish('رفضت المكالمة')},
 hang(){if(!this.active)return;const d=this.t0?Math.floor((Date.now()-this.t0)/1000):0;this.ev('ce',{dur:d});this.finish(d?'انتهت المكالمة':'تم الإلغاء')},
 finish(why){this.ringTone(false);this.closeRtc();this.end=why;this.st='end';this.draw();setTimeout(()=>{if(this.st=='end')this.clear()},1600)},
 clear(){clearInterval(this.timer);clearInterval(this.tick);this.st='';this.room='';const e=$('#call');if(e)e.classList.remove('on')},
 onEvent(e){const t=e.c,d=e.d;if(t=='ca'&&this.role=='out'&&this.st=='ring'){this.st='conn';this.t0=Date.now();this.ringTone(false);this.rtc('out');this.draw()}
  else if(t=='cd'&&this.active&&this.st!='end')this.finish('رفض المكالمة');else if(t=='ce'&&this.active&&this.st!='end')this.finish('انتهت المكالمة');
  else if(t=='cv')this.rvid=d=='1';else if(t=='co'||t=='cn'||t=='ci')this.input(t,d)},
 sig(t,d){this.ev(t,{d:JSON.stringify(d)})},
 async rtc(role){try{this.stream=await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:true,noiseSuppression:true,autoGainControl:true}})}catch(e){this.hang();alert('اسمح للموقع باستخدام الميكروفون');return}
  const pc=this.pc=new RTCPeerConnection(Live.ice());this.rstream=new MediaStream();this.stream.getTracks().forEach(t=>{t.enabled=!this.muted;pc.addTrack(t,this.stream)});this.vtr=pc.addTransceiver('video',{direction:'sendrecv'});
  pc.ontrack=e=>{this.rstream.addTrack(e.track);if(e.track.kind=='video'){e.track.onunmute=()=>{this.rvid=true;this.draw()};e.track.onmute=()=>{this.rvid=false;this.draw()}}this.attach()};
  pc.onicecandidate=e=>{if(e.candidate)this.sig('ci',e.candidate.toJSON())};
  pc.onconnectionstatechange=()=>{if(pc.connectionState=='failed'&&this.st=='conn'){this.ev('ce',{dur:0});this.finish('تعذّر الاتصال الصوتي')}};
  if(role=='out'){const o=await pc.createOffer();await pc.setLocalDescription(o);this.sig('co',pc.localDescription.toJSON())}
  const q=this.q;this.q=[];for(const x of q)await this.input(x[0],x[1]);
  clearInterval(this.tick);this.tick=setInterval(()=>{if(this.st=='conn')this.draw(true)},1000)},
 async input(t,d){if(!this.pc){this.q.push([t,d]);return}let o;try{o=JSON.parse(d)}catch(e){return}const pc=this.pc;
  try{if(t=='co'){await pc.setRemoteDescription(o);this.rs=true;for(const c of this.ice)await pc.addIceCandidate(c).catch(()=>{});this.ice=[];const a=await pc.createAnswer();await pc.setLocalDescription(a);this.sig('cn',pc.localDescription.toJSON())}
   else if(t=='cn'){await pc.setRemoteDescription(o);this.rs=true;for(const c of this.ice)await pc.addIceCandidate(c).catch(()=>{});this.ice=[]}
   else if(t=='ci'){if(this.rs)await pc.addIceCandidate(o).catch(()=>{});else this.ice.push(o)}}catch(e){}},
 setMute(m){this.muted=m;this.stream&&this.stream.getAudioTracks().forEach(t=>t.enabled=!m);this.draw()},
 async toggleCam(){if(this.st!='conn')return;if(this.cam){this.cstream&&this.cstream.getTracks().forEach(t=>t.stop());this.cstream=null;this.cam=false;try{await this.vtr.sender.replaceTrack(null)}catch(e){}this.ev('cv',{d:'0'});this.draw();return}
  try{this.cstream=await navigator.mediaDevices.getUserMedia({video:{width:{ideal:480},height:{ideal:640},facingMode:'user'}});await this.vtr.sender.replaceTrack(this.cstream.getVideoTracks()[0]);this.cam=true;this.ev('cv',{d:'1'});this.draw()}catch(e){alert('اسمح للموقع باستخدام الكاميرا')}},
 closeRtc(){try{this.pc&&this.pc.close()}catch(e){}this.pc=null;this.stream&&this.stream.getTracks().forEach(t=>t.stop());this.cstream&&this.cstream.getTracks().forEach(t=>t.stop());this.stream=this.cstream=null;this.rstream=null},
 ringTone(on){clearInterval(this.rt);if(this.ac){try{this.ac.close()}catch(e){}this.ac=null}if(!on)return;try{const ac=this.ac=new (window.AudioContext||window.webkitAudioContext)();const beep=()=>{const o=ac.createOscillator(),g=ac.createGain();o.frequency.value=425;g.gain.value=.08;o.connect(g);g.connect(ac.destination);o.start();o.stop(ac.currentTime+1.1)};beep();this.rt=setInterval(beep,3000)}catch(e){}},
 attach(){const e=$('#call');if(!e)return;const a=e.querySelector('audio');if(a&&this.rstream){if(a.srcObject!==this.rstream)a.srcObject=this.rstream;a.play&&a.play().catch(()=>{})}const rv=e.querySelector('#rv');if(rv&&this.rstream){rv.muted=true;if(rv.srcObject!==this.rstream)rv.srcObject=this.rstream;rv.play&&rv.play().catch(()=>{})}const lv=e.querySelector('#lv');if(lv&&this.cstream){lv.srcObject=this.cstream;lv.play&&lv.play().catch(()=>{})}},
 draw(soft){let e=$('#call');if(!e){e=document.createElement('div');e.id='call';document.body.appendChild(e)}if(!this.active){e.classList.remove('on');return}e.classList.add('on');
  const s=this.t0?Math.floor((Date.now()-this.t0)/1000):0;const status=this.st=='ring'?(this.role=='in'?'مكالمة صوتية واردة...':'يرن...'):this.st=='conn'?(s?Math.floor(s/60)+':'+String(s%60).padStart(2,'0'):'جاري الاتصال...'):this.end;
  const vid=this.cam||this.rvid;const btn=(ic_,l,cls,fn)=>`<div class="cb" onclick="${fn}"><span class="${cls}">${ic(ic_)}</span>${l}</div>`;
  e.innerHTML=`<audio autoplay playsinline></audio><video id="rv" autoplay playsinline style="position:absolute;inset:0;width:100%;height:100%;object-fit:cover;display:${this.rvid?'block':'none'}"></video>${this.cam?'<video id="lv" autoplay playsinline muted style="position:absolute;top:70px;left:12px;width:96px;height:130px;object-fit:cover;border-radius:14px;transform:scaleX(-1);z-index:2;border:2px solid #fff6"></video>':''}
  <div class="cin"><div class="m3" style="color:#fff9;display:flex;gap:6px;align-items:center;justify-content:center">${ic('lock')}مكالمة صوتية · ثانوية الفارابي</div>${vid?'':'<div style="flex:.6"></div>'}
  ${vid?'':`<div class="cav ${this.st=='ring'?'pu':''}"><b>${esc((this.peer||'؟').trim()[0])}</b></div>`}<h1 class="t" style="color:#fff;font-size:28px;text-align:center;margin-top:20px">${esc(this.peer)}</h1><div class="center" style="color:${this.st=='end'?'#FF8A80':'#fffc'};font-weight:600;font-size:17px">${esc(status)}</div><div style="flex:1"></div>
  ${this.st=='ring'&&this.role=='in'?`<div class="crow">${btn('phone','رفض','rd','Call.decline()')}${btn('phone','رد','gn','Call.accept()')}</div>`:this.st!='end'?`<div class="crow bar">${btn('video',this.cam?'إيقاف الكاميرا':'كاميرا',this.cam?'wh':'','Call.toggleCam()')}${btn(this.muted?'micOff':'mic',this.muted?'إلغاء الكتم':'كتم',this.muted?'wh':'','Call.setMute(!Call.muted)')}${btn('phone','إنهاء','rd','Call.hang()')}</div>`:''}</div>`;
  this.attach()}};
/* ===== مراقب المكالمات الواردة (بدل خدمة الخلفية): كل 4 ثواني يفحص غرف المراسلة والدراسة الإلكترونية ===== */
const Watch={keys:[],last:0,run:false,cur:0,
 start(){if(this.run)return;this.run=true;const f=async()=>{if(!A||!this.run)return;try{await this.cycle()}catch(e){}setTimeout(f,4000)};setTimeout(f,2500)},
 async cycle(){const me=uidOf(A);if(Date.now()-this.last>25000){this.last=Date.now();const sh=await G('chat','?shallow=true',20000);const ks=Object.keys(sh||{}).filter(k=>k[0]=='g'&&k[1]=='d'&&!k.startsWith('gdsup_')&&k.slice(2).split('~').includes(me));const eg=(A.role=='student'?[A.grade]:A.role=='parent'?[A.grade]:stageGrades(A)).filter(Boolean).map(g=>'ge'+g);this.keys=[...ks.slice(0,30),...eg]}
  const now=Date.now();for(const k of this.keys){const o=await G('chat/'+k,'?orderBy=%22%24key%22&limitToLast=4',6000);if(!o)continue;const room=k.slice(1);
   for(const m of Object.values(o)){if(!m||!m.c)continue;const age=now-(m.ts||0);
    if(m.c=='cr'&&age<45000&&String(m.u)!=me)Call.incoming(room,m.n||'مكالمة',String(m.u),m.cid);
    if(m.c=='gcr'&&age<90000&&String(m.u)!=me)Live.ring(room,m.n||'المدرّس',String(m.u),m.cid);
    if(m.c=='gce'&&Live.ringing&&Live.ringing.cid==m.cid)Live.unring()}}}};
Live.ringing=null;
Live.ring=function(room,name,uid,cid){if(this.on||Call.active||this.ringing||this['seen'+cid])return;this['seen'+cid]=1;this.ringing={room,name,uid,cid};Call.ringTone(true);let e=$('#ringg');if(!e){e=document.createElement('div');e.id='ringg';document.body.appendChild(e)}
 e.className='on';e.innerHTML=`<div class="cin"><div class="m3" style="color:#fff9;display:flex;gap:6px;align-items:center;justify-content:center">${ic('lock')}اتصال إلكتروني مشفّر</div><div style="flex:.5"></div><div class="cav pu"><b>${esc((name||'؟').trim()[0])}</b></div><h1 class="t" style="color:#fff;font-size:28px;text-align:center;margin-top:20px">${esc(name)}</h1><div class="center" style="color:#fffd;font-weight:600">حصة مباشرة · ${esc(roomName(room))}</div><div class="center" style="color:#fff9;margin-top:14px">يتصل بك…</div><div style="flex:1"></div><div class="center m3" style="color:#fff9;margin-bottom:10px">اختر طريقة الانضمام</div>
 <div class="crow"><div class="cb" onclick="Live.unring()"><span class="rd">${ic('phone')}</span>رفض</div><div class="cb" onclick="Live.accept(false)"><span class="gn">${ic('phone')}</span>بالصوت</div><div class="cb" onclick="Live.accept(true)"><span class="gn">${ic('video')}</span>بالكاميرا</div></div></div>`;
 setTimeout(()=>{if(this.ringing&&this.ringing.cid==cid)this.unring()},90000)};
Live.unring=function(){this.ringing=null;Call.ringTone(false);const e=$('#ringg');if(e){e.className='';e.innerHTML=''}};
Live.accept=async function(v){const r=this.ringing;if(!r)return;this.unring();await this.enter(r.room,r.cid,false);if(v)this.toggleCam()};
