package com.amelosbc.taskmanager.domain;

/**
 * Represents the current stage of a task within the Kanban workflow.
 *
 * <p>{@code BACKLOG} is the planning area of a board and is not one of the four
 * Kanban columns (see ADR-0004).</p>
 */
public enum TaskStatus {
    BACKLOG,
    TO_DO,
    IN_PROGRESS,
    IN_REVIEW,
    DONE
}
