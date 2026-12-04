package com.amelosbc.taskmanager.application.dto;

import com.amelosbc.taskmanager.domain.Board;
import com.amelosbc.taskmanager.domain.Task;
import com.amelosbc.taskmanager.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Schema(description = "Visualização do Quadro Kanban com tarefas agrupadas por colunas de status")
public record BoardKanbanViewDTO(
    @Schema(description = "ID do quadro", example = "1")
    Long boardId,

    @Schema(description = "Nome do quadro", example = "Estudos DIO - Backend")
    String boardName,

    @Schema(description = "Descrição do quadro", example = "Quadro de estudos de arquitetura")
    String boardDescription,

    @Schema(description = "Colunas do Kanban contendo as tarefas ordenadas por posição")
    Map<TaskStatus, List<TaskDetailResponseDTO>> columns
) {
    /**
     * Monta a visão Kanban agrupando as tarefas e garantindo a presença
     * de todas as 4 colunas (TO_DO, IN_PROGRESS, IN_REVIEW, DONE), ordenadas por posição.
     */
    public static BoardKanbanViewDTO fromDomain(Board board, List<Task> tasks) {
        Map<TaskStatus, List<TaskDetailResponseDTO>> columns = new LinkedHashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            columns.put(status, new ArrayList<>());
        }

        if (tasks != null) {
            for (Task task : tasks) {
                if (!task.isDeleted()) {
                    TaskStatus status = task.getStatus();
                    columns.computeIfAbsent(status, k -> new ArrayList<>())
                           .add(TaskDetailResponseDTO.fromDomain(task));
                }
            }
        }

        return new BoardKanbanViewDTO(
            board.getId(),
            board.getName(),
            board.getDescription(),
            columns
        );
    }
}
