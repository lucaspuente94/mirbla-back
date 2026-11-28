package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.PlantillaSistema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PlantillaSistemaRepository extends JpaRepository<PlantillaSistema, String> {
    List<PlantillaSistema> findByActivoTrue();

    /** Verifica si hay cotizaciones activas que usen la plantilla. */
    @Query(value = "SELECT EXISTS(SELECT 1 FROM item WHERE plantilla_id = :plantillaId)", nativeQuery = true)
    boolean tieneItemsActivos(@Param("plantillaId") String plantillaId);
}
