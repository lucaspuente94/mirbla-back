package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.Eje;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EjeRepository extends JpaRepository<Eje, String> {
    List<Eje> findByActivoTrueOrderByPosicionNomenclador();

    /** Verifica si el eje tiene item_opcion activas (cotizaciones que lo usan). */
    @Query(value = "SELECT EXISTS(SELECT 1 FROM item_opcion WHERE eje_id = :ejeId)", nativeQuery = true)
    boolean tieneItemOpcionActivos(@Param("ejeId") String ejeId);
}
