# Notas de Design e Especificação Técnica - Ticket 06
## Edição e Soft Delete de Tarefas com Ajuste de Coluna

**Referência do Ticket:** `.scratch/kanban/issues/06-task-update-and-soft-delete.md`  
**Documentos Base:** `SPEC.md` (Seções 3 e 4.2), `DESIGN.md` (Seções 4.2 e 5), `GLOSSARY.md` (`Task`, `Column Position`, `Soft Delete`)  
**Alinhamento:** `.scratch/kanban/notes/04-kanban-cards-design-notes.md` e `.scratch/kanban/notes/05-kanban-reordering-design-notes.md`  
**Dependência:** Ticket 04 (`BoardTaskController`, `TaskService`, `TaskRepository`, `TaskDetailResponseDTO`)

---

## 1. Visão Geral e Responsabilidades

O Ticket 06 completa o ciclo CRUD das tarefas dentro de um quadro Kanban, garantindo:
1. **Edição de Metadados (`PUT /api/boards/{boardId}/tasks/{taskId}`):** Atualização de `title`, `description`, `priority` e `dueDate`, mantendo `status` e `position` sob responsabilidade exclusiva do endpoint `/move` (Ticket 05).
2. **Exclusão Lógica (`DELETE /api/boards/{boardId}/tasks/{taskId}`):** Preenchimento de `deleted_at = now()` sem remover fisicamente o registro, acompanhada do **fechamento da lacuna de posição** na coluna afetada (`position = position - 1` para `position > deletedPos`).
3. **Integridade de Consultas e Contagens:** Verificação rigorosa de que toda consulta, filtro, contagem e operação de shift ignora tarefas com `deleted_at != null`.
4. **Isolamento Multitenant:** Validação de pertencimento do `Board` ao usuário autenticado e da `Task` ao `Board`, retornando `404 Not Found` em violações.

---

## 2. Contrato de DTO: `TaskUpdateRequestDTO`

Pacote: `com.amelosbc.taskmanager.application.dto`

```java
package com.amelosbc.taskmanager.application.dto;

import com.amelosbc.taskmanager.domain.TaskPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Payload para atualização completa dos dados editáveis de uma tarefa")
public record TaskUpdateRequestDTO(

    @Schema(description = "Título atualizado da tarefa", example = "Configurar JWT Filter com Clerk", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "O título da tarefa é obrigatório")
    @Size(max = 200, message = "O título deve ter no máximo 200 caracteres")
    String title,

    @Schema(description = "Descrição detalhada em Markdown (enviar null para limpar)", example = "Atualizado com suporte a dev mock.")
    @Size(max = 4000, message = "A descrição deve ter no máximo 4000 caracteres")
    String description,

    @Schema(description = "Nível de prioridade da tarefa (opcional; se nulo, mantém a prioridade atual)", example = "URGENT")
    TaskPriority priority,

    @Schema(description = "Data limite de conclusão (enviar null para remover o prazo)", example = "2026-12-31")
    LocalDate dueDate
) {
}
```

### Decisões de Design do `TaskUpdateRequestDTO`
- **Exclusão intencional de `status` e `position`:** Alterações de coluna e ordem violariam a invariante densa caso fossem feitas por `PUT` sem shift em lote. Movimentações devem ocorrer exclusivamente via `PATCH /api/boards/{boardId}/tasks/{taskId}/move`.
- **Semântica de campos anuláveis (`PUT`):**
  - `title`: obrigatório (`@NotBlank`, máx. 200 caracteres, alinhado a `Task.java` e `TaskCreateRequestDTO`).
  - `description` e `dueDate`: aceitam `null`, permitindo ao cliente limpar uma descrição ou remover a data limite existente.
  - `priority`: se informada, substitui a prioridade atual; se `null`, preserva `task.getPriority()` (evitando regressão acidental caso o cliente omita o campo, consistente com a flexibilidade de `TaskCreateRequestDTO`). *Nota:* Se o campo `dueDate` ainda não existir em `Task.java` quando o Ticket 06 iniciar, garantir que a evolução do Ticket 04 (`LocalDate dueDate`) já tenha sido aplicada na entidade `Task` e em `TaskDetailResponseDTO`.

---

## 3. Fluxo de Edição (`PUT`) e Soft Delete (`DELETE`) no `TaskService`

### 3.1. Atualização de Tarefa (`updateTaskInBoard`)

