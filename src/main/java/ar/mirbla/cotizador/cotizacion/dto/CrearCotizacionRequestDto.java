package ar.mirbla.cotizador.cotizacion.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request para crear una cotización.
 * origen: "nueva" | "basada_en" | "nueva_revision"
 */
public record CrearCotizacionRequestDto(
        @NotBlank String origen,
        Integer cotizacionOrigenId,
        Integer clienteId,
        String proyecto,
        String tipoPropuesta,
        String alcance
) {}
