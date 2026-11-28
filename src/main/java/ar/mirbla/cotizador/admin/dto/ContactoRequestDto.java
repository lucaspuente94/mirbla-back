package ar.mirbla.cotizador.admin.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request para crear o actualizar un contacto de cliente.
 */
public record ContactoRequestDto(
        @NotBlank String nombre,
        String email,
        String telefono,
        String cargo
) {}
