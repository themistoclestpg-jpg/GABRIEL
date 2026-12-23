float wave(vec2 p){float h=0.,a=.55,f=.32;vec2 q=p;float t=uTime*.9;for(int i=0;i<5;i++){vec2 d=vec2(cos(float(i)*2.4+.6),sin(float(i)*2.4+.6));float x=dot(q,d)*f+t*(1.+float(i)*.28);float w=exp(sin(x)-1.);h+=w*a;q-=d*cos(x)*w*a*.35;f*=1.75;a*=.52;}return h;}
vec3 sunD=normalize(vec3(.0,.085,1.));
vec3 sky(vec3 d){float y=max(d.y,0.);vec3 c=mix(vec3(1.,.5,.2),vec3(.48,.2,.42),smoothstep(0.,.22,y));c=mix(c,vec3(.06,.07,.24),smoothstep(.12,.62,y));
 float s=max(dot(d,sunD),0.);c+=vec3(1.,.55,.2)*pow(s,24.)*.6;c+=vec3(1.,.9,.65)*smoothstep(.9982,.9988,s)*1.6;
 vec2 q=d.xz/(d.y+.09)*.55+uTime*.012;float f=smoothstep(.45,.85,fbm(q*1.3));c=mix(c,mix(vec3(1.,.48,.32),vec3(.35,.16,.36),smoothstep(.1,.5,y)),f*.75*smoothstep(.0,.08,d.y));
 c+=starField(d.xy*1.2,18.)*smoothstep(.3,.7,y)*.7;return c;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec3 ro=vec3(uTime*.35,2.2+sin(uTime*.5)*.15,uTime*1.1);
 vec3 d=normalize(vec3(p.x,p.y+.08,1.25));d.xy=rot(uTilt.x*.09+sin(uTime*.4)*.015)*d.xy;d.xz=rot(uTilt.x*.2)*d.xz;d.y+=uTilt.y*.05;d=normalize(d);
 vec3 c=sky(d);
 if(d.y<.0){float t=(1.3-ro.y)/d.y,tb=ro.y/-d.y;t=max(t,0.);for(int i=0;i<34;i++){vec3 q=ro+d*t;float h=q.y-wave(q.xz);if(h<.004*t||t>90.)break;t+=max(h*.55,.02);}
  t=min(t,120.);vec3 q=ro+d*t;float e=.02+t*.006;float h=wave(q.xz);vec3 n=normalize(vec3(h-wave(q.xz+vec2(e,0)),e,h-wave(q.xz+vec2(0,e))));n=normalize(mix(n,vec3(0,1,0),smoothstep(10.,110.,t)*.85));
  float fr=.03+.97*pow(1.-max(dot(n,-d),0.),5.);vec3 r=reflect(d,n);r.y=abs(r.y);
  vec3 w=vec3(.01,.06,.11)+vec3(.05,.35,.36)*smoothstep(.35,1.35,h)*.55;vec3 k=mix(w,sky(r),fr);
  k+=vec3(1.,.7,.35)*pow(max(dot(r,sunD),0.),180.)*2.2;k+=vec3(.9,.8,.8)*smoothstep(.98,1.35,h+.25*n2(q.xz*7.))*.35;
  c=mix(k,c,smoothstep(40.,120.,t));}
 c=pow(c/(1.+c*.25)*1.15,vec3(.95));finish(c);}
