package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.PlantillaBloque;
import ar.mirbla.cotizador.catalogo.entity.PlantillaBloqueId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantillaBloqueRepository extends JpaRepository<PlantillaBloque, PlantillaBloqueId> {
    List<PlantillaBloque> findByPlantillaIdOrderByOrden(String plantillaId);
}
