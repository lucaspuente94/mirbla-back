package ar.mirbla.cotizador.cotizacion.repository;

import ar.mirbla.cotizador.cotizacion.entity.BloqueResuelto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositorio JPA para {@link BloqueResuelto}.
 */
public interface BloqueResueltoRepository extends JpaRepository<BloqueResuelto, Integer> {

    List<BloqueResuelto> findByItemIdOrderByOrden(Integer itemId);
}
