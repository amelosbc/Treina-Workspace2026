package com.amelosbc.taskmanager.infrastructure.controllers;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Onboarding (dívida 35): o primeiro acesso cria "Meu Primeiro Quadro" com uma tarefa em cada
 * uma das colunas TO_DO, IN_PROGRESS e DONE, e nenhuma em IN_REVIEW nem no backlog.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OnboardingIntegrationTest {

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("Primeiro acesso cria uma tarefa em TO_DO, IN_PROGRESS e DONE, cada uma na posição 0")
    void firstAccessCreatesOneTaskInEachOfThreeColumns() throws Exception {
        String user = "onboarding_" + UUID.randomUUID();

        String boards = mockMvc.perform(get("/api/boards").header("X-Mock-User", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Meu Primeiro Quadro"))
                .andReturn().getResponse().getContentAsString();
        Number boardId = JsonPath.read(boards, "$[0].id");

        mockMvc.perform(get("/api/boards/" + boardId).header("X-Mock-User", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.TO_DO", hasSize(1)))
                .andExpect(jsonPath("$.columns.TO_DO[0].position").value(0))
                .andExpect(jsonPath("$.columns.TO_DO[0].completed").value(false))
                .andExpect(jsonPath("$.columns.IN_PROGRESS", hasSize(1)))
                .andExpect(jsonPath("$.columns.IN_PROGRESS[0].position").value(0))
                .andExpect(jsonPath("$.columns.IN_PROGRESS[0].completed").value(false))
                .andExpect(jsonPath("$.columns.DONE", hasSize(1)))
                .andExpect(jsonPath("$.columns.DONE[0].position").value(0))
                .andExpect(jsonPath("$.columns.DONE[0].completed").value(true))
                .andExpect(jsonPath("$.columns.IN_REVIEW", hasSize(0)))
                .andExpect(jsonPath("$.backlog", hasSize(0)));
    }
}
