#version 300 es
// Vértices das malhas 3D
precision highp float;
layout(location=0) in vec3 aPos;
layout(location=1) in vec4 aNor;   // xyz + oclusão
layout(location=2) in vec2 aUv;
layout(location=3) in uvec4 aMat;  // material, roda
uniform mat4 uVP,uModel;
uniform vec3 uWheel[4];
uniform float uSpin,uMirror,uDrop;
uniform vec4 uBase[24];            // cor, metal
uniform vec4 uProp[24];            // rugosidade, verniz, tipo, textura
uniform vec3 uEmis[24];
out vec3 vW,vN,vO;out vec2 vUv;out float vAo;
flat out vec4 fBase,fProp;flat out vec3 fEmis;
void main(){vec3 p=aPos,n=aNor.xyz;
 if(aMat.y>0u&&uSpin!=0.){vec3 c=uWheel[int(aMat.y)-1];float a=uSpin,s=sin(a),k=cos(a);p-=c;p=vec3(p.x,k*p.y-s*p.z,s*p.y+k*p.z)+c;n=vec3(n.x,k*n.y-s*n.z,s*n.y+k*n.z);}
 if(aMat.y==0u)p.y-=uDrop;
 vO=aPos;vec4 w=uModel*vec4(p,1.);vN=mat3(uModel)*n;if(uMirror>.5){w.y=-w.y;vN.y=-vN.y;}
 vW=w.xyz;vUv=aUv;vAo=aNor.w;int m=int(aMat.x);fBase=uBase[m];fProp=uProp[m];fEmis=uEmis[m];gl_Position=uVP*w;}
