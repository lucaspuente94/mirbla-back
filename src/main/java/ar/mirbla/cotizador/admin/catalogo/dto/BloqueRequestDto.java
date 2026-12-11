package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request para crear o actualizar un Bloque. */
public record BloqueRequestDto(
        @NotBlank @Size(max = 50) String id,
        @NotBlank @Size(max = 200) String titulo,
        String tipoBloque,
        String especial,
        Short ordenSugerido
) {}