```java
@Transactional
public TaskDetailResponseDTO updateTaskInBoard(Long boardId, Long taskId, TaskUpdateRequestDTO dto, Long userId) {
    if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
        throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
    }

    Task task = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
        .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

    task.setTitle(dto.title());
    task.setDescription(dto.description());
    if (dto.priority() != null) {
        task.setPriority(dto.priority());
    }
    task.setDueDate(dto.dueDate());

    Task updated = taskRepository.saveAndFlush(task);
    return TaskDetailResponseDTO.fromDomain(updated);
}
```

- O callback `@PreUpdate` da entidade `Task` atualiza `updatedAt` automaticamente quando há modificação persistida.
- Tarefas com `deletedAt != null` retornam `404 Not Found` (não é possível editar tarefa excluída).

### 3.2. Exclusão Lógica com Fechamento de Lacuna (`deleteTaskInBoard`)

```mermaid
flowchart TD
    Start["deleteTaskInBoard(boardId, taskId, userId)"] --> CheckBoard{"Board ativo e do userId?"}
    CheckBoard -->|Não| Err404A["ResourceNotFoundException (404)"]
    CheckBoard -->|Sim| FindTask{"Task ativa no boardId?"}
    FindTask -->|Não (inexistente, outro board ou já deletada)| Err404B["ResourceNotFoundException (404)"]
    FindTask -->|Sim| Capture["Captura columnStatus = task.getStatus()<br/>deletedPosition = task.getPosition()"]
    Capture --> Mark["task.markDeleted() (deletedAt = now, updatedAt = now)<br/>taskRepository.saveAndFlush(task)"]
    Mark --> Shift["decrementPositionsAfter(boardId, columnStatus, deletedPosition, now)<br/>UPDATE pos = pos - 1 WHERE pos > deletedPosition AND deletedAt IS NULL"]
    Shift --> Done["Commit da transação -> 204 No Content"]
```

```java
@Transactional
public void deleteTaskInBoard(Long boardId, Long taskId, Long userId) {
    if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
        throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
    }

    Task task = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
        .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

    TaskStatus columnStatus = task.getStatus();
    int deletedPosition = task.getPosition();

    task.markDeleted();
    taskRepository.saveAndFlush(task);

    taskRepository.decrementPositionsAfter(boardId, columnStatus, deletedPosition, LocalDateTime.now());
}
```

### 3.3. Reuso e Segurança do Shift de Remoção

- `taskRepository.decrementPositionsAfter(boardId, status, position, now)` é o **mesmo método `@Modifying(clearAutomatically = true, flushAutomatically = true)`** especificado no Ticket 05:
  ```java
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("UPDATE Task t SET t.position = t.position - 1, t.updatedAt = :now " +
         "WHERE t.board.id = :boardId AND t.status = :status " +
         "AND t.position > :position AND t.deletedAt IS NULL")
  int decrementPositionsAfter(@Param("boardId") Long boardId,
                              @Param("status") TaskStatus status,
                              @Param("position") int position,
                              @Param("now") LocalDateTime now);
  ```
- **Ordem crítica:** `task.markDeleted()` + `saveAndFlush(task)` ocorrem **antes** do bulk update para que a própria tarefa excluída já esteja com `deleted_at != null` no banco e não sofra alterações nem gere inconsistência no cache L1.
- **Proteção contra duplo DELETE (Idempotência/Segurança):** Uma segunda chamada `DELETE` para o mesmo `taskId` não encontra a tarefa via `findByIdAndBoardIdAndDeletedAtIsNull` e retorna `404 Not Found`. Isso é essencial para impedir que um segundo `DELETE` execute `decrementPositionsAfter` novamente e corrompa as posições das tarefas restantes!
- **Exclusão da última ou única tarefa:** Se `deletedPosition` for a última posição da coluna, `decrementPositionsAfter` atualiza `0` linhas de forma segura; a próxima criação via `POST` verá `maxPosition` ajustado (ou `null` -> `0` se a coluna ficou vazia).

---

## 4. Auditoria de Filtragem Soft Delete (`deleted_at IS NULL`)

Conforme requisito do Ticket 06, todas as buscas e contagens normais devem ignorar tarefas com `deleted_at != null`:

