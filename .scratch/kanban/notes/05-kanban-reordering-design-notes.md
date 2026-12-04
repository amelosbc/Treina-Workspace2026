# Notas de Design e Especificação Técnica - Ticket 05
## Movimentação e Reordenação Densa no Kanban (`PATCH /move`)

**Referência do Ticket:** `.scratch/kanban/issues/05-dense-kanban-reordering.md`  
**Documentos Base:** `SPEC.md` (Seção 4.2), `DESIGN.md` (Seção 5), `GLOSSARY.md` (`TaskStatus`, `Column Position`, `Soft Delete`), `docs/adr/0002-dense-kanban-reordering.md`  
**Alinhamento:** `.scratch/kanban/notes/04-kanban-cards-design-notes.md`  
**Dependência:** Ticket 04 (`BoardTaskController`, `TaskService`, `TaskRepository`, `TaskDetailResponseDTO`)

---

## 1. Visão Geral e Invariantes do Domínio

O Ticket 05 implementa a movimentação de cartões (`Task`) dentro da mesma coluna ou entre colunas diferentes do Kanban preservando a invariante de **Reordenação Densa (ADR-0002)**:
1. Em qualquer coluna `(boardId, status)` com $N$ tarefas ativas (`deletedAt IS NULL`), as posições são inteiros contíguos `0, 1, ..., N - 1` (sem lacunas e sem duplicatas).
2. Toda movimentação é executada atomicamente em uma única transação (`@Transactional`), atualizando em lote os deslocamentos (*shifts*) via JPQL `@Modifying`.
3. Tarefas com `deletedAt != null` são completamente ignoradas nos cálculos de limites e nas queries de deslocamento.
4. O isolamento multitenant é verificado antes de qualquer alteração: se o `Board` não existir, estiver com soft delete ou pertencer a outro usuário — ou se a `Task` não existir/não pertencer ao `boardId`/estiver deletada — a API retorna `HTTP 404 Not Found`.

---

## 2. Contrato de DTO: `MoveTaskDTO`

Pacote: `com.amelosbc.taskmanager.application.dto`

```java
package com.amelosbc.taskmanager.application.dto;

import com.amelosbc.taskmanager.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Payload para mover ou reordenar uma tarefa no quadro Kanban")
public record MoveTaskDTO(

    @Schema(
        description = "Nova coluna de destino (opcional; se omitido ou nulo, mantém a coluna atual)",
        example = "IN_PROGRESS"
    )
    TaskStatus newStatus,

    @Schema(
        description = "Nova posição alvo baseada em zero na coluna de destino (>= 0). " +
                      "Valores acima do tamanho da coluna são ajustados (clamping) para o final da coluna.",
        example = "0",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "A nova posição é obrigatória")
    @Min(value = 0, message = "A nova posição deve ser maior ou igual a zero")
    Integer newPosition
) {
}
```

### Regras de Validação e Defaults
- `newPosition`: obrigatório (`@NotNull`) e `>= 0` (`@Min(0)`). Valores `null` ou negativos disparam `MethodArgumentNotValidException` -> `400 Bad Request`.
- `newStatus`: opcional. Se `null`, assume-se o `status` atual da tarefa (movimentação intracoluna).
- Valores inválidos de enum no JSON (ex.: `"newStatus": "INVALID"`) lançam `HttpMessageNotReadableException`.
  > **Atenção (`GlobalExceptionHandler`):** Atualmente `GlobalExceptionHandler.java` trata apenas `ResourceNotFoundException`, `MethodArgumentNotValidException` e `Exception` (retornando `500`). Recomenda-se adicionar handler específico para `HttpMessageNotReadableException` (e `MethodArgumentTypeMismatchException`) retornando `400 Bad Request` para evitar `500` em enums inválidos ou JSON malformado.

---

## 3. Algoritmo Transacional de Reordenação Densa (`TaskService.moveTask`)

### 3.1. Cálculo de Limites e Clamping de Posição

Considere `oldStatus = task.getStatus()`, `oldPosition = task.getPosition()` e `targetStatus = (dto.newStatus() != null) ? dto.newStatus() : oldStatus`.

