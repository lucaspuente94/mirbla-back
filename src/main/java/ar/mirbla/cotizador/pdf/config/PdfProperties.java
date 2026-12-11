package ar.mirbla.cotizador.pdf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades de configuración para la generación y descarga de PDFs.
 *
 * <p>Vinculadas al prefijo {@code app.pdf} en {@code application.properties}.</p>
 *
 * @param downloadTokenExpiryMs tiempo de expiración del token de descarga en milisegundos
 * @param downloadSecret        secreto HMAC para firmar los tokens de descarga; cambiar en producción
 */
@ConfigurationProperties(prefix = "app.pdf")
public record PdfProperties(
        long downloadTokenExpiryMs,
        String downloadSecret,
        String baseUrl
) {}
