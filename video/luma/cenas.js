// As cenas do filme, presas ao tempo de cada fala (tempos.json).
const OURO='#ffc23d',VERM='#ff5a48',AZUL='#53a8ff';
let CENAS=[],LIN={};
const LUZ={
 dia:{mul:['#ffe2b0',.12],key:[420,-900,1700,'#ffdf9a',.42],dark:['#3a1c5e',.3],vig:.42},
 tarde:{mul:['#ff9a5a',.2],key:[-420,-300,1500,'#ffc873',.5],dark:['#3a1660',.42],vig:.45},
 oficina:{mul:['#ff9d50',.14],key:[0,-700,1500,'#ffd68a',.38],dark:['#2a1048',.4],vig:.55},
 noite:{mul:['#3a4fb8',.3],key:[-200,-1000,1500,'#a9c4ff',.32],dark:['#0d0a36',.45],vig:.6},
 lua:{mul:['#4a50c0',.22],key:[60,-900,1500,'#c3d2ff',.4],dark:['#120a40',.42],vig:.55},
 ouro:{mul:['#ffb43a',.26],key:[0,-200,1500,'#ffe08a',.6],dark:['#5a1f50',.25],vig:.35},
 biblio:{mul:['#ffb066',.12],key:[0,-900,1500,'#ffe0a0',.35],dark:['#2a1048',.35],vig:.5}
};
let _L=null,_M=null;
function cena(g,bg,cam,luz,fn,fx,t){
  cam={x:0,y:0,z:1,r:0,...cam};if(cam.sh){cam.x+=sin(t*71)*cam.sh;cam.y+=cos(t*87)*cam.sh}
  cam.x+=sin(t*.9)*5;cam.y+=cos(t*.7)*5;
  fundo(g,bg,cam);const Lz=LUZ[luz];
  if(cam.escuro){g.fillStyle=`rgba(14,6,34,${cam.escuro})`;g.fillRect(0,0,W,H)}
  _L=_L||cv(W,H);const c=_L.getContext('2d');c.setTransform(1,0,0,1,0,0);c.globalCompositeOperation='source-over';c.clearRect(0,0,W,H);
  const T=q=>{q.translate(W/2,H/2);q.rotate(cam.r);q.scale(cam.z,cam.z);q.translate(-cam.x,-cam.y)};
  c.save();T(c);fn(c);c.restore();
  _M=_M||cv(W,H);const m=_M.getContext('2d');m.globalCompositeOperation='copy';m.drawImage(_L,0,0);
  c.globalCompositeOperation='multiply';c.fillStyle=mix('#ffffff',Lz.mul[0],Lz.mul[1]*1.5);c.fillRect(0,0,W,H);
  c.fillStyle=lg(c,0,H*.35,0,H,'#ffffff',mix('#ffffff',Lz.dark[0],Lz.dark[1]*.8));c.fillRect(0,0,W,H);
  c.globalCompositeOperation='soft-light';c.save();c.translate(W/2,H/2);c.fillStyle=rg(c,Lz.key[0],Lz.key[1],Lz.key[2],rgba(Lz.key[3],Lz.key[4]*1.7>1?1:Lz.key[4]*1.7),rgba(Lz.key[3],0));c.fillRect(-W/2,-H/2,W,H);c.restore();
  c.globalCompositeOperation='destination-in';c.drawImage(_M,0,0);
  g.drawImage(_L,0,0);
  if(fx){g.save();T(g);fx(g);g.restore()}
  // poeira na luz
  g.save();g.globalCompositeOperation='lighter';const r=rnd(77);for(let i=0;i<34;i++){const x=(r()*W+t*(8+r()*20))%W,y=(r()*H-t*(6+r()*22)%H+H)%H;el(g,x,y,1.5+r()*4);g.fillStyle=rgba(Lz.key[3],.12+.4*r()*abs(sin(t+i)));g.fill()}g.restore();
  g.fillStyle=(()=>{const q=g.createRadialGradient(W/2,H*.45,H*.3,W/2,H/2,H*.68);q.addColorStop(0,'rgba(16,6,36,0)');q.addColorStop(1,`rgba(16,6,36,${Lz.vig})`);return q})();g.fillRect(0,0,W,H);
}
const med=(hx,hy,s,o={})=>({x:hx,y:hy+738*s,s,...o});
// fração da fala em que uma palavra aparece na legenda (corte sincronizado)
const quando=(id,w)=>{const L=LIN[id],h=L.caps.filter(c=>c[1].toLowerCase().includes(w));return h.length?(h[h.length-1][0]-L.t)/L.span:.5};
const add=(id,...cs)=>{if(!LIN[id])return; // cenas da moldura só existem na versão de dormir
  const L=LIN[id],n=L.t+L.span;cs=cs.map(([f,x])=>[typeof f=='string'?quando(id,f):f,x]);cs.forEach(([f,fn],i)=>{const a=L.t+f*L.span,b=i+1<cs.length?L.t+cs[i+1][0]*L.span:n;CENAS.push({id,a,b,fn})})};
function placa(g,l,x,y,txt,sub,cor,r=-.035){const u=eo(l/.35);if(u<=0)return;at(g,W/2+x,H/2+y,[u,1],r,()=>{g.font='900 84px Nunito';const w=max(g.measureText(txt).width,300)+110;poly(g,INK,0,[-w/2-26,-74],[w/2+14,-82],[w/2+30,80],[-w/2-10,88]);poly(g,cor,0,[-w/2-12,-62],[w/2+2,-68],[w/2+16,66],[-w/2+2,74]);line(g,'#fff0c0',5,[-w/2+8,-48],[w/2-4,-54]);line(g,'#fff0c0',5,[-w/2+18,60],[w/2+2,53]);g.textAlign='center';g.textBaseline='middle';const n=Math.ceil(cl((l-.15)/.35)*txt.length);g.fillStyle='#fff';g.textAlign='left';g.lineWidth=16;g.strokeStyle='rgba(30,10,40,.55)';const X=-g.measureText(txt).width/2;g.strokeText(txt.slice(0,n),X,6);g.fillText(txt.slice(0,n),X,6);g.textBaseline='alphabetic'})}
function selo(g,l,x,y,txt,cor,sz=170,r=-.06){const u=back(l/.28);if(l<0)return;at(g,W/2+x,H/2+y,u,r,()=>{g.font=`900 ${sz}px Nunito`;g.textAlign='center';g.lineJoin='round';g.strokeStyle=INK;g.lineWidth=sz*.3;g.strokeText(txt,0,8);g.strokeStyle=cor;g.lineWidth=sz*.18;g.strokeText(txt,0,0);g.fillStyle='#fff';g.fillText(txt,0,0)})}
const multidao=(g,t,o={})=>{const r=rnd(o.seed||3);for(let i=0;i<(o.n||6);i++){const s=i%2?1:-1,k=i>>1,sc=.46+k*.13,x=s*(230+k*150+r()*20),y=300+k*125;boneco(g,o.v?o.v[i%o.v.length]:'v'+(i+(o.off||0))%14,{x,y,s:sc,turn:-s*.8,look:[-s,0],...(o.p?o.p(i,s,t):{})},t+i*.37)}};
const riso=(i,s,t)=>({eyes:'feliz',mouth:'laugh',tilt:sin(t*7+i)*.07,lean:sin(t*5+i)*.05,mE:i%3?null:[-150+sin(t*9)*12,-720],mD:i%3==1?[40,-400]:null,kE:'aberta',blush:.9});
const explode=(g,t,x,y,o={})=>{['#ffc23d','#ff5a48','#53a8ff','#7ee06a','#e277ff','#ff8fbd'].forEach((c,i)=>{const a=(o.a0??0)+i/6*(o.da??TAU)+(o.gira||0)*t;onda(g,u=>[x+cos(a+u*.5)*u*(o.R||1300),y+sin(a+u*.5)*u*(o.R||1300)],c,t+i,{amp:46,w:15,b:o.b??1,k:2,n:44})})};
const fundoCor=(g,c,t,o={})=>{g.fillStyle=rg(g,W/2,H*.45,H*.75,lt(c,.25),c,dk(c,.72));g.fillRect(0,0,W,H);g.save();g.translate(W/2,H*.45);g.rotate(t*.12);for(let i=0;i<14;i++){g.rotate(TAU/14);g.fillStyle='rgba(255,245,210,.09)';poly(g,'rgba(255,245,210,.1)',0,[0,0],[-130,-1700],[130,-1700])}g.restore()};
function maosPote(g,x,y,s,col,t,o={}){ // duas mãos segurando um pote (plano de detalhe)
  const c=C.luma;for(const k of[-1,1]){line(g,INK,170,[x+k*520,y+620],[x+k*240,y+190]);line(g,c.sleeve,148,[x+k*520,y+620],[x+k*250,y+200]);line(g,'#fff2c4',22,[x+k*176,y+240],[x+k*306,y+120])}
  pote(g,x,y,s,col,t,o);
  for(const k of[-1,1]){for(let i=0;i<4;i++){const yy=y-40+i*66*s;line(g,INK,72*s,[x+k*220*s,yy+10],[x+k*96*s,yy]);line(g,c.skin,52*s,[x+k*220*s,yy+10],[x+k*96*s,yy]);el(g,x+k*88*s,yy-2,15*s,17*s);g.fillStyle=lt(c.skin,.4);g.fill()}}
}
function olhao(g,t,o){ // olho em close
  const sk=C.luma.skin;g.fillStyle=rg(g,W*.35,H*.35,1300,lt(sk,.25),sk,dk(sk,.4));g.fillRect(0,0,W,H);
  at(g,W/2,H*.44,o.z||1,o.r||0,()=>{const k=o.abre??1;g.save();P(g,[[-430,30],[-160,-330*k,80,-270*k],[320,-200*k,440,60],[200,250*k,0,250*k],[-240,240*k,-430,30]],true);g.fillStyle='#fffaf0';g.fill();g.clip();const x=(o.look||[0,0])[0]*60,y=(o.look||[0,0])[1]*40+(o.tre?sin(t*40)*4:0);
    el(g,x,y,196);g.fillStyle=rg(g,x,y+40,220,lt(o.cor||'#17858a',.6),o.cor||'#17858a','#0c2c3c');g.fill();for(let i=0;i<44;i++)line(g,'rgba(255,240,190,.28)',4,[x+cos(i*TAU/44)*100,y+sin(i*TAU/44)*100],[x+cos(i*TAU/44)*180,y+sin(i*TAU/44)*180]);el(g,x,y,92*(o.pup||1));g.fillStyle='#120820';g.fill();
    if(o.reflexo)at(g,x,y+10,.52,0,()=>pote(g,0,0,1,OURO,t,{fita:1}));el(g,x-78,y-86,46,56,.4);g.fillStyle='rgba(255,255,255,.95)';g.fill();el(g,x+86,y+80,18);g.fill();
    if(o.agua){g.fillStyle='rgba(190,230,250,.6)';el(g,0,200+sin(t*5)*6,360,60);g.fill()}g.restore();
    line(g,INK,40,[-440,36],[-160,-342*k,80,-282*k],[320,-212*k,448,62]);for(const p of[[-330,-120,-60],[-210,-215,-34],[330,-110,60],[230,-190,40]])line(g,INK,22,[p[0],p[1]*k],[p[0]+p[2],p[1]*k-74]);line(g,dk(sk,.4),14,[-380,150],[-160,310,60,300]);
    line(g,'#0d4148',74,[-430,-330+(o.brow||0)],[-60,-480,420,-370])});
  poly(g,C.luma.hair,16,[-40,-40],[420,-40],[300,330],[190,180],[90,420],[-40,240])}
