package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.PlantillaFamilia;
import ar.mirbla.cotizador.catalogo.entity.PlantillaFamiliaId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantillaFamiliaRepository extends JpaRepository<PlantillaFamilia, PlantillaFamiliaId> {
    List<PlantillaFamilia> findByPlantillaId(String plantillaId);
}
