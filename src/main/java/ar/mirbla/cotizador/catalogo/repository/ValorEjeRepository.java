package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.ValorEje;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ValorEjeRepository extends JpaRepository<ValorEje, String> {
    List<ValorEje> findByEjeIdAndActivoTrueOrderByOrden(String ejeId);
    List<ValorEje> findByActivoTrue();
}