1. **Movimento Intracoluna (`targetStatus == oldStatus`):**
   - A quantidade de cartões na coluna permanece $N$. Os índices válidos são `[0, N - 1]`.
   - Obtém-se `Integer maxPos = taskRepository.findMaxPositionByBoardIdAndStatus(boardId, targetStatus)`.
   - `int maxValidPosition = (maxPos != null) ? maxPos : 0;`
   - `int targetPosition = Math.min(dto.newPosition(), maxValidPosition);`
   - Se `targetPosition == oldPosition`, é um **no-op**: retorna `TaskDetailResponseDTO.fromDomain(task)` imediatamente sem disparar `UPDATE`s.

2. **Movimento Intercoluna (`targetStatus != oldStatus`):**
   - A coluna de destino possui atualmente $M$ cartões (`0 .. M - 1`, ou vazia se $M = 0$). Após receber o cartão movido, terá $M + 1$ cartões (`0 .. M`), portanto os índices válidos de inserção são `[0, M]`.
   - Obtém-se `Integer destMaxPos = taskRepository.findMaxPositionByBoardIdAndStatus(boardId, targetStatus)`.
   - `int maxValidPosition = (destMaxPos != null) ? destMaxPos + 1 : 0;`
   - `int targetPosition = Math.min(dto.newPosition(), maxValidPosition);`
   - *Por que usar `destMaxPos + 1` em vez de `COUNT(*)`?* Se por algum dado legado houver uma lacuna na coluna destino, `destMaxPos + 1` garante que o append ao final não colida com a posição máxima existente. Quando a coluna é densa, `destMaxPos + 1 == count`.

### 3.2. Fluxograma do Algoritmo de Shift

```mermaid
flowchart TD
    Start["moveTask(boardId, taskId, dto, userId)"] --> CheckBoard{"Board ativo e do userId?"}
    CheckBoard -->|Não| Err404A["ResourceNotFoundException (404)"]
    CheckBoard -->|Sim| FindTask{"Task ativa no boardId?"}
    FindTask -->|Não| Err404B["ResourceNotFoundException (404)"]
    FindTask -->|Sim| ResolveTarget["targetStatus = newStatus != null ? newStatus : oldStatus"]

    ResolveTarget --> SameCol{"targetStatus == oldStatus?"}

    SameCol -->|Sim: Intracoluna| ClampSame["targetPos = min(newPosition, maxPos)"]
    ClampSame --> NoOp{"targetPos == oldPosition?"}
    NoOp -->|Sim| ReturnCurrent["Retorna DTO atual (0 writes)"]
    NoOp -->|Não| UpOrDown{"targetPos < oldPosition?"}
    UpOrDown -->|Sim: Subindo| ShiftUp["pos ∈ [targetPos, oldPos - 1] => pos + 1"]
    UpOrDown -->|Não: Descendo| ShiftDown["pos ∈ [oldPos + 1, targetPos] => pos - 1"]

    SameCol -->|Não: Intercoluna| ClampDest["maxValid = (destMax != null) ? destMax + 1 : 0<br/>targetPos = min(newPosition, maxValid)"]
    ClampDest --> CloseSource["Origem (oldStatus): pos > oldPos => pos - 1"]
    CloseSource --> OpenDest["Destino (targetStatus): pos >= targetPos => pos + 1"]

    ShiftUp --> ReloadAndSave["Recarrega Task gerenciada, atualiza status, position e completed, saveAndFlush"]
    ShiftDown --> ReloadAndSave
    OpenDest --> ReloadAndSave
    ReloadAndSave --> ReturnUpdated["Retorna TaskDetailResponseDTO"]
```

### 3.3. Sincronização de `completed` ao Mover para/de `DONE`

