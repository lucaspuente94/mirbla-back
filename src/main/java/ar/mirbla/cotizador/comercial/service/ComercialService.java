package ar.mirbla.cotizador.comercial.service;

import ar.mirbla.cotizador.admin.entity.Cliente;
import ar.mirbla.cotizador.admin.entity.ClienteFinal;
import ar.mirbla.cotizador.admin.repository.ClienteFinalRepository;
import ar.mirbla.cotizador.admin.repository.ClienteRepository;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.catalogo.entity.Bloque;
import ar.mirbla.cotizador.catalogo.repository.BloqueRepository;
import ar.mirbla.cotizador.comercial.dto.*;
import ar.mirbla.cotizador.comercial.entity.OfertaComercial;
import ar.mirbla.cotizador.comercial.entity.PrecioItem;
import ar.mirbla.cotizador.comercial.repository.OfertaComercialRepository;
import ar.mirbla.cotizador.comercial.repository.PrecioItemRepository;
import ar.mirbla.cotizador.cotizacion.entity.Auditoria;
import ar.mirbla.cotizador.cotizacion.entity.BloqueResuelto;
import ar.mirbla.cotizador.cotizacion.entity.Cotizacion;
import ar.mirbla.cotizador.cotizacion.entity.Item;
import ar.mirbla.cotizador.cotizacion.repository.AuditoriaRepository;
import ar.mirbla.cotizador.cotizacion.repository.CotizacionRepository;
import ar.mirbla.cotizador.cotizacion.repository.ItemRepository;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Servicio del módulo comercial.
 *
 * <p>Gestiona la oferta comercial asociada a una cotización técnica:
 * consulta, guardado de condiciones, carga de precios por ítem,
 * transición a {@code lista_para_generar} y devolución al técnico.</p>
 *
 * <p><b>Guard:</b> todos los métodos exigen rol {@code COMERCIAL} o {@code ADMIN}.
 * El guard se aplica en el controller mediante {@code @PreAuthorize}.</p>
 *
 * <p><b>Extracción de texto del bloque resuelto:</b> {@code texto_resuelto} es un JSON
 * con estructura {@code {"parrafos": [...], "bullets": [...]}}.
 * El título del ítem se obtiene del bloque del catálogo; la descripción breve
 * es el primer párrafo del primer bloque resuelto incluido.</p>
 */
@Service
public class ComercialService {

    private static final Logger log = LoggerFactory.getLogger(ComercialService.class);

    private final CotizacionRepository cotizacionRepo;
    private final ItemRepository itemRepo;
    private final OfertaComercialRepository ofertaRepo;
    private final PrecioItemRepository precioItemRepo;
    private final AuditoriaRepository auditoriaRepo;
    private final UsuarioRepository usuarioRepo;
    private final ClienteRepository clienteRepo;
    private final ClienteFinalRepository clienteFinalRepo;
    private final BloqueRepository bloqueRepo;
    private final ObjectMapper objectMapper;

    public ComercialService(
            CotizacionRepository cotizacionRepo,
            ItemRepository itemRepo,
            OfertaComercialRepository ofertaRepo,
            PrecioItemRepository precioItemRepo,
            AuditoriaRepository auditoriaRepo,
            UsuarioRepository usuarioRepo,
            ClienteRepository clienteRepo,
            ClienteFinalRepository clienteFinalRepo,
            BloqueRepository bloqueRepo,
            ObjectMapper objectMapper) {
        this.cotizacionRepo = cotizacionRepo;
        this.itemRepo = itemRepo;
        this.ofertaRepo = ofertaRepo;
        this.precioItemRepo = precioItemRepo;
        this.auditoriaRepo = auditoriaRepo;
        this.usuarioRepo = usuarioRepo;
        this.clienteRepo = clienteRepo;
        this.clienteFinalRepo = clienteFinalRepo;
        this.bloqueRepo = bloqueRepo;
        this.objectMapper = objectMapper;
    }

    // ── Consulta ─────────────────────────────────────────────────────────────

    /**
     * Devuelve la vista comercial completa de una cotización.
     * Si la cotización no tiene oferta comercial aún, se devuelven valores por defecto.
     *
     * @param cotizacionId id de la cotización
     * @param emailActual  email del usuario autenticado
     * @return vista comercial con encabezado técnico e ítems con precios
     */
    @Transactional(readOnly = true)
    public ComercialDetalleDto getCotizacionComercial(int cotizacionId, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarComercialOAdmin(emailActual);

        Optional<OfertaComercial> ofertaOpt = ofertaRepo.findByCotizacionId(cotizacionId);

        String clienteNombre = c.getClienteId() != null
                ? clienteRepo.findById(c.getClienteId()).map(Cliente::getRazonSocial).orElse("")
                : "";
        String clienteFinalNombre = c.getClienteFinalId() != null
                ? clienteFinalRepo.findById(c.getClienteFinalId()).map(ClienteFinal::getRazonSocial).orElse(null)
                : null;

        List<Item> items = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId);
        Map<Integer, BigDecimal> precios = new HashMap<>();
        Map<Integer, Boolean> incluidosEnTotal = new HashMap<>();

