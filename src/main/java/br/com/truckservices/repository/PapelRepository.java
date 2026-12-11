package br.com.truckservices.repository;

import br.com.truckservices.model.Papel;
import br.com.truckservices.model.enums.NomePapel;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PapelRepository extends JpaRepository<Papel, Short> {

    Optional<Papel> findByNome(NomePapel nome);
}
