import sys,os,json,urllib.request as u,numpy as np,cv2
from env import enc,OUT,D,run
def g(url):return u.urlopen(u.Request(url,headers={"User-Agent":"asset-fetch/1.0"}),timeout=100).read()
for n in sys.argv[1:]:
    p=f"{D}/src/{n}_4k.hdr"
    if not os.path.exists(p):open(p,"wb").write(g(json.loads(g("https://api.polyhaven.com/files/"+n))["hdri"]["4k"]["hdr"]["url"]))
    i=cv2.imread(p,-1);cv2.imwrite(OUT+n+"_bg.webp",(enc(i)*255+.5).astype(np.uint8),[cv2.IMWRITE_WEBP_QUALITY,82]);print(n,os.path.getsize(OUT+n+"_bg.webp")//1024)