- **Estado atual do código (`Task.java`):** Atualmente `src/main/java/com/amelosbc/taskmanager/domain/Task.java` ainda mantém o campo persistido `private boolean completed = false;` (`@Column(nullable = false)`) e inicializa `this.completed = (status == TaskStatus.DONE);` no construtor Kanban.
- **Evolução prevista no Ticket 04 (`04-kanban-cards-design-notes.md`):** O campo `completed` é derivado via `public boolean isCompleted() { return this.status == TaskStatus.DONE; }`.
- **Regra obrigatória para o Ticket 05:**
  - Se a coluna física `completed` permanecer em `Task.java`, o método `Task.setStatus(TaskStatus status)` (ou `TaskService.moveTask`) **DEVE** sincronizar `this.completed = (status == TaskStatus.DONE);` sempre que o status mudar:
    - Movendo de `TO_DO`/`IN_PROGRESS`/`IN_REVIEW` -> `DONE`: `completed` passa a `true`.
    - Movendo de `DONE` -> `TO_DO`/`IN_PROGRESS`/`IN_REVIEW`: `completed` passa a `false`.
  - Caso o Ticket 04 já tenha removido a coluna física e mantido apenas o helper `isCompleted()`, a consistência é automática. O teste deve validar `status == DONE` (e `isCompleted()` se aplicável).

### 3.4. Armadilha de Contexto de Persistência JPA (`@Modifying`)

> [!IMPORTANT]
> **Por que recarregar a `Task` após `@Modifying(clearAutomatically = true, flushAutomatically = true)`:**
> 1. Queries JPQL em lote (`@Modifying`) atualizam diretamente o banco de dados, ignorando o cache de primeiro nível (L1) do Hibernate.
> 2. Sem `clearAutomatically = true`, consultas subsequentes na mesma transação (ex.: `taskRepository.findAllByBoardId...` em testes ou visão Kanban) leriam posições antigas em cache.
> 3. Com `clearAutomatically = true`, o `EntityManager` é limpo após o shift — o que **desanexa (`detached`)** a instância `task` carregada antes do shift (incluindo seu proxy lazy `board`).
> 4. Chamar `taskRepository.save(detachedTask)` faria `em.merge()`, podendo propagar o proxy `board` desanexado e gerar `LazyInitializationException` ao chamar `task.getBoard().getId()` em `TaskDetailResponseDTO.fromDomain`.
> 5. **Solução segura:** Capturar `oldStatus` e `oldPosition` em variáveis locais, executar os shifts em lote, **recarregar** a entidade gerenciada via `taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)` dentro da mesma transação, aplicar `status`, `position` (e `completed`), e chamar `taskRepository.saveAndFlush(managedTask)`.

---

## 4. Repositório `TaskRepository`: Queries JPQL em Lote

Todas as queries abaixo pertencem a `com.amelosbc.taskmanager.domain.TaskRepository` e filtram estritamente `t.deletedAt IS NULL`.

```java
/**
 * Intracoluna (subindo): desloca +1 as tarefas no intervalo [newPosition, oldPosition - 1].
 */
@Modifying(clearAutomatically = true, flushAutomatically = true)
@Query("UPDATE Task t SET t.position = t.position + 1, t.updatedAt = :now " +
       "WHERE t.board.id = :boardId AND t.status = :status " +
       "AND t.position >= :newPosition AND t.position < :oldPosition " +
       "AND t.deletedAt IS NULL")
int incrementPositionsInRange(@Param("boardId") Long boardId,
                              @Param("status") TaskStatus status,
                              @Param("newPosition") int newPosition,
                              @Param("oldPosition") int oldPosition,
                              @Param("now") LocalDateTime now);

/**
 * Intracoluna (descendo): desloca -1 as tarefas no intervalo [oldPosition + 1, newPosition].
 */
@Modifying(clearAutomatically = true, flushAutomatically = true)
@Query("UPDATE Task t SET t.position = t.position - 1, t.updatedAt = :now " +
       "WHERE t.board.id = :boardId AND t.status = :status " +
       "AND t.position > :oldPosition AND t.position <= :newPosition " +
       "AND t.deletedAt IS NULL")
int decrementPositionsInRange(@Param("boardId") Long boardId,
                              @Param("status") TaskStatus status,
                              @Param("oldPosition") int oldPosition,
                              @Param("newPosition") int newPosition,
                              @Param("now") LocalDateTime now);

/**
 * Intercoluna (origem) e Soft Delete (Ticket 06): fecha a lacuna decrementando posições > deletedOrOldPosition.
 */
@Modifying(clearAutomatically = true, flushAutomatically = true)
@Query("UPDATE Task t SET t.position = t.position - 1, t.updatedAt = :now " +
       "WHERE t.board.id = :boardId AND t.status = :status " +
       "AND t.position > :position AND t.deletedAt IS NULL")
int decrementPositionsAfter(@Param("boardId") Long boardId,
                            @Param("status") TaskStatus status,
                            @Param("position") int position,
                            @Param("now") LocalDateTime now);

/**
 * Intercoluna (destino): abre espaço incrementando posições >= targetPosition.
 */
@Modifying(clearAutomatically = true, flushAutomatically = true)
@Query("UPDATE Task t SET t.position = t.position + 1, t.updatedAt = :now " +
       "WHERE t.board.id = :boardId AND t.status = :status " +
       "AND t.position >= :targetPosition AND t.deletedAt IS NULL")
int incrementPositionsFrom(@Param("boardId") Long boardId,
                           @Param("status") TaskStatus status,
                           @Param("targetPosition") int targetPosition,
                           @Param("now") LocalDateTime now);
```

