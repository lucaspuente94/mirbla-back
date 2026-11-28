package ar.mirbla.cotizador.cotizacion.repository;

import ar.mirbla.cotizador.cotizacion.entity.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Integer>,
        JpaSpecificationExecutor<Auditoria> {
}
