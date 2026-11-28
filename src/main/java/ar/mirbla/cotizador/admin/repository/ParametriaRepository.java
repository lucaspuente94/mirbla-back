package ar.mirbla.cotizador.admin.repository;

import ar.mirbla.cotizador.admin.entity.Parametria;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para {@link Parametria}.
 */
public interface ParametriaRepository extends JpaRepository<Parametria, String> {
}
