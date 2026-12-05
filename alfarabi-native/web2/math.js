/* محلل رياضيات برمجي (بدون ذكاء صناعي) — نفس منطق تطبيق الأندرويد: كسور دقيقة، فك وتبسيط، معادلات، أنظمة */
const BI=BigInt;const gcd=(a,b)=>{a=a<0n?-a:a;b=b<0n?-b:b;while(b){[a,b]=[b,a%b]}return a};
class Fr{constructor(n,d=1n){if(d==0n)throw new ME('قسمة على صفر');if(d<0n){n=-n;d=-d}const g=gcd(n,d);if(g>1n){n/=g;d/=g}this.n=n;this.d=d}
 static p(s){try{if(s.includes('.')){const[a,b]=s.split('.');return new Fr(BI((a||'0')+b),10n**BI(b.length))}return new Fr(BI(s))}catch(e){return null}}
 add(o){return new Fr(this.n*o.d+o.n*this.d,this.d*o.d)}sub(o){return new Fr(this.n*o.d-o.n*this.d,this.d*o.d)}mul(o){return new Fr(this.n*o.n,this.d*o.d)}div(o){return new Fr(this.n*o.d,this.d*o.n)}neg(){return new Fr(-this.n,this.d)}
 z(){return this.n==0n}int(){return this.d==1n}lt(o){return this.n*o.d<o.n*this.d}eq(o){return this.n==o.n&&this.d==o.d}val(){return Number(this.n)/Number(this.d)}
 pw(e){let r=new Fr(1n);for(let i=0;i<e;i++)r=r.mul(this);return r}
 str(){return this.int()?this.n.toString():this.n+'/'+this.d}dec(){return String(+this.val().toFixed(6))}}
class ME extends Error{}
const F1=new Fr(1n),F0=new Fr(0n);
const mkey=m=>Object.keys(m).sort().map(k=>k+m[k]).join('');
class MP{constructor(t){this.t=t}// t: Map key-> {m:{x:2},c:Fr}
 static c(f){const t=new Map();if(!f.z())t.set('',{m:{},c:f});return new MP(t)}static v(ch){const t=new Map();t.set(ch+'1',{m:{[ch]:1},c:F1});return new MP(t)}
 add(o){const t=new Map(this.t);for(const[k,v]of o.t){const e=t.get(k);const s=e?e.c.add(v.c):v.c;if(s.z())t.delete(k);else t.set(k,{m:v.m,c:s})}return new MP(t)}
 neg(){const t=new Map();for(const[k,v]of this.t)t.set(k,{m:v.m,c:v.c.neg()});return new MP(t)}sub(o){return this.add(o.neg())}
 mul(o){const t=new Map();for(const a of this.t.values())for(const b of o.t.values()){const m={...a.m};for(const c in b.m)m[c]=(m[c]||0)+b.m[c];const k=mkey(m);const e=t.get(k);const s=(e?e.c:F0).add(a.c.mul(b.c));if(s.z())t.delete(k);else t.set(k,{m,c:s})}return new MP(t)}
 pow(e){let r=MP.c(F1);for(let i=0;i<e;i++)r=r.mul(this);return r}
 isC(){return[...this.t.values()].every(v=>!Object.keys(v.m).length)}cv(){const e=this.t.get('');return e?e.c:F0}
 vars(){const s=new Set();for(const v of this.t.values())for(const c in v.m)s.add(c);return[...s]}
 degIn(ch){let d=0;for(const v of this.t.values())d=Math.max(d,v.m[ch]||0);return d}
 uni(ch){const m={};for(const v of this.t.values()){const ks=Object.keys(v.m);if(ks.some(k=>k!=ch))return null;const e=v.m[ch]||0;m[e]=(m[e]||F0).add(v.c)}return m}}
