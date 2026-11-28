package ar.mirbla.cotizador.cotizacion.dto;

/**
 * Request opcional para enviar a comercial; puede incluir un comentario.
 */
public record EnviarComercialRequestDto(
        String comentario
) {}
