package br.com.truckservices;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** Cadastro, consulta, edição, ativação e fotos de veículos. */
class VeiculoApiTest extends ApiTestBase {

    private static final String FOTO_1 = "https://exemplo.com/fotos/1.jpg";
    private static final String FOTO_2 = "https://exemplo.com/fotos/2.jpg";

    @Test
    void motoristaCadastraVeiculoEmSeuNome() throws Exception {
        String token = cadastrarMotorista("77700000001", "veic.cadastro@teste-automatizado.local",
                -12.9714, -38.5014, true);

        chamar(post("/api/veiculos"), token, veiculoJson("abc-1234", "BAU", "5000"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.placa").value("ABC1234"))
                .andExpect(jsonPath("$.tipo").value("BAU"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.motorista.estado").value("BA"))
                .andExpect(jsonPath("$.motorista.cpf").doesNotExist())
                .andExpect(jsonPath("$.motorista.email").doesNotExist());
    }

    @Test
    void clienteNaoCadastraVeiculo() throws Exception {
        String token = cadastrarCliente("77700000002", "veic.cliente@teste-automatizado.local");

        chamar(post("/api/veiculos"), token, veiculoJson("TST1A01", "BAU", "5000"))
                .andExpect(status().isForbidden());
    }

    @Test
    void indicaOsCamposInvalidos() throws Exception {
        String token = cadastrarMotorista("77700000003", "veic.invalido@teste-automatizado.local",
                -12.9714, -38.5014, true);

        chamar(post("/api/veiculos"), token, "{\"placa\": \"123\", \"marca\": \"\", \"modelo\": \"X\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.placa").exists())
                .andExpect(jsonPath("$.erros.tipo").exists())
                .andExpect(jsonPath("$.erros.marca").exists())
                .andExpect(jsonPath("$.erros.capacidadeKg").exists());
    }

    @Test
    void naoRepeteAPlaca() throws Exception {
        String a = cadastrarMotorista("77700000004", "veic.placa.a@teste-automatizado.local",
                -12.9714, -38.5014, true);
        String b = cadastrarMotorista("77700000005", "veic.placa.b@teste-automatizado.local",
                -12.9714, -38.5014, true);
        criarVeiculo(a, "TST2B02", "BAU", "5000");

        // a placa é comparada sem hífen e sem diferenciar maiúsculas
        chamar(post("/api/veiculos"), b, veiculoJson("tst2b02", "PICKUP", "700"))
                .andExpect(status().isConflict());
    }

    @Test
    void listaSomenteOsVeiculosDoProprioMotorista() throws Exception {
        String a = cadastrarMotorista("77700000006", "veic.lista.a@teste-automatizado.local",
                -12.9714, -38.5014, true);
        String b = cadastrarMotorista("77700000007", "veic.lista.b@teste-automatizado.local",
                -12.9714, -38.5014, true);
        long ativo = criarVeiculo(a, "TST3C03", "BAU", "5000");
        long inativo = criarVeiculo(a, "TST3C04", "PICKUP", "700");
        long deOutro = criarVeiculo(b, "TST3C05", "BAU", "3000");
        chamar(patch("/api/veiculos/" + inativo + "/ativo"), a, "{\"ativo\": false}")
                .andExpect(status().isOk());

        assertThat(ids(chamar(get("/api/veiculos/meus"), a).andExpect(status().isOk())))
                .containsExactlyInAnyOrder(ativo, inativo)
                .doesNotContain(deOutro);
        chamar(get("/api/veiculos/meus"), cadastrarCliente("77700000008",
                "veic.lista.cliente@teste-automatizado.local"))
                .andExpect(status().isForbidden());
    }

    @Test
    void detalhesDeVeiculoAtivoSaoPublicosEInativoSoParaODono() throws Exception {
        String dono = cadastrarMotorista("77700000009", "veic.detalhe.a@teste-automatizado.local",
                -12.9714, -38.5014, true);
        String cliente = cadastrarCliente("77700000010", "veic.detalhe.b@teste-automatizado.local");
        long id = criarVeiculo(dono, "TST4D06", "BAU", "5000");

        chamar(get("/api/veiculos/" + id), cliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.motorista.nome").exists())
                .andExpect(jsonPath("$.fotos").isArray());

        chamar(patch("/api/veiculos/" + id + "/ativo"), dono, "{\"ativo\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        chamar(get("/api/veiculos/" + id), cliente).andExpect(status().isNotFound());
        chamar(get("/api/veiculos/" + id + "/fotos"), cliente).andExpect(status().isNotFound());
        chamar(get("/api/veiculos/" + id), dono).andExpect(status().isOk());

        chamar(patch("/api/veiculos/" + id + "/ativo"), dono, "{\"ativo\": true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
        chamar(patch("/api/veiculos/" + id + "/ativo"), dono, "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void somenteODonoEditaOVeiculo() throws Exception {
        String dono = cadastrarMotorista("77700000011", "veic.edita.a@teste-automatizado.local",
                -12.9714, -38.5014, true);
        String outro = cadastrarMotorista("77700000012", "veic.edita.b@teste-automatizado.local",
                -12.9714, -38.5014, true);
        long id = criarVeiculo(dono, "TST5E07", "BAU", "5000");
        long outroId = criarVeiculo(dono, "TST5E08", "PICKUP", "700");

        chamar(put("/api/veiculos/" + id), outro, veiculoJson("TST5E07", "BAU", "5000"))
                .andExpect(status().isForbidden());
        chamar(patch("/api/veiculos/" + id + "/ativo"), outro, "{\"ativo\": false}")
                .andExpect(status().isForbidden());
        chamar(put("/api/veiculos/999999999"), dono, veiculoJson("TST5E09", "BAU", "5000"))
                .andExpect(status().isNotFound());

        chamar(put("/api/veiculos/" + id), dono, veiculoJson("TST5E10", "CARROCERIA", "6000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value("TST5E10"))
                .andExpect(jsonPath("$.tipo").value("CARROCERIA"));

        // manter a própria placa é permitido; usar a de outro veículo não
        chamar(put("/api/veiculos/" + id), dono, veiculoJson("TST5E10", "CARROCERIA", "6500"))
                .andExpect(status().isOk());
        chamar(put("/api/veiculos/" + outroId), dono, veiculoJson("TST5E10", "PICKUP", "700"))
                .andExpect(status().isConflict());
    }

    @Test
    void primeiraFotoViraPrincipalEUmaNovaPrincipalSubstituiAAntiga() throws Exception {
        String dono = cadastrarMotorista("77700000013", "veic.fotos.a@teste-automatizado.local",
                -12.9714, -38.5014, true);
        String cliente = cadastrarCliente("77700000014", "veic.fotos.b@teste-automatizado.local");
        long id = criarVeiculo(dono, "TST6F11", "BAU", "5000");

        // a primeira é principal mesmo sem pedir
        chamar(post("/api/veiculos/" + id + "/fotos"), dono, fotoJson(FOTO_1, false))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.principal").value(true));
        chamar(post("/api/veiculos/" + id + "/fotos"), dono, fotoJson(FOTO_2, true))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.principal").value(true));

        // qualquer usuário logado consulta; a principal vem primeiro e é a única
        chamar(get("/api/veiculos/" + id + "/fotos"), cliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].url").value(FOTO_2))
                .andExpect(jsonPath("$[0].principal").value(true))
                .andExpect(jsonPath("$[1].principal").value(false));
        chamar(get("/api/veiculos/" + id), cliente)
                .andExpect(jsonPath("$.fotos.length()").value(2));
    }

    @Test
    void recusaFotoDeOutroMotoristaEEnderecoInvalido() throws Exception {
        String dono = cadastrarMotorista("77700000015", "veic.fotos.c@teste-automatizado.local",
                -12.9714, -38.5014, true);
        String outro = cadastrarMotorista("77700000016", "veic.fotos.d@teste-automatizado.local",
                -12.9714, -38.5014, true);
        long id = criarVeiculo(dono, "TST7G12", "BAU", "5000");

        chamar(post("/api/veiculos/" + id + "/fotos"), outro, fotoJson(FOTO_1, false))
                .andExpect(status().isForbidden());
        chamar(post("/api/veiculos/" + id + "/fotos"), dono, fotoJson("ftp://exemplo.com/a.jpg", false))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.url").exists());
        chamar(post("/api/veiculos/" + id + "/fotos"), dono, "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void limitaEm10FotosPorVeiculo() throws Exception {
        String dono = cadastrarMotorista("77700000017", "veic.fotos.e@teste-automatizado.local",
                -12.9714, -38.5014, true);
        long id = criarVeiculo(dono, "TST8H13", "BAU", "5000");

        for (int i = 1; i <= 10; i++) {
            chamar(post("/api/veiculos/" + id + "/fotos"), dono,
                    fotoJson("https://exemplo.com/fotos/" + i + ".jpg", false))
                    .andExpect(status().isCreated());
        }
        chamar(post("/api/veiculos/" + id + "/fotos"), dono, fotoJson(FOTO_1, false))
                .andExpect(status().isConflict());
    }

    @Test
    void removerAFotoPrincipalPassaOPostoParaOutra() throws Exception {
        String dono = cadastrarMotorista("77700000018", "veic.fotos.f@teste-automatizado.local",
                -12.9714, -38.5014, true);
        String outro = cadastrarMotorista("77700000019", "veic.fotos.g@teste-automatizado.local",
                -12.9714, -38.5014, true);
        long id = criarVeiculo(dono, "TST9J14", "BAU", "5000");
        chamar(post("/api/veiculos/" + id + "/fotos"), dono, fotoJson(FOTO_1, false))
                .andExpect(status().isCreated());
        String segunda = corpo(chamar(post("/api/veiculos/" + id + "/fotos"), dono,
                fotoJson(FOTO_2, true)).andExpect(status().isCreated()));
        Number fotoPrincipal = com.jayway.jsonpath.JsonPath.read(segunda, "$.id");

        chamar(delete("/api/veiculos/" + id + "/fotos/" + fotoPrincipal), outro)
                .andExpect(status().isForbidden());
        chamar(delete("/api/veiculos/" + id + "/fotos/999999999"), dono)
                .andExpect(status().isNotFound());
        chamar(delete("/api/veiculos/" + id + "/fotos/" + fotoPrincipal), dono)
                .andExpect(status().isNoContent());

        chamar(get("/api/veiculos/" + id + "/fotos"), dono)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].url").value(FOTO_1))
                .andExpect(jsonPath("$[0].principal").value(true));
    }
}
