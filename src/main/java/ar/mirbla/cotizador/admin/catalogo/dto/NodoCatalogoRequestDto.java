package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request para crear o actualizar un NodoCatalogo. */
public record NodoCatalogoRequestDto(
        @NotBlank @Size(max = 50) String id,
        @NotNull Integer tipoItemId,
        String padreId,
        @NotBlank @Size(max = 150) String nombre,
        String campos
) {}