class Parser{constructor(s){this.s=s;this.i=0}
 pk(){return this.i<this.s.length?this.s[this.i]:'\0'}fail(m){throw new ME(m)}
 parse(){const r=this.expr();if(this.i<this.s.length)this.fail('رمز غير مفهوم: «'+this.s[this.i]+'»');return r}
 expr(){let r=this.term();for(;;){const c=this.pk();if(c=='+'){this.i++;r=r.add(this.term())}else if(c=='-'){this.i++;r=r.sub(this.term())}else break}return r}
 term(){let r=this.unary();for(;;){const c=this.pk();if(c=='*'){this.i++;r=r.mul(this.unary())}else if(c=='/'){this.i++;const d=this.unary();if(!d.isC()||d.cv().z())this.fail('القسمة على متغير أو صفر غير مدعومة');r=r.mul(MP.c(F1.div(d.cv())))}else if(c=='('||/[A-Za-z؀-ۿ]/.test(c)||/[0-9.]/.test(c)||c=='√')r=r.mul(this.unary());else break}return r}
 unary(){const c=this.pk();if(c=='-'){this.i++;return this.unary().neg()}if(c=='+'){this.i++;return this.unary()}return this.power()}
 power(){const b=this.atom();if(this.pk()=='^'){this.i++;let neg=false;if(this.pk()=='-'){neg=true;this.i++}const e=this.atom();if(!e.isC()||!e.cv().int())this.fail('الأس لازم يكون عدداً صحيحاً');let n=Number(e.cv().n);if(n>12||(n<0))this.fail('الأس غير مدعوم');if(neg)this.fail('الأس السالب غير مدعوم');return b.pow(n)}return b}
 atom(){const c=this.pk();if(c=='('){this.i++;const r=this.expr();if(this.pk()!=')')this.fail('قوس ناقص');this.i++;return r}
  if(c=='√'){this.i++;let a;if(this.pk()=='('){this.i++;a=this.expr();if(this.pk()!=')')this.fail('قوس ناقص');this.i++}else a=this.atom();if(!a.isC())this.fail('الجذر لمتغير غير مدعوم');const f=a.cv();const sn=isq(f.n),sd=isq(f.d);if(f.n<0n||sn==null||sd==null)this.fail('الجذر ما يطلع عدد نسبي: '+f.dec());return MP.c(new Fr(sn,sd))}
  if(/[0-9.]/.test(c)){const st=this.i;while(this.i<this.s.length&&/[0-9.]/.test(this.s[this.i]))this.i++;const f=Fr.p(this.s.slice(st,this.i));if(!f)this.fail('رقم غير صحيح');return MP.c(f)}
  if(/[A-Za-z؀-ۿ]/.test(c)){this.i++;return MP.v(c)}
  this.fail(c=='\0'?'العبارة ناقصة':'رمز غير مفهوم: «'+c+'»')}}
