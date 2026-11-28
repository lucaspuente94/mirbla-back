package ar.mirbla.cotizador.admin.repository;

import ar.mirbla.cotizador.admin.entity.Contacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositorio JPA para {@link Contacto}.
 */
public interface ContactoRepository extends JpaRepository<Contacto, Integer> {

    List<Contacto> findByClienteId(Integer clienteId);
}
