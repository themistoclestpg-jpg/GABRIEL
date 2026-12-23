import torch,sys,os,time,numpy as np,openvino as ov
from PIL import Image
S=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,S)
from prompts import ITEMS
from diffusers import DPMSolverMultistepScheduler
only=sys.argv[1].split(',') if len(sys.argv)>1 and sys.argv[1] else None
seed=int(sys.argv[2]) if len(sys.argv)>2 else 7
steps=int(sys.argv[3]) if len(sys.argv)>3 else 6
W,H=768,1344
E=torch.load(S+"/art/emb.pt"); SUF=", vertical composition, masterpiece"
if any(i[4]+SUF not in E for i in ITEMS):
    from diffusers import StableDiffusionXLPipeline
    p=StableDiffusionXLPipeline.from_pretrained(S+"/ml/dsxl",unet=None,vae=None,variant="fp16",torch_dtype=torch.float32)
    with torch.no_grad():
        for i in ITEMS:
            if i[4]+SUF not in E:
                a,_,b,_=p.encode_prompt(i[4]+SUF,device="cpu",do_classifier_free_guidance=False);E[i[4]+SUF]=(a.clone(),b.clone())
    torch.save(E,S+"/art/emb.pt"); del p
core=ov.Core(); core.set_property({"CACHE_DIR":S+"/ml/ovcache"})
cfg={"PERFORMANCE_HINT":"LATENCY"}
un=core.compile_model(S+"/ml/ov/unet/openvino_model.xml","CPU",cfg); va=core.compile_model(S+"/ml/ov/vae_decoder/openvino_model.xml","CPU",cfg)
print("loaded",[i.any_name for i in un.inputs],flush=True)
sch=DPMSolverMultistepScheduler.from_pretrained(S+"/ml/dsxl/scheduler") if os.path.exists(S+"/ml/dsxl/scheduler") else None
sch=DPMSolverMultistepScheduler.from_config(sch.config,algorithm_type="dpmsolver++",use_karras_sigmas=True,timestep_spacing="trailing")
for i in ITEMS:
    out=f"{S}/art/raw/{i[0]}.png"
    if only: 
        if i[0] not in only: continue
    elif os.path.exists(out): continue
    t0=time.time();a,b=E[i[4]+SUF];sch.set_timesteps(steps)
    x=torch.randn((1,4,H//8,W//8),generator=torch.Generator().manual_seed(seed))*sch.init_noise_sigma
    tid=np.array([[H,W,0,0,H,W]],np.float32)
    for t in sch.timesteps:
        r=un({"sample":sch.scale_model_input(x,t).numpy(),"timestep":np.array(t.item(),np.int64),"encoder_hidden_states":a.numpy(),"text_embeds":b.numpy(),"time_ids":tid})[0]
        print(end=".",flush=True) or None
        x=sch.step(torch.from_numpy(r),t,x).prev_sample
    t1=time.time();im=va((x/0.13025).numpy())[0]
    im=((im[0].transpose(1,2,0)/2+.5).clip(0,1)*255).round().astype(np.uint8)
    Image.fromarray(im).save(out);print(i[0],round(t1-t0),round(time.time()-t1),flush=True)
print("GEN_DONE")
