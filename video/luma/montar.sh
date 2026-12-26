#!/bin/bash
# junta os trechos e o áudio: montar.sh <pasta-de-trabalho> <saida.mp4>
set -e; cd "$1"; for i in 0 1 2 3; do echo "file 'vid/p$i.mp4'"; done > lista.txt
G=$(ffmpeg -hide_banner -i mix.wav -af loudnorm=I=-14:TP=-1.5:LRA=11:print_format=json -f null - 2>&1 | sed -n '/{/,/}/p' | python3 -c "import json,sys;j=json.load(sys.stdin);print('measured_I=%s:measured_TP=%s:measured_LRA=%s:measured_thresh=%s:offset=%s'%tuple(j[k] for k in('input_i','input_tp','input_lra','input_thresh','target_offset')))")
ffmpeg -v error -y -f concat -safe 0 -i lista.txt -i mix.wav -map 0:v -map 1:a -c:v copy -af "loudnorm=I=-14:TP=-1.5:LRA=11:$G,aresample=48000" -c:a aac -b:a 192k -movflags +faststart -shortest "$2"