function isq(n){if(n<0n)return null;if(n<2n)return n;let x=BI(Math.floor(Math.sqrt(Number(n))));while(x*x>n)x--;while((x+1n)*(x+1n)<=n)x++;return x*x==n?x:null}
const Mth={
 norm(src){let s=src;'٠١٢٣٤٥٦٧٨٩'.split('').forEach((c,i)=>{s=s.split(c).join(String(i))});s=s.replace(/²/g,'^2').replace(/³/g,'^3').replace(/[×·]/g,'*').replace(/÷/g,'/').replace(/[−–—]/g,'-').replace(/٫/g,'.').replace(/[{[]/g,'(').replace(/[}\]]/g,')').replace(/(\d)\s*[xX]\s*(\d)/g,'$1*$2');return s.replace(/\s+/g,'')},
 parse(e){return new Parser(e).parse()},
 fp(p){if(!p.t.size)return'0';const it=[...p.t.values()].sort((a,b)=>Object.values(b.m).reduce((x,y)=>x+y,0)-Object.values(a.m).reduce((x,y)=>x+y,0)||Object.keys(a.m).join('').localeCompare(Object.keys(b.m).join('')));let sb='';it.forEach((v,i)=>{const neg=v.c.lt(F0),a=neg?v.c.neg():v.c;if(i==0){if(neg)sb+='-'}else sb+=neg?' - ':' + ';const mon=Object.keys(v.m).sort().map(c=>v.m[c]==1?c:c+'^'+v.m[c]).join('');const at=a.int()?a.str():'('+a.str()+')';if(!mon)sb+=at;else{if(!a.eq(F1))sb+=at;sb+=mon}});return sb},
 num(f){return f.int()?f.str():f.str()+' (≈ '+f.dec()+')'},
 solve(text){const lines=text.split(/[\n;،,]/).map(s=>s.trim()).filter(Boolean);if(!lines.length)return'اكتب أو حدّد معادلة أو عملية حسابية.';
  try{const eqs=lines.filter(l=>(l.match(/=/g)||[]).length==1);if(eqs.length>=2&&eqs.length==lines.length)return this.system(eqs);return lines.map(l=>this.one(l)).join('\n\n──────\n\n')}
  catch(e){if(e instanceof ME)return'ما قدرت أحلها: '+e.message+'\nتأكد من كتابة المعادلة بالحقل (مثال: 2x + 5 = 11)';return'ما قدرت أحلها، تأكد من كتابة المعادلة بالحقل.'}},
 one(line){const s=this.norm(line);if((s.match(/=/g)||[]).length>1)throw new ME('أكثر من علامة يساوي');
  if(s.includes('=')){const[l,r]=s.split('=');if(!l||!r)throw new ME('طرف المعادلة ناقص');const L=this.parse(l),R=this.parse(r),P=L.sub(R),vs=P.vars();let sb='المعادلة: '+this.fp(L)+' = '+this.fp(R)+'\n';
   if(!vs.length)return sb+(P.cv().z()?'الطرفان متساويان دائماً ✓':'الطرفان غير متساويين، المعادلة خطأ');if(vs.length>1)throw new ME('أكثر من مجهول: اكتب معادلتين أو أكثر بأسطر منفصلة لحل نظام');
   const x=vs[0],c=P.uni(x);if(!c)throw new ME('صيغة غير مدعومة');const deg=Math.max(...Object.keys(c).map(Number));sb+='ننقل كل شي لطرف واحد: '+this.fp(P)+' = 0\n';return sb+this.uni(x,c,deg)}
  const P=this.parse(s);return P.isC()?'العملية: '+line.trim()+'\nالناتج = '+this.num(P.cv()):'العبارة بعد التبسيط والفك:\n'+this.fp(P)},
 uni(x,c,deg){const co=i=>c[i]||F0;if(deg==0)return'لا يوجد مجهول: '+(co(0).z()?'المعادلة صحيحة لكل قيمة':'المعادلة مستحيلة (لا يوجد حل)');
  if(deg==1){const a=co(1),b=co(0);let sb=this.fp(MP.v(x).mul(MP.c(a)))+' = '+b.neg().str()+'\n';if(!a.eq(F1))sb+='نقسم الطرفين على '+a.str()+'\n';return sb+x+' = '+this.num(b.neg().div(a))}
  if(deg==2)return this.quad(x,co(2),co(1),co(0));
  const cs=[];for(let i=0;i<=deg;i++)cs.push(co(i));const roots=this.rr(cs);if(!roots.length)throw new ME('معادلة من الدرجة '+deg+' بدون جذور نسبية، غير مدعومة');
  let sb='نجرّب الجذور النسبية ونقسّم (القسمة التركيبية)\n',cur=cs.slice();const found=[];for(const r of roots){while(cur.length>1&&this.ev(cur,r).z()){found.push(r);cur=this.syn(cur,r)}}
  sb+='الجذور النسبية: '+found.map(r=>x+' = '+this.num(r)).join('، ');if(cur.length==3)sb+='\nالباقي معادلة تربيعية:\n'+this.quad(x,cur[2],cur[1],cur[0]);else if(cur.length>3)sb+='\nيبقى جزء من الدرجة '+(cur.length-1)+' بدون جذور نسبية';return sb},
 ev(cs,r){let s=F0;for(let i=cs.length-1;i>=0;i--)s=s.mul(r).add(cs[i]);return s},
 syn(cs,r){const hi=cs.slice().reverse(),out=[];let acc=F0;hi.forEach((v,i)=>{acc=acc.mul(r).add(v);if(i<hi.length-1)out.push(acc)});return out.reverse()},
 rr(cs){let lcm=1n;for(const f of cs)lcm=lcm*f.d/gcd(lcm,f.d);const ints=cs.map(f=>f.mul(new Fr(lcm)).n);let k=0;while(k<ints.length&&ints[k]==0n)k++;const out=[];if(k>0)out.push(F0);const ab=v=>v<0n?-v:v;const a0=ab(ints[k]),an=ab(ints[ints.length-1]);if(a0>10n**12n||an>10n**12n)return out;
  const divs=n=>{const l=new Set();const nn=Number(n);for(let i=1;i*i<=nn;i++)if(nn%i==0){l.add(i);l.add(nn/i)}return[...l]};
  for(const p of divs(a0))for(const q of divs(an))for(const sg of[1,-1]){const r=new Fr(BI(p*sg),BI(q));if(this.ev(cs,r).z()&&!out.some(o=>o.eq(r)))out.push(r)}return out},
 quad(x,a,b,c){let sb='نستخدم القانون العام: a = '+a.str()+' ، b = '+b.str()+' ، c = '+c.str()+'\n';const D=b.mul(b).sub(new Fr(4n).mul(a).mul(c));sb+='المميّز Δ = b² − 4ac = '+D.str()+'\n';if(D.lt(F0))return sb+'Δ سالب، لا يوجد حل حقيقي';
  const sn=isq(D.n),sd=isq(D.d);if(sn!=null&&sd!=null){const sq=new Fr(sn,sd),x1=sq.sub(b).div(new Fr(2n).mul(a)),x2=b.neg().sub(sq).div(new Fr(2n).mul(a));return x1.eq(x2)?sb+'Δ = 0 ← حل واحد مكرر:\n'+x+' = '+this.num(x1):sb+'√Δ = '+sq.str()+'\n'+x+'₁ = (−b + √Δ) / 2a = '+this.num(x1)+'\n'+x+'₂ = (−b − √Δ) / 2a = '+this.num(x2)}
  const s=Math.sqrt(D.val()),av=a.val(),bv=b.val(),f=v=>String(+v.toFixed(5));return sb+'√Δ ليس عدداً نسبياً (≈ '+f(s)+')\n'+x+'₁ ≈ '+f((-bv+s)/(2*av))+'\n'+x+'₂ ≈ '+f((-bv-s)/(2*av))},
 system(eqs){const ps=eqs.map(e=>{const[l,r]=this.norm(e).split('=');return this.parse(l).sub(this.parse(r))});const vars=[...new Set(ps.flatMap(p=>p.vars()))].sort();if(!vars.length)throw new ME('لا يوجد مجهول');if(ps.length!=vars.length)throw new ME('عدد المعادلات ('+ps.length+') لازم يساوي عدد المجهولات ('+vars.length+')');
  const m=ps.map(p=>{for(const v of p.t.values())if(Object.values(v.m).reduce((a,b)=>a+b,0)>1)throw new ME('النظام لازم يكون خطياً');const g=k=>p.t.get(k);return[...vars.map(v=>{const e=g(v+'1');return e?e.c:F0}),(g('')?g('').c:F0).neg()]});
  const n=vars.length;for(let col=0;col<n;col++){let piv=-1;for(let r=col;r<n;r++)if(!m[r][col].z()){piv=r;break}if(piv<0)throw new ME('النظام ما له حل وحيد');[m[piv],m[col]]=[m[col],m[piv]];const pv=m[col][col];for(let j=0;j<=n;j++)m[col][j]=m[col][j].div(pv);for(let r=0;r<n;r++)if(r!=col&&!m[r][col].z()){const f=m[r][col];for(let j=0;j<=n;j++)m[r][j]=m[r][j].sub(f.mul(m[col][j]))}}
  return'نظام من '+ps.length+' معادلات خطية، نحله بالحذف (غاوس):\n'+vars.map((v,i)=>v+' = '+this.num(m[i][n])).join('\n')},
 clean(raw){const out=[];for(const ln of raw.split('\n')){let s=ln.trim().replace(/^\(?[0-9a-zA-Z][\).:]\s+/,'');s=s.replace(/[™⌃ˆ]/g,'^').replace(/X/g,'x').replace(/[A-Za-z]{2,}[:.,]?/g,' ').replace(/\s+/g,' ').trim();const hm=/\d/.test(s)&&/[+\-*\/=^()×÷a-zA-Z]/.test(s);if(hm)out.push(s)}return out.join('\n')}};
if(typeof module!='undefined')module.exports=Mth;
