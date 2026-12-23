# ambiente synthwave próprio (sol, céu magenta, tubos de neon) para os reflexos
import numpy as np,cv2;from env import run
w,h=1024,512;u,v=np.meshgrid((np.arange(w)+.5)/w,(np.arange(h)+.5)/h);el=(.5-v)*np.pi;az=(u-.5)*2*np.pi
sky=np.exp(-np.maximum(el,0)*3.2)[...,None]*np.array([1.5,.12,.85])+np.array([.05,.015,.14]);gr=np.array([.03,.01,.06])*np.ones((h,w,3));c=np.where((el>0)[...,None],sky,gr)
r=np.hypot(az,(el-.17)*1.05);c+=np.clip((.24-r)/.01,0,1)[...,None]*np.stack([np.full_like(r,14.),2+16*np.clip((el-.0)/.4,0,1),np.full_like(r,2.5)],-1)
for a,col in((1.1,(.1,3,8)),(1.7,(8,.4,4)),(-1.1,(8,.4,4)),(-1.7,(.1,3,8)),(2.6,(3,.5,9)),(-2.6,(3,.5,9))):c+=((abs(az-a)<.05)&(el>.05)&(el<1.0))[...,None]*np.array(col)*1.2
for e in(1.1,1.35):c+=((abs(el-e)<.02))[...,None]*np.array([5,1.2,8])
run("synth",np.ascontiguousarray(cv2.GaussianBlur(c.astype(np.float32),(0,0),1.2)[...,::-1]))
