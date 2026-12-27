# 34: TaskService acumula quatro responsabilidades

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Ao mexer no TaskService para a próxima feature
**Origem:** code review completo (27/12/2026), lido no código e não reproduzido em execução

**Status:** backlog

**O que é:** O `TaskService` (337 linhas) mistura o kanban por quadro, o algoritmo de movimentação, o legado e o onboarding. Os pares `(boardId, userId)` viajam juntos em vários métodos.

**Impacto:** Mudar uma responsabilidade obriga a editar o mesmo arquivo grande, com risco de regressão nas outras.

**O que fazer:**
- [ ] Separar a movimentação e o legado em serviços próprios.
- [ ] Avaliar um tipo para `(boardId, userId)`.
