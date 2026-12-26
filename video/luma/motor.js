// Motor de desenho: utilidades, personagens articulados, potes e o Silêncio.
// Coordenadas de mundo: (0,0) = centro da tela 1080x1920.
const W=1080,H=1920,INK='#1d1430';
const TAU=Math.PI*2,sin=Math.sin,cos=Math.cos,abs=Math.abs,min=Math.min,max=Math.max;
const cl=(x,a=0,b=1)=>max(a,min(b,x)),lerp=(a,b,u)=>a+(b-a)*u;
const ez=u=>{u=cl(u);return u*u*(3-2*u)},eo=u=>1-Math.pow(1-cl(u),3),ei=u=>Math.pow(cl(u),3);
const back=u=>{u=cl(u)-1;return 1+2.7*u*u*u+1.7*u*u};
const seg=(t,a,b)=>cl((t-a)/(b-a));
function rnd(s){let a=s*2654435761>>>0;return()=>{a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
const hex=h=>[1,3,5].map(i=>parseInt(h.substr(i,2),16));
const mix=(a,b,u)=>{a=hex(a);b=hex(b);return'#'+a.map((v,i)=>Math.round(lerp(v,b[i],u)).toString(16).padStart(2,'0')).join('')};
const dk=(c,u=.25)=>mix(c,'#1a0f33',u),lt=(c,u=.25)=>mix(c,'#fff3d6',u);
const rgba=(h,a)=>`rgba(${hex(h)},${a})`;
function cv(w,h){const c=document.createElement('canvas');c.width=w;c.height=h;return c}
function lg(g,x0,y0,x1,y1,...s){const q=g.createLinearGradient(x0,y0,x1,y1);s.forEach((c,i)=>q.addColorStop(i/(s.length-1),c));return q}
function rg(g,x,y,r,...s){const q=g.createRadialGradient(x,y,0,x,y,r);s.forEach((c,i)=>q.addColorStop(i/(s.length-1),c));return q}
function at(g,x,y,s,r,f){g.save();g.translate(x,y);if(r)g.rotate(r);if(Array.isArray(s))g.scale(s[0],s[1]);else g.scale(s,s);f();g.restore()}
function P(g,pts,close){g.beginPath();pts.forEach((p,i)=>p.length==2?(i?g.lineTo(...p):g.moveTo(...p)):p.length==4?g.quadraticCurveTo(...p):g.bezierCurveTo(...p));if(close)g.closePath()}
function fs(g,fill,w=8,ink=INK){g.lineJoin=g.lineCap='round';if(fill){g.fillStyle=fill;g.fill()}if(w){g.strokeStyle=ink;g.lineWidth=w;g.stroke()}}
function rr(g,x,y,w,h,r){g.beginPath();g.roundRect(x,y,w,h,r)}
function el(g,x,y,a,b=a,r=0){g.beginPath();g.ellipse(x,y,max(0,a),max(0,b),r,0,TAU)}
function line(g,c,w,...p){g.lineCap=g.lineJoin='round';g.strokeStyle=c;g.lineWidth=w;P(g,p);g.stroke()}
function glow(g,x,y,r,c,a=1){g.save();g.globalCompositeOperation='lighter';g.globalAlpha*=a;g.fillStyle=rg(g,x,y,r,rgba(c,.85),rgba(c,.3),rgba(c,.08),rgba(c,0));g.fillRect(x-r,y-r,2*r,2*r);g.restore()}

// membro com cotovelo: do ombro a até a mão b
function limb(g,a,b,l1,l2,bend,w,col,stripe){
  let dx=b[0]-a[0],dy=b[1]-a[1],d=Math.hypot(dx,dy)||1,m=(l1+l2)*.995;
  if(d>m){b=[a[0]+dx/d*m,a[1]+dy/d*m];dx=b[0]-a[0];dy=b[1]-a[1];d=m}
  const k=(l1*l1-l2*l2+d*d)/(2*d),h=Math.sqrt(max(0,l1*l1-k*k))*bend;
  const e=[a[0]+dx/d*k-dy/d*h,a[1]+dy/d*k+dx/d*h];
  const pa=[a,[lerp(a[0],e[0],.75),lerp(a[1],e[1],.75)],[e[0],e[1],lerp(e[0],b[0],.25),lerp(e[1],b[1],.25)],b];
  line(g,INK,w+15,...pa);line(g,dk(col,.28),w,...pa);
  g.save();g.translate(-w*.12,-w*.08);line(g,col,w*.72,...pa);g.restore();
  if(stripe){g.save();g.translate(w*.16,0);line(g,stripe,7,...pa);g.restore()}
  return{e,b,a:Math.atan2(b[1]-e[1],b[0]-e[0])}
}
function hand(g,h,skin,kind){
  at(g,h.b[0],h.b[1],1,h.a-Math.PI/2,()=>{
    const f=kind=='punho'?[]:kind=='aponta'?[[0,62]]:kind=='aberta'?[[-26,50],[-9,62],[9,62],[25,50]]:[[-15,42],[0,48],[14,42]];
    f.forEach(p=>line(g,INK,29,[p[0]*.4,8],p));line(g,INK,27,[0,4],[kind=='aberta'?-44:-26,22]);
    el(g,0,14,25,27);fs(g,skin,8);
    f.forEach(p=>line(g,skin,17,[p[0]*.4,8],p));line(g,skin,16,[0,6],[kind=='aberta'?-44:-26,22]);
    if(kind=='punho')for(const x of[-9,3,14])line(g,dk(skin,.4),4,[x,22],[x,36]);
  })
}
// ---------- rosto ----------
function eye(g,x,y,o){
  const k=o.eyes||'open',L=o.look||[0,0],ir=o.iris||'#5b3320';
  if(k=='feliz'){line(g,INK,10,[x-20,y+5],[x,y-20,x+20,y+5]);return}
  if(k=='fechado'){line(g,INK,9,[x-20,y-2],[x,y+13,x+20,y-2]);return}
  if(k=='aperta'){const s=x<0?1:-1;line(g,INK,9,[x-16*s,y-13],[x+14*s,y],[x-16*s,y+13]);return}
  const w=k=='wide'?29:23,h=k=='wide'?33:k=='half'?23:25;
  g.save();el(g,x,y,w,h);g.fillStyle='#fffaf0';g.fill();g.clip();
  const px=x+L[0]*9,py=y+L[1]*9,r=k=='wide'?14:17;
  el(g,px,py,r);g.fillStyle=lg(g,0,py-r,0,py+r,dk(ir,.5),ir);g.fill();el(g,px,py,r*.5);g.fillStyle='#160c1f';g.fill();
  el(g,px-6,py-7,5.5);g.fillStyle='#fff';g.fill();el(g,px+6,py+6,2.5);g.fill();
  if(k=='half'){g.fillStyle=o.lid;g.fillRect(x-40,y-40,80,37)}
  g.restore();
  if(k=='half')line(g,INK,8,[x-w,y-3],[x+w,y-3]);else line(g,INK,8,[x-w,y-7],[x,y-h-9,x+w,y-7]);
  if(o.cils){const s=x<0?-1:1;line(g,INK,6,[x+s*w,y-7],[x+s*(w+11),y-16]);line(g,INK,6,[x+s*(w-5),y-16],[x+s*(w+4),y-27])}
}
function mouth(g,k,y,t){
  const M=(p,f)=>{P(g,p,true);fs(g,f,7)};
  if(k=='smile')line(g,INK,8,[-24,y],[0,y+22,24,y]);
  else if(k=='smirk')line(g,INK,8,[-20,y+5],[4,y+12,24,y-5]);
  else if(k=='flat')line(g,INK,8,[-17,y+3],[17,y+3]);
  else if(k=='sad')line(g,INK,8,[-20,y+11],[0,y-9,20,y+11]);
  else if(k=='treme')line(g,INK,8,[-24,y+4],[-12,y-7,0,y+4],[12,y+13,24,y+3]);
  else if(k=='o'){el(g,0,y+6,13,17);fs(g,'#6b1f30',7)}
  else if(k=='laugh'||k=='chora'){
    const o=k=='chora'?1:.82+.18*abs(sin(t*19)),h=66*o;
    const B=()=>P(g,k=='chora'?[[-38,y+30],[-34,y-20,0,y-20],[34,y-20,38,y+30],[0,y+48,-38,y+30]]:[[-44,y-12],[0,y-2,44,y-12],[40,y+h,0,y+h],[-40,y+h,-44,y-12]],true);
    g.save();B();fs(g,'#5a1428',0);g.clip();el(g,0,y+h*.95,30,24);g.fillStyle='#ee6b70';g.fill();
    g.fillStyle='#fff';if(k=='laugh')g.fillRect(-40,y-14,80,17);g.restore();B();fs(g,null,8);
  }
}
// ---------- cabelos ----------
const HAIR={
  luma:{back(g,c,s){P(g,[[-150,-50],[-190,60,-168,140],[-140,176,-96,150],[0,120,96,150],[140,176,168,140],[190,60,150,-50],[0,-210,-150,-50]],true);fs(g,dk(c,.35),10)},
    front(g,c,s,tx){P(g,[[-152,10],[-162,-110,-92,-178,0,-178],[92,-178,162,-110,152,10],[148,-22,122,-46],[118,-20,100,-6],[92,-40,66,-58],[56,-26,34,-12],[30,-46,8,-62],[-10,-26,-34,-16],[-38,-46,-58,-58],[-72,-20,-96,-6],[-104,-30,-116,-46],[-146,-24,-152,10]],true);fs(g,lg(g,0,-170,0,0,lt(c,.18),c,dk(c,.2)),10);
      line(g,lt(c,.5),9,[-96,-104],[-60,-138,-14,-144]);line(g,lt(c,.35),6,[24,-142],[60,-136,84,-116])}},
  bento:{back(){},front(g,c){const r=rnd(4);const b=[[-128,-46,40],[-140,-6,28],[-112,-94,48],[-66,-134,52],[-8,-152,56],[52,-142,52],[104,-104,48],[130,-52,40],[140,-10,27],[-40,-96,46],[24,-104,48],[78,-84,38],[-84,-76,38]];
      b.forEach(p=>{el(g,p[0],p[1],p[2]);fs(g,c,14)});b.forEach(p=>{el(g,p[0],p[1],p[2]-3);fs(g,c,0)});b.forEach(p=>{line(g,lt(c,.35),6,[p[0]-p[2]*.45,p[1]],[p[0]-p[2]*.4,p[1]-p[2]*.5,p[0]+2,p[1]-p[2]*.52])})}},
  avo:{back(g){for(const s of[-1,1]){for(const p of[[s*138,10,30],[s*146,-24,27],[s*132,42,25]]){el(g,...p);fs(g,'#efe9e2',10)}}},front(g,c){P(g,[[-150,-48],[-150,-178,0,-178],[150,-178,150,-48],[0,-92,-150,-48]],true);fs(g,lg(g,0,-178,0,-50,lt(c,.15),dk(c,.2)),10);P(g,[[-150,-52],[0,-104,150,-52],[190,-34,150,-22],[0,-66,-128,-26],[-172,-30,-150,-52]],true);fs(g,dk(c,.3),9);el(g,0,-176,14,10);fs(g,c,8)}},
  chef:{back(){},front(g){for(const p of[[-78,-176,56],[0,-206,68],[80,-176,56]]){el(g,...p);fs(g,'#fbf4ea',10)}g.fillStyle='#fbf4ea';g.fillRect(-92,-196,184,60);rr(g,-122,-146,244,62,18);fs(g,'#efe4d6',10);for(const x of[-60,0,60])line(g,'#cfc0b4',5,[x,-132],[x,-98])}},
  curto:{back(){},front(g,c){P(g,[[-150,0],[-164,-160,0,-166],[164,-160,150,0],[134,-60,96,-84],[0,-112,-96,-84],[-134,-60,-150,0]],true);fs(g,c,10);line(g,lt(c,.3),8,[-80,-122],[-40,-144,10,-144])}},
  coque:{back(g,c){el(g,0,-176,60,52);fs(g,c,10)},front(g,c){HAIR.curto.front(g,c)}},
  longo:{back(g,c){P(g,[[-140,-60],[-210,140,-150,230],[0,250,150,230],[210,140,140,-60]],true);fs(g,dk(c,.25),10)},front(g,c){P(g,[[-152,40],[-168,-160,0,-168],[168,-160,152,40],[130,-60,20,-108],[-110,-70,-152,40]],true);fs(g,c,10);line(g,lt(c,.35),8,[30,-140],[80,-128,108,-88])}},
  mae:{back(g,c){el(g,34,-196,78,66,-.2);fs(g,c,11);line(g,lt(c,.3),7,[-8,-212],[24,-244,66,-226]);line(g,dk(c,.35),7,[0,-176],[40,-160,84,-190])},
    front(g,c){P(g,[[-150,26],[-166,-110,-92,-176,0,-176],[92,-176,166,-110,150,26],[140,-30,112,-66],[60,-66,-14,-132],[-50,-74,-116,-56],[-140,-26,-150,26]],true);fs(g,lg(g,0,-176,0,0,lt(c,.14),c),10);
      line(g,lt(c,.3),7,[-14,-130],[-70,-116,-108,-76]);line(g,lt(c,.3),7,[10,-136],[70,-120,116,-76]);
      for(const s of[-1,1]){line(g,INK,24,[s*146,10],[s*166,70,s*140,120]);line(g,c,11,[s*146,6],[s*166,70,s*140,120])}}},
  careca:{back(){},front(){}}
};
const C={
  luma:{skin:'#b9784c',hair:'#177b80',h:'luma',top:'#f6b92e',sleeve:'#f6b92e',leg:'#38406b',shoe:'#e2553f',iris:'#17858a',cils:1,fone:1,capa:1},
  bento:{skin:'#f0b78c',hair:'#cf5a26',h:'bento',top:'#4aa06b',sleeve:'#4aa06b',leg:'#6e4c3c',shoe:'#f3eee4',iris:'#4b7a3a',oculos:1,sardas:1,w:1.14,listra:1},
  avo:{skin:'#c58a5e',hair:'#4d6a86',h:'avo',top:'#9a4b3c',sleeve:'#efe2c8',leg:'#5b4a44',shoe:'#3d2b2b',iris:'#5b3320',bigode:1,w:1.08,colete:1},
  chef:{skin:'#6b4029',hair:'#ffffff',h:'chef',top:'#f3e8da',sleeve:'#e9826f',leg:'#6b4a78',shoe:'#fff',cils:1,w:1.12}
};
(()=>{const r=rnd(11),sk=['#f2c39c','#d79a6b','#8a5536','#5e3826','#e8b088'],hr=['#2a1c2c','#6b3a22','#d9a441','#8d3140','#3a4a72'],tp=['#d8604a','#3f7fa6','#8a5aa8','#e0a03a','#4d9a76','#c9578a'],hs=['curto','coque','longo','bento'];
 for(let i=0;i<14;i++){const p=a=>a[r()*a.length|0],t=p(tp);C['v'+i]={skin:p(sk),hair:p(hr),h:hs[i%4],top:t,sleeve:t,leg:p(['#3a3f60','#5b4a44','#46324f']),shoe:'#efe8dc',w:.95+r()*.25,oculos:i%5==2,cils:i%4==1||i%4==2}}})();

function head(g,c,o,t){
  const tx=(o.turn||0)*34,ty=(o.nod||0)*22,sk=o.palido?mix(c.skin,'#cfc6da',o.palido):c.skin;
  HAIR[c.h].back(g,c.hair);
  for(const s of[-1,1]){el(g,s*146-tx*.7,16,25,31);fs(g,sk,9);el(g,s*147-tx*.7,17,11,16);fs(g,dk(sk,.25),0)}
  el(g,0,0,150,146);fs(g,rg(g,-40,-50,230,lt(sk,.22),sk,dk(sk,.3)),10);
  g.save();el(g,0,0,146,142);g.clip();
  g.translate(tx,ty);
  g.globalAlpha=o.blush??.45;for(const s of[-1,1]){g.fillStyle=rg(g,s*78,44,44,'rgba(240,86,80,.75)','rgba(240,86,80,0)');g.fillRect(s*78-50,-6,100,100)}g.globalAlpha=1;
  if(c.sardas)for(const s of[-1,1])for(const p of[[66,34],[82,42],[94,30]]){el(g,s*p[0],p[1],4);fs(g,dk(sk,.35),0)}
  const bl=(t*.31+(c.skin.charCodeAt(2)%7)/7)%1<.035&&['open','half','wide'].includes(o.eyes||'open')?'fechado':o.eyes;
  const eo_={...o,eyes:bl,iris:c.iris,cils:c.cils,lid:dk(sk,.12)};
  eye(g,-52,2,eo_);eye(g,52,2,eo_);
  const b=o.brow||0,by=-50-(o.browUp||0)*16; // b>0 bravo, b<0 triste
  const bc=c.h=='avo'?'#efe9e2':c.h=='chef'?'#2a1820':dk(c.hair,.45);
  for(const s of[-1,1]){if(c.h=='avo')line(g,INK,22,[s*76,by+6-b*10],[s*50,by-10,s*28,by+b*18]);line(g,bc,13,[s*76,by+6-b*10],[s*50,by-10,s*28,by+b*18])}
  line(g,dk(sk,.38),7,[2,24],[16,34,2,42]);
  mouth(g,o.mouth||'flat',72,t);
  if(c.bigode){const w=o.mouth=='laugh'?sin(t*19)*4:0;P(g,[[0,46],[36,34,64,58],[86,72,96,56+w],[88,92,50,86],[20,84,0,66],[-20,84,-50,86],[-88,92,-96,56+w],[-86,72,-64,58],[-36,34,0,46]],true);fs(g,'#f4efe8',8)}
  if(c.oculos){for(const s of[-1,1]){el(g,s*52,2,40);g.fillStyle='rgba(200,235,255,.16)';g.fill();g.strokeStyle='#33213c';g.lineWidth=9;g.stroke();line(g,'rgba(255,255,255,.6)',5,[s*52-20,-10],[s*52-8,-24])}line(g,'#33213c',9,[-13,-2],[0,-9,13,-2])}
  if(o.lagrima){g.globalAlpha=.9;for(const s of[-1,1]){const q=(t*.8+(s>0?.4:0))%1;el(g,s*62,30+q*80,9,13);fs(g,'#a9dcf5',4,'#5b94bd')}g.globalAlpha=1}
  if(o.suor){el(g,-108,-38+((t*.7)%1)*44,8,12);fs(g,'#bfe6f7',4,'#5b94bd')}
  g.restore();
  HAIR[c.h].front(g,c.hair,t,tx);
  if(c.fone){const up=(1-(o.fone??1))*1;g.save();
    if(up>.5){ // no pescoço
      line(g,INK,34,[-104,150],[0,196,104,150]);line(g,'#e8663c',20,[-104,150],[0,196,104,150]);for(const s of[-1,1]){rr(g,s*112-30,112,60,70,24);fs(g,'#e8663c',9)}
    }else{line(g,INK,38,[-158,0],[-176,-186,0,-190],[176,-186,158,0]);line(g,'#e8663c',22,[-158,0],[-176,-186,0,-190],[176,-186,158,0]);line(g,'#ffb37a',6,[-128,-124],[-80,-184,0,-192]);
      for(const s of[-1,1]){rr(g,s*160-34-tx*.5,-34,68,98,30);fs(g,lg(g,0,-34,0,64,'#ff8b55','#c9452c'),10);el(g,s*166-tx*.5,14,17,25);fs(g,'#ffd45e',7)}}
    g.restore()}
}
// pose: x,y,s,flip,turn,nod,tilt,lean,walk,mE,mD (alvo das mãos), kE,kD (tipo de mão), + rosto
function boneco(g,nome,o,t){
  const c=typeof nome=='string'?C[nome]:nome,w=c.w||1,br=sin(t*2.6+(o.x||0))*4,run=o.walk;
  g.save();g.translate(o.x||0,o.y||0);g.scale((o.s||1)*(o.flip?-1:1),o.s||1);
  if(o.sombra!==0){g.fillStyle=rg(g,0,0,1,'rgba(20,8,40,.55)','rgba(20,8,40,0)');at(g,0,4,[170,34],0,()=>{el(g,0,0,1);g.fillStyle=rg(g,0,0,1,'rgba(20,8,40,.55)','rgba(20,8,40,.35)','rgba(20,8,40,0)');g.fill()})}
  const bob=run!=null?-abs(sin(run))*22:0;
  // pernas
  const hip=-318+bob;
  for(const s of[-1,1]){
    let fx=s*46*w,fy=-14;if(run!=null){const p=run+(s>0?0:Math.PI);fx=s*22+sin(p)*95;fy=-14-max(0,cos(p))*75}
    if(o.senta){fx=s*60;fy=-14}
    const L=limb(g,[s*38*w,hip],[fx,fy-18],152,152,run!=null||o.senta?-1:s*-.12,52*w,c.leg);
    P(g,[[fx-34,fy+14],[fx-40,fy-34,fx,fy-36],[fx+20,fy-30,fx+(run!=null?52:s*16+34),fy-4],[fx+(run!=null?58:s*16+38),fy+14,fx+30,fy+14]],true);fs(g,c.shoe,9);
  }
  g.translate(0,hip);g.rotate(o.lean||0);g.translate(0,-hip+bob);
  const sy=-560+br*.5,bw=98*w;
  if(o.mochila){rr(g,-150,-590,300,250,60);fs(g,'#7a4a32',11);rr(g,-120,-560,240,60,30);fs(g,'#96603f',8);for(const[x,co]of[[-84,'#ff5a48'],[0,'#53a8ff'],[84,'#ffc845']])if(o.mochila.includes(co))pote(g,x,-600,.34,co,t,{semBrilho:0})}
  const arm=(s,tg,k)=>{const a=[s*(bw+2),sy+38];const d=[s*(bw+32),-330+br];const h=limb(g,a,tg||d,142,134,o['b'+(s<0?'E':'D')]??(tg&&tg[1]<a[1]?s*.9:-s*(tg?.9:.25)),50,c.sleeve,c.capa?'#fff2c4':0);if(o.luz){}hand(g,h,c.skin,k);return h};
  if(o.mE&&o.trasE)arm(-1,o.mE,o.kE);if(o.mD&&o.trasD)arm(1,o.mD,o.kD);
  // tronco
  rr(g,-24,-618,48,60,16);fs(g,dk(c.skin,.25),8);
  const T=()=>P(g,[[-bw*.62,-582],[-bw*1.12,-576,-bw*1.1,-510],[-bw*(c.capa?1.28:1.02),-300],[0,-280,bw*(c.capa?1.28:1.02),-300],[bw*1.1,-510],[bw*1.12,-576,bw*.62,-582],[0,-556,-bw*.62,-582]],true);
  T();fs(g,lg(g,-bw,-580,bw,-300,lt(c.top,.2),c.top,dk(c.top,.3)),11);
  g.save();T();g.clip();
  if(c.listra)for(let y=-540;y<-280;y+=62){g.fillStyle='rgba(255,246,214,.75)';g.fillRect(-200,y,400,20)}
  if(c.colete){P(g,[[-30,-590],[0,-470],[30,-590]],true);fs(g,'#efe2c8',8);for(const y of[-440,-400,-360]){el(g,0,y,7);fs(g,'#f6c95b',5)}}
  if(c.capa){line(g,dk(c.top,.4),7,[0,-560],[0,-290]);for(const y of[-520,-450,-380]){el(g,22,y,9);fs(g,'#e2553f',5)}line(g,'#fff2c4',10,[-140,-322],[0,-304,140,-322]);for(const s of[-1,1])line(g,dk(c.top,.4),7,[s*50,-410],[s*88,-416])}
  if(c.h=='chef'){rr(g,-62,-500,124,240,20);fs(g,'#e9826f',7)}
  g.fillStyle=lg(g,0,-600,0,-500,'rgba(26,10,50,.5)','rgba(26,10,50,0)');g.fillRect(-200,-600,400,100);
  g.restore();
  if(c.capa){P(g,[[-72,-584],[-40,-548,0,-546],[40,-548,72,-584],[86,-550,60,-528],[0,-506,-60,-528],[-86,-550,-72,-584]],true);fs(g,lt(c.top,.12),9)}
  if(o.peito){glow(g,0,-450,230*o.peito,'#ffc23d',o.peito);glow(g,0,-450,90*o.peito,'#fff0b0',o.peito)}
  const alto=m=>m&&m[1]<-600;if(!(o.mE&&o.trasE)&&!alto(o.mE))arm(-1,o.mE,o.kE);if(!(o.mD&&o.trasD)&&!alto(o.mD))arm(1,o.mD,o.kD);
  g.save();g.translate(0,-606+br);g.rotate((o.tilt||0)+sin(t*1.7+(o.x||0))*.012);g.translate(0,-132);if(o.hs)g.scale(o.hs,o.hs);head(g,c,o,t);g.restore();
  if(alto(o.mE))arm(-1,o.mE,o.kE);if(alto(o.mD))arm(1,o.mD,o.kD);
  if(o.frente)o.frente(g);
  g.restore();
}
// ---------- pote de som ----------
function pote(g,x,y,s,col,t,o={}){
  at(g,x,y,s,o.r||0,()=>{
    const on=o.vazio?0:o.nivel??1;
    if(on&&!o.semBrilho)glow(g,0,0,360*(1+.06*sin(t*5+x)),col,.55*on);
    const B=()=>P(g,[[-92,-140],[-98,-112,-128,-92],[-150,-70,-150,-20],[-150,120],[-150,166,-104,166],[104,166],[150,166,150,120],[150,-20],[150,-70,128,-92],[98,-112,92,-140]],true);
    B();g.fillStyle=on?rg(g,0,30,230,rgba(lt(col,.5),.95*on),rgba(col,.85*on),rgba(dk(col,.35),.8)):'rgba(150,190,215,.22)';g.fill();
    g.save();B();g.clip();
    if(on){g.globalCompositeOperation='lighter';
      for(let k=0;k<4;k++){g.beginPath();for(let i=-150;i<=150;i+=10){const v=sin(i*.032*(1+k*.4)+t*(5+k*2)+k*2)*(46-k*7)*cos(i/150*1.5)*(o.agita||1);i==-150?g.moveTo(i,30+v):g.lineTo(i,30+v)}g.strokeStyle=rgba(lt(col,.65),.75-k*.14);g.lineWidth=10-k*2;g.stroke()}
      const r=rnd(5);for(let i=0;i<16;i++){const px=(r()-.5)*250,py=150-((r()+t*(.12+r()*.2))%1)*270;el(g,px+sin(t*2+i)*9,py,2+r()*6);g.fillStyle=rgba(lt(col,.8),.8);g.fill()}
      g.globalCompositeOperation='source-over';
      if(o.raio&&(t*7|0)%3){P(g,[[20,-90],[-40,20],[4,20],[-26,130],[60,-10],[14,-10],[50,-90]],true);fs(g,'#fffbd0',6,'#2a5fc0')}
    }
    g.fillStyle=lg(g,-150,0,150,0,'rgba(255,255,255,.3)','rgba(255,255,255,0)','rgba(10,0,40,.28)');g.fillRect(-160,-150,320,330);
    if(o.po){g.fillStyle='rgba(190,175,165,.32)';g.fillRect(-160,-150,320,330)}
    g.restore();B();fs(g,null,11);
    line(g,'rgba(255,255,255,.85)',13,[-120,-34],[-120,64]);line(g,'rgba(255,255,255,.85)',13,[-120,92],[-120,102]);
    if(o.nome){rr(g,-80,40,170,84,8);fs(g,'#f6e7c4',7);g.fillStyle='#4a2c2a';g.font='900 44px Nunito';g.textAlign='center';g.fillText(o.nome,5,98)}
    if(o.tampa!==null){const T=o.tampa||[0,0,0];at(g,T[0],-160+T[1],1,T[2],()=>{rr(g,-108,-26,216,52,14);fs(g,lg(g,-108,0,108,0,'#f1cf8a','#c98b42','#7d4a2b'),10);for(let i=-80;i<=80;i+=32)line(g,'rgba(60,25,20,.4)',5,[i,-14],[i,16])})}
    if(o.tampa2!=null)at(g,0,-214+o.tampa2,1,0,()=>{rr(g,-120,-26,240,52,14);fs(g,lg(g,-108,0,108,0,'#e3e8ef','#8f9bb0','#4b5670'),10);for(const i of[-84,0,84]){el(g,i,0,9);fs(g,'#59647e',5)}});
    if(o.fita){line(g,INK,26,[-100,-122],[0,-106,100,-122]);line(g,'#d6453d',14,[-100,-122],[0,-106,100,-122]);for(const s of[-1,1]){P(g,[[0,-112],[s*50,-156,s*62,-110],[s*50,-74,0,-112]],true);fs(g,'#d6453d',7)}}
  })
}
// onda de som: fita luminosa seguindo uma função
function onda(g,f,col,t,o={}){
  const n=o.n||60,a=o.a||0,b=o.b??1;g.save();g.globalCompositeOperation='lighter';g.lineCap=g.lineJoin='round';
  for(let k=0;k<(o.k||3);k++){const pts=[];for(let i=0;i<=n;i++){const u=lerp(a,b,i/n),p=f(u);const en=sin(Math.PI*i/n)**.6;pts.push([p[0],p[1]+sin(u*(o.fr||26)+t*9+k*1.9)*(o.amp||34)*en*(1-k*.2)])}
    for(const[w,al]of[[(o.w||16)*3.4,.13],[o.w||16,.6],[(o.w||16)*.35,.95]]){g.strokeStyle=rgba(w<(o.w||16)?lt(col,.7):col,al*(o.al??1)*(1-k*.22));g.lineWidth=w*(1-k*.2);g.beginPath();pts.forEach((p,i)=>i?g.lineTo(...p):g.moveTo(...p));g.stroke()}}
  g.restore()
}
function aneis(g,x,y,t,col,o={}){g.save();g.globalCompositeOperation=o.cinza?'source-over':'lighter';for(let i=0;i<(o.n||4);i++){const u=((t*(o.v||1.1)+i/(o.n||4))%1);g.strokeStyle=rgba(col,(1-u)*(o.al||.8));g.lineWidth=16*(1-u)+3;g.beginPath();const r=lerp(o.r0||40,o.r1||420,u);g.arc(x,y,r,o.a0||0,o.a1??TAU);g.stroke()}g.restore()}
function nota(g,x,y,s,col,r=0){at(g,x,y,s,r,()=>{for(const[c,w]of[[INK,12],[col,0]]){g.fillStyle=g.strokeStyle=c;g.lineJoin='round';el(g,-16,36,19,14,-.3);g.fill();if(w){g.lineWidth=w;g.stroke()}g.beginPath();g.moveTo(-1,34);g.lineTo(-1,-38);g.quadraticCurveTo(34,-26,30,8);g.quadraticCurveTo(22,-12,7,-14);g.lineTo(7,34);g.closePath();g.fill();if(w)g.stroke()}})}
// ---------- o Silêncio ----------
function silencio(g,o,t){
  g.save();g.translate(o.x||0,o.y||0);const q=o.sq||0;g.scale((o.s||1)*(1+q),(o.s||1)*(1-q));g.rotate(o.r||0);
  const N=72,cor=o.cor||'#3a2a63',body=k=>{g.beginPath();for(let i=0;i<=N;i++){const a=i/N*TAU,yy=-sin(a);let r=300*(1+.05*sin(a*5+t*2.2)+.035*sin(a*9-t*3.1))+(yy>0?0:20*abs(sin(a*7+t)));const X=cos(a)*r*1.02*k,Y=(yy<0?yy*r*1.12:yy*r*.86)*k;i?g.lineTo(X,Y):g.moveTo(X,Y)}g.closePath()};
  g.save();g.globalAlpha=.3;body(1.16);g.fillStyle=cor;g.fill();g.globalAlpha=.25;g.scale(1.07,1.05);body(1.18);g.fill();g.restore();
  for(const s of[-1,1]){const m=s<0?o.mE:o.mD;if(m){line(g,INK,96,[s*230,20],[s*330,(20+m[1])/2,...m]);line(g,mix(cor,'#8a6cc8',.18),76,[s*230,20],[s*330,(20+m[1])/2,...m]);for(const a of[-.5,0,.5]){const x=m[0]-s*0+sin(a)*52,y=m[1]-cos(a)*52;el(g,x,y,24);fs(g,mix(cor,'#8a6cc8',.18),10)}el(g,m[0],m[1],42);fs(g,mix(cor,'#8a6cc8',.18),0)}}
  P(g,[[-150,-280],[-190,-400,-110,-440],[-96,-370,-50,-318]],true);fs(g,cor,14);P(g,[[150,-280],[190,-400,110,-440],[96,-370,50,-318]],true);fs(g,cor,14);
  body(1);fs(g,rg(g,-70,-150,520,mix(cor,'#a58be0',.42),cor,dk(cor,.55)),14);
  if(o.barriga){glow(g,0,130,280,'#ffc23d',o.barriga);g.save();body(.97);g.clip();for(let k=0;k<2;k++)onda(g,u=>[lerp(-200,200,u),130+k*24],'#ffc845',t+k,{amp:40,w:12,al:o.barriga});g.restore()}
  const e=o.olho||'open',L=o.look||[0,0];
  for(const s of[-1,1]){const x=s*98+L[0]*14,y=-90+L[1]*10;
    if(e=='feliz')line(g,'#fff6dc',20,[x-46,y+14],[x,y-48,x+46,y+14]);
    else if(e=='aperta')line(g,'#fff6dc',20,[x-s*34,y-30],[x+s*32,y],[x-s*34,y+30]);
    else{glow(g,x,y,150,'#cfe0ff',.35);el(g,x,y,e=='half'?48:58,e=='bravo'?46:e=='half'?30:64);fs(g,'#fdf8ea',10);const r=e=='susto'?9:21;el(g,x+L[0]*22,y+L[1]*22,r,r*1.25);fs(g,'#1a0f2e',0);
      if(e=='bravo'){P(g,[[x-s*70,y-22],[x+s*80,y-86],[x-s*50,y-96]],true);fs(g,cor,0);line(g,INK,12,[x-s*62,y-16],[x+s*66,y-66])}}
    if(o.cora){g.fillStyle=rg(g,s*170,-8,60,'rgba(255,120,130,.7)','rgba(255,120,130,0)');g.fillRect(s*170-60,-70,120,120)}}
  if(o.oculos){for(const s of[-1,1]){el(g,s*98,-88,80);g.strokeStyle='#e9b04a';g.lineWidth=15;g.stroke()}line(g,'#e9b04a',15,[-20,-94],[0,-108,20,-94])}
  const b=o.boca??0;
  if(o.bochecha){for(const s of[-1,1]){const q=100+7*sin(t*24);el(g,s*158,56,q,84);g.fillStyle=rg(g,s*158-20,30,130,mix(cor,'#ffb0b8',.6),mix(cor,'#ff9aa8',.25));g.fill();g.beginPath();g.ellipse(s*158,56,q,84,0,s>0?-1.2:Math.PI-1.5,s>0?1.5:Math.PI+1.2);fs(g,null,12)}line(g,INK,14,[-42,64+3*sin(t*30)],[0,46,42,64])}
  else if(b>.05){const B=()=>P(g,[[-165*(.55+.45*b),0],[0,-26,165*(.55+.45*b),0],[180*b+10,250*b,0,250*b],[-180*b-10,250*b,-165*(.55+.45*b),0]],true);g.save();B();fs(g,rg(g,0,90*b,210*b+20,o.dentro||'#0b0418','#2c0f3c','#561a4c'),0);g.clip();if(o.lingua){el(g,0,225*b,110,70*b);g.fillStyle='#e0697f';g.fill()}
    g.fillStyle='#fdf3dc';for(let i=-3;i<=3;i++){P(g,[[i*46-22,-30],[i*46+22,-30],[i*46,30]],true);g.fill()}g.restore();B();fs(g,null,13)}
  else if(o.reta)line(g,INK,14,[-46,66],[46,66]);else line(g,INK,14,[-54,58],[0,96,54,58]);
  g.restore()
}
function cao(g,o,t){at(g,o.x,o.y,o.s||1,0,()=>{const b=o.late?abs(sin(t*9)):0;
  line(g,INK,40,[-150,-150],[-230,-190,-222,-280+sin(t*14)*26]);line(g,'#c98848',24,[-150,-150],[-230,-190,-222,-280+sin(t*14)*26]);
  for(const x of[-110,-60,70,118]){line(g,INK,56,[x,-120],[x,-14]);line(g,x==-60||x==70?'#9a6234':'#c98848',40,[x,-120],[x,-14])}
  rr(g,-170,-240,320,150,74);fs(g,lg(g,0,-240,0,-90,'#e0a260','#b5733a'),11);el(g,-30,-196,70,42);fs(g,'#f0dcb8',0);
  at(g,140,-300-b*18,1,-.12*b,()=>{el(g,0,0,118,108);fs(g,rg(g,-30,-40,180,'#efb672','#c98848'),11);
    rr(g,22,8,144,66,32);fs(g,'#f0dcb8',9);if(b>.2){P(g,[[50,64],[132,64],[110,74+60*b,60,70+50*b]],true);fs(g,'#7b2138',9);el(g,88,82+26*b,20,14);fs(g,'#ee6b70',0)}
    el(g,150,16,24,18);fs(g,'#2a1722',0);for(const x of[2,72])eye(g,x,-26,{eyes:o.eyes||'open',look:[.5,0]});
    P(g,[[-70,-80],[-150,-90,-150,20],[-120,60,-80,10]],true);fs(g,'#8a5228',10)});
  rr(g,54,-222,120,26,12);fs(g,'#d6453d',8);el(g,120,-186,15);fs(g,'#ffcf52',7)})}
function sino(g,o,t){at(g,o.x,o.y,o.s||1,o.r||0,()=>{at(g,0,330,1,-(o.r||0)*.8,()=>{line(g,INK,34,[0,-120],[0,70]);el(g,0,80,44);fs(g,'#7a4a2e',11)});
  P(g,[[-70,0],[-110,20,-124,130],[-140,260,-220,320],[-220,356,-190,356],[190,356],[220,356,220,320],[140,260,124,130],[110,20,70,0]],true);fs(g,lg(g,-200,0,200,0,'#ffe49a','#e0a13c','#b06b26','#6d3a22'),13);
  line(g,'rgba(80,35,20,.55)',9,[-172,282],[0,312,172,282]);line(g,'rgba(80,35,20,.55)',9,[-122,150],[0,172,122,150]);line(g,'rgba(255,255,230,.8)',15,[-84,60],[-104,120,-108,200]);rr(g,-46,-50,92,58,20);fs(g,'#7a4a2e',11)})}
function bebe(g,o,t){at(g,o.x,o.y,o.s||1,sin(t*(o.chora?16:2))*.02,()=>{
  rr(g,-190,-10,380,230,90);fs(g,lg(g,0,0,0,220,'#a9d3ef','#6a9ccb'),11);for(const p of[[-110,60],[-20,120],[90,60],[60,170],[-120,160]]){el(g,p[0],p[1],15);fs(g,'#f7f1d8',0)}
  at(g,0,-90,1.05,0,()=>{for(const s of[-1,1]){el(g,s*150,14,24);fs(g,'#eab08a',9)}el(g,0,0,152,140);fs(g,rg(g,-40,-50,220,'#ffd9b8','#eab08a'),10);line(g,INK,18,[-6,-136],[14,-190,42,-160]);line(g,'#a8602f',9,[-6,-136],[14,-190,42,-160]);
    if(o.chora){eye(g,-56,-4,{eyes:'aperta'});eye(g,56,-4,{eyes:'aperta'});mouth(g,'chora',62,t);for(const s of[-1,1]){const u=(t*2+s*.25+1)%1;el(g,s*(110+u*90),-10-60*sin(u*3)+u*70,11,15);fs(g,'#a9dcf5',5,'#4f87b0')}}else{eye(g,-56,-4,{eyes:'fechado'});eye(g,56,-4,{eyes:'fechado'});mouth(g,'smile',56,t)}
    g.fillStyle=rg(g,-90,40,40,'rgba(240,86,80,.6)','rgba(240,86,80,0)');g.fillRect(-140,0,100,90);g.fillStyle=rg(g,90,40,40,'rgba(240,86,80,.6)','rgba(240,86,80,0)');g.fillRect(40,0,100,90)})})}
