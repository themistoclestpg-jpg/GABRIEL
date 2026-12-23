#version 300 es
precision highp float;
precision highp int;
// luz de ambiente fotografado; cores guardadas como sqrt(c/(1+c))
uniform sampler2D uEnv;
uniform float uTime,uEnvRot,uExpo;
uniform vec3 uCam,uSun,uSunCol;
#define PI 3.14159265
#define TAU 6.2831853
vec3 dec(vec3 v){v*=v;return v/(1.004-v);}
vec3 enc(vec3 c){c=max(c,0.);return sqrt(c/(1.+c));}
vec2 sph(vec3 d){return vec2(fract(atan(d.x,-d.z)/TAU+.5+uEnvRot),acos(clamp(d.y,-1.,1.))/PI);}
vec3 env(vec3 d,float r){vec2 u=sph(d);float l=r<.15?r/.15:r<.35?1.+(r-.15)/.2:r<.65?2.+(r-.35)/.3:3.+(r-.65)/.35;return dec(textureLod(uEnv,u,l).rgb);}
float h11(float p){p=fract(p*.1031);p*=p+33.33;p*=p+p;return fract(p);}
float h21(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
vec3 h33(vec3 p){p=fract(p*vec3(.1031,.1030,.0973));p+=dot(p,p.yxz+33.33);return fract((p.xxy+p.yxx)*p.zyx);}
float n2(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h21(i),h21(i+vec2(1,0)),f.x),mix(h21(i+vec2(0,1)),h21(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p){float a=.5,s=0.;for(int i=0;i<5;i++){s+=a*n2(p);p=mat2(1.6,1.2,-1.2,1.6)*p;a*=.5;}return s;}
