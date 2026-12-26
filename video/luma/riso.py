"""Risadas do vô e da Luma (Qwen3-TTS VoiceDesign). uso: riso.py <modelo VoiceDesign> <saida>"""
import sys,torch,soundfile as sf
from qwen_tts import Qwen3TTSModel
torch.set_num_threads(4); m=Qwen3TTSModel.from_pretrained(sys.argv[1],device_map="cpu",dtype=torch.bfloat16)
for k,s,X,D in [("avo",1,"Hahahaha! Hahaha! Ai, ai.","Male, elderly Brazilian grandfather, deep low-pitched husky warm voice, chuckling heartily from the belly, amused, short low laughs, relaxed and natural. Low pitch."),
 ("luma",6,"Ha ha ha ha ha! Ha ha ha!","A nine year old girl giggling and laughing out loud genuinely, joyful, breathy, uncontrollable natural child laughter, not reading.")]:
    torch.manual_seed(s); w,sr=m.generate_voice_design(text=X,language="Portuguese",instruct=D,max_new_tokens=70); sf.write(f"{sys.argv[2]}/riso_{k}.wav",w[0],sr); print(k,len(w[0])/sr,flush=True)
