// Arte 8K + mapa de profundidade: paralaxe 3D, luz viva e partículas entre as camadas.
uniform sampler2D uImg;
uniform sampler2D uDep;
uniform float uAspect; // largura/altura da imagem
vec2 cover(vec2 p){float s=uFull.x/uFull.y;vec2 k=s<uAspect?vec2(s/uAspect,1.):vec2(1.,uAspect/s);return .5+(p-.5)*k*(1.-.085*uDepthAmt);}
float dep(vec2 u){return texture(uDep,clamp(u,.001,.999)).r;}
// partículas arredondadas em grade; vel = queda/subida, sw = balanço
float dots(vec2 p,float n,float vel,float sw,float size,float soft,float seed,out vec2 id,out vec2 loc){
 p*=n;p.y+=uTime*vel;float col=floor(p.x);p.y+=h11(col+seed)*37.;id=floor(p);vec2 f=fract(p)-.5;vec2 r=h22(id+seed);
 vec2 c=(r-.5)*.55+vec2(sin(uTime*(.6+r.x)+r.y*TAU)*sw,0.);loc=f-c;return smoothstep(size,size*soft,length(loc))*step(.45,h21(id+seed*3.1));}
vec4 fx(vec2 p,float d){
 vec3 col=vec3(0);float al=0.;vec2 id,lo;
 for(int i=0;i<4;i++){
  float z=float(i)/3.;                      // 0 longe, 1 perto
  float vis=smoothstep(-.12,.12,z+.12-d);    // fica atrás do que está mais perto
  vec2 q=p+uTilt*.07*z*uDepthAmt;float s=float(i)*7.7+1.;
#if FX==1   // chuva
  float n=mix(34.,11.,z);vec2 r=q*vec2(n,n*.13);r.x+=q.y*n*.09;r.y+=uTime*mix(1.6,2.6,z)+h11(floor(r.x)+s)*9.;
  vec2 c=fract(r)-.5;float a=smoothstep(.075,0.,abs(c.x))*smoothstep(.5,.1,abs(c.y))*step(.52,h21(floor(r)+s));
  col+=vec3(.75,.86,1.)*a*vis*mix(.16,.34,z);
#elif FX==2 // neve
  float a=dots(q,mix(15.,4.,z),mix(.7,.5,z),.18,mix(.15,.1,z),.1,s,id,lo);col+=vec3(.95,.98,1.)*a*vis*mix(.55,.8,z);
#elif FX==3 || FX==4 // pétalas e folhas
  float n=mix(11.,3.6,z);vec2 g=q*n;g.x+=uTime*.28*(1.+z);g.y+=uTime*mix(.7,.55,z);g.x+=sin(g.y*.8+s)*.4;
  id=floor(g);vec2 f=fract(g)-.5,h=h22(id+s);f-=(h-.5)*.5;float an=uTime*(.8+h.x)+h.y*TAU;f=rot(an)*f;f.y/=.35+.65*abs(cos(an*1.3+h.x*5.));
  float w=.085*(1.-f.x*f.x*30.);float a=smoothstep(.02,-.02,abs(f.y)-max(w,0.))*smoothstep(.19,.16,abs(f.x))*step(.62,h21(id+s*2.));
#if FX==3
  vec3 k=mix(vec3(1,.62,.76),vec3(1,.88,.93),h.x);
#else
  vec3 k=mix(vec3(.85,.25,.06),vec3(1,.72,.15),h.x);
#endif
  a*=vis*.92;col=mix(col,k*(.75+.35*abs(cos(an))),a);al=al+(1.-al)*a;
#elif FX==5 // brasas
  float a=dots(vec2(q.x+sin(q.y*5.+uTime*.8+s)*.03,q.y),mix(16.,6.,z),-mix(.9,1.2,z),.3,mix(.1,.075,z),0.,s,id,lo);
  float fl=.55+.45*sin(uTime*9.*h21(id)+id.x);col+=mix(vec3(1,.28,.04),vec3(1,.75,.3),h21(id+2.))*a*fl*vis*1.3;
#elif FX==6 // estrelas
  if(i==0)col+=starField(q,16.)*smoothstep(.42,.12,d);
  if(i==1){float t=uTime*.16,k=floor(t);t=fract(t);vec2 a=vec2(h11(k)*1.2-.1,.45+h11(k+9.)*.5),v=normalize(vec2(-.8,-.42));vec2 w=q-(a+v*t*2.2);
   float along=dot(w,-v),ac=abs(dot(w,vec2(-v.y,v.x)));col+=vec3(.8,.9,1)*smoothstep(.0035,0.,ac)*smoothstep(.28,0.,along)*step(0.,along)*smoothstep(.5,.3,t)*smoothstep(.45,.15,d);}
#elif FX==7 // neblina
  float f=fbm(q*vec2(2.2,3.6)*mix(1.4,.8,z)+vec2(uTime*(.05+.06*z),s));float a=smoothstep(.42,.9,f)*vis*.3*smoothstep(1.,.25,p.y);
  col=mix(col,vec3(.8,.87,.95),a);al=al+(1.-al)*a;
#elif FX==8 // bolhas
  float a=dots(q,mix(13.,4.5,z),-mix(.6,.75,z),.14,.13,.75,s,id,lo);float r=length(lo);
  col+=vec3(.7,.93,1.)*a*vis*(.12+.75*smoothstep(.07,.125,r)+smoothstep(.035,0.,length(lo-vec2(-.045,.05))));
#elif FX==9 // vaga-lumes
  vec2 g=q*mix(9.,4.,z)+vec2(sin(uTime*.3+s),cos(uTime*.23+s))*.8;id=floor(g);vec2 h=h22(id+s);
  vec2 f=fract(g)-.5-.28*vec2(sin(uTime*(.5+h.x)+h.y*TAU),cos(uTime*(.4+h.y)+h.x*TAU));float r=length(f);
  float a=(smoothstep(.05,0.,r)+.35*smoothstep(.2,0.,r))*step(.55,h21(id+s))*(.5+.5*sin(uTime*(1.+2.*h.x)+h.y*TAU));
  col+=mix(vec3(.75,1,.35),vec3(.4,1,.85),h.x)*a*vis;
#elif FX==10 // linhas de velocidade
  vec2 c=q-vec2(.5*uFull.x/uFull.y,.52);float an=atan(c.y,c.x)/TAU*mix(90.,46.,z),r=length(c);float k=floor(an);
  float ph=fract(h11(k+s)+uTime*(.9+h11(k+3.)));float a=smoothstep(.5,.1,abs(fract(an)-.5))*step(.8,h11(k*1.7+s))*smoothstep(.12,0.,abs(r-ph*1.1))*smoothstep(.22,.6,r);
  col+=vec3(.95,.97,1.)*a*.38;
#else // poeira de luz
  float a=dots(q,mix(13.,4.,z),-mix(.13,.18,z),.35,mix(.055,.085,z),0.,s,id,lo);
  col+=vec3(1,.9,.72)*a*vis*(.35+.35*sin(uTime*(1.+h21(id))+h21(id+5.)*TAU))*mix(1.,.5,z);
#endif
 }
 return vec4(col,al);}
