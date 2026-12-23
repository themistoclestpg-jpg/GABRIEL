import json,os,sys
from prompts import ITEMS
A="/home/user/GABRIEL/app/src/main/assets/"
SC=[("s_showroom","Showroom 3D",.62),("s_retro","Estrada Synthwave",.8),("s_buraco","Buraco Negro",.62),("s_cidade","Voo na Cidade Neon",.85),("s_sakura","Lago das Cerejeiras",.8),("s_blocos","Mundo de Blocos",.62),("s_tunel","Túnel Hiperespaço",.9),("s_metal","Metal Líquido",.8),("s_oceano","Oceano ao Pôr do Sol",.75),("s_planeta","Planeta dos Anéis",.85),("s_aurora","Aurora Viva",.7),("s_galaxia","Galáxia Espiral",.65),("s_fractal","Labirinto Infinito",.62),("s_hex","Colmeia de Metal",.68),("s_vidro","Chuva na Janela",.85)]
sc=[dict(id=i,cat="vivo3d",title=t,scene=True,scale=s) for i,t,s in SC]
im=[dict(id=i[0],cat=i[1],title=i[2],fx=i[3]) for i in ITEMS if os.path.exists(A+f"wall/{i[0]}.webp")]
# intercala categorias na aba "Todos"
by={}
for x in sc+im: by.setdefault(x["cat"],[]).append(x)
o=[]
while any(by.values()):
    for k in ["carros","anime","vivo3d","games","filmes","baixos","paisagem","corrida","espaco","cyberpunk","fantasia","animais","oceano","abstrato"]:
        if by.get(k): o.append(by[k].pop(0))
json.dump(o,open(A+"catalog.json","w"),ensure_ascii=False,indent=0);print(len(o))
