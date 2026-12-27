# 03: Edição, exclusão e cascata do backlog

**What to build:**
Tarefas do backlog podem ser editadas sem serem movidas e excluídas com reordenação. A exclusão de quadro trata o backlog como tarefas ativas: sem `cascade` retorna conflito, e com `cascade` exclui também as tarefas do backlog.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] Editar título, descrição, prioridade e data de vencimento de uma tarefa do backlog sem mudar o status nem a posição.
- [ ] Excluir uma tarefa do backlog fecha a lacuna das demais tarefas do backlog.
- [ ] Excluir um quadro com tarefas apenas no backlog retorna `409` com `BOARD_HAS_ACTIVE_TASKS` e conta essas tarefas em `activeTaskCount`.
- [ ] Exclusão em cascata remove o quadro e as tarefas do backlog, e retorna `204`.
- [ ] Testes de integração cobrem os critérios acima.
