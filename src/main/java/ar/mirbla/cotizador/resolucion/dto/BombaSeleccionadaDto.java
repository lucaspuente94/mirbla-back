package ar.mirbla.cotizador.resolucion.dto;

/**
 * Bomba seleccionada para un ítem: familia, modelo, velocidad y cabezal.
 */
public record BombaSeleccionadaDto(
        String familiaId,
        String modeloId,
        int golpes,
        String cabezal
) {}
