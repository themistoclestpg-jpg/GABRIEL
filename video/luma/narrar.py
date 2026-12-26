"""Gera a narração (Kokoro, voz pm_alex) e o tempo de cada fala.
uso: narrar.py <pasta-modelos> <pasta-saida>"""
import sys,json,re,wave,numpy as np
from multiprocessing import Pool
M,O=sys.argv[1:3]; VOZ,VEL="pm_alex",1.12
L=[[p.strip() for p in l.split("|")] for l in open("roteiro.txt") if l.strip() and l[0]!="#"]
def syn(part):
    import onnxruntime as rt
    from kokoro_onnx import Kokoro
    so=rt.SessionOptions(); so.intra_op_num_threads=1
    k=Kokoro.from_session(rt.InferenceSession(f"{M}/kokoro.onnx",so),f"{M}/voices.bin")
    r=[]
    for i in part:
        a,sr=k.create(L[i][2].replace("*",""),voice=VOZ,speed=VEL,lang="pt-br"); a=np.asarray(a).ravel()
        nz=np.where(abs(a)>.012)[0]; a=a[max(0,nz[0]-600):nz[-1]+1800]
        a[-600:]*=np.linspace(1,0,600); r.append((i,a/np.sqrt((a**2).mean())*.09))
    return r
if __name__=="__main__":
    n=len(L)
    with Pool(4) as p: res=dict(x for r in p.map(syn,[range(j,n,4) for j in range(4)]) for x in r)
    sr=24000; t=.25; out=[np.zeros(int(sr*t))]; J=[]
    for i,(id,gap,txt) in enumerate(L):
        a=res[i]; d=len(a)/sr; w=txt.split(); caps=[]
        # legenda: blocos de até 3 palavras, tempo proporcional às letras
        wt=[len(re.sub(r"\W","",x))+1.5+(3 if x.rstrip("*")[-1] in ".?:!" else 1.5 if x.rstrip("*")[-1]=="," or x.endswith(",") else 0) for x in w]
        tot=sum(wt)-(3 if len(w) else 0); c=0; cur=[];st=0
        for q,(x,y) in enumerate(zip(w,wt)):
            cur.append(x); c+=y
            if len(cur)==3 or re.search(r"[.?!:,]\*?$",x) or q==len(w)-1 or sum(map(len,cur))>15:
                caps.append([round(t+st/tot*d,3)," ".join(cur)]); cur=[]; st=c
        for q in range(1,len(caps)):  # evita palavra sozinha no fim da frase
            p,u=caps[q-1][1].split(),caps[q][1].split()
            if len(u)==1 and len(p)==3 and not re.search(r"[.?!:,]\*?$",p[-1]):
                caps[q]=[round(caps[q-1][0]*.4+caps[q][0]*.6,3)," ".join([p[-1]]+u)]; caps[q-1][1]=" ".join(p[:2])
        J.append(dict(id=id,t=round(t,3),d=round(d,3),end=round(t+d+float(gap),3),caps=caps))
        z=np.zeros(int(sr*float(gap))); out+=[a,z]; t+=(len(a)+len(z))/sr
    a=np.concatenate(out); f=wave.open(f"{O}/voz.wav","w"); f.setparams((1,2,sr,0,"NONE","")); f.writeframes((np.clip(a/abs(a).max()*.95,-1,1)*32767).astype(np.int16).tobytes())
    json.dump(dict(dur=round(t,3),linhas=J),open("tempos.json","w"),ensure_ascii=False,indent=0); print(t)
