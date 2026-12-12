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
