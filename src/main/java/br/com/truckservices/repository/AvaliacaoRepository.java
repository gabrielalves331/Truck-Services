package br.com.truckservices.repository;

import br.com.truckservices.model.Avaliacao;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {

    boolean existsByServicoIdAndAvaliadorId(Long servicoId, Long avaliadorId);

    @EntityGraph(attributePaths = "avaliador")
    List<Avaliacao> findByAvaliadoIdOrderByCriadoEmDesc(Long avaliadoId);

    long countByAvaliadoId(Long avaliadoId);

    /** Retorna null quando a pessoa ainda não tem avaliações. */
    @Query("select avg(a.nota) from Avaliacao a where a.avaliado.id = :avaliadoId")
    Double calcularMedia(@Param("avaliadoId") Long avaliadoId);
}
