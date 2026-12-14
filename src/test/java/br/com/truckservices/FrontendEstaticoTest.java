package br.com.truckservices;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Páginas, CSS e JS do frontend (pasta static) são públicos; a API exige login.
 * O arquivo teste-frontend.html existe só em src/test/resources.
 */
class FrontendEstaticoTest extends ApiTestBase {

    @Test
    void arquivoEstaticoEPublico() throws Exception {
        mvc.perform(get("/teste-frontend.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Truck Services")));
    }

    @Test
    void arquivoEstaticoInexistenteRespondeNaoEncontrado() throws Exception {
        // 404 (e não 401) mostra que o caminho é público
        mvc.perform(get("/js/arquivo-que-nao-existe.js"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rotasDaApiExigemLogin() throws Exception {
        mvc.perform(get("/api/veiculos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/veiculos/meus")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/rota-que-nao-existe")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoEmRotaPublicaTambemRecebe401() throws Exception {
        // por isso as telas não devem enviar o token ao fazer login ou cadastro
        mvc.perform(post("/api/auth/login")
                        .header("Authorization", "Bearer token-vencido-ou-falso")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"a@b.com\", \"senha\": \"qualquer\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void documentacaoDaApiEstaDisponivel() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());
    }
}
