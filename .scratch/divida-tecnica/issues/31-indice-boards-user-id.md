# 31: Índice ausente em boards(user_id)

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao escolher o banco de produção (kanban/08)
**Origem:** code review completo (27/12/2026), confirmado no código

**Status:** backlog

**O que é:** A V1 cria índices só para `tasks`. Toda listagem e consulta de quadro filtra por `user_id` e `deleted_at`, sem índice próprio além da FK, que o H2 pode criar implicitamente.

**Impacto:** Em outro banco, a consulta de quadros do usuário pode virar varredura completa.

**O que fazer:**
- [ ] Nova migração `V3` com `CREATE INDEX idx_board_user ON boards (user_id, deleted_at)`.