| Camada / Método | Filtro `deletedAt IS NULL` | Observação |
|---|---|---|
| `TaskRepository.findAllByBoardIdAndDeletedAtIsNullOrderByPositionAsc(boardId)` | Sim | Usado por `getBoardKanbanView` (`GET /api/boards/{boardId}`) |
| `TaskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(boardId, status)` | Sim | Útil para consultas de coluna e verificação em testes |
| `TaskRepository.findByIdAndBoardIdAndDeletedAtIsNull(id, boardId)` | Sim | Usado em `GET`, `PUT`, `PATCH /move`, `DELETE` |
| `TaskRepository.findMaxPositionByBoardIdAndStatus(boardId, status)` | Sim (`AND t.deletedAt IS NULL`) | Garante que tarefas deletadas não inflam a próxima posição em `POST` ou o limite em `PATCH /move` |
| `TaskRepository.findTasksWithFilters(boardId, status, priority)` | Sim (`AND t.deletedAt IS NULL`) | Usado por `GET /api/boards/{boardId}/tasks` |
| `TaskRepository.countByBoardIdAndStatusAndDeletedAtIsNull(boardId, status)` | Sim *(adicionar)* | Contagem ativa por coluna (útil para métricas/testes) |
| `TaskRepository.countByBoardIdAndDeletedAtIsNull(boardId)` | Sim *(adicionar)* | Contagem total de tarefas ativas no quadro |
| Queries `@Modifying` de shift (`increment*` / `decrement*`) | Sim (`AND t.deletedAt IS NULL`) | Impede alteração de registros históricos deletados |
| **Atenção — Legado `/api/tasks`:** `TaskService` legado (`findAll()`, `findById()`, `deleteById()`) | **Não** | Rotas legadas de `TaskController` não fazem soft delete nem filtram `deletedAt`; não devem ser usadas no fluxo Kanban (ou devem ser descontinuadas). |
| **Atenção — `BoardService.deleteBoard` (Ticket 03):** | Parcial no código atual | `SPEC.md` Seção 4.1 prevê *"Soft delete do quadro e de suas tarefas associadas"*. Atualmente `BoardService.deleteBoard` marca apenas `board.markDeleted()`. Embora `existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)` já bloqueie o acesso via endpoints de tarefas, é recomendável em evolução futura propagar `deleted_at` para as tarefas do quadro ao deletar o quadro. |

---

## 5. Contratos REST e OpenAPI (`BoardTaskController`)

Endpoints em `BoardTaskController` (`@RequestMapping("/api/boards/{boardId}")`):

```java
@PutMapping("/tasks/{taskId}")
@Operation(
    summary = "Atualizar dados de uma tarefa",
    description = "Atualiza título, descrição, prioridade e data limite de uma tarefa ativa pertencente ao quadro. " +
                  "Status e posição são alterados exclusivamente via PATCH /move."
)
@ApiResponses({
    @ApiResponse(responseCode = "200", description = "Tarefa atualizada com sucesso"),
    @ApiResponse(responseCode = "400", description = "Dados inválidos (ex.: título em branco ou prioridade inválida)"),
    @ApiResponse(responseCode = "401", description = "Não autenticado"),
    @ApiResponse(responseCode = "404", description = "Quadro ou tarefa não encontrada, deletada ou pertence a outro usuário")
})
public ResponseEntity<TaskDetailResponseDTO> updateTask(
        @PathVariable Long boardId,
        @PathVariable Long taskId,
        @Valid @RequestBody TaskUpdateRequestDTO requestDTO,
        @AuthenticationPrincipal CurrentUserContext currentUser) {

    TaskDetailResponseDTO updated = taskService.updateTaskInBoard(boardId, taskId, requestDTO, currentUser.userId());
    return ResponseEntity.ok(updated);
}

@DeleteMapping("/tasks/{taskId}")
@Operation(
    summary = "Excluir tarefa (Soft Delete)",
    description = "Marca a tarefa como excluída (deleted_at) e decrementa a posição das tarefas subsequentes na mesma coluna."
)
@ApiResponses({
    @ApiResponse(responseCode = "204", description = "Tarefa excluída com sucesso"),
    @ApiResponse(responseCode = "401", description = "Não autenticado"),
    @ApiResponse(responseCode = "404", description = "Quadro ou tarefa não encontrada, já deletada ou pertence a outro usuário")
})
public ResponseEntity<Void> deleteTask(
        @PathVariable Long boardId,
        @PathVariable Long taskId,
        @AuthenticationPrincipal CurrentUserContext currentUser) {

    taskService.deleteTaskInBoard(boardId, taskId, currentUser.userId());
    return ResponseEntity.noContent().build();
}
```

---

## 6. Matriz de Testes de Integração (`BoardTaskUpdateAndDeleteIntegrationTest`)

Suíte com `@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")`, `X-Mock-User` (`clerk_alice`, `clerk_bob`).

### 6.1. Cenários de Edição (`PUT`)

