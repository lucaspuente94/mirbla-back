package ar.mirbla.cotizador.pdf.service;

import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.admin.entity.Cliente;
import ar.mirbla.cotizador.admin.entity.ClienteFinal;
import ar.mirbla.cotizador.admin.repository.ClienteFinalRepository;
import ar.mirbla.cotizador.admin.repository.ClienteRepository;
import ar.mirbla.cotizador.catalogo.entity.Bloque;
import ar.mirbla.cotizador.catalogo.repository.BloqueRepository;
import ar.mirbla.cotizador.comercial.entity.OfertaComercial;
import ar.mirbla.cotizador.comercial.entity.PrecioItem;
import ar.mirbla.cotizador.comercial.repository.OfertaComercialRepository;
import ar.mirbla.cotizador.comercial.repository.PrecioItemRepository;
import ar.mirbla.cotizador.cotizacion.entity.*;
import ar.mirbla.cotizador.cotizacion.repository.*;
import ar.mirbla.cotizador.pdf.dto.UrlFirmadaDto;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Servicio de generación del PDF comercial.
 *
 * <p>Flujo:
 * <ol>
 *   <li>Verificar que la cotización está en {@code lista_para_generar} o {@code generada}.
 *   <li>Cargar cotización + oferta comercial + precios por ítem.
 *   <li>Calcular subtotales, total sin IVA, IVA y total con IVA.
 *   <li>Renderizar template {@code pdf/comercial.html} → HTML.
 *   <li>Generar PDF → byte[].
 *   <li>Guardar, registrar en auditoría y transicionar a {@code generada}.
 *   <li>Devolver URL firmada.
 * </ol>
 * </p>
 */
@Service
public class PdfComercialService {

    private static final Logger log = LoggerFactory.getLogger(PdfComercialService.class);
    private static final DateTimeFormatter FECHA_DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_ARCHIVO = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CotizacionRepository cotizacionRepo;
    private final ItemRepository itemRepo;
    private final BloqueRepository bloqueRepo;
    private final OfertaComercialRepository ofertaRepo;
    private final PrecioItemRepository precioItemRepo;
    private final AuditoriaRepository auditoriaRepo;
    private final ClienteRepository clienteRepo;
    private final ClienteFinalRepository clienteFinalRepo;
    private final StorageService storageService;
    private final SpringTemplateEngine templateEngine;
    private final ObjectMapper objectMapper;
    private final PdfTecnicoService pdfTecnicoService;
    private final UsuarioRepository usuarioRepo;

    public PdfComercialService(
            CotizacionRepository cotizacionRepo,
            ItemRepository itemRepo,
            BloqueRepository bloqueRepo,
            OfertaComercialRepository ofertaRepo,
            PrecioItemRepository precioItemRepo,
            AuditoriaRepository auditoriaRepo,
            ClienteRepository clienteRepo,
            ClienteFinalRepository clienteFinalRepo,
            StorageService storageService,
            SpringTemplateEngine templateEngine,
            ObjectMapper objectMapper,
            PdfTecnicoService pdfTecnicoService,
            UsuarioRepository usuarioRepo) {
        this.cotizacionRepo = cotizacionRepo;
        this.itemRepo = itemRepo;
        this.bloqueRepo = bloqueRepo;
        this.ofertaRepo = ofertaRepo;
        this.precioItemRepo = precioItemRepo;
        this.auditoriaRepo = auditoriaRepo;
        this.clienteRepo = clienteRepo;
        this.clienteFinalRepo = clienteFinalRepo;
        this.storageService = storageService;
        this.templateEngine = templateEngine;
        this.objectMapper = objectMapper;
        this.pdfTecnicoService = pdfTecnicoService;
        this.usuarioRepo = usuarioRepo;
    }

    /**
     * Genera el PDF comercial para una cotización.
     *
     * @param cotizacionId id de la cotización
     * @param emailActual  email del usuario autenticado
     * @return URL firmada para descargar el PDF
     * @throws ConflictException si la cotización no está en un estado permitido
     */
    @Transactional
    public UrlFirmadaDto generarPdfComercial(int cotizacionId, String emailActual) {
        Cotizacion c = cotizacionRepo.findById(cotizacionId)
                .orElseThrow(() -> new NoSuchElementException("Cotización no encontrada: " + cotizacionId));

        // Verificar estado
        if (!"lista_para_generar".equals(c.getEstado()) && !"generada".equals(c.getEstado())) {
            throw new ConflictException(
                    "El PDF comercial solo se puede generar desde lista_para_generar o generada. Estado: " + c.getEstado());
        }

        // Una oferta generada se entrega siempre con el mismo archivo: no se vuelve a armar.
        if ("generada".equals(c.getEstado()) && c.getPdfComercialGenerado() != null
                && storageService.existe(c.getPdfComercialGenerado())) {
            return storageService.firmarUrl(c.getPdfComercialGenerado());
        }

        OfertaComercial oferta = ofertaRepo.findByCotizacionId(cotizacionId)
                .orElseThrow(() -> new ConflictException("La cotización no tiene oferta comercial cargada"));

        List<Item> items = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId);
        List<PrecioItem> precioItems = precioItemRepo.findByOfertaComercialId(oferta.getId());

