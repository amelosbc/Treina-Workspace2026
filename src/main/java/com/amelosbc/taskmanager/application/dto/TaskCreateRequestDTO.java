package com.amelosbc.taskmanager.application.dto;

import com.amelosbc.taskmanager.domain.TaskPriority;
import com.amelosbc.taskmanager.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Payload para criação de uma nova tarefa em um quadro Kanban")
public record TaskCreateRequestDTO(

    @Schema(description = "Título da tarefa", example = "Configurar autenticação Clerk", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "O título da tarefa é obrigatório")
    @Size(max = 200, message = "O título deve ter no máximo 200 caracteres")
    String title,

    @Schema(description = "Descrição detalhada da tarefa em formato Markdown", example = "Integrar o SDK do Clerk e configurar os filtros JWT.")
    @Size(max = 4000, message = "A descrição deve ter no máximo 4000 caracteres")
    String description,

    @Schema(description = "Status inicial da tarefa (default: BACKLOG, que entra no fim do backlog do quadro)", example = "BACKLOG", defaultValue = "BACKLOG")
    TaskStatus status,

    @Schema(description = "Nível de prioridade da tarefa (default: MEDIUM)", example = "HIGH", defaultValue = "MEDIUM")
    TaskPriority priority,

    @Schema(description = "Data limite de conclusão (opcional)", example = "2026-12-31")
    LocalDate dueDate
) {
    /**
     * Retorna o status informado ou o default BACKLOG se for nulo.
     */
    public TaskStatus statusOrDefault() {
        return status != null ? status : TaskStatus.BACKLOG;
    }

    /**
     * Retorna a prioridade informada ou o default MEDIUM se for nulo.
     */
    public TaskPriority priorityOrDefault() {
        return priority != null ? priority : TaskPriority.MEDIUM;
    }
}
