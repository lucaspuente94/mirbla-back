package ar.mirbla.cotizador.auth.repository;

import ar.mirbla.cotizador.auth.entity.RefreshTokenRevocado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositorio JPA para la blocklist de refresh tokens revocados.
 */
public interface RefreshTokenRevocadoRepository extends JpaRepository<RefreshTokenRevocado, UUID> {

    /**
     * Verifica si un JTI específico ya fue revocado.
     *
     * @param jti identificador único del JWT
     * @return true si el token está revocado
     */
    boolean existsByJti(UUID jti);
}
