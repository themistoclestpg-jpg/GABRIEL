// Chuva escorrendo no vidro com cidade desfocada
vec3 city(vec2 p){vec3 c=mix(vec3(.05,.03,.12),vec3(.02,.05,.12),p.y*.5+.5);c+=vec3(.55,.12,.3)*.3*exp(-abs(p.y+.15)*2.4);
 for(int L=0;L<3;L++){float n=2.6+float(L)*1.5;vec2 g=(p+uTilt*.06*(3.-float(L)))*n+float(L)*7.;vec2 i0=floor(g);for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++){vec2 id=i0+vec2(x,y);vec2 h=h22(id+float(L)*3.);float yy=(id.y-float(L)*7.)/n;float on=step(.38+.5*smoothstep(.0,.8,abs(yy+.1)),h21(id+8.));vec2 f=g-id-.5-(h-.5)*.8;float r=length(f);float R=.24+.22*h.x;float b=smoothstep(R,R-.07,r)*(.6+.4*smoothstep(R*.4,R,r));vec3 k=h.y<.35?vec3(1.,.55,.18):h.y<.6?vec3(1.,.14,.3):h.y<.8?vec3(.15,.75,1.):vec3(.8,.35,1.);c+=k*b*on*(.24+.1*sin(uTime*(.3+h.x)+h.y*30.));}}return c;}
vec4 drops(vec2 p,float n,float sp,float seed){ // xy desvio, z máscara de rastro, w gota
 vec2 a=vec2(3.,1.);vec2 g=p*n*vec2(2.2,.8);float col=floor(g.x);g.y+=uTime*sp*(.7+.6*h11(col+seed))+h11(col*1.7+seed)*13.;vec2 id=floor(g);vec2 f=fract(g)-vec2(.5,0.);vec3 h=vec3(h22(id+seed),h21(id+seed+5.));if(h.z<.3)return vec4(0);
 float x=(h.x-.5)*.55;float w=p.y*n*5.;x+=(.38-abs(x))*sin(w+sin(w)*.6)*.38;float t=fract(uTime*.23*(.6+h.y)+h.z);float y=(smoothstep(0.,.88,t)*smoothstep(1.,.88,t)-.5)*.70+.5;y=1.-y;vec2 asp=vec2(1.,2.75);
 vec2 dv=(f-vec2(x,y))/vec2(1.)*vec2(1.,asp.y);float d=length(dv*vec2(1.,1.-.25*sign(dv.y)));float m=smoothstep(.21,.17,d);float r=smoothstep(1.,y,f.y)*step(y,f.y);float tr=smoothstep(.13*sqrt(r)+.001,.0,abs(f.x-x))*r;
 vec2 of=dv*m;float ty=fract(f.y*7.)-.5;vec2 td=vec2(f.x-x,ty*.38);float tm=smoothstep(.12*r+.001,.0,length(td));of+=td*tm*1.5;return vec4(of*3.2,max(tr*.9,m),m*smoothstep(.03,.2,d));}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec4 a=drops(p,1.25,.22,1.),b=drops(p+3.,2.3,.3,9.);
 float sm=0.;vec2 so=vec2(0);   // gotas paradas em quatro tamanhos, que crescem e somem
 for(int i=0;i<4;i++){float k=float(i);vec2 g=p*(5.+k*4.5)+k*7.3;vec2 id=floor(g);vec2 h=h22(id+k);vec2 f=fract(g)-.5-(h-.5)*.5;f.x+=.05*sin(f.y*9.+h.x*9.);f.y*=.88;float life=fract(uTime*.05*(1.+h.x)+h.y);
  float R=(.12+.26*h21(id+3.))*smoothstep(1.,.75,life)*smoothstep(0.,.05,life)*step(.52-.03*k,h21(id+k+13.));float m=smoothstep(R,R*.72,length(f))*step(.03,R);so=mix(so,f/max(R,.03)*.30,m);sm=max(sm,m);}
 float rim=max(a.w,b.w);vec2 big=a.xy*.9+b.xy*.6;vec2 of=big+so*(1.-rim);
 float clear=clamp(a.z+b.z+sm,0.,1.);float rn=0.;for(int i=0;i<3;i++){float k=float(i),n=26.-k*8.;vec2 u=p;u.x+=u.y*.16;float cx=u.x*n,co=floor(cx);float r=h11(co+k*9.);float y=u.y*(1.1-.2*k)+uTime*(3.+k)*(.8+.4*r)+r*31.;float h=h21(vec2(co,floor(y))+k);float fy=fract(y);rn+=smoothstep(.10,.0,abs(fract(cx)-.5-(h-.5)*.6))*smoothstep(0.,.05,fy)*smoothstep(.55,.05,fy)*step(h,.7);}
 vec3 fogged=city(p*.92)*1.15+vec3(.05,.055,.09);fogged+=(fogged*1.2+.05)*rn*.22;       // vidro embaçado, chuva caindo lá fora
 vec3 cl=city(p*.92-of*.85)*1.35+vec3(.02,.025,.04);                                  // a gota limpa o vidro e entorta a luz
 vec2 L=normalize(vec2(-.5,.85));float s0=dot(so,L)/.30*sm*(1.-rim),s1=dot(big,L);
 vec3 c=mix(fogged,cl,clear);
 float e=length(so)/.30*sm*(1.-rim);c*=1.-.42*smoothstep(.75,1.,e)*smoothstep(-.2,.9,s0);     // borda de cima escura
 c+=(city(p*.92+vec2(0,.25))*.7+.10)*smoothstep(.25,.95,-s0)*.75;                      // luz acumulada embaixo
 c+=vec3(.9,.95,1.)*smoothstep(.10,.0,length(so/.30-vec2(-.30,.42)))*sm*(1.-rim)*.8;
 c*=1.-.30*rim*smoothstep(.0,.45,s1);c+=(city(p*.92+vec2(0,.2))*.8+.12)*rim*smoothstep(.02,.4,-s1);c+=vec3(.9,.95,1.)*rim*smoothstep(.10,.03,length(big-vec2(-.13,.16)))*.7;
 float li=pow(max(sin(uTime*.37),0.),60.)*step(.5,h11(floor(uTime*.37/PI)))*(.6+.4*sin(uTime*40.));c+=vec3(.4,.45,.7)*li*.5;
 finish(pow(c*1.1,vec3(.88)));}
