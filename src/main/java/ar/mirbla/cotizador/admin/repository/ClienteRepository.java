package ar.mirbla.cotizador.admin.repository;

import ar.mirbla.cotizador.admin.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repositorio JPA para {@link Cliente}.
 */
public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    List<Cliente> findByActivoTrueOrderByRazonSocial();

    /**
     * Verifica si el cliente tiene cotizaciones asociadas (activas o no).
     * Usado para impedir el borrado físico.
     */
    @Query(value = "SELECT EXISTS(SELECT 1 FROM cotizacion WHERE cliente_id = :clienteId)", nativeQuery = true)
    boolean tieneCotizaciones(@Param("clienteId") Integer clienteId);
}
