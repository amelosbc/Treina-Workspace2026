# 33: Código morto e redundâncias

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao mexer nas classes citadas
**Origem:** code review completo (27/12/2026), lido no código e não reproduzido em execução

**Status:** backlog

**O que é:** Construtor `Task(title, description)` sem quadro, não usado e contrário à regra de que toda tarefa tem quadro. `Task.setCompleted` público permite estado incoerente com o status. `BoardKanbanViewDTO` tem checagens redundantes e `TaskDetailResponseDTO` testa `board != null`. `BoardService` chama `save` em entidade gerenciada. `Task` declara `length=30` para status e prioridade, e o schema tem `VARCHAR(20)`. `SecurityConfig` tem `ignoringRequestMatchers(...).disable()` redundante e injeta o filtro com `@Autowired(required=false)`.

**Impacto:** Código que sugere comportamento que não existe, e uma porta aberta para estado inconsistente.

**O que fazer:**
- [ ] Remover o construtor sem quadro e o `setCompleted` público.
- [ ] Simplificar os dois DTOs e as chamadas `save` redundantes.
- [ ] Alinhar `length` ao schema.
- [ ] Limpar o CSRF e trocar por `ObjectProvider<DevMockAuthFilter>`.
