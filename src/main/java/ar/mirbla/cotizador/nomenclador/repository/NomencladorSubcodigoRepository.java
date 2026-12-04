package ar.mirbla.cotizador.nomenclador.repository;

import ar.mirbla.cotizador.nomenclador.entity.NomencladorSubcodigo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NomencladorSubcodigoRepository extends JpaRepository<NomencladorSubcodigo, Integer> {

    List<NomencladorSubcodigo> findAllByOrderByOrden();

    List<NomencladorSubcodigo> findByListaIdOrderByOrden(Integer listaId);

    boolean existsByListaIdAndCodigoIgnoreCase(Integer listaId, String codigo);

    java.util.Optional<NomencladorSubcodigo> findByListaIdAndCodigoIgnoreCase(Integer listaId, String codigo);
}
