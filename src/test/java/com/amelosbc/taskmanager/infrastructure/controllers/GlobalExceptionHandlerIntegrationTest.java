package com.amelosbc.taskmanager.infrastructure.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato de erro da API (dívida 26): erros de cliente não podem virar 500, e a resposta
 * não pode expor detalhes internos como nomes de classe.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(GlobalExceptionHandlerIntegrationTest.BoomController.class)
class GlobalExceptionHandlerIntegrationTest {

    /** Controller só de teste: simula uma falha inesperada de dentro do servidor. */
    @RestController
    static class BoomController {
        @GetMapping("/api/_test/boom")
        String boom() {
            throw new IllegalStateException("segredo-interno-do-servidor");
        }
    }

    private static final String USER = "clerk_handler_user";

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("Método não suportado em rota existente retorna 405, e não 500")
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(post("/api/boards/1").header("X-Mock-User", USER))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"));
    }

    @Test
    @DisplayName("Content-Type não suportado retorna 415, e não 500")
    void unsupportedMediaTypeReturns415() throws Exception {
        mockMvc.perform(post("/api/boards")
                        .header("X-Mock-User", USER)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("texto"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    @DisplayName("Rota inexistente, com usuário autenticado, retorna 404 e não 500")
    void unknownRouteReturns404() throws Exception {
        mockMvc.perform(get("/api/rota-que-nao-existe").header("X-Mock-User", USER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    @DisplayName("JSON malformado retorna 400 sem expor detalhes internos do parser")
    void malformedJsonReturns400WithoutInternals() throws Exception {
        mockMvc.perform(post("/api/boards")
                        .header("X-Mock-User", USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(not(containsString("com.amelosbc"))))
                .andExpect(jsonPath("$.message").value(not(containsString("Jackson"))))
                .andExpect(jsonPath("$.message").value(not(containsString("JSON parse error"))));
    }

    @Test
    @DisplayName("Enum inválido no corpo retorna 400 sem expor o nome da classe Java")
    void invalidEnumReturns400WithoutClassNames() throws Exception {
        mockMvc.perform(post("/api/boards/1/tasks")
                        .header("X-Mock-User", USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"x\", \"status\": \"INEXISTENTE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(not(containsString("com.amelosbc"))));
    }

    @Test
    @DisplayName("Id com tipo errado na URL retorna 400 sem expor tipos Java")
    void wrongTypePathVariableReturns400WithoutJavaTypes() throws Exception {
        mockMvc.perform(get("/api/boards/abc").header("X-Mock-User", USER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(not(containsString("java.lang"))));
    }

    @Test
    @DisplayName("Falha inesperada retorna 500 com mensagem fixa, sem expor o texto da exceção")
    void unexpectedFailureReturns500WithFixedMessage() throws Exception {
        mockMvc.perform(get("/api/_test/boom").header("X-Mock-User", USER))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Erro interno do servidor."))
                .andExpect(jsonPath("$.message").value(not(containsString("segredo-interno"))));
    }
}
