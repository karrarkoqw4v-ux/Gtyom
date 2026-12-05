/* الدرس المباشر (نسخة الويب): نفس مسارات القاعدة gcall/<غرفة>/c<cid>/{p,s,x} مع تطبيق الأندرويد */
const Live={on:false,room:'',cid:0,host:false,peers:{},msgs:[],seenSig:{},seenMsg:{},beats:{},stream:null,mic:false,cam:false,hand:false,t0:0,gallery:true,timer:null,poll:null,watchT:null,sheet:'',min:false,
 path(){return 'gcall/'+okKey(this.room)+'/c'+this.cid},
 watch(room){clearInterval(this.watchT);const f=async()=>{if(this.on||route[0]!='room'||!ROOM||ROOM.room!=room){const b=$('#lvbn');if(b&&this.on&&this.room==room&&this.min)b.innerHTML=`<div class="banner" onclick="Live.show()">${ic('video')}الدرس المباشر جارٍ — اضغط للرجوع</div>`;else if(b)b.innerHTML='';return}
   const cu=await G('gcall/'+okKey(room)+'/cur');let show=null;if(cu&&!cu.end&&cu.cid){const ps=await G('gcall/'+okKey(room)+'/c'+cu.cid+'/p');const now=Date.now();if(ps&&Object.values(ps).some(p=>p&&p.t>now-45000))show=cu}
   const b=$('#lvbn');if(b)b.innerHTML=show?`<div class="banner" onclick='Live.join(${JSON.stringify(show)})'>${ic('video')}<span style="flex:1">درس مباشر جارٍ — اضغط للانضمام</span><span>انضمام</span></div>`:''};f();this.watchT=setInterval(f,5000)},
 async start(room){if(this.on)return;const cid=Date.now();await PUT('gcall/'+okKey(room)+'/cur',{cid,uid:uidOf(A),n:A.name,at:cid,end:0});
  const id=Date.now()*1000;await PUT('chat/g'+okKey(room)+'/m'+id,{id,u:uidOf(A),n:A.name,c:'gcr',cid,ts:Date.now()});this.enter(room,cid,true)},
 join(cu){if(this.on){this.show();return}this.enter(ROOM.room,cu.cid,String(cu.uid)==uidOf(A))},
 async enter(room,cid,host){this.room=room;this.cid=cid;this.host=host;this.on=true;this.min=false;this.peers={};this.msgs=[];this.seenSig={};this.seenMsg={};this.beats={};this.mic=host;this.cam=false;this.hand=false;this.t0=Date.now();this.gallery=true;this.sheet='';
  let el=$('#live');if(!el){el=document.createElement('div');el.id='live';document.body.appendChild(el)}el.classList.add('on');this.draw();
  try{this.stream=await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:true,noiseSuppression:true,autoGainControl:true}})}catch(e){this.stream=null;this.err='تعذّر تشغيل الميكروفون: اسمح للموقع باستخدام الميكروفون'}
  if(this.stream)this.stream.getAudioTracks().forEach(t=>t.enabled=this.mic);
  this.publish();this.timer=setInterval(()=>{this.publish();this.draw(true)},4000);this.poll=setInterval(()=>this.tick(),1000);this.tick()},
 publish(){if(!this.on)return;PUT(this.path()+'/p/'+uidOf(A),{n:A.name,r:this.host?'t':'s',m:this.mic?0:1,v:this.cam?1:0,h:this.hand?1:0,t:{'.sv':'timestamp'}})},
 async tick(){if(!this.on)return;const n=await G(this.path());if(!this.on||!n)return;const now=Date.now(),me=uidOf(A),P=n.p||{},alive={};
  for(const u in P){if(u==me)continue;const o=P[u];if(!o)continue;const b=String(o.t);if(!this.beats[u]||this.beats[u][0]!=b)this.beats[u]=[b,now];if(now-this.beats[u][1]>25000)continue;alive[u]=1;
   const p=this.peers[u]||(this.peers[u]={uid:u,pc:null,ice:[],rs:false,stream:null,okAt:now});Object.assign(p,{name:o.n,teacher:o.r=='t',muted:o.m==1,video:o.v==1,hand:o.h==1});this.ensure(p)}
  for(const u in this.peers)if(!alive[u])this.close(u);
  const S=n.s||{};for(const id of Object.keys(S).sort()){const o=S[id];if(o&&o.to==me&&!this.seenSig[id]){this.seenSig[id]=1;PUT(this.path()+'/s/'+id,null);this.onSig(o)}}
  const X=n.x||{};for(const id of Object.keys(X).sort()){if(this.seenMsg[id])continue;this.seenMsg[id]=1;const m=X[id];if(m)this.msgs.push({id,u:m.u,n:m.n,t:m.m,ts:m.ts,teacher:!!(this.peers[m.u]&&this.peers[m.u].teacher)||String(m.u)==uidOf(A)&&this.host})}
  const g=await G('gcall/'+okKey(this.room)+'/cur');if(!this.host&&g&&(g.end==1||g.cid!=this.cid)){alert('انتهى الدرس المباشر');this.leave();return}
  this.draw()},
 ice(){return{iceServers:[{urls:['stun:stun.l.google.com:19302','stun:stun1.l.google.com:19302','stun:stun.cloudflare.com:3478']},{urls:['turn:openrelay.metered.ca:80','turn:openrelay.metered.ca:443','turn:openrelay.metered.ca:443?transport=tcp','turns:openrelay.metered.ca:443?transport=tcp'],username:'openrelayproject',credential:'openrelayproject'}],bundlePolicy:'max-bundle'}},
 ensure(p){if(p.pc)return;const pc=new RTCPeerConnection(this.ice());p.pc=pc;p.stream=new MediaStream();
  if(this.stream)this.stream.getTracks().forEach(t=>pc.addTrack(t,this.stream));
  pc.ontrack=e=>{p.stream.addTrack(e.track);p.rev=(p.rev||0)+1;this.draw(true)};
  pc.onicecandidate=e=>{if(e.candidate)this.sig(p.uid,'i',e.candidate.toJSON())};
  pc.onconnectionstatechange=()=>{p.conn=pc.connectionState;if(pc.connectionState=='connected')p.okAt=Date.now();if(pc.connectionState=='failed'&&uidOf(A)<p.uid)this.offer(p)};
  if(uidOf(A)<p.uid)this.offer(p)},
 async offer(p){try{const o=await p.pc.createOffer();await p.pc.setLocalDescription(o);this.sig(p.uid,'o',p.pc.localDescription.toJSON())}catch(e){}},
 sig(to,k,d){PUT(this.path()+'/s/'+Date.now()+'_'+Math.floor(Math.random()*99999),{f:uidOf(A),to,k,d:JSON.stringify(d)})},
 async onSig(o){const from=o.f,k=o.k;let d={};try{d=JSON.parse(o.d)}catch(e){}
  if(k=='r'){const p=this.peers[from];if(p&&p.pc)this.offer(p);return}
  if(k=='m'){const t=this.peers[from];if(t&&t.teacher&&this.mic){this.setMic(false)}return}
  const p=this.peers[from]||(this.peers[from]={uid:from,pc:null,ice:[],rs:false,stream:null,okAt:Date.now()});this.ensure(p);const pc=p.pc;if(!pc)return;
  try{if(k=='o'){await pc.setRemoteDescription(d);p.rs=true;for(const c of p.ice)await pc.addIceCandidate(c).catch(()=>{});p.ice=[];const a=await pc.createAnswer();await pc.setLocalDescription(a);this.sig(from,'a',pc.localDescription.toJSON())}
   else if(k=='a'){await pc.setRemoteDescription(d);p.rs=true;for(const c of p.ice)await pc.addIceCandidate(c).catch(()=>{});p.ice=[]}
   else if(k=='i'){if(p.rs)await pc.addIceCandidate(d).catch(()=>{});else p.ice.push(d)}}catch(e){}},
 close(u){const p=this.peers[u];if(!p)return;try{p.pc&&p.pc.close()}catch(e){}delete this.peers[u]},
 setMic(on){this.mic=on;if(this.stream)this.stream.getAudioTracks().forEach(t=>t.enabled=on);this.publish();this.draw()},
 async toggleCam(){if(this.cam){this.camStream&&this.camStream.getTracks().forEach(t=>t.stop());this.cam=false;for(const u in this.peers){const s=this.peers[u].pc&&this.peers[u].pc.getSenders().find(s=>s.track&&s.track.kind=='video');if(s)s.replaceTrack(null)}this.publish();this.draw();return}
  try{this.camStream=await navigator.mediaDevices.getUserMedia({video:{width:{ideal:640},height:{ideal:480},facingMode:'user'}});const vt=this.camStream.getVideoTracks()[0];this.cam=true;
   for(const u in this.peers){const p=this.peers[u];const s=p.pc.getSenders().find(s=>s.track&&s.track.kind=='video'||s.vt);if(s&&s.replaceTrack){await s.replaceTrack(vt)}else{p.pc.addTrack(vt,this.camStream);if(uidOf(A)<u)this.offer(p);else this.sig(u,'r',{})}}
   this.publish();this.draw()}catch(e){alert('تعذّر تشغيل الكاميرا: اسمح للموقع باستخدامها')}},
 toggleHand(){this.hand=!this.hand;this.publish();this.draw()},
 chat(t){t=(t||'').trim();if(!t)return;const id=Date.now()+'_'+Math.floor(Math.random()*999);this.seenMsg[id]=1;this.msgs.push({id,u:uidOf(A),n:A.name,t,ts:Date.now(),teacher:this.host});PUT(this.path()+'/x/'+id,{u:uidOf(A),n:A.name,m:t,ts:Date.now()});this.draw()},
 mute(u){this.sig(u,'m',{})},muteAll(){Object.values(this.peers).filter(p=>!p.teacher).forEach(p=>this.mute(p.uid))},
 show(){this.min=false;$('#live')&&$('#live').classList.add('on');this.draw()},
 hide(){this.min=true;$('#live')&&$('#live').classList.remove('on');const b=$('#lvbn');if(b)b.innerHTML=`<div class="banner" onclick="Live.show()">${ic('video')}الدرس المباشر جارٍ — اضغط للرجوع</div>`},
 async leave(){const r=this.room,c=this.cid;this.on=false;clearInterval(this.timer);clearInterval(this.poll);for(const u in this.peers)this.close(u);this.stream&&this.stream.getTracks().forEach(t=>t.stop());this.camStream&&this.camStream.getTracks().forEach(t=>t.stop());this.stream=this.camStream=null;
  const el=$('#live');if(el){el.classList.remove('on');el.innerHTML=''}try{await PUT('gcall/'+okKey(r)+'/c'+c+'/p/'+uidOf(A),null)}catch(e){}const b=$('#lvbn');if(b)b.innerHTML=''},
 async endAll(){const r=this.room,c=this.cid;await PUT('gcall/'+okKey(r)+'/cur/end',1);const id=Date.now()*1000;await PUT('chat/g'+okKey(r)+'/m'+id,{id,u:uidOf(A),n:A.name,c:'gce',cid:c,ts:Date.now()});await PUT('gcall/'+okKey(r)+'/c'+c,null);this.leave()},
 tile(t){const v=t.video&&t.stream&&t.stream.getVideoTracks().length;return `<div class="tile ${t.teacher?'t':''}" data-u="${esc(t.uid)}">${v?`<video autoplay playsinline ${t.me?'muted style="transform:scaleX(-1)"':''}></video>`:`<div class="av"><b>${esc((t.name||'؟').trim()[0])}</b></div>`}<div class="nm">${t.muted?`<span style="color:#F0505A">${ic('micOff')}</span>`:''}${t.me?'أنت':esc(t.name||'')}${t.teacher?' · المدرّس':''}</div>${t.hand?'<div style="position:absolute;top:6px;left:6px;background:#E5B94A;border-radius:50%;width:28px;height:28px;display:flex;align-items:center;justify-content:center;color:#3a2a00">✋</div>':''}</div>`},
 tiles(){const me={uid:uidOf(A),name:A.name,teacher:this.host,muted:!this.mic,video:this.cam,hand:this.hand,me:true,stream:this.camStream};const ps=Object.values(this.peers).map(p=>({uid:p.uid,name:p.name,teacher:p.teacher,muted:p.muted,video:p.video,hand:p.hand,stream:p.stream}));return [me,...ps].sort((a,b)=>(b.teacher?1:0)-(a.teacher?1:0))},
 draw(soft){const el=$('#live');if(!el||!this.on)return;const tl=this.tiles();const mm=Math.floor((Date.now()-this.t0)/1000);const tm=String(Math.floor(mm/60)).padStart(2,'0')+':'+String(mm%60).padStart(2,'0');
  if(this.sheet&&soft&&this.sheet=='chat'&&document.activeElement&&document.activeElement.id=='lci')return;
  const cols=tl.length<=1?1:tl.length<=3?1:2;const gs=`grid-template-columns:repeat(${cols},1fr);grid-template-rows:repeat(${Math.ceil(tl.length/cols)},1fr)`;
  el.innerHTML=`<div class="lt"><span style="color:#F0505A">●</span><b style="color:#F0505A;font-size:12px">مباشر</b><div style="flex:1;min-width:0"><div class="b" style="font-size:15px">${esc(roomName(this.room))}</div><div class="m3" style="color:#fff9">${tm} · ${tl.length} مشارك</div></div><div class="pill" style="background:#fff2;color:#fff" onclick="Live.hide()">${ic('down')}</div></div>${this.err?`<div class="err center">${esc(this.err)}</div>`:''}
  <div class="stage" style="${gs}">${tl.map(t=>this.tile(t)).join('')}</div>
  <div class="lbar"><div class="lb" onclick="Live.setMic(!Live.mic)"><span class="${this.mic?'':'r'}">${ic(this.mic?'mic':'micOff')}</span>${this.mic?'كتم':'تشغيل'}</div><div class="lb" onclick="Live.toggleCam()"><span class="${this.cam?'':'r'}">${ic('video')}</span>${this.cam?'إيقاف':'كاميرا'}</div>${!this.host?`<div class="lb" onclick="Live.toggleHand()"><span class="${this.hand?'on':''}">${ic('hand')}</span>رفع يد</div>`:''}<div class="lb" onclick="Live.sheet='chat';Live.draw()"><span>${ic('chat')}</span>محادثة</div><div class="lb" onclick="Live.sheet='people';Live.draw()"><span>${ic('users')}</span>الحضور</div><div class="lb" onclick="Live.sheet='leave';Live.draw()"><span class="r">${ic('phone')}</span>خروج</div></div>
  ${this.sheet?this.sheetHtml(tl):''}`;
  el.querySelectorAll('.tile').forEach(d=>{const t=tl.find(x=>x.uid==d.dataset.u);const v=d.querySelector('video');if(v&&t&&t.stream){v.muted=true;v.srcObject=t.stream;v.play&&v.play().catch(()=>{})}});
  el.querySelectorAll('audio.ra').forEach(a=>a.remove());Object.values(this.peers).forEach(p=>{if(p.stream){const a=document.createElement('audio');a.className='ra';a.autoplay=true;a.srcObject=p.stream;a.setAttribute('playsinline','');el.appendChild(a);a.play&&a.play().catch(()=>{})}})},
 sheetHtml(tl){const s=this.sheet;let h='';
  if(s=='chat')h=`<div class="sheet cream"><div class="row"><div class="b grow" style="font-size:17px">محادثة الدرس</div><div onclick="Live.sheet='';Live.draw()">${ic('x')}</div></div><div style="max-height:36vh;overflow:auto;margin:10px 0" id="lcm">${this.msgs.map(m=>`<div style="margin:6px 0;text-align:${String(m.u)==uidOf(A)?'left':'right'}"><div class="m3">${esc(m.n)}${m.teacher?' · المدرّس':''}</div><span style="display:inline-block;background:${String(m.u)==uidOf(A)?'#FFE9A8':'#fff'};border-radius:14px;padding:6px 12px">${esc(m.t)}</span></div>`).join('')}</div>
   <div class="row" style="justify-content:space-around;margin-bottom:8px">${['👍','👏','😂','❤️','🙏','🔥'].map(e=>`<span style="background:#fff;border-radius:50%;padding:6px 8px;font-size:20px" onclick="Live.chat('${e}')">${e}</span>`).join('')}</div>
   <div class="row"><input id="lci" placeholder="اكتب رسالة…" style="margin:0;color:#2B2418" onkeydown="if(event.key=='Enter'){Live.chat(this.value);this.value=''}"><button class="send" style="background:#E5B94A;color:#3a2a00" onclick="const i=$('#lci');Live.chat(i.value);i.value=''">${ic('send')}</button></div></div>`;
  if(s=='people')h=`<div class="sheet"><div class="row"><div class="b grow" style="font-size:17px">الحضور (${tl.length})</div>${this.host?`<span class="pill" style="background:#F0505A;color:#fff" onclick="Live.muteAll()">كتم الجميع</span>`:''}<div onclick="Live.sheet='';Live.draw()">${ic('x')}</div></div>${tl.map(t=>`<div class="row" style="padding:8px 0;border-bottom:1px solid #fff2"><b class="grow">${esc(t.me?t.name+' (أنت)':t.name||'')}${t.teacher?'<span style="color:#E5B94A"> · المدرّس</span>':''}</b>${t.hand?'✋':''}<span style="color:${t.muted?'#F0505A':'#2DD4A0'}" ${this.host&&!t.me&&!t.muted?`onclick="Live.mute('${esc(t.uid)}')"`:''}>${ic(t.muted?'micOff':'mic')}</span></div>`).join('')}</div>`;
  if(s=='leave')h=`<div class="sheet">${this.host?`<button class="btn" style="background:#F0505A;margin-bottom:10px" onclick="Live.endAll()">إنهاء الدرس للجميع</button>`:''}<button class="btn g" style="color:#fff;margin-bottom:10px" onclick="Live.leave()">مغادرة الدرس</button><div class="center m3" style="padding:6px" onclick="Live.sheet='';Live.draw()">إلغاء</div></div>`;
  return `<div class="dim" onclick="Live.sheet='';Live.draw()"></div>`+h}};
