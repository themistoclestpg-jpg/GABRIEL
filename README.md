# Fundo Vivo 3D

App Android de papéis de parede 3D animados. Funciona sem internet, sem anúncios e sem cadastro.

- **Artes 8K (4320 × 7680)** com mapa de profundidade: a cena se move em camadas quando você inclina o celular, com chuva, neve, pétalas, brasas etc. passando entre as camadas.
- **Cenas 3D em tempo real**: modelos 3D com material físico, reflexos, ambiente fotografado e halo de luz (carros, navio, leão, katana…) e cenas calculadas por fórmula (buraco negro, cidade neon, galáxia…).
- **Minhas fotos**: a pessoa escolhe qualquer imagem do celular, marca os efeitos (aura, raios, chuva…) e o app calcula a profundidade no próprio aparelho. Nada é enviado.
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

## Créditos

- Carro: *Car Concept*, Eric Chadwick, © 2024 Darmstadt Graphics Group GmbH, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/legalcode). Adaptado: sem placa e limpadores, novas cores, suspensão rebaixada.
- Demais modelos e ambientes HDR: [Poly Haven](https://polyhaven.com) (CC0).
- Profundidade no aparelho: Depth Anything V2 Small (Apache 2.0) com ONNX Runtime (MIT).

| Pasta | Conteúdo |
|---|---|
| `app/src/main/assets/wall` | artes 8K |
| `app/src/main/assets/depth` | mapas de profundidade |
| `app/src/main/assets/shaders` | `image.frag` (artes) e `s_*.frag` (cenas) |
| `app/src/main/assets/mesh`, `env`, `scenes3d.json` | modelos 3D, ambientes e descrição das cenas `m_*` |
| `app/src/main/assets/ml` | modelo de profundidade para as fotos da pessoa |
| `app/src/main/assets/catalog.json` | lista exibida no app |
