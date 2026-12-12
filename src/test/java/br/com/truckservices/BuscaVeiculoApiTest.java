package br.com.truckservices;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Busca de veículos por tipo, capacidade e proximidade.
 * Os testes conferem apenas os veículos criados aqui, pois o banco pode ter outros.
 */
class BuscaVeiculoApiTest extends ApiTestBase {

    // Salvador (referência da busca), Camaçari (~36 km) e São Paulo (muito longe)
    private static final double SSA_LAT = -12.9714;
    private static final double SSA_LNG = -38.5014;
    private static final double CAM_LAT = -12.6975;
    private static final double CAM_LNG = -38.3247;
    private static final double SP_LAT = -23.5505;
    private static final double SP_LNG = -46.6333;

    private static final String FOTO = "https://exemplo.com/fotos/capa.jpg";

    private String motoristaSalvador;
    private String cliente;
    private long baUSalvador;
    private long pickupSalvador;
    private long carroceriaCamacari;
    private long bauSaoPaulo;
    private long bauIndisponivel;
    private long bauInativo;

    @BeforeEach
    void criarCenario() throws Exception {
        motoristaSalvador = cadastrarMotorista("77800000001", "busca.ssa@teste-automatizado.local",
                SSA_LAT, SSA_LNG, true);
        String camacari = cadastrarMotorista("77800000002", "busca.cam@teste-automatizado.local",
                CAM_LAT, CAM_LNG, true);
        String saoPaulo = cadastrarMotorista("77800000003", "busca.sp@teste-automatizado.local",
                SP_LAT, SP_LNG, true);
        String indisponivel = cadastrarMotorista("77800000004", "busca.ind@teste-automatizado.local",
                SSA_LAT, SSA_LNG, false);
        cliente = cadastrarCliente("77800000005", "busca.cliente@teste-automatizado.local");

        baUSalvador = criarVeiculo(motoristaSalvador, "TSB1A01", "BAU", "5000");
        pickupSalvador = criarVeiculo(motoristaSalvador, "TSB1A02", "PICKUP", "700");
        bauInativo = criarVeiculo(motoristaSalvador, "TSB1A03", "BAU", "9000");
        carroceriaCamacari = criarVeiculo(camacari, "TSB2B01", "CARROCERIA", "6000");
        bauSaoPaulo = criarVeiculo(saoPaulo, "TSB3C01", "BAU", "3500");
        bauIndisponivel = criarVeiculo(indisponivel, "TSB4D01", "BAU", "4000");

        chamar(patch("/api/veiculos/" + bauInativo + "/ativo"), motoristaSalvador,
                "{\"ativo\": false}").andExpect(status().isOk());
        chamar(post("/api/veiculos/" + baUSalvador + "/fotos"), motoristaSalvador,
                fotoJson(FOTO, true)).andExpect(status().isCreated());
        em.flush();
    }

    @Test
    void semFiltrosMostraApenasVeiculosAtivosDeMotoristasDisponiveis() throws Exception {
        ResultActions resposta = buscar(cliente, "").andExpect(status().isOk());
        String json = corpo(resposta);
        List<Number> codigos = JsonPath.read(json, "$[*].id");
        List<Long> ids = codigos.stream().map(Number::longValue).toList();

        assertThat(ids).contains(baUSalvador, pickupSalvador, carroceriaCamacari, bauSaoPaulo)
                .doesNotContain(bauInativo, bauIndisponivel);
        // sem coordenadas não há distância
        List<Object> distancias = JsonPath.read(json, "$[*].distanciaKm");
        assertThat(distancias).containsOnlyNulls();
    }

    @Test
    void resultadoTrazFotoDeCapaEDadosPublicosDoMotorista() throws Exception {
        String json = corpo(buscar(cliente, "").andExpect(status().isOk()));

        List<String> capas = JsonPath.read(json, "$[?(@.id == " + baUSalvador + ")].fotoPrincipalUrl");
        assertThat(capas).containsExactly(FOTO);
        List<Object> nomes = JsonPath.read(json, "$[?(@.id == " + baUSalvador + ")].motorista.nome");
        assertThat(nomes).hasSize(1);
        assertThat(json).doesNotContain("77800000001").doesNotContain("busca.ssa@");
    }

