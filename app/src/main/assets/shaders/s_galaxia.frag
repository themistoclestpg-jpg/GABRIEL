void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec3 c=starField(p+uTilt*.02,16.)*.8+starField(rot(.7)*p*1.3+uTilt*.04,26.)*.5;
 c+=vec3(.05,.02,.1)*fbm(p*2.+3.)+vec3(.0,.03,.08)*fbm(p*3.-uTime*.01);
 vec3 ro=vec3(0,0,-2.6),d=normalize(vec3(p,1.45));mat2 A=rot(-1.02+uTilt.y*.35),B=rot(.42+uTilt.x*.3);
 ro.yz=A*ro.yz;d.yz=A*d.yz;ro.xy=B*ro.xy;d.xy=B*d.xy;
 float j=h21(gl_FragCoord.xy);vec3 acc=vec3(0);float al=1.;
 // volume do disco
 float t0=(.32-ro.y)/d.y,t1=(-.32-ro.y)/d.y;if(t0>t1){float x=t0;t0=t1;t1=x;}t0=max(t0,0.);t1=min(t1,6.);
 for(int i=0;i<40;i++){float t=mix(t0,t1,(float(i)+j)/40.);vec3 q=ro+d*t;float r=length(q.xz);if(r>1.75)continue;
  float th=.035+.2*exp(-r*r*9.);float dens=exp(-abs(q.y)/th);float a=atan(q.z,q.x)+uTime*.11/(r+.35)*.6;float w=2.*a-log(r+.03)*5.2;
  vec2 rq=rot(-uTime*.07)*q.xz;float nn=fbm3(vec3(rq*5.,q.y*6.));float arm=mix(.55,pow(.5+.5*cos(w+nn*1.8),2.6),smoothstep(.08,.38,r));
  float g=dens*(arm*1.5+.12)*exp(-r*1.5)*smoothstep(1.75,.9,r)*(.35+1.3*nn);
  float dust=dens*smoothstep(.5,.75,nn)*pow(.5+.5*cos(w-1.1),4.)*smoothstep(.15,.4,r);
  vec3 k=mix(vec3(1.,.8,.5),mix(vec3(.75,.35,.95),vec3(.3,.55,1.),smoothstep(.4,1.1,r)),smoothstep(.05,.5,r));
  k+=vec3(1.,.2,.4)*smoothstep(.62,.8,nn)*arm*1.4;
  float st=(t1-t0)/40.;acc+=al*k*g*st*17.;al*=exp(-(dust*7.+g*1.4)*st*2.2);}
 // estrelas do disco
 float tp=-ro.y/d.y;vec2 q=rot(-uTime*.05)*(ro+d*tp).xz;float r=length(q);acc+=starField(q,34.)*exp(-r*1.6)*1.4*al;
 vec2 pc=p;acc+=vec3(1.,.82,.55)*(.018/(dot(pc*vec2(1.,1.5),pc*vec2(1.,1.5))+.02));
 c=c*al+acc;c=1.-exp(-c*1.2);finish(c);}
