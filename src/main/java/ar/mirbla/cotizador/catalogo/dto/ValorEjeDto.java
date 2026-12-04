package ar.mirbla.cotizador.catalogo.dto;

/**
 * DTO de un valor de eje de variación.
 */
public record ValorEjeDto(
        String id,
        String ejeId,
        String etiqueta,
        String codigoCorto,
        String textoComercial,
        boolean textoDraft,
        String subCodigo,
        java.util.Map<String, String> condicion,
        int orden
) {}
