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
