package ar.mirbla.cotizador.resolucion.dto;

import java.util.List;

/**
 * Ítem completamente resuelto: título, código de configuración, intro y bloques con texto final.
 */
public record ItemResueltoDto(
        String etiqueta,
        String titulo,
        String codigoConfiguracion,
        String intro,
        List<BloqueResueltoDto> bloques,
        BombaResueltaDto bomba
) {}
