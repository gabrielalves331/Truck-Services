package br.com.truckservices.repository;

import br.com.truckservices.model.Pagamento;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    Optional<Pagamento> findByServicoId(Long servicoId);

    boolean existsByServicoId(Long servicoId);
}
