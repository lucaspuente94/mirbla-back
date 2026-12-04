package ar.mirbla.cotizador.resolucion.dto;

import java.util.List;

/**
 * Ítem completamente resuelto: título, código de configuración, intro y bloques con texto final.
 * {@code avisos} lista lo que conviene revisar de la selección; no impide guardar.
 */
public record ItemResueltoDto(
        String etiqueta,
        String titulo,
        String codigoConfiguracion,
        String intro,
        List<BloqueResueltoDto> bloques,
        BombaResueltaDto bomba,
        List<String> avisos
) {}
