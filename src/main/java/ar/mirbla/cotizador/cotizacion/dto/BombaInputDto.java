package ar.mirbla.cotizador.cotizacion.dto;

/**
 * Bomba seleccionada al agregar un ítem.
 */
public record BombaInputDto(
        String familiaId,
        String modeloId,
        int golpes,
        String cabezal
) {}
