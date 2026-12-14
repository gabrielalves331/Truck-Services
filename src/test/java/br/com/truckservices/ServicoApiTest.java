package br.com.truckservices;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.truckservices.model.enums.StatusServico;
import br.com.truckservices.repository.ServicoRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/** Solicitação, consulta e listagem de serviços, de ponta a ponta. */
class ServicoApiTest extends ApiTestBase {

    @Autowired
    ServicoRepository servicos;

    private String motorista;
    private String cliente;
    private long veiculo;

    @BeforeEach
    void criarCenario() throws Exception {
        motorista = cadastrarMotorista("77900000001", "serv.motorista@teste-automatizado.local",
                -12.9714, -38.5014, true);
        cliente = cadastrarCliente("77900000002", "serv.cliente@teste-automatizado.local");
        // capacidade: 5000 kg e 10,5 m³
        veiculo = criarVeiculo(motorista, "TSS1A01", "BAU", "5000");
    }

    @Test
    void demandanteSolicitaTransporte() throws Exception {
        chamar(post("/api/servicos"), cliente, solicitacaoJson(veiculo, "1800", "9"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SOLICITADO"))
                .andExpect(jsonPath("$.meuPapel").value("DEMANDANTE"))
                .andExpect(jsonPath("$.motorista.id").value(idDe(motorista)))
                .andExpect(jsonPath("$.demandante.id").value(idDe(cliente)))
                .andExpect(jsonPath("$.veiculo.id").value(veiculo))
                .andExpect(jsonPath("$.veiculo.placa").value("TSS1A01"))
                .andExpect(jsonPath("$.origem.latitude").value(-12.9714))
                .andExpect(jsonPath("$.destino.longitude").value(-38.3247))
                .andExpect(jsonPath("$.precisaAjudante").value(true))
                .andExpect(jsonPath("$.acoesPermitidas.length()").value(1))
                .andExpect(jsonPath("$.acoesPermitidas[0]").value("CANCELADO"))
                .andExpect(jsonPath("$.demandante.cpf").doesNotExist())
                .andExpect(jsonPath("$.demandante.email").doesNotExist())
                .andExpect(jsonPath("$.motorista.telefone").doesNotExist());
    }

    @Test
    void apenasDemandanteSolicita() throws Exception {
        chamar(post("/api/servicos"), motorista, solicitacaoJson(veiculo, "1800", "9"))
                .andExpect(status().isForbidden());
        chamar(post("/api/servicos"), null, solicitacaoJson(veiculo, "1800", "9"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void indicaOsCamposInvalidos() throws Exception {
        chamar(post("/api/servicos"), cliente, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.veiculoId").exists())
                .andExpect(jsonPath("$.erros.tipoCarga").exists())
                .andExpect(jsonPath("$.erros.origemEndereco").exists())
                .andExpect(jsonPath("$.erros.destinoEndereco").exists())
                .andExpect(jsonPath("$.erros.dataAgendada").exists());

        String noPassado = solicitacaoJson(veiculo, "1800", "9")
                .replace(dataFutura(), DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(OffsetDateTime.now().minusDays(1)));
        chamar(post("/api/servicos"), cliente, noPassado)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.dataAgendada").exists());

        chamar(post("/api/servicos"), cliente,
                solicitacaoJson(veiculo, "1800", "9").replace("650.00", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.valorAcordado").exists());
    }

    @Test
    void coordenadasPrecisamVirEmPar() throws Exception {
        chamar(post("/api/servicos"), cliente,
                solicitacaoJson(veiculo, "1800", "9").replace("\"origemLongitude\": -38.5014,", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recusaVeiculoInexistenteInativoEMotoristaIndisponivel() throws Exception {
        chamar(post("/api/servicos"), cliente, solicitacaoJson(999999999L, "1800", "9"))
                .andExpect(status().isNotFound());

        chamar(patch("/api/veiculos/" + veiculo + "/ativo"), motorista, "{\"ativo\": false}")
                .andExpect(status().isOk());
        chamar(post("/api/servicos"), cliente, solicitacaoJson(veiculo, "1800", "9"))
                .andExpect(status().isConflict());
        chamar(patch("/api/veiculos/" + veiculo + "/ativo"), motorista, "{\"ativo\": true}")
                .andExpect(status().isOk());

        disponibilidade(motorista, false);
        chamar(post("/api/servicos"), cliente, solicitacaoJson(veiculo, "1800", "9"))
                .andExpect(status().isConflict());
        disponibilidade(motorista, true);
        chamar(post("/api/servicos"), cliente, solicitacaoJson(veiculo, "1800", "9"))
                .andExpect(status().isCreated());
    }

    @Test
    void ninguemContrataOProprioVeiculo() throws Exception {
        String ambos = cadastrarMotoristaEDemandante("77900000003",
                "serv.ambos@teste-automatizado.local", -12.9714, -38.5014);
        long dele = criarVeiculo(ambos, "TSS2B02", "PICKUP", "700");

        chamar(post("/api/servicos"), ambos, solicitacaoJson(dele, "100", "1"))
                .andExpect(status().isBadRequest());
        // mas ele pode contratar o veículo de outro motorista
        chamar(post("/api/servicos"), ambos, solicitacaoJson(veiculo, "100", "1"))
                .andExpect(status().isCreated());
    }

    @Test
    void recusaCargaAcimaDaCapacidade() throws Exception {
        chamar(post("/api/servicos"), cliente, solicitacaoJson(veiculo, "5000.01", "9"))
                .andExpect(status().isBadRequest());
        chamar(post("/api/servicos"), cliente, solicitacaoJson(veiculo, "1000", "10.51"))
                .andExpect(status().isBadRequest());
        // no limite exato, aceita
        chamar(post("/api/servicos"), cliente, solicitacaoJson(veiculo, "5000", "10.5"))
                .andExpect(status().isCreated());
    }

    @Test
    void motoristaVeSomenteSolicitacoesPendentesDosSeusVeiculos() throws Exception {
        long pendente = solicitar(cliente, veiculo);
        long aceita = solicitar(cliente, veiculo);
        servicos.atualizarStatus(aceita, StatusServico.SOLICITADO, StatusServico.ACEITO, OffsetDateTime.now());

        String outro = cadastrarMotorista("77900000004", "serv.outro@teste-automatizado.local",
                -12.9714, -38.5014, true);
        long veiculoDeOutro = criarVeiculo(outro, "TSS3C03", "BAU", "3000");
        long doOutro = solicitar(cliente, veiculoDeOutro);

        assertThat(ids(chamar(get("/api/servicos/recebidas"), motorista).andExpect(status().isOk())))
                .containsExactly(pendente);
        assertThat(ids(chamar(get("/api/servicos/recebidas"), outro).andExpect(status().isOk())))
                .containsExactly(doOutro);

        String corpo = corpo(chamar(get("/api/servicos/recebidas"), motorista));
        assertThat(JsonPath.<java.util.List<Number>>read(corpo, "$[*].veiculo.id"))
                .extracting(Number::longValue).containsOnly(veiculo);

        chamar(get("/api/servicos/recebidas"), cliente).andExpect(status().isForbidden());
        chamar(get("/api/servicos/recebidas"), null).andExpect(status().isUnauthorized());
    }

    @Test
    void somenteOsParticipantesConsultamOServico() throws Exception {
        long id = solicitar(cliente, veiculo);
        String outroCliente = cadastrarCliente("77900000005", "serv.cliente2@teste-automatizado.local");
        String outroMotorista = cadastrarMotorista("77900000006", "serv.motorista2@teste-automatizado.local",
                -12.9714, -38.5014, true);

        chamar(get("/api/servicos/" + id), cliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meuPapel").value("DEMANDANTE"));
        chamar(get("/api/servicos/" + id), motorista)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meuPapel").value("MOTORISTA"))
                .andExpect(jsonPath("$.acoesPermitidas.length()").value(2))
                .andExpect(jsonPath("$.acoesPermitidas[0]").value("ACEITO"))
                .andExpect(jsonPath("$.acoesPermitidas[1]").value("RECUSADO"));

        chamar(get("/api/servicos/" + id), outroCliente).andExpect(status().isNotFound());
        chamar(get("/api/servicos/" + id), outroMotorista).andExpect(status().isNotFound());
        chamar(get("/api/servicos/" + id), null).andExpect(status().isUnauthorized());
        chamar(get("/api/servicos/999999999"), cliente).andExpect(status().isNotFound());
        chamar(get("/api/servicos/abc"), cliente).andExpect(status().isBadRequest());
    }

    @Test
    void listaOsServicosDoUsuarioComFiltros() throws Exception {
        long primeiro = solicitar(cliente, veiculo);
        long segundo = solicitar(cliente, veiculo);
        servicos.atualizarStatus(segundo, StatusServico.SOLICITADO, StatusServico.ACEITO, OffsetDateTime.now());

        assertThat(ids(chamar(get("/api/servicos"), cliente).andExpect(status().isOk())))
                .containsExactlyInAnyOrder(primeiro, segundo);
        assertThat(ids(chamar(get("/api/servicos").param("status", "ACEITO"), cliente)))
                .containsExactly(segundo);
        assertThat(ids(chamar(get("/api/servicos").param("como", "DEMANDANTE"), cliente)))
                .containsExactlyInAnyOrder(primeiro, segundo);
        assertThat(ids(chamar(get("/api/servicos").param("como", "MOTORISTA"), cliente))).isEmpty();
        assertThat(ids(chamar(get("/api/servicos").param("como", "MOTORISTA"), motorista)))
                .containsExactlyInAnyOrder(primeiro, segundo);

        // quem não participa não vê nada
        String outro = cadastrarCliente("77900000007", "serv.cliente3@teste-automatizado.local");
        assertThat(ids(chamar(get("/api/servicos"), outro))).isEmpty();

        chamar(get("/api/servicos").param("como", "AJUDANTE"), cliente).andExpect(status().isBadRequest());
        chamar(get("/api/servicos").param("status", "FOO"), cliente).andExpect(status().isBadRequest());
        chamar(get("/api/servicos"), null).andExpect(status().isUnauthorized());
    }

    // ---- mudança de status ----

    @Test
    void fluxoCompletoDaSolicitacaoAteAConclusao() throws Exception {
        long id = solicitar(cliente, veiculo);

        mudar(motorista, id, "ACEITO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEITO"))
                .andExpect(jsonPath("$.acoesPermitidas[0]").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$.acoesPermitidas[1]").value("CANCELADO"));
        // aceita, a solicitação sai da lista de pendentes do motorista
        assertThat(ids(chamar(get("/api/servicos/recebidas"), motorista))).isEmpty();
        chamar(get("/api/servicos/" + id), cliente)
                .andExpect(jsonPath("$.status").value("ACEITO"))
                .andExpect(jsonPath("$.acoesPermitidas.length()").value(1))
                .andExpect(jsonPath("$.acoesPermitidas[0]").value("CANCELADO"));

        mudar(motorista, id, "EM_ANDAMENTO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$.acoesPermitidas.length()").value(1))
                .andExpect(jsonPath("$.acoesPermitidas[0]").value("CONCLUIDO"));
        chamar(get("/api/servicos/" + id), cliente)
                .andExpect(jsonPath("$.acoesPermitidas.length()").value(0));

        mudar(motorista, id, "CONCLUIDO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"))
                .andExpect(jsonPath("$.acoesPermitidas.length()").value(0))
                .andExpect(jsonPath("$.atualizadoEm").exists());

        // o serviço concluído aparece no histórico dos dois
        assertThat(ids(chamar(get("/api/servicos").param("status", "CONCLUIDO"), cliente))).containsExactly(id);
        assertThat(ids(chamar(get("/api/servicos").param("status", "CONCLUIDO"), motorista))).containsExactly(id);
    }

    @Test
    void motoristaRecusaEARecusaEFinal() throws Exception {
        long id = solicitar(cliente, veiculo);

        mudar(motorista, id, "RECUSADO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADO"));

        mudar(motorista, id, "ACEITO").andExpect(status().isConflict());
        mudar(cliente, id, "CANCELADO").andExpect(status().isConflict());
        chamar(get("/api/servicos/" + id), cliente)
                .andExpect(jsonPath("$.status").value("RECUSADO"));
    }

    @Test
    void demandanteCancelaAntesDeIniciar() throws Exception {
        long pendente = solicitar(cliente, veiculo);
        mudar(cliente, pendente, "CANCELADO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        long aceito = solicitar(cliente, veiculo);
        mudar(motorista, aceito, "ACEITO").andExpect(status().isOk());
        mudar(cliente, aceito, "CANCELADO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        // cancelado é final
        mudar(motorista, aceito, "EM_ANDAMENTO").andExpect(status().isConflict());
    }

    @Test
    void motoristaSoCancelaDepoisDeAceitar() throws Exception {
        long id = solicitar(cliente, veiculo);

        mudar(motorista, id, "CANCELADO").andExpect(status().isForbidden());
        chamar(get("/api/servicos/" + id), motorista)
                .andExpect(jsonPath("$.status").value("SOLICITADO"));

        mudar(motorista, id, "ACEITO").andExpect(status().isOk());
        mudar(motorista, id, "CANCELADO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
    }

    @Test
    void ninguemCancelaUmServicoEmAndamento() throws Exception {
        long id = solicitar(cliente, veiculo);
        mudar(motorista, id, "ACEITO").andExpect(status().isOk());
        mudar(motorista, id, "EM_ANDAMENTO").andExpect(status().isOk());

        mudar(cliente, id, "CANCELADO").andExpect(status().isConflict());
        mudar(motorista, id, "CANCELADO").andExpect(status().isConflict());
        chamar(get("/api/servicos/" + id), cliente)
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
    }

    @Test
    void demandanteNaoFazOQueECompetenciaDoMotorista() throws Exception {
        long id = solicitar(cliente, veiculo);

        mudar(cliente, id, "ACEITO").andExpect(status().isForbidden());
        mudar(cliente, id, "RECUSADO").andExpect(status().isForbidden());
        mudar(motorista, id, "ACEITO").andExpect(status().isOk());
        mudar(cliente, id, "EM_ANDAMENTO").andExpect(status().isForbidden());
        mudar(motorista, id, "EM_ANDAMENTO").andExpect(status().isOk());
        mudar(cliente, id, "CONCLUIDO").andExpect(status().isForbidden());
        chamar(get("/api/servicos/" + id), cliente)
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
    }

    @Test
    void quemNaoParticipaNaoMudaOStatus() throws Exception {
        long id = solicitar(cliente, veiculo);
        String outroCliente = cadastrarCliente("77900000008", "serv.cliente4@teste-automatizado.local");
        String outroMotorista = cadastrarMotorista("77900000009", "serv.motorista3@teste-automatizado.local",
                -12.9714, -38.5014, true);

        mudar(outroCliente, id, "CANCELADO").andExpect(status().isNotFound());
        mudar(outroMotorista, id, "ACEITO").andExpect(status().isNotFound());
        mudar(null, id, "ACEITO").andExpect(status().isUnauthorized());
        mudar(motorista, 999999999L, "ACEITO").andExpect(status().isNotFound());
        chamar(get("/api/servicos/" + id), cliente)
                .andExpect(jsonPath("$.status").value("SOLICITADO"));
    }

    @Test
    void recusaMudancasForaDoFluxoEPedidosInvalidos() throws Exception {
        long id = solicitar(cliente, veiculo);

        mudar(motorista, id, "EM_ANDAMENTO").andExpect(status().isConflict());
        mudar(motorista, id, "CONCLUIDO").andExpect(status().isConflict());
        mudar(motorista, id, "SOLICITADO").andExpect(status().isConflict());
        mudar(motorista, id, "ACEITO").andExpect(status().isOk());
        mudar(motorista, id, "ACEITO").andExpect(status().isConflict());

        chamar(patch("/api/servicos/" + id + "/status"), motorista, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.status").exists());
        chamar(patch("/api/servicos/" + id + "/status"), motorista, "{\"status\": null}")
                .andExpect(status().isBadRequest());
        mudar(motorista, id, "FOO").andExpect(status().isBadRequest());
        chamar(patch("/api/servicos/abc/status"), motorista, "{\"status\": \"ACEITO\"}")
                .andExpect(status().isBadRequest());
    }

    private ResultActions mudar(String token, long id, String novoStatus) throws Exception {
        return chamar(patch("/api/servicos/" + id + "/status"), token,
                "{\"status\": \"" + novoStatus + "\"}");
    }

    // ---- apoio ----

    private long solicitar(String token, long veiculoId) throws Exception {
        String resposta = corpo(chamar(post("/api/servicos"), token, solicitacaoJson(veiculoId, "1800", "9"))
                .andExpect(status().isCreated()));
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private void disponibilidade(String token, boolean disponivel) throws Exception {
        chamar(put("/api/usuarios/me/motorista"), token, """
                {"cnhNumero": "12345678901", "cnhCategoria": "C", "cnhValidade": "2030-01-31",
                 "cidade": "Salvador", "estado": "BA", "disponivel": %s}
                """.formatted(disponivel)).andExpect(status().isOk());
    }

    private static String dataFutura() {
        return DATA_FUTURA;
    }

    private static final String DATA_FUTURA =
            DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(OffsetDateTime.now().plusDays(3));

    private static String solicitacaoJson(long veiculoId, String pesoKg, String volumeM3) {
        return """
                {"veiculoId": %s, "tipoCarga": "Mudanca residencial",
                 "descricaoCarga": "Apartamento de 2 quartos", "pesoKg": %s, "volumeM3": %s,
                 "origemEndereco": "Rua A, 10, Salvador",
                 "origemLatitude": -12.9714, "origemLongitude": -38.5014,
                 "destinoEndereco": "Rua B, 20, Camacari",
                 "destinoLatitude": -12.6975, "destinoLongitude": -38.3247,
                 "dataAgendada": "%s", "precisaAjudante": true, "valorAcordado": 650.00}
                """.formatted(veiculoId, pesoKg, volumeM3, DATA_FUTURA);
    }
}
