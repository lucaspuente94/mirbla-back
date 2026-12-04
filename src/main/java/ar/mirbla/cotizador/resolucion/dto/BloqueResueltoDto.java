package ar.mirbla.cotizador.resolucion.dto;

import java.util.List;
import java.util.Map;

/**
 * Bloque ya resuelto con placeholders reemplazados.
 *
 * <p>{@code activadoPorCondicion}: true si la variante que ganó tenía una condición
 * no-vacía (es decir, fue disparada por una selección del usuario), o si es un bloque
 * especial (familia). Los bloques con variante-default vacía quedan en false y el
 * frontend los omite, logrando que el PDF empiece vacío y se construya por selección.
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
        String detallePuntual,
        boolean activadoPorCondicion
) {}
