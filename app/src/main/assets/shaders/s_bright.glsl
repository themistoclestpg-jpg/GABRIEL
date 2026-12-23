#version 300 es
precision highp float;
// luz que transborda das cenas calculadas
uniform sampler2D uScene;uniform vec2 uFull;out vec4 o;
void main(){vec2 u=gl_FragCoord.xy/uFull,e=.5/uFull;vec3 c=vec3(0);for(int i=0;i<4;i++){vec3 k=texture(uScene,u+vec2(i&1,i>>1)*2.*e-e).rgb;k*=k;c+=k*smoothstep(.55,1.05,max(k.r,max(k.g,k.b)));}o=vec4(sqrt(c*.25),1.);}
