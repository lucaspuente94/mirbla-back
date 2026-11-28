package ar.mirbla.cotizador.admin.dto;

import ar.mirbla.cotizador.auth.entity.Rol;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record CrearUsuarioRequestDto(
        @NotBlank String nombre,
        @NotBlank String email,
        @NotEmpty Set<Rol> roles
) {}
