package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.FamiliaBomba;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FamiliaBombaRepository extends JpaRepository<FamiliaBomba, String> {
    List<FamiliaBomba> findByActivoTrue();

    /** Verifica si la familia tiene modelos activos. */
    @Query(value = "SELECT EXISTS(SELECT 1 FROM modelo_bomba WHERE familia_id = :familiaId AND activo = true)", nativeQuery = true)
    boolean tieneModelosActivos(@Param("familiaId") String familiaId);
}
