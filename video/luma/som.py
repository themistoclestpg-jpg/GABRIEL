"""Trilha e efeitos sintetizados + mixagem com a narração.  uso: som.py <pasta com voz.wav e riso_*.wav>"""
import sys,json,wave,numpy as np
O=sys.argv[1]; SR=44100; T=json.load(open("tempos.json")); D=T["dur"]; N=int(D*SR)+SR
L={}; ls=T["linhas"]
for i,l in enumerate(ls):
    e=ls[i+1]["t"] if i+1<len(ls) else D; a=l["t"] if i else 0; L[l["id"]]=(a,e)
at=lambda id,f=0:L[id][0]+f*(L[id][1]-L[id][0])
def quando(id,w):
    l=[l for l in ls if l["id"]==id][0]; h=[c[0] for c in l["caps"] if w in c[1].lower()]; return h[-1] if h else at(id,.5)
DORMIR="cama" in L; rng=np.random.default_rng(3); mus=np.zeros((N,2)); fx=np.zeros((N,2))
def put(b,x,t,g=1,p=0):
    i=int(t*SR)
    if i<0 or i>=N: return
    x=x[:N-i]; b[i:i+len(x),0]+=x*g*min(1,1-p); b[i:i+len(x),1]+=x*g*min(1,1+p)
tt=lambda d:np.arange(int(d*SR))/SR
hz=lambda m:440*2**((m-69)/12)
def fil(x,lo,hi):
    F=np.fft.rfft(x); f=np.fft.rfftfreq(len(x),1/SR); return np.fft.irfft(F/(1+(f/hi)**4)*(1-1/(1+(f/max(lo,1))**4)),len(x))
C={}
def nt(k,m,d=1.):
    if (k,m,d) in C: return C[k,m,d]
    f=hz(m); t=tt(d)
    if k=="mar": x=np.sin(TAU*f*t)*np.exp(-t*6)+.35*np.sin(TAU*f*3.93*t)*np.exp(-t*16)+.12*np.sin(TAU*f*9.2*t)*np.exp(-t*40)
    elif k=="cai": x=np.sin(TAU*f*t)*np.exp(-t*2.6)+.3*np.sin(TAU*f*2*t)*np.exp(-t*4)+.16*np.sin(TAU*f*5.4*t)*np.exp(-t*9)
    elif k=="bx": x=sum(np.sin(TAU*f*n*t)/n**1.4*np.exp(-t*(3+n*1.6)) for n in range(1,7))
    elif k=="pz": x=sum(np.sin(TAU*f*n*t+n)/n**1.1*np.exp(-t*(6+n*3)) for n in range(1,9))*.7
    elif k=="cor": x=sum(np.sin(TAU*f*(1+dt)*n*t+n*dt*900)/n**1.7 for n in range(1,7) for dt in(-.003,0,.0035))/2.4; e=np.minimum(1,np.minimum(t/.18,(d-t)/.35)); x*=np.maximum(e,0)
    x[:60]*=np.linspace(0,1,60); x[-200:]*=np.linspace(1,0,200); C[k,m,d]=x; return x
