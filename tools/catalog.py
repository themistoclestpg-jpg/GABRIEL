import json,os,sys
FJ=json.load(open(os.path.dirname(os.path.abspath(__file__))+"/fx.json"))
from prompts import ITEMS
A="/home/user/GABRIEL/app/src/main/assets/"
SC=[("m_neon","Supercarro em Xangai"),("s_buraco","Buraco Negro",.75),("m_rubi","Leão de Rubi"),("m_showroom","Showroom Neon"),("s_cidade","Voo na Cidade Neon",.85),("m_katana","Katana da Lua Vermelha"),("m_synth","Estrada Synthwave"),("m_leao","Leão de Ouro"),("s_galaxia","Galáxia Espiral",.7),("m_pista","Pista ao Amanhecer"),("m_navio","Navio Pirata no Mar"),("s_sakura","Lago das Cerejeiras",.85),("m_touro","Touro de Aço"),("m_predio","Noite de Gala"),("s_planeta","Planeta dos Anéis",.85),("m_jade","Corcel de Jade"),("m_gotica","Rainha Acorrentada"),("s_vidro","Chuva na Janela",.85),("m_boombox","Boombox Retrô"),("s_metal","Metal Líquido",.85),("m_cavalo","Cavalo ao Pôr do Sol"),("s_hex","Colmeia de Metal",.75),("m_busto","Mármore e Neon"),("s_aurora","Aurora Viva",.75),("s_fractal","Labirinto Infinito",.7),("m_tubarao","Tubarão de Bronze"),("m_cabeca","Cavalo de Bronze"),("m_console","Console Flutuante"),("s_oceano","Oceano ao Pôr do Sol",.8),("s_blocos","Mundo de Blocos",.7),("s_tunel","Túnel Hiperespaço",.9)]
sc=[dict(id=x[0],cat="vivo3d",title=x[1],scene=True,**({"mesh":True} if x[0][0]=="m" else {"scale":x[2]}),**({"photo":"env/shanghai_bund_bg.webp"} if x[0]=="s_vidro" else {})) for x in SC]+[dict(id="m_baixo",cat="baixos",title="Rebaixado Neon Roxo",scene=True,mesh=True)]
im=[dict(id=i[0],cat=i[1],title=i[2],fx=" ".join(FJ[i[0]]["tags"]),light=FJ[i[0]]["light"],**({"spark":FJ[i[0]]["spark"]} if "spark" in FJ[i[0]] else {})) for i in ITEMS if os.path.exists(A+f"wall/{i[0]}.webp")]
# intercala categorias na aba "Todos"
by={}
for x in sc+im: by.setdefault(x["cat"],[]).append(x)
o=[]
while any(by.values()):
    for k in ["carros","anime","vivo3d","games","filmes","baixos","paisagem","corrida","espaco","cyberpunk","fantasia","animais","oceano","abstrato"]:
        if by.get(k): o.append(by[k].pop(0))
json.dump(o,open(A+"catalog.json","w"),ensure_ascii=False,indent=0);print(len(o))
