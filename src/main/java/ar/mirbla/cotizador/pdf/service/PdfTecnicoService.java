package ar.mirbla.cotizador.pdf.service;

import ar.mirbla.cotizador.admin.entity.Cliente;
import ar.mirbla.cotizador.admin.entity.ClienteFinal;
import ar.mirbla.cotizador.admin.repository.ClienteFinalRepository;
import ar.mirbla.cotizador.admin.repository.ClienteRepository;
import ar.mirbla.cotizador.catalogo.entity.Bloque;
import ar.mirbla.cotizador.catalogo.entity.NodoCatalogo;
import ar.mirbla.cotizador.catalogo.entity.TablaDesempeno;
import ar.mirbla.cotizador.catalogo.repository.BloqueRepository;
import ar.mirbla.cotizador.catalogo.repository.NodoCatalogoRepository;
import ar.mirbla.cotizador.catalogo.repository.TablaDesempenoRepository;
import ar.mirbla.cotizador.cotizacion.entity.*;
import ar.mirbla.cotizador.cotizacion.repository.*;
import ar.mirbla.cotizador.cotizacion.service.IntroService;
import ar.mirbla.cotizador.pdf.dto.BloquePdfDto;
import ar.mirbla.cotizador.pdf.dto.ItemPdfDto;
import ar.mirbla.cotizador.pdf.dto.UrlFirmadaDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Servicio de generación del PDF técnico.
 *
 * <p>Flujo:
 * <ol>
 *   <li>Cargar cotización con ítems y bloques resueltos.
 *   <li>Si no hay snapshot, congelar: setear {@code snapshot_at} en todos los bloques
 *       y {@code snapshot_generado_at} en la cotización.
 *   <li>Construir contexto Thymeleaf con la estructura del documento.
 *   <li>Renderizar el template {@code pdf/tecnico.html} → HTML.
 *   <li>Generar PDF con OpenHTMLtoPDF → byte[].
 *   <li>Guardar en {@link StorageService} y registrar hash SHA-256 en auditoría.
 *   <li>Devolver URL firmada.
 * </ol>
 * </p>
 */
@Service
public class PdfTecnicoService {

    private static final Logger log = LoggerFactory.getLogger(PdfTecnicoService.class);
    private static final DateTimeFormatter FECHA_DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_ARCHIVO = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CotizacionRepository cotizacionRepo;
    private final ItemRepository itemRepo;
    private final BloqueResueltoRepository bloqueResueltoRepo;
    private final AuditoriaRepository auditoriaRepo;
    private final CotizacionNotaRepository notaRepo;
    private final BloqueRepository bloqueRepo;
    private final ClienteRepository clienteRepo;
    private final ClienteFinalRepository clienteFinalRepo;
    private final StorageService storageService;
    private final SpringTemplateEngine templateEngine;
    private final ObjectMapper objectMapper;
    private final IntroService introService;
    private final NodoCatalogoRepository nodoCatalogoRepo;
    private final TablaDesempenoRepository tablaDesempenoRepo;

    public PdfTecnicoService(
            CotizacionRepository cotizacionRepo,
            ItemRepository itemRepo,
            BloqueResueltoRepository bloqueResueltoRepo,
            AuditoriaRepository auditoriaRepo,
            CotizacionNotaRepository notaRepo,
            BloqueRepository bloqueRepo,
            ClienteRepository clienteRepo,
            ClienteFinalRepository clienteFinalRepo,
            StorageService storageService,
            SpringTemplateEngine templateEngine,
            ObjectMapper objectMapper,
            IntroService introService,
            NodoCatalogoRepository nodoCatalogoRepo,
            TablaDesempenoRepository tablaDesempenoRepo) {
        this.cotizacionRepo = cotizacionRepo;
        this.itemRepo = itemRepo;
        this.bloqueResueltoRepo = bloqueResueltoRepo;
        this.auditoriaRepo = auditoriaRepo;
        this.notaRepo = notaRepo;
        this.bloqueRepo = bloqueRepo;
        this.clienteRepo = clienteRepo;
        this.clienteFinalRepo = clienteFinalRepo;
        this.storageService = storageService;
        this.templateEngine = templateEngine;
        this.objectMapper = objectMapper;
        this.introService = introService;
        this.nodoCatalogoRepo = nodoCatalogoRepo;
        this.tablaDesempenoRepo = tablaDesempenoRepo;
    }