const noitePequena={eyes:'wide',mouth:'flat'};

C.mae={skin:'#c98d62',hair:'#5a3330',h:'mae',top:'#b58bd0',sleeve:'#b58bd0',leg:'#4a4470',shoe:'#efe8dc',iris:'#5b3320',cils:1,w:1.02};
C.filho={skin:'#d49a6d',hair:'#3a2228',h:'curto',top:'#7fc3dd',sleeve:'#7fc3dd',leg:'#5a8fb5',shoe:'#fff',iris:'#5b3320',sardas:1,w:1.02};
LUZ.abajur={mul:['#ff9d50',.2],key:[330,-250,1150,'#ffd68a',.6],dark:['#241450',.5],vig:.62};
LUZ.apagado={mul:['#5560c8',.42],key:[-250,-500,1300,'#a9c4ff',.3],dark:['#0d0a36',.55],vig:.68};
// quarto da mãe e do filho. m,f = poses; luz = abajur aceso (0..1)
function cama(g,t,cam,m,f,luz=1,fx){
  cena(g,'quarto',cam,luz>.5?'abajur':'apagado',c=>{
    rr(c,-70,-190,760,640,70);fs(c,'#8a5438',14);rr(c,-30,-140,680,500,50);fs(c,'#b5764a',9);
    rr(c,-600,60,170,30,8);
    rr(c,20,-40,500,250,90);fs(c,'#f4efe8',12);line(c,'#d5cbe0',8,[80,150],[260,186,460,150]);
    boneco(c,'filho',{x:270,y:790,s:1.02,hs:1.06,sombra:0,tilt:.06,...f},t);
    boneco(c,'mae',{x:-250,y:760,s:1.16,sombra:0,turn:.5,lean:.04,...m},t);
    const y=250+sin(t*1.5)*5;P(c,[[-60,y+70],[-20,y-6,60,y],[270,y-46,500,y],[640,y+10,700,y+40],[700,1200],[-560,1200],[-560,y+300],[-300,y+110,-60,y+70]],true);fs(c,lg(c,0,y,0,y+600,'#5f7fd0','#3c4c9c'),14);
    c.save();c.clip();for(let i=0;i<34;i++){const px=-540+(i*173)%1240,py=y+110+((i*97)%620);at(c,px,py,.5,.3+i,()=>{P(c,[[0,-44],[11,-11],[44,0],[11,11],[0,44],[-11,11],[-44,0],[-11,-11]],true);c.fillStyle='#ffe7a0';c.fill()})}c.restore();
    line(c,INK,64,[0,y+62],[270,y+14,640,y+56]);line(c,'#8fa9ea',46,[0,y+62],[270,y+14,640,y+56]);
    // abajur
    line(c,INK,30,[-470,-110],[-470,60]);line(c,'#d9a45a',16,[-470,-110],[-470,60]);P(c,[[-540,-110],[-500,-250],[-430,-250],[-392,-110]],true);fs(c,luz>.5?'#ffe39a':'#8d86b8',12);
    rr(c,-600,56,260,42,10);fs(c,'#b5764a',11);rr(c,-580,98,220,420,10);fs(c,'#8a5438',11);
  },c=>{if(luz>.5)glow(c,-466,-150,560,'#ffc873',.75);if(fx)fx(c)},t)}
const maeFala=t=>({mouth:(t*5.5|0)%3==0?'o':(t*5.5|0)%3==1?'smile':'laugh'});

