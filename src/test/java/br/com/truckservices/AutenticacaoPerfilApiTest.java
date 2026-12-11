package br.com.truckservices;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro, login e perfil de ponta a ponta. Cada teste é desfeito ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AutenticacaoPerfilApiTest {

    private static final String SENHA = "senha-de-teste-123";

    @Autowired
    MockMvc mvc;

    @Test
    void cadastraEntraEConsultaOProprioPerfil() throws Exception {
        cadastrar(cliente("98765432100", "cliente.api@exemplo.com"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("cliente.api@exemplo.com"))
                .andExpect(jsonPath("$.cpf").value("***.***.***-00"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());

        // o e-mail não diferencia maiúsculas
        String token = tokenDe("Cliente.API@exemplo.com");

        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.papeis[0]").value("DEMANDANTE"));
    }

    @Test
    void rotaProtegidaExigeTokenValido() throws Exception {
        mvc.perform(get("/api/usuarios/me"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer token-falso"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void senhaErradaEEmailInexistenteTemAMesmaResposta() throws Exception {
        cadastrar(cliente("98765432101", "login.api@exemplo.com"))
                .andExpect(status().isCreated());

        entrar("login.api@exemplo.com", "senha-errada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(startsWith("E-mail ou senha")));
        entrar("ninguem.api@exemplo.com", SENHA)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(startsWith("E-mail ou senha")));
    }

    @Test
    void indicaOsCamposInvalidos() throws Exception {
        cadastrar("""
                {"nome": "", "cpf": "123", "email": "sem-arroba", "telefone": "71 90000-0000",
                 "senha": "curta", "papeis": ["DEMANDANTE"]}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.cpf").exists())
                .andExpect(jsonPath("$.erros.email").exists())
                .andExpect(jsonPath("$.erros.senha").exists());
    }

    @Test
    void naoRepeteEmailNemCpf() throws Exception {
        cadastrar(cliente("98765432102", "unico.api@exemplo.com"))
                .andExpect(status().isCreated());
        cadastrar(cliente("98765432103", "unico.api@exemplo.com"))
                .andExpect(status().isConflict());
        cadastrar(cliente("987.654.321-02", "outro.api@exemplo.com"))
                .andExpect(status().isConflict());
    }

    @Test
    void motoristaPrecisaInformarACnh() throws Exception {
        cadastrar("""
                {"nome": "Pessoa de Teste", "cpf": "98765432104", "email": "semcnh.api@exemplo.com",
                 "telefone": "71 90000-0000", "senha": "senha-de-teste-123", "papeis": ["MOTORISTA"]}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void motoristaAtualizaDisponibilidadeELocalizacao() throws Exception {
        cadastrar(motorista("98765432105", "motorista.api@exemplo.com"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.motorista.estado").value("BA"))
                .andExpect(jsonPath("$.motorista.disponivel").value(true));
        String token = tokenDe("motorista.api@exemplo.com");

        atualizarMotorista(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motorista.disponivel").value(false))
                .andExpect(jsonPath("$.motorista.latitude").value(-12.6975));
    }

    @Test
    void clienteNaoAlteraDadosDeMotorista() throws Exception {
        cadastrar(cliente("98765432106", "semperfil.api@exemplo.com"))
                .andExpect(status().isCreated());

        atualizarMotorista(tokenDe("semperfil.api@exemplo.com"))
                .andExpect(status().isForbidden());
    }

    @Test
    void atualizaOProprioPerfil() throws Exception {
        cadastrar(cliente("98765432107", "editar.api@exemplo.com"))
                .andExpect(status().isCreated());

        mvc.perform(put("/api/usuarios/me")
                        .header("Authorization", "Bearer " + tokenDe("editar.api@exemplo.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Nome Novo", "telefone": "71 91111-1111",
                                 "dataNascimento": "1995-05-20", "fotoUrl": ""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Nome Novo"))
                .andExpect(jsonPath("$.dataNascimento").value("1995-05-20"));
    }

    private ResultActions cadastrar(String json) throws Exception {
        return mvc.perform(post("/api/auth/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions entrar(String email, String senha) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"%s\", \"senha\": \"%s\"}".formatted(email, senha)));
    }

    private String tokenDe(String email) throws Exception {
        String corpo = entrar(email, SENHA)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.token");
    }

    private ResultActions atualizarMotorista(String token) throws Exception {
        return mvc.perform(put("/api/usuarios/me/motorista")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"cnhNumero": "12345678901", "cnhCategoria": "C", "cnhValidade": "2030-01-31",
                         "cidade": "Salvador", "estado": "ba", "disponivel": false,
                         "latitude": -12.6975, "longitude": -38.3247}
                        """));
    }

    private static String cliente(String cpf, String email) {
        return """
                {"nome": "Pessoa de Teste", "cpf": "%s", "email": "%s", "telefone": "71 90000-0000",
                 "senha": "%s", "papeis": ["DEMANDANTE"]}
                """.formatted(cpf, email, SENHA);
    }

    private static String motorista(String cpf, String email) {
        return """
                {"nome": "Motorista de Teste", "cpf": "%s", "email": "%s", "telefone": "71 90000-0000",
                 "senha": "%s", "papeis": ["MOTORISTA"],
                 "motorista": {"cnhNumero": "12345678901", "cnhCategoria": "C",
                               "cnhValidade": "2030-01-31", "cidade": "Salvador", "estado": "BA"}}
                """.formatted(cpf, email, SENHA);
    }
}
