package ar.mirbla.cotizador.admin.repository;

import ar.mirbla.cotizador.admin.entity.ClienteFinal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositorio JPA para {@link ClienteFinal}.
 */
public interface ClienteFinalRepository extends JpaRepository<ClienteFinal, Integer> {

    List<ClienteFinal> findByActivoTrueOrderByRazonSocial();
}
