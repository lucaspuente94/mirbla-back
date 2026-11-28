package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;

/**
 * DTO de un bloque de descripción con sus variantes condicionales.
 */
public record BloqueDto(
        String id,
        String titulo,
        String tipoBloque,
        String especial,
        Integer ordenSugerido,
        List<VarianteBloqueDto> variantes
) {}
