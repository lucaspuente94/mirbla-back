package ar.mirbla.cotizador.admin.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request para crear o actualizar una nota de biblioteca.
 */
public record NotaBibliotecaRequestDto(
        @NotBlank String titulo,
        @NotBlank String texto,
        String tipo
) {}
