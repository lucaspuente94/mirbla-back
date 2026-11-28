package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;

/**
 * DTO de un eje de variación con sus valores posibles.
 */
public record EjeDto(
        String id,
        String nombre,
        String descripcion,
        boolean requerido,
        Integer posicionNomenclador,
        String valorDefaultId,
        List<ValorEjeDto> valores
) {}
