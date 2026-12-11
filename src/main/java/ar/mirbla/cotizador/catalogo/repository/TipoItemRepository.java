package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.TipoItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TipoItemRepository extends JpaRepository<TipoItem, Integer> {
    List<TipoItem> findByActivoTrue();

    boolean existsBySlug(String slug);

    /** Verifica si el tipo tiene plantillas activas. */
    @Query(value = "SELECT EXISTS(SELECT 1 FROM plantilla_sistema WHERE tipo_item_id = :tipoId AND activo = true)", nativeQuery = true)
    boolean tieneItemsActivos(@Param("tipoId") Integer tipoId);
}
