package ar.mirbla.cotizador.admin.repository;

import ar.mirbla.cotizador.admin.entity.NotaBiblioteca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositorio JPA para {@link NotaBiblioteca}.
 */
public interface NotaBibliotecaRepository extends JpaRepository<NotaBiblioteca, Integer> {

    List<NotaBiblioteca> findByActivoTrueOrderByTitulo();

    List<NotaBiblioteca> findByActivoTrueAndTipoOrderByTitulo(String tipo);
}
