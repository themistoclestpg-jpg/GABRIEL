// Voo entre arranha-céus (DDA em grade)
float H(vec2 c){if(abs(c.x)<1.5)return 0.;float h=h21(c);return 2.+h*h*11.*smoothstep(0.,4.,abs(c.x))+h*3.;}
vec3 fogAt(vec3 d){return mix(vec3(.62,.13,.42),vec3(.02,.035,.13),smoothstep(-.05,.62,d.y))+vec3(.9,.35,.2)*.28*exp(-abs(d.y)*9.);}
vec3 facade(vec3 q,vec2 cell,vec2 hh,float side,float h,float t){float u=(side>.5?q.z:q.x);float kind=hh.x;vec2 w=vec2(u*(kind<.4?14.:kind<.7?22.:9.),q.y*(kind<.7?8.:5.));vec2 wi=floor(w),wf=fract(w)-.5;
 float lod=clamp(t*.055,0.,1.);float fl=h21(vec2(wi.y,cell.x*7.+cell.y));float r=h21(wi+cell*31.);float lit=step(fl>.72?.25:.74,r)*(.35+.65*h11(r*91.));lit*=step(.03,fract(r*7.+uTime*.01));
 float win=smoothstep(.44,.36,abs(wf.x))*smoothstep(.36,.28,abs(wf.y));win=mix(win,.55,lod);
 vec3 wc=mix(vec3(1.,.66,.34),vec3(.62,.82,1.),step(.62,fract(fl*5.+hh.y)));wc=mix(wc,vec3(1.,.3,.7),step(.93,r));
 vec3 b=vec3(.014,.016,.03)*(.7+side*.6)*(.6+.8*n2(w*.7));b+=vec3(.02,.03,.055)*win*(1.-lit)*(.5+h21(wi+3.));b+=wc*lit*win*(.75+.5*n2(w*3.));
 b+=vec3(.75,.18,.5)*.16*exp(-q.y*.55)*(.6+.4*side);      // luz da rua subindo a parede
 return b;}
float tw;
vec3 trace(vec3 ro,vec3 d,int N,out bool road){road=false;tw=1e5;vec2 cell=floor(ro.xz),st=sign(d.xz),dl=1./max(abs(d.xz),1e-4),sd=(st*(cell-ro.xz)+st*.5+.5)*dl;vec3 col=vec3(0);
 for(int i=0;i<N;i++){float h=H(cell);float te=min(sd.x,sd.y);
  if(h>0.){vec2 hh=h22(cell+3.);float pad=.08+.08*hh.x;float up=h*(.62+.2*hh.y);
   for(int k=0;k<2;k++){float pp=k==0?pad:pad+.13,top=k==0?up:h,bot=k==0?0.:up;vec2 lo=cell+pp,hi=cell+1.-pp;vec2 a=(lo-ro.xz)/d.xz,b=(hi-ro.xz)/d.xz;vec2 mn=min(a,b),mx=max(a,b);float tn=max(mn.x,mn.y),tf=min(mx.x,mx.y);
   if(tn<tf&&tf>0.&&tn<tw){tn=max(tn,0.);float y=ro.y+d.y*tn;vec3 q=ro+d*tn;vec3 nc=.55+.45*cos(hh.x*TAU+vec3(0,2.,4.));
    if(y<top&&y>bot){float side=mn.x>mn.y?1.:0.;col=facade(q,cell,hh,side,h,tn);col+=nc*smoothstep(.035,.0,abs(y-top+.03))*step(.45,hh.y)*1.5;
     float sg=step(.70,h21(cell+21.));if(sg>.5&&k==0){float u=side>.5?q.z:q.x;vec2 z=vec2(fract(u)-.5,(y-min(h*.4,3.6))/.95);float in_=step(abs(z.x),.21)*step(abs(z.y),1.);float fr=in_*(1.-step(abs(z.x),.19)*step(abs(z.y),.965));vec2 gz=vec2(z.x*16.,z.y*14.);float gl=n2(vec2(gz.x*.5,gz.y*.35-uTime*.9)+cell)*.8+.35*step(.55,h21(floor(gz)+floor(uTime*1.2)));col=mix(col,mix(nc,nc.gbr,z.y*.5+.5)*(.12+1.15*gl*gl),in_);col+=nc*fr*2.;col+=nc*.22*exp(-length(max(abs(z)-vec2(.21,1.),0.))*7.)*(1.-in_);}
     tw=tn;}
    else if(d.y<0.&&y>=top){float tt=(top-ro.y)/d.y;if(tt<tf&&tt>tn&&tt<tw){vec3 r=ro+d*tt;col=vec3(.012,.013,.026)*(.6+.8*n2(r.xz*14.));vec2 e=min(r.xz-lo,hi-r.xz);col+=nc*smoothstep(.03,.0,min(e.x,e.y))*step(.45,hh.y);tw=tt;}}}}
   if(tw<1e4)break;}
  if(d.y<0.){float tg=-ro.y/d.y;if(tg<te){tw=tg;road=true;break;}}
  if(te>60.)break;if(sd.x<sd.y){sd.x+=dl.x;cell.x+=st.x;}else{sd.y+=dl.y;cell.y+=st.y;}}
 return col;}
