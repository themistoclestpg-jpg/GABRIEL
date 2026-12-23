// Arte 8K viva: paralaxe por profundidade + efeitos que reagem à cena.
// uDep: R = profundidade (1 = perto), G = chão, B = região que se move (céu, fogo, água, fundo).
// Cada efeito do catálogo vira um #define FX_*; LIGHT é a fonte de luz (ou ponto de fuga) da arte.
uniform sampler2D uImg;
uniform sampler2D uDep;
uniform float uAspect; // largura/altura da imagem
#if defined(FX_AURA_GOLD)
#define AURA vec3(1.,.62,.10)
#elif defined(FX_AURA_BLUE)
#define AURA vec3(.12,.50,1.)
#elif defined(FX_AURA_RED)
#define AURA vec3(1.,.10,.05)
#elif defined(FX_AURA_PURPLE)
#define AURA vec3(.62,.12,1.)
#elif defined(FX_AURA_GREEN)
#define AURA vec3(.10,1.,.45)
#endif
#ifndef LIGHT
#define LIGHT vec2(.5,.7)
#endif
vec2 cover(vec2 p){float s=uFull.x/uFull.y;vec2 k=s<uAspect?vec2(s/uAspect,1.):vec2(1.,uAspect/s);return .5+(p-.5)*k*(1.-.085*uDepthAmt);}
vec3 maps(vec2 u){return texture(uDep,clamp(vec2(u.x,1.-u.y),.002,.998)).rgb;} // textura começa em cima
float dep(vec2 u){return maps(u).r;}
vec3 tex(vec2 p){return texture(uImg,clamp(vec2(p.x,1.-p.y),.0005,.9995)).rgb;}
vec3 blur(vec2 p,float l){return textureLod(uImg,clamp(vec2(p.x,1.-p.y),.02,.98),l).rgb;}
float lum(vec3 c){return dot(c,vec3(.3,.55,.15));}
float front(float z,float d){return smoothstep(-.12,.12,z+.12-d);} // some atrás do que está mais perto

// ---------- movimento da própria imagem ----------
vec3 flowTex(vec2 p,vec2 v,float sp,float m){ // duas fases cruzadas: anda sem parar e sem salto
 float a=fract(uTime*sp),b=fract(uTime*sp+.5),w=abs(2.*a-1.);
 vec2 pa=p-v*(a-.5),pb=p-v*(b-.5);pa=mix(p,pa,m*smoothstep(.0,.5,maps(pa).b));pb=mix(p,pb,m*smoothstep(.0,.5,maps(pb).b));
 return mix(tex(pa),tex(pb),w);}

// ---------- chuva ----------
float streak(vec2 q,float n,float len,float spd,float wid,float sl,float seed){
 q.x+=q.y*sl;float cx=q.x*n,c=floor(cx);float r=h11(c+seed),r2=h11(c*1.31+seed+7.);
 float y=q.y/len+uTime*spd/len*(.85+.3*r)+r*31.;float k=floor(y),f=y-k;float h=h21(vec2(c,k)+seed);
 float x=(fract(cx)-.5-(h21(vec2(k,c)+seed)-.5)*.7)/n;float L=.35+.6*fract(h*7.3);
 float body=smoothstep(0.,.05,f)*smoothstep(L,.04,f);        // cabeça nítida embaixo, rastro sumindo em cima
 return smoothstep(wid,wid*.15,abs(x))*body*step(h,.40)*(.25+.75*r2)*(.5+.5*h21(vec2(k,c*3.)+seed));}
// ondulações de pingos no chão: xy = desvio do reflexo, z = brilho do anel, w = respingo
vec4 splash(vec2 q,float n,float seed){
 vec4 o=vec4(0);vec2 g=q*vec2(n,n*2.6);
 for(int j=0;j<2;j++){float s=seed+float(j)*19.;vec2 gg=g+float(j)*vec2(.5,.37);vec2 id=floor(gg);float r=h21(id+s);float t=uTime*(1.1+.5*r)+r*9.;float k=floor(t),ph=t-k;
  vec2 h=h22(id+k*3.7+s);vec2 f=fract(gg)-.5-(h-.5)*.45;float e=length(f),R=.04+ph*(.14+.16*h.x);float fade=(1.-ph)*(1.-ph)*step(.62,h21(id+k*1.9+s));float fo=step(.55,h21(id+k*2.3+s))*fade;
  float ring=smoothstep(.05,0.,abs(e-R))+.5*smoothstep(.035,0.,abs(e-R*.55));
  o.xy+=normalize(f+1e-4)*ring*fade;o.z+=ring*fade*smoothstep(-.1,.25,f.y+.12);
  for(int i=0;i<3;i++){vec2 u=h22(id+k*1.3+float(i)*8.1+s);vec2 dr=f-vec2((u.x-.5)*.9*ph,ph*(.7+1.3*u.y)-ph*ph*2.6);dr.y*=.42;o.w+=smoothstep(.022,.006,length(dr))*fo;}
  o.w+=smoothstep(.030,.0,abs(f.x))*smoothstep(.0,.03,f.y)*smoothstep(.55*(1.-ph),.0,f.y)*smoothstep(.35,.0,ph)*fo*.8;}   // jato central
 return o;}
