package ar.mirbla.cotizador.admin.dto;

import ar.mirbla.cotizador.auth.entity.Rol;
import java.time.OffsetDateTime;
import java.util.Set;

public record CrearUsuarioResponseDto(
        Integer id,
        String nombre,
        String email,
        Set<Rol> roles,
        boolean activo,
        boolean passwordTemporal,
        OffsetDateTime creadoAt,
        String passwordGenerado
) {}
