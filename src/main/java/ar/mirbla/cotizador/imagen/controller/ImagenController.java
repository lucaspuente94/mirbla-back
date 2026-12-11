package ar.mirbla.cotizador.imagen.controller;

import ar.mirbla.cotizador.imagen.service.R2StorageService;
import ar.mirbla.cotizador.shared.dto.ErrorResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

/**
 * Endpoint para subir imágenes adjuntas a ítems de cotización.
 *
 * <p>Las imágenes se almacenan en Cloudflare R2.
 * La URL devuelta se guarda en el ítem y se embebe en el PDF.</p>
 */
@RestController
@RequestMapping("/api/v1/imagenes")
@PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
public class ImagenController {

    private static final Logger log = LoggerFactory.getLogger(ImagenController.class);
    private static final long MAX_BYTES = 5L * 1024 * 1024; // 5 MB

    private final R2StorageService r2;

    public ImagenController(R2StorageService r2) {
        this.r2 = r2;
    }

    /**
     * Sube una imagen y devuelve su URL pública.
     *
     * <p>Acepta {@code multipart/form-data} con campo {@code archivo}.
     * El tipo de contenido debe ser {@code image/*}.</p>
     *
     * @param archivo archivo a subir
     * @return {@code { "url": "https://..." }}
     */
    @PostMapping(value = "/items", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> subirImagen(@RequestParam("archivo") MultipartFile archivo) {
        if (archivo.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ErrorResponseDto.of("El archivo no puede estar vacío", "BAD_REQUEST"));
        }

        String contentType = archivo.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest()
                    .body(ErrorResponseDto.of("Solo se permiten imágenes (JPG, PNG, WebP…)", "BAD_REQUEST"));
        }

        if (archivo.getSize() > MAX_BYTES) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(ErrorResponseDto.of("La imagen no puede superar 5 MB", "FILE_TOO_LARGE"));
        }

        try {
            String ext = extensionDe(archivo.getOriginalFilename(), contentType);
            String clave = "items/" + UUID.randomUUID() + "." + ext;
            byte[] bytes = archivo.getBytes();
            r2.subirImagen(clave, bytes, contentType);
            // Presigned URL válida 7 días (máximo R2) para preview inmediato en el frontend
            String previewUrl = r2.generarPresignedUrl(clave, 604_800L);
            log.info("Imagen subida: clave={}, size={}", clave, bytes.length);
            return ResponseEntity.ok(Map.of("clave", clave, "previewUrl", previewUrl));
        } catch (IllegalStateException e) {
            log.error("R2 no configurado al intentar subir imagen: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ErrorResponseDto.of("El almacenamiento de imágenes no está configurado", "SERVICE_UNAVAILABLE"));
        } catch (Exception e) {
            log.error("Error al subir imagen: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ErrorResponseDto.of("No se pudo subir la imagen", "SERVER_ERROR"));
        }
    }

    private static String extensionDe(String nombreOriginal, String contentType) {
        if (nombreOriginal != null && nombreOriginal.contains(".")) {
            String ext = nombreOriginal.substring(nombreOriginal.lastIndexOf('.') + 1).toLowerCase();
            if (ext.matches("jpg|jpeg|png|gif|webp|bmp")) return ext;
        }
        return switch (contentType) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/gif" -> "gif";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
    }
}
