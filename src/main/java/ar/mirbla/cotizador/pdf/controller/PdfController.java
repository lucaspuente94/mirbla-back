package ar.mirbla.cotizador.pdf.controller;

import ar.mirbla.cotizador.pdf.dto.UrlFirmadaDto;
import ar.mirbla.cotizador.pdf.service.PdfComercialService;
import ar.mirbla.cotizador.pdf.service.PdfTecnicoService;
import ar.mirbla.cotizador.pdf.service.StorageService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;

/**
 * API de generación y descarga de PDFs.
 *
 * <ul>
 *   <li>POST /pdf/cotizaciones/{id}/tecnico   — genera PDF técnico (TECNICO o COMERCIAL)
 *   <li>POST /pdf/cotizaciones/{id}/comercial — genera PDF comercial (solo COMERCIAL)
 *   <li>GET  /pdf/download/{token}            — descarga el archivo (cualquiera con token válido)
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/pdf")
public class PdfController {

    private final PdfTecnicoService pdfTecnicoService;
    private final PdfComercialService pdfComercialService;
    private final StorageService storageService;

    public PdfController(
            PdfTecnicoService pdfTecnicoService,
            PdfComercialService pdfComercialService,
            StorageService storageService) {
        this.pdfTecnicoService = pdfTecnicoService;
        this.pdfComercialService = pdfComercialService;
        this.storageService = storageService;
    }

    /**
     * Genera el PDF técnico de una cotización.
     * Accesible para roles TECNICO y COMERCIAL (y ADMIN).
     *
     * @param id        id de la cotización
     * @param principal usuario autenticado
     * @return URL firmada para descargar el PDF
     */
    @PostMapping("/cotizaciones/{id}/tecnico")
    @PreAuthorize("hasAnyRole('TECNICO', 'COMERCIAL', 'ADMIN')")
    public UrlFirmadaDto generarPdfTecnico(
            @PathVariable Integer id,
            Principal principal) {
        return pdfTecnicoService.generarPdfTecnico(id, principal.getName());
    }

    /**
     * Genera el PDF comercial de una cotización.
     * Solo accesible para rol COMERCIAL y ADMIN.
     *
     * @param id        id de la cotización
     * @param principal usuario autenticado
     * @return URL firmada para descargar el PDF
     */
    @PostMapping("/cotizaciones/{id}/comercial")
    @PreAuthorize("hasAnyRole('COMERCIAL', 'ADMIN')")
    public UrlFirmadaDto generarPdfComercial(
            @PathVariable Integer id,
            Principal principal) {
        return pdfComercialService.generarPdfComercial(id, principal.getName());
    }

    /**
     * Descarga un PDF mediante un token firmado.
     * El token es validado por {@link StorageService}; si expiró devuelve 410 Gone.
     *
     * @param token token de descarga firmado
     * @return archivo PDF como application/pdf con Content-Disposition: attachment
     */
    @GetMapping("/download/{token}")
    public ResponseEntity<byte[]> descargar(@PathVariable String token) {
        // El token puede venir URL-encoded desde el browser
        String tokenDecoded = URLDecoder.decode(token, StandardCharsets.UTF_8);
        String nombreArchivo = storageService.resolverToken(tokenDecoded);
        byte[] contenido = storageService.leer(nombreArchivo);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(nombreArchivo).build());
        headers.setContentLength(contenido.length);

        return ResponseEntity.ok().headers(headers).body(contenido);
    }
}
