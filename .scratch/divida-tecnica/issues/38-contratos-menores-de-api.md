# 38: Ordem de GET /api/boards e 401 sem corpo

**Categoria:** melhoria
**Custo:** pequeno
**Gatilho:** Na próxima fase de API
**Origem:** code review completo (27/12/2026), confirmado no código (leitura do código)

**Status:** backlog

**O que é:** `GET /api/boards` não define ordem. O quadro padrão usa o mais antigo, mas a listagem pode vir em qualquer ordem. O `HttpStatusEntryPoint` devolve 401 sem corpo, enquanto os demais erros têm `timestamp`, `status` e `error`.

**Impacto:** Frontend sem ordem previsível, e erro de autenticação sem o formato dos demais.

**O que fazer:**
- [ ] Definir `ORDER BY createdAt, id` na listagem de quadros.
- [ ] Devolver o 401 no mesmo formato JSON dos demais erros.
