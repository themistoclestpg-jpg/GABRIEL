import json,sys,os,urllib.request as u
# baixa modelos glTF (texturas 1k) e HDRIs 1k do Poly Haven (CC0)
def g(url):return u.urlopen(u.Request(url,headers={"User-Agent":"asset-fetch/1.0"}),timeout=60).read()
for a in sys.argv[1:]:
    f=json.loads(g("https://api.polyhaven.com/files/"+a))
    if "hdri" in f:
        open(a+".hdr","wb").write(g(f["hdri"]["1k"]["hdr"]["url"]));print(a,"hdr");continue
    m=f["gltf"]["1k"]["gltf"];os.makedirs(a,exist_ok=True);open(f"{a}/{a}.gltf","wb").write(g(m["url"]));t=0
    for p,v in m["include"].items():
        q=f"{a}/{p}";os.makedirs(os.path.dirname(q),exist_ok=True);d=g(v["url"]);t+=len(d);open(q,"wb").write(d)
    j=json.load(open(f"{a}/{a}.gltf"));print(a,"tri",sum(j["accessors"][p["indices"]]["count"]//3 for m in j["meshes"] for p in m["primitives"]),"mats",len(j["materials"]),t//1024,"KB")
