package ar.mirbla.cotizador.cotizacion.repository;

import ar.mirbla.cotizador.cotizacion.entity.Cotizacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repositorio JPA para {@link Cotizacion}.
 */
public interface CotizacionRepository extends JpaRepository<Cotizacion, Integer> {

    Page<Cotizacion> findByEstadoIn(List<String> estados, Pageable pageable);

    Page<Cotizacion> findByCreadoPorId(Integer usuarioId, Pageable pageable);

    /**
     * Búsqueda con filtros combinados opcionales.
     * El parámetro {@code q} busca en {@code referencia_interna}, {@code proyecto}
     * y en la razón social del cliente (subconsulta a la tabla {@code cliente}).
     * Los parámetros null se ignoran en el filtrado.
     * Usa native query para evitar problemas de inferencia de tipo con NULL en JPQL + PostgreSQL.
     */
    @Query(value = """
            SELECT * FROM cotizacion c
            WHERE (:estado IS NULL OR c.estado = :estado)
              AND (:tecnicoId IS NULL OR c.creado_por = :tecnicoId)
              AND (:clienteId IS NULL OR c.cliente_id = :clienteId)
              AND (:q IS NULL
                   OR LOWER(COALESCE(c.referencia_interna,'')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(c.proyecto,'')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR EXISTS (
                       SELECT 1 FROM cliente cl
                       WHERE cl.id = c.cliente_id
                         AND LOWER(COALESCE(cl.razon_social,'')) LIKE LOWER(CONCAT('%', :q, '%'))
                   ))
            ORDER BY c.actualizado_at DESC
            """,
            countQuery = """
            SELECT COUNT(*) FROM cotizacion c
            WHERE (:estado IS NULL OR c.estado = :estado)
              AND (:tecnicoId IS NULL OR c.creado_por = :tecnicoId)
              AND (:clienteId IS NULL OR c.cliente_id = :clienteId)
              AND (:q IS NULL
                   OR LOWER(COALESCE(c.referencia_interna,'')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(c.proyecto,'')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR EXISTS (
                       SELECT 1 FROM cliente cl
                       WHERE cl.id = c.cliente_id
                         AND LOWER(COALESCE(cl.razon_social,'')) LIKE LOWER(CONCAT('%', :q, '%'))
                   ))
            """,
            nativeQuery = true)
    Page<Cotizacion> buscarConFiltros(
            @Param("estado") String estado,
            @Param("tecnicoId") Integer tecnicoId,
            @Param("clienteId") Integer clienteId,
            @Param("q") String q,
            Pageable pageable
    );
}
