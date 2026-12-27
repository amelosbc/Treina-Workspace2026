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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do endpoint legado {@code /api/tasks} (ticket 05): criação no backlog do quadro padrão,
 * recriação do quadro padrão e isolamento entre usuários.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LegacyTaskEndpointIntegrationTest {

    private static final String BODY = """
            {"title": "Legada", "description": "d", "completed": false}
            """;

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private BoardRepository boardRepository;
    @Autowired private TaskRepository taskRepository;

    private User alice;
    private User bob;
    private Board aliceOldest;
    private Board aliceNewer;
    private Task bobTask;
    private Task aliceTask;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        alice = userRepository.save(new User("clerk_alice", "alice@example.com", "Alice"));
        bob = userRepository.save(new User("clerk_bob", "bob@example.com", "Bob"));

        aliceOldest = new Board(alice, "Antigo", "d");
        aliceOldest.setCreatedAt(LocalDateTime.now().minusDays(2));
        aliceOldest = boardRepository.save(aliceOldest);
        aliceNewer = new Board(alice, "Novo", "d");
        aliceNewer.setCreatedAt(LocalDateTime.now().minusDays(1));
        aliceNewer = boardRepository.save(aliceNewer);
        Board bobBoard = boardRepository.save(new Board(bob, "Do Bob", "d"));

        aliceTask = taskRepository.save(new Task(aliceNewer, "Da Alice", "d", TaskStatus.TO_DO, TaskPriority.MEDIUM, 0));
        bobTask = taskRepository.save(new Task(bobBoard, "Do Bob", "d", TaskStatus.TO_DO, TaskPriority.MEDIUM, 0));
    }

    @Test
    @DisplayName("Criar por /api/tasks coloca a tarefa no backlog do quadro ativo mais antigo")
    void createGoesToBacklogOfOldestActiveBoard() throws Exception {
        mockMvc.perform(post("/api/tasks").header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());

        List<Task> backlog = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceOldest.getId(), TaskStatus.BACKLOG);
        assertThat(backlog).extracting(Task::getTitle).containsExactly("Legada");
    }

    @Test
    @DisplayName("Quadro excluído não é considerado quadro padrão")
    void deletedBoardIsNotDefault() throws Exception {
        aliceOldest.setDeletedAt(LocalDateTime.now());
        boardRepository.save(aliceOldest);

        mockMvc.perform(post("/api/tasks").header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());

        assertThat(taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceNewer.getId(), TaskStatus.BACKLOG)).hasSize(1);
    }

    @Test
    @DisplayName("Sem quadro ativo, recria 'Meu Primeiro Quadro' (com tarefas de onboarding em TO_DO) e cria a tarefa no backlog")
    void recreatesDefaultBoardWhenNoneActive() throws Exception {
        boardRepository.findAllByUserIdAndDeletedAtIsNull(alice.getId()).forEach(b -> {
            b.setDeletedAt(LocalDateTime.now());
            boardRepository.save(b);
        });

        mockMvc.perform(post("/api/tasks").header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());

        List<Board> active = boardRepository.findAllByUserIdAndDeletedAtIsNull(alice.getId());
        assertThat(active).hasSize(1);
        assertThat(active.get(0).getName()).isEqualTo("Meu Primeiro Quadro");
        List<Task> tasks = taskRepository.findAllByBoardIdAndDeletedAtIsNullOrderByPositionAsc(active.get(0).getId());
        assertThat(tasks).extracting(Task::getTitle).contains("Legada", "Bem-vindo ao seu Kanban!");
        assertThat(tasks).filteredOn(t -> t.getTitle().equals("Legada"))
                .extracting(Task::getStatus).containsExactly(TaskStatus.BACKLOG);
        assertThat(tasks).filteredOn(t -> !t.getTitle().equals("Legada"))
                .extracting(Task::getStatus)
                .doesNotContain(TaskStatus.BACKLOG)
                .contains(TaskStatus.TO_DO);
    }

    @Test
    @DisplayName("Listagem retorna somente tarefas ativas dos quadros ativos do próprio usuário")
    void listIsScopedToOwnActiveBoards() throws Exception {
        mockMvc.perform(get("/api/tasks").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Da Alice"));
    }

    @Test
    @DisplayName("Consulta, edição, exclusão e alternância de tarefa de outro usuário retornam 404")
    void otherUsersTaskIs404() throws Exception {
        String url = "/api/tasks/" + bobTask.getId();
        mockMvc.perform(get(url).header("X-Mock-User", "clerk_alice")).andExpect(status().isNotFound());
        mockMvc.perform(put(url).header("X-Mock-User", "clerk_alice")
                .contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isNotFound());
        mockMvc.perform(patch(url + "/toggle").header("X-Mock-User", "clerk_alice")).andExpect(status().isNotFound());
        mockMvc.perform(delete(url).header("X-Mock-User", "clerk_alice")).andExpect(status().isNotFound());

        Task unchanged = taskRepository.findById(bobTask.getId()).orElseThrow();
        assertThat(unchanged.getDeletedAt()).isNull();
        assertThat(unchanged.getTitle()).isEqualTo("Do Bob");
        assertThat(unchanged.isCompleted()).isFalse();
    }

    @Test
    @DisplayName("Tarefa inexistente retorna 404")
    void missingTaskIs404() throws Exception {
        mockMvc.perform(get("/api/tasks/999999").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/tasks/999999").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Consulta, edição, alternância e exclusão lógica da própria tarefa funcionam")
    void ownTaskCrud() throws Exception {
        String url = "/api/tasks/" + aliceTask.getId();
        mockMvc.perform(get(url).header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Da Alice"));
        mockMvc.perform(put(url).header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Legada"));
        mockMvc.perform(patch(url + "/toggle").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true));
        assertThat(taskRepository.findById(aliceTask.getId()).orElseThrow().getStatus()).isEqualTo(TaskStatus.DONE);
        mockMvc.perform(delete(url).header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNoContent());

        Task deleted = taskRepository.findById(aliceTask.getId()).orElseThrow();
        assertThat(deleted.getDeletedAt()).isNotNull();
        mockMvc.perform(get(url).header("X-Mock-User", "clerk_alice")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tasks").header("X-Mock-User", "clerk_alice"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private static final String BODY_COMPLETED_TRUE = """
            {"title": "Legada", "description": "d", "completed": true}
            """;

    private Task saveTask(Board board, String title, TaskStatus status, int position) {
        return taskRepository.save(new Task(board, title, "d", status, TaskPriority.MEDIUM, position));
    }

    @Test
    @DisplayName("POST legado ignora completed=true: cria no backlog com completed=false")
    void createIgnoresCompletedTrue() throws Exception {
        mockMvc.perform(post("/api/tasks").header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_COMPLETED_TRUE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.completed").value(false));

        List<Task> backlog = taskRepository.findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(
                aliceOldest.getId(), TaskStatus.BACKLOG);
        assertThat(backlog).hasSize(1);
        assertThat(backlog.get(0).isCompleted()).isFalse();
    }

    @Test
    @DisplayName("PUT legado ignora completed: o valor continua derivado do status")
    void updateDoesNotChangeCompleted() throws Exception {
        mockMvc.perform(put("/api/tasks/" + aliceTask.getId()).header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_COMPLETED_TRUE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(false));

        Task doneTask = saveTask(aliceNewer, "Concluída", TaskStatus.DONE, 0);
        doneTask.setCompleted(true);
        taskRepository.save(doneTask);
        mockMvc.perform(put("/api/tasks/" + doneTask.getId()).header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));
        assertThat(taskRepository.findById(doneTask.getId()).orElseThrow().getStatus()).isEqualTo(TaskStatus.DONE);
    }

    @Test
    @DisplayName("Toggle de tarefa do backlog move para o fim de DONE e fecha a lacuna no backlog")
    void toggleFromBacklogGoesToEndOfDone() throws Exception {
        Task b0 = saveTask(aliceNewer, "B0", TaskStatus.BACKLOG, 0);
        Task b1 = saveTask(aliceNewer, "B1", TaskStatus.BACKLOG, 1);
        Task b2 = saveTask(aliceNewer, "B2", TaskStatus.BACKLOG, 2);
        saveTask(aliceNewer, "D0", TaskStatus.DONE, 0);

        mockMvc.perform(patch("/api/tasks/" + b1.getId() + "/toggle").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));

        Task moved = taskRepository.findById(b1.getId()).orElseThrow();
        assertThat(moved.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(moved.getPosition()).isEqualTo(1);
        assertThat(moved.isCompleted()).isTrue();
        assertThat(taskRepository.findById(b0.getId()).orElseThrow().getPosition()).isEqualTo(0);
        assertThat(taskRepository.findById(b2.getId()).orElseThrow().getPosition()).isEqualTo(1);
    }

    @Test
    @DisplayName("Toggle de tarefa em DONE move para o fim de TO_DO com completed=false e fecha a lacuna em DONE")
    void toggleFromDoneGoesToEndOfToDo() throws Exception {
        // aliceTask já ocupa a posição 0 de TO_DO em aliceNewer
        Task d0 = saveTask(aliceNewer, "D0", TaskStatus.DONE, 0);
        d0.setCompleted(true);
        taskRepository.save(d0);
        Task d1 = saveTask(aliceNewer, "D1", TaskStatus.DONE, 1);
        d1.setCompleted(true);
        taskRepository.save(d1);

        mockMvc.perform(patch("/api/tasks/" + d0.getId() + "/toggle").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(false));

        Task moved = taskRepository.findById(d0.getId()).orElseThrow();
        assertThat(moved.getStatus()).isEqualTo(TaskStatus.TO_DO);
        assertThat(moved.getPosition()).isEqualTo(1);
        assertThat(moved.isCompleted()).isFalse();
        Task remaining = taskRepository.findById(d1.getId()).orElseThrow();
        assertThat(remaining.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(remaining.getPosition()).isEqualTo(0);
    }

    @Test
    @DisplayName("404 do endpoint legado usa mensagem em português")
    void notFoundMessageIsPortuguese() throws Exception {
        mockMvc.perform(get("/api/tasks/999999").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Tarefa não encontrada com o id: 999999"));
    }

    @Test
    @DisplayName("POST /api/tasks com título acima de 200 caracteres retorna 400 no campo title")
    void postWithTooLongTitleReturns400() throws Exception {
        String body = "{\"title\": \"" + "t".repeat(201) + "\", \"description\": \"d\", \"completed\": false}";

        mockMvc.perform(post("/api/tasks")
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    @DisplayName("POST /api/tasks com descrição acima de 4000 caracteres retorna 400 no campo description")
    void postWithTooLongDescriptionReturns400() throws Exception {
        String body = "{\"title\": \"Ok\", \"description\": \"" + "d".repeat(4001) + "\", \"completed\": false}";

        mockMvc.perform(post("/api/tasks")
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.description").exists());
    }

    @Test
    @DisplayName("PUT /api/tasks/{id} com título acima de 200 caracteres retorna 400 e não altera a tarefa")
    void putWithTooLongTitleReturns400AndKeepsTask() throws Exception {
        String body = "{\"title\": \"" + "t".repeat(201) + "\", \"description\": \"d\", \"completed\": false}";
        String originalTitle = taskRepository.findById(aliceTask.getId()).orElseThrow().getTitle();

        mockMvc.perform(put("/api/tasks/" + aliceTask.getId())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());

        assertThat(taskRepository.findById(aliceTask.getId()).orElseThrow().getTitle()).isEqualTo(originalTitle);
    }

    @Test
    @DisplayName("POST /api/tasks aceita título com exatamente 200 e descrição com exatamente 4000 caracteres")
    void postAtTheLimitsIsAccepted() throws Exception {
        String body = "{\"title\": \"" + "t".repeat(200) + "\", \"description\": \"" + "d".repeat(4000) + "\", \"completed\": false}";

        mockMvc.perform(post("/api/tasks")
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }
}
