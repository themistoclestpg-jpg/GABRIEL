// Acabamento: halo, partículas, cor de cinema, vinheta e grão
uniform sampler2D uScene,uBloom;
uniform vec2 uFull,uOff,uTile,uTilt;
uniform float uFxAmt,uBloomAmt,uSat,uCa;
uniform vec3 uTintLo,uTintHi;
out vec4 o;
vec3 bl(vec2 u){vec3 s=vec3(0);float w=1.;for(int i=1;i<7;i++){float l=float(i);vec2 e=.75*exp2(l)/vec2(textureSize(uBloom,0));s+=w*.25*(dec(textureLod(uBloom,u+e,l).rgb)+dec(textureLod(uBloom,u-e,l).rgb)+dec(textureLod(uBloom,u+e*vec2(1,-1),l).rgb)+dec(textureLod(uBloom,u+e*vec2(-1,1),l).rgb));w*=.86;}return s*.2;}
vec3 aces(vec3 x){return clamp(x*(2.51*x+.03)/(x*(2.43*x+.59)+.14),0.,1.);}
void main(){vec2 u=(gl_FragCoord.xy+uOff)/uFull,p=(u-.5)*vec2(uFull.x/uFull.y,1.);vec2 ca=(u-.5)*dot(u-.5,u-.5)*uCa,q0=gl_FragCoord.xy/uTile;
 vec4 s=texture(uScene,q0);vec3 c=vec3(dec(texture(uScene,q0+ca).rgb).r,dec(s.rgb).g,dec(texture(uScene,q0-ca).rgb).b);vec3 b=bl(u);c+=b*uBloomAmt;
#ifdef FX_RAIN
 for(int i=0;i<3;i++){float f=float(i),z=14.+f*11.;vec2 q=p+uTilt*(.05-.012*f);q.x+=q.y*.05;q*=vec2(z,z*.11);float id=floor(q.x);q.y+=uTime*(2.7-.35*f)+h11(id+f*31.)*20.;float r=h21(vec2(id,floor(q.y))+f*7.);vec2 g=fract(q)-.5;float x=g.x+(r-.5)*.6;c+=(vec3(.10,.11,.13)+b*1.6)*smoothstep(.045,.0,abs(x))*smoothstep(.5,-.2,abs(g.y)*2.)*step(.58,r)*(.55-.12*f)*uFxAmt;}
#endif
#ifdef FX_EMBERS
 for(int i=0;i<4;i++){float f=float(i),z=5.+f*3.5;vec2 q=(p+uTilt*(.09-.02*f))*z;q.y-=uTime*(.55+.12*f);q.x+=sin(q.y*1.3+f*2.+uTime*.4)*.35;vec2 id=floor(q);vec3 h=h33(vec3(id,f*9.));vec2 g=fract(q)-.5-(h.xy-.5)*.7;float t=.5+.5*sin(uTime*(2.+4.*h.z)+h.x*40.);c+=vec3(3.6,1.05,.18)*smoothstep(.055,.0,length(g*vec2(1.,.75)))*step(.55,h.z)*(.25+t)*uFxAmt;}
#endif
#ifdef FX_DUST
 for(int i=0;i<3;i++){float f=float(i),z=4.+f*3.;vec2 q=(p+uTilt*(.09-.02*f))*z+vec2(sin(uTime*.13+f),-uTime*.05);vec2 id=floor(q);vec3 h=h33(vec3(id,f*5.));vec2 g=fract(q)-.5-(h.xy-.5)*.8;c+=(vec3(.05)+b*1.1)*smoothstep(.045,.0,length(g))*step(.45,h.z)*(.4+.6*sin(uTime*.7+h.x*30.))*uFxAmt;}
#endif
#ifdef FX_PETALS
 for(int i=0;i<4;i++){float f=float(i),z=3.4+f*2.;vec2 q=(p+uTilt*(.1-.02*f))*z;q.y+=uTime*(.32+.05*f);q.x+=uTime*.12+sin(q.y*1.1+f*3.)*.4;vec2 id=floor(q);vec3 h=h33(vec3(id,f*3.+1.));vec2 g=fract(q)-.5-(h.xy-.5)*.6;float a=uTime*(.6+h.x)+h.y*6.3;g=mat2(cos(a),-sin(a),sin(a),cos(a))*g;g.y/=.35+.65*abs(cos(a*1.7));float d=length(g*vec2(1.,1.7))-.055;c=mix(c,vec3(1.1,.34,.5)*(.55+.6*h.z),smoothstep(.012,.0,d)*step(.62,h.z)*uFxAmt);}
#endif
 float L=dot(c,vec3(.2126,.7152,.0722)),mx=max(c.r,max(c.g,c.b));c=mix(c,vec3(mx)*mix(uTintHi,vec3(1),.3),.75*smoothstep(1.2,9.,mx));c*=mix(uTintLo,uTintHi,smoothstep(.02,.9,L));
 c=pow(aces(c*.82),vec3(1./2.2));c=mix(c,c*c*(3.-2.*c),.3);L=dot(c,vec3(.2126,.7152,.0722));c=clamp(mix(vec3(L),c,uSat),0.,1.);vec2 v=u-.5;c*=1.-.62*pow(dot(v,v)*1.75,1.3);c+=(h21(gl_FragCoord.xy+uOff+fract(uTime)*61.)-.5)*.014;o=vec4(c,1.);}
