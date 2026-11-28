package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request para crear o actualizar una FamiliaBomba. */
public record FamiliaBombaRequestDto(
        @NotBlank @Size(max = 20) String id,
        Integer tipoItemId,
        @NotBlank String nombre,
        String parrafoEstandar,
        String caracteristicasFijas,
        String esquemaPintura,
        String motorEstandar,
        String norma,
        String svgKey
) {}
