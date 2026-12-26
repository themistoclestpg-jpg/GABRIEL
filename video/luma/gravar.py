"""Grava a narração com voz de mãe (Qwen3-TTS), um arquivo por trecho do roteiro.
uso: gravar.py <pasta-modelo-Base> <ref.wav> <pasta-saida> <trechos, ex 0,2,4> [semente]"""
import sys,torch,soundfile as sf,time
from qwen_tts import Qwen3TTSModel
M,R,O,I=sys.argv[1:5]; seed=int(sys.argv[5]) if len(sys.argv)>5 else 11
REF="Vem cá, meu amor. Hoje eu vou te contar a história da Luma. Era uma vez uma menina bem quietinha. E sabe o que ela fazia? Ela caçava barulho. Abria um potinho, esperava, esperava... e fechava!"
B=[b for b in open("roteiro.txt").read().split("\n\n")]
torch.set_num_threads(2); m=Qwen3TTSModel.from_pretrained(M,device_map="cpu",dtype=torch.bfloat16)
p=m.create_voice_clone_prompt(ref_audio=R,ref_text=REF)
for i in map(int,I.split(",")):
    X=" ".join(l.split("|")[2].strip().replace("*","") for l in B[i].splitlines() if l and l[0]!="#")
    torch.manual_seed(seed+i); t=time.time(); w,sr=m.generate_voice_clone(text=X,language="Portuguese",voice_clone_prompt=p,max_new_tokens=700)
    sf.write(f"{O}/b{i}.wav",w[0],sr); print(i,round(len(w[0])/sr,1),"s em",round(time.time()-t),flush=True)