| ID | Cenário | Entrada / Condição | Comportamento Esperado | HTTP |
|---|---|---|---|---|
| **IT-U01** | Atualização completa válida | Tarefa em `IN_PROGRESS` (`pos=1`); `PUT` com novo `title`, `description`, `priority=URGENT`, `dueDate=2026-12-20` | Campos atualizados; `status` permanece `IN_PROGRESS`, `position` permanece `1`, `updatedAt >= createdAt` | `200` |
| **IT-U02** | Limpar campos opcionais (`null`) | Tarefa com `description` e `dueDate` preenchidos; `PUT` com `description=null`, `dueDate=null`, `priority=null` | `description` e `dueDate` passam a `null`; `priority` anterior é preservada | `200` |
| **IT-U03** | Validação: título em branco ou > 200 chars | `title: "   "` ou string de 201 caracteres | Rejeitado por Bean Validation (`fieldErrors.title`); banco inalterado | `400` |
| **IT-U04** | Editar tarefa com soft delete | Tarefa já marcada com `deletedAt != null` | Não encontrada pela query ativa | `404` |
| **IT-U05** | Cross-board / Isolamento tenant (`user_bob`) | `taskId` de outro quadro ou quadro de `user_alice` requisitado por `clerk_bob` | Nenhuma alteração persistida | `404` |

### 6.2. Cenários de Soft Delete e Integridade de Posições (`DELETE` + Consultas)

| ID | Cenário | Setup na Coluna | Ação | Verificação Pós-Operação | HTTP |
|---|---|---|---|---|---|
| **IT-D01** | Soft delete da primeira tarefa (`pos=0`) | `TO_DO`: `[T0(0), T1(1), T2(2)]` | `DELETE T0` | `T0.deletedAt != null` no banco; `GET /boards/{id}` mostra `TO_DO: [T1(0), T2(1)]` | `204` |
| **IT-D02** | Soft delete de tarefa intermediária (`pos=1`) | `TO_DO`: `[T0(0), T1(1), T2(2), T3(3)]` | `DELETE T1` | `TO_DO`: `[T0(0), T2(1), T3(2)]`; `T1` continua existindo no banco via `findById` com `deletedAt != null` | `204` |
| **IT-D03** | Soft delete da última tarefa (`pos=max`) | `TO_DO`: `[T0(0), T1(1), T2(2)]` | `DELETE T2` | `TO_DO`: `[T0(0), T1(1)]`; posições de `T0` e `T1` inalteradas | `204` |
| **IT-D04** | Soft delete não afeta outras colunas nem outros quadros | `TO_DO`: `[A(0), B(1)]`<br/>`IN_PROGRESS`: `[C(0), D(1)]`<br/>`boardB/TO_DO`: `[E(0), F(1)]` | `DELETE A` (em `boardA`) | `IN_PROGRESS` (`[C(0), D(1)]`) e `boardB` (`[E(0), F(1)]`) permanecem intactos | `204` |
| **IT-D05** | Criação após Soft Delete usa nova posição contígua | `TO_DO`: `[T0(0), T1(1), T2(2)]` -> `DELETE T1` (`[T0(0), T2(1)]`) | `POST /tasks` com `status=TO_DO` | Nova tarefa recebe `position = 2` (não `3`), comprovando que `findMaxPosition` ignorou `T1` deletada | `201` |
| **IT-D06** | Contagens e listagens filtradas ignoram deletadas | 3 tarefas em `TO_DO` (`HIGH`), 1 deletada | `GET /tasks?status=TO_DO&priority=HIGH` e `countByBoardId...` | Listagem retorna apenas 2 itens; `countByBoardIdAndStatusAndDeletedAtIsNull` retorna `2` e `countByBoardIdAndDeletedAtIsNull` retorna `2` | `200` |
| **IT-D07** | Acesso direto (`GET`, `PUT`, `DELETE`) após soft delete | `T1` recém-deletada (`pos=1` de `[T0, T1, T2]`) | Repetir `GET`, `PUT` e `DELETE` em `T1` | Todos retornam `404`; segundo `DELETE` **não** decrementa `T2` novamente (`T2` permanece em `pos=1`) | `404` |
| **IT-D08** | Isolamento tenant no `DELETE` (`user_bob`) | Tarefa de `user_alice` | `DELETE` com `X-Mock-User: clerk_bob` | Retorna `404`; `deletedAt` permanece `null` e posições permanecem intactas | `404` |
| **IT-D09** | Sem autenticação (`PUT` e `DELETE`) | Tarefa existente | Requisições sem `X-Mock-User` | Rejeitado pela camada de segurança | `401` |