    @Test
    void comCoordenadasOrdenaDoMaisPertoParaOMaisLonge() throws Exception {
        String json = corpo(buscar(cliente, "latitude=" + SSA_LAT + "&longitude=" + SSA_LNG + "&raioKm=60")
                .andExpect(status().isOk()));
        List<Number> codigos = JsonPath.read(json, "$[*].id");
        List<Long> ids = codigos.stream().map(Number::longValue).toList();

        assertThat(ids).contains(baUSalvador, pickupSalvador, carroceriaCamacari)
                .doesNotContain(bauSaoPaulo, bauInativo, bauIndisponivel);
        assertThat(ids.indexOf(carroceriaCamacari))
                .isGreaterThan(ids.indexOf(baUSalvador))
                .isGreaterThan(ids.indexOf(pickupSalvador));

        List<Number> distancias = JsonPath.read(json, "$[*].distanciaKm");
        List<Double> km = distancias.stream().map(Number::doubleValue).toList();
        assertThat(km).isSorted();
        assertThat(km.get(ids.indexOf(carroceriaCamacari))).isBetween(30.0, 42.0);
    }

    @Test
    void raioMenorExcluiVeiculosMaisDistantes() throws Exception {
        List<Long> ids = ids(buscar(cliente,
                "latitude=" + SSA_LAT + "&longitude=" + SSA_LNG + "&raioKm=5").andExpect(status().isOk()));

        assertThat(ids).contains(baUSalvador, pickupSalvador).doesNotContain(carroceriaCamacari);
    }

    @Test
    void filtraPorTipo() throws Exception {
        String json = corpo(buscar(cliente, "tipo=PICKUP").andExpect(status().isOk()));
        List<String> tipos = JsonPath.read(json, "$[*].tipo");
        assertThat(tipos).isNotEmpty().containsOnly("PICKUP");

        List<Long> ids = ids(buscar(cliente, "tipo=PICKUP&tipo=CARROCERIA").andExpect(status().isOk()));
        assertThat(ids).contains(pickupSalvador, carroceriaCamacari).doesNotContain(baUSalvador);
    }

    @Test
    void filtraPorCapacidadeMinima() throws Exception {
        String json = corpo(buscar(cliente, "capacidadeMin=6000").andExpect(status().isOk()));
        List<Number> codigos = JsonPath.read(json, "$[*].id");
        List<Long> ids = codigos.stream().map(Number::longValue).toList();
        List<Number> capacidades = JsonPath.read(json, "$[*].capacidadeKg");

        assertThat(ids).contains(carroceriaCamacari)
                .doesNotContain(baUSalvador, pickupSalvador, bauSaoPaulo);
        assertThat(capacidades).allSatisfy(kg -> assertThat(kg.doubleValue()).isGreaterThanOrEqualTo(6000.0));
    }

    @Test
    void motoristaNaoVeOsPropriosVeiculos() throws Exception {
        List<Long> ids = ids(buscar(motoristaSalvador,
                "latitude=" + SSA_LAT + "&longitude=" + SSA_LNG + "&raioKm=60").andExpect(status().isOk()));

        assertThat(ids).contains(carroceriaCamacari).doesNotContain(baUSalvador, pickupSalvador);
    }

    @Test
    void raioSemCoordenadasEIgnorado() throws Exception {
        buscar(cliente, "raioKm=5").andExpect(status().isOk());
    }

    @Test
    void recusaFiltrosInvalidos() throws Exception {
        buscar(cliente, "latitude=-12.9").andExpect(status().isBadRequest());
        buscar(cliente, "longitude=-38.5").andExpect(status().isBadRequest());
        buscar(cliente, "latitude=100&longitude=0").andExpect(status().isBadRequest());
        buscar(cliente, "latitude=0&longitude=200").andExpect(status().isBadRequest());
        buscar(cliente, "latitude=-12.9&longitude=-38.5&raioKm=500").andExpect(status().isBadRequest());
        buscar(cliente, "latitude=-12.9&longitude=-38.5&raioKm=0").andExpect(status().isBadRequest());
        buscar(cliente, "capacidadeMin=-1").andExpect(status().isBadRequest());
        buscar(cliente, "tipo=FOGUETE").andExpect(status().isBadRequest());
        buscar(cliente, "latitude=abc&longitude=-38.5").andExpect(status().isBadRequest());
    }

    @Test
    void buscaExigeLogin() throws Exception {
        buscar(null, "").andExpect(status().isUnauthorized());
    }

    private ResultActions buscar(String token, String parametros) throws Exception {
        em.flush();
        return chamar(get("/api/veiculos" + (parametros.isEmpty() ? "" : "?" + parametros)), token);
    }
}
