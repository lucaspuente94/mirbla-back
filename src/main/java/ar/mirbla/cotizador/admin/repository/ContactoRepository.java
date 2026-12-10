package ar.mirbla.cotizador.admin.repository;

import ar.mirbla.cotizador.admin.entity.Contacto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repositorio JPA para {@link Contacto}.
 */
public interface ContactoRepository extends JpaRepository<Contacto, Integer> {

    List<Contacto> findByClienteId(Integer clienteId);

    @Query(value = "SELECT EXISTS(SELECT 1 FROM cotizacion WHERE contacto_id = :contactoId)", nativeQuery = true)
    boolean estaEnCotizaciones(@Param("contactoId") Integer contactoId);
}
