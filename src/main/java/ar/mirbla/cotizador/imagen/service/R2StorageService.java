package ar.mirbla.cotizador.imagen.service;

import ar.mirbla.cotizador.imagen.config.R2Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.net.URI;
import java.time.Duration;

/**
 * Servicio de almacenamiento de imágenes en Cloudflare R2 (bucket privado).
 *
 * <p>Requiere configurar {@code app.r2.endpoint}, {@code app.r2.access-key} y
 * {@code app.r2.secret-key}. Si no están configurados lanza {@link IllegalStateException}.</p>
 *
 * <p>El bucket queda privado. Las URLs de acceso se generan como presigned URLs.</p>
 */
@Service
public class R2StorageService {

    private static final Logger log = LoggerFactory.getLogger(R2StorageService.class);

    private final R2Properties props;
    private volatile S3Client client;
    private volatile S3Presigner presigner;

    public R2StorageService(R2Properties props) {
        this.props = props;
    }

    /**
     * Sube una imagen al bucket de R2.
     *
     * @param clave       nombre del objeto en R2, ej. {@code items/abc123.jpg}
     * @param bytes       contenido del archivo
     * @param contentType MIME type, ej. {@code image/jpeg}
     * @return la misma clave recibida (para encadenar)
     */
    public String subirImagen(String clave, byte[] bytes, String contentType) {
        s3().putObject(
                PutObjectRequest.builder()
                        .bucket(props.bucket())
                        .key(clave)
                        .contentType(contentType)
                        .build(),
                RequestBody.fromBytes(bytes));
        log.info("Imagen subida a R2: {}", clave);
        return clave;
    }

    /**
     * Descarga los bytes de una imagen almacenada en R2.
     *
     * @param clave nombre del objeto en R2
     * @return bytes del archivo
     */
    public byte[] obtenerBytes(String clave) {
        return s3().getObjectAsBytes(
                GetObjectRequest.builder()
                        .bucket(props.bucket())
                        .key(clave)
                        .build()
        ).asByteArray();
    }

    /**
     * Genera una presigned URL para leer el objeto indicado.
     *
     * @param clave           nombre del objeto en R2
     * @param duracionSegundos tiempo de validez de la URL (máx. 604800 s = 7 días)
     * @return presigned URL como String
     */
    public String generarPresignedUrl(String clave, long duracionSegundos) {
        return presigner().presignGetObject(
                GetObjectPresignRequest.builder()
                        .signatureDuration(Duration.ofSeconds(duracionSegundos))
                        .getObjectRequest(r -> r
                                .bucket(props.bucket())
                                .key(clave)
                                .build())
                        .build()
        ).url().toString();
    }

    public boolean estaConfigurado() {
        return props.endpoint() != null && !props.endpoint().isBlank()
                && props.accessKey() != null && !props.accessKey().isBlank();
    }

    // ── Lazy init ─────────────────────────────────────────────────────────────

    private S3Client s3() {
        exigirConfiguracion();
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = S3Client.builder()
                            .endpointOverride(URI.create(props.endpoint()))
                            .credentialsProvider(credenciales())
                            .region(Region.of("auto"))
                            .forcePathStyle(true)
                            .build();
                }
            }
        }
        return client;
    }

    private S3Presigner presigner() {
        exigirConfiguracion();
        if (presigner == null) {
            synchronized (this) {
                if (presigner == null) {
                    presigner = S3Presigner.builder()
                            .endpointOverride(URI.create(props.endpoint()))
                            .credentialsProvider(credenciales())
                            .region(Region.of("auto"))
                            .serviceConfiguration(S3Configuration.builder()
                                    .pathStyleAccessEnabled(true)
                                    .build())
                            .build();
                }
            }
        }
        return presigner;
    }

    private StaticCredentialsProvider credenciales() {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(props.accessKey(), props.secretKey()));
    }

    private void exigirConfiguracion() {
        if (!estaConfigurado()) {
            throw new IllegalStateException(
                    "R2 no configurado. Definir app.r2.endpoint, app.r2.access-key y app.r2.secret-key.");
        }
    }
}
