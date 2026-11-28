package ar.mirbla.cotizador.resolucion.dto;

/**
 * Input para el servicio de numeración de ítems.
 */
public record ItemNumeracionInputDto(
        String id,
        String relacion  // 'principal' | 'alternativa' | 'opcional'
) {}
