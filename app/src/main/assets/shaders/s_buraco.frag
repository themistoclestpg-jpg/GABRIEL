vec3 bg(vec3 d){vec2 q=vec2(atan(d.x,d.z),d.y*1.6);vec3 c=starField(q,13.)+starField(q*1.4+3.,23.)*.6;float f=fbm(q*2.2+4.);c+=vec3(.22,.07,.32)*f*f*.8+vec3(.02,.09,.22)*fbm(q*3.+9.)*.6;return c;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;float a=uTime*.05+uTilt.x*.5;
 vec3 ro=vec3(sin(a)*13.,1.9+uTilt.y*2.,-cos(a)*13.);vec3 f=normalize(-ro),s=normalize(cross(vec3(0,1,0),f)),u=cross(f,s);
 vec2 pp=rot(.32)*p;vec3 d=normalize(pp.x*s+pp.y*u+1.15*f);
 vec3 x=ro,v=d,acc=vec3(0);float al=1.;float h2=dot(cross(x,v),cross(x,v));bool in_=false;float j=.8+.2*h21(gl_FragCoord.xy);
 for(int i=0;i<150;i++){float r2=dot(x,x),r=sqrt(r2);if(r<1.){in_=true;break;}if(r>16.&&dot(x,v)>0.)break;
  float dt=clamp(.09*r,.04,.7)*j;vec3 ac=-1.5*h2*x/(r2*r2*r);v+=ac*dt;vec3 n=x+v*dt;
  if(x.y*n.y<0.){float k=x.y/(x.y-n.y);vec3 q=mix(x,n,k);float R=length(q.xz);if(R>2.4&&R<7.6){
    float an=atan(q.z,q.x);float w=3.2/pow(R,1.5);vec2 sp=vec2(R*3.,0.);float ph=an+uTime*w*1.6;
    float tex=.35+.9*fbm(vec2(R*4.5,2.5+sin(ph)*2.))*1.1+.4*fbm(vec2(R*13.,cos(ph)*3.));
    float e=smoothstep(2.4,2.9,R)*smoothstep(7.6,3.6,R);vec3 tang=normalize(vec3(-q.z,0,q.x));float dop=pow(1.+.55*dot(tang,-normalize(v)),3.);
    vec3 col=mix(vec3(1.,.93,.8),vec3(1.,.38,.08),smoothstep(2.5,6.,R));float I=e*tex*tex*dop;acc+=al*col*I*1.55;al*=1.-clamp(e*tex*.85,0.,.95);}}
  acc+=al*vec3(1.,.5,.2)*.0035*dt/(.03+abs(x.y)*abs(x.y))*smoothstep(8.,3.,r)*smoothstep(1.8,3.,r);
  x=n;}
 if(!in_)acc+=al*bg(normalize(v));
 acc=1.-exp(-acc*1.05);finish(pow(acc,vec3(.92)));}