        // Mapa de itemId → PrecioItem
        Map<Integer, PrecioItem> preciosPorItemId = precioItems.stream()
                .collect(Collectors.toMap(pi -> pi.getItem().getId(), pi -> pi));

        // Pre-cargar títulos de bloques
        Map<String, String> titulosBloque = bloqueRepo.findAll().stream()
                .collect(Collectors.toMap(Bloque::getId, Bloque::getTitulo));

        // Construir filas de la tabla con solo ítems que tienen precio_unitario != null e incluido_en_total=true
        List<Map<String, Object>> filasTabla = new ArrayList<>();
        BigDecimal subtotalSinIva = BigDecimal.ZERO;
        boolean hasBonificaciones = false;

        for (Item item : items) {
            PrecioItem pi = preciosPorItemId.get(item.getId());
            if (pi == null || pi.getPrecioUnitario() == null) continue;
            if (!pi.isIncluidoEnTotal()) continue;

            BigDecimal precioUnitario = pi.getPrecioUnitario();
            BigDecimal bonifPct = pi.getBonificacionPct();
            BigDecimal precioNeto = precioUnitario;

            if (bonifPct != null && bonifPct.compareTo(BigDecimal.ZERO) > 0) {
                hasBonificaciones = true;
                precioNeto = precioUnitario
                        .multiply(BigDecimal.ONE.subtract(bonifPct.divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP)))
                        .setScale(2, RoundingMode.HALF_UP);
            }

