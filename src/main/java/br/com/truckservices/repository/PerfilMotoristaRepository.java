package br.com.truckservices.repository;

import br.com.truckservices.model.PerfilMotorista;
import org.springframework.data.jpa.repository.JpaRepository;

/** A chave é o id do usuário: findById(usuarioId) já resolve. */
public interface PerfilMotoristaRepository extends JpaRepository<PerfilMotorista, Long> {
}
