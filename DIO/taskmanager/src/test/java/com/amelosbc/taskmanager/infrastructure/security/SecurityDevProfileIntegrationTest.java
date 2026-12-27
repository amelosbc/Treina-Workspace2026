package com.amelosbc.taskmanager.infrastructure.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Perfil {@code dev} ativo junto com {@code test}. O {@code test} vem por último para que o
 * banco em memória dele prevaleça sobre o arquivo local do {@code dev}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
class SecurityDevProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("No perfil dev, o H2 Console fica acessível sem autenticação (sem 401 nem 403)")
    void shouldAllowPublicAccessToH2ConsoleInDevProfile() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotIn(401, 403));
    }
}
