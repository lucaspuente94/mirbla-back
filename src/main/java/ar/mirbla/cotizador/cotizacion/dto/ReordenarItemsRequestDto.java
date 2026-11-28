package ar.mirbla.cotizador.cotizacion.dto;

import java.util.List;

/**
 * Request para reordenar ítems de una cotización.
 * La lista define el nuevo orden deseado.
 */
public record ReordenarItemsRequestDto(
        List<Integer> itemIds
) {}
