#version 300 es
precision highp float;
precision highp int;
out vec4 outColor;
uniform vec2 uFull;    // resolução total da imagem final
uniform vec2 uOff;     // deslocamento do bloco (exportação 8K em partes)
uniform vec2 uTilt;    // inclinação do aparelho, -1..1
uniform float uTime;
uniform float uDepthAmt; // intensidade do 3D
uniform float uFxAmt;    // intensidade dos efeitos
#define FC (gl_FragCoord.xy + uOff)
#define PI 3.14159265
#define TAU 6.2831853
float h11(float p){p=fract(p*.1031);p*=p+33.33;p*=p+p;return fract(p);}
float h21(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
vec2 h22(vec2 p){vec3 q=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));q+=dot(q,q.yzx+33.33);return fract((q.xx+q.yz)*q.zy);}
float h31(vec3 p){p=fract(p*.1031);p+=dot(p,p.zyx+31.32);return fract((p.x+p.y)*p.z);}
mat2 rot(float a){float c=cos(a),s=sin(a);return mat2(c,-s,s,c);}
float n2(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
 return mix(mix(h21(i),h21(i+vec2(1,0)),f.x),mix(h21(i+vec2(0,1)),h21(i+vec2(1,1)),f.x),f.y);}
float n3(vec3 p){vec3 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
 return mix(mix(mix(h31(i),h31(i+vec3(1,0,0)),f.x),mix(h31(i+vec3(0,1,0)),h31(i+vec3(1,1,0)),f.x),f.y),
 mix(mix(h31(i+vec3(0,0,1)),h31(i+vec3(1,0,1)),f.x),mix(h31(i+vec3(0,1,1)),h31(i+vec3(1,1,1)),f.x),f.y),f.z);}
float fbm(vec2 p){float a=.5,s=0.;for(int i=0;i<5;i++){s+=a*n2(p);p=mat2(1.6,1.2,-1.2,1.6)*p;a*=.5;}return s;}
float fbm3(vec3 p){float a=.5,s=0.;for(int i=0;i<4;i++){s+=a*n3(p);p=p*2.03+vec3(1.7,9.2,3.1);a*=.5;}return s;}
// estrelas cintilantes; p em unidades de tela
vec3 starField(vec2 p,float dens){vec3 c=vec3(0);for(int k=0;k<3;k++){float s=dens*(1.+float(k)*.8);vec2 q=p*s+float(k)*17.3,i=floor(q),f=fract(q)-.5;
 vec2 r=h22(i);float b=step(.72,h21(i+4.7));float d=length(f-(r-.5)*.7);float tw=.6+.4*sin(uTime*(1.+3.*r.x)+r.y*TAU);
 c+=b*tw*smoothstep(.07,0.,d)*mix(vec3(.6,.75,1),vec3(1,.85,.7),r.x)*(1.-float(k)*.22);}return c;}
void finish(vec3 c){c+=(h21(gl_FragCoord.xy+fract(uTime))-.5)/200.;outColor=vec4(clamp(c,0.,1.),1.);}
