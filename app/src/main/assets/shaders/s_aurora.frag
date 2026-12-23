float tri(float x){return abs(fract(x)-.5);}
float aur(vec2 p){float z=1.7,a=0.;vec2 b=p;p=rot(p.x*.05)*p;for(int i=0;i<4;i++){vec2 g=vec2(tri(b.x*1.85+tri(b.y*1.85)),tri(b.y*1.85+tri(b.x*1.85)));g=rot(uTime*.05)*g;p-=g/2.3*2.*.5;b*=1.35;z*=.45;p*=1.21+(a-1.)*.02;a+=tri(p.x+tri(p.y))*z;p=-p.yx*mat2(.95,.31,-.31,.95);}return clamp(1./pow(max(a,.02)*17.,1.45),0.,.55);}
vec3 sky(vec3 d){vec3 c=mix(vec3(.02,.09,.14),vec3(.005,.01,.05),smoothstep(0.,.6,d.y));c+=starField(d.xy*1.1/max(d.z,.3),17.)*smoothstep(.03,.3,d.y);
 vec3 A=vec3(0),av=vec3(0);float j=h21(gl_FragCoord.xy)*.6;for(int i=0;i<34;i++){float k=float(i)+j;float pt=(.8+pow(k,1.4)*.0024)/(d.y*2.+.4);vec2 q=(d*pt).zx*1.15+vec2(uTime*.018,0);float r=aur(q);vec3 cc=(sin(1.-vec3(2.15,-.5,1.2)+k*.053)*.5+.5)*r;av=mix(av,cc,.5);A+=av*exp2(-k*.075-2.5)*smoothstep(0.,4.,k);}
 return c+A*3.4*smoothstep(.0,.16,d.y);}
float ridge(float x,float s){return fbm(vec2(x,s))+.22*abs(n2(vec2(x*4.,s))-.5);}
vec3 land(vec2 q,vec3 d,vec3 c){for(int i=0;i<3;i++){float k=float(i);float x=q.x*(1.5+k*.5)+k*5.+uTilt.x*.05*(k+1.);float h=(ridge(x,k)*.46-.1-.055*k);float m=smoothstep(.002,-.002,q.y-h);float sn=smoothstep(.35,.62,n2(vec2(x*9.+q.y*14.,q.y*38.))+(q.y-h)*3.+.35);vec3 mc=mix(vec3(.03,.06,.1),vec3(.2,.36,.4),sn*(1.-k*.36))*(1.-.25*k);if(k>1.5){ // pinheiros
   float px=q.x*26.+uTilt.x*3.;float id=floor(px);float hh=.05+.07*h11(id);float fx=abs(fract(px)-.5);float y=q.y-(h-.015);float w=(1.-y/hh)*.44*(.65+.35*fract(-y*60.));m=max(m,step(fx,w)*step(0.,y)*step(y,hh));mc=vec3(.008,.02,.03);}c=mix(c,mc,m);}return c;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;float hz=-.42;vec2 q=p-vec2(0,hz);bool w=q.y<0.;float dy=q.y;if(w){float r=(n2(vec2(q.x*7./(.1-q.y),40.*log(.05-q.y)+uTime*.9))-.5);q.y=-q.y+r*.035;q.x+=r*.02;q.y=max(q.y,.002);}
 vec3 d=normalize(vec3(q.x+uTilt.x*.08,q.y*.8,1.));vec3 c=land(q,d,sky(d));
 if(w){c*=mix(.8,.35,smoothstep(0.,-.6,dy));c+=vec3(.0,.02,.03);}
 c+=vec3(.1,.45,.4)*.25*exp(-abs(dy)*22.);
 // cabana com janela acesa
 vec2 h=p-vec2(.2+uTilt.x*-.01,hz+.028);float b=step(abs(h.x),.038)*step(abs(h.y),.022);float rf=step(abs(h.x),.052-(h.y-.02)*1.3)*step(.02,h.y)*step(h.y,.055);c=mix(c,vec3(.02,.015,.02),b);c=mix(c,vec3(.55,.75,.8)*.5,rf);float wi=step(abs(h.x+.012),.01)*step(abs(h.y),.011)+step(abs(h.x-.016),.007)*step(abs(h.y),.011);c+=vec3(1.,.62,.2)*wi*b;c+=vec3(1.,.5,.15)*.00045/(dot(h,h)+.0012);vec2 hr=p-vec2(.2+.004*sin(p.y*160.+uTime*3.),hz-.03);c+=vec3(1.,.5,.15)*smoothstep(.014,.0,abs(hr.x))*smoothstep(.05,.0,abs(hr.y))*.5;
 for(int i=0;i<4;i++){float z=float(i);vec2 g=(p+uTilt*.03*z)*(15.-z*3.5);g.y+=uTime*(.7+.05*z);g.x+=sin(uTime*.5+z+g.y*.5)*.3;vec2 id=floor(g);vec2 f=fract(g)-.5-(h22(id+z)-.5)*.7;c+=vec3(.8,.95,1.)*smoothstep(.075,.0,length(f))*step(.55,h21(id+z*4.))*.42;}
 finish(1.-exp(-c*1.5));}
