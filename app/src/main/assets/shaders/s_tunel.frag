void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec3 c=vec3(0);float T=uTime*1.6;
 p+=uTilt*.12;p+=vec2(sin(uTime*.4),cos(uTime*.31))*.09;p=rot(uTime*.07)*p;
 // anéis hexagonais em perspectiva real
 for(int i=0;i<26;i++){float z=float(i)+1.-fract(T);float id=float(i)+floor(T);float s=1.05/z;vec2 cc=vec2(sin(id*.23),cos(id*.19))*.22*(1.-1./(1.+z*.12))-vec2(sin(T*.23),cos(T*.19))*.22*(1.-1./(1.+z*.12));
  vec2 q=rot(id*.06)*(p-cc)/s;vec2 a=abs(q);float hx=max(a.x*.866+a.y*.5,a.y);float e=abs(hx-1.);
  vec3 k=.55+.45*cos(id*.42+vec3(0,2.,4.2));float an=atan(q.y,q.x);float seg=smoothstep(.25,.3,fract(an/TAU*6.+h11(id)+uTime*.1*(h11(id+3.)-.5)))+.12;
  float fog=exp(-z*.13)*smoothstep(0.,1.2,z);c+=k*seg*fog*(smoothstep(.045,.015,e)*1.5+.035/(e+.05));
  // faíscas entre os anéis
  vec2 h=h22(vec2(id,1.7))*2.-1.;float sp=length(q-h*.8);c+=vec3(.9,.95,1.)*fog*.006/(sp*sp+.004);}
 float r=length(p);c+=vec3(.35,.55,1.)*.05/(r+.06);
 c=1.-exp(-c*1.15);finish(c);}