        ofertaOpt.ifPresent(oferta -> {
            List<PrecioItem> precioss = precioItemRepo.findByOfertaComercialId(oferta.getId());
            precioss.forEach(pi -> {
                precios.put(pi.getItem().getId(), pi.getPrecioUnitario());
                incluidosEnTotal.put(pi.getItem().getId(), pi.isIncluidoEnTotal());
            });
        });

        // Pre-cargar títulos de bloques del catálogo para evitar N+1
        Map<String, String> titulosBloque = bloqueRepo.findAll().stream()
                .collect(Collectors.toMap(Bloque::getId, Bloque::getTitulo));

        List<ItemComercialDto> itemDtos = items.stream()
                .map(item -> toItemComercialDto(item, precios, incluidosEnTotal, titulosBloque))
                .toList();

        Integer ofertaId = ofertaOpt.map(OfertaComercial::getId).orElse(null);
        String moneda = ofertaOpt.map(OfertaComercial::getMoneda).orElse("USD");
        BigDecimal ivaPct = ofertaOpt.map(OfertaComercial::getIvaPct).orElse(new BigDecimal("21"));
        String formaPago = ofertaOpt.map(OfertaComercial::getFormaPago).orElse(null);
        Integer plazo = ofertaOpt.map(OfertaComercial::getPlazoEntregaDias).orElse(null);
        String lugar = ofertaOpt.map(OfertaComercial::getLugarEntrega).orElse(null);
        Integer validez = ofertaOpt.map(OfertaComercial::getValidezDias).orElse(null);
        String condiciones = ofertaOpt.map(OfertaComercial::getCondicionesGenerales).orElse(null);
        String leyenda = ofertaOpt.map(OfertaComercial::getLeyendaOc).orElse(null);
        String nota = ofertaOpt.map(OfertaComercial::getNotaComercial).orElse(null);

