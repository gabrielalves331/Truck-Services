package br.com.truckservices.repository;

import br.com.truckservices.model.Servico;
import br.com.truckservices.model.enums.StatusServico;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServicoRepository extends JpaRepository<Servico, Long> {

    @EntityGraph(attributePaths = {"demandante", "motorista", "veiculo"})
    @Query("""
            select s from Servico s
            where s.demandante.id = :usuarioId or s.motorista.id = :usuarioId
            order by s.criadoEm desc
            """)
    List<Servico> listarDoUsuario(@Param("usuarioId") Long usuarioId);

    /** Solicitações recebidas pelo motorista, filtradas por status. */
    @EntityGraph(attributePaths = {"demandante", "motorista", "veiculo"})
    List<Servico> findByMotoristaIdAndStatusOrderByCriadoEmAsc(Long motoristaId, StatusServico status);

    /** Só devolve o serviço se o usuário participar dele. */
    @EntityGraph(attributePaths = {"demandante", "motorista", "veiculo"})
    @Query("""
            select s from Servico s
            where s.id = :id
              and (s.demandante.id = :usuarioId or s.motorista.id = :usuarioId)
            """)
    Optional<Servico> buscarDoParticipante(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    /**
     * Muda o status apenas se ele ainda for o esperado.
     * Retorna 0 quando outra ação chegou primeiro.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Servico s set s.status = :novo, s.atualizadoEm = :agora
            where s.id = :id and s.status = :atual
            """)
    int atualizarStatus(@Param("id") Long id,
                        @Param("atual") StatusServico atual,
                        @Param("novo") StatusServico novo,
                        @Param("agora") OffsetDateTime agora);
}