TAU=2*np.pi
ruido=lambda d:rng.standard_normal(int(d*SR))
def shaker(d=.06): return fil(ruido(d),5000,14000)*np.exp(-tt(d)*60)
def bumbo(): t=tt(.3); return np.sin(TAU*(48*t+ 9*(1-np.exp(-t*30))))*np.exp(-t*11)
def palma(): x=fil(ruido(.16),900,5000); return x*np.exp(-tt(.16)*28)
AC={"C":[48,64,67,72],"G":[43,62,67,71],"Am":[45,64,69,72],"F":[41,65,69,72],"Em":[40,64,67,71],"Dm":[38,65,69,74],"E":[40,64,68,71]}
MEL=[76,None,79,76,74,None,72,None, 74,None,76,74,72,None,67,None, 69,None,72,69,72,None,76,None, 74,72,74,76,74,None,None,None]
AVO=[67,72,76,None,74,72,None,None, 69,72,77,None,76,72,None,None, 67,71,74,None,79,76,None,None, 74,72,None,None,72,None,None,None]
def tema(a,b,bpm=112,cheio=0,g=1.):
    q=60/bpm/2; i=0; pr=["C","G","Am","F"]
    while a+i*q<b-.05:
        t=a+i*q; ac=AC[pr[(i//8)%4]]
        if i%4==0: put(mus,nt("bx",ac[0],.7),t,.34*g)
        if i%4==2: put(mus,nt("bx",ac[0]+7,.5),t,.2*g)
        if i%2==1:
            for m in ac[1:]: put(mus,nt("pz",m,.4),t,.075*g,.25)
        n=MEL[i%32]
        if n: put(mus,nt("mar",n,.8),t,.17*g,-.25)
        if cheio and n: put(mus,nt("cai",n+12,1.),t,.08*g,.35)
        put(mus,shaker(),t,(.09 if i%2 else .05)*g,.4)
        if cheio:
            if i%4==0: put(mus,bumbo(),t,.5*g)
            if i%4==2: put(mus,palma(),t,.16*g)
            if i%8==0:
                for m in ac[1:]: put(mus,nt("cor",m,8*q+.2),t,.06*g)
        i+=1
def avo(a,b,bpm=88,g=1.,cordas=1,ini=0):
    q=60/bpm/2; pr=["C","F","G","C"]; i=ini
    while a+(i-ini)*q<b-.05:
        t=a+(i-ini)*q; ac=AC[pr[(i//8)%4]]; n=AVO[i%32]
        if n: put(mus,nt("cai",n,1.6),t,.2*g,.1)
        if i%8==0 or i==ini:
            put(mus,nt("bx",ac[0],1.4),t,.2*g)
            if cordas:
                for m in ac[1:]: put(mus,nt("cor",m,min(8*q+.4,b-t+.3)),t,.055*g)
        if i%2==0: put(mus,nt("pz",ac[1+(i//2)%3],.5),t,.06*g,-.3)
        i+=1
def tenso(a,b,g=1.):
    q=.27; i=0
    while a+i*q<b-.05:
        t=a+i*q; r=[38,38,41,37][(i//8)%4]
        put(mus,nt("bx",r-0,.5),t,(.34 if i%4==0 else .18)*g)
        if i%8==0:
            for m in(r+12,r+15,r+18): put(mus,nt("cor",m,8*q+.2),t,.06*g)
        if i%4==0: put(mus,bumbo(),t,.55*g)
        put(mus,shaker(.04),t,.05*g,.3 if i%2 else -.3); i+=1
abre=at("abre",.42)
if DORMIR:
    avo(.1,at("intro")-.1,bpm=66,g=.9); tema(at("intro"),at("nunca"),bpm=92,g=.85); avo(at("nunca"),at("bento")-.1); tema(at("bento"),at("finge",.9),bpm=92,g=.7); 
    avo(at("muda"),at("muda",.4),bpm=66,g=.5)
    tenso(at("torre"),at("sobra"),g=.75)
    avo(at("sobra")+.1,at("abre"),bpm=72,g=.75,cordas=1)
    avo(abre+.1,at("engole"),bpm=100,g=1.25)
    for k in range(7): put(mus,nt("pz",60+[0,3,6,1,4,7,2][k],.3),at("cocega")+k*.17,.2,(-1)**k*.4)
    tema(at("ri",.6),at("vazio")-.1,bpm=108,cheio=1,g=.9)
    for k,m in enumerate([67,72,76]): put(mus,nt("cai",m,2),at("vazio")+.2+k*.55,.17)
    avo(at("elari",.12),at("fim")-.1,bpm=92,g=1.15)
    tema(at("fim"),at("cta")-.1,bpm=92,g=.7); avo(at("cta"),D-2.6,bpm=60,g=.85)
    for k,m in enumerate([67,72,76,84]): put(mus,nt("cai",m,2.),D-2.5+k*.32,.13)
else:
    tema(0,at("nunca")); avo(at("nunca"),at("bento")-.1); tema(at("bento"),at("finge",.95),g=.85); 
    tema(at("muda"),at("muda",.36),g=.5)
    tenso(at("torre"),at("sobra"))
    avo(at("sobra")+.1,at("abre"),bpm=72,g=.75,cordas=1)
    avo(abre+.1,at("engole"),bpm=100,g=1.25)
    for k in range(7): put(mus,nt("pz",60+[0,3,6,1,4,7,2][k],.3),at("cocega")+k*.17,.2,(-1)**k*.4)
    tema(at("ri",.6),at("vazio")-.1,bpm=126,cheio=1,g=.95)
    for k,m in enumerate([67,72,76]): put(mus,nt("cai",m,2),at("vazio")+.2+k*.55,.17)
    avo(at("elari",.12),at("fim")-.1,bpm=92,g=1.15)
    tema(at("fim"),D-1.3,g=.95)
    for k,m in enumerate([72,76,79,84]): put(mus,nt("cai",m,2.),D-1.3+k*.09,.17)
# ---- efeitos ----
def whoosh(d=.35): 
    x=ruido(d);t=tt(d);e=np.sin(np.pi*t/d)**2; return (fil(x,300,1500)*(1-t/d)+fil(x,1200,5000)*(t/d))*e
def pop(): t=tt(.12); return np.sin(TAU*(380*t+2600*t*t))*np.exp(-t*30)
def clac(): t=tt(.12); return fil(ruido(.12),1500,7000)*np.exp(-t*70)*.7+np.sin(TAU*900*t)*np.exp(-t*60)*.4
def varinha(d=1.,s=1):
    x=np.zeros(int((d+1)*SR))
    for k in range(int(d*14)): n=nt("cai",[84,86,88,91,93,96,98,100][(k*s)%8 if s>0 else 7-k%8],.7); i=int(k/14*SR); x[i:i+len(n)]+=n*.4
    return x
def sinoS(): t=tt(2.6); return sum(a*np.sin(TAU*196*r*t)*np.exp(-t*d) for r,a,d in((.5,.5,.9),(1,.8,1.2),(1.19,.6,1.6),(1.5,.4,2),(2,.6,2.2),(2.74,.35,3.5),(4.1,.2,6)))*.5
def buzina(): 
    o=[]
    for d,f in((.16,300),(.34,250)): t=tt(d);x=np.tanh(3*sum(np.sin(TAU*f*n*t)/n for n in range(1,8)))*np.minimum(1,np.minimum(t/.015,(d-t)/.04)); o+=[x,np.zeros(int(.05*SR))]
    return fil(np.concatenate(o),250,3000)
def trovao(d=2.): t=tt(d); x=fil(ruido(d),30,260)*3; return np.tanh(x*(np.exp(-t*2.2)+.5*np.exp(-((t-.5)/.2)**2)))+fil(ruido(d),800,6000)*np.exp(-t*18)*.6
def latido(): t=tt(.2); f=520-900*t; ph=TAU*np.cumsum(f)/SR; x=np.tanh(2.5*sum(np.sin(ph*n)/n for n in range(1,9)))+.5*ruido(.2); return fil(x,350,2200)*np.sin(np.pi*np.minimum(1,t/.18))**.7
def choro(d=.8): 
    t=tt(d); f=470+90*np.sin(np.pi*t/d)+9*np.sin(TAU*7*t); ph=TAU*np.cumsum(f)/SR; x=sum(np.sin(ph*n)/n**.6 for n in range(1,12)); return (fil(x,800,1500)+.5*fil(x,2600,3600)+.3*fil(x,300,700))*np.sin(np.pi*t/d)**.5*.4
def gole(): t=tt(.45); f=420-620*t; return (np.sin(TAU*np.cumsum(np.maximum(f,70))/SR)*np.exp(-t*6)+.3*fil(ruido(.45),200,900)*np.exp(-t*9))
def rugido(d=1.1): t=tt(d); f=52+10*np.sin(TAU*3*t); ph=TAU*np.cumsum(f)/SR; x=np.tanh(2*sum(np.sin(ph*n)/n**.7 for n in range(1,14)))*(1+.5*np.sin(TAU*27*t)); return fil(x,60,700)*np.sin(np.pi*t/d)**.6
def ronco(d=.32): t=tt(d); return fil(ruido(d),250,1500)*(.5+.5*np.sign(np.sin(TAU*34*t)))*np.sin(np.pi*t/d)*1.6
norm=lambda x,r=.12:x/np.sqrt((x**2).mean()+1e-9)*r
import soundfile as sf
def arq(p):
    a,sr=sf.read(p); z=np.where(abs(a)>.03*abs(a).max())[0]; a=a[z[0]:z[-1]]; return norm(np.interp(np.arange(0,len(a),sr/SR),np.arange(len(a)),a))
tom=lambda x,k:np.interp(np.arange(0,len(x),k),np.arange(len(x)),x)
R1=arq(f"{O}/riso_avo.wav"); R2=arq(f"{O}/riso_luma.wav"); R3=tom(R1,1.3); R4=tom(R2,.86)
print("risadas",[round(len(r)/SR,2) for r in(R1,R2,R3,R4)])
def som(x,t,g,p=0): put(fx,norm(x)*g/.12*.12,t,1,p)
E=[(whoosh(),at("intro",.56)-.12,.5),(pop(),at("intro",.6),.5),(varinha(.8),at("caca",.3),.35),(pop(),at("pega")+.05,.6),(varinha(.5),at("pega",.15),.35),(clac(),quando("pega","*fecha")+.14,.9),
 (R3,at("tipos1")+.1,.35),(R4,at("tipos1")+.35,.28),(buzina(),at("tipos2")+.12,.75),(trovao(),at("tipos3")+.05,1.),(clac(),at("tipos3",.62),1.),(trovao(1.2),at("tipos3",.3),.4),
 (whoosh(.7),at("oficina"),.45),(pop(),at("oficina",.5),.6),(varinha(.7),at("nunca",.05),.2),(R1,at("avo")+.1,.22),(pop(),at("escapa")+.02,.6),(varinha(1.,-1),at("escapa",.1),.35),
 (whoosh(),at("bento"),.4),(clac(),at("finge",.16),.6),(whoosh(.5),at("torre",.25),.4),(rugido(),at("silencio"),.9),(rugido(.8),quando("silencio","*com"),.8),(whoosh(.8),quando("silencio","*com"),.5),
 (clac(),at("sobe",.5),.35),(clac(),at("sobe",.6),.35),(whoosh(),at("joga1",.08),.6),(gole(),at("joga1",.5)+.12,1.),(whoosh(),at("joga2",.08),.6),(gole(),at("joga2",.5)+.12,1.),(trovao(1.4),at("joga2",.64),.5),(rugido(.9),at("joga2",.66),.8),
 (pop(),abre,1.),(varinha(1.6),abre+.05,.5),(whoosh(.6),abre,.6),(whoosh(.5),at("risada",.78),.6),(gole(),at("engole")+.15,1.),
 (rugido(.5),at("ri"),.35),(rugido(.4),at("ri",.3),.45),(whoosh(.7),at("ri",.6),1.),(varinha(1.5),at("ri",.6),.5),(whoosh(.6),at("volta",.5),.5),
 (sinoS(),at("volta2"),.8),(latido(),quando("volta2","cachorro")+.08,.8),(latido(),quando("volta2","cachorro")+.34,.7),(choro(),quando("volta2","o *beb")+.03,.6),(choro(.9),quando("volta2","também"),.4),
 (latido(),at("rua",.8),.3),(varinha(.9),at("elari",.17),.3),(varinha(.8),at("nela",.4),.4),(pop(),at("fim",.58),.6),(fil(ruido(.5),2500,9000)*np.sin(np.pi*tt(.5)/.5),at("fim",.62),.35)]
E+=[(clac(),at("dorme",.42)+1.1,.35),(varinha(.8),at("cama",.62)+.5,.2)] if DORMIR else [(pop(),at("cta",.34),.4)]
for k in range(5): E.append((latido(),at("intro")+.3+k*.42,.1))
for x,t,g in E: som(x,t,g,rng.uniform(-.2,.2))
# risada do avô, em destaque na pausa depois da fala, com o ronquinho; depois ecoa na Luma e na rua
fr=[l for l in ls if l["id"]=="risada"][0]; f0=fr["t"]+fr["d"]-.05; r=R1[:int(1.75*SR)].copy(); r[-2000:]*=np.linspace(1,0,2000)
som(r,f0,1.); som(ronco(),f0+len(r)/SR-.05,.8)
fr=[l for l in ls if l["id"]=="elari"][0]; f0=fr["t"]+fr["d"]-.1; r=R2[:int(1.15*SR)].copy(); r[-1500:]*=np.linspace(1,0,1500); som(r,f0,.85); som(ronco(.26),f0+len(r)/SR-.03,.6)
for k in range(12):
    v=[R1,R2,R3,R4][k%4]; s=rng.uniform(.88,1.15); v=np.interp(np.arange(0,len(v),s),np.arange(len(v)),v); som(v,at("rua",.3)+k*.3,.2,(-1)**k*rng.uniform(.2,.8))
# bate coração na decisão
t=at("treme")
while t<at("abre",.4):
    for d,g in((0,.7),(.2,.45)): put(fx,bumbo(),t+d,g*.6)
    t+=.95
# silêncio: só um vento distante
a,b=at("muda",.4),at("torre"); w=fil(ruido(b-a),120,420); put(fx,norm(w,.018)*np.minimum(1,np.minimum(tt(b-a)[:len(w)]/.6,1)),a)
# ---- mixagem ----
f=wave.open(f"{O}/voz.wav"); v=np.frombuffer(f.readframes(10**9),np.int16)/32768; v=np.interp(np.arange(N)/SR,np.arange(len(v))/f.getframerate(),v,right=0)
env=np.convolve(abs(v),np.ones(int(.12*SR))/int(.12*SR),"same") if 0 else None
c=np.cumsum(np.concatenate([[0],abs(v)])); k=int(.15*SR); env=np.zeros(N); env[k:]=(c[k+1:]-c[:-k-1])[:N-k]/k; env=np.roll(env,-k//2)
duck=1-.4*np.clip(env/.05,0,1)
def rev(x):  # sala curta
    ir=ruido(.9)*np.exp(-tt(.9)*7); n=1<<int(np.ceil(np.log2(len(x)+len(ir)))); h=np.fft.rfft(ir/np.sqrt((ir**2).sum()),n); return np.stack([np.fft.irfft(np.fft.rfft(x[:,c],n)*h,n)[:len(x)] for c in(0,1)],1)
mus=mus+.16*rev(mus); fx=fx+.14*rev(fx)
rm=lambda x:np.sqrt((x[abs(x).max(1)>1e-3]**2).mean())
mix=v[:,None]*1.0+mus*((.05 if DORMIR else .062)/rm(mus))*duck[:,None]+fx*(.5 if DORMIR else .65)*(1-.25*(1-duck[:,None])/.45)
n=int(D*SR); mix=mix[:n]; mix[-int(.7*SR):]*=np.linspace(1,0,int(.7*SR))[:,None]; mix=np.tanh(mix*1.1)
mix*=.95/abs(mix).max(); w=wave.open(f"{O}/mix.wav","w"); w.setparams((2,2,SR,0,"NONE","")); w.writeframes((mix*32767).astype(np.int16).tobytes()); w.close()
db=lambda a,b:round(20*np.log10(np.sqrt((mix[int(a*SR):int(b*SR)]**2).mean())+1e-9),1)
print("nível dB: tema",db(0,13),"mudo(pausa)",db(at("sino")+1.45,at("cao")),"risada",db(f0-22,f0-21),"festa",db(at("ri",.6),at("vazio")))