> **Nota de Ordem de Execução (Intercoluna):** Como `oldStatus != targetStatus`, os conjuntos afetados na origem (`t.status = :oldStatus`) e no destino (`t.status = :targetStatus`) são disjuntos; executar `decrementPositionsAfter(boardId, oldStatus, oldPosition, now)` seguido de `incrementPositionsFrom(boardId, targetStatus, targetPosition, now)` nunca interfere na própria tarefa movida (pois ela ainda está com `oldStatus` e `oldPosition`, e `t.position > oldPosition` a exclui explicitamente).

---

## 5. Implementação de Referência no `TaskService`

```java
@Transactional
public TaskDetailResponseDTO moveTask(Long boardId, Long taskId, MoveTaskDTO dto, Long userId) {
    if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
        throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
    }

    Task task = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
        .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

    TaskStatus oldStatus = task.getStatus();
    int oldPosition = task.getPosition();
    TaskStatus targetStatus = (dto.newStatus() != null) ? dto.newStatus() : oldStatus;
    LocalDateTime now = LocalDateTime.now();

    int targetPosition;
    if (targetStatus == oldStatus) {
        Integer maxPos = taskRepository.findMaxPositionByBoardIdAndStatus(boardId, targetStatus);
        int maxValidPosition = (maxPos != null) ? maxPos : 0;
        targetPosition = Math.min(dto.newPosition(), maxValidPosition);

        if (targetPosition == oldPosition) {
            return TaskDetailResponseDTO.fromDomain(task);
        }

        if (targetPosition < oldPosition) {
            taskRepository.incrementPositionsInRange(boardId, targetStatus, targetPosition, oldPosition, now);
        } else {
            taskRepository.decrementPositionsInRange(boardId, targetStatus, oldPosition, targetPosition, now);
        }
    } else {
        Integer destMaxPos = taskRepository.findMaxPositionByBoardIdAndStatus(boardId, targetStatus);
        int maxValidPosition = (destMaxPos != null) ? destMaxPos + 1 : 0;
        targetPosition = Math.min(dto.newPosition(), maxValidPosition);

        taskRepository.decrementPositionsAfter(boardId, oldStatus, oldPosition, now);
        taskRepository.incrementPositionsFrom(boardId, targetStatus, targetPosition, now);
    }

    // Recarrega entidade gerenciada após clearAutomatically = true dos shifts @Modifying
    Task movedTask = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
        .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

    movedTask.setStatus(targetStatus);
    movedTask.setPosition(targetPosition);
    // Se Task.java mantiver coluna física completed:
    movedTask.setCompleted(targetStatus == TaskStatus.DONE);

    Task saved = taskRepository.saveAndFlush(movedTask);
    return TaskDetailResponseDTO.fromDomain(saved);
}
```

---

## 6. Contrato REST e OpenAPI (`BoardTaskController`)

Endpoint em `BoardTaskController` (`@RequestMapping("/api/boards/{boardId}")`, com `@SecurityRequirement(name = "DevMockUser")` e `@SecurityRequirement(name = "ClerkBearerAuth")`):

