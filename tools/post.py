# 768x1344 -> Real-ESRGAN x4 -> 4320x7680 WebP + mapa de profundidade + miniatura
import torch,os,sys,time,numpy as np,cv2,glob
import torch.nn as nn, torch.nn.functional as F
from PIL import Image
S=os.path.dirname(os.path.abspath(__file__)); A="/home/user/GABRIEL/app/src/main/assets/"
torch.set_num_threads(4)
class RDB(nn.Module):
    def __init__(s,n=64,g=32):
        super().__init__();s.conv1=nn.Conv2d(n,g,3,1,1);s.conv2=nn.Conv2d(n+g,g,3,1,1);s.conv3=nn.Conv2d(n+2*g,g,3,1,1);s.conv4=nn.Conv2d(n+3*g,g,3,1,1);s.conv5=nn.Conv2d(n+4*g,n,3,1,1)
    def forward(s,x):
        l=lambda t:F.leaky_relu(t,.2);a=l(s.conv1(x));b=l(s.conv2(torch.cat((x,a),1)));c=l(s.conv3(torch.cat((x,a,b),1)));d=l(s.conv4(torch.cat((x,a,b,c),1)));return s.conv5(torch.cat((x,a,b,c,d),1))*.2+x
class RRDB(nn.Module):
    def __init__(s):super().__init__();s.rdb1=RDB();s.rdb2=RDB();s.rdb3=RDB()
    def forward(s,x):return s.rdb3(s.rdb2(s.rdb1(x)))*.2+x
class Net(nn.Module):
    def __init__(s,nb=6):
        super().__init__();c=lambda a,b:nn.Conv2d(a,b,3,1,1);s.conv_first=c(3,64);s.body=nn.Sequential(*[RRDB() for _ in range(nb)]);s.conv_body=c(64,64);s.conv_up1=c(64,64);s.conv_up2=c(64,64);s.conv_hr=c(64,64);s.conv_last=c(64,3)
    def forward(s,x):
        l=lambda t:F.leaky_relu(t,.2);f=s.conv_first(x);f=f+s.conv_body(s.body(f));f=l(s.conv_up1(F.interpolate(f,scale_factor=2)));f=l(s.conv_up2(F.interpolate(f,scale_factor=2)));return s.conv_last(l(s.conv_hr(f)))
class Compact(nn.Module):   # realesr-general-x4v3
    def __init__(s,nf=64,n=32):
        super().__init__();b=[nn.Conv2d(3,nf,3,1,1),nn.PReLU(nf)]
        for _ in range(n):b+=[nn.Conv2d(nf,nf,3,1,1),nn.PReLU(nf)]
        b.append(nn.Conv2d(nf,48,3,1,1));s.body=nn.ModuleList(b)
    def forward(s,x):
        o=x
        for m in s.body:o=m(o)
        return F.pixel_shuffle(o,4)+F.interpolate(x,scale_factor=4)
def load(n,p):
    k=torch.load(p,map_location="cpu",weights_only=True);n.load_state_dict(k.get("params_ema",k.get("params")));return n.eval().to(memory_format=torch.channels_last)
ART=load(Net(),S+"/ml/anime6b.pth");GEN=load(Compact(),S+"/ml/x4v3.pth")
def up(img,net,T=256,P=16):
    x=torch.from_numpy(img.astype(np.float32)/255).permute(2,0,1)[None];H,W=x.shape[2:];o=np.zeros((H*4,W*4,3),np.uint8);xp=F.pad(x,(P,P,P,P),mode="reflect")
    with torch.inference_mode():
        for y in range(0,H,T):
            for z in range(0,W,T):
                h=min(T,H-y);w=min(T,W-z);r=net(xp[:,:,y:y+h+2*P,z:z+w+2*P].contiguous(memory_format=torch.channels_last))[0,:,P*4:(P+h)*4,P*4:(P+w)*4]
                o[y*4:(y+h)*4,z*4:(z+w)*4]=(r.clamp(0,1)*255).round().byte().permute(1,2,0).numpy()
    return o
from transformers import AutoImageProcessor,AutoModelForDepthEstimation
dp=AutoImageProcessor.from_pretrained(S+"/ml/depth");dm=AutoModelForDepthEstimation.from_pretrained(S+"/ml/depth").eval()
def depth(im):
    with torch.inference_mode():d=dm(**dp(images=im,return_tensors="pt")).predicted_depth[0].numpy()
    lo,hi=np.percentile(d,[1,99]);d=np.clip((d-lo)/(hi-lo),0,1);d=cv2.resize(d,(540,960),interpolation=cv2.INTER_CUBIC)
    d=cv2.dilate(d,np.ones((7,7)));d=cv2.GaussianBlur(d,(0,0),3.0)   # dilata um pouco: a borda do objeto anda junto com ele
    return Image.fromarray((np.clip(d,0,1)*255).astype(np.uint8))
from prompts import ITEMS
Q=int(os.environ.get("Q","72"))
def one(i):
    src=f"{S}/art/raw/{i[0]}.png";out=A+f"wall/{i[0]}.webp";t=time.time()
    im=Image.open(src).convert("RGB");im=im.crop((6,0,762,1344))      # 9:16
    depth(im).save(A+f"depth/{i[0]}.webp",quality=88,method=6)
    im.resize((432,768),Image.LANCZOS).save(A+f"thumb/{i[0]}.webp",quality=80,method=6)
    b=up(np.array(im),GEN if i[1] in("anime",) and False else (ART if i[1] in("anime","abstrato") else GEN))
    b=cv2.resize(b,(4320,7680),interpolation=cv2.INTER_LANCZOS4)
    s=cv2.GaussianBlur(b,(0,0),2.2);b=cv2.addWeighted(b,1.35,s,-.35,0)
    Image.fromarray(b).save(out,quality=Q,method=4);print(i[0],os.path.getsize(out)//1024,"KB",round(time.time()-t),"s",flush=True)
if __name__=="__main__":
    for d in("wall","depth","thumb"):os.makedirs(A+d,exist_ok=True)
    only=sys.argv[1].split(",") if len(sys.argv)>1 else None
    while True:
        todo=[i for i in ITEMS if os.path.exists(f"{S}/art/raw/{i[0]}.png") and ((i[0] in only) if only else (not os.path.exists(A+f"wall/{i[0]}.webp") or os.path.getmtime(A+f"wall/{i[0]}.webp")<os.path.getmtime(f"{S}/art/raw/{i[0]}.png")))]
        for i in todo: one(i)
        break
