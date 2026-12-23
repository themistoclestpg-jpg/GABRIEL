# glTF/GLB -> malha compacta (.mesh): [u32 tam. json][json][vértices 24 B][índices u32][sombra 128x128]
import json,struct,sys,os,base64,numpy as np,cv2
D=os.path.dirname(os.path.abspath(__file__));OUT="/home/user/GABRIEL/app/src/main/assets/mesh/";os.makedirs(OUT,exist_ok=True)
CT={5120:np.int8,5121:np.uint8,5122:np.int16,5123:np.uint16,5125:np.uint32,5126:np.float32};NC={"SCALAR":1,"VEC2":2,"VEC3":3,"VEC4":4}
class G:
    def __init__(s,p):
        b=open(p,'rb').read();s.dir=os.path.dirname(p)
        if p.endswith('.glb'):
            n=struct.unpack('<I',b[12:16])[0];s.j=json.loads(b[20:20+n]);s.bufs=[b[28+n:]]
        else:s.j=json.loads(b);s.bufs=[open(os.path.join(s.dir,x['uri']),'rb').read() for x in s.j['buffers']]
    def acc(s,i):
        a=s.j['accessors'][i];v=s.j['bufferViews'][a['bufferView']];t=CT[a['componentType']];n=NC[a['type']];o=v.get('byteOffset',0)+a.get('byteOffset',0);st=v.get('byteStride',0);z=np.dtype(t).itemsize*n;b=s.bufs[v['buffer']]
        if st and st!=z:r=np.stack([np.frombuffer(b,t,n,o+k*st) for k in range(a['count'])]) if a['count']<2000 else np.lib.stride_tricks.as_strided(np.frombuffer(b,np.uint8,offset=o)[:],(a['count'],z),(st,1)).copy().view(t).reshape(-1,n)
        else:r=np.frombuffer(b,t,a['count']*n,o).reshape(-1,n)
        return r.astype(np.float32)/np.iinfo(t).max if a.get('normalized') else r
    def img(s,texi):
        im=s.j['images'][s.j['textures'][texi]['source']]
        if 'uri' in im:return cv2.imread(os.path.join(s.dir,im['uri']),-1)
        v=s.j['bufferViews'][im['bufferView']];return cv2.imdecode(np.frombuffer(s.bufs[0],np.uint8,v['byteLength'],v.get('byteOffset',0)),-1)
def mat(n):
    if 'matrix' in n:return np.array(n['matrix'],float).reshape(4,4).T
    m=np.eye(4)
    if 'rotation' in n:
        x,y,z,w=n['rotation'];m[:3,:3]=[[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]]
    if 'scale' in n:m[:3,:3]=m[:3,:3]*np.array(n['scale'])
    if 'translation' in n:m[:3,3]=n['translation']
    return m
