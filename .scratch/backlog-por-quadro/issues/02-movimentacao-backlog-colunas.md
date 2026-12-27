# 02: Movimentação entre backlog e colunas

**What to build:**
O endpoint de movimentação passa a mover tarefas do backlog para uma coluna e de uma coluna de volta para o backlog, com posição densa nas duas áreas.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] Mover do backlog para uma coluna na posição do meio desloca as tarefas da coluna de destino e fecha a lacuna no backlog.
- [ ] Mover de uma coluna para o backlog fecha a lacuna da coluna de origem e insere a tarefa na posição informada do backlog.
- [ ] Mover dentro do próprio backlog reordena corretamente.
- [ ] Posição inválida na área de destino retorna erro claro no padrão já existente.
- [ ] Mover para `BACKLOG` exige posição no backlog, e mover de `BACKLOG` exige posição na coluna de destino.
- [ ] Testes de integração e de serviço de movimentação cobrem os casos acima.
