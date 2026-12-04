package ar.mirbla.cotizador.nomenclador.repository;

import ar.mirbla.cotizador.nomenclador.entity.NomencladorPosicion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NomencladorPosicionRepository extends JpaRepository<NomencladorPosicion, String> {

    List<NomencladorPosicion> findAllByOrderByOrden();
}
