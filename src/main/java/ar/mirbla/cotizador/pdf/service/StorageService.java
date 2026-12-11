package ar.mirbla.cotizador.pdf.service;

import ar.mirbla.cotizador.pdf.config.PdfProperties;
import ar.mirbla.cotizador.pdf.config.StorageProperties;
import ar.mirbla.cotizador.pdf.dto.UrlFirmadaDto;
import ar.mirbla.cotizador.pdf.exception.PdfTokenExpiradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HexFormat;
import java.util.NoSuchElementException;

/**
 * Servicio de almacenamiento local de archivos y generación de URLs firmadas.
 *
 * <p>Los archivos se guardan en el sistema de archivos local bajo
 * {@code app.storage.pdfs-path}. Las URLs de descarga son firmadas con
 * HMAC-SHA256 sobre {@code "path:expiry_epoch"} usando {@code app.pdf.download-secret}.</p>
 *
 * <p><b>Decisión de diseño:</b> Para la fase inicial se usa almacenamiento local.
 * El contrato de {@code guardar} y {@code firmarUrl} permite reemplazar esta
 * implementación por S3 u otro servicio de objetos sin cambiar los servicios de PDF.</p>
 */
@Service
public class StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageService.class);
    private static final String HMAC_ALGO = "HmacSHA256";

    private final PdfProperties pdfProperties;
    private final StorageProperties storageProperties;

    public StorageService(PdfProperties pdfProperties, StorageProperties storageProperties) {
        this.pdfProperties = pdfProperties;
        this.storageProperties = storageProperties;
    }

    /**
     * Guarda un archivo en el path indicado (relativo a {@code pdfsPath}).
     * Crea los directorios intermedios si no existen.
     *
     * @param nombreArchivo nombre del archivo (sin ruta de directorio)
     * @param contenido     bytes del archivo
     * @return path relativo del archivo guardado
     */
    public String guardar(String nombreArchivo, byte[] contenido) {
        try {
            Path dir = Paths.get(storageProperties.pdfsPath());
            Files.createDirectories(dir);
            Path destino = dir.resolve(nombreArchivo);
            Files.write(destino, contenido);
            log.info("Archivo guardado: {}", destino.toAbsolutePath());
            return nombreArchivo;
        } catch (IOException e) {
            throw new RuntimeException("Error al guardar archivo " + nombreArchivo + ": " + e.getMessage(), e);
        }
    }

    /**
     * Genera una URL firmada para descargar el archivo.
     * El token es HMAC-SHA256 sobre {@code "path:expiry_epoch"}.
     *
     * @param path nombre del archivo relativo a {@code pdfsPath}
     * @return DTO con la URL de descarga, el token y el tiempo de expiración
     */
    public UrlFirmadaDto firmarUrl(String path) {
        long expiry = System.currentTimeMillis() + pdfProperties.downloadTokenExpiryMs();
        String payload = path + ":" + expiry;
        String hmac = calcularHmac(payload);
        String token = Base64.getUrlEncoder().withoutPadding()
                .encodeToString((payload + ":" + hmac).getBytes(StandardCharsets.UTF_8));

        String base = pdfProperties.baseUrl() == null ? "" : pdfProperties.baseUrl().stripTrailing();
        String url = base + "/api/v1/pdf/download/" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        return new UrlFirmadaDto(url, token, pdfProperties.downloadTokenExpiryMs());
    }

    /**
     * Verifica el token de descarga y devuelve el nombre del archivo.
     * Lanza {@link PdfTokenExpiradoException} si el token expiró o es inválido.
     *
     * @param token token de descarga
     * @return nombre del archivo
     * @throws PdfTokenExpiradoException si el token es inválido o expiró
     */
    public String resolverToken(String token) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(token);
            String decodedStr = new String(decoded, StandardCharsets.UTF_8);

            // Formato esperado: path:expiry_epoch:hmac
            int lastColon = decodedStr.lastIndexOf(':');
            if (lastColon < 0) {
                throw new PdfTokenExpiradoException("Token de descarga inválido");
            }

            String hmacRecibido = decodedStr.substring(lastColon + 1);
            String payload = decodedStr.substring(0, lastColon);

            // Verificar HMAC
            String hmacEsperado = calcularHmac(payload);
            if (!constantTimeEquals(hmacEsperado, hmacRecibido)) {
                throw new PdfTokenExpiradoException("Token de descarga inválido");
            }

            // Extraer path y expiry del payload (path:expiry_epoch)
            int secondToLastColon = payload.lastIndexOf(':');
            if (secondToLastColon < 0) {
                throw new PdfTokenExpiradoException("Token de descarga inválido");
            }

            String path = payload.substring(0, secondToLastColon);
            long expiry = Long.parseLong(payload.substring(secondToLastColon + 1));

            if (System.currentTimeMillis() > expiry) {
                throw new PdfTokenExpiradoException("El enlace de descarga expiró");
            }

            return path;
        } catch (PdfTokenExpiradoException e) {
            throw e;
        } catch (Exception e) {
            log.debug("Token de descarga inválido: {}", e.getMessage());
            throw new PdfTokenExpiradoException("Token de descarga inválido");
        }
    }

    public boolean existe(String nombreArchivo) {
        return Files.isRegularFile(Paths.get(storageProperties.pdfsPath()).resolve(nombreArchivo));
    }

    /**
     * Lee un archivo del almacenamiento.
     *
     * @param nombreArchivo nombre del archivo relativo a {@code pdfsPath}
     * @return contenido del archivo como bytes
     */
    public byte[] leer(String nombreArchivo) {
        try {
            Path path = Paths.get(storageProperties.pdfsPath()).resolve(nombreArchivo);
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new NoSuchElementException("Archivo no encontrado: " + nombreArchivo);
        }
    }

    // ── Helpers privados ─────────────────────────────────────────────────────

    private String calcularHmac(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            SecretKeySpec key = new SecretKeySpec(
                    pdfProperties.downloadSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGO);
            mac.init(key);
            byte[] hmacBytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hmacBytes);
        } catch (Exception e) {
            throw new RuntimeException("Error al calcular HMAC: " + e.getMessage(), e);
        }
    }

    /** Comparación en tiempo constante para prevenir timing attacks. */
    private boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
