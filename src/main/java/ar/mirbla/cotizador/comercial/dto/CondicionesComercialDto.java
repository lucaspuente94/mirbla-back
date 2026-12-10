package ar.mirbla.cotizador.comercial.dto;

import java.math.BigDecimal;

/**
 * Datos de condiciones comerciales para crear o actualizar una oferta.
 *
 * @param moneda              código ISO-4217 de 3 caracteres (ej. "USD")
 * @param ivaPct              porcentaje de IVA (ej. 21.00)
 * @param formaPago           descripción de la forma de pago
 * @param plazoEntregaDias    días de plazo de entrega desde recepción de OC
 * @param lugarEntrega        lugar de entrega
 * @param validezDias         días de validez de la oferta
 * @param condicionesGenerales texto de condiciones generales de contratación
 * @param leyendaOc           leyenda para usar en la descripción de la orden de compra
 * @param notaComercial       nota adicional de condiciones de pago
 */
public record CondicionesComercialDto(
        String moneda,
        BigDecimal ivaPct,
        String formaPago,
        Integer plazoEntregaDias,
        String lugarEntrega,
        Integer validezDias,
        String condicionesGenerales,
        String leyendaOc,
        String notaComercial,
        BigDecimal bonificacionGeneralPct
) {}
