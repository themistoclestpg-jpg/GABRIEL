import sys,os,numpy as np,cv2,json
from effects import E
S=os.path.dirname(os.path.abspath(__file__));A="/home/user/GABRIEL/app/src/main/assets/";W,H=540,960
ss=lambda a,b,x:(lambda t:t*t*(3-2*t))(np.clip((x-a)/(b-a),0,1))
def run(i):
    e=E[i];kind,_,arg=e[1].partition(":");a=[float(x) for x in arg.split(",")] if arg else []
    d=cv2.imread(f"{S}/art/dgray/{i}.webp",0).astype(np.float32)/255
    im=cv2.cvtColor(cv2.resize(cv2.imread(f"{S}/art/raw/{i}.png")[:,6:762],(W,H),interpolation=cv2.INTER_AREA),cv2.COLOR_BGR2RGB).astype(np.float32)/255
    Y,X=np.mgrid[0:H,0:W].astype(np.float32);Y/=H;X/=W;lum=im@np.array([.3,.55,.15],np.float32);mx=im.max(2);mn=im.min(2);sat=(mx-mn)/(mx+1e-3)
    b=cv2.GaussianBlur(d,(0,0),7);k=24;sl=np.zeros_like(b);sl[k:-k]=(b[2*k:]-b[:-2*k])/(2*k/H);sl[-k:]=sl[-k-1]
    g=cv2.GaussianBlur((ss(.35,.8,sl)*ss(.36,.5,Y)).astype(np.float32),(0,0),6);g=cv2.GaussianBlur(cv2.morphologyEx(g,cv2.MORPH_CLOSE,np.ones((41,25))),(0,0),5)
    if kind=="sky":m=1-ss(.05,.17,d)
    elif kind=="far":m=np.maximum(1-ss(.25,.5,d),g)
    elif kind=="all":m=np.ones_like(d)
    elif kind=="fire":m=ss(.55,.8,im[...,0])*ss(.35,.6,sat)*ss(.12,.35,im[...,0]-im[...,2]);m=cv2.dilate(m.astype(np.float32),np.ones((9,9)))
    elif kind=="fall":m=ss(.45,.72,lum)*(1-ss(.25,.5,sat))*ss(a[0]-.03,a[0]+.03,X)*(1-ss(a[1]-.03,a[1]+.03,X))*ss(a[2]-.02,a[2]+.03,Y)*(1-ss(a[3]-.03,a[3]+.03,Y));m=cv2.dilate(m.astype(np.float32),np.ones((11,7)))
    elif kind=="water":m=ss(a[0]-.02,a[0]+.06,Y)*(np.maximum(g,.0)*.6+.4)
    elif kind=="wave":m=ss(a[0]-.03,a[0]+.05,Y)
    elif kind=="portal":m=1-ss(a[2]*.85,a[2],np.hypot((X-a[0]),(Y-a[1])*H/W))
    if kind in("far","all") and a:m=m*(1-ss(a[0]-.04,a[0]+.04,X)*(1-ss(a[1]-.04,a[1]+.04,X))*ss(a[2]-.03,a[2]+.03,Y)*(1-ss(a[3]-.03,a[3]+.02,Y)))
    m=cv2.GaussianBlur(m.astype(np.float32),(0,0),4)
    o=np.dstack([m,g,d]);cv2.imwrite(A+f"depth/{i}.webp",(np.clip(o,0,1)*255).astype(np.uint8),[cv2.IMWRITE_WEBP_QUALITY,90])
    if e[2]:L=e[2]
    else:
        q=cv2.GaussianBlur(lum*(.4+.6*(1-ss(.3,.8,d)))*(1-ss(.55,.75,Y)),(0,0),14);y,x=np.unravel_index(q.argmax(),q.shape);L=(x/W,1-y/H)
    return dict(tags=e[0].split(),light=[round(float(v),3) for v in L],**({"spark":list(e[3])} if len(e)>3 else {}))
if __name__=="__main__":
    f=S+"/fx.json";R=json.load(open(f)) if os.path.exists(f) else {}
    for i in (sys.argv[1].split(",") if len(sys.argv)>1 else E):
        if os.path.exists(f"{S}/art/dgray/{i}.webp"):R[i]=run(i)
    json.dump(R,open(f,"w"));print(len(R))
