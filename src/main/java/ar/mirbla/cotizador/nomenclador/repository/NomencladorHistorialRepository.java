package ar.mirbla.cotizador.nomenclador.repository;

import ar.mirbla.cotizador.nomenclador.entity.NomencladorHistorial;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NomencladorHistorialRepository extends JpaRepository<NomencladorHistorial, Long> {

    Page<NomencladorHistorial> findAllByOrderByFechaDesc(Pageable pageable);
}
