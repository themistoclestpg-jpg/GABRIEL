// Céu de anime: nuvens, montanha, lago e cerejeira em camadas
vec3 sun3=vec3(1.,.93,.75);
float cloud(vec2 q,float cv){float f=fbm(q)+.35*fbm(q*3.1+4.)-.18;return smoothstep(cv,cv+.09,f);}
vec3 sky(vec2 p){vec3 c=mix(vec3(1.,.74,.68),vec3(.98,.55,.66),smoothstep(0.,.22,p.y));c=mix(c,vec3(.45,.42,.86),smoothstep(.12,.55,p.y));c=mix(c,vec3(.13,.2,.58),smoothstep(.5,1.05,p.y));
 c+=starField(p+uTilt*.01,17.)*smoothstep(.45,.95,p.y)*.9;vec2 s=p-vec2(-.12,.3);float r=length(s);c+=vec3(1.,.8,.5)*(smoothstep(.105,.1,r)*.9+.02/(r*r+.03)*.55);
 for(int i=0;i<3;i++){float k=float(i);vec2 q=p*vec2(1.5,2.9)*(1.7-k*.38)+vec2(uTime*(.012+.012*k)+k*9.+uTilt.x*.04*(k+1.),k*3.);float cv=.62-.03*k;float a=cloud(q,cv)*smoothstep(.04,.2,p.y)*smoothstep(1.1,.6,p.y-.1*k);float lit=cloud(q+vec2(.05,-.12),cv+.02);
  vec3 cc=mix(vec3(1.,.9,.84),vec3(.72,.5,.78),lit);cc=mix(cc,vec3(1.,.97,.9),smoothstep(.08,.0,abs(a-.5)*.2)*.0);c=mix(c,cc,a*.92);}
 return c;}
vec3 mount(vec2 p,vec3 c){float x=p.x-.1+uTilt.x*.02;float h=.52-pow(abs(x)*1.35,.72)*.62;h+=.008*n2(vec2(x*40.,1.))-.004;float m=smoothstep(.002,-.002,p.y-h);float sn=smoothstep(-.02,.02,p.y-.3-.075*n2(vec2(x*24.,2.))+.05*sin(x*31.)*.5);vec3 k=mix(mix(vec3(.5,.42,.72),vec3(.33,.32,.62),smoothstep(-.1,.2,x)),mix(vec3(1.,.93,.95),vec3(.78,.74,.93),smoothstep(-.02,.03,x+.05*n2(p*30.))),sn);k=mix(k,vec3(.98,.66,.7),smoothstep(.25,.0,p.y)*.65);c=mix(c,k,m);
 for(int i=0;i<2;i++){float q=float(i);float hh=.075-.03*q+.05*fbm(vec2(p.x*(3.+q*2.)+q*8.+uTilt.x*.05*(q+1.),q));c=mix(c,mix(vec3(.55,.4,.66),vec3(.3,.26,.5),q),smoothstep(.002,-.002,p.y-hh));}return c;}
