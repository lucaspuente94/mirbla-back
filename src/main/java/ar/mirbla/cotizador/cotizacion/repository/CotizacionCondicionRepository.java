package ar.mirbla.cotizador.cotizacion.repository;

import ar.mirbla.cotizador.cotizacion.entity.CotizacionCondicion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositorio JPA para {@link CotizacionCondicion}.
 */
public interface CotizacionCondicionRepository extends JpaRepository<CotizacionCondicion, Integer> {

    List<CotizacionCondicion> findByCotizacionIdOrderByOrden(Integer cotizacionId);

    void deleteByCotizacionId(Integer cotizacionId);
}
