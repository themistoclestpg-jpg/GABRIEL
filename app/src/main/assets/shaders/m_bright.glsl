// Separa só o que brilha, para o halo de luz
uniform sampler2D uScene;
uniform vec2 uFull;
out vec4 o;
void main(){vec2 u=gl_FragCoord.xy/uFull,e=.5/uFull;vec3 c=vec3(0);for(int i=0;i<4;i++){vec3 k=dec(texture(uScene,u+vec2(i&1,i>>1)*2.*e-e).rgb);c+=k*smoothstep(1.1,3.,max(k.r,max(k.g,k.b)));}o=vec4(enc(min(c*.25,vec3(9.))),1.);}
