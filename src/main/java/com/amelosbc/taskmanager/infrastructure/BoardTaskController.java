package com.amelosbc.taskmanager.infrastructure;

import com.amelosbc.taskmanager.application.TaskService;
import com.amelosbc.taskmanager.application.dto.BoardKanbanViewDTO;
import com.amelosbc.taskmanager.application.dto.CurrentUserContext;
import com.amelosbc.taskmanager.application.dto.MoveTaskDTO;
import com.amelosbc.taskmanager.application.dto.TaskCreateRequestDTO;
import com.amelosbc.taskmanager.application.dto.TaskDetailResponseDTO;
import com.amelosbc.taskmanager.application.dto.TaskUpdateRequestDTO;
import com.amelosbc.taskmanager.domain.TaskPriority;
import com.amelosbc.taskmanager.domain.TaskStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/boards/{boardId}")
@Tag(name = "Board Tasks", description = "Endpoints para gerenciamento e visualização de tarefas no quadro Kanban")
@SecurityRequirement(name = "DevMockUser")
@SecurityRequirement(name = "ClerkBearerAuth")
public class BoardTaskController {

    private final TaskService taskService;

    public BoardTaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/tasks")
    @Operation(summary = "Criar nova tarefa no quadro",
               description = "Cria um novo cartão associado ao quadro e calcula automaticamente a próxima posição no final da coluna indicada.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Tarefa criada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados de entrada inválidos"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "404", description = "Quadro não encontrado ou não pertence ao usuário")
    })
    public ResponseEntity<TaskDetailResponseDTO> createTask(
            @PathVariable Long boardId,
            @Valid @RequestBody TaskCreateRequestDTO requestDTO,
            @AuthenticationPrincipal CurrentUserContext currentUser) {

        TaskDetailResponseDTO created = taskService.createTaskInBoard(boardId, requestDTO, currentUser.userId());
        URI location = URI.create(String.format("/api/boards/%d/tasks/%d", boardId, created.id()));
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Visualizar Quadro Kanban agrupado",
               description = "Retorna os detalhes do quadro com todas as tarefas ativas agrupadas em suas respectivas colunas de status e ordenadas por posição.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Visão Kanban retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "404", description = "Quadro não encontrado ou não pertence ao usuário")
    })
    public ResponseEntity<BoardKanbanViewDTO> getBoardKanbanView(
            @PathVariable Long boardId,
            @AuthenticationPrincipal CurrentUserContext currentUser) {

        BoardKanbanViewDTO view = taskService.getBoardKanbanView(boardId, currentUser.userId());
        return ResponseEntity.ok(view);
    }

    @GetMapping("/tasks")
    @Operation(summary = "Listar tarefas do quadro com filtros opcionais",
               description = "Retorna uma lista plana das tarefas do quadro (incluindo o backlog) com opção de filtrar por status (BACKLOG, TO_DO, IN_PROGRESS, IN_REVIEW, DONE) e/ou prioridade.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tarefas retornadas com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "404", description = "Quadro não encontrado ou não pertence ao usuário")
    })
    public ResponseEntity<List<TaskDetailResponseDTO>> listTasks(
            @PathVariable Long boardId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @AuthenticationPrincipal CurrentUserContext currentUser) {

        List<TaskDetailResponseDTO> tasks = taskService.listBoardTasks(boardId, status, priority, currentUser.userId());
        return ResponseEntity.ok(tasks);
    }

    @GetMapping("/tasks/{taskId}")
    @Operation(summary = "Detalhes de uma tarefa do quadro",
               description = "Retorna informações completas de um cartão específico pertencente ao quadro informado.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tarefa encontrada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado"),
        @ApiResponse(responseCode = "404", description = "Quadro ou tarefa não encontrada")
    })
    public ResponseEntity<TaskDetailResponseDTO> getTaskDetail(
            @PathVariable Long boardId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal CurrentUserContext currentUser) {

        TaskDetailResponseDTO task = taskService.getTaskDetail(boardId, taskId, currentUser.userId());
        return ResponseEntity.ok(task);
    }

    @PutMapping("/tasks/{taskId}")
    @Operation(summary = "Atualizar dados de uma tarefa",
               description = "Atualiza título, descrição, prioridade e data limite de uma tarefa ativa pertencente ao quadro. Status e posição são alterados exclusivamente via PATCH /move.")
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

    @DeleteMapping("/tasks/{taskId}")
    @Operation(summary = "Excluir tarefa (Soft Delete)",
               description = "Marca a tarefa como excluída (deleted_at) e decrementa a posição das tarefas subsequentes na mesma coluna.")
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
}