// gotas na lente: xy = refração, z = máscara
vec3 lens(vec2 q){
 vec3 o=vec3(0);
 {vec2 g=q*9.;vec2 id=floor(g);vec2 h=h22(id+4.);float l=fract(uTime*.045*(1.+h.x)+h.y);float k=floor(uTime*.045*(1.+h.x)+h.y);h=h22(id+k*5.1);vec2 f=fract(g)-.5-(h-.5)*.55;f.x*=1.+.25*h.y;
  float R=(.05+.15*h21(id+k+3.))*smoothstep(1.,.8,l)*smoothstep(0.,.03,l)*step(.80,h21(id+k*2.+9.));float m=smoothstep(R,R*.75,length(f))*step(.02,R);o+=vec3(f/max(R,.02)*m,m);}
 {vec2 g=q*vec2(5.5,1.15);float c=floor(g.x);float r=h11(c+31.);g.y+=r*17.;float t=uTime*(.09+.07*r)+r*5.;float k=floor(t);t-=k;float x=fract(g.x)-.5-(h11(c+k*3.)-.5)*.5-.06*sin(q.y*22.+c)-.03*sin(q.y*51.);
  float slip=t+.04*sin(t*40.+r*9.);float y=q.y-(1.08-slip*1.25);float on=step(.55,h11(c*2.3+k*7.+1.));
  vec2 f=vec2(x/5.5,y*(y>0.?.55:1.));float R=.0155;float m=smoothstep(R,R*.7,length(f))*on;o+=vec3(f/R*m,m);
  float tr=smoothstep(.007,.002,abs(x/5.5))*step(0.,y)*smoothstep(.32,0.,y)*on;vec2 b=vec2(x/5.5,(fract(q.y*46.)-.5)/46.);float bd=smoothstep(.006,.003,length(b)*(1.+1.5*h11(floor(q.y*46.)+c)))*step(0.,y)*smoothstep(.5,.05,y)*on;o+=vec3(b/.006*bd+vec2(x/5.5/.007*tr*.25,0.),max(bd,tr*.35));}
 return o;}
float flash(){float k=floor(uTime/6.5),t=fract(uTime/6.5)*6.5-h11(k+3.)*3.;return step(.35,h11(k+11.))*step(0.,t)*(exp(-t*9.)+.8*exp(-abs(t-.22)*16.)+.25*exp(-t*2.2));}

// ---------- partículas macias em grade ----------
float dots(vec2 p,float n,float vel,float sw,float size,float soft,float dens,float seed,out vec2 id,out vec2 loc){
 p*=n;float col=floor(p.x);p.y+=uTime*vel*n*(.8+.4*h11(col*1.7+seed))+h11(col+seed)*37.;id=floor(p);vec2 f=fract(p)-.5;vec2 r=h22(id+seed);
 vec2 c=(r-.5)*.5+vec2(sin(uTime*(.6+r.x)+r.y*TAU)*sw,0.);loc=f-c;size*=.55+.45*r.y;return smoothstep(size,size*soft,length(loc))*step(1.-dens,h21(id+seed*3.1));}

void over(inout vec3 c,vec3 k,float a){c=mix(c,k,clamp(a*uFxAmt,0.,1.));}