```java
@PatchMapping("/tasks/{taskId}/move")
@Operation(
    summary = "Mover ou reordenar tarefa no Kanban",
    description = "Move a tarefa para outra coluna de status e/ou altera sua posição, " +
                  "recalculando atomicamente as posições das demais tarefas afetadas."
)
@ApiResponses({
    @ApiResponse(responseCode = "200", description = "Tarefa movida e posições reordenadas com sucesso"),
    @ApiResponse(responseCode = "400", description = "Payload inválido (ex.: newPosition negativo/nulo ou status inválido)"),
    @ApiResponse(responseCode = "401", description = "Não autenticado"),
    @ApiResponse(responseCode = "404", description = "Quadro ou tarefa não encontrada, deletada ou pertence a outro usuário")
})
public ResponseEntity<TaskDetailResponseDTO> moveTask(
        @PathVariable Long boardId,
        @PathVariable Long taskId,
        @Valid @RequestBody MoveTaskDTO requestDTO,
        @AuthenticationPrincipal CurrentUserContext currentUser) {

    TaskDetailResponseDTO moved = taskService.moveTask(boardId, taskId, requestDTO, currentUser.userId());
    return ResponseEntity.ok(moved);
}
```

**Exemplo de Request:**
```http
PATCH /api/boards/1/tasks/10/move
X-Mock-User: clerk_alice
Content-Type: application/json

{
  "newStatus": "IN_PROGRESS",
  "newPosition": 0
}
```

**Exemplo de Response (`200 OK`):** `TaskDetailResponseDTO` com `status = "IN_PROGRESS"`, `position = 0` e `updatedAt` atualizado.

---

## 7. Matriz de Testes (Unitários e Integração)

### 7.1. Testes Unitários (`TaskServiceMoveTest` com Mockito)
Foco: lógica de clamping, seleção de ramo (no-op, up, down, intercoluna), cálculo de `completed` e validação de isolamento.

| ID | Cenário | Estado Inicial / Stubs | Ação (`MoveTaskDTO`) | Verificações Esperadas |
|---|---|---|---|---|
| **UT-M01** | No-op na mesma posição | `status=TO_DO, pos=1`, `maxPos=2` | `(TO_DO, 1)` ou `(null, 1)` | Nenhuma query `@Modifying` nem `save` é chamada; retorna DTO inalterado. |
| **UT-M02** | Clamping intracoluna resulta em no-op | `status=TO_DO, pos=2`, `maxPos=2` | `(TO_DO, 99)` | Clamped para `2 == oldPos`; no-op, zero writes. |
| **UT-M03** | Intracoluna subindo (`newPos < oldPos`) | `status=TO_DO, pos=3`, `maxPos=3` | `(null, 1)` | Chama `incrementPositionsInRange(boardId, TO_DO, 1, 3, now)`; salva `pos=1`. |
| **UT-M04** | Intracoluna descendo (`newPos > oldPos`) | `status=TO_DO, pos=0`, `maxPos=3` | `(TO_DO, 2)` | Chama `decrementPositionsInRange(boardId, TO_DO, 0, 2, now)`; salva `pos=2`. |
| **UT-M05** | Intercoluna para coluna vazia com posição alta | `old=TO_DO(1)`, `dest=IN_REVIEW`, `destMax=null` | `(IN_REVIEW, 5)` | Clamped para `0`; chama `decrementPositionsAfter(TO_DO, 1)` e `incrementPositionsFrom(IN_REVIEW, 0)`; salva `IN_REVIEW, pos=0`. |
| **UT-M06** | Intercoluna para meio de coluna populada | `old=TO_DO(0)`, `dest=IN_PROGRESS`, `destMax=2` | `(IN_PROGRESS, 1)` | Clamped `min(1, 3)=1`; fecha lacuna em `TO_DO` (`pos > 0`), abre espaço em `IN_PROGRESS` (`pos >= 1`), salva `pos=1`. |
| **UT-M07** | Mover para `DONE` e sair de `DONE` | `old=IN_PROGRESS(0)` -> `DONE` -> `TO_DO` | `(DONE, 0)` depois `(TO_DO, 0)` | Ao ir para `DONE`, `completed == true`; ao sair de `DONE`, `completed == false`. |
| **UT-M08** | Quadro inexistente/outro usuário ou tarefa deletada/outro quadro | `existsByIdAndUserId...=false` ou `findById...=empty` | Qualquer | Lança `ResourceNotFoundException`; nenhuma alteração no repositório. |

