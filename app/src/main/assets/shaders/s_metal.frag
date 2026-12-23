float map(vec3 p){float d=1e3;for(int i=0;i<7;i++){float k=float(i);vec3 c=vec3(sin(uTime*(.31+k*.05)+k*1.9)*.62,sin(uTime*(.23+k*.04)+k*2.7)*1.25,cos(uTime*(.27+k*.03)+k*1.3)*.55);float s=length(p-c)-(.3+.13*sin(k*2.3));float h=max(.55-abs(d-s),0.)/.55;d=min(d,s)-h*h*.1375;}return d+.012*sin(p.x*9.+uTime)*sin(p.y*8.-uTime)*sin(p.z*9.);}
vec3 env(vec3 d){float t=uTime*.12;vec3 a=.5+.5*cos(TAU*(d.y*.55+d.x*.35+vec3(.0,.33,.62)+t));float l=smoothstep(.55,.95,sin(d.y*5.+d.x*2.5+1.)*.5+.5);vec3 c=a*a*(.18+1.25*l);c+=vec3(1.)*smoothstep(.93,.99,dot(d,normalize(vec3(.5,.8,-.4))))*2.;c+=vec3(.9,.3,1.)*smoothstep(.9,.99,dot(d,normalize(vec3(-.8,-.2,-.5))));c+=vec3(.10,.09,.16)+vec3(1.,.85,.7)*smoothstep(.55,.62,abs(d.x*.8+d.y*.35))*smoothstep(.9,.7,abs(d.x*.8+d.y*.35))*.9;return c;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec3 ro=vec3(uTilt.x*.9,uTilt.y*.6,-4.2),f=normalize(-ro),s=normalize(cross(vec3(0,1,0),f)),u=cross(f,s);vec3 d=normalize(p.x*s+p.y*u+2.1*f);
 vec3 c=mix(vec3(.02,.015,.05),vec3(.10,.03,.17),smoothstep(1.2,0.,length(p*vec2(1.3,.8)-vec2(0,.1))));c+=.06*env(vec3(p*.7,.4))*smoothstep(1.,.2,length(p));
 float t=2.2,mn=9.;for(int i=0;i<64;i++){float h=map(ro+d*t);mn=min(mn,h);if(h<.0015)break;t+=h*.85;if(t>7.)break;}
 c+=(.5+.5*cos(uTime*.3+vec3(0,2,4)))*.05/(.08+mn*2.5)*step(7.,t);
 if(t<7.){vec3 q=ro+d*t;vec2 e=vec2(.003,-.003);vec3 n=normalize(e.xyy*map(q+e.xyy)+e.yyx*map(q+e.yyx)+e.yxy*map(q+e.yxy)+e.xxx*map(q+e.xxx));float fr=pow(1.-max(dot(n,-d),0.),3.);
  vec3 r=reflect(d,n);float ao=clamp(map(q+r*.35)/.35,.0,1.)*.6+.4;vec3 ir=.55+.45*cos(TAU*(dot(n,-d)*1.1+vec3(0,.33,.67))+uTime*.3);c=env(r)*mix(vec3(1.),ir,.35)*ao*(1.15+.8*fr)+ir*fr*.55;}
 c=c/(1.+c*.35);finish(pow(c,vec3(.85)));}
