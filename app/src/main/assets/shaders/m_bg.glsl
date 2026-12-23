// Fundo e chão: ambiente fotografado projetado no piso, estrada synthwave, mar ou espelho d'água
uniform sampler2D uBg,uRefl,uShadow;
uniform mat4 uInv,uVP;
uniform vec2 uFull,uOff;
uniform float uNear,uShadowExt,uMove,uGroundH,uWet,uBgLod,uBgGain;
uniform vec3 uFloor,uRing,uUnder;
out vec4 o;
vec3 bg(vec3 d){return dec(textureLod(uBg,sph(d),uBgLod).rgb)*uBgGain;}
#ifdef BG_SYNTH
vec3 sky(vec3 d){float y=max(d.y,0.),x=atan(d.x,-d.z);vec3 c=mix(vec3(.95,.05,.42),vec3(.10,.012,.24),smoothstep(0.,.34,y));c=mix(c,vec3(.012,.006,.05),smoothstep(.28,.85,y));
 vec2 s=vec2(x,asin(clamp(d.y,-1.,1.))-.20);float r=length(s);float m=smoothstep(.212,.208,r);float k=(s.y+.21)/.42;float cut=smoothstep(.0,.012,abs(fract(k*9.-uTime*.12)-.5)-.5*clamp(.62-k,0.,.5)*1.25);
 vec3 sun=mix(vec3(3.4,.12,.95),vec3(4.2,2.7,.25),smoothstep(.1,.95,k));c=mix(c,sun,m*(k>.62?1.:cut));c+=vec3(1.2,.12,.45)*exp(-max(r-.2,0.)*9.)*.4;
 vec2 g=vec2(x,y)*70.;vec2 id=floor(g);float h=h21(id);vec2 f=fract(g)-.5-(vec2(h,h21(id+7.))-.5)*.6;c+=vec3(.9,.85,1.2)*smoothstep(.09,.0,length(f))*step(.86,h)*(.5+.5*sin(uTime*(1.+3.*h)+h*40.))*smoothstep(.12,.5,y);
 for(int i=0;i<2;i++){float q=float(i);float hh=(.10-.045*q)*(.35+1.1*n2(vec2(x*(7.+q*6.)+q*9.,q)))*smoothstep(.04,.45,abs(x))+.03*n2(vec2(x*40.,q))*smoothstep(.1,.4,abs(x));float e=y-hh;float z=smoothstep(.0015,-.0015,e);c=mix(c,mix(vec3(.10,.015,.20),vec3(.02,.006,.07),q),z);c+=vec3(.25,.9,1.6)*smoothstep(.004,.0,abs(e))*(.35+.4*q)*smoothstep(.05,.2,abs(x));
  vec2 w=vec2(x*46.,(hh-y)*90.);c+=vec3(.5,.1,1.)*z*q*.10*smoothstep(.12,.0,min(abs(fract(w.x+w.y*.35)-.5),abs(fract(w.x-w.y*.35)-.5)));}
 return c;}
#elif defined(RING)
// anel de luz atrás do objeto, sempre de frente para a câmera
vec3 ringAt(vec3 ro,vec3 d){vec2 f=normalize(-uCam.xz);float dn=dot(d.xz,f);if(dn<.02)return vec3(0);float t=(5.5-dot(ro.xz,f))/dn;if(t<0.)return vec3(0);vec3 p=ro+d*t;vec2 q=vec2(dot(p.xz,vec2(-f.y,f.x)),p.y-2.1);float r=length(q),e=abs(r-2.75);
 return uRing*(6.*smoothstep(.055,.025,e)+.55*exp(-e*5.)+.10*exp(-e*1.1)*(r<2.75?.6:1.));}
