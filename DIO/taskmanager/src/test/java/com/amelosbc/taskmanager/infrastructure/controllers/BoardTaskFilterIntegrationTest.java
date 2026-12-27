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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Filtros da listagem de tarefas do quadro com a área de backlog (ticket 04) e
 * presença de BACKLOG na documentação OpenAPI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoardTaskFilterIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BoardRepository boardRepository;
    @Autowired
    private TaskRepository taskRepository;

    private Board board;

    @BeforeEach
    void setUp() throws Exception {
        taskRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();
        User alice = userRepository.save(new User("clerk_alice", "alice@example.com", "Alice"));
        board = boardRepository.save(new Board(alice, "Quadro", "desc"));

        createTask("B1", "BACKLOG", "HIGH");
        createTask("T1", "TO_DO", "HIGH");
        createTask("B2", "BACKLOG", "LOW");
        createTask("D1", "DONE", "LOW");
    }

    private String tasksUrl() {
        return "/api/boards/" + board.getId() + "/tasks";
    }

    private void createTask(String title, String taskStatus, String priority) throws Exception {
        mockMvc.perform(post(tasksUrl())
                        .header("X-Mock-User", "clerk_alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"%s\",\"status\":\"%s\",\"priority\":\"%s\"}"
                                .formatted(title, taskStatus, priority)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("status=BACKLOG retorna somente tarefas do backlog, ordenadas por posição")
    void shouldFilterByBacklogStatus() throws Exception {
        mockMvc.perform(get(tasksUrl()).param("status", "BACKLOG").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("B1"))
                .andExpect(jsonPath("$[0].position").value(0))
                .andExpect(jsonPath("$[1].title").value("B2"))
                .andExpect(jsonPath("$[1].position").value(1));
    }

    @Test
    @DisplayName("Filtro por prioridade retorna tarefas do backlog e das colunas")
    void shouldFilterByPriorityAcrossBacklogAndColumns() throws Exception {
        mockMvc.perform(get(tasksUrl()).param("priority", "HIGH").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.title=='B1')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.title=='T1')]", hasSize(1)));
    }

    @Test
    @DisplayName("Combinação de status BACKLOG e prioridade filtra pelos dois")
    void shouldCombineBacklogAndPriority() throws Exception {
        mockMvc.perform(get(tasksUrl()).param("status", "BACKLOG").param("priority", "LOW")
                        .header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("B2"));
    }

    @Test
    @DisplayName("Valor inválido de status ou prioridade retorna 400 no padrão de erro existente")
    void shouldRejectInvalidFilterValues() throws Exception {
        mockMvc.perform(get(tasksUrl()).param("status", "NOPE").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        mockMvc.perform(get(tasksUrl()).param("priority", "NOPE").header("X-Mock-User", "clerk_alice"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    @DisplayName("OpenAPI em /api-docs lista BACKLOG entre os valores de status do filtro")
    void shouldListBacklogInOpenApiStatusValues() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"BACKLOG\"")));
    }
}
