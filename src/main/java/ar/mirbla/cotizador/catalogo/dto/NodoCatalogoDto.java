package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;
import java.util.Map;

/**
 * Nodo del árbol genérico del catálogo.
 * Para nodos raíz (ex-familias) hijos contiene los modelos.
 * Para nodos hoja (ex-modelos) hijos es vacío.
 */
public record NodoCatalogoDto(
        String id,
        String nombre,
        Integer tipoItemId,
        String tipoNombre,
        String tipoSlug,
        Integer tipoHijoId,
        String tipoHijoSlug,
        List<Map<String, Object>> schemaNodo,
        String padreId,
        Map<String, Object> campos,
        List<TablaDesempenoDto> tablaDesempeno,
        List<NodoCatalogoDto> hijos
) {}
