package br.com.truckservices.repository;

import br.com.truckservices.model.Mensagem;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MensagemRepository extends JpaRepository<Mensagem, Long> {

    @EntityGraph(attributePaths = "remetente")
    List<Mensagem> findByServicoIdOrderByEnviadaEmAscIdAsc(Long servicoId);

    /** Marca como lidas as mensagens enviadas pela outra pessoa. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Mensagem m set m.lida = true
            where m.servico.id = :servicoId and m.remetente.id <> :leitorId and m.lida = false
            """)
    int marcarComoLidas(@Param("servicoId") Long servicoId, @Param("leitorId") Long leitorId);
}
