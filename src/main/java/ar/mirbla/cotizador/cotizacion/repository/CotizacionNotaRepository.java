package ar.mirbla.cotizador.cotizacion.repository;

import ar.mirbla.cotizador.cotizacion.entity.CotizacionNota;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositorio JPA para {@link CotizacionNota}.
 */
public interface CotizacionNotaRepository extends JpaRepository<CotizacionNota, Integer> {

    List<CotizacionNota> findByCotizacionIdOrderByOrden(Integer cotizacionId);

    void deleteByCotizacionId(Integer cotizacionId);
}
