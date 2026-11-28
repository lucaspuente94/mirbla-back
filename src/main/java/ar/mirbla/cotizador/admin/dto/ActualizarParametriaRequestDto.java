package ar.mirbla.cotizador.admin.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request para actualizar el valor de una parametría.
 */
public record ActualizarParametriaRequestDto(
        @NotNull String valor
) {}
