package ar.mirbla.cotizador.catalogo.dto;

import java.util.Map;

/**
 * DTO de una variante de bloque. La condición es un mapa eje_id → valor_local_id.
 */
public record VarianteBloqueDto(
        Integer id,
        Map<String, String> condicion,
        java.util.List<String> parrafos,
        java.util.List<Map<String, Object>> bullets,
        boolean omitir,
        boolean flagAConfirmar,
        boolean flagNotaImportante,
        boolean flagDesvio,
        int orden
) {}
