package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.PlantillaNodo;
import ar.mirbla.cotizador.catalogo.entity.PlantillaNodoId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantillaNodoRepository extends JpaRepository<PlantillaNodo, PlantillaNodoId> {
    List<PlantillaNodo> findAll();
    void deleteByPlantillaIdAndNodoId(String plantillaId, String nodoId);
}
