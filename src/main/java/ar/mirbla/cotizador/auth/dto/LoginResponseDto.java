package ar.mirbla.cotizador.auth.dto;

import ar.mirbla.cotizador.auth.entity.Rol;
import java.util.Set;

public record LoginResponseDto(
        String accessToken,
        String refreshToken,
        Integer id,
        String nombre,
        String email,
        Set<Rol> roles
) {}