vec3 cars(vec3 q,float t){float lane=smoothstep(.07,.0,abs(abs(q.x-.5)-.4));float s=q.x>.5?-.9:1.6;float ph=q.z*.35-uTime*s;float tr=fract(ph),r=h11(floor(ph)+(q.x>.5?9.:0.));return (q.x>.5?vec3(1.,.08,.10):vec3(1.,.92,.75))*lane*(smoothstep(.55,1.,tr)*.8+smoothstep(.95,.99,tr)*3.)*step(.25,r)*2.2;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;float T=uTime*2.2;
 vec3 ro=vec3(.5+sin(uTime*.23)*.6+uTilt.x*.5,3.4+sin(uTime*.17)*.8,T);vec3 d=normalize(vec3(p.x,p.y*1.-.06+uTilt.y*.12,1.05));d.xz=rot(sin(uTime*.19)*.16+uTilt.x*.16)*d.xz;d.xy=rot(sin(uTime*.23)*.1)*d.xy;
 vec3 fogc=fogAt(d);vec3 c=fogc+starField(p*1.1,18.)*smoothstep(.35,.9,d.y);
 vec2 m=p-vec2(.16,.62);c+=vec3(.7,.85,1.)*smoothstep(.165,.16,length(m))*(.6+.4*fbm(m*9.))+vec3(.3,.4,.9)*.03/(length(m)*length(m)+.05);
 bool rd;vec3 col=trace(ro,d,72,rd);float t1=tw;
 if(rd){vec3 q=ro+d*t1;float pu=smoothstep(.35,.7,fbm(q.xz*1.3));vec3 n=normalize(vec3((n2(q.xz*vec2(30.,9.))-.5)*.12*(1.2-pu),1.,(n2(q.xz*vec2(30.,9.)+7.)-.5)*.10*(1.2-pu)));vec3 r=reflect(d,n);bool x;vec3 rc=trace(q+vec3(0,.01,0),r,26,x);float t2=tw;rc=tw<1e4&&!x?mix(fogAt(r),rc,exp(-(t2+t1)*(t2+t1)*.0016)):fogAt(r);
  col=vec3(.010,.010,.018)*(.6+.8*n2(q.xz*40.))+rc*mix(.38,.85,pu)*(.25+.75*pow(1.-max(-d.y,0.),2.));col+=cars(q,t1)+vec3(.55,.5,.42)*smoothstep(.02,.01,abs(q.x-.5))*step(.5,fract(q.z*1.2))*.35;}
 tw=t1;if(t1<1e4)c=mix(fogc,col*1.25,exp(-t1*t1*.0016));
 // carros voadores
 for(int i=0;i<7;i++){float k=float(i);float z=mod(k*6.3-uTime*(2.+k*.35)*(mod(k,2.)<.5?1.:-.5)-T,40.)+1.;vec3 q=vec3(.5+(mod(k,2.)<.5?-.42:.42),2.6+h11(k)*2.6,0)-vec3(ro.x,ro.y,0);q.z=z;float a=sin(uTime*.19)*.16+uTilt.x*.16;q.xz=rot(-a)*q.xz;q.xy=rot(-sin(uTime*.23)*.1)*q.xy;if(q.z<.8||z>tw)continue;
  vec2 s=q.xy/q.z*1.05+vec2(0.,.06-uTilt.y*.12);vec3 lc=mod(k,2.)<.5?vec3(1.,.9,.7):vec3(1.,.15,.2);for(int e=-1;e<=1;e+=2){vec2 w=p-s-vec2(float(e)*.07/q.z,0);c+=lc*.00035/(dot(w,w)+.00012)/(1.+z*.25)*(1.+2./z);}}
 finish(1.-exp(-c*1.35));}
