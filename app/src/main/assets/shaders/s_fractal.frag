// Templo infinito: esponja de Menger com veios de luz
float bx3(vec3 p,vec3 b){vec3 q=abs(p)-b;return length(max(q,0.))+min(max(q.x,max(q.y,q.z)),0.);}
float g1;
float map(vec3 p){vec3 q=mod(p+3.,6.)-3.;float d=1e3;float s=1.;q/=3.;d=-1.;
 for(int i=0;i<4;i++){vec3 a=mod(q*s,2.)-1.;s*=3.;vec3 r=abs(1.-3.*abs(a));float c=(min(max(r.x,r.y),min(max(r.y,r.z),max(r.z,r.x)))-1.)/s;d=max(d,c);if(i==1)g1=c;}
 return d*3.;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;float T=uTime*.55;vec3 ro=vec3(sin(T*.31)*.35+uTilt.x*.28,cos(T*.27)*.35+uTilt.y*.28,T);vec3 d=normalize(vec3(p,.85));d.xz=rot(sin(T*.21)*.35+uTilt.x*.15)*d.xz;d.yz=rot(cos(T*.17)*.2)*d.yz;d.xy=rot(sin(T*.13)*.6)*d.xy;
 float t=.02;int n=0;float gl=0.;for(int i=0;i<90;i++){float h=map(ro+d*t);if(h<.0008*(1.+t))break;gl+=.012/(1.+h*h*400.)*exp(-t*.18);t+=h;n++;if(t>22.)break;}
 vec3 fog=.5+.5*cos(uTime*.11+vec3(.4,1.7,2.9));fog*=vec3(.32,.26,.5);vec3 c=fog;
 if(t<22.){vec3 q=ro+d*t;vec2 e=vec2(.0015,-.0015)*(1.+t*.4);vec3 nn=normalize(e.xyy*map(q+e.xyy)+e.yyx*map(q+e.yyx)+e.yxy*map(q+e.yxy)+e.xxx*map(q+e.xxx)+1e-7);
  float ao=1.;for(int i=1;i<5;i++){float r=float(i)*.07;ao-=max(r-map(q+nn*r),0.)*1.35/float(i);}ao=clamp(ao,0.,1.);
  vec3 b=mix(vec3(.035,.045,.075),vec3(.075,.05,.09),smoothstep(-.4,.6,sin(q.z*.5+q.x*.3)));b*=.7+.6*n3(q*9.)*n3(q*31.)*2.;float hd=max(dot(nn,-d),0.);
  c=b*(hd*.75/(1.+t*t*.09)*2.2+.10)*ao;c+=b*fog*ao*(.7+.5*nn.y);c+=vec3(1.,.9,.75)*pow(max(dot(reflect(d,nn),-d),0.),10.)*.55*ao/(1.+t*.4);vec3 rr=reflect(d,nn);c+=(.5+.5*cos(rr*2.6+q.z*.55+uTime*.4+vec3(0,2.1,4.2)))*pow(1.-hd,3.)*.55*ao;
  vec3 z=abs(fract(q*1.5)-.5);float vein=smoothstep(.022,.006,min(max(z.x,z.y),min(max(z.y,z.z),max(z.z,z.x))));vec3 ec=.55+.45*cos(q.z*.55+uTime*.5+vec3(0,2.1,4.2));float pul=.35+.65*pow(.5+.5*sin(q.z*1.4+q.x-uTime*2.2),3.);
  z=abs(fract(q*.5+.25)-.5);float seam=smoothstep(.016,.004,min(z.x,min(z.y,z.z)));c+=ec*(vein*step(.62,h31(floor(q*1.5)))*pul*1.3+seam*pul*1.5);c+=ec*ao*.10*exp(-min(z.x,min(z.y,z.z))*9.)*(.4+pul);
  c=mix(fog*.85,c,exp(-t*.17));}
 c+=(.55+.45*cos(uTime*.3+vec3(0,2.1,4.2)))*gl*.12;finish(pow(1.-exp(-c*1.9),vec3(.92)));}
