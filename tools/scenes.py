# descrição das cenas com malha 3D -> assets/scenes3d.json (o app e a bancada leem o mesmo arquivo)
import json
R=[[.62,0,.01],[.02,.02,.022]]
def car(paint,rough=.25,p2=None,rim=None,caliper=None,inner=None,flake=1):
    m={"Paint 1 Carmine":dict(base=paint,rough=rough,coat=1),"Paint 2 Carmine":dict(base=p2 or [.03,.03,.032],rough=.3,coat=.6),"Rim1":dict(base=rim or [.02,.02,.02],metal=1,rough=.28)}
    if rim:m["Rim2"]=dict(base=rim,rough=.12)
    if caliper:m["Brake"]=dict(base=caliper)
    if inner:m["Interior 3 Carmine"]=dict(base=inner)
    return m
D=dict(yaw=28,yawAmp=14,yawSpd=.16,h=1.35,dist=9.3,fov=44,ty=.85,spin=0,move=0,expo=1.,sun=[.4,.7,.5],sunCol=[0,0,0],wet=.5,floor=[.05,.05,.06],bloom=.6,sat=1.08,lo=[1,1,1],hi=[1,1,1],rot=0,groundH=1.6,bgLod=0.,bgGain=1.,rim=[0,0,0],rimAmt=0,glass=[.01,.011,.013],drop=0,modelYaw=0,bob=0,ring=[0,0,0],under=[0,0,0],defs="",fx="",mats={})
SH=dict(env="shanghai_bund",bg="shanghai_bund_bg",expo=2.2,bgGain=.42,defs="FLAKES")
FIRE=dict(env="the_sky_is_on_fire",bg="the_sky_is_on_fire_bg",defs="FL_WATER",expo=1.,bgGain=.3,bgLod=1.2,floor=[.01,.012,.02],sat=1.3,hi=[1.1,1,.88],rim=[1.7,.7,.25],rimAmt=.6)
RG=dict(defs="FL_MIRROR,RING",bgLod=3.,bgGain=.03,h=1.7,dist=7.6,ty=1.7,yaw=0,yawAmp=28,expo=1.1)
SY=dict(env="synth",defs="BG_SYNTH,FL_SYNTH",expo=1.5)
S=dict(
 m_neon={**SH,**dict(mesh="carro",fx="RAIN",wet=.8,yaw=205,modelYaw=180,bgLod=1.,mats=car([.42,.0,.012],rim=[.5,.33,.12],caliper=[.8,.35,0]),lo=[.88,.96,1.14],hi=[1.05,1,.96])},
 m_baixo={**SH,**dict(mesh="carro",wet=.75,yaw=-28,mats=car([.30,.0,.60],p2=[.06,.01,.12],rim=[.55,.55,.6],caliper=[.0,.5,.6]),drop=.13,under=[.3,.02,1.8],bgLod=1.3,lo=[.95,.92,1.14],rim=[.5,.1,1.],rimAmt=.5)},
 m_showroom={**RG,**dict(mesh="carro",env="studio_small_08",defs="FLAKES,FL_MIRROR,RING",fx="DUST",dist=9.3,h=1.35,ty=.85,yaw=28,yawAmp=14,expo=1.7,floor=[.018,.022,.032],ring=[.2,.6,1.05],mats=car([.0,.13,.55],rim=[.6,.6,.62]),drop=.06,rim=[.2,.6,1.],rimAmt=.5)},
 m_synth={**SY,**dict(mesh="carro",defs="FLAKES,BG_SYNTH,FL_SYNTH",spin=9,move=9,h=1.5,yaw=10,yawAmp=16,modelYaw=180,mats=car([.30,.31,.34],rough=.18,rim=[.1,.5,.6]),drop=.07,under=[.0,.5,.8])},
 m_pista=dict(mesh="carro",env="zwartkops_straight_sunset",bg="zwartkops_straight_sunset_bg",defs="FLAKES,DRIVE",wet=.05,spin=22,move=-22,expo=1.5,bgGain=.2,sun=[.588,.10,-.808],sunCol=[5,2.8,1.3],yaw=-32,mats=car([.85,.22,.0],rim=[.05,.05,.05],caliper=[.7,.6,0]),drop=.05,lo=[.9,.97,1.12],hi=[1.1,1,.86],sat=1.25),
 m_predio=dict(mesh="carro",env="modern_buildings_night",bg="modern_buildings_night_bg",defs="FLAKES",wet=.5,expo=1.0,bgGain=.33,yaw=108,modelYaw=80,mats=car([.012,.012,.014],rough=.2,p2=[.02,.02,.02],rim=[.7,.45,.12],caliper=[.7,.45,.05]),drop=.08,bgLod=.8,under=[1.4,.65,.1]),
 m_rubi={**RG,**dict(mesh="leao",env="the_sky_is_on_fire",fx="EMBERS",lift=1.5,ty=1.75,yaw=0,expo=1.3,ring=[1.5,.32,.04],floor=[.03,.008,.004],mats={"lion_head":dict(base=[.75,.05,.01],rough=.04,kind=2,tex=0)})},
 m_jade={**RG,**dict(mesh="cavalo",env="studio_small_08",fx="DUST",yaw=30,ty=1.6,expo=1.4,ring=[.05,1.2,.5],floor=[.004,.03,.014],mats={"horse_statue_01":dict(base=[.03,.62,.28],rough=.04,kind=2,tex=0),"horse_statue_01_base":dict(base=[.02,.02,.02],rough=.2,tex=0)})},
 m_gotica={**RG,**dict(mesh="estatua",env="neon_photostudio",fx="RAIN",dist=8.4,ty=2.,ring=[.5,.15,1.5],floor=[.012,.006,.03],rim=[.5,.2,1.6],rimAmt=1.2,wet=.75)},
 m_tubarao={**RG,**dict(mesh="tubarao",env="studio_small_08",fx="DUST",dist=9.6,ty=1.6,yaw=60,ring=[.05,.7,1.5],floor=[.004,.02,.04],rim=[.1,.6,1.4],rimAmt=.8,expo=1.6)},
 m_cabeca={**RG,**dict(mesh="cabeca",env="neon_photostudio",fx="PETALS",ty=1.7,yaw=60,ring=[1.4,.5,.8],floor=[.03,.01,.02],rim=[1.4,.5,.9],rimAmt=1.)},
 m_katana={**RG,**dict(mesh="katana",modelYaw=95,env="the_sky_is_on_fire",fx="PETALS",dist=7.4,ty=2.0,lift=2.1,spinY=.35,expo=1.6,ring=[1.5,.10,.16],floor=[.03,.005,.01],rim=[1.6,.5,.5],rimAmt=.5)},
 m_navio=dict(mesh="navio",env="belfast_sunset_puresky",bg="belfast_sunset_puresky_bg",defs="FL_SEA",h=1.6,dist=21,fov=42,ty=4.2,yaw=-22,modelYaw=80,yawAmp=16,lift=-.55,bob=1,floor=[.012,.035,.045],expo=1.,bgGain=.33,sun=[.777,.12,-.626],sunCol=[4,2.2,1.],lo=[.9,.96,1.12],hi=[1.1,1,.84],sat=1.3),
 m_leao={**RG,**dict(mesh="leao",env="studio_small_08",fx="EMBERS",lift=1.5,ty=1.75,ring=[1.5,.75,.12],floor=[.03,.02,.006],mats={"lion_head":dict(base=[1.6,1.05,.36],metal=1,rough=.42)})},
 m_busto={**RG,**dict(mesh="busto",env="neon_photostudio",fx="DUST",ring=[1.3,.05,1.],floor=[.03,.006,.05],rim=[1.6,.05,1.3],rimAmt=1.2)},
 m_touro={**RG,**dict(mesh="touro",env="neon_photostudio",fx="EMBERS",lift=1.5,ring=[1.6,.04,.03],floor=[.03,.004,.004],rim=[1.5,.05,.03],rimAmt=.9,mats={"bull_head":dict(base=[1.4,1.4,1.5],metal=1,rough=.3)})},
 m_cavalo={**FIRE,**dict(mesh="cavalo",h=1.5,dist=8.2,ty=1.6,yaw=-62,yawAmp=18,modelYaw=-60)},
 m_boombox={**SY,**dict(mesh="boombox",h=1.6,dist=9,ty=1.7,yaw=0,yawAmp=22,lift=.35,bob=.4,sun=[.4,.5,.8],sunCol=[3,2.2,2.6])},
 m_console={**RG,**dict(mesh="console",env="neon_photostudio",fx="DUST",ring=[.2,1.3,.35],floor=[.005,.03,.01],h=2.6,dist=8.6,ty=1.5,lift=.9,bob=.5,rim=[.1,1.2,.4],rimAmt=.8,expo=2.)},
)
for k,v in S.items():S[k]={**D,**v}
json.dump(S,open("/home/user/GABRIEL/app/src/main/assets/scenes3d.json","w"),indent=1);print(len(S))
