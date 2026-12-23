# HDRI -> env/<nome>.webp: 5 níveis de rugosidade empilhados, v=sqrt(c/(1+c)); + fundo 4k opcional; imprime sol e luz ambiente
import sys,os,json,numpy as np,cv2
D=os.path.dirname(os.path.abspath(__file__));OUT="/home/user/GABRIEL/app/src/main/assets/env/";os.makedirs(OUT,exist_ok=True)
enc=lambda c:np.sqrt(np.maximum(c,0)/(1+np.maximum(c,0)))
def dirs(w,h):
    x,y=np.meshgrid((np.arange(w)+.5)/w,(np.arange(h)+.5)/h);ph=(x-.5)*2*np.pi;th=y*np.pi;return np.stack([np.sin(ph)*np.sin(th),np.cos(th),-np.cos(ph)*np.sin(th)],-1).reshape(-1,3).astype(np.float32),np.sin(th).reshape(-1).astype(np.float32)
def pre(img,w,h,n):
    s=cv2.resize(img,(128,64),interpolation=cv2.INTER_AREA).reshape(-1,3);ds,sa=dirs(128,64);dd,_=dirs(w,h);o=np.zeros((w*h,3),np.float32)
    for a in range(0,w*h,1024):
        k=np.maximum(dd[a:a+1024]@ds.T,0)**n*sa;o[a:a+1024]=(k@s)/k.sum(1,keepdims=True)
    return o.reshape(h,w,3)
def run(name,img,bg=True):
    L=np.median(img.mean(2));img=img.astype(np.float32);l0=cv2.resize(img,(1024,512),interpolation=cv2.INTER_AREA);cl=np.minimum(l0,60)
    lv=[l0,cv2.GaussianBlur(cv2.resize(cl,(512,256),interpolation=cv2.INTER_AREA),(0,0),3.5,borderType=cv2.BORDER_WRAP if False else cv2.BORDER_REFLECT),cv2.resize(pre(cl,128,64,90),(256,128),interpolation=cv2.INTER_CUBIC),cv2.resize(pre(cl,64,32,14),(128,64),interpolation=cv2.INTER_CUBIC),pre(cl,64,32,1.)]
    at=np.zeros((992,1024,3),np.float32);y=0
    for v in lv:at[y:y+v.shape[0],:v.shape[1]]=v;y+=v.shape[0]
    cv2.imwrite(OUT+name+".webp",(enc(at)*255+.5).astype(np.uint8),[cv2.IMWRITE_WEBP_QUALITY,93])
    b=cv2.GaussianBlur(cl.mean(2),(0,0),4);yy,xx=np.unravel_index(b.argmax(),b.shape);d,_=dirs(1024,512);s=d.reshape(512,1024,3)[yy,xx]
    print(json.dumps({name:dict(sun=[round(float(v),3) for v in s],mean=round(float(cl.mean()),3))}))
if __name__=="__main__":
    for n in sys.argv[1:]:run(n,cv2.imread(f"{D}/src/{n}.hdr",-1))
