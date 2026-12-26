# Luma, a caçadora de barulhos

Curta animado vertical (1080x1920, 30 qps), feito todo em código.

- `roteiro.txt`: texto da narração, pausas e palavras em dourado
- `narrar.py`: voz (Kokoro `pm_alex`) e `tempos.json`
- `motor.js`, `cenarios.js`, `cenas.js`: personagens, cenários e planos
- `som.py`: música, efeitos e mixagem
- `render.js`, `montar.sh`: quadros e vídeo final

Precisa de: Python com `kokoro-onnx`; Node com Playwright; ffmpeg; `kokoro.onnx` e `voices.bin`
(Kokoro v1.0) em uma pasta `$M`; os pacotes npm `@fontsource/nunito` e `@fontsource/roboto-condensed`.

```
mkdir -p $W/vid
python narrar.py $M $W && python som.py $M $W
export FONTES=<...>/node_modules/@fontsource
node render.js folha amostra.jpg 0 20      # confere os planos de 0 a 20 s
node render.js video $W/vid 4 && bash montar.sh $W $PWD/luma.mp4
```
