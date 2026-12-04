package ar.mirbla.cotizador.nomenclador.repository;

import ar.mirbla.cotizador.nomenclador.entity.NomencladorCodigo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NomencladorCodigoRepository extends JpaRepository<NomencladorCodigo, String> {

    List<NomencladorCodigo> findAllByOrderByOrden();

    List<NomencladorCodigo> findByPosicionIdOrderByOrden(String posicionId);

    List<NomencladorCodigo> findByListaSubId(Integer listaSubId);
}
