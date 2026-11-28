package ar.mirbla.cotizador.resolucion.dto;

/**
 * Resultado de la sugerencia automática de bomba.
 */
public record SugerenciaBombaResultDto(
        String familiaId,
        String modeloId,
        int golpes,
        String cabezal,
        boolean alcanzaCaudalMinimo
) {}