        return new ComercialDetalleDto(
                c.getId(), c.getReferenciaInterna(), c.getPrNumero(), c.getRevision(),
                c.getFecha(), c.getEstado(), clienteNombre, clienteFinalNombre, c.getProyecto(),
                c.getTipoPropuesta(), ofertaId, moneda, ivaPct, formaPago, plazo, lugar,
                validez, condiciones, leyenda, nota, itemDtos);
    }

    // ── Guardar condiciones ───────────────────────────────────────────────────

    /**
     * Crea o actualiza la oferta comercial con las condiciones del dto.
     * Transiciona la cotización a {@code en_proceso_comercial} si está en {@code pendiente_precio}.
     *
     * @param cotizacionId id de la cotización
     * @param dto          condiciones comerciales
     * @param emailActual  email del usuario autenticado
     */
    @Transactional
    public void guardarCondiciones(int cotizacionId, CondicionesComercialDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarComercialOAdmin(emailActual);

        OfertaComercial oferta = ofertaRepo.findByCotizacionId(cotizacionId)
                .orElseGet(() -> {
                    OfertaComercial nueva = new OfertaComercial();
                    nueva.setCotizacion(c);
                    return nueva;
                });

        if (dto.moneda() != null) oferta.setMoneda(dto.moneda());
        if (dto.ivaPct() != null) oferta.setIvaPct(dto.ivaPct());
        if (dto.formaPago() != null) oferta.setFormaPago(dto.formaPago());
        if (dto.plazoEntregaDias() != null) oferta.setPlazoEntregaDias(dto.plazoEntregaDias());
        if (dto.lugarEntrega() != null) oferta.setLugarEntrega(dto.lugarEntrega());
        if (dto.validezDias() != null) oferta.setValidezDias(dto.validezDias());
        if (dto.condicionesGenerales() != null) oferta.setCondicionesGenerales(dto.condicionesGenerales());
        if (dto.leyendaOc() != null) oferta.setLeyendaOc(dto.leyendaOc());
        if (dto.notaComercial() != null) oferta.setNotaComercial(dto.notaComercial());

        ofertaRepo.save(oferta);

        // Transición de estado si viene de pendiente_precio
        if ("pendiente_precio".equals(c.getEstado())) {
            String estadoAnterior = c.getEstado();
            c.setEstado("en_proceso_comercial");
            cotizacionRepo.save(c);
            registrarAuditoria(c, emailActual, "cambio_estado", estadoAnterior, "en_proceso_comercial", null);
            log.info("Cotización id={} transicionó a en_proceso_comercial por {}", cotizacionId, emailActual);
        }
    }

    // ── Guardar precios ───────────────────────────────────────────────────────

    /**
     * Realiza un upsert de los precios por ítem en la oferta comercial.
     * Si la oferta no existe, la crea con valores por defecto antes de guardar los precios.
     *
     * @param cotizacionId id de la cotización
     * @param precios      lista de precios a actualizar
     * @param emailActual  email del usuario autenticado
     */
    @Transactional
    public void guardarPrecios(int cotizacionId, List<PrecioItemDto> precios, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarComercialOAdmin(emailActual);

        OfertaComercial oferta = ofertaRepo.findByCotizacionId(cotizacionId)
                .orElseGet(() -> {
                    OfertaComercial nueva = new OfertaComercial();
                    nueva.setCotizacion(c);
                    return ofertaRepo.save(nueva);
                });

        for (PrecioItemDto pDto : precios) {
            Item item = itemRepo.findById(pDto.itemId())
                    .orElseThrow(() -> new NoSuchElementException("Ítem no encontrado: " + pDto.itemId()));
            if (!item.getCotizacionId().equals(cotizacionId)) {
                throw new IllegalArgumentException("El ítem " + pDto.itemId() + " no pertenece a esta cotización");
            }

            PrecioItem pi = precioItemRepo
                    .findByOfertaComercialIdAndItemId(oferta.getId(), pDto.itemId())
                    .orElseGet(() -> {
                        PrecioItem nuevo = new PrecioItem();
                        nuevo.setOfertaComercial(oferta);
                        nuevo.setItem(item);
                        return nuevo;
                    });

            pi.setPrecioUnitario(pDto.precioUnitario());
            pi.setIncluidoEnTotal(pDto.incluidoEnTotal());
            precioItemRepo.save(pi);
        }

        log.info("Precios guardados para cotización id={} por {}", cotizacionId, emailActual);
    }

    // ── Marcar lista ──────────────────────────────────────────────────────────

    /**
     * Valida que todos los ítems principales tienen precio cargado y transiciona
     * la cotización a {@code lista_para_generar}.
     *
     * @param cotizacionId id de la cotización
     * @param emailActual  email del usuario autenticado
     * @throws ComercialValidacionException si algún ítem principal no tiene precio
     */
    @Transactional
    public void marcarLista(int cotizacionId, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarComercialOAdmin(emailActual);

        if (!"en_proceso_comercial".equals(c.getEstado()) && !"en_revision".equals(c.getEstado())) {
            throw new ConflictException(
                    "Solo se puede marcar lista desde en_proceso_comercial o en_revision. Estado: " + c.getEstado());
        }

        OfertaComercial oferta = ofertaRepo.findByCotizacionId(cotizacionId)
                .orElseThrow(() -> new ConflictException("La cotización no tiene oferta comercial. Guardá las condiciones primero."));

        List<Item> itemsPrincipales = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId)
                .stream()
                .filter(i -> "principal".equals(i.getRelacion()))
                .toList();

        List<PrecioItem> preciosExistentes = precioItemRepo.findByOfertaComercialId(oferta.getId());
        Map<Integer, PrecioItem> preciosPorItemId = preciosExistentes.stream()
                .collect(Collectors.toMap(pi -> pi.getItem().getId(), pi -> pi));

        List<String> sinPrecio = itemsPrincipales.stream()
                .filter(item -> {
                    PrecioItem pi = preciosPorItemId.get(item.getId());
                    return pi == null || pi.getPrecioUnitario() == null;
                })
                .map(item -> item.getNumeroDisplay() != null ? item.getNumeroDisplay() : String.valueOf(item.getId()))
                .toList();

        if (!sinPrecio.isEmpty()) {
            throw new ComercialValidacionException(
                    "Los siguientes ítems principales no tienen precio cargado: " + String.join(", ", sinPrecio),
                    sinPrecio);
        }

        String estadoAnterior = c.getEstado();
        c.setEstado("lista_para_generar");
        cotizacionRepo.save(c);
        registrarAuditoria(c, emailActual, "cambio_estado", estadoAnterior, "lista_para_generar", null);
        log.info("Cotización id={} marcada lista_para_generar por {}", cotizacionId, emailActual);
    }

    // ── Devolver ──────────────────────────────────────────────────────────────

    /**
     * Devuelve la cotización al técnico para revisión.
     * Transiciona a {@code en_revision} y guarda el motivo.
     *
     * @param cotizacionId id de la cotización
     * @param motivo       motivo de la devolución; no puede ser blank
     * @param emailActual  email del usuario autenticado
     * @throws IllegalArgumentException si el motivo es blank
     */
    @Transactional
    public void devolver(int cotizacionId, String motivo, String emailActual) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de devolución no puede estar vacío");
        }

        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarComercialOAdmin(emailActual);

        String estadoAnterior = c.getEstado();
        c.setEstado("en_revision");
        c.setMotivoDevolucion(motivo);
        cotizacionRepo.save(c);

        registrarAuditoria(c, emailActual, "devolucion", estadoAnterior, "en_revision",
                Map.of("motivo", motivo));
        log.info("Cotización id={} devuelta a en_revision por {}. Motivo: {}", cotizacionId, emailActual, motivo);
    }

    // ── Helpers privados ─────────────────────────────────────────────────────

    private Cotizacion obtenerCotizacion(int id) {
        return cotizacionRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Cotización no encontrada: " + id));
    }

    private void verificarComercialOAdmin(String emailActual) {
        Usuario u = usuarioRepo.findByEmail(emailActual)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + emailActual));
        if (!u.hasRol(ar.mirbla.cotizador.auth.entity.Rol.COMERCIAL) && !u.hasRol(ar.mirbla.cotizador.auth.entity.Rol.ADMIN)) {
            throw new AccessDeniedException("Solo usuarios con rol COMERCIAL o ADMIN pueden acceder a este recurso");
        }
    }

    private ItemComercialDto toItemComercialDto(
            Item item,
            Map<Integer, BigDecimal> precios,
            Map<Integer, Boolean> incluidosEnTotal,
            Map<String, String> titulosBloque) {

        // Los ítems guardados antes de V14 no tienen título propio: se usa el del primer bloque.
        String titulo = item.getTitulo() != null && !item.getTitulo().isBlank()
                ? item.getTitulo()
                : item.getBloquesResueltos().stream()
                        .filter(BloqueResuelto::isIncluido)
                        .min(Comparator.comparingInt(BloqueResuelto::getOrden))
                        .map(br -> titulosBloque.getOrDefault(br.getBloqueId(), br.getBloqueId()))
                        .orElse("");

        // Descripción breve: primer párrafo del primer bloque resuelto incluido
        String descripcionBreve = item.getBloquesResueltos().stream()
                .filter(BloqueResuelto::isIncluido)
                .min(Comparator.comparingInt(BloqueResuelto::getOrden))
                .map(br -> extraerPrimerParrafo(br.getTextoResuelto()))
                .orElse("");

        BigDecimal precioUnitario = precios.get(item.getId());
        // Sin precio cargado, las alternativas y opcionales arrancan fuera del total.
        boolean incluidoEnTotal = incluidosEnTotal.getOrDefault(item.getId(), "principal".equals(item.getRelacion()));

        BigDecimal subtotal = null;
        if (precioUnitario != null) {
            subtotal = precioUnitario.multiply(BigDecimal.valueOf(item.getCantidad()));
        }

        return new ItemComercialDto(
                item.getId(), item.getNumeroDisplay(), titulo, descripcionBreve,
                item.getCantidad(), item.getRelacion(),
                precioUnitario, incluidoEnTotal, subtotal);
    }

    /**
     * Extrae el primer párrafo del JSON {@code texto_resuelto}.
     * El formato es {@code {"parrafos": ["..."], "bullets": [...]}}.
     */
    private String extraerPrimerParrafo(String textoResueltoJson) {
        if (textoResueltoJson == null || textoResueltoJson.isBlank()) return "";
        try {
            JsonNode root = objectMapper.readTree(textoResueltoJson);
            JsonNode parrafos = root.path("parrafos");
            if (parrafos.isArray() && !parrafos.isEmpty()) {
                String texto = parrafos.get(0).asText("");
                // Truncar a 200 caracteres para la vista de resumen
                return texto.length() > 200 ? texto.substring(0, 200) + "…" : texto;
            }
        } catch (Exception e) {
            log.debug("No se pudo parsear texto_resuelto: {}", e.getMessage());
        }
        return "";
    }

    private void registrarAuditoria(Cotizacion c, String emailActual, String evento,
                                     String estadoAnterior, String estadoNuevo,
                                     Map<String, ?> detalle) {
        try {
            Auditoria a = new Auditoria();
            a.setCotizacionId(c.getId());
            a.setEvento(evento);
            a.setEstadoAnterior(estadoAnterior);
            a.setEstadoNuevo(estadoNuevo);
            if (detalle != null) {
                a.setDetalle(objectMapper.writeValueAsString(detalle));
            }
            usuarioRepo.findByEmail(emailActual).ifPresent(u -> a.setUsuarioId(u.getId()));
            auditoriaRepo.save(a);
        } catch (Exception e) {
            log.warn("No se pudo registrar auditoría: {}", e.getMessage());
        }
    }
}
