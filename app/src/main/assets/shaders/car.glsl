// Carro esportivo rebaixado, frente em +z, apoiado em y=0. Retorna (dist, material).
// 1 pintura 2 vidro 3 pneu 4 roda 5 farol 6 lanterna 7 preto
float bx(vec3 p,vec3 b,float r){vec3 q=abs(p)-b+r;return length(max(q,0.))+min(max(q.x,max(q.y,q.z)),0.)-r;}
float smin(float a,float b,float k){float h=max(k-abs(a-b),0.)/k;return min(a,b)-h*h*k*.25;}
vec2 un(vec2 a,vec2 b){return a.x<b.x?a:b;}
float cylx(vec3 p,float r,float h){vec2 d=abs(vec2(length(p.yz),p.x))-vec2(r,h);return min(max(d.x,d.y),0.)+length(max(d,0.));}
vec2 carSDF(vec3 p){
 float bound=bx(p-vec3(0,.6,0),vec3(1.05,.62,2.35),.1);if(bound>.6)return vec2(bound,1.);
 vec3 q=vec3(abs(p.x),p.yz);
 float taper=.13*smoothstep(.9,2.3,abs(p.z));
 float top=.7-.2*smoothstep(.7,2.25,p.z)-.03*smoothstep(-1.2,-2.2,p.z);
 vec3 b=p;float yb=b.y-.12;float hh=(top-.12)*.5;
 float body=bx(vec3(b.x,yb-hh,b.z),vec3(.96-taper-.05*smoothstep(.35,.7,p.y),hh,2.2),.14);
 body+=.018*smoothstep(.03,0.,abs(p.y-.42-.03*p.z))*step(abs(p.z),1.7);            // vinco lateral
 // para-lamas musculosos
 for(int i=0;i<2;i++){vec3 w=q-vec3(.8,.34,i==0?1.38:-1.36);body=smin(body,(length(w*vec3(1.15,1.,.62))-(i==0?.385:.42))*.8,.16);}
 body=max(body,.1-p.y);
 // cabine
 float k=clamp((p.y-.62)/.5,0.,1.);
 vec3 c=p-vec3(0,.8,-.25);float cw=.78-.24*k;float front=1.05-.72*k,back=1.15-.6*k;
 float cz=c.z>0.?c.z-front:-c.z-back;
 float cab=max(max(abs(c.x)-cw,cz*.78),abs(c.y)-.33);cab=max(cab,length(vec2(c.x*.7,c.y+.55))-.91);cab-=.03;
 float shell=smin(body,cab+.012,.07);
 float dw=1e3;
 for(int i=0;i<2;i++){float z=i==0?1.36:-1.34;dw=min(dw,cylx(q-vec3(1.,.31,z),.345,.34));}
 shell=max(shell,-dw);
 shell=min(shell,bx(q-vec3(0,.1,2.12),vec3(.86,.035,.18),.02));                    // spoiler dianteiro
 shell=min(shell,bx(q-vec3(.95,.12,0),vec3(.05,.045,.95),.02));                     // saias
 shell=min(shell,bx(p-vec3(0,.98,-2.05),vec3(.85,.018,.16),.015));                  // aerofólio
 shell=min(shell,bx(q-vec3(.55,.83,-2.03),vec3(.02,.15,.07),.01));
 vec2 r=vec2(shell,1.);
 float win=max(cab-.004,-(p.y-.73));
 if(win<shell+.012&&p.y>.72&&p.y<1.07)r.y=2.;
 if(abs(q.x-.55)>.0&&r.y==2.&&abs(p.z+.35)<.035&&q.x>.4)r.y=7.;
 // rodas
 for(int i=0;i<2;i++){vec3 w=q-vec3(.85,.31,i==0?1.36:-1.34);float ty=cylx(w,.3,.12)-.01;
  float rim=max(cylx(w-vec3(.03,0,0),.262,.115),-(cylx(w-vec3(.13,0,0),.235,.055)));ty=max(ty,-cylx(w-vec3(.1,0,0),.265,.1));
  float a=atan(w.y,w.z)-uTime*WHEEL*sign(1.);float sp=mod(a,TAU/10.)-TAU/20.;float rr=length(w.yz);
  float spoke=max(max(abs(sp*rr)-.02,rr-.25),abs(w.x-.09)-.02);rim=min(rim,spoke*.8);rim=min(rim,cylx(w-vec3(.09,0,0),.05,.03));
  r=un(r,vec2(ty,3.));r=un(r,vec2(rim,4.));}
 // luzes
 if(r.y==1.){
  if(p.z>1.7&&abs(p.y-.44-.05*q.x)<.045&&q.x>.38)r.y=5.;
  if(p.z<-2.1&&abs(p.y-.5)<.03&&q.x<.8)r.y=6.;
  if(p.z>2.1&&p.y<.33&&p.y>.17&&q.x<.62)r.y=7.;
  if(p.z<-2.1&&p.y<.3)r.y=7.;}
 return r;}
