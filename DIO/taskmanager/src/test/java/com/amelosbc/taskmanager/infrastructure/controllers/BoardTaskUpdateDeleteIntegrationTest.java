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

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoardTaskUpdateDeleteIntegrationTest {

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
    @DisplayName("IT-U01: Deve atualizar título, descrição, prioridade e data limite mantendo status e posição")
    void shouldUpdateTaskMetadataWithoutChangingStatusOrPosition() throws Exception {
        Task task = taskRepository.save(new Task(
                aliceBoard,
                "Título Original",
                "Descrição Original",
                TaskStatus.IN_PROGRESS,
                TaskPriority.LOW,
                1,
                LocalDate.of(2026, 11, 15)
        ));

        String payload = """
                {
                  "title": "Título Atualizado",
                  "description": "Descrição Atualizada em Markdown",
                  "priority": "URGENT",
                  "dueDate": "2026-12-20"
                }
                """;

        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(task.getId()))
                .andExpect(jsonPath("$.boardId").value(aliceBoard.getId()))
                .andExpect(jsonPath("$.title").value("Título Atualizado"))
                .andExpect(jsonPath("$.description").value("Descrição Atualizada em Markdown"))
                .andExpect(jsonPath("$.priority").value("URGENT"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-20"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.position").value(1));

        Task updated = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("Título Atualizado");
        assertThat(updated.getDescription()).isEqualTo("Descrição Atualizada em Markdown");
        assertThat(updated.getPriority()).isEqualTo(TaskPriority.URGENT);
        assertThat(updated.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(updated.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(updated.getPosition()).isEqualTo(1);
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(updated.getCreatedAt());
    }

    @Test
    @DisplayName("IT-U02: Deve limpar description e dueDate quando null e preservar priority quando omitida/null")
    void shouldClearNullableFieldsAndPreservePriorityWhenNull() throws Exception {
        Task task = taskRepository.save(new Task(
                aliceBoard,
                "Tarefa com prazo",
                "Descrição preenchida",
                TaskStatus.TO_DO,
                TaskPriority.HIGH,
                0,
                LocalDate.of(2026, 12, 15)
        ));

        String payload = """
                {
                  "title": "Tarefa sem prazo",
                  "description": null,
                  "priority": null,
                  "dueDate": null
                }
                """;

        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tarefa sem prazo"))
                .andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.dueDate").value(nullValue()))
                .andExpect(jsonPath("$.priority").value("HIGH"));

        Task updated = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(updated.getDescription()).isNull();
        assertThat(updated.getDueDate()).isNull();
        assertThat(updated.getPriority()).isEqualTo(TaskPriority.HIGH);
    }

    @Test
    @DisplayName("IT-U03: Deve retornar 400 Bad Request para título em branco ou maior que 200 caracteres")
    void shouldReturn400WhenTitleIsBlankOrExceedsMaxLength() throws Exception {
        Task task = taskRepository.save(new Task(
                aliceBoard,
                "Título Intacto",
                "Desc",
                TaskStatus.TO_DO,
                TaskPriority.MEDIUM,
                0
        ));

        String blankPayload = """
                {
                  "title": "   ",
                  "description": "Tentativa"
                }
                """;

        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(blankPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());

        String tooLongPayload = String.format("{\"title\":\"%s\"}", "A".repeat(201));

        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), task.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooLongPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());

        Task unchanged = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(unchanged.getTitle()).isEqualTo("Título Intacto");
    }

    @Test
    @DisplayName("IT-U04: Deve retornar 404 Not Found ao tentar editar tarefa com soft delete")
    void shouldReturn404WhenUpdatingSoftDeletedTask() throws Exception {
        Task deletedTask = new Task(aliceBoard, "Deletada", null, TaskStatus.TO_DO, TaskPriority.LOW, 0);
        deletedTask.markDeleted();
        deletedTask = taskRepository.save(deletedTask);

        String payload = """
                {
                  "title": "Tentativa Edição"
                }
                """;

        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), deletedTask.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("IT-U05: Deve retornar 404 Not Found para cross-board ou tentativa de outro usuário (Bob)")
    void shouldReturn404OnCrossBoardOrTenantViolationInUpdate() throws Exception {
        Task aliceTask = taskRepository.save(new Task(aliceBoard, "Alice Task", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 0));
        Task bobTask = taskRepository.save(new Task(bobBoard, "Bob Task", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));

        String payload = """
                {
                  "title": "Alteração Indevida"
                }
                """;

        // Cross-board (tarefa do Bob acessada via quadro da Alice)
        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), bobTask.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotFound());

        // Outro usuário (Bob tentando editar tarefa no quadro da Alice)
        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), aliceTask.getId())
                        .header("X-Mock-User", "clerk_bob")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotFound());

        assertThat(taskRepository.findById(aliceTask.getId()).orElseThrow().getTitle()).isEqualTo("Alice Task");
        assertThat(taskRepository.findById(bobTask.getId()).orElseThrow().getTitle()).isEqualTo("Bob Task");
    }

    @Test
    @DisplayName("IT-D01: Deve realizar soft delete da primeira tarefa (pos=0) e decrementar posições subsequentes")
    void shouldSoftDeleteFirstTaskAndClosePositionGap() throws Exception {
        Task t0 = taskRepository.save(new Task(aliceBoard, "T0", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        Task t1 = taskRepository.save(new Task(aliceBoard, "T1", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1));
        Task t2 = taskRepository.save(new Task(aliceBoard, "T2", null, TaskStatus.TO_DO, TaskPriority.HIGH, 2));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t0.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        Task deletedT0 = taskRepository.findById(t0.getId()).orElseThrow();
        assertThat(deletedT0.getDeletedAt()).isNotNull();

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(2)))
                .andExpect(jsonPath("$.columns.TO_DO[0].id").value(t1.getId()))
                .andExpect(jsonPath("$.columns.TO_DO[0].position").value(0))
                .andExpect(jsonPath("$.columns.TO_DO[1].id").value(t2.getId()))
                .andExpect(jsonPath("$.columns.TO_DO[1].position").value(1));
    }

    @Test
    @DisplayName("IT-D02: Deve realizar soft delete de tarefa intermediária (pos=1) e manter registro no banco")
    void shouldSoftDeleteMiddleTaskAndCloseGap() throws Exception {
        Task t0 = taskRepository.save(new Task(aliceBoard, "T0", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        Task t1 = taskRepository.save(new Task(aliceBoard, "T1", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1));
        Task t2 = taskRepository.save(new Task(aliceBoard, "T2", null, TaskStatus.TO_DO, TaskPriority.HIGH, 2));
        Task t3 = taskRepository.save(new Task(aliceBoard, "T3", null, TaskStatus.TO_DO, TaskPriority.URGENT, 3));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t1.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        Task deletedT1 = taskRepository.findById(t1.getId()).orElseThrow();
        assertThat(deletedT1.getDeletedAt()).isNotNull();

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(3)))
                .andExpect(jsonPath("$.columns.TO_DO[0].id").value(t0.getId()))
                .andExpect(jsonPath("$.columns.TO_DO[0].position").value(0))
                .andExpect(jsonPath("$.columns.TO_DO[1].id").value(t2.getId()))
                .andExpect(jsonPath("$.columns.TO_DO[1].position").value(1))
                .andExpect(jsonPath("$.columns.TO_DO[2].id").value(t3.getId()))
                .andExpect(jsonPath("$.columns.TO_DO[2].position").value(2));
    }

    @Test
    @DisplayName("IT-D03: Deve realizar soft delete da última tarefa (pos=max) sem alterar tarefas anteriores")
    void shouldSoftDeleteLastTaskWithoutAffectingPreviousTasks() throws Exception {
        Task t0 = taskRepository.save(new Task(aliceBoard, "T0", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        Task t1 = taskRepository.save(new Task(aliceBoard, "T1", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1));
        Task t2 = taskRepository.save(new Task(aliceBoard, "T2", null, TaskStatus.TO_DO, TaskPriority.HIGH, 2));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t2.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        assertThat(taskRepository.findById(t2.getId()).orElseThrow().getDeletedAt()).isNotNull();

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(2)))
                .andExpect(jsonPath("$.columns.TO_DO[0].id").value(t0.getId()))
                .andExpect(jsonPath("$.columns.TO_DO[0].position").value(0))
                .andExpect(jsonPath("$.columns.TO_DO[1].id").value(t1.getId()))
                .andExpect(jsonPath("$.columns.TO_DO[1].position").value(1));
    }

    @Test
    @DisplayName("IT-D04: Soft delete não deve afetar posições de outras colunas nem de outros quadros")
    void shouldNotAffectOtherColumnsOrOtherBoardsOnSoftDelete() throws Exception {
        Task a = taskRepository.save(new Task(aliceBoard, "A", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        Task b = taskRepository.save(new Task(aliceBoard, "B", null, TaskStatus.TO_DO, TaskPriority.LOW, 1));
        Task c = taskRepository.save(new Task(aliceBoard, "C", null, TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, 0));
        Task d = taskRepository.save(new Task(aliceBoard, "D", null, TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, 1));

        Board aliceSecondBoard = boardRepository.save(new Board(alice, "Segundo Quadro", "Outro quadro"));
        Task e = taskRepository.save(new Task(aliceSecondBoard, "E", null, TaskStatus.TO_DO, TaskPriority.HIGH, 0));
        Task f = taskRepository.save(new Task(aliceSecondBoard, "F", null, TaskStatus.TO_DO, TaskPriority.HIGH, 1));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), a.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        assertThat(taskRepository.findById(b.getId()).orElseThrow().getPosition()).isEqualTo(0);
        assertThat(taskRepository.findById(c.getId()).orElseThrow().getPosition()).isEqualTo(0);
        assertThat(taskRepository.findById(d.getId()).orElseThrow().getPosition()).isEqualTo(1);
        assertThat(taskRepository.findById(e.getId()).orElseThrow().getPosition()).isEqualTo(0);
        assertThat(taskRepository.findById(f.getId()).orElseThrow().getPosition()).isEqualTo(1);
    }

    @Test
    @DisplayName("IT-D05: Criação após soft delete deve atribuir posição contígua ignorando deletadas")
    void shouldAssignContiguousPositionWhenCreatingTaskAfterSoftDelete() throws Exception {
        taskRepository.save(new Task(aliceBoard, "T0", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        Task t1 = taskRepository.save(new Task(aliceBoard, "T1", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1));
        taskRepository.save(new Task(aliceBoard, "T2", null, TaskStatus.TO_DO, TaskPriority.HIGH, 2));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t1.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        String newPayload = """
                {
                  "title": "Nova Tarefa",
                  "status": "TO_DO",
                  "priority": "MEDIUM"
                }
                """;

        mockMvc.perform(post("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(2));
    }

    @Test
    @DisplayName("IT-D06: Contagens e listagens filtradas devem ignorar tarefas com soft delete")
    void shouldIgnoreSoftDeletedTasksInCountsAndFilteredListings() throws Exception {
        taskRepository.save(new Task(aliceBoard, "Ativa 1", null, TaskStatus.TO_DO, TaskPriority.HIGH, 0));
        Task toDelete = taskRepository.save(new Task(aliceBoard, "Será Deletada", null, TaskStatus.TO_DO, TaskPriority.HIGH, 1));
        taskRepository.save(new Task(aliceBoard, "Ativa 2", null, TaskStatus.TO_DO, TaskPriority.HIGH, 2));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), toDelete.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/boards/{boardId}/tasks", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .param("status", "TO_DO")
                        .param("priority", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        assertThat(taskRepository.countByBoardIdAndStatusAndDeletedAtIsNull(aliceBoard.getId(), TaskStatus.TO_DO)).isEqualTo(2L);
        assertThat(taskRepository.countByBoardIdAndDeletedAtIsNull(aliceBoard.getId())).isEqualTo(2L);
    }

    @Test
    @DisplayName("IT-D07: GET, PUT e segundo DELETE após soft delete devem retornar 404 sem redecrementar posições")
    void shouldReturn404OnDirectAccessAfterSoftDeleteAndPreventDoubleDecrement() throws Exception {
        Task t0 = taskRepository.save(new Task(aliceBoard, "T0", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        Task t1 = taskRepository.save(new Task(aliceBoard, "T1", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1));
        Task t2 = taskRepository.save(new Task(aliceBoard, "T2", null, TaskStatus.TO_DO, TaskPriority.HIGH, 2));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t1.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        assertThat(taskRepository.findById(t2.getId()).orElseThrow().getPosition()).isEqualTo(1);

        // GET direto após soft delete -> 404
        mockMvc.perform(get("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t1.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNotFound());

        // PUT direto após soft delete -> 404
        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t1.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Reativar?\"}"))
                .andExpect(status().isNotFound());

        // Segundo DELETE (double delete) -> 404 e T2 permanece na posição 1
        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), t1.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNotFound());

        assertThat(taskRepository.findById(t0.getId()).orElseThrow().getPosition()).isEqualTo(0);
        assertThat(taskRepository.findById(t2.getId()).orElseThrow().getPosition()).isEqualTo(1);
    }

    @Test
    @DisplayName("IT-D08: Deve garantir isolamento tenant no DELETE (Bob não pode deletar tarefa da Alice)")
    void shouldEnforceTenantIsolationOnDelete() throws Exception {
        Task aliceTask0 = taskRepository.save(new Task(aliceBoard, "Alice 0", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));
        Task aliceTask1 = taskRepository.save(new Task(aliceBoard, "Alice 1", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 1));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), aliceTask0.getId())
                        .header("X-Mock-User", "clerk_bob"))
                .andExpect(status().isNotFound());

        Task untouched0 = taskRepository.findById(aliceTask0.getId()).orElseThrow();
        Task untouched1 = taskRepository.findById(aliceTask1.getId()).orElseThrow();
        assertThat(untouched0.getDeletedAt()).isNull();
        assertThat(untouched0.getPosition()).isEqualTo(0);
        assertThat(untouched1.getPosition()).isEqualTo(1);
    }

    @Test
    @DisplayName("IT-D09: Deve retornar 401 Unauthorized para PUT e DELETE sem autenticação")
    void shouldReturn401WhenUnauthenticatedOnPutAndDelete() throws Exception {
        Task task = taskRepository.save(new Task(aliceBoard, "Privada", null, TaskStatus.TO_DO, TaskPriority.MEDIUM, 0));

        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Sem auth\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", aliceBoard.getId(), task.getId()))
                .andExpect(status().isUnauthorized());
    }
}