    /**
     * Genera el PDF técnico para una cotización.
     *
     * @param cotizacionId id de la cotización
     * @param emailActual  email del usuario autenticado
     * @return URL firmada para descargar el PDF
     */
    @Transactional
    public UrlFirmadaDto generarPdfTecnico(int cotizacionId, String emailActual) {
        Cotizacion c = cotizacionRepo.findById(cotizacionId)
                .orElseThrow(() -> new NoSuchElementException("Cotización no encontrada: " + cotizacionId));

        // Una oferta generada se entrega siempre con el mismo archivo: no se vuelve a armar.
        boolean generada = "generada".equals(c.getEstado());
        if (generada && c.getPdfTecnicoGenerado() != null && storageService.existe(c.getPdfTecnicoGenerado())) {
            return storageService.firmarUrl(c.getPdfTecnicoGenerado());
        }

        // Congelar snapshot si no existe
        if (c.getSnapshotGeneradoAt() == null) {
            List<Item> items = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId);
            OffsetDateTime ahora = OffsetDateTime.now();
            for (Item item : items) {
                List<BloqueResuelto> bloques = bloqueResueltoRepo.findByItemIdOrderByOrden(item.getId());
                for (BloqueResuelto br : bloques) {
                    if (br.getSnapshotAt() == null) {
                        br.setSnapshotAt(ahora);
                        bloqueResueltoRepo.save(br);
                    }
                }
            }
            c.setSnapshotGeneradoAt(ahora);
            cotizacionRepo.save(c);
        }

