package ar.mirbla.cotizador.cotizacion.repository;

import ar.mirbla.cotizador.cotizacion.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositorio JPA para {@link Item}.
 */
public interface ItemRepository extends JpaRepository<Item, Integer> {

    List<Item> findByCotizacionIdOrderByOrden(Integer cotizacionId);

    long countByCotizacionId(Integer cotizacionId);
}
