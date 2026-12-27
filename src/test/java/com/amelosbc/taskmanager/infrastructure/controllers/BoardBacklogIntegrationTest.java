package com.amelosbc.taskmanager.infrastructure.controllers;

import com.amelosbc.taskmanager.domain.Board;
import com.amelosbc.taskmanager.domain.BoardRepository;
import com.amelosbc.taskmanager.domain.TaskRepository;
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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes da área de backlog do quadro (ticket 01): criação com status padrão BACKLOG,
 * status explícitos, campo {@code backlog} separado na visão do quadro e colunas inalteradas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoardBacklogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private TaskRepository taskRepository;

    private Board aliceBoard;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        User alice = userRepository.save(new User("clerk_alice", "alice@example.com", "Alice"));
        aliceBoard = boardRepository.save(new Board(alice, "Quadro da Alice", "Quadro privado da Alice"));
    }

    private String tasksUrl() {
        return "/api/boards/" + aliceBoard.getId() + "/tasks";
    }

    private void createTask(String title, String statusJsonField) throws Exception {
        String payload = """
                {
                  "title": "%s"%s
                }
                """.formatted(title, statusJsonField);

        mockMvc.perform(post(tasksUrl())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Criar tarefa sem status deve entrar no backlog com status BACKLOG, na última posição, sem conclusão")
    void shouldCreateTaskWithoutStatusInBacklogLastPosition() throws Exception {
        createTask("Primeira ideia", "");

        mockMvc.perform(post(tasksUrl())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Segunda ideia\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BACKLOG"))
                .andExpect(jsonPath("$.position").value(1))
                .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    @DisplayName("Criar tarefa com status explícito TO_DO, IN_PROGRESS, IN_REVIEW ou DONE deve cair na coluna correspondente")
    void shouldCreateTaskWithExplicitKanbanStatusInMatchingColumn() throws Exception {
        createTask("Em TO_DO", ", \"status\": \"TO_DO\"");
        createTask("Em IN_PROGRESS", ", \"status\": \"IN_PROGRESS\"");
        createTask("Em IN_REVIEW", ", \"status\": \"IN_REVIEW\"");
        createTask("Em DONE", ", \"status\": \"DONE\"");

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.TO_DO[0].title").value("Em TO_DO"))
                .andExpect(jsonPath("$.columns.IN_PROGRESS[0].title").value("Em IN_PROGRESS"))
                .andExpect(jsonPath("$.columns.IN_REVIEW[0].title").value("Em IN_REVIEW"))
                .andExpect(jsonPath("$.columns.IN_REVIEW[0].completed").value(false))
                .andExpect(jsonPath("$.columns.DONE[0].title").value("Em DONE"))
                .andExpect(jsonPath("$.columns.DONE[0].completed").value(true))
                .andExpect(jsonPath("$.backlog", hasSize(0)));
    }

    @Test
    @DisplayName("Visão do quadro mantém as quatro colunas e expõe o backlog ordenado pela posição em campo separado")
    void shouldExposeBacklogSeparatelyKeepingFourColumns() throws Exception {
        createTask("Backlog 0", "");
        createTask("Backlog 1", "");
        createTask("Coluna TO_DO", ", \"status\": \"TO_DO\"");
        createTask("Backlog 2", ", \"status\": \"BACKLOG\"");

        mockMvc.perform(get("/api/boards/{boardId}", aliceBoard.getId())
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.length()").value(4))
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(1)))
                .andExpect(jsonPath("$.columns.TO_DO[0].title").value("Coluna TO_DO"))
                .andExpect(jsonPath("$.columns.IN_PROGRESS", hasSize(0)))
                .andExpect(jsonPath("$.columns.IN_REVIEW", hasSize(0)))
                .andExpect(jsonPath("$.columns.DONE", hasSize(0)))
                .andExpect(jsonPath("$.columns.BACKLOG").doesNotExist())
                .andExpect(jsonPath("$.backlog", hasSize(3)))
                .andExpect(jsonPath("$.backlog[0].title").value("Backlog 0"))
                .andExpect(jsonPath("$.backlog[0].position").value(0))
                .andExpect(jsonPath("$.backlog[0].status").value("BACKLOG"))
                .andExpect(jsonPath("$.backlog[1].title").value("Backlog 1"))
                .andExpect(jsonPath("$.backlog[1].position").value(1))
                .andExpect(jsonPath("$.backlog[2].title").value("Backlog 2"))
                .andExpect(jsonPath("$.backlog[2].position").value(2));
    }

    @Test
    @DisplayName("Backlog de um quadro é independente das colunas: posição começa em 0 mesmo com tarefas no kanban")
    void shouldKeepBacklogPositionsIndependentFromColumns() throws Exception {
        createTask("No kanban", ", \"status\": \"IN_PROGRESS\"");
        createTask("No kanban 2", ", \"status\": \"IN_PROGRESS\"");

        mockMvc.perform(post(tasksUrl())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Planejada\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BACKLOG"))
                .andExpect(jsonPath("$.position").value(0));
    }
}
