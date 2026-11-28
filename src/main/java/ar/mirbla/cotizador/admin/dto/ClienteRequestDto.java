package ar.mirbla.cotizador.admin.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request para crear o actualizar un cliente.
 */
public record ClienteRequestDto(
        @NotBlank String razonSocial,
        String cuit,
        String email,
        String telefono,
        String ciudad,
        String direccion
) {}
