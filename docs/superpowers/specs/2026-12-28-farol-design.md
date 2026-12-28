# Farol: luz de notificação e ilha na câmera

**Por quê:** ter no celular (Samsung com câmera em furo) um app próprio com as funções principais do Notify Light. Implementação original, feita a partir da página pública do app; nenhum código ou arte copiado.

**Metas**
- Tela apagada: anel na câmera e/ou bordas acendem na cor do app. 8 animações. Contínua ou piscando, até desbloquear ou até o limite de tempo. Brilho e horário silencioso ajustáveis.
- Tela ligada e desbloqueada: a ilha mostra a notificação. Toque abre, segurar amplia (com resposta), deslizar dispensa. Música com controles. Aviso de recarga.
- Ajustes: apps e cor de cada um, encaixe na câmera, testes.

**Fora:** painel de controle, chamadas, rotas, loja de temas.

**Não pode:** pedir internet; mostrar texto de mensagem com o celular bloqueado; acender no bolso; reacender depois que a pessoa apagou.

**Abordagens**
1. *Escolhida:* serviço de acessibilidade desenha a ilha acima da barra de status, abre a tela preta da luz e apaga a tela no fim; leitor de notificações fornece os avisos.
2. "Sobrepor a outros apps": permissão mais simples, mas fica abaixo da barra de status, não apaga a tela e não abre a luz de forma confiável em segundo plano.
3. Módulo dentro do Fundo Vivo 3D: misturaria permissões sensíveis com um app que não precisa delas.

**Restrições:** Android 9+ (minSdk 28), targetSdk 35, Kotlin sem bibliotecas externas, textos em português. Módulo `:farol`, pacote `com.farol.luz`.