function montar(){
 add('cama',
  [0,(g,t,l,u)=>cama(g,t,{z:1.02+.1*u,y:-20},{eyes:'half',look:[.8,.5],mouth:(t*5|0)%2?'smile':'o',mD:[170,-430],kD:'aberta'},{eyes:'open',look:[-.7,-.4],mouth:'smile',turn:-.3})],
  [.36,(g,t,l,u)=>cama(g,t,{z:1.62+.06*u,x:240,y:-10},{eyes:'half',look:[.8,.5],mouth:'smile'},{eyes:l<.5?'fechado':'wide',look:[-.6,-.4],mouth:'smile',turn:-.35,tilt:.06+.1*sin(l*7)*(1-u),browUp:.6})],
  [.62,(g,t,l,u)=>cama(g,t,{z:1.12+.12*u,y:-90},{eyes:'half',look:[.4,-.4],mouth:(t*5|0)%2?'laugh':'smile',mD:[190,-680],kD:'aberta',browUp:.6},{eyes:'open',look:[-.1,-1],nod:-.4,mouth:'o',browUp:1},1,c=>{const q=ez((l-.5)/.8);if(q<=0)return;c.save();c.globalAlpha=q;glow(c,120,-500,430,OURO,.5);for(const p of[[-140,30,110],[-40,-70,150],[110,-80,160],[230,10,120],[60,70,170]]){el(c,120+p[0]*.9,-500+p[1],p[2]*q);c.fillStyle='rgba(255,244,214,.94)';c.fill()}boneco(c,'luma',{x:80,y:-370,s:.33,hs:1.15,eyes:'half',mouth:'smirk',sombra:0},t);pote(c,225,-430,.27*q,'#5fe0d0',t);for(let i=0;i<3;i++){el(c,70-i*34,-300+i*44,30-i*8);c.fillStyle='rgba(255,244,214,.9)';c.fill()}c.restore()})]);
 add('intro',
  [0,(g,t,l,u)=>cena(g,'rua',{z:1+.16*eo(l/1.5),y:lerp(-60,-20,u)},'dia',c=>{multidao(c,t,{p:(i,s,t)=>i%3==2?riso(i,s,t):{mouth:i%2?'laugh':'o',mD:i%2?[150,-660+sin(t*8+i)*30]:null,kD:'aberta'}});cao(c,{x:-330,y:620,s:.5,late:1},t);boneco(c,'luma',{y:560,s:.86,mochila:[VERM,AZUL,'#ffc845'],eyes:'half',mouth:'flat'},t)},c=>{for(let i=0;i<7;i++){const q=(t*.5+i/7)%1;nota(c,(i%2?1:-1)*(180+i*40)+sin(t*2+i)*20,-80-q*420,.8*sin(q*3.1),['#ffc845','#ff8fbd','#7ee06a'][i%3],sin(t*3+i)*.3)}},t)],
  [.56,(g,t,l,u)=>{cena(g,'rua',{z:1.35+.06*u,y:-40},'dia',c=>{boneco(c,'luma',med(0,-190,1.45,{eyes:'half',mouth:u>.5?'smirk':'flat',mochila:[VERM,AZUL,'#ffc845'],look:[lerp(-.7,.3,ez(u*2)),0],mD:[150,-430],kD:'punho',fone:l>.25?1:1}),t)},c=>pote(c,215,300,.42,'#7ee06a',t),t);placa(g,l-.05,0,-640,'LUMA','','#1f8f8c')}]);
 add('caca',[0,(g,t,l,u)=>cena(g,'telhado',{z:1.02+.1*u,x:lerp(-60,40,ez(u)),y:-40},'tarde',c=>{const p=ez(l/.7);boneco(c,'luma',{x:-150,y:540,s:.92,turn:.8,look:[1,-.6],lean:.1*p,mochila:[VERM,AZUL,'#ffc845'],mD:[lerp(150,215,p),lerp(-400,-690,p)],kD:'punho',mouth:'smirk'},t)},c=>{const p=ez(l/.7);onda(c,u=>[lerp(760,70,u),lerp(-560,-190,u)+sin(u*5)*70],'#ff8fbd',t,{al:p,a:1-p,amp:44});pote(c,68,-165,.42,'#ff8fbd',t,{nivel:.25+.75*u,tampa:null})},t)]);
 add('pega',
  [0,(g,t,l,u)=>cena(g,'telhado',{z:1.5+.08*u,y:-80,x:-60},'tarde',c=>{const q=back(l/.3);maosPote(c,0,60,1.25,'#7ee06a',t,{nivel:.12+.3*u,tampa:[230*q,-190*q,.9*q]})},c=>onda(c,k=>[lerp(-700,0,k)+sin(k*6)*90,lerp(-700,-60,k)],'#7ee06a',t,{b:cl(u*1.3),amp:50}),t)],
  ['espera',(g,t,l,u)=>cena(g,'telhado',{z:1.3,y:-60,x:-80},'tarde',c=>{boneco(c,'luma',med(-20,-230,1.5,{turn:.2,look:[.6,.9],eyes:'half',mouth:'flat',mE:[-70,-370],mD:[70,-370],brow:.25}),t)},c=>{pote(c,-20,270,.62,'#7ee06a',t,{nivel:.7,tampa:null});onda(c,k=>[lerp(600,-10,k),lerp(-700,200,k)+sin(k*5)*60],'#7ee06a',t,{amp:36,a:u})},t)],
  ['*fecha',(g,t,l,u)=>{const q=ei(l/.14);cena(g,'telhado',{z:1.62-.08*eo(l/.2),y:-80,x:-60,sh:l>.14&&l<.35?9:0},'tarde',c=>maosPote(c,0,60,1.25,'#7ee06a',t,{agita:l<.5?1.6:1,tampa:[0,-300*(1-q),.5*(1-q)]}),c=>{if(l>.14)aneis(c,0,-140,(l-.14)*.9,'#baffa0',{n:1,r1:700,al:1-u})},t)}]);
 const tipo=(id,col,nome,quem,op={})=>add(id,[0,(g,t,l,u)=>{fundoCor(g,op.fundo||dk(col,.22),t);g.save();g.translate(W/2,H/2);const sh=op.sh?sin(t*60)*op.sh:0;quem(g,t,l,u);pote(g,(op.px||0)+sh,150,1.35*back(l/.25)+.05*u,col,t,{nome:null,agita:op.ag||1,...(op.o?op.o(l,u):{})});g.restore();selo(g,l-.12,0,-650,nome,dk(col,.25),150);vin(g,.5)}]);
 tipo('tipos1',OURO,'RISADA',(g,t)=>{boneco(g,'v3',{...med(-330,-240,1.05,riso(1,1,t)),sombra:0},t);boneco(g,'bento',{...med(330,-260,1.1,riso(0,1,t)),sombra:0},t)},{fundo:'#b4602a'});
 tipo('tipos2',VERM,'BUZINA',(g,t,l)=>{const q=1+.12*abs(sin(t*14));at(g,-250,-230,1.25,-.3,()=>{at(g,-190,30,[1/q,q],0,()=>{el(g,0,0,96,82);fs(g,'#3a3048',12)});P(g,[[-110,-22],[60,-34],[190,-60,250,-150],[262,0,250,150],[190,70,60,40],[-110,26]],true);fs(g,lg(g,0,-150,0,150,'#ffe08a','#d9932f','#7d4a2b'),13);el(g,250,0,34,150);fs(g,'#6a3a22',12)});aneis(g,90,-330,t,'#ffd0b0',{a0:-1.2,a1:.7,r1:560,v:2})},{ag:1.5,sh:4});
 tipo('tipos3',AZUL,'TROVÃO',(g,t,l,u)=>{nuvem(g,0,-330,3.2,'#2b3f86');nuvem(g,-160,-300,2.2,'#4a66b8');nuvem(g,220,-290,2,'#3c55a4');if((t*5|0)%2){poly(g,'#fff6b0',10,[-330,-250],[-430,60],[-360,50],[-420,330],[-230,-30],[-300,-20],[-240,-250]);poly(g,'#fff6b0',10,[370,-250],[290,20],[350,16],[300,250],[460,-50],[390,-46],[450,-250])}},{fundo:'#26408f',ag:1.9,sh:7,o:(l,u)=>({raio:1,tampa:[0,-14*abs(sin(l*22))*(u<.62?1:0),u<.62?sin(l*30)*.06:0],tampa2:u<.55?-620:-620*(1-ei((u-.55)/.09))})});
 add('oficina',[0,(g,t,l,u)=>{cena(g,'oficina',{z:lerp(1.75,1,eo(u*1.2)),y:lerp(-260,0,eo(u*1.2))},'oficina',c=>boneco(c,'luma',{y:590,s:.8,turn:-.3,look:[-.6,-.8],mochila:[VERM],mE:[-190,-610],kE:'aberta',mouth:'smile'},t),null,t);if(u>.5)selo(g,l-LIN.oficina.span*.5,0,-560,'+1.000','#d9702a',210)}]);
 add('nunca',
  [0,(g,t,l,u)=>cena(g,'oficina',{z:1.9+.35*ez(u),x:0,y:-330,escuro:.5},'oficina',c=>{line(c,INK,64,[-330,-140],[330,-140]);line(c,'#8c5633',46,[-330,-140],[330,-140]);},c=>{glow(c,0,-240,420,OURO,.55);pote(c,0,-250,.52,OURO,t,{fita:1,po:1,agita:.5})},t)],
  [.6,(g,t,l,u)=>cena(g,'oficina',{z:1.4+.07*u,y:-60,escuro:.3},'oficina',c=>boneco(c,'luma',med(0,-150,1.65,{look:[0,-1],nod:-.6,mouth:'flat',brow:-.55,fone:0}),t),c=>glow(c,0,-900,900,OURO,.5),t)]);
 add('avo',
  [0,(g,t,l,u)=>{cena(g,'telhado',{z:1.12+.08*u,y:-30,x:20},'ouro',c=>{boneco(c,'avo',{x:-130,y:560,s:.98,...riso(2,1,t),turn:.5,mE:[-60,-390],mD:[120,-390],kD:'aberta',lean:sin(t*6)*.04},t);boneco(c,{...C.luma,fone:0},{x:230,y:560,s:.56,hs:1.18,...riso(1,1,t),turn:-.6,mE:[-190,-600],mD:null},t)},c=>onda(c,k=>[lerp(-60,700,k),lerp(-250,-700,k)],OURO,t,{amp:50}),t);filme(g,t)}],
  [.5,(g,t,l,u)=>{cena(g,'telhado',{z:1.5+.1*u,y:-30},'ouro',c=>{boneco(c,'avo',med(-10,-230,1.5,{eyes:'feliz',mouth:'smile',turn:.1,look:[.2,.7],mE:[-60,-380],mD:[60,-380],browUp:.4,blush:.8}),t)},c=>pote(c,-10,260,.66,OURO,t,{fita:1}),t);filme(g,t)}]);
 add('escapa',
  [0,(g,t,l,u)=>cena(g,'oficina',{z:1.3+.1*u,y:-60,escuro:.62},'oficina',c=>{const q=back(l/.3);pote(c,0,190,1.05,OURO,t,{fita:1,nivel:1-u*.85,tampa:[260*q,-260*q+500*u*u,1.4*q]})},c=>onda(c,k=>[sin(k*7+t)*200*k,60-k*1100],OURO,t,{amp:60,w:20,b:cl(u*1.5)}),t)],
  [.52,(g,t,l,u)=>cena(g,'oficina',{z:1.3+.05*u,y:-60,escuro:.6},'noite',c=>boneco(c,'luma',med(0,-110,1.5,{eyes:'wide',mouth:'sad',brow:-.8,look:[0,-1],nod:-.5,mD:[130,-760],kD:'aberta',fone:0,blush:.2}),t),c=>onda(c,k=>[230+sin(k*7+t)*70,-330-k*700-u*500],OURO,t,{amp:30,w:14,al:1-u}),t)]);
 add('bento',
  [0,(g,t,l,u)=>cena(g,'oficina',{z:1.05+.05*u,y:-20},'oficina',c=>{boneco(c,'luma',{x:-190,y:590,s:.86,turn:-.5,eyes:'half',mE:[-130,-420],mD:[-20,-430],mouth:'flat'},t);const e=back(l/.5);boneco(c,'bento',{x:lerp(760,230,e),y:600,s:.88,turn:-.8,look:[-1,0],mouth:(t*7|0)%2?'laugh':'o',mE:[-190,-560+sin(t*10)*30],kE:'aponta',browUp:.8,lean:-.06},t)},c=>pote(c,-250,195,.3,'#e277ff',t),t)]);
 add('bento2',
  [0,(g,t,l,u)=>cena(g,'oficina',{z:1.4+.04*u,y:-60},'oficina',c=>boneco(c,'bento',med(0,-170,1.5,{turn:-.25,look:[-.5,0],mouth:(t*8|0)%2?'o':'smile',mE:[-210,-600+sin(t*9)*14],mD:[210,-600+sin(t*9+1)*14],kE:'aberta',kD:'aberta',browUp:1,tilt:.08}),t),null,t)],
  [.52,(g,t,l,u)=>cena(g,'oficina',{z:1.55+.04*u,y:-60},'oficina',c=>boneco(c,'bento',med(20,-140,1.8,{turn:-.3,look:[-.7,0],mouth:(t*8|0)%2?'o':'laugh',mE:[-150,-690],kE:'aponta',browUp:1,tilt:-.1}),t),c=>{aneis(c,-330,-150,t*.8,'#ffe9b0',{n:3,r1:220})},t)]);
 add('finge',
  [0,(g,t,l,u)=>cena(g,'oficina',{z:1.45+.05*u,y:-60},'oficina',c=>{const q=l>.35?1:0;boneco(c,'luma',med(0,-150,1.65,{eyes:q?'half':'open',look:[l<.35?.9:-.9,0],turn:l<.35?.4:-.4,fone:q,mouth:q?'smirk':'flat',mE:l<.62?[-160,-735]:null,mD:l<.62?[160,-735]:null,kE:'aberta',kD:'aberta'}),t)},c=>{if(l>.35&&l<.8)aneis(c,0,-150,(l-.35)*1.4,'#ffd45e',{n:1,r0:240,r1:560})},t)],
  [.68,(g,t,l,u)=>cena(g,'oficina',{z:1.08,y:-20},'oficina',c=>{boneco(c,'luma',{x:-190,y:590,s:.9,turn:-.8,eyes:'fechado',mouth:'smirk',tilt:-.08},t);boneco(c,'bento',{x:210,y:600,s:.9,turn:-.6,look:[-1,0],mouth:'flat',eyes:'half',mE:[-90,-420],mD:[-10,-400]},t)},null,t)]);
 add('muda',
  [0,(g,t,l,u)=>cena(g,'telhado_n',{z:1.02+.06*u,y:-20},'lua',c=>boneco(c,'luma',{x:-190,y:530,s:.72,turn:.7,look:[1,0],mochila:[VERM]},t),c=>{const f=1-ez((l-.5)/.5);for(let i=0;i<6;i++){const q=(t*.4+i/6)%1;if(f>0)nota(c,-60+i*100,60-q*260,.8*f*sin(q*3.1),'#ffc845',sin(t*3+i)*.3)}},t)],
  [.5,(g,t,l,u)=>cena(g,'rua_n',{z:1.12+.12*u,y:-60},'noite',c=>{multidao(c,t,{off:3,p:(i,s)=>({eyes:'wide',mouth:(t*5+i|0)%2?'o':'flat',mE:i%2?[-20,-640]:null,mD:i%2?null:[170,-690],kD:'aberta',kE:'aberta',look:[0,0],turn:-s*.4,blush:.1})})},null,t)]);
 add('sino',[0,(g,t,l,u)=>cena(g,'torre',{z:1.05+.06*u,y:-30},'lua',c=>{line(c,INK,60,[-560,-660],[560,-660]);line(c,'#7a4a2e',42,[-560,-660],[560,-660]);sino(c,{x:0,y:-640,s:1.75,r:sin(l*5.2)*.42},t)},c=>{aneis(c,0,-40,t,'#9a97c4',{cinza:1,al:.35*(1-cl(u*1.3)),n:3,r0:380,r1:640});if(u>.45)selo2(c,(u-.45)*3,280,-470,'...')},t)]);
 add('cao',[0,(g,t,l,u)=>cena(g,'rua_n',{z:1.25+.06*u,y:30},'noite',c=>cao(c,{x:-40,y:560,s:1.5,late:u<.62,eyes:u<.62?'open':'wide'},t),c=>{balao(c,230,-330,back(l/.3),u<.5?'':'...')},t)]);
 add('bebe',
  [0,(g,t,l,u)=>cena(g,'quarto',{z:1.1+.08*u},'noite',c=>{bebe(c,{x:0,y:60,s:1.55,chora:1},t);for(let i=-3;i<=3;i++){line(c,INK,38,[i*165,330],[i*165,760]);line(c,'#b98a63',24,[i*165,330],[i*165,760])}line(c,INK,64,[-560,330],[560,330]);line(c,'#d3a478',46,[-560,330],[560,330])},null,t)],
  [.57,(g,t,l,u)=>cena(g,'quarto',{z:1.12+.04*u},'noite',c=>{boneco(c,'v2',med(-230,-160,1.15,{eyes:'fechado',mouth:'smile',turn:.3,tilt:.16,mD:[150,-700],kD:'aberta'}),t);boneco(c,'v7',med(230,-190,1.2,{eyes:l>.35?'feliz':'half',mouth:'smile',turn:-.3,tilt:-.14,mE:[-150,-700],kE:'aberta'}),t+1)},c=>{for(let i=0;i<3;i++){const q=(t*.35+i/3)%1;c.save();c.globalAlpha=sin(q*3.1);c.font='900 96px Nunito';c.fillStyle='#dfe6ff';c.strokeStyle=INK;c.lineWidth=16;c.lineJoin='round';c.strokeText('z',60+q*150,-430-q*240);c.fillText('z',60+q*150,-430-q*240);c.restore()}},t)]);
 add('torre',[0,(g,t,l,u)=>cena(g,'rua_n',{z:lerp(1.05,2.3,ez(u*1.05)),y:lerp(60,-880,ez(u*1.05)),x:0},'noite',c=>{},c=>{const z=.34;silencio(c,{x:0,y:-690,s:z,olho:u<.6?'half':'bravo',look:[0,.7],mE:[-250,250],mD:[250,250],reta:1},t);if(u<.5){c.save();c.globalAlpha=1-u*2;boneco(c,'luma',{x:0,y:600,s:.7,nod:-.8,look:[0,-1],mochila:[VERM],sombra:1},t);c.restore()}},t)]);
 add('silencio',
  [0,(g,t,l,u)=>{cena(g,'torre',{z:1.05+.14*eo(l/.3)+.05*u,sh:l<.35?10:0},'lua',c=>silencio(c,{y:-40,s:1.42,olho:'bravo',look:[sin(t*2)*.3,.3],reta:1,mE:[-300,330],mD:[300,330]},t),null,t);placa(g,l-.05,0,-640,'O SILÊNCIO','','#4b2f8f')}],
  ['*com',(g,t,l,u)=>cena(g,'torre',{z:1.25+.12*u,sh:4},'lua',c=>silencio(c,{y:-60,s:1.5,olho:'bravo',look:[0,1],boca:eo(l/.25)},t),c=>{for(let i=0;i<14;i++){const q=(t*.9+i/14)%1,a=i*2.4,R=(1-q)*(1-q)*820;nota(c,cos(a+q*3)*R,140+sin(a+q*3)*R*.8,(1-q)*1.5,['#ffc845','#ff8fbd','#7ee06a','#53a8ff'][i%4],q*6)}},t)]);
 if(LIN.cama){
 add('sobe',
  [0,(g,t,l,u)=>cama(g,t,{z:1.55+.1*u,x:200,y:-10},{eyes:'half',look:[.8,.5],...maeFala(t),turn:.6},{eyes:'wide',look:[-.7,-.3],mouth:'treme',brow:-.8,browUp:.6,turn:-.3,mE:[-60,-560],mD:[60,-560],kE:'punho',kD:'punho'})],
  [.42,(g,t,l,u)=>cena(g,'oficina',{z:1.35,y:-30},'oficina',c=>boneco(c,'luma',med(-10,-170,1.4,{eyes:'open',brow:.8,mouth:'flat',look:[.2,.6],mochila:[VERM,AZUL,'#ffc845'],mE:[-70,-470+sin(t*16)*46],mD:[70,-470-sin(t*16)*46]}),t),c=>{for(let i=0;i<3;i++){const q=(l*2.2+i/3)%1;pote(c,(i-1)*260*(1-q),lerp(700,240,q),.32,[VERM,AZUL,OURO][i],t,{r:q*2})}},t)],
  [.72,(g,t,l,u)=>{const v=l*900;cena(g,'parede',{z:1.05,y:-(v%576)+200},'lua',c=>{for(let i=-3;i<7;i++){const y=i*230+(v%230),x=((Math.floor(v/230)-i)%2)*30;rr(c,-560,y+300-i*0,1200,64,8);fs(c,'#8886c0',11);c.fillStyle='rgba(20,8,50,.4)';c.fillRect(-560,y+366,1200,40)}boneco(c,'luma',{x:0,y:420,s:.98,walk:t*15,turn:.6,look:[1,-.6],lean:.16,brow:.8,mochila:[VERM,AZUL,'#ffc845'],mE:[-150+sin(t*15)*90,-430],mD:[150-sin(t*15)*90,-430],kE:'punho',kD:'punho',mouth:'flat'},t)},null,t);linhas(g,t,1)}]);
 }else{
 add('sobe',
  [0,(g,t,l,u)=>cena(g,'oficina',{z:1.35,y:-30},'oficina',c=>boneco(c,'luma',med(-10,-170,1.4,{eyes:'open',brow:.8,mouth:'flat',look:[.2,.6],mochila:[VERM,AZUL,'#ffc845'],mE:[-70,-470+sin(t*16)*46],mD:[70,-470-sin(t*16)*46]}),t),c=>{for(let i=0;i<3;i++){const q=(l*2.2+i/3)%1;pote(c,(i-1)*260*(1-q),lerp(700,240,q),.32,[VERM,AZUL,OURO][i],t,{r:q*2})}},t)],
  [.5,(g,t,l,u)=>{const v=l*900;cena(g,'parede',{z:1.05,y:-(v%576)+200},'lua',c=>{for(let i=-3;i<7;i++){const y=i*230+(v%230),x=((Math.floor(v/230)-i)%2)*30;rr(c,-560,y+300-i*0,1200,64,8);fs(c,'#8886c0',11);c.fillStyle='rgba(20,8,50,.4)';c.fillRect(-560,y+366,1200,40)}boneco(c,'luma',{x:0,y:420,s:.98,walk:t*15,turn:.6,look:[1,-.6],lean:.16,brow:.8,mochila:[VERM,AZUL,'#ffc845'],mE:[-150+sin(t*15)*90,-430],mD:[150-sin(t*15)*90,-430],kE:'punho',kD:'punho',mouth:'flat'},t)},null,t);linhas(g,t,1)}]);
 }
 const arrem=(col,cr,extra)=>[
  [0,(g,t,l,u)=>cena(g,'torre',{z:1.08+.05*u,x:lerp(-60,80,ez(u)),sh:3},'lua',c=>{silencio(c,{x:270,y:-120,s:.95*cr,olho:'bravo',look:[-1,.6],boca:.25+.75*ez((u-.4)*2)},t);const p=ez(l/.35);boneco(c,'luma',{x:-300,y:640,s:.74,turn:.8,look:[1,-.5],brow:.9,mochila:['#ffc845',...(cr<1.1?[AZUL]:[])],lean:lerp(-.18,.2,p),mD:[lerp(-60,225,p),lerp(-740,-600,p)],kD:'aberta',mouth:'o'},t)},c=>{const q=cl((l-.18)/.62);pote(c,lerp(-230,230,q),lerp(120,60,q)-sin(q*3.14)*430,.36,col,t,{r:q*7,raio:col==AZUL,agita:1.6});},t)],
  [.5,(g,t,l,u)=>cena(g,'torre',{z:1.2,sh:u<.35?12:4},'lua',c=>{const k=ei(l/.16);silencio(c,{y:-60,s:1.32*cr*(1+(extra?.35*back((l-.35)/.4)*(l>.35):0)),olho:l<.18?'bravo':extra&&l>.35?'bravo':'half',boca:1-k,sq:l>.16&&l<.5?sin((l-.16)*26)*.13*(1-(l-.16)*2):0,reta:0},t)},c=>{if(l<.2)pote(c,0,140,.6*(1-l*4),col,t);else{glow(c,0,110,340*(1-u),col,.9*(1-u));aneis(c,0,60,(l-.2)*.8,col,{n:1,r0:300,r1:900,al:.6*(1-u)})}},t)]];
 add('joga1',...arrem(VERM,1));add('joga2',...arrem(AZUL,1.16,1));
 add('sobra',
  [0,(g,t,l,u)=>cena(g,'torre',{z:1.5,y:160,escuro:.35},'lua',c=>{rr(c,-430,-260,860,1500,160);fs(c,'#7a4a32',18);el(c,0,-90,350,190);fs(c,'#1c0f22',16);c.save();el(c,0,-90,342,182);c.clip();el(c,0,60,330,150);c.fillStyle='#2f1a30';c.fill();c.restore();for(const s of[-1,1]){line(c,INK,96,[s*300,60],[s*300,900]);line(c,'#96603f',74,[s*300,60],[s*300,900]);rr(c,s*300-62,210,124,96,18);fs(c,'#e0a94f',12);rr(c,s*300-26,236,52,44,8);fs(c,'#7a4a32',9)}c.setLineDash([26,22]);el(c,0,-90,386,226);c.strokeStyle='#d9a06a';c.lineWidth=8;c.stroke();c.setLineDash([]);rr(c,-190,330,380,420,60);fs(c,'#8d5839',14);line(c,INK,10,[-190,430],[190,430])},c=>{pote(c,0,-110+20*(1-eo(l/.5)),.8,OURO,t,{fita:1});},t)]);
 add('treme',[0,(g,t,l,u)=>cena(g,'torre',{z:1.35+.12*u,y:-20,escuro:.3},'lua',c=>maosPote(c,sin(t*46)*9,60+cos(t*39)*6,1.2,OURO,t,{fita:1}),null,t)]);
 add('dilema1',[0,(g,t,l,u)=>cena(g,'torre',{z:1.35+.08*u,y:-50,x:20},'lua',c=>boneco(c,'luma',med(-120,-60,1.4,{turn:.4,look:[.8,-.3],mouth:'treme',brow:-1,eyes:'open',lagrima:u>.3,mE:[-20,-400],mD:[90,-400],blush:.7}),t),c=>{c.save();c.globalAlpha=.72*ez(l/.4);glow(c,300,-300,520,OURO,.6);boneco(c,'avo',{x:300,y:640,s:1.28,eyes:'feliz',mouth:'smile',turn:-.5,sombra:0,mE:[-190,-560],kE:'aberta'},t);c.globalCompositeOperation='source-atop';c.restore();pote(c,-70,410,.5,OURO,t,{fita:1})},t)]);
 add('dilema2',
  [0,(g,t,l,u)=>cena(g,'rua_n',{z:1.05+.06*u,y:-40,escuro:.25},'noite',c=>multidao(c,t,{off:5,p:(i,s)=>({eyes:i%2?'open':'half',mouth:'sad',brow:-.8,look:[0,-1],nod:-.5,turn:0,blush:0})}),null,t)],
  [.5,(g,t,l,u)=>cena(g,'telhado_n',{z:1+.05*u,y:-60},'lua',c=>{silencio(c,{x:60,y:-420+20*sin(t),s:1.7,olho:'bravo',look:[-.2,1],reta:1},t);boneco(c,'luma',{x:-60,y:560,s:.6,turn:-.2,nod:.4,eyes:'fechado',mouth:'flat',brow:-.6,mochila:[],mE:[-40,-420],mD:[40,-420]},t)},c=>pote(c,-60,300,.24,OURO,t,{fita:1}),t)]);
 add('abre',
  [0,(g,t,l,u)=>{olhao(g,t,{abre:.96,reflexo:1,agua:1,tre:1,z:1.02+.1*u,look:[0,.2]});g.fillStyle='rgba(30,20,90,.28)';g.fillRect(0,0,W,H);glow(g,W/2,H*1.05,1100,OURO,.55);vin(g,.5)}],
  [.42,(g,t,l,u)=>{const q=eo(l/.45);cena(g,'torre',{z:1.5+.25*eo(l/.2),y:-20,sh:12*(1-u)},'ouro',c=>maosPote(c,0,120,1.2,OURO,t,{fita:1,agita:1.8,tampa:[330*q,-900*q,5*q]}),c=>{glow(c,0,40,1000*q,'#ffc040',.6);onda(c,k=>[sin(k*8)*260*k,0-k*1200],OURO,t,{amp:70,w:26,b:q})},t);g.fillStyle=`rgba(255,246,200,${.85*(1-cl(l/.35))})`;g.fillRect(0,0,W,H)}]);
 add('risada',
  [0,(g,t,l,u)=>cena(g,'torre',{z:1.05+.1*u,y:-40,sh:2},'ouro',c=>boneco(c,'luma',{x:-40,y:680,s:.72,look:[0,-1],nod:-.7,eyes:'wide',mouth:'o',mE:[-60,-400],mD:[60,-400],browUp:1},t),c=>{const b=cl(l/.8);glow(c,40,-250,700,OURO,.3*b);onda(c,k=>[-40+sin(k*9)*330*k+k*80,250-k*900],OURO,t,{amp:60,w:24,b});onda(c,k=>[-40-sin(k*8)*300*k,250-k*820],'#ff9d3d',t+2,{amp:40,w:14,b});pote(c,-40,400,.3,OURO,t,{tampa:null,fita:1,nivel:.4})},t)],
  [.36,(g,t,l,u)=>cena(g,'torre',{z:1.12+.08*u,y:-60},'ouro',c=>{},c=>{glow(c,0,-100,900,OURO,.4);c.save();c.globalAlpha=.86*ez(l/.3);boneco(c,'avo',{...med(0,-230,1.35,riso(2,1,t)),sombra:0,lean:sin(t*7)*.05,mE:[-40,-400],mD:[60,-390]},t);c.restore();for(const s of[-1,1])onda(c,k=>[s*(90+k*560),-160+sin(k*5+t)*200-k*200],OURO,t+s,{amp:60,w:20});for(let i=0;i<8;i++){const q=(t*.6+i/8)%1;c.save();c.globalAlpha=sin(q*3.1);c.font='900 110px Nunito';c.lineJoin='round';c.lineWidth=22;c.strokeStyle='#8a3d16';c.fillStyle='#fff1b8';const x=(i%2?1:-1)*(260+i*22),y=-180-q*560;at(c,x,y,.7+q*.5,(i%2?.25:-.25),()=>{c.textAlign='center';c.strokeText('HA',0,0);c.fillText('HA',0,0)});c.restore()}},t)],
  [.78,(g,t,l,u)=>cena(g,'torre',{z:1.1,x:lerp(-80,120,ez(u)),sh:4},'lua',c=>{silencio(c,{x:250,y:-130,s:1.25,olho:'bravo',look:[-.7,.4],boca:.3+.7*ez(l/.4)},t)},c=>onda(c,k=>[lerp(-800,250,k),lerp(300,30,k)-sin(k*3.1)*330],OURO,t,{amp:60,w:26,a:0,b:cl(.35+l)}),t)]);
 add('engole',
  [0,(g,t,l,u)=>cena(g,'torre',{z:1.2+.05*u,sh:l<.4?8:0},'lua',c=>{const k=ei((l-.1)/.18);silencio(c,{y:-60,s:1.5,olho:'half',boca:1-k,sq:l>.3&&l<.8?sin((l-.3)*24)*.12*(1-(l-.3)*2):0},t)},c=>{if(l<.28)onda(c,k=>[lerp(-900,0,k),lerp(-200,120,k)],OURO,t,{amp:50*(1-l*3),w:24,a:l*3.4})},t)],
  [.55,(g,t,l,u)=>cena(g,'torre',{z:1.32+.16*ez(u),y:-90},'lua',c=>silencio(c,{y:-60,s:1.5,olho:'susto',reta:1,barriga:.35*u},t*.12),null,t)]);
 add('cocega',[0,(g,t,l,u)=>cena(g,'torre',{z:1.18,y:0,sh:3},'lua',c=>silencio(c,{y:-60,s:1.45,olho:'susto',look:[0,1],barriga:.6+.4*sin(t*9),sq:sin(t*21)*.035,r:sin(t*15)*.045,mE:[-190,190+sin(t*20)*14],mD:[190,190-sin(t*20)*14]},t),null,t)]);
 add('ri',
  [0,(g,t,l,u)=>cena(g,'torre',{z:1.15+.2*u,sh:2+6*u},'lua',c=>silencio(c,{y:-60,s:1.42*(1+.12*u),olho:'aperta',bochecha:1,cora:1,barriga:.9,cor:mix('#3a2a63','#8a3a6a',u),sq:sin(t*30)*.025,mE:[-150,130],mD:[150,130]},t),c=>{for(const s of[-1,1]){const q=(t*2.2+s*.25+1)%1;glow(c,s*(150+q*190),20-q*70,70,OURO,1-q)}},t)],
  [.6,(g,t,l,u)=>{cena(g,'torre',{z:1.35-.15*eo(l/.2),sh:14*(1-u)+4},'ouro',c=>silencio(c,{y:-100,s:1.4,olho:'feliz',cora:1,boca:back(l/.2)*(.88+.12*sin(t*22)),lingua:1,dentro:'#ffd060',barriga:1,cor:'#5b3f96',sq:sin(t*20)*.05,r:sin(t*8)*.05},t),c=>explode(c,t,0,120,{b:cl(l/.35)}),t);g.fillStyle=`rgba(255,246,200,${.8*(1-cl(l/.25))})`;g.fillRect(0,0,W,H)}]);
 add('volta',
  [0,(g,t,l,u)=>cena(g,'torre',{z:1.05+.05*u,sh:5},'ouro',c=>{silencio(c,{x:120,y:-170,s:1.05,olho:'feliz',cora:1,boca:.9+.1*sin(t*22),lingua:1,dentro:'#ffd060',barriga:1,cor:'#5b3f96',sq:sin(t*20)*.05,r:-.1+sin(t*8)*.05},t);boneco(c,'luma',{x:-300,y:690,s:.68,turn:.6,look:[.8,-.8],eyes:'wide',mouth:'smile',mE:[-190,-650],mD:[210,-640],kE:'aberta',kD:'aberta',browUp:1},t)},c=>{explode(c,t,120,0,{gira:.25});},t)],
  [.5,(g,t,l,u)=>cena(g,'telhado_n',{z:1.02+.07*u,y:-60},'lua',c=>{},c=>{glow(c,0,-420,800,OURO,.8);['#ffc23d','#ff5a48','#53a8ff','#7ee06a','#e277ff','#ff8fbd'].forEach((k,i)=>onda(c,q=>[lerp(0,(i-2.5)*420,q)+sin(q*5+i)*90,lerp(-460,900,q*q)-sin(q*3)*190],k,t+i,{amp:40,w:17,k:2,b:cl(l/.7)}))},t)]);
 add('volta2',
  [0,(g,t,l,u)=>cena(g,'torre',{z:1.12+.05*u,y:-30,sh:5},'ouro',c=>{line(c,INK,60,[-560,-660],[560,-660]);line(c,'#7a4a2e',42,[-560,-660],[560,-660]);sino(c,{x:0,y:-640,s:1.75,r:sin(l*9)*.42},t)},c=>aneis(c,0,-40,t,'#ffd45e',{n:4,r0:300,r1:900,v:1.6}),t)],
  ['cachorro',(g,t,l,u)=>cena(g,'rua',{z:1.25+.05*u,y:30},'dia',c=>cao(c,{x:-60,y:560,s:1.5,late:1},t),c=>onda(c,k=>[230+k*500,-60-k*380],'#ff8f4a',t,{amp:60,w:20}),t)],
  ['o *beb',(g,t,l,u)=>cena(g,'quarto',{z:1.12+.1*u,sh:7},'oficina',c=>{bebe(c,{x:0,y:60,s:1.55,chora:1},t);for(let i=-3;i<=3;i++){line(c,INK,38,[i*165,330],[i*165,760]);line(c,'#b98a63',24,[i*165,330],[i*165,760])}line(c,INK,64,[-560,330],[560,330]);line(c,'#d3a478',46,[-560,330],[560,330])},c=>{for(const s of[-1,1])onda(c,k=>[s*(90+k*560),60-k*330],VERM,t+s,{amp:60,w:18})},t)],
  ['também',(g,t,l,u)=>cena(g,'quarto',{z:1.12+.05*u,sh:3},'oficina',c=>{const o={eyes:'half',mouth:'flat',brow:-.5,palido:.35,blush:0};boneco(c,'v2',med(-230,-160,1.15,{...o,turn:.2,tilt:.05,look:[0,0]}),t);boneco(c,'v7',med(230,-190,1.2,{...o,turn:-.2,tilt:-.05,mE:[-150,-735],mD:[150,-735],kE:'aberta',kD:'aberta',look:[-.4,0]}),t+1)},c=>onda(c,k=>[lerp(-700,700,k),250+sin(k*5)*60],VERM,t,{amp:80,w:18}),t)]);
 add('rua',
  [0,(g,t,l,u)=>cena(g,'rua',{z:lerp(1.35,1.02,eo(u)),y:lerp(-260,0,eo(u))},'ouro',c=>multidao(c,t,{p:(i,s,t)=>l>.35+(i>>1)*.18?riso(i,s,t):{eyes:'wide',mouth:'o'}}),c=>onda(c,k=>[sin(k*6+t*.8)*lerp(30,380,k),lerp(-760,1000,k*k)],OURO,t,{amp:lerp(20,60,u),w:28,b:cl(l/.9)}),t)],
  [.4,(g,t,l,u)=>cena(g,'rua',{z:1.35+.05*u,y:-40},'ouro',c=>{boneco(c,'bento',med(-190,-140,1.25,{...riso(0,1,t),turn:.2,mE:[-40,-400],mD:[60,-390]}),t);boneco(c,'chef',med(260,-120,1.2,{...riso(1,1,t+1),turn:-.3,mD:[120,-690]}),t+1)},c=>onda(c,k=>[lerp(-700,700,k),-420+sin(k*5+t)*90],OURO,t,{amp:50,w:20}),t)],
  [.7,(g,t,l,u)=>cena(g,'rua',{z:1.02+.05*u},'ouro',c=>{multidao(c,t,{n:8,off:4,p:riso});boneco(c,'bento',{x:-90,y:640,s:.8,...riso(0,1,t)},t);boneco(c,'chef',{x:190,y:650,s:.8,...riso(1,1,t)},t);cao(c,{x:-330,y:760,s:.55,late:1},t)},c=>{onda(c,k=>[lerp(-700,700,k),-330+sin(k*6+t)*120],OURO,t,{amp:60,w:24});for(let i=0;i<8;i++){const q=(t*.6+i/8)%1;nota(c,-400+i*115,-60-q*520,1*sin(q*3.1),['#ffc845','#ff8fbd','#7ee06a','#8fd0ff'][i%4],sin(t*3+i)*.3)}},t)]);
 add('vazio',
  [0,(g,t,l,u)=>cena(g,'telhado',{z:1.35+.08*u,y:-40},'tarde',c=>maosPote(c,0,80,1.2,OURO,t,{vazio:1,fita:1,tampa:null}),null,t)],
  [.5,(g,t,l,u)=>cena(g,'telhado',{z:1.42+.07*u,y:-60},'tarde',c=>{boneco(c,'luma',med(0,-140,1.6,{fone:0,look:[0,1],nod:.5,eyes:'half',mouth:u>.6?'treme':'sad',brow:-.9,lagrima:1,mE:[-60,-400],mD:[60,-400]}),t);pote(c,0,450,.6,OURO,t,{vazio:1,fita:1,tampa:null})},null,t)]);
 add('elari',
  [0,(g,t,l,u)=>cena(g,'telhado',{z:1.45+.1*u,y:-60},'tarde',c=>boneco(c,'luma',med(0,-140,1.6,l<.35?{fone:0,eyes:'open',mouth:'flat',look:[0,.4],brow:-.4,browUp:.5}:{...riso(2,1,t),fone:0,lagrima:1,mE:[-30,-420],mD:[60,-410]}),t),c=>{if(l>.35){glow(c,0,-60,800*cl((l-.35)*2),OURO,.45);for(const s of[-1,1])onda(c,k=>[s*(130+k*560),-90-k*420+sin(k*5+t)*80],OURO,t+s,{amp:50,w:18,b:cl((l-.35)*2)})}},t)],
  [.5,(g,t,l,u)=>cena(g,'telhado',{z:1.06+.06*u,y:-20},'ouro',c=>boneco(c,'luma',{x:170,y:560,s:.86,...riso(0,1,t),fone:0,turn:-.4,mE:[-50,-410],mD:[50,-400]},t),c=>{c.save();c.globalAlpha=.66*ez(l/.5);glow(c,-170,-200,520,OURO,.8);boneco(c,'avo',{x:-170,y:560,s:.96,...riso(2,1,t),turn:.4,mE:[-50,-410],mD:[50,-400],sombra:0,lean:sin(t*6)*.05},t);c.restore();onda(c,k=>[lerp(-700,700,k),-360+sin(k*6+t)*110],OURO,t,{amp:56,w:20})},t)]);
 add('nela',[0,(g,t,l,u)=>cena(g,'telhado',{z:1.3+.14*ez(u),y:-40},'ouro',c=>boneco(c,'luma',med(0,-210,1.38,{fone:0,eyes:u<.45?'half':'fechado',look:[0,.8],mouth:'smile',blush:.9,mE:u<.35?[-60,-400]:[-190,-350],mD:[20,-450],trasE:0}),t),c=>{const q=ez((u-.4)*3);glow(c,0,195,620*q,OURO,.8*q);if(q>0)aneis(c,0,195,t*.6,'#ffe08a',{n:3,r0:60,r1:640,al:.7*q});if(u<.4)pote(c,-80,350+u*900,.42,OURO,t,{vazio:1,tampa:null,fita:1})},t)]);
 add('fim',
  [0,(g,t,l,u)=>cena(g,'biblio',{z:1.02+.05*u,y:-10},'biblio',c=>{silencio(c,{x:0,y:-20,s:1.12,olho:'half',oculos:1,look:[.3,.5],cor:'#5b4a9a',reta:0,mE:[-230,170],mD:[250,150]},t);rr(c,-600,300,1200,560,24);fs(c,lg(c,0,300,0,800,'#b5733f','#6f3f2a'),14);rr(c,-630,270,1260,70,14);fs(c,'#d9995a',12);for(const[x,k]of[[-350,'#c9503f'],[-340,'#3f8f8a'],[-360,'#e0a03a']].entries()){rr(c,k[0]-100,216-x*54,230,54,8);fs(c,k[1],9)}boneco(c,'v5',{x:360,y:980,s:.8,turn:-.6,look:[-.7,-.7],mouth:'laugh',mE:null},t)},null,t)],
  [.55,(g,t,l,u)=>{cena(g,'biblio',{z:1.3-.08*eo(l/.25)+.03*u,y:-20},'biblio',c=>{silencio(c,{x:0,y:-60,s:1.45,olho:'half',oculos:1,look:[.5,.3],cor:'#5b4a9a',boca:.0,reta:1},t);c.save();line(c,INK,118,[330,620],[60,190]);line(c,'#7a64b8',94,[330,620],[60,190]);line(c,INK,76,[60,190],[8,0]);line(c,'#7a64b8',52,[60,190],[8,0]);c.restore()},null,t);selo(g,l-.12,0,-600,'SHHH!','#4b2f8f',190)}]);
 if(LIN.cama){
 add('cta',
  [0,(g,t,l,u)=>cama(g,t,{z:1.5+.06*u,x:-150,y:-60},{eyes:'half',look:[.8,.4],...maeFala(t),turn:.4,browUp:.6,tilt:.08,mD:[150,-440],kD:'aberta'},{eyes:'half',look:[-.6,0],mouth:'smile',turn:-.3})],
  [.55,(g,t,l,u)=>{const b=sin(cl((l-.3)/1.3)*Math.PI);cama(g,t,{z:1.6+.08*u,x:250,y:-10},{eyes:'half',look:[.8,.5],mouth:'smile'},{eyes:b>.25||u>.75?'fechado':'half',look:[-.3,.5],mouth:b>.25?'laugh':'flat',turn:-.2,tilt:.06+.12*u,nod:.3*u,browUp:b,lagrima:0})}]);
 }else{
 add('cta',
  [0,(g,t,l,u)=>cena(g,'oficina',{z:1.05+.05*u,y:-20},'oficina',c=>{boneco(c,'luma',{x:-170,y:600,s:.88,eyes:'feliz',mouth:'smile',fone:0,mD:[170,-640+sin(t*9)*18],kD:'aberta'},t);boneco(c,'bento',{x:210,y:610,s:.9,eyes:'open',mouth:'smile',turn:-.2,mE:[-160,-690+sin(t*9+2)*18],kE:'aberta'},t)},null,t)],
  [.34,(g,t,l,u)=>{const f=ez((t-FIM+1.1)/1);cena(g,'oficina',{z:1.35+.1*u,y:-50},'oficina',c=>{boneco(c,'luma',med(0,-300,1.35,{fone:0,eyes:t>FIM-1.7&&t<FIM-1.3?'feliz':'open',mouth:'smile',look:[0,.1],browUp:.6,mE:[-70,-400],mD:[70,-400]}),t)},c=>{pote(c,0,190,.98,'#5fe0d0',t,{vazio:1});glow(c,0,200,340,'#5fe0d0',.35+.2*sin(t*4));at(c,0,226,1+.08*sin(t*5),sin(t*2)*.08,()=>{c.font='900 220px Nunito';c.textAlign='center';c.lineJoin='round';c.lineWidth=40;c.strokeStyle=INK;c.strokeText('?',0,60);c.fillStyle='#ffd45e';c.fillText('?',0,60)})},t);g.fillStyle=`rgba(10,4,24,${f})`;g.fillRect(0,0,W,H)}]);
 }
 add('dorme',
  [0,(g,t,l,u)=>cama(g,t,{z:1.32+.05*u,x:60,y:-20},{eyes:'half',look:[.7,.7],mouth:'smile',turn:.6,tilt:.12,lean:.05+.05*ez(l),mD:[lerp(150,255,ez(l)),-540],kD:'aberta'},{eyes:'fechado',mouth:'smile',tilt:.2,nod:.3,turn:-.2})],
  [.42,(g,t,l,u)=>{cama(g,t*.8,{z:lerp(1.3,1.03,ez(u)),x:lerp(60,0,ez(u)),y:-40},{eyes:u>.4?'fechado':'half',look:[.6,.7],mouth:'smile',turn:.6,tilt:.14,lean:.09,mD:[255,-540],kD:'aberta'},{eyes:'fechado',mouth:'smile',tilt:.2,nod:.3,turn:-.2},l>1.1?0:1,c=>{pote(c,-400,8,.27,OURO,t,{fita:1});glow(c,-400,0,260,OURO,.4);for(let i=0;i<3;i++){const q=(t*.3+i/3)%1;c.save();c.globalAlpha=sin(q*3.1)*.9;c.font='900 74px Nunito';c.fillStyle='#dfe6ff';c.strokeStyle=INK;c.lineWidth=14;c.lineJoin='round';c.strokeText('z',400+q*110,-150-q*230);c.fillText('z',400+q*110,-150-q*230);c.restore()}});g.fillStyle=`rgba(10,4,24,${ez((t-FIM+1.2)/1.1)})`;g.fillRect(0,0,W,H)}]);
}
function vin(g,a){const q=g.createRadialGradient(W/2,H*.45,H*.28,W/2,H/2,H*.68);q.addColorStop(0,'rgba(16,6,36,0)');q.addColorStop(1,`rgba(16,6,36,${a})`);g.fillStyle=q;g.fillRect(0,0,W,H)}
function filme(g,t){g.save();g.globalCompositeOperation='soft-light';g.fillStyle='rgba(255,190,90,.35)';g.fillRect(0,0,W,H);g.restore();const q=g.createRadialGradient(W/2,H/2,H*.26,W/2,H/2,H*.6);q.addColorStop(0,'rgba(255,240,205,0)');q.addColorStop(1,'rgba(255,240,205,.85)');g.fillStyle=q;g.fillRect(0,0,W,H)}
function linhas(g,t,a){g.save();g.globalAlpha=.35*a;const r=rnd((t*30|0)%9+1);for(let i=0;i<14;i++){const x=r()*W,y=r()*H;line(g,'#dfe4ff',3+r()*5,[x,y],[x-10,y+180+r()*200])}g.restore()}
function selo2(c,u,x,y,s){at(c,x,y,back(cl(u)),0,()=>{c.font='900 190px Nunito';c.textAlign='center';c.lineJoin='round';c.lineWidth=34;c.strokeStyle=INK;c.strokeText(s,0,0);c.fillStyle='#c9c7ea';c.fillText(s,0,0)})}
function balao(c,x,y,s,txt){at(c,x,y,s,.03,()=>{P(c,[[-190,0],[-190,-130,0,-130],[190,-130,190,0],[190,130,0,130],[-50,130,-80,122],[-120,176,-160,190],[-140,130,-142,96],[-190,70,-190,0]],true);fs(c,'#f4f1ff',12);c.font='900 170px Nunito';c.textAlign='center';c.fillStyle='#8f8bb8';c.fillText(txt,0,20)})}
function legenda(g,t){let cur=null,prox=0;for(const L of Object.values(LIN))for(let i=0;i<L.caps.length;i++)if(L.caps[i][0]<=t&&t<L.fala+.12)cur=L.caps[i];if(!cur)return;
  const u=cl((t-cur[0])/.12);const ws=cur[1].toUpperCase().split(' ');g.font='800 82px RC';const cor=[];let on=false;const wt=ws.map(w=>{if(w.startsWith('*'))on=true;cor.push(on);if(w.includes('*',1)||w.length>1&&w.replace(/[.,?!:]+$/,'').endsWith('*'))on=false;return w.replace(/\*/g,'')});
  const sp=20,W_=wt.map(w=>g.measureText(w).width),tot=W_.reduce((a,b)=>a+b,0)+sp*(ws.length-1);
  at(g,W/2,1290,(.86+.14*back(u))*min(1,980/tot),0,()=>{let x=-tot/2;g.textAlign='left';g.lineJoin='round';for(const pas of[0,1]){x=-tot/2;wt.forEach((w,i)=>{if(!pas){g.fillStyle=g.strokeStyle='rgba(12,5,22,.55)';g.lineWidth=20;g.strokeText(w,x+3,9);g.strokeStyle='#140a1e';g.lineWidth=17;g.strokeText(w,x,0)}else{g.fillStyle=cor[i]?lg(g,0,-62,0,4,'#ffd75e','#f0a81e'):'#fff';g.fillText(w,x,0)}x+=W_[i]+sp})}})}
let FIM=0;
function iniciar(T){FIM=T.dur;T.linhas.forEach((l,i)=>{const p=i+1<T.linhas.length?T.linhas[i+1].t:T.dur;const t=i?l.t:0;LIN[l.id]={...l,t,span:p-t,fala:l.t+l.d}});montar()}
function quadro(g,t){g.setTransform(1,0,0,1,0,0);g.globalAlpha=1;g.globalCompositeOperation='source-over';const s=CENAS.find(s=>t>=s.a&&t<s.b)||CENAS[CENAS.length-1];s.fn(g,t,t-s.a,cl((t-s.a)/(s.b-s.a)));g.setTransform(1,0,0,1,0,0);legenda(g,t)}