        // Cargar datos para el template
        List<Item> items = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId);
        Map<String, String> titulosBloque = bloqueRepo.findAll().stream()
                .collect(Collectors.toMap(Bloque::getId, Bloque::getTitulo));

        List<ItemPdfDto> itemDtos = items.stream()
                .map(item -> toItemPdfDto(item, titulosBloque))
                .toList();

        List<CotizacionNota> notas = notaRepo.findByCotizacionIdOrderByOrden(cotizacionId);
        boolean hayDesvios = notas.stream().anyMatch(n -> "desvio".equals(n.getTipo()));

        String clienteNombre = c.getClienteId() != null
                ? clienteRepo.findById(c.getClienteId()).map(Cliente::getRazonSocial).orElse("")
                : "";
        String clienteFinalNombre = c.getClienteFinalId() != null
                ? clienteFinalRepo.findById(c.getClienteFinalId()).map(ClienteFinal::getRazonSocial).orElse(null)
                : null;

        String garantiaTexto = "Durante 12 meses a partir de la puesta en marcha o 18 meses desde la fecha de entrega, " +
                "lo que ocurra primero. Opera por mal funcionamiento o vicios ocultos de los elementos que conforman " +
                "el sistema de inyección; no incluye componentes eléctricos tales como fusibles, relés, bobinas, etc.";

        String footer = "MIRBLA S.A. · Parque Industrial Morón · Valentín Gómez 151 · (B1706FMA) Haedo · Bs. As. Argentina · " +
                "54 11 4629 0606 · info@mirbla-sa.com.ar · mirbla-sa.com.ar";

        // Generar intro y texto puente desde IntroService
        String intro = introService.generarIntro(c);
        String textoPuente = introService.generarTextoPuente(c, items);

        // Construir contexto Thymeleaf
        Context ctx = new Context();
        ctx.setVariable("cotizacion", c);
        ctx.setVariable("clienteNombre", clienteNombre);
        ctx.setVariable("clienteFinalNombre", clienteFinalNombre);
        ctx.setVariable("fechaDisplay", c.getFecha() != null ? c.getFecha().format(FECHA_DISPLAY) : "");
        ctx.setVariable("items", itemDtos);
        ctx.setVariable("condiciones", condicionesTexto(c));
        ctx.setVariable("notas", notas);
        ctx.setVariable("hayDesvios", hayDesvios);
        ctx.setVariable("garantia", c.isGarantiaIncluida() ? garantiaTexto : null);
        ctx.setVariable("footer", footer);
        ctx.setVariable("intro", intro);
        ctx.setVariable("textoPuente", textoPuente);

        // Renderizar HTML
        String html = templateEngine.process("pdf/tecnico", ctx);

        // Generar PDF
        byte[] pdfBytes = renderizarPdf(html);

        // Nombre del archivo
        String fechaStr = LocalDate.now().format(FECHA_ARCHIVO);
        String clienteSanitizado = sanitizarNombreArchivo(clienteNombre);
        String refSanitizada = sanitizarNombreArchivo(
                c.getReferenciaInterna() != null ? c.getReferenciaInterna() : "COT");
        // El archivo definitivo lleva el id: dos cotizaciones con la misma referencia no se pisan.
        String nombreArchivo = generada
                ? refSanitizada + "_" + clienteSanitizado + "_" + c.getId() + "_tecnico.pdf"
                : refSanitizada + "_" + clienteSanitizado + "_" + fechaStr + "_tecnico.pdf";

        // Guardar archivo
        storageService.guardar(nombreArchivo, pdfBytes);
        if (generada) {
            c.setPdfTecnicoGenerado(nombreArchivo);
            cotizacionRepo.save(c);
        }

        // Registrar hash SHA-256 en auditoría
        String hashSha256 = calcularSha256(pdfBytes);
        registrarAuditoriaPdf(c, emailActual, "generacion_pdf", "tecnico", nombreArchivo, hashSha256);

        log.info("PDF técnico generado para cotización id={}: {}", cotizacionId, nombreArchivo);
        return storageService.firmarUrl(nombreArchivo);
    }

    // ── Mappers privados ─────────────────────────────────────────────────────

    private ItemPdfDto toItemPdfDto(Item item, Map<String, String> titulosBloque) {
        List<BloqueResuelto> bloques = bloqueResueltoRepo.findByItemIdOrderByOrden(item.getId());

        // Los ítems anteriores a guardar el título se rotulan con el de su primera sección.
        String titulo = item.getTitulo() != null && !item.getTitulo().isBlank()
                ? item.getTitulo()
                : bloques.stream()
                        .filter(BloqueResuelto::isIncluido)
                        .min(Comparator.comparingInt(BloqueResuelto::getOrden))
                        .map(br -> tituloDe(br, titulosBloque))
                        .orElse("");

        List<BloquePdfDto> bloqueDtos = bloques.stream()
                .map(br -> toBloquePdfDto(br, titulosBloque))
                .toList();

        ItemPdfDto.BombaPdfDto bombaDto = resolverBombaPdf(item);

        return new ItemPdfDto(
                item.getNumeroDisplay() != null ? item.getNumeroDisplay() : "",
                titulo,
                item.getIntro(),
                item.getCantidad(),
                item.getTag(),
                item.getDetallePuntual(),
                bloqueDtos,
                item.getCodigoConfiguracionGenerado(),
                bombaDto);
    }

    private ItemPdfDto.BombaPdfDto resolverBombaPdf(Item item) {
        if (item.getBombaModeloId() == null || item.getBombaGolpes() == null
                || item.getBombaCabezalCodigo() == null) {
            return null;
        }
        List<TablaDesempeno> filas = tablaDesempenoRepo.findByModeloId(item.getBombaModeloId());
        TablaDesempeno fila = filas.stream()
                .filter(t -> t.getGolpesPorMinuto().equals(item.getBombaGolpes())
                        && t.getCabezalCodigo().equals(item.getBombaCabezalCodigo()))
                .findFirst()
                .orElse(null);
        if (fila == null) return null;

        String nombreModelo = nodoCatalogoRepo.findById(item.getBombaModeloId())
                .map(NodoCatalogo::getNombre)
                .orElse(item.getBombaModeloId());

        String cabezalDesc = fila.getCabezalDescripcion() != null
                ? fila.getCabezalDescripcion() : fila.getCabezalCodigo();

        return new ItemPdfDto.BombaPdfDto(
                item.getBombaFamiliaId(),
                item.getBombaModeloId(),
                nombreModelo,
                fila.getGolpesPorMinuto(),
                fila.getCabezalCodigo(),
                cabezalDesc,
                fila.getCaudalMinLh(),
                fila.getCaudalMaxLh(),
                fila.getPresionMaxBar()
        );
    }

    private BloquePdfDto toBloquePdfDto(BloqueResuelto br, Map<String, String> titulosBloque) {
        String titulo = tituloDe(br, titulosBloque);
        List<String> parrafos = new ArrayList<>();
        List<BloquePdfDto.BulletPdfDto> bullets = new ArrayList<>();
        boolean flagConfirmar = false;

        // Parsear flags
        try {
            JsonNode flags = objectMapper.readTree(br.getFlags() != null ? br.getFlags() : "{}");
            flagConfirmar = flags.path("confirmar").asBoolean(false);
        } catch (Exception e) {
            log.debug("No se pudo parsear flags del bloque {}: {}", br.getBloqueId(), e.getMessage());
        }

        // Parsear texto_resuelto
        try {
            if (br.getTextoResuelto() != null && !br.getTextoResuelto().isBlank()) {
                JsonNode root = objectMapper.readTree(br.getTextoResuelto());

                JsonNode parrafosNode = root.path("parrafos");
                if (parrafosNode.isArray()) {
                    parrafosNode.forEach(p -> parrafos.add(p.asText("")));
                }

                JsonNode bulletsNode = root.path("bullets");
                if (bulletsNode.isArray()) {
                    bulletsNode.forEach(b -> {
                        int nivel = b.path("n").asInt(1);
                        String texto = b.path("t").asText(b.path("texto").asText(""));
                        bullets.add(new BloquePdfDto.BulletPdfDto(nivel, texto));
                    });
                }
            }
        } catch (Exception e) {
            log.debug("No se pudo parsear texto_resuelto del bloque {}: {}", br.getBloqueId(), e.getMessage());
            // Usar el texto tal cual como fallback
            if (br.getTextoResuelto() != null) {
                parrafos.add(br.getTextoResuelto());
            }
        }

        return new BloquePdfDto(titulo, br.isIncluido(), parrafos, bullets,
                br.getDetallePuntual(), flagConfirmar);
    }

    private static String tituloDe(BloqueResuelto br, Map<String, String> titulosBloque) {
        return br.getTitulo() != null ? br.getTitulo() : titulosBloque.getOrDefault(br.getBloqueId(), br.getBloqueId());
    }

    private static List<String> condicionesTexto(Cotizacion c) {
        return c.getCondiciones().stream()
                .map(cond -> {
                    Object observacion = cond.get("observacion");
                    String base = cond.get("parametro") + ": " + cond.get("valorTexto");
                    return observacion == null || observacion.toString().isBlank() ? base : base + " (" + observacion + ")";
                })
                .toList();
    }

    // ── Helpers PDF ──────────────────────────────────────────────────────────

    private byte[] renderizarPdf(String html) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar PDF: " + e.getMessage(), e);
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
        return nombre.replaceAll("[^a-zA-Z0-9_\\-]", "_")
                     .replaceAll("_+", "_")
                     .substring(0, Math.min(nombre.replaceAll("[^a-zA-Z0-9_\\-]", "_").length(), 30));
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
}
