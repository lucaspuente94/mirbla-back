package ar.mirbla.cotizador.auth.repository;

import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("select count(u) > 0 from Usuario u where u.activo = true and :rol member of u.roles and u.id <> :id")
    boolean hayOtroActivoConRol(@Param("rol") Rol rol, @Param("id") Integer id);
}
