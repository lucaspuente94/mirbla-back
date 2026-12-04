package ar.mirbla.cotizador.cotizacion.repository;

import ar.mirbla.cotizador.cotizacion.entity.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Integer>,
        JpaSpecificationExecutor<Auditoria> {

    Optional<Auditoria> findFirstByCotizacionIdOrderByIdDesc(Integer cotizacionId);

    List<Auditoria> findByCotizacionIdOrderByIdAsc(Integer cotizacionId);
}
