package ar.mirbla.cotizador.admin.repository;

import ar.mirbla.cotizador.admin.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para {@link Cliente}.
 */
public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    List<Cliente> findByActivoTrueOrderByRazonSocial();

    Optional<Cliente> findFirstByActivoTrueAndRazonSocialIgnoreCase(String razonSocial);

    Optional<Cliente> findFirstByActivoTrueAndCuit(String cuit);
}
