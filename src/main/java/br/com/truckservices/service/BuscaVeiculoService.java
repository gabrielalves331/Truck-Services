package br.com.truckservices.service;

import br.com.truckservices.dto.veiculo.VeiculoResumoResponse;
import br.com.truckservices.exception.NegocioException;
import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.TipoVeiculo;
import br.com.truckservices.repository.VeiculoRepository;
import br.com.truckservices.repository.VeiculoRepository.VeiculoProximo;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Busca de veículos. Reaproveita as consultas do VeiculoRepository:
 * com coordenadas usa a consulta PostGIS; sem elas, a consulta comum.
 */
@Service
public class BuscaVeiculoService {

    static final int LIMITE_DE_RESULTADOS = 50;
    static final int LIMITE_DE_CANDIDATOS = 200;
    static final double RAIO_PADRAO_KM = 20;
    static final double RAIO_MAXIMO_KM = 200;

    private final VeiculoRepository veiculos;
    private final VeiculoService veiculoService;

    public BuscaVeiculoService(VeiculoRepository veiculos, VeiculoService veiculoService) {
        this.veiculos = veiculos;
        this.veiculoService = veiculoService;
    }

    /**
     * Só aparecem veículos ativos de motoristas ativos e disponíveis,
     * sem os do próprio usuário. O raio só vale quando há coordenadas.
     */
    @Transactional(readOnly = true)
    public List<VeiculoResumoResponse> pesquisar(Long usuarioId, List<TipoVeiculo> tipos,
            BigDecimal capacidadeMin, Double latitude, Double longitude, Double raioKm) {
        validar(capacidadeMin, latitude, longitude, raioKm);
        List<TipoVeiculo> tiposDaBusca = tipos == null || tipos.isEmpty()
                ? List.of(TipoVeiculo.values()) : tipos;
        BigDecimal minimo = capacidadeMin == null ? BigDecimal.ZERO : capacidadeMin;

        Map<Long, Double> distanciasKm = new HashMap<>();
        List<Veiculo> encontrados;
        if (latitude == null) {
            encontrados = veiculos.pesquisar(tiposDaBusca, minimo);
        } else {
            double raioMetros = (raioKm == null ? RAIO_PADRAO_KM : raioKm) * 1000;
            List<String> nomes = tiposDaBusca.stream().map(Enum::name).toList();
            List<Long> ordem = new ArrayList<>();
            for (VeiculoProximo proximo : veiculos
                    .pesquisarProximos(latitude, longitude, raioMetros, nomes, minimo).stream()
                    .limit(LIMITE_DE_CANDIDATOS).toList()) {
                ordem.add(proximo.getVeiculoId());
                distanciasKm.put(proximo.getVeiculoId(),
                        Math.round(proximo.getDistanciaMetros() / 100.0) / 10.0);
            }
            if (ordem.isEmpty()) {
                return List.of();
            }
            Map<Long, Veiculo> porId = new HashMap<>();
            for (Veiculo veiculo : veiculos.findByIdIn(ordem)) {
                porId.put(veiculo.getId(), veiculo);
            }
            // a consulta já veio do mais perto para o mais longe; a ordem é mantida
            encontrados = ordem.stream().map(porId::get).filter(Objects::nonNull).toList();
        }

        List<Veiculo> visiveis = encontrados.stream()
                .filter(veiculo -> !veiculo.getProprietario().getId().equals(usuarioId))
                .limit(LIMITE_DE_RESULTADOS)
                .toList();
        return veiculoService.resumir(visiveis, distanciasKm, true);
    }

    private static void validar(BigDecimal capacidadeMin, Double latitude, Double longitude,
            Double raioKm) {
        if ((latitude == null) != (longitude == null)) {
            throw NegocioException.invalido("Informe latitude e longitude juntas.");
        }
        // a forma negada também recusa NaN
        if (latitude != null && !(latitude >= -90 && latitude <= 90
                && longitude >= -180 && longitude <= 180)) {
            throw NegocioException.invalido("Latitude ou longitude fora do intervalo válido.");
        }
        if (raioKm != null && !(raioKm >= 1 && raioKm <= RAIO_MAXIMO_KM)) {
            throw NegocioException.invalido("O raio deve ficar entre 1 e 200 km.");
        }
        if (capacidadeMin != null && capacidadeMin.signum() < 0) {
            throw NegocioException.invalido("A capacidade mínima não pode ser negativa.");
        }
    }
}
