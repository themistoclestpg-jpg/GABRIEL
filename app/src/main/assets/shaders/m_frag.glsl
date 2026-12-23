// Material físico: metal, verniz com flocos, vidro, cristal e luz própria
in vec3 vW,vN,vO;in vec2 vUv;in float vAo;
flat in vec4 fBase,fProp;flat in vec3 fEmis;
uniform sampler2D uTexA,uTexR,uTexN;
uniform float uNear,uGlassPass,uRimAmt;
uniform vec3 uGlass,uRim;
out vec4 o;
float ggx(float nh,float a){float d=nh*nh*(a*a-1.)+1.;return a*a/(PI*d*d);}
vec3 fr(vec3 f0,float nv,float r){return f0+(max(vec3(1.-r),f0)-f0)*pow(1.-nv,5.);}
void main(){vec3 V=normalize(uCam-vW),N=normalize(vN);if(dot(N,V)<0.)N=-N;
 vec3 base=fBase.rgb;float me=fBase.a,ro=fProp.x,cc=fProp.y,kind=fProp.z,ao=vAo;
 if(fProp.w>.5){base*=pow(texture(uTexA,vUv).rgb,vec3(2.2));vec3 a=texture(uTexR,vUv).rgb;ao*=a.r;ro=clamp(ro*a.g,.05,1.);me*=a.b;
  vec3 t=texture(uTexN,vUv).rgb*2.-1.;vec3 dx=dFdx(vW),dy=dFdy(vW);vec2 ux=dFdx(vUv),uy=dFdy(vUv);vec3 a1=cross(dy,N),b1=cross(N,dx);vec3 T=a1*ux.x+b1*uy.x,B=a1*ux.y+b1*uy.y;float m=1./sqrt(max(max(dot(T,T),dot(B,B)),1e-20));N=normalize(T*m*t.x+B*m*t.y+N*t.z);}
 vec3 Nc=N;
#ifdef FLAKES
 if(cc>.5){vec3 g=vO*420.;vec3 h=h33(floor(g))-.5;float fw=length(fwidth(g));N=normalize(N+h*.22*smoothstep(3.5,.4,fw));}
#endif
 float nv=max(dot(N,V),.02);vec3 R=reflect(-V,N),c;float al=1.;
 if(kind>1.5){ // cristal maciço
  float F=.04+.96*pow(1.-nv,5.);vec3 T=refract(-V,N,1./1.45);vec3 q=refract(T,-normalize(N+T*.6),1.2);if(dot(q,q)<.01)q=T;float th=.35+1.5*nv;
  c=env(q,.10)*exp(-(1.-base)*th*2.6)*1.15+env(T,.5)*base*.35+env(R,ro)*(F+.04);c+=base*pow(1.-nv,3.)*env(-V,.6)*.8;
 }else if(kind>.5){float F=.05+.95*pow(1.-nv,5.);c=env(R,0.)*F+uGlass*env(N,1.)*.4;al=clamp(F+.42,0.,1.);
 }else{vec3 f0=mix(vec3(.04),base,me),F=fr(f0,nv,ro);
  c=env(N,1.)*base*(1.-me)*ao*(1.-F)+env(R,ro)*F*mix(1.,ao,.75);
  float a=max(ro*ro,.02);vec3 H=normalize(V+uSun);float nl=max(dot(N,uSun),0.),nh=max(dot(N,H),0.);c+=uSunCol*nl*ao*(base*(1.-me)/PI+fr(f0,max(dot(H,V),0.),ro)*min(ggx(nh,a)*.25/max(nl*nv,.08),24.));
  if(cc>0.){float n2_=max(dot(Nc,V),.02),Fc=(.04+.96*pow(1.-n2_,5.))*cc;c=c*(1.-Fc)+env(reflect(-V,Nc),.03)*Fc+uSunCol*Fc*min(ggx(max(dot(Nc,H),0.),.02)*.02,18.);}
  c+=uRim*uRimAmt*pow(1.-nv,3.)*ao*(.3+.7*max(N.y*.5+.5,0.));}
 c=c*uExpo+fEmis*1.6;
 float dist=length(uCam-vW);o=vec4(enc(c),uGlassPass>1.5?1.:uGlassPass>.5?al:.5+.5*clamp(uNear/dist,0.,1.));}
