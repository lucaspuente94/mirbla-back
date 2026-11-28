package ar.mirbla.cotizador.admin.dto;

import ar.mirbla.cotizador.auth.entity.Rol;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record CambiarRolRequestDto(
        @NotEmpty Set<Rol> roles
) {}
