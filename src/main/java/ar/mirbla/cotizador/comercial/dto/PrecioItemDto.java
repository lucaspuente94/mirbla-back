package ar.mirbla.cotizador.comercial.dto;

import java.math.BigDecimal;

/**
 * Datos para cargar el precio de un ítem en la oferta comercial.
 *
 * @param itemId          id del ítem
 * @param precioUnitario  precio unitario; puede ser null para borrar el precio
 * @param incluidoEnTotal si el precio debe sumarse al total de la oferta
 */
public record PrecioItemDto(
        Integer itemId,
        BigDecimal precioUnitario,
        boolean incluidoEnTotal,
        BigDecimal bonificacionPct
) {}
