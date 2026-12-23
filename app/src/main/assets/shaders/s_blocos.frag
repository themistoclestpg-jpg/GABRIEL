// Mundo de blocos infinito
float hgt(vec2 c){return floor(n2(c*.11)*9.+n2(c*.31+5.)*3.-3.2);}
float tree(vec2 c){return step(.965,h21(c+2.))*step(1.,hgt(c));}
float solid(vec3 c){float h=hgt(c.xz);if(c.y<=h)return h-c.y<.5?1.:2.;
 if(c.y<h+8.)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){vec2 q=c.xz+vec2(x,z);if(tree(q)>.5){float th=hgt(q);float y=c.y-th;bool ctr=x==0&&z==0;if(ctr&&y<=3.)return 3.;if(y>=3.&&y<=4.)return 4.;if(y==5.&&(x==0||z==0))return 4.;}}
 return 0.;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec3 ro=vec3(uTime*.5+.5,17.+uTilt.y*1.2,uTime*1.4);vec3 d=normalize(vec3(p.x,p.y-.42,1.15));d.xz=rot(.35+uTilt.x*.3+sin(uTime*.1)*.12)*d.xz;
 vec3 sun=normalize(vec3(.55,.42,.65));float day=.5+.5*sin(uTime*.06+1.2);float sd=max(dot(d,sun),0.);
 vec3 lo=mix(vec3(1.,.5,.35),vec3(.72,.88,1.),day),hi=mix(vec3(.16,.12,.4),vec3(.22,.5,.95),day);vec3 sk=mix(lo,hi,smoothstep(-.05,.6,d.y));
 vec3 sq=abs(d-sun*dot(d,sun));sk+=vec3(1.,.85,.5)*(smoothstep(.075,.07,max(max(sq.x,sq.y),sq.z))*1.2+pow(sd,14.)*.35);sk+=starField(p,16.)*(1.-day)*smoothstep(.1,.6,d.y);
 if(d.y>.02){vec2 q=(ro.xz+d.xz*(26.-ro.y)/d.y+uTime*1.2);float cl=step(.58,n2(floor(q/4.)*.45));sk=mix(sk,vec3(1.,.97,.95),cl*.75*smoothstep(.03,.2,d.y));}
 vec3 c=sk;vec3 cell=floor(ro),st=sign(d),dl=1./max(abs(d),vec3(1e-4)),s=(st*(cell-ro)+st*.5+.5)*dl;vec3 n=vec3(0);float t=0.;float m=0.;
 if(ro.y>14.&&d.y>=0.){m=-1.;}
 if(m>-.5)for(int i=0;i<150;i++){
  if(cell.y<15.){m=solid(cell);if(m>.5)break;}
  if(cell.y<-4.){break;}
  vec3 a=step(s.xyz,s.yzx)*step(s.xyz,s.zxy);t=dot(s,a);if(t>75.)break;s+=a*dl;cell+=a*st;n=-a*st;
 }
 float tw=(-.12+.04*sin(uTime+ro.x)-ro.y+.0)/d.y;bool water=d.y<0.&&tw>0.&&(m<.5||tw<t)&&tw<75.;
 if(m>.5&&t<75.){vec3 q=ro+d*t,f=fract(q-n*.001);vec2 u=abs(n.y)>.5?f.xz:abs(n.x)>.5?f.zy:f.xy;float px=h31(vec3(floor(u*8.),dot(cell,vec3(1.,7.,13.))));float dist=exp(-t*.05);px=mix(.5,px,dist);
  vec3 k;if(m<1.5){k=n.y>.5||u.y>.8-.12*h21(vec2(floor(u.x*8.),cell.x))?vec3(.34,.68,.2):vec3(.48,.32,.2);if(cell.y<1.)k=vec3(.86,.78,.52);if(cell.y>6.)k=vec3(.93,.96,1.);}else if(m<2.5)k=cell.y>1.?vec3(.45,.3,.19):vec3(.5);else if(m<3.5)k=vec3(.38,.25,.13);else k=mix(vec3(.16,.5,.16),vec3(1.,.6,.75),step(.55,h21(floor(cell.xz/9.))));
  k*=.78+.34*px;float df=max(dot(n,sun),0.);
  // sombra curta
  float sh=1.;vec3 o=q+n*.02;for(int i=1;i<9;i++){vec3 w=floor(o+sun*(float(i)*.55));if(w.y<15.&&solid(w)>.5){sh=.35;break;}}
  vec2 e=smoothstep(vec2(0),vec2(.05),u)*smoothstep(vec2(1),vec2(.95),u);k*=mix(1.,.86+.14*e.x*e.y,dist);
  c=k*(vec3(.42,.5,.68)*(.65+.35*n.y)+mix(vec3(1.2,.62,.35),vec3(1.05,.98,.82),day)*df*sh);c=mix(sk,c,exp(-t*t*.00055));}
 if(water){vec3 q=ro+d*tw;vec2 r=vec2(n2(q.xz*2.+uTime*.7),n2(q.xz*2.3-uTime*.6))-.5;vec3 nn=normalize(vec3(r.x*.16,1.,r.y*.16));float fr=.06+.94*pow(1.-max(dot(nn,-d),0.),4.);vec3 rf=reflect(d,nn);vec3 rk=mix(lo,hi,smoothstep(-.05,.6,rf.y))+vec3(1.,.85,.5)*pow(max(dot(rf,sun),0.),150.)*2.;vec3 b=mix(vec3(.05,.32,.5),c,m>.5?exp(-(t-tw)*.55)*.7:0.);vec3 k=mix(b,rk,fr);c=mix(sk,k,exp(-tw*tw*.00055));}
 finish(pow(c,vec3(.92)));}
