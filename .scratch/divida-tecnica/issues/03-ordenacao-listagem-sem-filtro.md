# 03: Listagem sem filtro ordena por status em ordem alfabética

**Categoria:** melhoria
**Custo:** pequeno
**Gatilho:** Na próxima fase de API
**Origem:** code review do backlog (27/12/2026)

**Status:** backlog

**O que é:** A consulta de listagem de tarefas usa `ORDER BY t.status ASC`. Como o status é gravado como texto, a ordem sai alfabética (`BACKLOG`, `DONE`, `IN_PROGRESS`...), misturando backlog e colunas. Já era assim antes do backlog.

**Impacto:** A ordem da listagem plana não reflete o fluxo do kanban.

**O que fazer:**
- [ ] Definir a ordem desejada (por exemplo backlog, `TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`, depois posição).
- [ ] Cobrir com teste de integração.
