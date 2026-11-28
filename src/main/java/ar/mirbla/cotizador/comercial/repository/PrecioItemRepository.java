package ar.mirbla.cotizador.comercial.repository;

import ar.mirbla.cotizador.comercial.entity.PrecioItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para {@link PrecioItem}.
 */
public interface PrecioItemRepository extends JpaRepository<PrecioItem, Integer> {

    /**
     * Devuelve todos los precios de una oferta comercial.
     *
     * @param ofertaComercialId id de la oferta comercial
     * @return lista de precios
     */
    List<PrecioItem> findByOfertaComercialId(Integer ofertaComercialId);

    /**
     * Busca el precio de un ítem específico dentro de una oferta.
     *
     * @param ofertaComercialId id de la oferta comercial
     * @param itemId            id del ítem
     * @return precio, si existe
     */
    Optional<PrecioItem> findByOfertaComercialIdAndItemId(Integer ofertaComercialId, Integer itemId);
}
