package ar.mirbla.cotizador.pdf.dto;

/**
 * URL firmada para descargar un PDF generado.
 *
 * @param url         URL de descarga firmada (relativa o absoluta según configuración)
 * @param token       token HMAC-SHA256 embebido en la URL
 * @param expiraEnMs  tiempo de expiración desde ahora en milisegundos
 */
public record UrlFirmadaDto(
        String url,
        String token,
        long expiraEnMs
) {}
