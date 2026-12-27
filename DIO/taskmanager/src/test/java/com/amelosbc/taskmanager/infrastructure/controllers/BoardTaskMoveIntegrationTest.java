package com.amelosbc.taskmanager.infrastructure.controllers;

import com.amelosbc.taskmanager.domain.Board;
import com.amelosbc.taskmanager.domain.BoardRepository;
import com.amelosbc.taskmanager.domain.Task;
import com.amelosbc.taskmanager.domain.TaskPriority;
import com.amelosbc.taskmanager.domain.TaskRepository;
import com.amelosbc.taskmanager.domain.TaskStatus;
import com.amelosbc.taskmanager.domain.User;
import com.amelosbc.taskmanager.domain.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoardTaskMoveIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private TaskRepository taskRepository;

    private User alice;
    private User bob;
    private Board aliceBoard;
    private Board bobBoard;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        alice = userRepository.save(new User("clerk_alice", "alice@example.com", "Alice"));
        bob = userRepository.save(new User("clerk_bob", "bob@example.com", "Bob"));

        aliceBoard = boardRepository.save(new Board(alice, "Quadro da Alice", "Quadro privado da Alice"));
        bobBoard = boardRepository.save(new Board(bob, "Quadro do Bob", "Quadro privado do Bob"));
    }

    private Task saveTask(Board board, String title, TaskStatus status, int position) {
        return taskRepository.save(new Task(board, title, null, status, TaskPriority.MEDIUM, position));
    }

    private void moveTask(Long boardId, Long taskId, String body) throws Exception {
        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", boardId, taskId)
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("IT-M01: Deve mover tarefa para cima (fim -> início) dentro da mesma coluna")
    void shouldMoveTaskUpToStartOfSameColumn() throws Exception {
        Task a = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        Task b = saveTask(aliceBoard, "B", TaskStatus.TO_DO, 1);
        Task c = saveTask(aliceBoard, "C", TaskStatus.TO_DO, 2);
        Task d = saveTask(aliceBoard, "D", TaskStatus.TO_DO, 3);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), d.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "TO_DO",
                                  "newPosition": 0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(d.getId()))
                .andExpect(jsonPath("$.status").value("TO_DO"))
                .andExpect(jsonPath("$.position").value(0));

        List<Task> ordered = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.TO_DO);
        assertThat(ordered).extracting(Task::getTitle).containsExactly("D", "A", "B", "C");
        assertThat(ordered).extracting(Task::getPosition).containsExactly(0, 1, 2, 3);
    }

    @Test
    @DisplayName("IT-M02: Deve mover tarefa para cima (meio -> meio) omitindo newStatus")
    void shouldMoveTaskUpMiddleToMiddleWithNullNewStatus() throws Exception {
        saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        saveTask(aliceBoard, "B", TaskStatus.TO_DO, 1);
        saveTask(aliceBoard, "C", TaskStatus.TO_DO, 2);
        Task d = saveTask(aliceBoard, "D", TaskStatus.TO_DO, 3);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), d.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newPosition": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TO_DO"))
                .andExpect(jsonPath("$.position").value(1));

        List<Task> ordered = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.TO_DO);
        assertThat(ordered).extracting(Task::getTitle).containsExactly("A", "D", "B", "C");
        assertThat(ordered).extracting(Task::getPosition).containsExactly(0, 1, 2, 3);
    }

    @Test
    @DisplayName("IT-M03: Deve mover tarefa para baixo (início -> meio) dentro da mesma coluna")
    void shouldMoveTaskDownStartToMiddle() throws Exception {
        Task a = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        saveTask(aliceBoard, "B", TaskStatus.TO_DO, 1);
        saveTask(aliceBoard, "C", TaskStatus.TO_DO, 2);
        saveTask(aliceBoard, "D", TaskStatus.TO_DO, 3);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), a.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "TO_DO",
                                  "newPosition": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(2));

        List<Task> ordered = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.TO_DO);
        assertThat(ordered).extracting(Task::getTitle).containsExactly("B", "C", "A", "D");
        assertThat(ordered).extracting(Task::getPosition).containsExactly(0, 1, 2, 3);
    }

    @Test
    @DisplayName("IT-M04: Deve mover tarefa para baixo com clamping quando newPosition exceder tamanho da coluna")
    void shouldMoveTaskDownWithClampingToEndOfColumn() throws Exception {
        Task a = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        saveTask(aliceBoard, "B", TaskStatus.TO_DO, 1);
        saveTask(aliceBoard, "C", TaskStatus.TO_DO, 2);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), a.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "TO_DO",
                                  "newPosition": 50
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(2));

        List<Task> ordered = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.TO_DO);
        assertThat(ordered).extracting(Task::getTitle).containsExactly("B", "C", "A");
        assertThat(ordered).extracting(Task::getPosition).containsExactly(0, 1, 2);
    }

    @Test
    @DisplayName("IT-M05: Deve mover tarefa entre colunas (meio -> meio) fechando lacuna na origem e abrindo espaço no destino")
    void shouldMoveTaskBetweenColumnsMiddleToMiddle() throws Exception {
        saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        Task b = saveTask(aliceBoard, "B", TaskStatus.TO_DO, 1);
        saveTask(aliceBoard, "C", TaskStatus.TO_DO, 2);
        saveTask(aliceBoard, "X", TaskStatus.IN_PROGRESS, 0);
        saveTask(aliceBoard, "Y", TaskStatus.IN_PROGRESS, 1);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), b.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "IN_PROGRESS",
                                  "newPosition": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.position").value(1));

        List<Task> todo = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.TO_DO);
        List<Task> inProgress = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.IN_PROGRESS);

        assertThat(todo).extracting(Task::getTitle).containsExactly("A", "C");
        assertThat(todo).extracting(Task::getPosition).containsExactly(0, 1);
        assertThat(inProgress).extracting(Task::getTitle).containsExactly("X", "B", "Y");
        assertThat(inProgress).extracting(Task::getPosition).containsExactly(0, 1, 2);
    }

    @Test
    @DisplayName("IT-M06: Deve mover tarefa entre colunas para o final da coluna destino")
    void shouldMoveTaskBetweenColumnsToEndOfDestination() throws Exception {
        Task a = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        saveTask(aliceBoard, "B", TaskStatus.TO_DO, 1);
        saveTask(aliceBoard, "X", TaskStatus.IN_PROGRESS, 0);
        saveTask(aliceBoard, "Y", TaskStatus.IN_PROGRESS, 1);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), a.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "IN_PROGRESS",
                                  "newPosition": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.position").value(2));

        List<Task> todo = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.TO_DO);
        List<Task> inProgress = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.IN_PROGRESS);

        assertThat(todo).extracting(Task::getTitle).containsExactly("B");
        assertThat(todo).extracting(Task::getPosition).containsExactly(0);
        assertThat(inProgress).extracting(Task::getTitle).containsExactly("X", "Y", "A");
        assertThat(inProgress).extracting(Task::getPosition).containsExactly(0, 1, 2);
    }

    @Test
    @DisplayName("IT-M07: Deve fazer clamping para 0 ao mover para coluna vazia e sincronizar completed com DONE")
    void shouldClampToZeroInEmptyColumnAndSyncCompletedFlag() throws Exception {
        Task a = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), a.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "DONE",
                                  "newPosition": 10
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.position").value(0));

        Task inDone = taskRepository.findById(a.getId()).orElseThrow();
        assertThat(inDone.isCompleted()).isTrue();
        assertThat(taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.TO_DO)).isEmpty();

        moveTask(aliceBoard.getId(), a.getId(), """
                {
                  "newStatus": "TO_DO",
                  "newPosition": 0
                }
                """);

        Task backInTodo = taskRepository.findById(a.getId()).orElseThrow();
        assertThat(backInTodo.getStatus()).isEqualTo(TaskStatus.TO_DO);
        assertThat(backInTodo.isCompleted()).isFalse();
    }

    @Test
    @DisplayName("IT-M08: Tarefas com soft delete não devem ser deslocadas nem contadas nos limites")
    void shouldIgnoreSoftDeletedTasksDuringShiftsAndBounds() throws Exception {
        saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        Task deletedInTodo = new Task(aliceBoard, "Del", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1);
        deletedInTodo.setDeletedAt(LocalDateTime.now());
        deletedInTodo = taskRepository.save(deletedInTodo);
        Task b = saveTask(aliceBoard, "B", TaskStatus.TO_DO, 1);

        Task deletedInDone = new Task(aliceBoard, "Z", null, TaskStatus.DONE, TaskPriority.MEDIUM, 0);
        deletedInDone.setDeletedAt(LocalDateTime.now());
        deletedInDone = taskRepository.save(deletedInDone);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), b.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "DONE",
                                  "newPosition": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.position").value(0));

        Task reloadedDelTodo = taskRepository.findById(deletedInTodo.getId()).orElseThrow();
        Task reloadedDelDone = taskRepository.findById(deletedInDone.getId()).orElseThrow();
        assertThat(reloadedDelTodo.getPosition()).isEqualTo(1);
        assertThat(reloadedDelTodo.getDeletedAt()).isNotNull();
        assertThat(reloadedDelDone.getPosition()).isEqualTo(0);
        assertThat(reloadedDelDone.getDeletedAt()).isNotNull();
    }

    @Test
    @DisplayName("IT-M09: Sequência de múltiplos moves deve manter invariante densa 0..N-1 na visão Kanban")
    void shouldMaintainDensePositionInvariantAcrossMultipleChainedMoves() throws Exception {
        Task t0 = saveTask(aliceBoard, "T0", TaskStatus.TO_DO, 0);
        Task t1 = saveTask(aliceBoard, "T1", TaskStatus.TO_DO, 1);
        Task t2 = saveTask(aliceBoard, "T2", TaskStatus.TO_DO, 2);
        Task t3 = saveTask(aliceBoard, "T3", TaskStatus.TO_DO, 3);

        // 1. Move T1 -> IN_PROGRESS(0) => TO_DO=[T0(0), T2(1), T3(2)], IN_PROGRESS=[T1(0)]
        moveTask(aliceBoard.getId(), t1.getId(), """
                {"newStatus": "IN_PROGRESS", "newPosition": 0}
                """);
        // 2. Move T3 -> IN_PROGRESS(0) => TO_DO=[T0(0), T2(1)], IN_PROGRESS=[T3(0), T1(1)]
        moveTask(aliceBoard.getId(), t3.getId(), """
                {"newStatus": "IN_PROGRESS", "newPosition": 0}
                """);
        // 3. Move T0 -> DONE(0) => TO_DO=[T2(0)], IN_PROGRESS=[T3(0), T1(1)], DONE=[T0(0)]
        moveTask(aliceBoard.getId(), t0.getId(), """
                {"newStatus": "DONE", "newPosition": 0}
                """);
        // 4. Move T1 -> IN_PROGRESS(0) => IN_PROGRESS=[T1(0), T3(1)]
        moveTask(aliceBoard.getId(), t1.getId(), """
                {"newPosition": 0}
                """);

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(1)))
                .andExpect(jsonPath("$.columns.TO_DO[0].title").value("T2"))
                .andExpect(jsonPath("$.columns.TO_DO[0].position").value(0))
                .andExpect(jsonPath("$.columns.IN_PROGRESS", hasSize(2)))
                .andExpect(jsonPath("$.columns.IN_PROGRESS[0].title").value("T1"))
                .andExpect(jsonPath("$.columns.IN_PROGRESS[0].position").value(0))
                .andExpect(jsonPath("$.columns.IN_PROGRESS[1].title").value("T3"))
                .andExpect(jsonPath("$.columns.IN_PROGRESS[1].position").value(1))
                .andExpect(jsonPath("$.columns.IN_REVIEW", hasSize(0)))
                .andExpect(jsonPath("$.columns.DONE", hasSize(1)))
                .andExpect(jsonPath("$.columns.DONE[0].title").value("T0"))
                .andExpect(jsonPath("$.columns.DONE[0].position").value(0));

        assertThat(t2.getId()).isNotNull();
    }

    @Test
    @DisplayName("IT-M10: Deve retornar 400 quando newPosition for negativo ou ausente")
    void shouldReturn400WhenNewPositionIsNegativeOrNull() throws Exception {
        Task task = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "TO_DO",
                                  "newPosition": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPosition").exists());

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPosition").exists());
    }

    @Test
    @DisplayName("IT-M11: Deve retornar 400 quando newStatus for enum inválido ou path parameter for inválido")
    void shouldReturn400WhenNewStatusInvalidOrTypeMismatch() throws Exception {
        Task task = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "ARCHIVED",
                                  "newPosition": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(patch("/api/boards/abc/tasks/{taskId}/move", task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newPosition": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("IT-M12: Deve retornar 404 para outro tenant, quadro errado ou tarefa com soft delete")
    void shouldReturn404ForCrossTenantCrossBoardOrSoftDeletedTask() throws Exception {
        Task activeTask = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);
        Task deletedTask = new Task(aliceBoard, "Deleted", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1);
        deletedTask.setDeletedAt(LocalDateTime.now());
        deletedTask = taskRepository.save(deletedTask);

        // Outro tenant (Bob tentando mover tarefa da Alice)
        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), activeTask.getId())
                        .header("X-Mock-User", "clerk_bob")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "DONE",
                                  "newPosition": 0
                                }
                                """))
                .andExpect(status().isNotFound());

        // Tarefa da Alice tentando mover via board do Bob (por Bob)
        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", bobBoard.getId(), activeTask.getId())
                        .header("X-Mock-User", "clerk_bob")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "DONE",
                                  "newPosition": 0
                                }
                                """))
                .andExpect(status().isNotFound());

        // Tarefa já deletada
        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), deletedTask.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "DONE",
                                  "newPosition": 0
                                }
                                """))
                .andExpect(status().isNotFound());

        Task reloaded = taskRepository.findById(activeTask.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(TaskStatus.TO_DO);
        assertThat(reloaded.getPosition()).isEqualTo(0);
    }

    @Test
    @DisplayName("IT-M13: Deve retornar 401 quando requisição não estiver autenticada")
    void shouldReturn401WhenUnauthenticated() throws Exception {
        Task task = saveTask(aliceBoard, "A", TaskStatus.TO_DO, 0);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newStatus": "IN_PROGRESS",
                                  "newPosition": 0
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    private String moveBody(String status, Integer position) {
        List<String> fields = new java.util.ArrayList<>();
        if (status != null) {
            fields.add("\"newStatus\": \"" + status + "\"");
        }
        if (position != null) {
            fields.add("\"newPosition\": " + position);
        }
        return "{" + String.join(",", fields) + "}";
    }

    private List<Task> ordered(Board board, TaskStatus status) {
        return taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(board.getId(), status);
    }

    @Test
    @DisplayName("IT-M14: Backlog -> meio de coluna desloca destino e fecha lacuna no backlog")
    void shouldMoveFromBacklogToMiddleOfColumn() throws Exception {
        saveTask(aliceBoard, "T0", TaskStatus.TO_DO, 0);
        saveTask(aliceBoard, "T1", TaskStatus.TO_DO, 1);
        saveTask(aliceBoard, "B0", TaskStatus.BACKLOG, 0);
        Task b1 = saveTask(aliceBoard, "B1", TaskStatus.BACKLOG, 1);
        saveTask(aliceBoard, "B2", TaskStatus.BACKLOG, 2);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), b1.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(moveBody("TO_DO", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TO_DO"))
                .andExpect(jsonPath("$.position").value(1));

        assertThat(ordered(aliceBoard, TaskStatus.TO_DO)).extracting(Task::getTitle).containsExactly("T0", "B1", "T1");
        assertThat(ordered(aliceBoard, TaskStatus.TO_DO)).extracting(Task::getPosition).containsExactly(0, 1, 2);
        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getTitle).containsExactly("B0", "B2");
        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getPosition).containsExactly(0, 1);
    }

    @Test
    @DisplayName("IT-M15: Coluna -> backlog fecha lacuna na origem e insere na posição informada do backlog")
    void shouldMoveFromColumnToBacklogPosition() throws Exception {
        saveTask(aliceBoard, "T0", TaskStatus.IN_PROGRESS, 0);
        Task t1 = saveTask(aliceBoard, "T1", TaskStatus.IN_PROGRESS, 1);
        saveTask(aliceBoard, "T2", TaskStatus.IN_PROGRESS, 2);
        saveTask(aliceBoard, "B0", TaskStatus.BACKLOG, 0);
        saveTask(aliceBoard, "B1", TaskStatus.BACKLOG, 1);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), t1.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(moveBody("BACKLOG", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BACKLOG"))
                .andExpect(jsonPath("$.position").value(1));

        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getTitle).containsExactly("B0", "T1", "B1");
        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getPosition).containsExactly(0, 1, 2);
        assertThat(ordered(aliceBoard, TaskStatus.IN_PROGRESS)).extracting(Task::getTitle).containsExactly("T0", "T2");
        assertThat(ordered(aliceBoard, TaskStatus.IN_PROGRESS)).extracting(Task::getPosition).containsExactly(0, 1);
    }

    @Test
    @DisplayName("IT-M16: Reordenar dentro do backlog (com e sem newStatus) mantém posições densas")
    void shouldReorderWithinBacklog() throws Exception {
        Task b0 = saveTask(aliceBoard, "B0", TaskStatus.BACKLOG, 0);
        saveTask(aliceBoard, "B1", TaskStatus.BACKLOG, 1);
        Task b2 = saveTask(aliceBoard, "B2", TaskStatus.BACKLOG, 2);
        saveTask(aliceBoard, "T0", TaskStatus.TO_DO, 0);

        moveTask(aliceBoard.getId(), b0.getId(), moveBody("BACKLOG", 2));
        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getTitle).containsExactly("B1", "B2", "B0");

        moveTask(aliceBoard.getId(), b2.getId(), moveBody(null, 0));
        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getTitle).containsExactly("B2", "B1", "B0");
        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getPosition).containsExactly(0, 1, 2);
        assertThat(ordered(aliceBoard, TaskStatus.TO_DO)).extracting(Task::getPosition).containsExactly(0);
    }

    @Test
    @DisplayName("IT-M17: Mover de/para BACKLOG sem posição ou com posição inválida retorna 400 e não altera nada")
    void shouldReturn400WhenBacklogMoveHasMissingOrInvalidPosition() throws Exception {
        Task backlogTask = saveTask(aliceBoard, "B0", TaskStatus.BACKLOG, 0);
        Task columnTask = saveTask(aliceBoard, "T0", TaskStatus.TO_DO, 0);

        for (String body : List.of(moveBody("TO_DO", null), moveBody("TO_DO", -1))) {
            mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), backlogTask.getId())
                            .header("X-Mock-User", "clerk_alice")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.newPosition").exists());
        }
        for (String body : List.of(moveBody("BACKLOG", null), moveBody("BACKLOG", -1))) {
            mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), columnTask.getId())
                            .header("X-Mock-User", "clerk_alice")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.newPosition").exists());
        }

        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getTitle).containsExactly("B0");
        assertThat(ordered(aliceBoard, TaskStatus.TO_DO)).extracting(Task::getTitle).containsExactly("T0");
    }

    @Test
    @DisplayName("IT-M18: Posição acima do tamanho da área de destino faz clamping (backlog e coluna)")
    void shouldClampPositionInBacklogAndColumn() throws Exception {
        Task t0 = saveTask(aliceBoard, "T0", TaskStatus.TO_DO, 0);
        saveTask(aliceBoard, "B0", TaskStatus.BACKLOG, 0);
        Task b1 = saveTask(aliceBoard, "B1", TaskStatus.BACKLOG, 1);

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), t0.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(moveBody("BACKLOG", 99)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(2));

        mockMvc.perform(patch("/api/boards/{boardId}/tasks/{taskId}/move", aliceBoard.getId(), b1.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(moveBody("TO_DO", 99)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(0));

        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getTitle).containsExactly("B0", "T0");
        assertThat(ordered(aliceBoard, TaskStatus.BACKLOG)).extracting(Task::getPosition).containsExactly(0, 1);
    }
}