def conv(name,src,skip=(),size=None,rotx=0,tex=True,only=None,overs={},ground=True,sink=0,roty=0):
    g=G(D+"/src/"+src);j=g.j;V=[];I=[];Igl=[];Tk=[];mats=[];mi={};nv=0;wheels=[];ao=None;tx={}
    def matid(m):
        if m in mi:return mi[m]
        M=j['materials'][m];p=M.get('pbrMetallicRoughness',{});e=M.get('extensions',{});nm=M.get('name') or f"m{m}"
        em=[0,0,0] if 'emissiveTexture' in M and nm!="Dashboard" else [float(x)*e.get('KHR_materials_emissive_strength',{}).get('emissiveStrength',1) for x in M.get('emissiveFactor',[0,0,0])]
        if nm=="Dashboard":em=[1,.26,0]
        d=dict(name=nm,base=[float(x) for x in p.get('baseColorFactor',[1,1,1,1])[:3]],metal=p.get('metallicFactor',1),rough=p.get('roughnessFactor',1),coat=e.get('KHR_materials_clearcoat',{}).get('clearcoatFactor',0),emis=em,kind=1 if 'KHR_materials_transmission' in e else 0,tex=0)
        if nm in("Tireside",):d.update(base=[.015]*3,rough=.55)
        if nm=="Disc":d.update(base=[.55]*3,rough=.35)
        if tex and 'baseColorTexture' in p and nm not in("Tireside","Disc","License"):
            d['tex']=len(tx)+1;tx[d['tex']]=(p['baseColorTexture']['index'],p.get('metallicRoughnessTexture',{}).get('index'),M.get('normalTexture',{}).get('index'))
        d.update(overs.get(nm,{}));mi[m]=len(mats);mats.append(d);return mi[m]
    def walk(i,P,wh):
        nonlocal nv,ao
        n=j['nodes'][i];W=P@mat(n);nm=n.get('name') or ''
        if nm.startswith('Wheel') and 'mesh' not in n:
            print(nm,np.round(W[:3,:3],2).tolist());W=W.copy();x=W[:3,0]*[1,0,0];a=np.arctan2(-W[2,0],W[0,0]);a=a-np.pi*round(a/np.pi);ca,sa=np.cos(-a),np.sin(-a);W[:3,:3]=np.array([[ca,0,sa],[0,1,0],[-sa,0,ca]])@W[:3,:3];wheels.append(W[:3,3]);wh=len(wheels)
        if 'mesh' in n and not any(k in nm for k in skip) and (only is None or any(k in nm for k in only)):
            for p in j['meshes'][n['mesh']]['primitives']:
                a=p['attributes'];pos=g.acc(a['POSITION'])@W[:3,:3].T+W[:3,3];no=g.acc(a['NORMAL'])@np.linalg.inv(W[:3,:3]);no/=np.linalg.norm(no,axis=1,keepdims=True)+1e-9
                uv=g.acc(a['TEXCOORD_0']) if 'TEXCOORD_0' in a else np.zeros((len(pos),2));o=np.ones(len(pos));M=j['materials'][p['material']]
                if 'TEXCOORD_1' in a and M.get('occlusionTexture',{}).get('texCoord')==1:
                    if ao is None:ao=cv2.GaussianBlur(g.img(M['occlusionTexture']['index'])[...,-1 if False else 2].astype(np.float32)/255,(0,0),2)
                    u=g.acc(a['TEXCOORD_1'])%1;o=ao[np.minimum((u[:,1]*ao.shape[0]).astype(int),ao.shape[0]-1),np.minimum((u[:,0]*ao.shape[1]).astype(int),ao.shape[1]-1)]
                    if 'Brake' in nm or 'Disc' in nm:pass
                k=matid(p['material']);ix=g.acc(p['indices']).reshape(-1).astype(np.uint32)+nv
                spin=wh if not('BrakePad' in nm) else 0
                V.append((pos,no,uv,o,np.full(len(pos),k),np.full(len(pos),spin)));(Igl if mats[k]['kind']==1 else I).append(ix);Tk.append(mats[k]['tex']) if mats[k]['kind']!=1 else None;nv+=len(pos)
        for c in n.get('children',[]):walk(c,W,wh)
    for r in j['scenes'][j.get('scene',0)]['nodes']:walk(r,np.eye(4),0)
    P,N,U,O,K,S=[np.concatenate([v[q] for v in V]) for q in range(6)]
    wc=np.array(wheels) if wheels else np.zeros((0,3))
    def rot(ax,a):
        c,s=np.cos(np.radians(a)),np.sin(np.radians(a));return np.array([[1,0,0],[0,c,-s],[0,s,c]]) if ax==0 else np.array([[c,0,s],[0,1,0],[-s,0,c]])
    R=rot(1,roty)@rot(0,rotx);P=P@R.T;N=N@R.T;wc=wc@R.T
    lo,hi=P.min(0),P.max(0);sc=size/(hi-lo).max() if size else 1;c=(lo+hi)/2;c[1]=lo[1] if ground else c[1];P=(P-c)*sc;wc=(wc-c)*sc
    P[:,1]-=sink
    # sombra de contato: densidade perto do chão, vista de cima
    ext=max(abs(P[:,0]).max(),abs(P[:,2]).max())*1.5;sh=np.zeros((128,128),np.float32);h=P[:,1];q=h<(.5*h.max())
    tri=np.concatenate(I).reshape(-1,3)
    for t in tri[np.all(q[tri],1)][::1 if len(tri)<60000 else 3]:cv2.fillConvexPoly(sh,np.round((P[t][:,[0,2]]/ext*.5+.5)*127).astype(np.int32),1.)
    sh=np.clip(cv2.GaussianBlur(sh,(0,0),3.2)*.75+cv2.GaussianBlur(sh,(0,0),9)*.6,0,1)
    vb=np.zeros(len(P),dtype=[('p','<f4',3),('n','i1',4),('uv','<f2',2),('m','u1',4)]);vb['p']=P;vb['n'][:,:3]=np.round(N*127);vb['n'][:,3]=np.round(O*127);vb['uv']=U;vb['m'][:,0]=K;vb['m'][:,1]=S
    op=np.concatenate(I);gl=np.concatenate(Igl) if Igl else np.zeros(0,np.uint32)
    q=sorted(range(len(I)),key=lambda i:Tk[i]);I=[I[i] for i in q];parts=[];a=0
    for i,x in zip(q,I):
        if parts and parts[-1][2]==Tk[i]:parts[-1][1]+=len(x)
        else:parts.append([a,len(x),Tk[i]])
        a+=len(x)
    op=np.concatenate(I)
    # reordena vértices na ordem de uso (cache da GPU e compressão)
    al=np.concatenate([op,gl]);_,first=np.unique(al,return_index=True);order=al[np.sort(first)];mp=np.zeros(len(P),np.uint32);mp[order]=np.arange(len(order));vb=vb[order];al=mp[al].astype('<u4')
    texs=[]
    for t,(b,r,n) in tx.items():
        fs=[]
        for w,q in((b,86),(r,82),(n,86)):
            if w is None:fs.append("");continue
            im=g.img(w);im=im[:,:,:3] if im.ndim==3 else cv2.cvtColor(im,cv2.COLOR_GRAY2BGR);im=(im/257).astype(np.uint8) if im.dtype==np.uint16 else im
            im=cv2.resize(im,(1024,1024),interpolation=cv2.INTER_AREA) if im.shape[0]>1024 else im;fn=f"{name}_{t}{'bra'[len(fs)] if len(fs)<2 else 'n'}.webp";cv2.imwrite(OUT+fn,im,[cv2.IMWRITE_WEBP_QUALITY,q]);fs.append(fn)
        texs.append(fs)
    hd=dict(verts=len(vb),opaque=len(op),glass=len(gl),parts=parts,mats=mats,wheels=[[round(float(x),4) for x in w] for w in wc],shadow=round(float(ext),4),size=[round(float(x),3) for x in (P.max(0)-P.min(0))],tex=texs)
    J=json.dumps(hd).encode();J+=b' '*((-len(J))%4)
    open(OUT+name+".mesh","wb").write(struct.pack('<I',len(J))+J+vb.tobytes()+al.tobytes()+(sh*255).astype(np.uint8).tobytes())
    print(name,len(vb),len(al)//3,os.path.getsize(OUT+name+".mesh")//1024,"KB",hd['size'],hd['wheels'][:1],[m['name'] for m in mats][:30],texs)
if __name__=="__main__":
    J=dict(carro=lambda:conv("carro","CarConcept.glb",skip=("Wiper","License","Emblem"),tex=False),
     tubarao=lambda:conv("tubarao","bronze_shark_statue/bronze_shark_statue.gltf",size=4),
     cabeca=lambda:conv("cabeca","horse_head/horse_head.gltf",size=3),
     katana=lambda:conv("katana","antique_katana_01/antique_katana_01.gltf",size=4,ground=False),
     navio=lambda:conv("navio","dutch_ship_large_01/dutch_ship_large_01.gltf",size=10),
     leao=lambda:conv("leao","lion_head/lion_head.gltf",size=3,ground=False),
     touro=lambda:conv("touro","bull_head/bull_head.gltf",size=3,ground=False),
     busto=lambda:conv("busto","marble_bust_01/marble_bust_01.gltf",size=3),
     estatua=lambda:conv("estatua","gothic_statue/gothic_statue.gltf",size=4),
     cavalo=lambda:conv("cavalo","horse_statue_01/horse_statue_01.gltf",size=3),
     console=lambda:conv("console","gaming_console/gaming_console.gltf",size=3),
     boombox=lambda:conv("boombox","boombox/boombox.gltf",size=3.4))
    for k in sys.argv[1:] or J:J[k]()
