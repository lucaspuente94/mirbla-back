package ar.mirbla.cotizador.imagen.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades para Cloudflare R2 (S3-compatible).
 *
 * @param endpoint  URL del endpoint R2, ej. {@code https://<account-id>.r2.cloudflarestorage.com}
 * @param bucket    nombre del bucket
 * @param accessKey clave de acceso R2
 * @param secretKey clave secreta R2
 */
@ConfigurationProperties(prefix = "app.r2")
public record R2Properties(
        String endpoint,
        String bucket,
        String accessKey,
        String secretKey
) {}
