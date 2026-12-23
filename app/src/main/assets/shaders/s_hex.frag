// Colmeia 3D de metal com luz por baixo
vec4 hexg(vec2 p){vec2 s=vec2(1,1.7320508);vec4 h=floor(vec4(p,p-vec2(.5,1.))/s.xyxy)+.5;vec4 g=vec4(p-h.xy*s,p-(h.zw+.5)*s);return dot(g.xy,g.xy)<dot(g.zw,g.zw)?vec4(g.xy,h.xy):vec4(g.zw,h.zw+.5);}
float hx(vec2 p){p=abs(p);return max(dot(p,vec2(.5,.8660254)),p.x);}
float hh(vec2 id){vec2 c=id*vec2(1,1.7320508);return .28*sin(c.x*.55+uTime*.8)+.28*sin(c.y*.45-uTime*.6)+.3*sin(length(c-vec2(sin(uTime*.2),cos(uTime*.17))*4.)*.9-uTime*1.3)+.12*h21(id);}
float map(vec3 p,out vec2 id){vec4 h=hexg(p.xy);id=h.zw;float z=hh(id);vec2 d=vec2(hx(h.xy)-.455,p.z-z);return min(max(d.x,d.y),0.)+length(max(d,0.))-.025;}
void main(){vec2 p=(FC*2.-uFull)/uFull.y;vec3 ro=vec3(uTime*.12,-3.6,5.6),ta=vec3(uTime*.12+uTilt.x*.8,.2+uTilt.y*.6,0);vec3 f=normalize(ta-ro),s=normalize(cross(f,vec3(0,0,1))),u=cross(s,f);vec3 d=normalize(p.x*s+p.y*u+1.5*f);
 float t=(1.35-ro.z)/d.z;vec2 id;vec3 g=vec3(0);bool hit=false;for(int i=0;i<90;i++){vec3 q=ro+d*t;float h=map(q,id);vec3 k=.5+.5*cos(q.x*.22+q.y*.3+uTime*.25+vec3(0,1.9,3.9));g+=k*.0075*smoothstep(-.3,-1.3,q.z);if(h<.002){hit=true;break;}if(q.z<-1.6)break;t+=min(h*.62,.22);}
 vec3 q=ro+d*t;vec3 kk=.5+.5*cos(q.x*.22+q.y*.3+uTime*.25+vec3(0,1.9,3.9));vec3 c=kk*1.5;
 if(hit){vec2 z,e=vec2(.003,-.003);vec3 n=normalize(e.xyy*map(q+e.xyy,z)+e.yyx*map(q+e.yyx,z)+e.yxy*map(q+e.yxy,z)+e.xxx*map(q+e.xxx,z));vec3 l=normalize(vec3(-.5,.6,.9));float df=max(dot(n,l),0.);vec3 r=reflect(d,n);
  float br=.02*n2(vec2(q.x*4.,q.y*160.));float top=smoothstep(.7,.95,n.z);vec3 b=mix(vec3(.05,.055,.075),vec3(.10,.105,.13),h21(id));c=b*(.25+df)+br*top;c+=vec3(.75,.82,1.)*pow(max(dot(r,l),0.),30.)*.75;c+=vec3(.25,.3,.45)*smoothstep(.2,.9,r.y)*.32;
  float dp=hh(id)-q.z;c+=kk*(1.-top)*smoothstep(.0,1.3,dp)*1.7;float on=step(.93,h21(id+floor(uTime*.3+h21(id)*9.)));float edge=hx(hexg(q.xy).xy);c+=kk*top*on*(smoothstep(.36,.40,edge)*1.4+.12);c+=kk*.05*top*smoothstep(.4,.47,edge);}
 c+=g*1.4;c*=1.-.25*dot(p,p);finish(pow(1.-exp(-c*1.9),vec3(.88)));}
