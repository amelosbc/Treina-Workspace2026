package com.amelosbc.taskmanager.application;

import com.amelosbc.taskmanager.application.dto.BoardKanbanViewDTO;
import com.amelosbc.taskmanager.application.dto.MoveTaskDTO;
import com.amelosbc.taskmanager.application.dto.TaskCreateRequestDTO;
import com.amelosbc.taskmanager.application.dto.TaskDetailResponseDTO;
import com.amelosbc.taskmanager.application.dto.TaskUpdateRequestDTO;
import com.amelosbc.taskmanager.domain.Board;
import com.amelosbc.taskmanager.domain.BoardRepository;
import com.amelosbc.taskmanager.domain.Task;
import com.amelosbc.taskmanager.domain.TaskPriority;
import com.amelosbc.taskmanager.domain.TaskRepository;
import com.amelosbc.taskmanager.domain.TaskStatus;
import com.amelosbc.taskmanager.infrastructure.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service layer responsible for Task business logic and CRUD operations.
 *
 * <p>Acts as an intermediary between the infrastructure (controller) layer
 * and the domain layer, handling data transformation between DTOs and entities.</p>
 */
@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final BoardRepository boardRepository;

    /**
     * Constructs the TaskService with the required repository dependencies.
     *
     * @param taskRepository  the Task JPA repository
     * @param boardRepository the Board JPA repository
     */
    public TaskService(TaskRepository taskRepository, BoardRepository boardRepository) {
        this.taskRepository = taskRepository;
        this.boardRepository = boardRepository;
    }

    /**
     * Creates a new task associated with a specific board, allocating the next
     * sequential position at the end of the target status column.
     */
    @Transactional
    public TaskDetailResponseDTO createTaskInBoard(Long boardId, TaskCreateRequestDTO dto, Long userId) {
        Board board = boardRepository.findByIdAndUserIdAndDeletedAtIsNull(boardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId));

        TaskStatus status = dto.statusOrDefault();
        TaskPriority priority = dto.priorityOrDefault();

        Integer maxPosition = taskRepository.findMaxPositionByBoardIdAndStatus(boardId, status);
        int nextPosition = (maxPosition != null) ? maxPosition + 1 : 0;

        Task task = new Task(
                board,
                dto.title(),
                dto.description(),
                status,
                priority,
                nextPosition,
                dto.dueDate()
        );

        Task savedTask = taskRepository.save(task);
        return TaskDetailResponseDTO.fromDomain(savedTask);
    }

    /**
     * Returns the grouped Kanban board view with all 4 status columns ordered by position.
     */
    @Transactional(readOnly = true)
    public BoardKanbanViewDTO getBoardKanbanView(Long boardId, Long userId) {
        Board board = boardRepository.findByIdAndUserIdAndDeletedAtIsNull(boardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId));

        List<Task> activeTasks = taskRepository.findAllByBoardIdAndDeletedAtIsNullOrderByPositionAsc(boardId);
        return BoardKanbanViewDTO.fromDomain(board, activeTasks);
    }

    /**
     * Lists active tasks in a board with optional status and priority filters.
     */
    @Transactional(readOnly = true)
    public List<TaskDetailResponseDTO> listBoardTasks(Long boardId, TaskStatus status, TaskPriority priority, Long userId) {
        if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
            throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
        }

        return taskRepository.findTasksWithFilters(boardId, status, priority)
                .stream()
                .map(TaskDetailResponseDTO::fromDomain)
                .toList();
    }

    /**
     * Retrieves details of a specific active task within a board owned by the user.
     */
    @Transactional(readOnly = true)
    public TaskDetailResponseDTO getTaskDetail(Long boardId, Long taskId, Long userId) {
        if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
            throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
        }

        Task task = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

        return TaskDetailResponseDTO.fromDomain(task);
    }

    /**
     * Updates editable metadata of an active task within a board owned by the user.
     * Status and column position are not modified by this operation.
     */
    @Transactional
    public TaskDetailResponseDTO updateTaskInBoard(Long boardId, Long taskId, TaskUpdateRequestDTO dto, Long userId) {
        if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
            throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
        }

        Task task = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

        task.setTitle(dto.title());
        task.setDescription(dto.description());
        if (dto.priority() != null) {
            task.setPriority(dto.priority());
        }
        task.setDueDate(dto.dueDate());

        Task updated = taskRepository.saveAndFlush(task);
        return TaskDetailResponseDTO.fromDomain(updated);
    }

    /**
     * Performs a logical (soft) delete of an active task within a board owned by the user,
     * and decrements positions of subsequent tasks in the same column to close the gap.
     */
    @Transactional
    public void deleteTaskInBoard(Long boardId, Long taskId, Long userId) {
        if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
            throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
        }

        Task task = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

        TaskStatus columnStatus = task.getStatus();
        int deletedPosition = task.getPosition();

        task.markDeleted();
        taskRepository.saveAndFlush(task);

        taskRepository.decrementPositionsAfter(boardId, columnStatus, deletedPosition, LocalDateTime.now());
    }

    /**
     * Moves a task within the same status column or across columns while preserving
     * dense contiguous zero-based positions.
     */
    @Transactional
    public TaskDetailResponseDTO moveTask(Long boardId, Long taskId, MoveTaskDTO dto, Long userId) {
        if (!boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(boardId, userId)) {
            throw new ResourceNotFoundException("Quadro não encontrado com o id: " + boardId);
        }

        Task task = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

        TaskStatus oldStatus = task.getStatus();
        int oldPosition = task.getPosition();
        TaskStatus targetStatus = (dto.newStatus() != null) ? dto.newStatus() : oldStatus;
        LocalDateTime now = LocalDateTime.now();

        int targetPosition;
        if (targetStatus == oldStatus) {
            Integer maxPos = taskRepository.findMaxPositionByBoardIdAndStatus(boardId, targetStatus);
            int maxValidPosition = (maxPos != null) ? maxPos : 0;
            targetPosition = Math.min(dto.newPosition(), maxValidPosition);

            if (targetPosition == oldPosition) {
                return TaskDetailResponseDTO.fromDomain(task);
            }

            if (targetPosition < oldPosition) {
                taskRepository.incrementPositionsInRange(boardId, targetStatus, targetPosition, oldPosition, now);
            } else {
                taskRepository.decrementPositionsInRange(boardId, targetStatus, oldPosition, targetPosition, now);
            }
        } else {
            Integer destMaxPos = taskRepository.findMaxPositionByBoardIdAndStatus(boardId, targetStatus);
            int maxValidPosition = (destMaxPos != null) ? destMaxPos + 1 : 0;
            targetPosition = Math.min(dto.newPosition(), maxValidPosition);

            taskRepository.decrementPositionsAfter(boardId, oldStatus, oldPosition, now);
            taskRepository.incrementPositionsFrom(boardId, targetStatus, targetPosition, now);
        }

        // Re-fetch managed entity after clearAutomatically = true clears L1 cache
        Task movedTask = taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(taskId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada com o id: " + taskId));

        movedTask.setStatus(targetStatus);
        movedTask.setPosition(targetPosition);
        movedTask.setCompleted(targetStatus == TaskStatus.DONE);

        Task saved = taskRepository.saveAndFlush(movedTask);
        return TaskDetailResponseDTO.fromDomain(saved);
    }

    /**
     * Retrieves all tasks from the database.
     *
     * @return a list of all tasks as DTOs
     */
    public List<TaskDTO> getAllTasks() {
        return taskRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Retrieves a single task by its identifier.
     *
     * @param id the task ID
     * @return the task as a DTO
     * @throws ResourceNotFoundException if no task is found with the given ID
     */
    public TaskDTO getTaskById(Long id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
        return toDTO(task);
    }

    /**
     * Creates a new task in the database.
     *
     * @param taskDTO the task data to create
     * @return the created task as a DTO (with generated ID and timestamps)
     */
    public TaskDTO createTask(TaskDTO taskDTO) {
        Task task = new Task();
        task.setTitle(taskDTO.title());
        task.setDescription(taskDTO.description());
        task.setCompleted(taskDTO.completed());

        Task savedTask = taskRepository.save(task);
        return toDTO(savedTask);
    }

    /**
     * Updates an existing task with new data.
     *
     * @param id      the ID of the task to update
     * @param taskDTO the new task data
     * @return the updated task as a DTO
     * @throws ResourceNotFoundException if no task is found with the given ID
     */
    public TaskDTO updateTask(Long id, TaskDTO taskDTO) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));

        task.setTitle(taskDTO.title());
        task.setDescription(taskDTO.description());
        task.setCompleted(taskDTO.completed());

        Task updatedTask = taskRepository.save(task);
        return toDTO(updatedTask);
    }

    /**
     * Deletes a task by its identifier.
     *
     * @param id the ID of the task to delete
     * @throws ResourceNotFoundException if no task is found with the given ID
     */
    public void deleteTask(Long id) {
        if (!taskRepository.existsById(id)) {
            throw new ResourceNotFoundException("Task not found with id: " + id);
        }
        taskRepository.deleteById(id);
    }

    /**
     * Toggles the completion status of a task.
     *
     * @param id the ID of the task to toggle
     * @return the updated task as a DTO
     * @throws ResourceNotFoundException if no task is found with the given ID
     */
    public TaskDTO toggleTaskCompletion(Long id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));

        task.setCompleted(!task.isCompleted());

        Task updatedTask = taskRepository.save(task);
        return toDTO(updatedTask);
    }

    /**
     * Converts a Task entity to a TaskDTO.
     *
     * @param task the Task entity
     * @return the corresponding TaskDTO
     */
    private TaskDTO toDTO(Task task) {
        return new TaskDTO(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.isCompleted(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }
}
