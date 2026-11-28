package ar.mirbla.cotizador.resolucion.dto;

import java.util.List;
import java.util.Map;

/**
 * Bloque ya resuelto con placeholders reemplazados.
 */
public record BloqueResueltoDto(
        String bloqueId,
        String titulo,
        boolean incluido,
        List<String> parrafos,
        List<Map<String, Object>> bullets,
        boolean flagAConfirmar,
        boolean flagNotaImportante,
        boolean flagDesvio,
        String detallePuntual
) {}
