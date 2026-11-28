package ar.mirbla.cotizador.auth.repository;

import ar.mirbla.cotizador.auth.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repositorio JPA para la entidad {@link Usuario}.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    /**
     * Busca un usuario activo por su email.
     *
     * @param email dirección de correo del usuario
     * @return Optional con el usuario si existe
     */
    Optional<Usuario> findByEmail(String email);
}
