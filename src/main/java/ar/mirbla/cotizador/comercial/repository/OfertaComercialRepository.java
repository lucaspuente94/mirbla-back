package ar.mirbla.cotizador.comercial.repository;

import ar.mirbla.cotizador.comercial.entity.OfertaComercial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repositorio JPA para {@link OfertaComercial}.
 */
public interface OfertaComercialRepository extends JpaRepository<OfertaComercial, Integer> {

    /**
     * Busca la oferta comercial asociada a una cotización.
     *
     * @param cotizacionId id de la cotización
     * @return la oferta, si existe
     */
    Optional<OfertaComercial> findByCotizacionId(Integer cotizacionId);
}
