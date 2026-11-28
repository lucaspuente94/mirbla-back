package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.TablaDesempeno;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TablaDesempenoRepository extends JpaRepository<TablaDesempeno, Integer> {
    List<TablaDesempeno> findByModeloId(String modeloId);
}
