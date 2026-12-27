# Luma, a caçadora de barulhos

Curta animado vertical (1080x1920, 30 qps), feito todo em código.

- `roteiro.txt`: texto da narração, pausas e palavras em dourado (versão ágil, com narrador)
- `roteiro-dormir.txt`: versão de dormir, com a mãe na cama; copie sobre `roteiro.txt` para usar
- `gravar.py`: grava a narração (Qwen3-TTS Base) com uma voz sintética de referência:
  `voz_narrador.wav` (pronúncia brasileira neutra), `voz_mae.wav` ou `voz_pai.wav`; o `.txt` ao lado diz o que é falado nela
- `narrar.py`: junta os trechos, alinha as palavras e escreve `tempos.json`
- `riso.py`: risadas do vô e da Luma (Qwen3-TTS VoiceDesign)
- `motor.js`, `cenarios.js`, `cenas.js`: personagens, cenários e planos
- `som.py`: música, efeitos e mixagem
- `render.js`, `montar.sh`: quadros e vídeo final

Precisa de: Python com `qwen-tts`, `faster-whisper` e `soundfile`; os modelos
`Qwen/Qwen3-TTS-12Hz-1.7B-Base` (`$B`) e `-VoiceDesign` (`$D`); Node com Playwright; ffmpeg;
os pacotes npm `@fontsource/nunito` e `@fontsource/roboto-condensed`.

```
mkdir -p $W/vid $W/voz
python gravar.py $B voz_narrador.wav $W/voz 0,1,2,3,4,5   # os 6 trechos do roteiro
python riso.py $D $W
python narrar.py $W/voz $W && python som.py $W
export FONTES=<...>/node_modules/@fontsource
node render.js folha amostra.jpg 0 20                # confere os planos de 0 a 20 s
node render.js video $W/vid 4 && bash montar.sh $W $PWD/luma.mp4
```

Evite "potinho" no texto: a voz pronuncia de um jeito que soa mal.
