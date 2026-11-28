package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.PlantillaEje;
import ar.mirbla.cotizador.catalogo.entity.PlantillaEjeId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantillaEjeRepository extends JpaRepository<PlantillaEje, PlantillaEjeId> {
    List<PlantillaEje> findByPlantillaIdOrderByOrden(String plantillaId);
}
