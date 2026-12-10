package ar.mirbla.cotizador.comercial.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Vista completa para el módulo comercial de una cotización.
 * Combina el encabezado técnico (solo lectura) con los datos de la oferta comercial.
 *
 * @param cotizacionId        id de la cotización
 * @param referenciaInterna   referencia interna
 * @param prNumero            número de PR del cliente
 * @param revision            número de revisión
 * @param fecha               fecha de la cotización
 * @param estado              estado del workflow
 * @param clienteNombre       razón social del cliente
 * @param clienteFinalNombre  razón social del cliente final; null si no aplica
 * @param proyecto            nombre del proyecto
 * @param tipoPropuesta       firme o budget
 * @param ofertaComercialId   id de la oferta comercial; null si aún no fue creada
 * @param moneda              moneda de la oferta
 * @param ivaPct              porcentaje de IVA
 * @param formaPago           forma de pago
 * @param plazoEntregaDias    días de entrega desde OC
 * @param lugarEntrega        lugar de entrega
 * @param validezDias         días de validez
 * @param condicionesGenerales texto de condiciones generales
 * @param leyendaOc           leyenda para OC
 * @param notaComercial       nota adicional
 * @param items               ítems con precios
 */
public record ComercialDetalleDto(
        Integer cotizacionId,
        String referenciaInterna,
        String prNumero,
        short revision,
        LocalDate fecha,
        String estado,
        String clienteNombre,
        String clienteFinalNombre,
        String proyecto,
        String tipoPropuesta,
        Integer ofertaComercialId,
        String moneda,
        BigDecimal ivaPct,
        String formaPago,
        Integer plazoEntregaDias,
        String lugarEntrega,
        Integer validezDias,
        String condicionesGenerales,
        String leyendaOc,
        String notaComercial,
        BigDecimal bonificacionGeneralPct,
        List<ItemComercialDto> items
) {}
