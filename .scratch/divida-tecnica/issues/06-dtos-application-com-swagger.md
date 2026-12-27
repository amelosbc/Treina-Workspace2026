# 06: DTOs da camada de aplicação com anotações do Swagger

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Antes de uma nova fase de API
**Origem:** code review do kanban (dez/2026), reverificado em 27/12/2026

**Status:** backlog

**O que é:** Sete DTOs em `application/dto` importam `io.swagger` (`MoveTaskDTO`, `TaskUpdateRequestDTO`, `BoardResponseDTO`, `BoardKanbanViewDTO`, `BoardRequestDTO`, `TaskDetailResponseDTO`, `TaskCreateRequestDTO`). A aplicação passa a conhecer um detalhe de documentação da camada web.

**Impacto:** Quebra o sentido de dependência do DESIGN §1 (aplicação não conhece infraestrutura).

**O que fazer:**
- [ ] Decidir: mover a documentação para a infraestrutura ou aceitar a exceção e registrá-la no DESIGN.
- [ ] Aplicar a decisão aos sete DTOs.