void main(){
 vec2 uv=FC/uFull;
 vec2 idle=vec2(sin(uTime*.45),cos(uTime*.33))*.28;            // move mesmo com o celular parado
 vec2 t=clamp(uTilt+idle,-1.2,1.2)*.034*uDepthAmt;t.y*=.6;
 vec2 base=cover(uv);base=.5+(base-.5)*(1.-.012*(1.+sin(uTime*.21))*uDepthAmt);
 // marcha no mapa de profundidade: acha o ponto visível em cada pixel
 vec2 dir=vec2(t.x,t.y);float d=1.;vec2 p=base;
 const int N=14;float prev=1.;vec2 pp=base;
 for(int i=0;i<=N;i++){d=1.-float(i)/float(N);p=base-dir*(d-.45);float m=dep(p);
  if(m>=d){float a=m-d,b=prev-dep(pp);float k=clamp(a/(a+max(b,0.)+1e-4),0.,1.);p=mix(p,pp,k);break;}prev=d;pp=p;}
 d=dep(p);
 vec2 iv=vec2(p.x,1.-p.y);iv=clamp(iv,.0005,.9995);
#if FX==8
 iv+=vec2(sin(iv.y*26.+uTime*1.1),cos(iv.x*20.+uTime*.9))*.0016*uFxAmt; // refração da água
#endif
 vec3 c=texture(uImg,iv).rgb;
 // luzes (neon, faróis, fogo) respiram
 float mx=max(c.r,max(c.g,c.b)),mn=min(c.r,min(c.g,c.b));float glow=smoothstep(.55,1.,mx)*(.35+.65*smoothstep(.2,.7,mx-mn));
 vec3 bl=textureLod(uImg,iv,5.).rgb;
 float pul=.5+.5*sin(uTime*1.7+iv.y*7.+iv.x*4.);
 c+=c*glow*pul*.2*uFxAmt+bl*bl*(.10*pul)*uFxAmt;
 // reflexo de luz que varre a cena seguindo o relevo
 float sw=fract(uTime*.07)*3.4-.9;float band=smoothstep(.22,0.,abs(uv.x*.55+uv.y-sw+(d-.5)*.35));c+=c*band*.17*uFxAmt;
 vec4 f=fx(vec2(FC.x,FC.y)/uFull.y,d);
 c=mix(c,f.rgb/max(f.a,1e-3),f.a*uFxAmt*step(.001,f.a))+f.rgb*(1.-step(.001,f.a))*uFxAmt;
 vec2 v=uv-.5;c*=1.-dot(v,v)*.35;
 finish(c);}
