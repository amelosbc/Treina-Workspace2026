# 04: Filtros e OpenAPI do backlog

**What to build:**
A listagem de tarefas de um quadro aceita filtro por status `BACKLOG` e por prioridade, incluindo tarefas do backlog. A documentação OpenAPI lista `BACKLOG` entre os status aceitos.

**Blocked by:** 01

**Status:** done

- [x] Listar tarefas de um quadro com `status=BACKLOG` retorna somente tarefas do backlog, ordenadas pela posição.
- [x] Filtro por prioridade retorna tarefas de qualquer área do quadro, inclusive o backlog.
- [x] Valor inválido de filtro retorna erro no padrão existente.
- [x] A documentação OpenAPI em `/api-docs` lista `BACKLOG` nos valores de status.
- [x] Testes de integração cobrem os filtros e a presença do valor na documentação.
