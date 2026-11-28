package ar.mirbla.cotizador.cotizacion.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

/**
 * Request para agregar un ítem a una cotización.
 */
public record AgregarItemRequestDto(
        @NotBlank String plantillaId,
        String relacion,
        Integer itemPadreId,
        short cantidad,
        String tag,
        String detallePuntual,
        Map<String, String> opciones,
        BombaInputDto bomba
) {}
