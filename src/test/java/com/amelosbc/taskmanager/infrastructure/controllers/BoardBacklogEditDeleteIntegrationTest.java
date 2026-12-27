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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Edição, exclusão e cascata do backlog (ticket 03).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoardBacklogEditDeleteIntegrationTest {

    private static final String USER = "clerk_alice";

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
    void setUp() {
        taskRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        User alice = userRepository.save(new User(USER, "alice@example.com", "Alice"));
        board = boardRepository.save(new Board(alice, "Quadro da Alice", "Quadro privado"));
    }

    private Task backlogTask(String title, int position) {
        return taskRepository.save(new Task(board, title, null, TaskStatus.BACKLOG, TaskPriority.LOW, position));
    }

    @Test
    @DisplayName("Editar tarefa do backlog altera título, descrição, prioridade e prazo sem mudar status nem posição")
    void shouldEditBacklogTaskKeepingStatusAndPosition() throws Exception {
        backlogTask("B0", 0);
        Task target = taskRepository.save(new Task(board, "B1", "Desc", TaskStatus.BACKLOG,
                TaskPriority.LOW, 1, LocalDate.of(2026, 11, 15)));

        String payload = """
                {"title": "B1 editada", "description": "Nova descrição", "priority": "URGENT", "dueDate": "2026-12-20"}
                """;

        mockMvc.perform(put("/api/boards/{boardId}/tasks/{taskId}", board.getId(), target.getId())
                        .header("X-Mock-User", USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("B1 editada"))
                .andExpect(jsonPath("$.description").value("Nova descrição"))
                .andExpect(jsonPath("$.priority").value("URGENT"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-20"))
                .andExpect(jsonPath("$.status").value("BACKLOG"))
                .andExpect(jsonPath("$.position").value(1));

        Task updated = taskRepository.findById(target.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(TaskStatus.BACKLOG);
        assertThat(updated.getPosition()).isEqualTo(1);
        assertThat(updated.getTitle()).isEqualTo("B1 editada");
        assertThat(updated.getPriority()).isEqualTo(TaskPriority.URGENT);
        assertThat(updated.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 20));
    }

    @Test
    @DisplayName("Excluir tarefa do backlog fecha a lacuna sem afetar as colunas")
    void shouldCloseGapWhenDeletingBacklogTask() throws Exception {
        Task b0 = backlogTask("B0", 0);
        Task b1 = backlogTask("B1", 1);
        Task b2 = backlogTask("B2", 2);
        Task todo = taskRepository.save(new Task(board, "T0", null, TaskStatus.TO_DO, TaskPriority.LOW, 0));

        mockMvc.perform(delete("/api/boards/{boardId}/tasks/{taskId}", board.getId(), b1.getId())
                        .header("X-Mock-User", USER))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/boards/{boardId}", board.getId()).header("X-Mock-User", USER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backlog", hasSize(2)))
                .andExpect(jsonPath("$.backlog[0].id").value(b0.getId()))
                .andExpect(jsonPath("$.backlog[0].position").value(0))
                .andExpect(jsonPath("$.backlog[1].id").value(b2.getId()))
                .andExpect(jsonPath("$.backlog[1].position").value(1))
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(1)));

        assertThat(taskRepository.findById(todo.getId()).orElseThrow().getPosition()).isEqualTo(0);
    }

    @Test
    @DisplayName("Excluir quadro com tarefas só no backlog retorna 409 BOARD_HAS_ACTIVE_TASKS contando o backlog")
    void shouldRejectBoardDeleteWhenOnlyBacklogHasTasks() throws Exception {
        Task b0 = backlogTask("B0", 0);
        backlogTask("B1", 1);
        Task deleted = new Task(board, "Antiga", null, TaskStatus.BACKLOG, TaskPriority.LOW, 2);
        deleted.markDeleted();
        taskRepository.save(deleted);

        mockMvc.perform(delete("/api/boards/{id}", board.getId()).header("X-Mock-User", USER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOARD_HAS_ACTIVE_TASKS"))
                .andExpect(jsonPath("$.activeTaskCount").value(2));

        assertThat(boardRepository.findById(board.getId()).orElseThrow().getDeletedAt()).isNull();
        assertThat(taskRepository.findById(b0.getId()).orElseThrow().getDeletedAt()).isNull();
    }

    @Test
    @DisplayName("Exclusão em cascata remove o quadro e as tarefas do backlog e retorna 204")
    void shouldCascadeDeleteBoardAndBacklogTasks() throws Exception {
        Task b0 = backlogTask("B0", 0);
        Task b1 = backlogTask("B1", 1);

        mockMvc.perform(delete("/api/boards/{id}", board.getId())
                        .param("cascade", "true")
                        .header("X-Mock-User", USER))
                .andExpect(status().isNoContent());

        assertThat(boardRepository.findById(board.getId()).orElseThrow().getDeletedAt()).isNotNull();
        assertThat(taskRepository.findById(b0.getId()).orElseThrow().getDeletedAt()).isNotNull();
        assertThat(taskRepository.findById(b1.getId()).orElseThrow().getDeletedAt()).isNotNull();
    }
}
