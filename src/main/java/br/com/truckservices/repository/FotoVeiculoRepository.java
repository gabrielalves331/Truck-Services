package br.com.truckservices.repository;

import br.com.truckservices.model.FotoVeiculo;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoVeiculoRepository extends JpaRepository<FotoVeiculo, Long> {

    List<FotoVeiculo> findByVeiculoIdOrderByPrincipalDescIdAsc(Long veiculoId);

    /** Fotos de capa de uma lista de resultados, em uma só consulta. */
    List<FotoVeiculo> findByVeiculoIdInAndPrincipalTrue(Collection<Long> veiculoIds);

    boolean existsByVeiculoIdAndPrincipalTrue(Long veiculoId);

    long countByVeiculoId(Long veiculoId);

    Optional<FotoVeiculo> findByVeiculoIdAndPrincipalTrue(Long veiculoId);

    /** Só devolve a foto se ela pertencer ao veículo informado. */
    Optional<FotoVeiculo> findByIdAndVeiculoId(Long id, Long veiculoId);
}
