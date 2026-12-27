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
import com.amelosbc.taskmanager.domain.ResourceNotFoundException;
import com.amelosbc.taskmanager.domain.User;
import com.amelosbc.taskmanager.domain.UserRepository;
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
    private final UserRepository userRepository;
    private final OnboardingService onboardingService;

    /**
     * Constructs the TaskService with the required repository dependencies.
     *
     * @param taskRepository  the Task JPA repository
     * @param boardRepository the Board JPA repository
     * @param userRepository  the User JPA repository
     * @param onboardingService the onboarding service used to recreate the default board
     */
    public TaskService(TaskRepository taskRepository, BoardRepository boardRepository,
                       UserRepository userRepository, OnboardingService onboardingService) {
        this.taskRepository = taskRepository;
        this.boardRepository = boardRepository;
        this.userRepository = userRepository;
        this.onboardingService = onboardingService;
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
     * Lists the active tasks of the user's active boards (legacy endpoint).
     */
    @Transactional(readOnly = true)
    public List<TaskDTO> getAllTasks(Long userId) {
        return taskRepository.findAllByBoardUserIdAndBoardDeletedAtIsNullAndDeletedAtIsNull(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Retrieves a task of one of the user's boards (legacy endpoint).
     *
     * @throws ResourceNotFoundException if the task does not exist or belongs to another user
     */
    @Transactional(readOnly = true)
    public TaskDTO getTaskById(Long id, Long userId) {
        return toDTO(findOwnedTask(id, userId));
    }

    /**
     * Creates a task in the backlog of the user's default board (oldest active board),
     * recreating the onboarding board when the user has none (legacy endpoint).
     */
    @Transactional
    public TaskDTO createTask(TaskDTO taskDTO, Long userId) {
        Board board = boardRepository.findFirstByUserIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
                    return onboardingService.createInitialBoardForUser(user);
                });

        Integer maxPosition = taskRepository.findMaxPositionByBoardIdAndStatus(board.getId(), TaskStatus.BACKLOG);
        Task task = new Task(board, taskDTO.title(), taskDTO.description(), TaskStatus.BACKLOG,
                TaskPriority.MEDIUM, maxPosition != null ? maxPosition + 1 : 0);
        task.setCompleted(taskDTO.completed());

        return toDTO(taskRepository.save(task));
    }

    /**
     * Updates a task of one of the user's boards (legacy endpoint).
     */
    @Transactional
    public TaskDTO updateTask(Long id, TaskDTO taskDTO, Long userId) {
        Task task = findOwnedTask(id, userId);

        task.setTitle(taskDTO.title());
        task.setDescription(taskDTO.description());
        task.setCompleted(taskDTO.completed());

        return toDTO(taskRepository.save(task));
    }

    /**
     * Logically deletes a task of one of the user's boards, closing the position gap (legacy endpoint).
     */
    @Transactional
    public void deleteTask(Long id, Long userId) {
        Task task = findOwnedTask(id, userId);
        Long boardId = task.getBoard().getId();
        TaskStatus columnStatus = task.getStatus();
        int deletedPosition = task.getPosition();

        task.markDeleted();
        taskRepository.saveAndFlush(task);
        taskRepository.decrementPositionsAfter(boardId, columnStatus, deletedPosition, LocalDateTime.now());
    }

    /**
     * Toggles the completion flag of a task of one of the user's boards (legacy endpoint).
     */
    @Transactional
    public TaskDTO toggleTaskCompletion(Long id, Long userId) {
        Task task = findOwnedTask(id, userId);
        task.setCompleted(!task.isCompleted());
        return toDTO(taskRepository.save(task));
    }

    private Task findOwnedTask(Long id, Long userId) {
        return taskRepository.findByIdAndBoardUserIdAndBoardDeletedAtIsNullAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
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
