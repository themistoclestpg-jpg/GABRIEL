#version 300 es
precision highp float;
// halo, contraste e nitidez das cenas calculadas
uniform sampler2D uScene,uBloom;uniform vec2 uFull,uOff,uTile;out vec4 o;
vec3 b(vec2 u){vec3 s=vec3(0);for(int i=1;i<6;i++){float l=float(i);vec2 e=.75*exp2(l)/vec2(textureSize(uBloom,0));for(int k=0;k<4;k++){vec3 t=textureLod(uBloom,u+e*(vec2(k&1,k>>1)*2.-1.),l).rgb;s+=t*t;}}return s*.05;}
void main(){vec2 u=(gl_FragCoord.xy+uOff)/uFull,t=gl_FragCoord.xy/uTile,e=1./vec2(textureSize(uScene,0));vec3 c=texture(uScene,t).rgb;vec3 n=(texture(uScene,t+vec2(e.x,0)).rgb+texture(uScene,t-vec2(e.x,0)).rgb+texture(uScene,t+vec2(0,e.y)).rgb+texture(uScene,t-vec2(0,e.y)).rgb)*.25;
 c=max(c+(c-n)*.35,0.);c*=c;vec3 g=b(u)*.7;c=c+g-c*g*.6;c=sqrt(c);c=mix(c,c*c*(3.-2.*c),.18);vec2 v=u-.5;c*=1.-.30*dot(v,v)*1.6;o=vec4(c,1.);}
