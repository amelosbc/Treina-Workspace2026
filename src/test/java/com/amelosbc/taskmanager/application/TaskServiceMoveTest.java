package com.amelosbc.taskmanager.application;

import com.amelosbc.taskmanager.application.dto.MoveTaskDTO;
import com.amelosbc.taskmanager.application.dto.TaskDetailResponseDTO;
import com.amelosbc.taskmanager.domain.Board;
import com.amelosbc.taskmanager.domain.BoardRepository;
import com.amelosbc.taskmanager.domain.Task;
import com.amelosbc.taskmanager.domain.TaskPriority;
import com.amelosbc.taskmanager.domain.TaskRepository;
import com.amelosbc.taskmanager.domain.TaskStatus;
import com.amelosbc.taskmanager.domain.User;
import com.amelosbc.taskmanager.domain.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceMoveTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private BoardRepository boardRepository;

    @InjectMocks
    private TaskService taskService;

    private static final Long USER_ID = 1L;
    private static final Long BOARD_ID = 10L;
    private static final Long TASK_ID = 100L;

    private Board board;

    @BeforeEach
    void setUp() {
        User user = new User("clerk_alice", "alice@example.com", "Alice");
        board = new Board(user, "Quadro Teste", "Descrição");
        board.setId(BOARD_ID);
    }

    private Task buildTask(TaskStatus status, int position) {
        Task task = new Task(board, "Tarefa", "Desc", status, TaskPriority.MEDIUM, position);
        task.setId(TASK_ID);
        return task;
    }

    @Test
    @DisplayName("UT-M08a: Deve lançar ResourceNotFoundException quando quadro não existir ou pertencer a outro usuário")
    void shouldThrowNotFoundWhenBoardDoesNotExistOrBelongsToAnotherUser() {
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.IN_PROGRESS, 0), USER_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(taskRepository);
    }

    @Test
    @DisplayName("UT-M08b: Deve lançar ResourceNotFoundException quando tarefa não existir, estiver deletada ou for de outro quadro")
    void shouldThrowNotFoundWhenTaskDoesNotExistInBoard() {
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.IN_PROGRESS, 0), USER_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(taskRepository).findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID);
        verifyNoMoreInteractions(taskRepository);
    }

    @Test
    @DisplayName("UT-M01: Deve retornar DTO inalterado sem escritas quando mover para mesma posição e status (inclusive newStatus nulo)")
    void shouldBeNoOpWhenMovingToSameStatusAndPosition() {
        Task task = buildTask(TaskStatus.TO_DO, 1);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO)).thenReturn(2);

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(null, 1), USER_ID);

        assertThat(result.id()).isEqualTo(TASK_ID);
        assertThat(result.status()).isEqualTo(TaskStatus.TO_DO);
        assertThat(result.position()).isEqualTo(1);

        verify(taskRepository).findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID);
        verify(taskRepository).findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO);
        verifyNoMoreInteractions(taskRepository);
    }

    @Test
    @DisplayName("UT-M02: Clamping intracoluna na última posição deve resultar em no-op sem escritas")
    void shouldBeNoOpWhenClampedPositionEqualsCurrentPosition() {
        Task task = buildTask(TaskStatus.TO_DO, 2);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO)).thenReturn(2);

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.TO_DO, 99), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.TO_DO);
        assertThat(result.position()).isEqualTo(2);

        verify(taskRepository).findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID);
        verify(taskRepository).findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO);
        verifyNoMoreInteractions(taskRepository);
    }

    @Test
    @DisplayName("UT-M03: Intracoluna subindo (newPos < oldPos) deve incrementar intervalo [targetPos, oldPos - 1] e salvar")
    void shouldShiftUpIntracolumnWhenTargetPositionLessThanOldPosition() {
        Task task = buildTask(TaskStatus.TO_DO, 3);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO)).thenReturn(3);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(null, 1), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.TO_DO);
        assertThat(result.position()).isEqualTo(1);

        verify(taskRepository).incrementPositionsInRange(eq(BOARD_ID), eq(TaskStatus.TO_DO), eq(1), eq(3), any(LocalDateTime.class));
        verify(taskRepository, times(2)).findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID);
        verify(taskRepository).saveAndFlush(task);
    }

    @Test
    @DisplayName("UT-M04: Intracoluna descendo (newPos > oldPos) deve decrementar intervalo [oldPos + 1, targetPos] e salvar")
    void shouldShiftDownIntracolumnWhenTargetPositionGreaterThanOldPosition() {
        Task task = buildTask(TaskStatus.TO_DO, 0);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO)).thenReturn(3);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.TO_DO, 2), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.TO_DO);
        assertThat(result.position()).isEqualTo(2);

        verify(taskRepository).decrementPositionsInRange(eq(BOARD_ID), eq(TaskStatus.TO_DO), eq(0), eq(2), any(LocalDateTime.class));
        verify(taskRepository, times(2)).findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID);
        verify(taskRepository).saveAndFlush(task);
    }

    @Test
    @DisplayName("UT-M05: Intercoluna para coluna vazia com posição alta deve fazer clamping para 0")
    void shouldClampToZeroWhenMovingToEmptyDestinationColumn() {
        Task task = buildTask(TaskStatus.TO_DO, 1);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.IN_REVIEW)).thenReturn(null);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.IN_REVIEW, 5), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.IN_REVIEW);
        assertThat(result.position()).isEqualTo(0);

        verify(taskRepository).decrementPositionsAfter(eq(BOARD_ID), eq(TaskStatus.TO_DO), eq(1), any(LocalDateTime.class));
        verify(taskRepository).incrementPositionsFrom(eq(BOARD_ID), eq(TaskStatus.IN_REVIEW), eq(0), any(LocalDateTime.class));
        verify(taskRepository).saveAndFlush(task);
    }

    @Test
    @DisplayName("UT-M06: Intercoluna para meio de coluna populada deve fechar lacuna na origem e abrir espaço no destino")
    void shouldCloseSourceGapAndOpenDestinationSpaceOnIntercolumnMove() {
        Task task = buildTask(TaskStatus.TO_DO, 0);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.IN_PROGRESS)).thenReturn(2);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.IN_PROGRESS, 1), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(result.position()).isEqualTo(1);

        verify(taskRepository).decrementPositionsAfter(eq(BOARD_ID), eq(TaskStatus.TO_DO), eq(0), any(LocalDateTime.class));
        verify(taskRepository).incrementPositionsFrom(eq(BOARD_ID), eq(TaskStatus.IN_PROGRESS), eq(1), any(LocalDateTime.class));
        verify(taskRepository).saveAndFlush(task);
    }

    @Test
    @DisplayName("UT-M07: Deve sincronizar Task.completed ao mover para DONE e ao sair de DONE")
    void shouldSynchronizeCompletedFlagWhenMovingToAndFromDone() {
        Task task = buildTask(TaskStatus.IN_PROGRESS, 0);
        assertThat(task.isCompleted()).isFalse();

        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.DONE)).thenReturn(null);
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO)).thenReturn(1);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO movedToDone = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.DONE, 0), USER_ID);
        assertThat(movedToDone.status()).isEqualTo(TaskStatus.DONE);
        assertThat(task.isCompleted()).isTrue();

        TaskDetailResponseDTO movedBackToTodo = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.TO_DO, 0), USER_ID);
        assertThat(movedBackToTodo.status()).isEqualTo(TaskStatus.TO_DO);
        assertThat(task.isCompleted()).isFalse();
    }

    @Test
    @DisplayName("UT-M09: Backlog para meio de coluna deve fechar lacuna no backlog e abrir espaço na coluna destino")
    void shouldMoveFromBacklogToMiddleOfColumn() {
        Task task = buildTask(TaskStatus.BACKLOG, 1);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.TO_DO)).thenReturn(2);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.TO_DO, 1), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.TO_DO);
        assertThat(result.position()).isEqualTo(1);
        verify(taskRepository).decrementPositionsAfter(eq(BOARD_ID), eq(TaskStatus.BACKLOG), eq(1), any(LocalDateTime.class));
        verify(taskRepository).incrementPositionsFrom(eq(BOARD_ID), eq(TaskStatus.TO_DO), eq(1), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("UT-M10: Coluna para backlog deve fechar lacuna na coluna de origem e inserir na posição informada do backlog")
    void shouldMoveFromColumnToBacklogPosition() {
        Task task = buildTask(TaskStatus.DONE, 0);
        task.setCompleted(true);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.BACKLOG)).thenReturn(2);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.BACKLOG, 1), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.BACKLOG);
        assertThat(result.position()).isEqualTo(1);
        assertThat(task.isCompleted()).isFalse();
        verify(taskRepository).decrementPositionsAfter(eq(BOARD_ID), eq(TaskStatus.DONE), eq(0), any(LocalDateTime.class));
        verify(taskRepository).incrementPositionsFrom(eq(BOARD_ID), eq(TaskStatus.BACKLOG), eq(1), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("UT-M11: Reordenar dentro do backlog descendo deve decrementar o intervalo afetado")
    void shouldReorderWithinBacklog() {
        Task task = buildTask(TaskStatus.BACKLOG, 0);
        when(boardRepository.existsByIdAndUserIdAndDeletedAtIsNull(BOARD_ID, USER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndBoardIdAndDeletedAtIsNull(TASK_ID, BOARD_ID)).thenReturn(Optional.of(task));
        when(taskRepository.findMaxPositionByBoardIdAndStatus(BOARD_ID, TaskStatus.BACKLOG)).thenReturn(3);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDetailResponseDTO result = taskService.moveTask(BOARD_ID, TASK_ID, new MoveTaskDTO(TaskStatus.BACKLOG, 2), USER_ID);

        assertThat(result.status()).isEqualTo(TaskStatus.BACKLOG);
        assertThat(result.position()).isEqualTo(2);
        verify(taskRepository).decrementPositionsInRange(eq(BOARD_ID), eq(TaskStatus.BACKLOG), eq(0), eq(2), any(LocalDateTime.class));
    }
}
