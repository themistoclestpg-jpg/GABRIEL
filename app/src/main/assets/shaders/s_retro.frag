#define WHEEL 26.0
//#include car
vec3 nor(vec3 p){vec2 e=vec2(.004,-.004);return normalize(e.xyy*carSDF(p+e.xyy).x+e.yyx*carSDF(p+e.yyx).x+e.yxy*carSDF(p+e.yxy).x+e.xxx*carSDF(p+e.xxx).x);}
vec3 sky(vec2 p,float hz){float y=p.y-hz;vec3 c=mix(vec3(.95,.18,.5),vec3(.07,.01,.2),smoothstep(0.,.75,y));c=mix(c,vec3(.01,.0,.06),smoothstep(.4,1.2,y));
 c+=starField(p+uTilt*.01,14.)*smoothstep(.25,.8,y);
 vec2 s=p-vec2(uTilt.x*-.02,hz+.3);float r=length(s);float cut=smoothstep(-.004,.004,sin((s.y-uTime*.02)*85.)+ .2+s.y*7.);
 float disk=smoothstep(.302,.298,r)*max(cut,step(.12,s.y));c=mix(c,mix(vec3(1,.12,.5),vec3(1,.88,.25),smoothstep(-.25,.28,s.y)),disk);c+=vec3(1,.25,.5)*.35*exp(-max(r-.3,0.)*5.);
 for(int i=0;i<2;i++){float k=float(i);float x=p.x*(3.2+k*2.)+uTilt.x*(.12+.1*k)+k*7.;float h=(.05+.16*(1.-k*.45)*n2(vec2(x*1.4,k))+.05*n2(vec2(x*5.,3.)))*smoothstep(.0,.35,abs(p.x)+.12);
  float m=smoothstep(.003,-.003,y-h);vec3 mc=mix(vec3(.12,.02,.22),vec3(.03,.0,.1),k);mc+=vec3(.2,.9,1.)*smoothstep(.006,.0,abs(y-h))*.6;c=mix(c,mc,m);}
 return c;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;float hz=-.02;
 vec3 ro=vec3(uTilt.x*1.1,2.1+uTilt.y*.3,-9.2);float pitch=-.0;vec3 d=normalize(vec3(p.x,p.y-hz,1.55));
 d.xy=rot(uTilt.x*.03)*d.xy;
 vec3 c=sky(p,hz);float sp=uTime*17.;
 float tg=1e4;
 if(d.y<-.001){tg=-ro.y/d.y;vec3 q=ro+d*tg;vec2 g=vec2(q.x,q.z+sp);float w=.02+tg*.0025;
  vec3 gc=vec3(.03,.0,.09);
  float road=smoothstep(3.7,3.6,abs(q.x));
  vec2 l=abs(fract(g/2.4)-.5)*2.4;l=1.2-l;float ln=max(smoothstep(w*2.2,w*.4,abs(l.x)),smoothstep(w*3.,w*.5,abs(l.y)));
  gc+=vec3(1,.12,.75)*ln*(1.-road);gc+=vec3(.9,.1,.7)*.12*(1.-road);
  vec3 rc=vec3(.025,.012,.05)+vec3(.35,.08,.2)*exp(-abs(q.x)*.5)*smoothstep(6.,60.,tg)*.8;
  rc+=vec3(.1,.95,1.)*smoothstep(.12,.03,abs(abs(q.x)-3.45))*1.2;
  rc+=vec3(1.,.9,.6)*smoothstep(.09,.04,abs(abs(q.x)-1.2))*step(.5,fract(g.y*.16));
  gc=mix(gc,rc,road);
  vec2 cs=q.xz/vec2(1.2,2.5);float sh=smoothstep(.6,1.1,length(cs));gc*=mix(.15,1.,sh);
  gc+=vec3(1,.05,.12)*exp(-length((q.xz-vec2(0,-3.2))*vec2(.9,.9)))*1.1+vec3(.6,.1,1.)*exp(-max(length(cs)-.9,0.)*4.)*.5*step(.6,sh+.3);
  c=mix(c,gc,exp(-tg*.012));}
 // postes neon na beira da pista
 for(int i=0;i<9;i++){float z=float(i)*9.-mod(sp,9.)-4.;float zz=z-ro.z;if(zz<.5)continue;for(int s=-1;s<=1;s+=2){vec2 a=vec2((float(s)*4.6-ro.x)/zz*1.55,hz+(0.-ro.y)/zz*1.55),b=vec2(a.x,hz+(3.4-ro.y)/zz*1.55);
  vec2 pa=p-a,ba=b-a;float h=clamp(dot(pa,ba)/dot(ba,ba),0.,1.);float dd=length(pa-ba*h)*zz;vec3 k=s<0?vec3(.1,.9,1.):vec3(1.,.15,.7);c+=k*(smoothstep(.07,.03,dd)+.10/(1.+dd*dd*22.))*exp(-zz*.022);}}
 // carro
 float t=5.;bool hit=false;vec2 r;float sway=sin(uTime*.6)*.55;vec3 off=vec3(sway,.02*sin(uTime*13.)*.3,0);
 for(int i=0;i<56;i++){vec3 q=ro+d*t-off;q.xz=rot(-cos(uTime*.6)*.05)*q.xz;r=carSDF(q);if(r.x<.004){hit=true;break;}t+=r.x*.85;if(t>14.)break;}
 if(hit&&t<tg){vec3 q=ro+d*t-off;q.xz=rot(-cos(uTime*.6)*.05)*q.xz;vec3 n=nor(q),rf=reflect(d,n);float fr=pow(1.-max(dot(n,-d),0.),3.);
  vec3 e=mix(vec3(.25,.03,.3),vec3(1.,.3,.5),smoothstep(-.1,.3,rf.y))*smoothstep(1.,.1,rf.y)+vec3(1.,.7,.35)*pow(max(rf.z,0.),12.)*1.2;
  vec3 k=vec3(.03,.02,.07)+max(n.y,0.)*vec3(.16,.05,.22);
  if(r.y<1.5)k=k*1.4+e*(.18+.6*fr);else if(r.y<2.5)k=vec3(.01)+e*(.15+.6*fr);else if(r.y<3.5)k=vec3(.012);else if(r.y<4.5)k=vec3(.2)+e*.3;else if(r.y<5.5)k=vec3(1);else if(r.y<6.5)k=vec3(2.,.12,.2);else k=vec3(.012,.008,.02);
  k+=vec3(.1,.9,1.)*pow(max(-n.x*sign(-q.x),0.),3.)*.12;c=k;}
 vec2 tl=p-vec2((off.x-ro.x)/7.*1.55,hz+(.5-ro.y)/7.*1.55);c+=vec3(1,.08,.18)*.022/(.02+dot(tl*vec2(.7,3.),tl*vec2(.7,3.)));
 c=min(c,1.);c=mix(c,c*c*(3.-2.*c),.35);finish(c);}
