package com.amelosbc.taskmanager.application.dto;

import com.amelosbc.taskmanager.domain.Task;
import com.amelosbc.taskmanager.domain.TaskPriority;
import com.amelosbc.taskmanager.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Representação detalhada de um cartão de tarefa")
public record TaskDetailResponseDTO(
    @Schema(description = "ID único da tarefa", example = "101")
    Long id,

    @Schema(description = "ID do quadro a que a tarefa pertence", example = "1")
    Long boardId,

    @Schema(description = "Título da tarefa", example = "Implementar JWT Filter")
    String title,

    @Schema(description = "Descrição detalhada em Markdown", example = "Detalhes da implementação")
    String description,

    @Schema(description = "Coluna atual de status no Kanban", example = "TO_DO")
    TaskStatus status,

    @Schema(description = "Nível de prioridade", example = "HIGH")
    TaskPriority priority,

    @Schema(description = "Posição relativa dentro da coluna (ou dentro do backlog, quando status é BACKLOG)", example = "0")
    Integer position,

    @Schema(description = "Verdadeiro apenas quando o status é DONE", example = "false")
    boolean completed,

    @Schema(description = "Data limite de conclusão", example = "2026-12-31")
    LocalDate dueDate,

    @Schema(description = "Data e hora de criação")
    LocalDateTime createdAt,

    @Schema(description = "Data e hora da última modificação")
    LocalDateTime updatedAt
) {
    public static TaskDetailResponseDTO fromDomain(Task task) {
        return new TaskDetailResponseDTO(
            task.getId(),
            task.getBoard() != null ? task.getBoard().getId() : null,
            task.getTitle(),
            task.getDescription(),
            task.getStatus(),
            task.getPriority(),
            task.getPosition(),
            task.isCompleted(),
            task.getDueDate(),
            task.getCreatedAt(),
            task.getUpdatedAt()
        );
    }
}
