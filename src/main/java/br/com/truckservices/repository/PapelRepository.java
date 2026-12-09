
package br.com.truckservices.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import br.com.truckservices.model.Papel;

public interface PapelRepository extends JpaRepository<Papel, Short> {
}
