package com.amelosbc.taskmanager.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * JPA Entity representing a Task in the system.
 *
 * <p>Each task has a title, optional description, completion status,
 * Kanban status, priority, position within a column, optional due date,
 * optional board association (mandatory for Kanban board cards),
 * and automatically managed timestamp and soft delete fields.</p>
 */
@Entity
@Table(name = "tasks", indexes = {
        @Index(name = "idx_task_board_status", columnList = "board_id, status, deleted_at"),
        @Index(name = "idx_task_board_position", columnList = "board_id, status, position")
})
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_id", nullable = false)
    private Board board;

    @NotBlank(message = "Title must not be blank")
    @Size(max = 200, message = "O título da tarefa deve ter no máximo 200 caracteres")
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Size(max = 4000, message = "A descrição deve ter no máximo 4000 caracteres")
    @Column(name = "description", length = 4000)
    private String description;

    @Column(nullable = false)
    private boolean completed = false;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TaskStatus status = TaskStatus.TO_DO;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 30)
    private TaskPriority priority = TaskPriority.MEDIUM;

    @NotNull
    @Column(name = "position", nullable = false)
    private Integer position = 0;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * Default constructor required by JPA.
     */
    public Task() {
    }

    /**
     * Convenience constructor for creating a new Task with title and description.
     *
     * @param title       the task title
     * @param description the task description
     */
    public Task(String title, String description) {
        this.title = title;
        this.description = description;
    }

    /**
     * Convenience constructor for creating a new Task associated with a Board.
     *
     * @param board       the associated board
     * @param title       the task title
     * @param description the task description
     * @param status      the initial Kanban status
     * @param priority    the priority level
     * @param position    the position in the column
     */
    public Task(Board board, String title, String description, TaskStatus status, TaskPriority priority, Integer position) {
        this(board, title, description, status, priority, position, null);
    }

    /**
     * Full constructor for creating a new Kanban Task associated with a Board and optional due date.
     *
     * @param board       the associated board
     * @param title       the task title
     * @param description the task description
     * @param status      the initial Kanban status
     * @param priority    the priority level
     * @param position    the position in the column
     * @param dueDate     the optional due date
     */
    public Task(Board board, String title, String description, TaskStatus status,
                TaskPriority priority, Integer position, LocalDate dueDate) {
        this.board = board;
        this.title = title;
        this.description = description;
        this.status = status != null ? status : TaskStatus.TO_DO;
        this.priority = priority != null ? priority : TaskPriority.MEDIUM;
        this.position = position != null ? position : 0;
        this.dueDate = dueDate;
        this.completed = (this.status == TaskStatus.DONE);
    }

    /**
     * Sets the creation timestamp before the entity is first persisted.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = TaskStatus.TO_DO;
        }
        if (this.priority == null) {
            this.priority = TaskPriority.MEDIUM;
        }
        if (this.position == null) {
            this.position = 0;
        }
    }

    /**
     * Updates the modification timestamp before the entity is updated.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isDeleted() {
        return this.deletedAt != null;
    }

    public void markDeleted() {
        this.deletedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // --- Getters and Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Board getBoard() {
        return board;
    }

    public void setBoard(Board board) {
        this.board = board;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status != null ? status : TaskStatus.TO_DO;
        this.completed = (this.status == TaskStatus.DONE);
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public Integer getPosition() {
        return position;
    }

    public void setPosition(Integer position) {
        this.position = position;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }

    @Override
    public String toString() {
        return "Task{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", description='" + description + '\'' +
                ", completed=" + completed +
                ", status=" + status +
                ", priority=" + priority +
                ", position=" + position +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}

