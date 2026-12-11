package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request para crear o actualizar un Eje. */
public record EjeRequestDto(
        @NotBlank @Size(max = 50) String id,
        @NotBlank @Size(max = 100) String nombre,
        String descripcion,
        boolean requerido,
        Short posicionNomenclador,
        String valorDefaultId
) {}
