# 11: Métodos de repositório usados só em testes

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao mexer no TaskRepository
**Origem:** code review do kanban (dez/2026), reverificado em 27/12/2026

**Status:** backlog

**O que é:** `countByBoardIdAndStatusAndDeletedAtIsNull` e `findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc` não têm uso no código de produção, só em testes.

**Impacto:** Código morto na API do repositório, que sugere uso que não existe.

**O que fazer:**
- [ ] Remover os dois e ajustar os testes, ou passar a usá-los em produção, se houver motivo.
