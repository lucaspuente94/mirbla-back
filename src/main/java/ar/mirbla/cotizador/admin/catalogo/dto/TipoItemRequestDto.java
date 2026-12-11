package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request para crear o actualizar un TipoItem. */
public record TipoItemRequestDto(
        @NotBlank @Size(max = 100) String nombre,
        String slug,
        String descripcion
) {}
