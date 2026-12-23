#define WHEEL 0.0
//#include car
vec2 map(vec3 p){vec2 r=carSDF(p);return un(r,vec2(p.y,0.));}
vec3 nor(vec3 p){vec2 e=vec2(.0025,-.0025);return normalize(e.xyy*map(p+e.xyy).x+e.yyx*map(p+e.yyx).x+e.yxy*map(p+e.yxy).x+e.xxx*map(p+e.xxx).x);}
vec3 neonA(){return .55+.45*cos(uTime*.18+vec3(0,2.1,4.2));}
vec3 env(vec3 o,vec3 d){vec3 c=mix(vec3(.012,.012,.03),vec3(.03,.02,.06),d.y*.5+.5);
 if(d.y>.02){vec2 q=o.xz+d.xz*(3.2-o.y)/d.y;float r=length(q);float fade=exp(-r*.2);
  // colmeia de LED no teto
  vec2 h=q*.62;vec2 s=vec2(1,1.7320508);vec2 a=mod(h,s)-s*.5,b=mod(h-s*.5,s)-s*.5;vec2 g=dot(a,a)<dot(b,b)?a:b;g=abs(g);float e=.5-max(dot(g,normalize(s)),g.x);
  c+=vec3(1.,.98,.95)*smoothstep(.05,.02,e)*fade*.95;}
 float an=atan(d.x,d.z);float st=smoothstep(.03,.0,abs(d.y-.05-.02*sin(an*3.)));c+=neonA()*st*.7+neonA().zxy*smoothstep(.02,0.,abs(d.y-.17))*.9;
 return c;}
float march(vec3 o,vec3 d,float mx,out float m){float t=0.;m=-1.;for(int i=0;i<90;i++){vec2 r=map(o+d*t);if(r.x<.0015*(1.+t*.3)){m=r.y;return t;}t+=r.x*.85;if(t>mx)break;}return mx;}
vec3 shade(vec3 p,vec3 d,float m,float lite){
 vec3 n=nor(p),r=reflect(d,n);float fr=pow(1.-max(dot(n,-d),0.),4.);
 float ao=clamp(map(p+n*.12).x/.12,0.,1.)*.7+.3;
 float up=max(n.y,0.);vec3 na=neonA();
 if(m<.5)return vec3(0);
 if(m<1.5){vec3 b=mix(vec3(.75,.015,.03),vec3(.04,.12,.8),.5+.5*sin(uTime*.12-1.2));b=mix(b,b.zxy,fr*.5);b*=1.+1.6*pow(max(dot(n,normalize(vec3(.3,.9,.2))),0.),3.);
  float fl=pow(h31(floor(p*190.)),22.)*.12;return (b*(up*.95+.32)+b*fl)*ao+env(p,r)*(.14+.7*fr)*ao;}
 if(m<2.5)return vec3(.01)+env(p,r)*(.18+.75*fr);
 if(m<3.5)return vec3(.02)*(up+.4)*ao;
 if(m<4.5)return vec3(.5)*(.12+up*.5)*ao+env(p,r)*.55;
 if(m<5.5)return vec3(1.,.97,.9)*1.5;
 if(m<6.5)return vec3(1.6,.05,.06);
 return vec3(.012)+env(p,r)*.06;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;
 float a=uTime*.22+uTilt.x*.8+.6;float el=1.35-uTilt.y*.45;
 vec3 ta=vec3(0,.72,0),ro=ta+vec3(sin(a)*7.4,el,cos(a)*7.4);
 vec3 f=normalize(ta-ro),s=normalize(cross(f,vec3(0,1,0))),u=cross(s,f);vec3 d=normalize(p.x*s+(p.y+.06)*u+1.62*f);
 float m;float t=march(ro,d,30.,m);vec3 c;
 if(m<-.5)c=env(ro,d);
 else{vec3 q=ro+d*t;
  if(m<.5){ // piso espelhado
   vec3 r=vec3(d.x,-d.y,d.z);vec2 w=vec2(n2(q.xz*9.),n2(q.xz*9.+7.))-.5;r=normalize(r+vec3(w.x,0,w.y)*.03);
   float m2;float t2=march(q+vec3(0,.01,0),r,14.,m2);vec3 rc=m2>.5?shade(q+r*t2,r,m2,0.):env(q,r);
   float fr=.22+.6*pow(1.-abs(d.y),5.);float ao=smoothstep(-.05,.9,carSDF(q+vec3(0,.05,0)).x);
   c=rc*fr+vec3(.012,.012,.02)*ao;
   float un=exp(-max(carSDF(q+vec3(0,.12,0)).x,0.)*3.2);c+=neonA()*un*.75;      // neon embaixo
   float ring=abs(length(q.xz)-3.);c+=neonA().zxy*(smoothstep(.035,.0,ring)*1.4+.06*exp(-ring*5.));
   c=mix(c,vec3(.012,.012,.03),1.-exp(-max(t-9.,0.)*.12));
  }else c=shade(q,d,m,1.);}
 c+=neonA()*.03*exp(-abs(p.y+.15)*5.);
 c=c/(1.+c*.55);c=pow(c,vec3(.72));
 finish(c);}