vec3 sky(vec3 d){return bg(d)+ringAt(uCam,d);}
#else
#define sky bg
#endif
float hgt(vec2 p){float h=0.,a=.5,f=.55;for(int i=0;i<5;i++){float an=float(i)*2.4+.5;vec2 d=vec2(cos(an),sin(an));float x=dot(p,d)*f+uTime*(1.05+.33*float(i));h+=a*(exp(sin(x)-1.)*1.3);p-=d*cos(x)*a*.3;f*=1.85;a*=.52;}return h;}
void main(){vec2 nd=(gl_FragCoord.xy+uOff)/uFull*2.-1.;vec4 a=uInv*vec4(nd,1.,1.);vec3 d=normalize(a.xyz/a.w-uCam);vec3 c;float dep=1.,al=0.;
 float t=-uCam.y/d.y;
 if(d.y<-.0008&&t<160.){vec3 p=uCam+d*t;vec2 q=p.xz-vec2(0.,uMove);float sh=0.;vec2 su=p.xz/uShadowExt*.5+.5;if(all(greaterThan(su,vec2(0)))&&all(lessThan(su,vec2(1))))sh=texture(uShadow,su).r;
  float far=smoothstep(14.,70.,t);vec3 n=vec3(0,1,0);vec3 fl;float ro=.18,wet=uWet;
#if defined(FL_SEA)
  float e=.02+t*.004;float h=hgt(p.xz);n=normalize(vec3(h-hgt(p.xz+vec2(e,0)),e*1.6,h-hgt(p.xz+vec2(0,e))));n=normalize(mix(n,vec3(0,1,0),smoothstep(20.,120.,t)*.8));fl=uFloor*(env(vec3(0,1,0),1.)*.6+.9*smoothstep(.5,1.4,h)*env(vec3(0,1,0),1.));ro=.04;wet=1.;
  float foam=smoothstep(.62,.95,sh+.35*n2(p.xz*5.+uTime)-.12);fl=mix(fl,env(vec3(0,1,0),1.)*.8,foam*.55*smoothstep(.35,.7,n2(p.xz*9.-uTime*.7)));
#elif defined(FL_WATER)
  vec2 w=p.xz;float rp=0.;for(int i=0;i<4;i++){float k=float(i),T=uTime*.32+k*.25;float c0=floor(T);vec2 ce=(vec2(h11(c0*3.1+k),h11(c0*5.3+k*2.))-.5)*6.;float r=length(w-ce),ph=fract(T);rp+=sin((r-ph*4.)*16.)*exp(-abs(r-ph*4.)*3.)*(1.-ph);}
  n=normalize(vec3((n2(w*3.+uTime*.35)-.5)*.10+rp*.035,1.,(n2(w*3.+9.-uTime*.3)-.5)*.10+rp*.035));fl=uFloor;ro=.05;
#elif defined(FL_SYNTH)
  float rd=abs(q.x);vec2 g=abs(fract(q/1.6)-.5);vec2 fw=fwidth(q/1.6)+.001;float gl=max(smoothstep(.5-.025-fw.x,.5,g.x),smoothstep(.5-.025-fw.y,.5,g.y))*smoothstep(60.,12.,t);float road=smoothstep(3.05,3.,rd);
  fl=mix(vec3(.018,.006,.05)+vec3(1.5,.10,1.25)*gl*.9,vec3(.010,.009,.016)+.006*n2(q*30.),road);
  fl+=vec3(.12,1.7,2.4)*(smoothstep(.10,.03,abs(rd-3.05))+.10*exp(-abs(rd-3.05)*3.))*1.2;float ln=fract(q.y/5.);fl+=vec3(1.7,1.4,.9)*smoothstep(.075,.05,abs(rd-1.35))*step(.5,ln)*.55;wet=mix(.35,uWet,road);n=normalize(vec3((n2(q*vec2(9.,2.))-.5)*.03,1.,(n2(q*vec2(9.,2.)+5.)-.5)*.03));ro=.22;
#elif defined(FL_MIRROR)
  fl=uFloor*env(vec3(0,1,0),1.);vec2 x=p.xz*1.1;vec2 r1=vec2(1.,1.732),ha=r1*.5;vec2 a1=mod(x,r1)-ha,b1=mod(x-ha,r1)-ha;vec2 gv=dot(a1,a1)<dot(b1,b1)?a1:b1;vec2 id=x-gv;float ed=max(abs(gv.x),dot(abs(gv),normalize(r1)));float fw=fwidth(ed)+.002;
  float pulse=.5+.5*sin(uTime*1.3-length(id)*1.6);fl+=uFloor*8.*smoothstep(.5-.012-fw,.5-.004,ed)*pulse*smoothstep(9.,2.,length(p.xz));n=normalize(vec3((n2(p.xz*24.)-.5)*.006,1.,(n2(p.xz*24.+7.)-.5)*.006));ro=.08+.10*n2(id*3.);
#else // piso da própria foto, visto da altura em que ela foi tirada
  vec3 gd=normalize(vec3(p.x,-uGroundH,p.z)-vec3(uCam.x*.0,0.,uCam.z*.0));fl=bg(gd);
#ifdef DRIVE
  float gr=n2(q*vec2(60.,9.))*.6+n2(q*vec2(22.,2.))*.4;float L0=dot(fl,vec3(.33));fl=mix(vec3(L0),fl,.5)*(.55+.75*gr);float ln=fract(q.y/7.);fl+=env(vec3(0,1,0),1.)*uBgGain*.6*smoothstep(.09,.06,abs(abs(q.x)-2.1))*step(.45,ln)*(.6+.4*gr);
#endif
  float pu=smoothstep(.42,.62,fbm(p.xz*.55+3.));n=normalize(vec3((n2(p.xz*28.)-.5)*.05*(1.-pu),1.,(n2(p.xz*28.+7.)-.5)*.05*(1.-pu)));ro=mix(.34,.05,pu);wet*=mix(.35,1.,pu);fl*=mix(1.,.55,wet*pu);
#endif
  n=normalize(mix(n,vec3(0,1,0),smoothstep(7.,26.,t)*.92));
  float nv=max(dot(-d,n),.0);float F=.04+.96*pow(1.-nv,5.);vec3 R=reflect(d,n);R.y=abs(R.y);
  fl*=1.-sh*.86;vec3 rf=env(R,ro)*(1.-.75*sh)*uBgGain*1.15;
#ifdef RING
  rf=bg(R)*2.+ringAt(p,normalize(R+vec3(n.x,0,n.z)));
#endif
#ifdef BG_SYNTH
  rf=sky(R)*.8;
#endif
  vec4 pr=uVP*vec4(p,1.);vec2 su2=pr.xy/pr.w*.5+.5+n.xz*vec2(.55,.9)/max(pr.w*.35,1.);vec4 m=textureLod(uRefl,clamp(su2,.002,.998),ro*11.);
  rf=mix(rf*uExpo,dec(m.rgb/max(m.a,.02)),clamp(m.a*1.05,0.,1.));
  float k=clamp(F+wet*.42,0.,1.);
#if defined(FL_SEA)||defined(FL_WATER)
  k=clamp(F*1.15+.10,0.,1.);
#endif
  c=mix(fl*uExpo,rf,k);c+=uUnder*smoothstep(.02,.55,sh)*(1.25-sh);
#if !defined(FL_SYNTH)
  c+=uSunCol*uExpo*pow(max(dot(R,uSun),0.),ro<.1?420.:60.)*F*(ro<.1?5.:.6);
#endif
#ifdef BG_SYNTH
  c=mix(c,sky(normalize(vec3(d.x,.004,d.z))),smoothstep(30.,150.,t));
#elif defined(FL_SEA)||defined(FL_WATER)
  c=mix(c,sky(normalize(vec3(d.x,.01,d.z)))*uExpo,smoothstep(40.,150.,t));
#elif defined(FL_MIRROR)
  c=mix(c,sky(d)*uExpo,smoothstep(4.,16.,t));
#else
  c=mix(c,bg(d)*uExpo,smoothstep(9.,30.,t)*(1.-wet*.35));
#endif
  vec4 z=uVP*vec4(p,1.);dep=clamp(z.z/z.w*.5+.5,0.,1.);al=.49*clamp(uNear/t,0.,1.);
 }else c=sky(d)
#ifndef BG_SYNTH
 *uExpo
#endif
 ;
 gl_FragDepth=dep;o=vec4(enc(c),al);}
