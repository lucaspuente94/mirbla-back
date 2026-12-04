package ar.mirbla.cotizador.nomenclador.repository;

import ar.mirbla.cotizador.nomenclador.entity.NomencladorListaSub;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NomencladorListaSubRepository extends JpaRepository<NomencladorListaSub, Integer> {

    boolean existsByNombreIgnoreCase(String nombre);

    java.util.Optional<NomencladorListaSub> findByNombreIgnoreCase(String nombre);
}
