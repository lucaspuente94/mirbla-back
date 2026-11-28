package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.ModeloBomba;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ModeloBombaRepository extends JpaRepository<ModeloBomba, String> {
    List<ModeloBomba> findByFamiliaIdAndActivoTrue(String familiaId);
    List<ModeloBomba> findByActivoTrue();

    /** Verifica si el modelo tiene filas en tabla_desempeno. */
    @Query(value = "SELECT EXISTS(SELECT 1 FROM tabla_desempeno WHERE modelo_id = :modeloId)", nativeQuery = true)
    boolean tieneTablaDesempeno(@Param("modeloId") String modeloId);
}
