# 01: Backlog básico e migração V2

**What to build:**
Cada quadro passa a ter uma área de backlog. Uma tarefa criada sem status entra no backlog do quadro, na última posição. A visão do quadro mostra o backlog em campo separado, sem alterar as quatro colunas. A migração V2 torna o vínculo com o quadro obrigatório e aceita o novo status.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] Criar tarefa sem status em um quadro e obter status `BACKLOG` na resposta, na última posição do backlog.
- [ ] Criar tarefa com status explícito `TO_DO`, `IN_PROGRESS`, `IN_REVIEW` ou `DONE` e vê-la na coluna correspondente.
- [ ] A visão do quadro retorna o mapa das quatro colunas inalterado e um campo `backlog` com as tarefas ordenadas pela posição.
- [ ] A migração V2 aplica em banco limpo e falha com mensagem clara quando há tarefa sem quadro.
- [ ] Tarefas em `BACKLOG` têm `completed` falso.
- [ ] Testes de integração pela API cobrem os critérios acima e a suíte existente continua passando.
