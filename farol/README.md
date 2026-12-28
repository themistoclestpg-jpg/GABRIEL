# Farol

App Android que acende uma luz ao redor da câmera quando chega uma notificação com a tela apagada e, com a tela ligada, mostra uma ilha no topo com notificações, música, chamadas, timers e um painel de controle. Kotlin puro, sem bibliotecas externas e sem permissão de internet.

## Instalar

1. Abra o APK no celular e permita instalar apps dessa origem.
2. No Farol, permita **Ler notificações** e **Acessibilidade**. Se o Android bloquear, abra as informações do app, toque nos três pontos e escolha **Permitir configurações restritas**.
3. Em aparelhos Samsung, use Configurações, Notificações, Estilo de pop-up, **Breve**, para não ver dois avisos.

## Compilar

`gradle :farol:testDebugUnitTest :farol:assembleRelease`

A assinatura usa `farol.keystore` e `farol.properties` na raiz do repositório. Os dois ficam fora do Git. Sem a mesma chave, uma versão nova não instala por cima da antiga.

## Onde fica cada coisa

| Arquivo | Papel |
| --- | --- |
| `Rules.kt`, `LightState.kt`, `Geometry.kt` | Regras sem Android, cobertas por testes |
| `FarolService.kt`, `NotifService.kt` | Acessibilidade, sensores e leitura de notificações |
| `Island.kt` | A ilha: modos, gestos e desenho |
| `Unlock.kt`, `UnlockActivity.kt` | Desenhos, modelos e edição da animação de desbloqueio |
| `NoticeSize.kt` | Tamanho do cartão de notificação |
| `Reply.kt` | Modelos, tamanho e teste da resposta pela notificação |
| `Models.kt` | Modelos prontos de notificação, silhuetas do cartão e prévias |
| `Skins.kt`, `Theme.kt`, `Motion.kt` | Estilos de pílula, de cartão e animações de abertura |
| `LightActivity.kt`, `LightView.kt` | Luz na tela preta |
| `Stage.kt`, `Controls.kt` | Fundo, vidro, abas e linhas usados em todas as telas |

## Créditos

Ícones: Material Design Icons, do Google, licença Apache 2.0. Fonte: Inter, SIL Open Font License 1.1 (`licencas/Inter-OFL.txt`).
