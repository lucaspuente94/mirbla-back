package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;

/**
 * Árbol completo del catálogo: tipos con plantillas + nodos genéricos del catálogo.
 */
public record ArbolDto(List<TipoItemDto> tipos, List<NodoCatalogoDto> nodos) {

    /** Backward-compat constructor sin nodos (para tests existentes). */
    public ArbolDto(List<TipoItemDto> tipos) {
        this(tipos, List.of());
    }

    public record TipoItemDto(
            String id,
            String nombre,
            String descripcion,
            String color,
            List<PlantillaDto> plantillas
    ) {}
}
