// Planeta com anéis e luas
float sph(vec3 o,vec3 d,float r){float b=dot(o,d),c=dot(o,o)-r*r,h=b*b-c;return h<0.?-1.:-b-sqrt(h);}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec3 c=starField(p+uTilt*.015,15.)+starField(rot(1.)*p+uTilt*.03,25.)*.5;float nb=fbm(p*1.6+vec2(uTime*.008,3.));c+=mix(vec3(.05,.12,.35),vec3(.5,.1,.35),fbm(p*1.1+9.))*nb*nb*1.15;
 float a=uTime*.04+uTilt.x*.45;vec3 ro=vec3(sin(a)*6.,1.15+uTilt.y*1.2,cos(a)*6.),f=normalize(-ro),s=normalize(cross(f,vec3(.28,1,0))),u=cross(s,f);vec3 d=normalize(p.x*s+(p.y-.08)*u+2.05*f);vec3 L=normalize(vec3(sin(a+1.15),.32,cos(a+1.15)));
 float t=sph(ro,d,1.);float tr=-ro.y/d.y;vec3 q=ro+d*tr;float R=length(q.xz);vec4 ring=vec4(0);
 if(tr>0.&&R>1.3&&R<2.5){float b=.35+.65*n2(vec2(R*34.,1.));b*=.55+.45*n2(vec2(R*110.,4.));b*=smoothstep(1.3,1.4,R)*smoothstep(2.5,2.4,R)*(1.-.92*smoothstep(.035,.02,abs(R-2.05)));float an=atan(q.z,q.x)+uTime*.12/R;b*=.86+.28*n2(vec2(an*60.,R*50.));float sh=sph(q,L,1.)>0.?.07:1.;ring=vec4(mix(vec3(1.,.8,.58),vec3(.65,.6,.85),smoothstep(1.4,2.4,R))*sh*1.05,b*.92);}
 if(t>0.){vec3 n=ro+d*t;float df=dot(n,L);vec3 m=n;m.xz=rot(uTime*.06)*m.xz;float w=fbm3(m*3.2+vec3(0,uTime*.01,0));float la=m.y*7.+w*1.7+.5*fbm3(m*vec3(5.,16.,5.));vec3 k=mix(vec3(.93,.62,.35),vec3(.55,.22,.2),.5+.5*sin(la));k=mix(k,vec3(1.,.88,.7),smoothstep(.35,1.,sin(la*2.3+1.)));k*=.8+.4*fbm3(m*vec3(9.,30.,9.));vec3 st=m-normalize(vec3(.7,-.32,.6));float sp=length(st*vec3(1.,1.9,1.));k=mix(k,vec3(.85,.25,.12),smoothstep(.3,.18,sp+.05*w));
  // sombra do anel
  float ts=-n.y/L.y;float rs=length((n+L*ts).xz);float rsh=ts>0.&&rs>1.3&&rs<2.5?.35+.4*n2(vec2(rs*34.,3.)):1.;float lit=smoothstep(-.12,.9,df);vec3 sf=k*(lit*1.35*rsh+.012);float fr=pow(1.-max(dot(n,-d),0.),2.6);sf+=vec3(1.,.55,.3)*fr*smoothstep(-.25,.5,df)*.9;c=sf;}
 else{float dd=length(cross(ro,d));c+=vec3(1.,.5,.25)*.09*exp(-(dd-1.)*14.)*smoothstep(-.6,.8,dot(normalize(ro+d*dot(-ro,d)),L))*3.;}
 if(ring.a>0.&&(t<0.||tr<t))c=mix(c,ring.rgb,ring.a);
 for(int i=0;i<2;i++){float k=float(i);float o=uTime*(.13-.05*k)+k*2.6+.8;vec3 mp=vec3(sin(o)*(3.1+k*.0),.35-k*.8,cos(o)*(3.1))*(1.-.08*k);float mr=.13+.07*k;float mt=sph(ro-mp,d,mr);if(mt>0.&&(t<0.||mt<t)){vec3 n=(ro+d*mt-mp)/mr;float cr=fbm3(n*4.+k*7.);c=mix(vec3(.6,.62,.7),vec3(.35,.5,.7),k)*(.5+.9*cr)*(max(dot(n,L),0.)*1.3+.015);}}
 // chuva de meteoros
 for(int i=0;i<3;i++){float k=float(i);float tm=uTime*.13+k*.37;float id=floor(tm);tm=fract(tm);vec2 st=vec2(h11(id+k*7.)*1.3-.2,h11(id*1.3+k)*1.+.2),v=normalize(vec2(-.75,-.5));vec2 w=p-(st+v*tm*3.);float al=dot(w,-v);c+=vec3(.8,.9,1.)*smoothstep(.005,.0,abs(dot(w,vec2(-v.y,v.x))))*smoothstep(.35,.0,al)*step(0.,al)*smoothstep(.45,.2,tm)*step(.0,-max(t,-1.));}
 finish(pow(1.-exp(-c*1.6),vec3(.92)));}
