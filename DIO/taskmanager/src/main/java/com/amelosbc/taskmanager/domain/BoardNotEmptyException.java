package com.amelosbc.taskmanager.domain;

/**
 * Domain exception thrown when attempting to delete a {@link Board} that still
 * contains active tasks without requesting a cascade deletion.
 */
public class BoardNotEmptyException extends RuntimeException {

    private final Long boardId;
    private final long activeTaskCount;

    public BoardNotEmptyException(Long boardId, long activeTaskCount) {
        super(String.format(
                "O quadro %d possui %d tarefa(s) ativa(s). Confirme a exclusão em cascata usando '?cascade=true' ou remova as tarefas primeiro.",
                boardId, activeTaskCount));
        this.boardId = boardId;
        this.activeTaskCount = activeTaskCount;
    }

    public Long getBoardId() {
        return boardId;
    }

    public long getActiveTaskCount() {
        return activeTaskCount;
    }
}