### 7.2. Testes de Integração (`BoardTaskMoveIntegrationTest` com `@SpringBootTest` + `MockMvc` + H2)
Foco: persistência real no H2, efeito das queries `@Modifying` com `clearAutomatically = true`, integridade densa via `GET /api/boards/{boardId}` e segurança.

| ID | Cenário | Setup Inicial na Coluna | Requisição `PATCH .../move` | Estado Final Verificado no Banco / Kanban View | HTTP |
|---|---|---|---|---|---|
| **IT-M01** | Mover para cima (fim -> início) | `TO_DO`: `[A(0), B(1), C(2), D(3)]` | Move `D` para `(TO_DO, 0)` | `TO_DO`: `[D(0), A(1), B(2), C(3)]` | `200` |
| **IT-M02** | Mover para cima (meio -> meio) | `TO_DO`: `[A(0), B(1), C(2), D(3)]` | Move `D` para `(null, 1)` | `TO_DO`: `[A(0), D(1), B(2), C(3)]` | `200` |
| **IT-M03** | Mover para baixo (início -> meio) | `TO_DO`: `[A(0), B(1), C(2), D(3)]` | Move `A` para `(TO_DO, 2)` | `TO_DO`: `[B(0), C(1), A(2), D(3)]` | `200` |
| **IT-M04** | Mover para baixo com clamping | `TO_DO`: `[A(0), B(1), C(2)]` | Move `A` para `(TO_DO, 50)` | `TO_DO`: `[B(0), C(1), A(2)]` (`position=2`) | `200` |
| **IT-M05** | Mover entre colunas (meio -> meio) | `TO_DO`: `[A(0), B(1), C(2)]`<br/>`IN_PROGRESS`: `[X(0), Y(1)]` | Move `B` para `(IN_PROGRESS, 1)` | `TO_DO`: `[A(0), C(1)]`<br/>`IN_PROGRESS`: `[X(0), B(1), Y(2)]` | `200` |
| **IT-M06** | Mover entre colunas (para final da coluna destino) | `TO_DO`: `[A(0), B(1)]`<br/>`IN_PROGRESS`: `[X(0), Y(1)]` | Move `A` para `(IN_PROGRESS, 2)` | `TO_DO`: `[B(0)]`<br/>`IN_PROGRESS`: `[X(0), Y(1), A(2)]` | `200` |
| **IT-M07** | Mover para coluna vazia com `newPosition > 0` | `TO_DO`: `[A(0)]`, `DONE`: `[]` | Move `A` para `(DONE, 10)` | `TO_DO`: `[]`, `DONE`: `[A(0)]` (`completed=true`) | `200` |
| **IT-M08** | Tarefas com soft delete não são deslocadas nem contadas | `TO_DO`: `A(0)`, `Del(1, deletedAt!=null)`, `B(1)`<br/>`DONE`: `Z(0, deletedAt!=null)` | Move `B` para `(DONE, 5)` | `Del` e `Z` mantêm suas posições originais e `deletedAt != null`; `B` vai para `DONE(0)` | `200` |
| **IT-M09** | Sequência de múltiplos moves mantém invariante `0..N-1` | 4 tarefas em `TO_DO` | 3 movimentações encadeadas entre colunas e posições | Em todas as colunas, posições são estritamente `[0, 1, ..., size-1]` | `200` |
| **IT-M10** | Validação: `newPosition < 0` ou `null` | Qualquer tarefa ativa | `{"newPosition": -1}` ou `{}` | Erro de validação com `fieldErrors.newPosition` | `400` |
| **IT-M11** | Validação: `newStatus` inválido no JSON | Qualquer tarefa ativa | `{"newStatus": "ARCHIVED", "newPosition": 0}` | JSON/Enum inválido rejeitado (requer handler `HttpMessageNotReadableException` -> `400`) | `400` |
| **IT-M12** | Cross-board / Soft-deleted task / Outro tenant (`user_bob`) | Tarefa da Alice no `boardA` | Move por Bob, ou `boardId` errado, ou tarefa já deletada | Nenhuma posição alterada no banco | `404` |
| **IT-M13** | Sem autenticação | Qualquer tarefa | Sem `X-Mock-User` nem Bearer token | Bloqueado pelo `SecurityFilterChain` | `401` |