float branch(vec2 p,vec2 a,vec2 b,float w0,float w1){vec2 q=p-a,l=b-a;float h=clamp(dot(q,l)/dot(l,l),0.,1.);return length(q-l*h)-mix(w0,w1,h);}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;float hz=-.28;vec2 q=p-vec2(0,hz);vec3 c;
 if(q.y>0.)c=mount(q,sky(q));else{float dy=-q.y;vec2 r=vec2(q.x,dy);float w=(n2(vec2(q.x*9./(dy+.12),30.*log(dy+.06)+uTime*1.1))-.5);r.x+=w*.05*dy*3.;r.y+=w*.05;r.y=max(r.y,.003);c=mount(r,sky(r))*vec3(.8,.82,.95);c+=vec3(1.,.8,.6)*smoothstep(.28,.42,w)*smoothstep(.3,.0,abs(q.x+.12))*.8;c=mix(c,vec3(.17,.16,.42),smoothstep(.0,.8,dy)*.65);
  // petalas boiando
  vec2 g=vec2(q.x/(dy+.1)*3.+uTime*.05,log(dy+.08)*7.+uTime*.06);vec2 id=floor(g);vec2 f=fract(g)-.5-(h22(id)-.5)*.6;c=mix(c,vec3(1.,.8,.88),smoothstep(.1,.06,length(f*vec2(1.,2.)))*step(.6,h21(id+3.))*.9);}
 c=mix(c,vec3(1.,.8,.75),.45*exp(-abs(q.y)*26.));
 // galho de cerejeira em primeiro plano
 vec2 b=p-uTilt*vec2(-.06,-.05);b.y+=sin(uTime*.7+b.x*2.)*.008;float sh=.012*n2(b*18.);
 float br=branch(b,vec2(.62,.93),vec2(.12,.72),.035,.017);br=min(br,branch(b,vec2(.12,.72),vec2(-.3,.76),.017,.006));br=min(br,branch(b,vec2(.3,.8),vec2(.05,.52),.017,.005));br=min(br,branch(b,vec2(.62,.7),vec2(.3,.44),.022,.006));br=min(br,branch(b,vec2(.0,.735),vec2(-.16,.6),.01,.004));
 c=mix(c,mix(vec3(.2,.1,.18),vec3(.42,.24,.3),smoothstep(-.02,.0,br)),smoothstep(.002,-.002,br+sh-.004));
 for(int L=0;L<3;L++){float sc=11.+float(L)*3.5;vec2 g=b*sc+float(L)*5.3;vec2 id0=floor(g);for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++){vec2 id=id0+vec2(x,y);vec2 h=h22(id+float(L)*9.);vec2 ctr=(id+.5+(h-.5)*.8-float(L)*5.3)/sc;
   float dd=branch(ctr,vec2(.62,.93),vec2(.12,.72),0.,0.);dd=min(dd,branch(ctr,vec2(.12,.72),vec2(-.3,.76),0.,0.));dd=min(dd,branch(ctr,vec2(.3,.8),vec2(.05,.52),0.,0.));dd=min(dd,branch(ctr,vec2(.62,.7),vec2(.3,.44),0.,0.));dd=min(dd,branch(ctr,vec2(.0,.735),vec2(-.16,.6),0.,0.));
   if(dd>.035+.085*h.x)continue;vec2 f=(b-ctr)*sc;f=rot(h.y*TAU+sin(uTime*.9+h.x*9.)*.15)*f;float a=atan(f.y,f.x),r=length(f);float pet=.42+.13*abs(cos(a*2.5))-.05*smoothstep(.85,1.,abs(cos(a*2.5)));float m=smoothstep(.02,-.02,r-pet);
   vec3 k=mix(vec3(1.,.55,.72),vec3(1.,.87,.93),smoothstep(.02,.45,r));k*=.84+.16*float(L)*.5+.12*h.x;k=mix(k,vec3(1.,.85,.35),smoothstep(.09,.05,r));k*=1.-.13*smoothstep(.06,.0,abs(r-pet));c=mix(c,k,m);}}
 // petalas ao vento
 for(int i=0;i<4;i++){float z=float(i);float n=9.-z*1.9;vec2 g=(p+uTilt*.04*z)*n;g+=uTime*vec2(.5,.42+.1*z);g.x+=sin(g.y*.7+z)*.5;vec2 id=floor(g),h=h22(id+z*3.);vec2 f=fract(g)-.5-(h-.5)*.5;float an=uTime*(.7+h.x)+h.y*TAU;f=rot(an)*f;f.y/=.3+.7*abs(cos(an*1.4));float w=.095*(1.-f.x*f.x*26.);c=mix(c,mix(vec3(1.,.66,.79),vec3(1.,.9,.95),h.x),smoothstep(.02,-.02,abs(f.y)-max(w,0.))*smoothstep(.2,.17,abs(f.x))*step(.68,h21(id+z*2.)));}
 finish(c);}
