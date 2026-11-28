package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.Bloque;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BloqueRepository extends JpaRepository<Bloque, String> {
    List<Bloque> findByActivoTrue();

    /** Verifica si alguna plantilla referencia el bloque. */
    @Query(value = "SELECT EXISTS(SELECT 1 FROM plantilla_bloque WHERE bloque_id = :bloqueId)", nativeQuery = true)
    boolean esUsadoPorPlantillas(@Param("bloqueId") String bloqueId);
}
