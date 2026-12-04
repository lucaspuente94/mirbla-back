package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;

/** Request para crear o actualizar un TipoItem. */
public record TipoItemRequestDto(
        @NotBlank String nombre,
        String slug,
        String descripcion
) {}
