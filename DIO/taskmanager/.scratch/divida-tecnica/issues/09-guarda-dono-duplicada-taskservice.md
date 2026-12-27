# 09: Guarda de dono e payload de erro duplicados

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao mexer no TaskService ou no GlobalExceptionHandler
**Origem:** code review do kanban (dez/2026), reverificado em 27/12/2026

**Status:** backlog

**O que é:** `TaskService` repete cinco vezes o `existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)` e usa outro mecanismo (`findOwnedTask`) no legado. O `GlobalExceptionHandler` monta o mesmo mapa de erro quatro vezes.

**Impacto:** Uma correção na regra de dono pode chegar a um ponto e não a outro, e abre brecha de isolamento.

**O que fazer:**
- [ ] Extrair uma única guarda de dono do quadro.
- [ ] Extrair a montagem do payload de erro do handler.
- [ ] Manter os testes de isolamento passando.
