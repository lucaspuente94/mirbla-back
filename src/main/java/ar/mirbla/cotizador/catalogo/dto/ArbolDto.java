package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;

/**
 * Árbol completo del catálogo: tipos de ítem con plantillas y familias de bomba.
 */
public record ArbolDto(List<TipoItemDto> tipos) {

    /**
     * Tipo de ítem con sus plantillas de sistema.
     */
    public record TipoItemDto(
            String id,
            String nombre,
            String descripcion,
            String color,
            List<PlantillaDto> plantillas
    ) {}
}
