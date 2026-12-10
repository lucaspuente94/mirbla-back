package ar.mirbla.cotizador.comercial.dto;

import java.math.BigDecimal;

/**
 * Resumen de un ítem para la vista comercial.
 * Incluye datos de identificación, precio unitario y subtotal calculado.
 *
 * @param itemId          id del ítem
 * @param numeroDisplay   etiqueta de numeración (ej. "1", "1A")
 * @param titulo          título del ítem extraído del primer bloque resuelto
 * @param descripcionBreve primer párrafo del primer bloque resuelto incluido
 * @param cantidad        cantidad de unidades
 * @param relacion        relación del ítem: principal, alternativa_de, opcional, etc.
 * @param precioUnitario  precio unitario; null si aún no fue cargado
 * @param incluidoEnTotal si el precio suma al total de la oferta
 * @param subtotal        precioUnitario × cantidad; null si precioUnitario es null
 */
public record ItemComercialDto(
        Integer itemId,
        String numeroDisplay,
        String titulo,
        String descripcionBreve,
        short cantidad,
        String relacion,
        BigDecimal precioUnitario,
        boolean incluidoEnTotal,
        BigDecimal subtotal,
        BigDecimal bonificacionPct
) {}