void main(){
 vec2 uv=FC/uFull,q=FC/uFull.y;float T=uTime;
 vec2 idle=vec2(sin(T*.45),cos(T*.33))*.28;            // move mesmo com o celular parado
 vec2 t=clamp(uTilt+idle,-1.2,1.2)*.034*uDepthAmt;t.y*=.6;
#ifdef FX_SPEED
 t+=vec2(sin(T*31.)*.4+sin(T*47.),sin(T*39.)+sin(T*23.)*.6)*.00035*uFxAmt; // vibração da câmera
#endif
 vec2 base=cover(uv);base=.5+(base-.5)*(1.-.012*(1.+sin(T*.21))*uDepthAmt);
 vec3 ls=vec3(0);
#ifdef FX_LENS
 ls=lens(q);base-=ls.xy*.03*uFxAmt;
#endif
 // marcha no mapa de profundidade: acha o ponto visível em cada pixel
 float d=1.;vec2 p=base;const int N=14;float prev=1.;vec2 pp=base;
 for(int i=0;i<=N;i++){d=1.-float(i)/float(N);p=base-t*(d-.45);float m=dep(p);
  if(m>=d){float a=m-d,b=prev-dep(pp);float k=clamp(a/(a+max(b,0.)+1e-4),0.,1.);p=mix(p,pp,k);break;}prev=d;pp=p;}
 vec3 M=maps(p);d=M.r;float gr=M.g,mv=M.b;
#ifdef FX_AIR
 gr=0.;       // vista do alto: não há chão perto
#endif

 // ---- desvios da imagem: água, calor, poças ----
 vec4 sp=vec4(0);
#ifdef FX_RAIN
 sp=splash(q,mix(26.,13.,smoothstep(.2,.9,d)),3.)+.7*splash(q+.31,mix(40.,21.,smoothstep(.2,.9,d)),8.);sp*=gr;
 p+=(sp.xy*vec2(.0055,.004)+gr*vec2(n2(vec2(q.x*30.,q.y*70.+T*2.))-.5,0.)*.006)*uFxAmt;
#endif
#ifdef FX_WATER // reflexo ondulando na água parada
 {float w=mv;float per=mix(120.,45.,d);p.x+=(sin(q.y*per*2.+T*2.1+3.*n2(q*9.))+.6*sin(q.y*per*3.7-T*1.6+q.x*14.))*.0026*w*uFxAmt;p.y+=sin(q.y*per+T*1.3+n2(q*6.+T*.3)*5.)*.0022*w*uFxAmt;}
#endif
#ifdef FX_SEA // debaixo d'água: tudo balança
 p+=vec2(sin(q.y*17.+T*1.0+d*3.),cos(q.x*15.+T*.8))*.0028*uFxAmt*(.4+d);
#endif
#ifdef FX_FIRE
 {vec2 hz=vec2(q.x*26.,q.y*17.-T*2.2);p.x+=(n2(hz)-.5)*.007*uFxAmt*smoothstep(.02,.5,mv+maps(p-vec2(0,.05)).b*.8);}
#endif
#ifdef FX_SWAY // pelos, folhas e tecido ao vento
 p.x+=sin(T*1.3+q.y*7.+n2(q*5.+T*.4)*4.)*.0018*uFxAmt*smoothstep(.1,.6,d)*(1.-gr);
#endif

 // ---- cor, com a parte móvel andando de verdade ----
 vec3 c;
#if defined(FX_FLOW)
 {vec2 e=vec2(n2(p*3.+T*.05)-.5,n2(p*3.+7.-T*.04)-.5);c=flowTex(p,vec2(.05,.09)+e*.12,.09,mv*uFxAmt);}
#elif defined(FX_SKY)
 c=flowTex(p,vec2(.05,.006),.045,mv*uFxAmt);
#elif defined(FX_NEBULA)
 {vec2 e=(p-LIGHT);c=flowTex(p,vec2(-e.y,e.x)*.10+vec2(n2(p*5.)-.5,n2(p*5.+9.)-.5)*.07,.05,mv*uFxAmt);}
#elif defined(FX_FIRE)
 c=flowTex(p,vec2((n2(p*8.+T*.3)-.5)*.02,.045),.55,mv*uFxAmt);
#elif defined(FX_FALL)
 c=flowTex(p,vec2(0.,-.05),.75,mv*uFxAmt);
#elif defined(FX_SPEED) // fundo e pista correm a partir do ponto de fuga
 {vec2 e=p-LIGHT;float a=fract(T*1.5),b=fract(T*1.5+.5),w=abs(2.*a-1.),m=mv*uFxAmt;c=vec3(0);float j=h21(FC);
  for(int i=0;i<5;i++){float s=(float(i)+j)*.0075;c+=mix(tex(p-e*m*((a-.5)*.15+s)),tex(p-e*m*((b-.5)*.15+s)),w);}c*=.2;}
#elif defined(FX_WAVE) // onda enrolando
 c=flowTex(p,vec2(.035,.045),.3,mv*uFxAmt);
#else
 c=tex(p);
#endif
 vec3 b5=blur(p,5.),amb=blur(vec2(.5),9.);float L0=lum(b5);

 // ---- luz ----
 float mx=max(c.r,max(c.g,c.b)),mn=min(c.r,min(c.g,c.b));float glow=smoothstep(.5,1.,mx)*(.3+.7*smoothstep(.2,.7,mx-mn));
 float pul=.5+.5*sin(T*1.7+p.y*7.+p.x*4.);
 c+=c*glow*pul*.18*uFxAmt+b5*b5*(.10*pul)*uFxAmt;
#ifdef FX_NEON // letreiros falhando
 {vec2 id=floor(vec2(p.x*7.,p.y*9.));float k=h21(id);float f=step(.72,k)*step(.55,n2(vec2(T*9.,k*90.)))*step(.45,n2(vec2(T*.5,k*40.)));c*=1.-f*glow*.75*uFxAmt;c+=b5*glow*.35*uFxAmt;}
#endif
#ifdef FX_FIRE
 {float f=.5+.5*n2(vec2(T*6.,1.));float f2=n2(vec2(T*11.,5.));vec3 h=blur(p,6.);float w=smoothstep(.0,.35,h.r-h.b);c+=c*vec3(1.,.5,.2)*w*(f*.45+f2*.25-.2)*uFxAmt;c+=c*mv*(n2(vec2(q.x*30.,q.y*22.-T*5.))-.35)*.9*uFxAmt;}
#endif
#ifdef FX_RAYS // raios de luz que atravessam o ar e param nos objetos
 {vec2 s=(LIGHT-p)/14.;vec2 x=p+s*h21(FC+fract(T)*17.);vec3 r=vec3(0);float w=1.;
  for(int i=0;i<14;i++){vec3 k=blur(x,3.);r+=k*smoothstep(.38,.95,lum(k))*w*(1.1-dep(x));w*=.93;x+=s;}
  float an=atan(p.y-LIGHT.y,p.x-LIGHT.x);float sh=.55+.9*n2(vec2(an*9.,T*.22))*n2(vec2(an*21.+4.,-T*.17));
  r=r*.085*sh*(1.15-d*.6)*uFxAmt;c+=r*max(vec3(.12),1.-c*.95)/(1.+lum(r)*.7);}
#endif
 float fl=0.;
#ifdef FX_BOLT // relâmpago: raio no céu e clarão na cena
 fl=flash();{float k=floor(T/6.5);float bx=.2+.6*h11(k+21.);float y=p.y;float x=bx+(n2(vec2(y*5.,k*7.))-.5)*.34+(n2(vec2(y*19.,k*3.))-.5)*.09+(n2(vec2(y*70.,k))-.5)*.022;float far=smoothstep(.3,.06,d)*smoothstep(.42,.55,y);
  float ds=abs(p.x-x);float x2=x+(.78-y)*(.5-h11(k+5.))*1.6;float d2=abs(p.x-x2-(n2(vec2(y*30.,k+4.))-.5)*.04)+step(.78,y);
  c+=(vec3(.85,.9,1.)*(smoothstep(.0045,.001,ds)+.6*smoothstep(.0025,.0006,d2)*smoothstep(.5,.75,y))+vec3(.35,.45,1.)*.010/(ds+.012)*.55)*far*min(fl,1.)*1.6*uFxAmt;
  c+=c*vec3(.75,.88,1.25)*fl*(1.1-d*.5)*uFxAmt+vec3(.05,.07,.12)*fl*(1.-d)*uFxAmt;}
#endif

#ifdef AURA // energia que sobe em volta do personagem
 {float j=h21(FC+fract(T)*31.),b=0.,near=0.;float wob=n2(vec2(q.x*7.,q.y*4.-T*1.7))-.5,wob2=n2(vec2(q.x*19.,q.y*9.-T*3.1))-.5;
  for(int i=0;i<14;i++){float k=(float(i)+.5+j*.6)/14.;vec2 o=vec2((wob*.20+wob2*.08)*k,-k*.23);float m=smoothstep(.38,.62,dep(p+o));m+=smoothstep(.38,.62,dep(p+o+vec2(.034*(1.-k*.6),.01)))+smoothstep(.38,.62,dep(p+o-vec2(.034*(1.-k*.6),-.01)));m/=3.;b+=m*(1.-k)/7.;near+=m*exp(-k*9.)*.21;}
  float bk=1.-smoothstep(.40,.60,d);near=min(near,1.);float tg=fbm(vec2(q.x*15.+wob*3.,q.y*5.5-T*2.6));float fl2=b*smoothstep(.30,.85,tg+b*.55);fl2*=fl2*1.5;float pl=.82+.18*sin(T*9.)*sin(T*5.3);
  vec3 a=AURA*(fl2*1.5+near*near*.35)+vec3(1.,.95,.82)*pow(fl2,2.2)*.8;a=a/(1.+.35*lum(a));c+=a*bk*pl*uFxAmt*(1.-c*.55);
  float rim=smoothstep(.0,.35,d-min(min(dep(p+vec2(.014,0)),dep(p-vec2(.014,0))),dep(p+vec2(0,.010))))*(1.-bk);c+=(AURA*.75+.06)*rim*(.4+.8*tg)*pl*uFxAmt;c+=c*AURA*(1.-bk)*.16*pl*uFxAmt;
  // faíscas de eletricidade coladas ao corpo
  float ek=floor(T*13.);vec2 eq=q*vec2(11.,15.)+vec2(ek*3.7,-T);eq+=(vec2(n2(eq*4.+3.),n2(eq*4.+40.))-.5)*.75+(vec2(n2(eq*11.+9.),n2(eq*11.+70.))-.5)*.28;
  float el=abs(n2(eq)-.5);c+=(AURA*.6+.55)*smoothstep(.022,.0,el)*near*bk*smoothstep(.52,.75,n2(q*7.+ek*5.1))*step(.62,h11(ek))*1.1*uFxAmt;
  vec2 id,lo;for(int i=0;i<3;i++){float s=float(i)*7.7+2.;float r=dots(q+vec2(sin(q.y*9.+T+s)*.02,0.),mix(20.,9.,float(i)*.5),-.42,.15,.085,0.,.4,s,id,lo);c+=(AURA*1.4+.3)*r*uFxAmt*.9;}}
#endif

 // ---- clima ----
#ifdef FX_RAIN
 {float gust=.09+.04*sin(T*.37)+.03*sin(T*.9);vec3 li=b5*1.15+blur(p,3.)*.35+amb*.5+vec3(.10,.115,.14)+fl*.5;li*=min(1.,.62/lum(li));
  // ar molhado: longe fica lavado e cinza
  float veil=(1.-d)*(.07+.09*fbm(vec2((q.x+q.y*gust)*5.,q.y*1.3+T*.9)));over(c,amb*.55+b5*.55+vec3(.07,.08,.10),veil);
  // chão encharcado: reflexos esticados na vertical
  vec3 rf=(blur(p+vec2(0,.05),4.)+blur(p+vec2(0,.12),5.)+blur(p+vec2(0,.2),5.))*.333;c+=rf*gr*(.30+.25*n2(vec2(q.x*24.,q.y*60.)))*uFxAmt;
  float r=0.;
  // chuva fina: quase toda ao longe, poucos pingos perto, em pancadas que vão e voltam
  float sq=.65+.35*sin(T*.23+q.x*1.7);
  r+=streak(q,170.,.045,1.0,.00085,gust,1.)*.34*front(.05,d);
  r+=streak(q,120.,.060,1.15,.00095,gust,2.)*.36*front(.2,d);
  r+=streak(q,80.,.085,1.4,.0011,gust*1.04,3.)*.36*front(.4,d);
  r+=streak(q,42.,.12,1.75,.0013,gust*1.08,4.)*.32*front(.65,d);
  r+=streak(q,17.,.17,2.2,.0017,gust*1.12,5.)*.24;r*=sq;
  c+=li*r*1.4*uFxAmt;
  // respingos: anéis no chão, coroa d'água e névoa na borda de cima dos objetos
  c+=(li*1.1+.03)*(sp.z*.26+sp.w*.55)*uFxAmt;
  float ed=smoothstep(.10,.32,d-dep(p+vec2(0,.013)))*(1.-gr)*smoothstep(.3,.5,d);float hop=n2(vec2(q.x*420.,q.y*300.-T*16.))*n2(vec2(q.x*190.+T*5.,T*15.));
  c+=li*ed*smoothstep(.35,.8,hop)*.45*uFxAmt;}
#endif
#ifdef FX_SPRAY // água levantada pelas rodas
 {float f=fbm(vec2((q.x-.28)*7.,q.y*6.-T*2.6))*fbm(q*13.+vec2(T*1.2,-T*3.));float a=smoothstep(.12,.42,f)*smoothstep(.12,.3,p.y)*smoothstep(.72,.4,p.y);over(c,amb+.22,a*.55*(1.1-d*.55));}
#endif
#ifdef FX_SNOW
 {float g=.10*sin(T*.31)+.05*sin(T*.83+q.y*2.);vec3 li=amb*.7+b5*.4+.42;vec2 id,lo;float a=0.;
  over(c,amb*.6+.30,(1.-d)*.16*(.4+fbm(q*vec2(3.,2.)+vec2(T*.12,T*.1))));
  for(int i=0;i<6;i++){float z=float(i)/5.;float n=mix(52.,8.5,pow(z,.8));vec2 w=q+vec2(T*(.03+.07*z)+g*(.4+z)+.02*sin(q.y*9.+T+float(i)),0.)+uTilt*.07*z*uDepthAmt;
   float s=dots(w,n,mix(.05,.20,z),.2,mix(.17,.20,z),mix(.30,.0,smoothstep(.5,1.,z)),mix(.75,.40,z),float(i)*7.7+1.,id,lo);
   a+=s*front(z,d)*mix(.70,.80,z);}
  over(c,li,min(a,1.)*.92);}
#endif
#if defined(FX_PETALS)||defined(FX_LEAVES)
 for(int i=0;i<5;i++){float z=float(i)/4.,s=float(i)*7.7+1.;vec2 g=(q+uTilt*.07*z*uDepthAmt)*mix(15.,2.7,pow(z,.8));float gu=.6+.4*sin(T*.4);
  g.x+=T*.34*(1.+z)+sin(T*.4)*.5;g.y+=T*mix(.8,.5,z);g.x+=sin(g.y*.8+s+T*.5)*.45*gu;
  vec2 id=floor(g),f=fract(g)-.5,h=h22(id+s);f-=(h-.5)*.45;float an=T*(.8+h.x)+h.y*TAU;f=rot(an)*f;float tilt=cos(an*1.3+h.x*5.);f.y/=.3+.7*abs(tilt);
  float so=z>.9?.05:.012;float x=f.x/.17;
#ifdef FX_PETALS
  float w=.088*(1.-x*x)*(1.+.35*x)-.03*smoothstep(.7,1.,x)*smoothstep(.03,0.,abs(f.y));vec3 k=mix(vec3(1,.60,.75),vec3(1,.90,.94),h.x+.35*x);
#else
  float w=.085*(1.-x*x)*(.75+.25*cos(x*17.));vec3 k=mix(vec3(.80,.20,.05),vec3(1,.70,.14),h.x);k*=1.-.35*smoothstep(.012,.0,abs(f.y))-.15*smoothstep(.02,.0,abs(fract(f.x*22.+abs(f.y)*18.)-.5)*.1);
#endif
  float a=smoothstep(so,-so,abs(f.y)-max(w,0.))*smoothstep(1.05,.92,abs(x))*step(.60,h21(id+s*2.))*front(z,d);
  k*=(.55+.55*abs(tilt))*(.55+amb*.9+b5*.25);over(c,k,a*(z>.9?.72:.95));}
#endif
#ifdef FX_EMBERS
 {vec2 id,lo;for(int i=0;i<6;i++){float z=float(i)/5.,s=float(i)*7.7+1.;vec2 w=q+uTilt*.07*z*uDepthAmt;w.x+=sin(w.y*6.-T*1.1+s)*.035+(n2(vec2(w.y*4.-T*.7,s))-.5)*.12;
   float n=mix(26.,5.,pow(z,.8));float a=dots(w,n,-mix(.10,.26,z),.25,mix(.10,.085,z),.0,mix(.55,.38,z),s,id,lo);float r=length(lo*vec2(1.6,.55));   // brasa alongada na subida
   float life=.35+.65*n2(vec2(T*5.+h21(id)*50.,id.x));float on=step(1.-mix(.55,.38,z),h21(id+s*3.1));
   c+=(vec3(1.,.82,.45)*smoothstep(.045,.0,r)*1.5+vec3(1.,.34,.05)*(smoothstep(.10,.0,r)*.8+.16*smoothstep(.36,.0,length(lo))))*on*life*front(z,d)*uFxAmt;}}
#endif
#ifdef FX_SMOKE // fumaça densa subindo e enrolando
 {vec2 w=q*vec2(2.6,2.2)-vec2(T*.10,T*.24);float f=fbm(w+1.6*vec2(fbm(w*1.7+T*.06),fbm(w*1.5+5.2)));float a=smoothstep(.40,.85,f)*(1.-smoothstep(.15,.65,d)*.92);vec3 k=b5*1.05+amb*.35+.05;over(c,k,a*.62);}
#endif
#ifdef FX_FOG
 for(int i=0;i<3;i++){float z=float(i)*.42;vec2 w=q*vec2(1.7,3.4)*mix(1.7,.8,z)+vec2(T*(.05+.06*z),float(i)*5.);float f=fbm(w+.9*fbm(w*1.6-vec2(T*.05,0.)));float a=smoothstep(.40,.92,f)*smoothstep(-.35,.35,z*.9+.1-d)*smoothstep(1.05,.12,p.y+.12*sin(q.x*4.+T*.2));over(c,amb*.95+b5*.5+.13,a*.75);}
#endif
#ifdef FX_STARS
 {float dk=smoothstep(.45,.12,L0)*smoothstep(.45,.10,d);c+=starField(q,16.)*dk*1.1*uFxAmt;
  for(int k=0;k<2;k++){vec2 g=q*(5.+4.*float(k))+float(k)*3.7,id=floor(g),f=fract(g)-.5-(h22(id)-.5)*.6;float on=step(.72,h21(id+2.3));float tw=pow(.5+.5*sin(T*(.8+2.*h21(id+5.))+h21(id)*TAU),3.);
   float cr=.0016/(abs(f.x)+.004)*smoothstep(.20,0.,abs(f.y))+.0016/(abs(f.y)+.004)*smoothstep(.20,0.,abs(f.x));c+=mix(vec3(.6,.8,1.),vec3(1.,.85,.65),h21(id+8.))*(cr*.7*smoothstep(.24,0.,length(f))+smoothstep(.03,0.,length(f)))*on*tw*dk*uFxAmt;}
  float t=T*.17,k=floor(t);t=fract(t);vec2 a=vec2(h11(k)*.7,.62+h11(k+9.)*.35),v=normalize(vec2(-.8,-.42));if(h11(k+4.)>.5){v.x=-v.x;}vec2 w=q-(a-v*.3+v*t*2.6);float al=dot(w,-v),ac=abs(dot(w,vec2(-v.y,v.x)));
  c+=(vec3(.75,.88,1.)*smoothstep(.0030,0.,ac)*smoothstep(.34,0.,al)*step(0.,al)+vec3(1.)*.00004/(dot(w,w)+.00002)*.5)*smoothstep(.55,.32,t)*smoothstep(.45,.15,d)*uFxAmt;}
#endif
#ifdef FX_SEA // cáusticas, raios da superfície, plâncton e bolhas
 {vec2 w=q*7.;float ca=0.;for(int i=0;i<3;i++){w+=vec2(sin(w.y*1.3+T*.9+float(i)),cos(w.x*1.2-T*.7+float(i)*2.));ca+=1./(1.+22.*abs(sin(w.x*.8)+cos(w.y*.9)));}ca=pow(ca*.62,2.2);
  c+=c*vec3(.7,1.,1.05)*ca*1.25*(.3+d)*smoothstep(.0,.35,L0+.1)*uFxAmt;
  float an=(q.x-.28)/(1.35-q.y);float ry=n2(vec2(an*8.+T*.12,T*.1))*n2(vec2(an*19.-T*.1,3.));c+=vec3(.35,.75,.85)*ry*smoothstep(.1,1.1,q.y)*.42*(1.1-d*.7)*uFxAmt;
  vec2 id,lo;for(int i=0;i<5;i++){float z=float(i)/4.,s=float(i)*7.7+1.;vec2 u=q+uTilt*.07*z*uDepthAmt;
   c+=vec3(.6,.9,1.)*dots(u,mix(34.,12.,z),.012,.4,.07,0.,.6,s+3.,id,lo)*.35*front(z,d)*uFxAmt;
   u.x+=sin(u.y*13.+T*1.6+s)*.007;float cl=smoothstep(.45,.7,n2(vec2(q.x*4.+s,T*.13)));  // sobem em grupos
   float R=.17*mix(.8,1.,z);float a=dots(u,mix(20.,6.,z),-mix(.11,.19,z),.10,R,.82,.45,s,id,lo);float r=length(lo)/R;float hl=smoothstep(.22,0.,length(lo/R-vec2(-.32,.36)))+.5*smoothstep(.14,0.,length(lo/R-vec2(.3,-.36)));
   c+=(vec3(.6,.92,1.)*(smoothstep(.45,.95,r)*.55+.06)+hl*1.1)*a*front(z,d)*mix(.35,1.,cl)*(.35+L0*1.4)*uFxAmt;}}
#endif
#ifdef FX_FIREFLIES
 for(int i=0;i<5;i++){float z=float(i)/4.,s=float(i)*7.7+1.;vec2 g=(q+uTilt*.07*z*uDepthAmt)*mix(12.,3.6,z)+vec2(sin(T*.3+s),cos(T*.23+s))*.8;vec2 id=floor(g),h=h22(id+s);
  vec2 f=fract(g)-.5-.27*vec2(sin(T*(.5+h.x)+h.y*TAU),cos(T*(.4+h.y)+h.x*TAU));float r=length(f);float bl=smoothstep(.15,.9,.5+.5*sin(T*(1.+2.*h.x)+h.y*TAU));
  float a=(1.4*smoothstep(.035,0.,r)+.5*smoothstep(.10,0.,r)+.20*smoothstep(.23,0.,r))*step(.5,h21(id+s))*bl;c+=mix(vec3(.80,1,.35),vec3(.35,1,.85),h.x)*a*front(z,d)*uFxAmt;}
#endif
#ifdef FX_SPEED // riscos de luz passando pela câmera
 {vec2 e=(p-LIGHT)*vec2(uAspect,1.);float r=length(e),an=atan(e.y,e.x)/TAU;for(int i=0;i<2;i++){float n=i==0?120.:54.,k=floor(an*n),s=float(i)*9.;float ph=fract(h11(k+s)-0.+T*(.8+h11(k+3.+s)));float R=ph*ph*1.1;
   float a=smoothstep(.5,.1,abs(fract(an*n)-.5))*step(.80,h11(k*1.7+s+2.))*smoothstep(.02+R*.35,0.,abs(r-R))*smoothstep(.12,.45,r)*front(.45,d);c+=(blur(LIGHT,5.)*.8+b5*.9+.12)*a*.55*uFxAmt;}}
#endif
#ifdef FX_SPARKS // faíscas arrancadas do chão
 {for(int i=0;i<26;i++){float k=float(i);float t=T*(1.1+.5*h11(k+2.))+h11(k)*7.;float n=floor(t);t-=n;vec2 h=h22(vec2(k,n));vec2 o=vec2(SPARK.x*uFull.x/uFull.y,SPARK.y);vec2 v=vec2((h.x-.35)*.75,.18+.42*h.y);vec2 a=o+v*t-vec2(0,.55)*t*t;vec2 w=v-vec2(0,1.1)*t;vec2 r=q-a;vec2 u=normalize(w);float al=dot(r,u),ac=abs(dot(r,vec2(-u.y,u.x)));
   float s=smoothstep(.0022,.0004,ac)*smoothstep(.0,-.004,al-.004)*smoothstep(-.035*length(w)*2.,0.,al);c+=mix(vec3(1.,.35,.06),vec3(1.,.93,.7),1.-t)*s*(1.-t)*1.8*uFxAmt;}}
#endif
#ifdef FX_DUST // poeira de luz com desfoque de câmera
 {vec2 id,lo;for(int i=0;i<6;i++){float z=float(i)/5.,s=float(i)*7.7+1.;vec2 w=q+uTilt*.07*z*uDepthAmt+vec2(sin(T*.2+s)*.03+(n2(q*3.+vec2(T*.1,s))-.5)*.05,0.);bool bk=i==5;
   float R=bk?.26:mix(.085,.06,z);float a=dots(w,mix(34.,bk?3.4:9.,z),-mix(.010,.030,z),.35,R,bk?.86:0.,bk?.30:.5,s,id,lo);float tw=.35+.65*pow(.5+.5*sin(T*(.7+h21(id))+h21(id+5.)*TAU),2.);
   vec3 k=blur(LIGHT,6.)*.55+b5*.7+vec3(.22,.19,.14);c+=k*a*tw*front(z,d)*(bk?.10:.62)*(1.-.75*smoothstep(.15,.6,L0))*uFxAmt;}}
#endif
#ifdef FX_SHINE // reflexo que percorre pintura, vidro e metal
 {float sw=fract(T*.085)*3.2-.9;float x=uv.x*.6+uv.y+(d-.5)*.55;float band=smoothstep(.16,0.,abs(x-sw))+.45*smoothstep(.05,0.,abs(x-sw-.22));c+=(c*.55+c*c*.6)*band*smoothstep(.25,.6,d)*(1.-gr*.6)*uFxAmt;}
#endif
#ifdef FX_HUE // cores que passeiam pela matéria
 {float a=sin(T*.35+lum(c)*4.+q.y*3.)*.55*uFxAmt;vec3 k=vec3(.57735);c=c*cos(a)+cross(k,c)*sin(a)+k*dot(k,c)*(1.-cos(a));}
#endif
#ifdef FX_LENS
 c+=(smoothstep(.35,.95,dot(ls.xy,vec2(-.5,.75)))*.32-smoothstep(.45,1.,dot(ls.xy,vec2(.4,-.8)))*.13)*min(ls.z,1.)*uFxAmt;
#endif
 vec2 v=uv-.5;c*=1.-dot(v,v)*.35;
 finish(c);}
