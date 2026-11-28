package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.VarianteBloque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VarianteBloqueRepository extends JpaRepository<VarianteBloque, Integer> {
    List<VarianteBloque> findByBloqueIdOrderByOrden(String bloqueId);
}
