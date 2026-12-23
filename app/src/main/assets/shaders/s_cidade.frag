// Voo entre arranha-céus (DDA em grade)
float H(vec2 c){if(abs(c.x)<1.5)return 0.;float h=h21(c);return 2.+h*h*11.*smoothstep(0.,4.,abs(c.x))+h*3.;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;float T=uTime*2.2;
 vec3 ro=vec3(.5+sin(uTime*.23)*.6+uTilt.x*.5,3.4+sin(uTime*.17)*.8,T);vec3 d=normalize(vec3(p.x,p.y*1.-.06+uTilt.y*.12,1.05));d.xz=rot(sin(uTime*.19)*.16+uTilt.x*.16)*d.xz;d.xy=rot(sin(uTime*.23)*.1)*d.xy;
 vec3 fogc=mix(vec3(.55,.12,.45),vec3(.03,.05,.2),smoothstep(-.1,.75,d.y));vec3 c=fogc+starField(p*1.1,18.)*smoothstep(.35,.9,d.y);
 vec2 m=p-vec2(.16,.62);c+=vec3(.7,.85,1.)*smoothstep(.165,.16,length(m))*(.6+.4*fbm(m*9.))+vec3(.3,.4,.9)*.03/(length(m)*length(m)+.05);
 vec2 cell=floor(ro.xz),st=sign(d.xz),dl=1./max(abs(d.xz),1e-4),sd=(st*(cell-ro.xz)+st*.5+.5)*dl;float t=0.;vec3 glow=vec3(0);vec2 n=vec2(0);bool hit=false;float tw=1e5;vec3 col;
 for(int i=0;i<80;i++){float h=H(cell);float te=min(sd.x,sd.y);
  if(h>0.){vec2 hh=h22(cell+3.);float pad=.1+.08*hh.x;vec2 lo=cell+pad,hi=cell+1.-pad;vec2 a=(lo-ro.xz)/d.xz,b=(hi-ro.xz)/d.xz;vec2 mn=min(a,b),mx=max(a,b);float tn=max(mn.x,mn.y),tf=min(mx.x,mx.y);
   if(tn<tf&&tf>0.){tn=max(tn,0.);float y=ro.y+d.y*tn;vec3 q=ro+d*tn;
    if(y<h&&y>0.){ // parede
     float side=mn.x>mn.y?1.:0.;float u=side>.5?q.z:q.x;vec2 w=vec2(u*9.,y*7.);vec2 wi=floor(w),wf=fract(w)-.5;float r=h21(wi+cell*31.);
     float lit=step(.62,r)*(.7+.3*sin(uTime*(.3+r)+r*50.)*step(.95,h11(r*77.)));float fw=clamp(tn*.05,0.,.35);float win=smoothstep(.36+fw,.3-fw*.6,abs(wf.x))*smoothstep(.3+fw,.24-fw*.6,abs(wf.y));
     vec3 wc=mix(vec3(1.,.72,.35),mix(vec3(.2,.85,1.),vec3(1.,.25,.75),step(.5,hh.y)),step(.55,h21(cell+9.)));
     col=vec3(.018,.02,.05)*(1.+side)+wc*lit*win*1.1+wc*(1.-lit)*win*.03;
     vec3 nc=.55+.45*cos(hh.x*TAU+vec3(0,2.,4.));float edge=min(min(abs(q.x-lo.x),abs(q.x-hi.x))+min(abs(q.z-lo.y),abs(q.z-hi.y)),9.);
     col+=nc*step(.6,hh.y)*(smoothstep(.03+tn*.001,.0,edge)*1.6);col+=nc*smoothstep(.06,.0,abs(y-h+.05))*1.5;
     float sg=step(.72,h21(cell+21.));if(sg>.5){vec2 z=vec2(fract(u)-.5,(y-h*.55)/1.1);if(abs(z.x)<.17&&abs(z.y)<1.){float gl=step(.42,h21(floor(vec2(z.x*22.,z.y*20.-floor(uTime*1.5)))));col=nc*(.25+.95*gl);}}
     tw=tn;hit=true;break;}
    if(d.y<0.&&y>=h){float tt=(h-ro.y)/d.y;if(tt<tf&&tt>tn){vec3 r=ro+d*tt;col=vec3(.02,.02,.05);vec3 nc=.55+.45*cos(hh.x*TAU+vec3(0,2.,4.));vec2 e=min(r.xz-lo,hi-r.xz);col+=nc*smoothstep(.05,.0,min(e.x,e.y))*1.3;tw=tt;hit=true;break;}}}}
  if(d.y<0.){float tg=-ro.y/d.y;if(tg<te){vec3 q=ro+d*tg;col=vec3(.02,.015,.05);float lane=smoothstep(.05,.0,abs(abs(q.x-.5)-.4));float tr=fract(q.z*.35-uTime*(q.x>.5?-.9:1.6));col+=(q.x>.5?vec3(1.,.12,.15):vec3(1.,.95,.8))*lane*smoothstep(.75,1.,tr)*3.;col+=vec3(.5,.1,.5)*.15;tw=tg;hit=true;break;}}
  t=te;if(t>48.)break;if(sd.x<sd.y){sd.x+=dl.x;cell.x+=st.x;}else{sd.y+=dl.y;cell.y+=st.y;}}
 if(hit)c=mix(fogc,col,exp(-tw*tw*.0022));
 // carros voadores
 for(int i=0;i<7;i++){float k=float(i);float z=mod(k*6.3-uTime*(2.+k*.35)*(mod(k,2.)<.5?1.:-.5)-T,40.)+1.;vec3 q=vec3(.5+(mod(k,2.)<.5?-.42:.42),2.6+h11(k)*2.6,0)-vec3(ro.x,ro.y,0);q.z=z;float a=sin(uTime*.19)*.16+uTilt.x*.16;q.xz=rot(-a)*q.xz;q.xy=rot(-sin(uTime*.23)*.1)*q.xy;if(q.z<.8||z>tw)continue;
  vec2 s=q.xy/q.z*1.05+vec2(0.,.06-uTilt.y*.12);vec3 lc=mod(k,2.)<.5?vec3(1.,.9,.7):vec3(1.,.15,.2);for(int e=-1;e<=1;e+=2){vec2 w=p-s-vec2(float(e)*.07/q.z,0);c+=lc*.00035/(dot(w,w)+.00012)/(1.+z*.25)*(1.+2./z);}}
 finish(1.-exp(-c*1.35));}
