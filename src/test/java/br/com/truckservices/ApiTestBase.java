package br.com.truckservices;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base dos testes de API: cada teste roda em uma transação desfeita ao final,
 * então nenhum dado de teste permanece no banco.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestBase {

    protected static final String SENHA = "senha-de-teste-123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected EntityManager em;

    /** Cadastra um cliente e devolve o token de login. */
    protected String cadastrarCliente(String cpf, String email) throws Exception {
        return cadastrarEEntrar("""
                {"nome": "Cliente de Teste", "cpf": "%s", "email": "%s", "telefone": "71 90000-0000",
                 "senha": "%s", "papeis": ["DEMANDANTE"]}
                """.formatted(cpf, email, SENHA), email);
    }

    /** Cadastra um motorista com localização e devolve o token de login. */
    protected String cadastrarMotorista(String cpf, String email, double latitude,
            double longitude, boolean disponivel) throws Exception {
        return cadastrarEEntrar("""
                {"nome": "Motorista de Teste", "cpf": "%s", "email": "%s", "telefone": "71 90000-0000",
                 "senha": "%s", "papeis": ["MOTORISTA"],
                 "motorista": {"cnhNumero": "12345678901", "cnhCategoria": "C",
                               "cnhValidade": "2030-01-31", "cidade": "Salvador", "estado": "BA",
                               "disponivel": %s, "latitude": %s, "longitude": %s}}
                """.formatted(cpf, email, SENHA, disponivel, latitude, longitude), email);
    }

    /** Cadastra alguém que é demandante e motorista ao mesmo tempo. */
    protected String cadastrarMotoristaEDemandante(String cpf, String email, double latitude,
            double longitude) throws Exception {
        return cadastrarEEntrar("""
                {"nome": "Pessoa com dois papeis", "cpf": "%s", "email": "%s", "telefone": "71 90000-0000",
                 "senha": "%s", "papeis": ["DEMANDANTE", "MOTORISTA"],
                 "motorista": {"cnhNumero": "12345678901", "cnhCategoria": "C",
                               "cnhValidade": "2030-01-31", "cidade": "Salvador", "estado": "BA",
                               "latitude": %s, "longitude": %s}}
                """.formatted(cpf, email, SENHA, latitude, longitude), email);
    }

    /** ID do usuário dono do token. */
    protected long idDe(String token) throws Exception {
        String resposta = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/usuarios/me"), token).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    protected static String veiculoJson(String placa, String tipo, String capacidadeKg) {
        return """
                {"placa": "%s", "tipo": "%s", "marca": "Marca de Teste", "modelo": "Modelo de Teste",
                 "ano": 2020, "capacidadeKg": %s, "capacidadeM3": 10.5, "descricao": "Veiculo de teste"}
                """.formatted(placa, tipo, capacidadeKg);
    }

    protected static String fotoJson(String url, boolean principal) {
        return "{\"url\": \"%s\", \"principal\": %s}".formatted(url, principal);
    }

    /** Executa a requisição com o token (se houver) e sem corpo. */
    protected ResultActions chamar(MockHttpServletRequestBuilder requisicao, String token)
            throws Exception {
        return mvc.perform(token == null ? requisicao
                : requisicao.header("Authorization", "Bearer " + token));
    }

    /** Executa a requisição com o token (se houver) e um corpo JSON. */
    protected ResultActions chamar(MockHttpServletRequestBuilder requisicao, String token,
            String json) throws Exception {
        return chamar(requisicao.contentType(MediaType.APPLICATION_JSON).content(json), token);
    }

    protected long criarVeiculo(String token, String placa, String tipo, String capacidadeKg)
            throws Exception {
        String resposta = chamar(post("/api/veiculos"), token, veiculoJson(placa, tipo, capacidadeKg))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    /** IDs de uma lista JSON, na ordem em que vieram. */
    protected List<Long> ids(ResultActions resposta) throws Exception {
        List<Number> numeros = JsonPath.read(corpo(resposta), "$[*].id");
        return numeros.stream().map(Number::longValue).toList();
    }

    protected String corpo(ResultActions resposta) throws Exception {
        return resposta.andReturn().getResponse().getContentAsString();
    }

    private String cadastrarEEntrar(String json, String email) throws Exception {
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
        String resposta = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"%s\", \"senha\": \"%s\"}".formatted(email, SENHA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }
}
