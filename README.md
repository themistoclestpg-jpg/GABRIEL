# Fundo Vivo 3D

App Android de papéis de parede 3D animados. Funciona sem internet, sem anúncios e sem cadastro.

- **Artes 8K (4320 × 7680)** com mapa de profundidade: a cena se move em camadas quando você inclina o celular, com chuva, neve, pétalas, brasas etc. passando entre as camadas.
- **Cenas 3D em tempo real**, calculadas na placa de vídeo do celular (carro, buraco negro, cidade neon, mundo de blocos…).
- Favoritos, troca automática, ajuste de profundidade, efeitos, velocidade e qualidade.
- "Salvar em 8K" grava a imagem em `Imagens/Fundo Vivo 3D`.

Requer Android 8.0 ou mais novo e OpenGL ES 3.0.

## Compilar

```
gradle assembleRelease   # precisa de local.properties com sdk.dir
gradle testDebugUnitTest
```

Para assinar com a sua chave, crie `keystore.properties` na raiz com `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Sem ele, o APK sai com a chave de depuração. **Guarde a chave**: o Android só aceita atualizações assinadas com a mesma.

## Como as artes foram feitas

As artes são originais, geradas por IA (DreamShaper XL v2 Turbo) em 768 × 1344 e ampliadas por IA (Real-ESRGAN) até 8K. A profundidade vem do Depth Anything V2 Small. Os scripts estão em `tools/`. Nenhuma arte usa personagem ou logotipo registrado de propósito.

| Pasta | Conteúdo |
|---|---|
| `app/src/main/assets/wall` | artes 8K |
| `app/src/main/assets/depth` | mapas de profundidade |
| `app/src/main/assets/shaders` | `image.frag` (artes) e `s_*.frag` (cenas) |
| `app/src/main/assets/catalog.json` | lista exibida no app |
