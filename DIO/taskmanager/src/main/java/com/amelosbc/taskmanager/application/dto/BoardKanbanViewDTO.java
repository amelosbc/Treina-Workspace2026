package com.amelosbc.taskmanager.application.dto;

import com.amelosbc.taskmanager.domain.Board;
import com.amelosbc.taskmanager.domain.Task;
import com.amelosbc.taskmanager.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.Comparator;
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

    @Schema(description = "Colunas do Kanban (sempre TO_DO, IN_PROGRESS, IN_REVIEW e DONE) com as tarefas ordenadas por posição")
    Map<TaskStatus, List<TaskDetailResponseDTO>> columns,

    @Schema(description = "Backlog do quadro: tarefas com status BACKLOG, ordenadas por posição. Fica fora das colunas do kanban")
    List<TaskDetailResponseDTO> backlog
) {
    /**
     * Monta a visão do quadro: as quatro colunas do kanban (TO_DO, IN_PROGRESS, IN_REVIEW, DONE),
     * ordenadas por posição, e o backlog em campo separado, também ordenado por posição.
     */
    public static BoardKanbanViewDTO fromDomain(Board board, List<Task> tasks) {
        Map<TaskStatus, List<TaskDetailResponseDTO>> columns = new LinkedHashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            if (status != TaskStatus.BACKLOG) {
                columns.put(status, new ArrayList<>());
            }
        }
        List<Task> backlogTasks = new ArrayList<>();

        if (tasks != null) {
            for (Task task : tasks) {
                if (task.isDeleted()) {
                    continue;
                }
                if (task.getStatus() == TaskStatus.BACKLOG) {
                    backlogTasks.add(task);
                } else {
                    columns.computeIfAbsent(task.getStatus(), k -> new ArrayList<>())
                            .add(TaskDetailResponseDTO.fromDomain(task));
                }
            }
        }

        List<TaskDetailResponseDTO> backlog = backlogTasks.stream()
                .sorted(Comparator.comparing(Task::getPosition))
                .map(TaskDetailResponseDTO::fromDomain)
                .toList();

        return new BoardKanbanViewDTO(
            board.getId(),
            board.getName(),
            board.getDescription(),
            columns,
            backlog
        );
    }
}
