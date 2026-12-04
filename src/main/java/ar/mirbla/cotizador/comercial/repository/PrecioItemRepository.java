package ar.mirbla.cotizador.comercial.repository;

import ar.mirbla.cotizador.comercial.entity.PrecioItem;
import ar.mirbla.cotizador.comercial.dto.PrecioSugerido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * Para cada ítem de la cotización, el precio de la oferta generada más reciente
     * con el mismo producto, código de configuración y título.
     */
    @Query(value = """
            SELECT DISTINCT ON (actual.id)
                   actual.id                      AS itemId,
                   pi.precio_unitario             AS precio,
                   CAST(oc.moneda AS text)        AS moneda,
                   cl.razon_social                AS cliente,
                   to_char(c.fecha, 'YYYY-MM-DD') AS fecha,
                   c.referencia_interna           AS referencia
            FROM item actual
            JOIN item previo ON previo.plantilla_id = actual.plantilla_id
                 AND previo.codigo_configuracion_generado IS NOT DISTINCT FROM actual.codigo_configuracion_generado
                 AND previo.titulo IS NOT DISTINCT FROM actual.titulo
            JOIN cotizacion c ON c.id = previo.cotizacion_id
                 AND c.estado = 'generada' AND c.id <> actual.cotizacion_id
            JOIN oferta_comercial oc ON oc.cotizacion_id = c.id
            JOIN precio_item pi ON pi.oferta_comercial_id = oc.id
                 AND pi.item_id = previo.id AND pi.precio_unitario IS NOT NULL
            LEFT JOIN cliente cl ON cl.id = c.cliente_id
            WHERE actual.cotizacion_id = :cotizacionId
            ORDER BY actual.id, c.actualizado_at DESC
            """, nativeQuery = true)
    List<PrecioSugerido> sugerenciasPara(@Param("cotizacionId") Integer cotizacionId);
}
