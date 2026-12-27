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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoardTaskIntegrationTest {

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

    @Test
    @DisplayName("Deve criar uma tarefa com sucesso atribuindo próxima posição e valores padrão")
    void shouldCreateTaskWithAutoIncrementedPositionAndDefaults() throws Exception {
        String firstPayload = """
                {
                  "title": "Configurar Docker",
                  "description": "Criar Dockerfile otimizado",
                  "status": "TO_DO",
                  "dueDate": "2026-12-01"
                }
                """;

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstPayload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.boardId").value(aliceBoard.getId()))
                .andExpect(jsonPath("$.title").value("Configurar Docker"))
                .andExpect(jsonPath("$.description").value("Criar Dockerfile otimizado"))
                .andExpect(jsonPath("$.status").value("TO_DO"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.position").value(0))
                .andExpect(jsonPath("$.dueDate").value("2026-12-01"));

        String secondPayload = """
                {
                  "title": "Criar docker-compose.yml",
                  "status": "TO_DO",
                  "priority": "HIGH"
                }
                """;

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(1))
                .andExpect(jsonPath("$.status").value("TO_DO"))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    @DisplayName("Deve manter posições independentes para diferentes colunas de status")
    void shouldMaintainIndependentPositionsPerStatusColumn() throws Exception {
        taskRepository.save(new Task(aliceBoard, "T1", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        taskRepository.save(new Task(aliceBoard, "T2", null, TaskStatus.TO_DO, TaskPriority.LOW, 1));

        String payload = """
                {
                  "title": "T3 em progresso",
                  "description": "Detalhes",
                  "status": "IN_PROGRESS",
                  "priority": "HIGH",
                  "dueDate": "2026-12-31"
                }
                """;

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/boards/" + aliceBoard.getId() + "/tasks/\\d+")))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.position").value(0))
                .andExpect(jsonPath("$.dueDate").value("2026-12-31"));
    }

    @Test
    @DisplayName("Deve retornar erro 400 Bad Request ao tentar criar tarefa com título em branco")
    void shouldReturn400WhenTitleIsBlank() throws Exception {
        String invalidPayload = """
                {
                  "title": "   ",
                  "description": "Sem título válido",
                  "status": "TO_DO",
                  "priority": "LOW"
                }
                """;

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Deve retornar a visualização Kanban com todas as 4 colunas e tarefas ordenadas por posição")
    void shouldReturnKanbanViewWithAllColumnsOrderedByPosition() throws Exception {
        taskRepository.save(new Task(aliceBoard, "Task 1", null, TaskStatus.TO_DO, TaskPriority.LOW, 1));
        taskRepository.save(new Task(aliceBoard, "Task 0", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 0));
        taskRepository.save(new Task(aliceBoard, "Em andamento", null, TaskStatus.IN_PROGRESS, TaskPriority.HIGH, 0));

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boardId").value(aliceBoard.getId()))
                .andExpect(jsonPath("$.boardName").value("Quadro da Alice"))
                .andExpect(jsonPath("$.boardDescription").value("Quadro privado da Alice"))
                .andExpect(jsonPath("$.columns.TO_DO").isArray())
                .andExpect(jsonPath("$.columns.IN_PROGRESS").isArray())
                .andExpect(jsonPath("$.columns.IN_REVIEW").isArray())
                .andExpect(jsonPath("$.columns.DONE").isArray())
                .andExpect(jsonPath("$.columns.TO_DO[0].title").value("Task 0"))
                .andExpect(jsonPath("$.columns.TO_DO[0].position").value(0))
                .andExpect(jsonPath("$.columns.TO_DO[1].title").value("Task 1"))
                .andExpect(jsonPath("$.columns.TO_DO[1].position").value(1))
                .andExpect(jsonPath("$.columns.IN_PROGRESS", hasSize(1)))
                .andExpect(jsonPath("$.columns.IN_REVIEW", hasSize(0)))
                .andExpect(jsonPath("$.columns.DONE", hasSize(0)));
    }

    @Test
    @DisplayName("Deve retornar as 4 colunas vazias para um quadro recém-criado sem tarefas")
    void shouldReturnEmptyColumnsWhenBoardHasNoTasks() throws Exception {
        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boardId").value(aliceBoard.getId()))
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(0)))
                .andExpect(jsonPath("$.columns.IN_PROGRESS", hasSize(0)))
                .andExpect(jsonPath("$.columns.IN_REVIEW", hasSize(0)))
                .andExpect(jsonPath("$.columns.DONE", hasSize(0)));
    }

    @Test
    @DisplayName("Não deve retornar tarefas com soft delete na visualização Kanban")
    void shouldNotIncludeSoftDeletedTasksInKanbanView() throws Exception {
        Task activeTask = new Task(aliceBoard, "Ativa", null, TaskStatus.TO_DO, TaskPriority.LOW, 0);
        Task deletedTask = new Task(aliceBoard, "Excluída", null, TaskStatus.TO_DO, TaskPriority.LOW, 1);
        deletedTask.markDeleted();

        taskRepository.saveAll(List.of(activeTask, deletedTask));

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(1)))
                .andExpect(jsonPath("$.columns.TO_DO[0].title").value("Ativa"));
    }

    @Test
    @DisplayName("Deve listar todas as tarefas ativas do quadro e filtrar por status e prioridade")
    void shouldListAndFilterTasksByStatusAndPriority() throws Exception {
        Task deleted = new Task(aliceBoard, "Deletada", null, TaskStatus.TO_DO, TaskPriority.LOW, 1);
        deleted.markDeleted();
        taskRepository.save(new Task(aliceBoard, "T1", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        taskRepository.save(new Task(aliceBoard, "T2", null, TaskStatus.IN_PROGRESS, TaskPriority.HIGH, 0));
        taskRepository.save(new Task(aliceBoard, "T3", null, TaskStatus.IN_PROGRESS, TaskPriority.URGENT, 1));
        taskRepository.save(deleted);

        // Listagem sem filtros (apenas ativas)
        mockMvc.perform(get("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        // Filtro por status
        mockMvc.perform(get("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .param("status", "IN_PROGRESS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[1].status").value("IN_PROGRESS"));

        // Filtro por prioridade
        mockMvc.perform(get("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .param("priority", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("T2"));

        // Filtro combinado status + prioridade
        mockMvc.perform(get("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .param("status", "IN_PROGRESS")
                        .param("priority", "URGENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("T3"));
    }

    @Test
    @DisplayName("Deve retornar detalhes de uma tarefa existente e 404 para tarefa de outro quadro")
    void shouldGetTaskDetailAndReturn404OnCrossBoardMismatch() throws Exception {
        Task aliceTask = taskRepository.save(
                new Task(aliceBoard, "Tarefa da Alice", "Descrição", TaskStatus.TO_DO, TaskPriority.MEDIUM, 0));
        Task bobTask = taskRepository.save(
                new Task(bobBoard, "Tarefa do Bob", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));

        mockMvc.perform(get("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), aliceTask.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceTask.getId()))
                .andExpect(jsonPath("$.boardId").value(aliceBoard.getId()))
                .andExpect(jsonPath("$.title").value("Tarefa da Alice"))
                .andExpect(jsonPath("$.description").value("Descrição"));

        mockMvc.perform(get("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), bobTask.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Deve garantir isolamento: Bob não pode criar, listar ou visualizar tarefas no quadro da Alice (404)")
    void shouldEnforceTenantIsolationBetweenUsers() throws Exception {
        Task aliceTask = taskRepository.save(
                new Task(aliceBoard, "Privada", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 0));

        String payload = """
                {
                  "title": "Tentativa Invasão",
                  "status": "TO_DO",
                  "priority": "HIGH"
                }
                """;

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_bob")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_bob"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_bob"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), aliceTask.getId())
                        .header("X-Mock-User", "clerk_bob"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized para acessos sem cabeçalho de autenticação")
    void shouldReturn401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Sem auth\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/boards/{boardId}/tasks", aliceBoard.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Deve sincronizar completed=true ao criar tarefa com status DONE e validar tamanho máximo do título")
    void shouldSyncCompletedFlagWithDoneStatusAndValidateTitleMaxLength() throws Exception {
        String donePayload = """
                {
                  "title": "Tarefa já concluída",
                  "status": "DONE",
                  "priority": "LOW"
                }
                """;

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(donePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DONE"));

        List<Task> saved = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceBoard.getId(), TaskStatus.DONE);
        assertThat(saved).hasSize(1);
        assertThat(saved.getFirst().isCompleted()).isTrue();

        String longTitle = "A".repeat(201);
        String tooLongPayload = String.format("{\"title\":\"%s\"}", longTitle);
        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooLongPayload))
                .andExpect(status().isBadRequest());
    }
}
