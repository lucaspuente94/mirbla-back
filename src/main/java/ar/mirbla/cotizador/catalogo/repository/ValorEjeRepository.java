package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.ValorEje;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ValorEjeRepository extends JpaRepository<ValorEje, String> {
    List<ValorEje> findByEjeIdAndActivoTrueOrderByOrden(String ejeId);
    List<ValorEje> findByActivoTrue();

    @Query(value = "SELECT EXISTS(SELECT 1 FROM item_opcion WHERE valor_eje_id = :id)", nativeQuery = true)
    boolean esUsadoPorItems(@Param("id") String id);

    @Query(value = "SELECT EXISTS(SELECT 1 FROM eje WHERE valor_default_id = :id AND activo) "
            + "OR EXISTS(SELECT 1 FROM plantilla_eje WHERE default_valor_id = :id)", nativeQuery = true)
    boolean esValorPorDefecto(@Param("id") String id);
}
