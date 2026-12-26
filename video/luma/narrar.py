"""Junta os trechos gravados (gravar.py), alinha cada palavra e escreve tempos.json + voz.wav.
uso: narrar.py <pasta com b0.wav...> <pasta-saida>"""
import sys,json,re,wave,unicodedata,difflib,numpy as np,soundfile as sf
from faster_whisper import WhisperModel
from concurrent.futures import ThreadPoolExecutor
V,O=sys.argv[1:3]
B=[[[p.strip() for p in l.split("|")] for l in b.splitlines() if l.strip() and l[0]!="#"] for b in open("roteiro.txt").read().split("\n\n")]
nz=lambda w:re.sub(r"\W","",unicodedata.normalize("NFD",w.lower()).encode("ascii","ignore").decode())
W=WhisperModel("small",compute_type="int8",cpu_threads=2,num_workers=2)
def alinha(i):
    a,sr=sf.read(f"{V}/b{i}.wav"); b=np.interp(np.arange(0,len(a),sr/16000),np.arange(len(a)),a).astype(np.float32)
    txt=" ".join(l[2].replace("*","") for l in B[i])
    ws=[w for s in W.transcribe(b,language="pt",word_timestamps=True,beam_size=3,condition_on_previous_text=False)[0] for w in s.words]
    alvo=txt.split(); A=[nz(x) for x in alvo]; H=[nz(w.word) for w in ws]; T=[None]*len(A)
    for op,a0,a1,h0,h1 in difflib.SequenceMatcher(None,A,H,autojunk=False).get_opcodes():
        if op=="equal" or (op=="replace"):
            for k in range(a1-a0):
                if op=="equal": T[a0+k]=(ws[h0+k].start,ws[h0+k].end)
                else:
                    s,e=ws[h0].start,ws[h1-1].end; n=a1-a0; T[a0+k]=(s+(e-s)*k/n,s+(e-s)*(k+1)/n)
    falta=[alvo[k] for k in range(len(T)) if T[k] is None]
    for k in range(len(T)):
        if T[k] is None: p=T[k-1][1] if k else 0; T[k]=(p,p+.05)
    igual=difflib.SequenceMatcher(None,A,H).ratio()
    print(f"b{i}: {len(a)/sr:.1f}s igual {igual:.2f} falta {falta} | dif:",[(A[x[1]:x[2]],H[x[3]:x[4]]) for x in difflib.SequenceMatcher(None,A,H).get_opcodes() if x[0]!="equal"])
    return a,sr,T
with ThreadPoolExecutor(2) as p: R=list(p.map(alinha,range(len(B))))
sr=24000; t0=.5; out=[np.zeros(int(sr*t0))]; pos=t0; J=[]
for bi,(a,s_,T) in enumerate(R):
    a=a/np.sqrt((a[abs(a)>.01]**2).mean())*.1; e=np.sqrt(np.convolve(a**2,np.ones(480)/480,"same")); k=0; ini=0
    L=B[bi]; idx=[]
    for l in L: n=len(l[2].split()); idx.append((k,k+n)); k+=n
    for j,(id,gap,txt) in enumerate(L):
        q0,q1=idx[j]; fim=T[q1-1][1]
        if j+1<len(L): # corta no ponto mais silencioso entre as falas
            lo,hi=int((fim-.12)*sr),int((T[q1][0]+.12)*sr); hi=max(hi,lo+2400); c=lo+int(np.argmin(e[lo:hi]))
        else: c=len(a)
        x=a[ini:c].copy(); som=np.where(e[ini:c]>.006)[0]; f0=som[0]/sr if len(som) else 0; f1=som[-1]/sr if len(som) else len(x)/sr
        if j==0: x=x[max(0,int((f0-.08)*sr)):]; d=max(0,f0-.08); 
        else: d=0
        if j==len(L)-1: x=x[:int((f1-d+.15)*sr)]
        x[:120]*=np.linspace(0,1,120); x[-240:]*=np.linspace(1,0,240)
        base=pos-ini/sr-d; P=[(base+u,base+v) for u,v in T[q0:q1]]
        fala0,fala1=base+ini/sr+f0,base+ini/sr+f1
        w=txt.split(); caps=[]; cur=[]; st=0
        for q,z in enumerate(w):
            if not cur: st=q
            cur.append(z)
            if len(cur)==3 or re.search(r"[.?!:,]\*?$",z) or q==len(w)-1 or sum(map(len,cur))>14: caps.append([st,cur]); cur=[]
        for q in range(1,len(caps)):
            p,u=caps[q-1][1],caps[q][1]
            if len(u)==1 and len(p)>=2 and not re.search(r"[.?!:,]\*?$",p[-1]) and len(p[-1])+len(u[0])<17: caps[q]=[caps[q][0]-1,[p[-1]]+u]; caps[q-1][1]=p[:-1]
        cs=[[round(max(P[s][0]-.04,0),3)," ".join(c)] for s,c in caps]; cs[0][0]=round(fala0-.04,3); cs=[[float(max(a,cs[0][0])),b] for a,b in cs]
        sobra=(len(x)/sr)-(fala1-pos); extra=max(0,float(gap)-max(0,sobra))
        J.append(dict(id=id,t=round(fala0,3),d=round(fala1-fala0,3),caps=cs))
        out+=[x,np.zeros(int(extra*sr))]; pos+=len(x)/sr+int(extra*sr)/sr; ini=c
a=np.concatenate(out); f=wave.open(f"{O}/voz.wav","w"); f.setparams((1,2,sr,0,"NONE","")); f.writeframes((np.clip(a/abs(a).max()*.95,-1,1)*32767).astype(np.int16).tobytes()); f.close()
json.dump(dict(dur=round(pos,3),linhas=J),open("tempos.json","w"),ensure_ascii=False,indent=0)
for l in J: print(l["id"],l["t"],l["d"],[c[0] for c in l["caps"]][:6])
print("total",pos)