            BigDecimal subtotal = precioNeto
                    .multiply(BigDecimal.valueOf(item.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotalSinIva = subtotalSinIva.add(subtotal);

            // Los ítems anteriores a guardar el título se describen con el de su primera sección.
            String descripcion = item.getTitulo() != null && !item.getTitulo().isBlank()
                    ? item.getTitulo()
                    : item.getBloquesResueltos().stream()
                            .filter(BloqueResuelto::isIncluido)
                            .min(Comparator.comparingInt(BloqueResuelto::getOrden))
                            .map(br -> titulosBloque.getOrDefault(br.getBloqueId(), br.getBloqueId()))
                            .orElse(item.getPlantillaId() != null ? item.getPlantillaId() : "");

            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("numeroDisplay", item.getNumeroDisplay() != null ? item.getNumeroDisplay() : "");
            fila.put("descripcion", descripcion);
            fila.put("cantidad", item.getCantidad());
            fila.put("precioUnitario", precioUnitario);
            fila.put("bonificacionPct", bonifPct);
            fila.put("precioNeto", precioNeto);
            fila.put("subtotal", subtotal);
            filasTabla.add(fila);
        }

        // Bonificación general aplicada al subtotal antes del IVA
        BigDecimal bonifGeneralPct = oferta.getBonificacionGeneralPct();
        BigDecimal descuentoGeneralMonto = BigDecimal.ZERO;
        BigDecimal subtotalConBonifGeneral = subtotalSinIva;

        if (bonifGeneralPct != null && bonifGeneralPct.compareTo(BigDecimal.ZERO) > 0) {
            descuentoGeneralMonto = subtotalSinIva
                    .multiply(bonifGeneralPct.divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotalConBonifGeneral = subtotalSinIva.subtract(descuentoGeneralMonto);
        }

        BigDecimal ivaMonto = subtotalConBonifGeneral
                .multiply(oferta.getIvaPct().divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalConIva = subtotalConBonifGeneral.add(ivaMonto);

        String clienteNombre = c.getClienteId() != null
                ? clienteRepo.findById(c.getClienteId()).map(Cliente::getRazonSocial).orElse("")
                : "";
        String clienteFinalNombre = c.getClienteFinalId() != null
                ? clienteFinalRepo.findById(c.getClienteFinalId()).map(ClienteFinal::getRazonSocial).orElse(null)
                : null;

        // Calcular fecha de validez
        String validezFecha = null;
        if (oferta.getValidezDias() != null && c.getFecha() != null) {
            validezFecha = c.getFecha().plusDays(oferta.getValidezDias()).format(FECHA_DISPLAY);
        }

        String footer = "MIRBLA S.A. · Parque Industrial Morón · Valentín Gómez 151 · (B1706FMA) Haedo · Bs. As. Argentina · " +
                "54 11 4629 0606 · info@mirbla-sa.com.ar · mirbla-sa.com.ar";

        // Construir contexto Thymeleaf
        Context ctx = new Context();
        ctx.setVariable("cotizacion", c);
        ctx.setVariable("oferta", oferta);
        ctx.setVariable("clienteNombre", clienteNombre);
        ctx.setVariable("clienteFinalNombre", clienteFinalNombre);
        ctx.setVariable("fechaDisplay", c.getFecha() != null ? c.getFecha().format(FECHA_DISPLAY) : "");
        ctx.setVariable("filas", filasTabla);
        ctx.setVariable("hasBonificaciones", hasBonificaciones);
        ctx.setVariable("subtotalSinIva", subtotalSinIva);
        ctx.setVariable("bonifGeneralPct", bonifGeneralPct);
        ctx.setVariable("descuentoGeneralMonto", descuentoGeneralMonto);
        ctx.setVariable("subtotalConBonifGeneral", subtotalConBonifGeneral);
        ctx.setVariable("ivaMonto", ivaMonto);
        ctx.setVariable("totalConIva", totalConIva);
        ctx.setVariable("validezFecha", validezFecha);
        ctx.setVariable("footer", footer);

        // Renderizar HTML
        String html = templateEngine.process("pdf/comercial", ctx);

        // Generar PDF
        byte[] pdfBytes = renderizarPdf(html);

        // Nombre del archivo
        String fechaStr = LocalDate.now().format(FECHA_ARCHIVO);
        String clienteSanitizado = sanitizarNombreArchivo(clienteNombre);
        String refSanitizada = sanitizarNombreArchivo(
                c.getReferenciaInterna() != null ? c.getReferenciaInterna() : "COT");
        String nombreArchivo = refSanitizada + "_" + clienteSanitizado + "_" + fechaStr + "_" + c.getId() + "_comercial.pdf";

        // Guardar archivo
        storageService.guardar(nombreArchivo, pdfBytes);

        // Registrar en auditoría
        String hashSha256 = calcularSha256(pdfBytes);
        registrarAuditoriaPdf(c, emailActual, "generacion_pdf", "comercial", nombreArchivo, hashSha256);

        String estadoAnterior = c.getEstado();
        c.setEstado("generada");
        c.setPdfComercialGenerado(nombreArchivo);
        cotizacionRepo.save(c);
        if (!"generada".equals(estadoAnterior)) {
            registrarAuditoriaEstado(c, emailActual, estadoAnterior, "generada");
        }
        pdfTecnicoService.generarPdfTecnico(cotizacionId, emailActual);

        log.info("PDF comercial generado para cotización id={}: {}", cotizacionId, nombreArchivo);
        return storageService.firmarUrl(nombreArchivo);
    }

    // ── Helpers privados ─────────────────────────────────────────────────────

    private byte[] renderizarPdf(String html) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar PDF comercial: " + e.getMessage(), e);
        }
    }

    private String calcularSha256(byte[] datos) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(datos);
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            log.warn("No se pudo calcular SHA-256: {}", e.getMessage());
            return "";
        }
    }

    private String sanitizarNombreArchivo(String nombre) {
        if (nombre == null) return "NONAME";
        String sanitizado = nombre.replaceAll("[^a-zA-Z0-9_\\-]", "_").replaceAll("_+", "_");
        return sanitizado.substring(0, Math.min(sanitizado.length(), 30));
    }

    private void registrarAuditoriaPdf(Cotizacion c, String emailActual, String evento,
                                        String tipoPdf, String nombreArchivo, String hash) {
        try {
            Auditoria a = new Auditoria();
            a.setCotizacionId(c.getId());
            a.setEvento(evento);
            a.setDetalle(objectMapper.writeValueAsString(Map.of(
                    "tipo", tipoPdf,
                    "archivo", nombreArchivo,
                    "sha256", hash)));
            auditoriaRepo.save(a);
        } catch (Exception e) {
            log.warn("No se pudo registrar auditoría PDF: {}", e.getMessage());
        }
    }

    private void registrarAuditoriaEstado(Cotizacion c, String emailActual,
                                           String estadoAnterior, String estadoNuevo) {
        try {
            Auditoria a = new Auditoria();
            a.setCotizacionId(c.getId());
            a.setEvento("cambio_estado");
            a.setEstadoAnterior(estadoAnterior);
            a.setEstadoNuevo(estadoNuevo);
            usuarioRepo.findByEmail(emailActual).ifPresent(u -> a.setUsuarioId(u.getId()));
            auditoriaRepo.save(a);
        } catch (Exception e) {
            log.warn("No se pudo registrar auditoría de estado: {}", e.getMessage());
        }
    }
}
