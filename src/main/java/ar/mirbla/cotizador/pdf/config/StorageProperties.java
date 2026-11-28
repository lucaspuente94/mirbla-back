package ar.mirbla.cotizador.pdf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades de configuración para el almacenamiento de archivos.
 *
 * <p>Vinculadas al prefijo {@code app.storage} en {@code application.properties}.</p>
 *
 * @param basePath     ruta base del almacenamiento en disco
 * @param pdfsPath     ruta donde se guardan los PDFs generados
 * @param imagenesPath ruta donde se almacenan las imágenes
 */
@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
        String basePath,
        String pdfsPath,
        String imagenesPath
) {}
