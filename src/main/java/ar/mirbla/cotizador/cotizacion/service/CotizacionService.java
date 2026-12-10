package ar.mirbla.cotizador.cotizacion.service;

import ar.mirbla.cotizador.admin.entity.Cliente;
import ar.mirbla.cotizador.admin.entity.ClienteFinal;
import ar.mirbla.cotizador.admin.repository.ClienteFinalRepository;
import ar.mirbla.cotizador.admin.repository.ClienteRepository;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.cotizacion.dto.*;
import ar.mirbla.cotizador.cotizacion.entity.*;
import ar.mirbla.cotizador.cotizacion.repository.*;
import ar.mirbla.cotizador.resolucion.dto.BloqueResueltoDto;
import ar.mirbla.cotizador.resolucion.dto.BombaSeleccionadaDto;
import ar.mirbla.cotizador.resolucion.dto.ItemNumeracionInputDto;
import ar.mirbla.cotizador.resolucion.dto.ItemResolverInputDto;
import ar.mirbla.cotizador.resolucion.dto.ItemResueltoDto;
import ar.mirbla.cotizador.resolucion.dto.UnidadesDto;
import ar.mirbla.cotizador.resolucion.engine.NumeracionService;
import ar.mirbla.cotizador.resolucion.service.ResolucionService;
import ar.mirbla.cotizador.imagen.service.R2StorageService;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Servicio de cotizaciones técnicas.
 *
 * <p>Gestiona el ciclo de vida completo de una cotización:
 * creación (nueva / basada en / nueva revisión), edición del encabezado,
 * alta-baja-reorden de ítems con resolución por el motor, actualización de bloques
 * y notas, y transiciones de estado.</p>
 *
 * <p><b>Guard granular:</b> la edición de una cotización requiere ser el creador ({@code creado_por})
 * o tener rol ADMIN. Se lanza {@link org.springframework.security.access.AccessDeniedException}
 * si el usuario no cumple ninguna condición.</p>
 *
 * <p><b>Decisión de diseño — principal como String:</b> los métodos reciben {@code emailActual}
 * en lugar de {@code UserDetails} porque {@link ar.mirbla.cotizador.auth.filter.JwtAuthFilter}
 * registra el principal como un {@code String} plano (email), no como {@code UserDetails}.</p>
 *
 * <p><b>Paginación:</b> {@code listar()} usa native query con {@code ORDER BY} embebido;
 * no se debe pasar {@code Sort} en el {@code Pageable} para evitar que Spring Data
 * traduzca nombres de campo Java a nombres de columna SQL incorrectamente.</p>
 */
@Service
public class CotizacionService {

    private static final Logger log = LoggerFactory.getLogger(CotizacionService.class);
    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("ddMMyy");
    private static final Set<String> ESTADOS_EDITABLES = Set.of("borrador_tecnico", "en_revision");
    private static final String EVENTO_MODIFICACION = "modificacion";
    private static final String RELACION_PRINCIPAL = "principal";
    private static final Set<String> RELACIONES =
            Set.of(RELACION_PRINCIPAL, "alternativa_de", "opcional", "adicional", "deduccion", "servicio");

    private final CotizacionRepository cotizacionRepo;
    private final ItemRepository itemRepo;
    private final BloqueResueltoRepository bloqueResueltoRepo;
    private final AuditoriaRepository auditoriaRepo;
    private final CotizacionCondicionRepository condicionRepo;
    private final CotizacionNotaRepository notaRepo;
    private final UsuarioRepository usuarioRepo;
    private final ClienteRepository clienteRepo;
    private final ClienteFinalRepository clienteFinalRepo;
    private final ResolucionService resolucionService;
    private final NumeracionService numeracionService;
    private final IntroService introService;
    private final ObjectMapper objectMapper;
    private final R2StorageService r2StorageService;

    public CotizacionService(
            CotizacionRepository cotizacionRepo,
            ItemRepository itemRepo,
            BloqueResueltoRepository bloqueResueltoRepo,
            AuditoriaRepository auditoriaRepo,
            CotizacionCondicionRepository condicionRepo,
            CotizacionNotaRepository notaRepo,
            UsuarioRepository usuarioRepo,
            ClienteRepository clienteRepo,
            ClienteFinalRepository clienteFinalRepo,
            ResolucionService resolucionService,
            NumeracionService numeracionService,
            IntroService introService,
            ObjectMapper objectMapper,
            R2StorageService r2StorageService
    ) {
        this.cotizacionRepo = cotizacionRepo;
        this.itemRepo = itemRepo;
        this.bloqueResueltoRepo = bloqueResueltoRepo;
        this.auditoriaRepo = auditoriaRepo;
        this.condicionRepo = condicionRepo;
        this.notaRepo = notaRepo;
        this.usuarioRepo = usuarioRepo;
        this.clienteRepo = clienteRepo;
        this.clienteFinalRepo = clienteFinalRepo;
        this.resolucionService = resolucionService;
        this.numeracionService = numeracionService;
        this.introService = introService;
        this.objectMapper = objectMapper;
        this.r2StorageService = r2StorageService;
    }

    // ── Crear cotización ─────────────────────────────────────────────────────

    /**
     * Crea una cotización nueva, basada en otra o como nueva revisión.
     *
     * @param dto         parámetros de creación
     * @param emailActual email del usuario autenticado
     * @return resumen de la cotización creada
     */
    @Transactional
    public CotizacionResumenDto crearCotizacion(CrearCotizacionRequestDto dto, String emailActual) {
        Usuario usuario = buscarUsuarioPorEmail(emailActual);

        return switch (dto.origen()) {
            case "nueva" -> crearNueva(dto, usuario);
            case "basada_en" -> crearBasadaEn(dto, usuario);
            case "nueva_revision" -> crearNuevaRevision(dto, usuario);
            default -> throw new IllegalArgumentException(
                    "Origen inválido: " + dto.origen() + ". Válidos: nueva, basada_en, nueva_revision");
        };
    }

    private CotizacionResumenDto crearNueva(CrearCotizacionRequestDto dto, Usuario usuario) {
        Cotizacion c = new Cotizacion();
        c.setCreadoPor(usuario);
        c.setEstado("borrador_tecnico");
        c.setClienteId(dto.clienteId());
        c.setProyecto(dto.proyecto());
        c.setTipoPropuesta(dto.tipoPropuesta() != null ? dto.tipoPropuesta() : "firme");
        c.setAlcance(dto.alcance() != null ? dto.alcance() : "solo_tecnica");
        c.setReferenciaInterna(generarReferencia(dto.clienteId()));
        cotizacionRepo.save(c);
        log.info("Cotización nueva creada id={} ref={}", c.getId(), c.getReferenciaInterna());
        return toResumenDto(c, 0L, false);
    }

    private CotizacionResumenDto crearBasadaEn(CrearCotizacionRequestDto dto, Usuario usuario) {
        if (dto.cotizacionOrigenId() == null) {
            throw new IllegalArgumentException("Para origen basada_en se requiere cotizacionOrigenId");
        }
        Cotizacion origen = cotizacionRepo.findById(dto.cotizacionOrigenId())
                .orElseThrow(() -> new NoSuchElementException("Cotización origen no encontrada: "
                        + dto.cotizacionOrigenId()));

        Cotizacion c = copiarEncabezado(origen, usuario);
        c.setReferenciaInterna(generarReferencia(c.getClienteId()));
        c.setRevision((short) 1);
        cotizacionRepo.save(c);
        copiarItemsYResolver(origen.getId(), c);
        log.info("Cotización basada_en creada id={}", c.getId());
        return toResumenDto(c, itemRepo.countByCotizacionId(c.getId()), false);
    }

    private CotizacionResumenDto crearNuevaRevision(CrearCotizacionRequestDto dto, Usuario usuario) {
        if (dto.cotizacionOrigenId() == null) {
            throw new IllegalArgumentException("Para origen nueva_revision se requiere cotizacionOrigenId");
        }
        Cotizacion origen = cotizacionRepo.findById(dto.cotizacionOrigenId())
                .orElseThrow(() -> new NoSuchElementException("Cotización origen no encontrada: "
                        + dto.cotizacionOrigenId()));

        Cotizacion c = copiarEncabezado(origen, usuario);
        c.setReferenciaInterna(origen.getReferenciaInterna());
        c.setRevision((short) (origen.getRevision() + 1));
        cotizacionRepo.save(c);
        copiarItemsYResolver(origen.getId(), c);
        log.info("Nueva revisión creada id={} rev={}", c.getId(), c.getRevision());
        return toResumenDto(c, itemRepo.countByCotizacionId(c.getId()), false);
    }

    // ── Duplicar cotización ──────────────────────────────────────────────────

    /**
     * Duplica una cotización existente: copia su encabezado, ítems y notas en una nueva
     * cotización con estado {@code borrador_tecnico} y referencia {@code {original}-COPIA}.
     *
     * <p>Los ítems se re-resuelven contra el catálogo actual (mismo comportamiento que
     * {@code basada_en}).</p>
     *
     * @param cotizacionId id de la cotización a duplicar
     * @param emailActual  email del usuario autenticado; pasa a ser el creador de la copia
     * @return resumen de la cotización nueva
     * @throws java.util.NoSuchElementException si la cotización origen no existe
     */
    @Transactional
    public CotizacionResumenDto duplicar(Integer cotizacionId, String emailActual) {
        Usuario usuario = buscarUsuarioPorEmail(emailActual);
        Cotizacion origen = obtenerCotizacion(cotizacionId);

        Cotizacion copia = copiarEncabezado(origen, usuario);
        String refOrigen = origen.getReferenciaInterna() != null
                ? origen.getReferenciaInterna() : "COT";
        copia.setReferenciaInterna(refOrigen + "-COPIA");
        copia.setRevision((short) 1);
        copia.setFecha(LocalDate.now());
        cotizacionRepo.save(copia);

        copiarItemsYResolver(origen.getId(), copia);
        copiarNotas(origen.getId(), copia.getId());

        log.info("Cotización id={} duplicada como id={} por {}", cotizacionId, copia.getId(), emailActual);
        return toResumenDto(copia, itemRepo.countByCotizacionId(copia.getId()), true);
    }

    // ── Encabezado ───────────────────────────────────────────────────────────

    /**
     * Actualiza el encabezado de una cotización y recalcula intro/puente.
     *
     * @param cotizacionId id de la cotización
     * @param dto          datos del encabezado
     * @param emailActual  email del usuario autenticado
     * @return cotización actualizada
     */
    @Transactional
    public CotizacionDetalleDto actualizarEncabezado(
            Integer cotizacionId, ActualizarEncabezadoRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPermiso(c, emailActual);

        if (dto.prNumero() != null) c.setPrNumero(dto.prNumero());
        if (dto.fecha() != null) c.setFecha(dto.fecha());
        if (dto.ciudad() != null) c.setCiudad(dto.ciudad());
        if (dto.tipoPropuesta() != null) c.setTipoPropuesta(dto.tipoPropuesta());
        if (dto.alcance() != null) c.setAlcance(dto.alcance());
        if (dto.clienteId() != null) c.setClienteId(dto.clienteId());
        if (dto.clienteFinalId() != null) c.setClienteFinalId(dto.clienteFinalId());
        if (dto.contactoId() != null) c.setContactoId(dto.contactoId());
        if (dto.contacto() != null) c.setContacto(dto.contacto().isBlank() ? null : dto.contacto().trim());
        if (dto.proyecto() != null) c.setProyecto(dto.proyecto());
        c.setGarantiaIncluida(dto.garantiaIncluida());
        if (dto.unidadPresion() != null) c.setUnidadPresion(dto.unidadPresion());
        if (dto.unidadCaudal() != null) c.setUnidadCaudal(dto.unidadCaudal());
        if (dto.condiciones() != null) c.setCondiciones(dto.condiciones());

        if (dto.asignadoAId() != null) {
            Usuario asignado = usuarioRepo.findById(dto.asignadoAId())
                    .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + dto.asignadoAId()));
            c.setAsignadoA(asignado);
        }

        cotizacionRepo.save(c);
        return toDetalleDto(c, emailActual);
    }

    // ── Ítems ────────────────────────────────────────────────────────────────

    /**
     * Agrega un ítem a la cotización y lo resuelve con el motor.
     *
     * @param cotizacionId id de la cotización
     * @param dto          datos del ítem
     * @param emailActual  email del usuario
     * @return detalle completo de la cotización actualizada
     */
    @Transactional
    public CotizacionDetalleDto agregarItem(
            Integer cotizacionId, AgregarItemRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPermiso(c, emailActual);

        exigirReglas(dto);
        ItemResueltoDto resuelto = resolverItem(dto, c);

        // Calcular nuevo orden
        List<Item> existentes = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId);
        short nuevoOrden = (short) (existentes.size());

        Item item = new Item();
        item.setCotizacionId(cotizacionId);
        item.setOrden(nuevoOrden);
        item.setPlantillaId(dto.plantillaId());
        item.setRelacion(dto.relacion() != null ? relacionGuardada(dto.relacion()) : RELACION_PRINCIPAL);
        item.setItemPadreId(dto.itemPadreId());
        item.setCantidad(dto.cantidad() > 0 ? dto.cantidad() : 1);
        item.setTag(dto.tag());
        item.setDetallePuntual(dto.detallePuntual());
        item.setImagenUrl(dto.imagenClave());
        item.setCampos(dto.campos() != null ? dto.campos() : Map.of());
        aplicarResuelto(item, resuelto);

        if (dto.bomba() != null) {
            item.setBombaFamiliaId(dto.bomba().familiaId());
            item.setBombaModeloId(dto.bomba().modeloId());
            item.setBombaGolpes(dto.bomba().golpes());
            item.setBombaCabezalCodigo(dto.bomba().cabezal());
        }

        // Las opciones llevan el id del ítem, que recién existe después del primer guardado.
        itemRepo.save(item);
        agregarOpciones(item, dto.opciones());

        guardarBloquesResueltos(item, resuelto, AjustesBloques.de(dto), dto.textosEditados());
        renumerarItems(cotizacionId);
        cotizacionRepo.save(c);

        return toDetalleDto(c, emailActual);
    }

    /**
     * Actualiza un ítem existente y re-resuelve sus bloques.
     */
    @Transactional
    public CotizacionDetalleDto actualizarItem(
            Integer cotizacionId, Integer itemId,
            AgregarItemRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPermiso(c, emailActual);

        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new NoSuchElementException("Ítem no encontrado: " + itemId));
        if (!item.getCotizacionId().equals(cotizacionId)) {
            throw new IllegalArgumentException("El ítem no pertenece a la cotización indicada");
        }

        exigirReglas(dto);
        ItemResueltoDto resuelto = resolverItem(dto, c);

        item.setPlantillaId(dto.plantillaId());
        item.setRelacion(dto.relacion() != null ? relacionGuardada(dto.relacion()) : item.getRelacion());
        item.setItemPadreId(dto.itemPadreId());
        item.setCantidad(dto.cantidad() > 0 ? dto.cantidad() : item.getCantidad());
        item.setTag(dto.tag());
        item.setDetallePuntual(dto.detallePuntual());
        item.setImagenUrl(dto.imagenClave());
        if (dto.campos() != null) item.setCampos(dto.campos());
        aplicarResuelto(item, resuelto);

        if (dto.bomba() != null) {
            item.setBombaFamiliaId(dto.bomba().familiaId());
            item.setBombaModeloId(dto.bomba().modeloId());
            item.setBombaGolpes(dto.bomba().golpes());
            item.setBombaCabezalCodigo(dto.bomba().cabezal());
        }

        // item_opcion es único por (ítem, eje): las filas viejas tienen que borrarse antes de insertar las nuevas.
        item.getOpciones().clear();
        item.getBloquesResueltos().clear();
        itemRepo.saveAndFlush(item);
        agregarOpciones(item, dto.opciones());
        guardarBloquesResueltos(item, resuelto, AjustesBloques.de(dto), dto.textosEditados());
        renumerarItems(cotizacionId);
        cotizacionRepo.save(c);
        return toDetalleDto(c, emailActual);
    }

    /**
     * Elimina un ítem y renumera los restantes.
     */
    @Transactional
    public CotizacionDetalleDto eliminarItem(
            Integer cotizacionId, Integer itemId, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPermiso(c, emailActual);

        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new NoSuchElementException("Ítem no encontrado: " + itemId));
        if (!item.getCotizacionId().equals(cotizacionId)) {
            throw new IllegalArgumentException("El ítem no pertenece a la cotización indicada");
        }

        itemRepo.delete(item);
        renumerarItems(cotizacionId);
        cotizacionRepo.save(c);
        return toDetalleDto(c, emailActual);
    }

    /**
     * Reordena los ítems según la lista de ids recibida y renumera.
     */
    @Transactional
    public CotizacionDetalleDto reordenarItems(
            Integer cotizacionId, ReordenarItemsRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPermiso(c, emailActual);

        List<Item> items = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId);
        Map<Integer, Item> porId = new HashMap<>();
        items.forEach(i -> porId.put(i.getId(), i));

        for (int i = 0; i < dto.itemIds().size(); i++) {
            Item item = porId.get(dto.itemIds().get(i));
            if (item == null) {
                throw new IllegalArgumentException("Ítem no encontrado en esta cotización: " + dto.itemIds().get(i));
            }
            item.setOrden((short) i);
            itemRepo.save(item);
        }

        renumerarItems(cotizacionId);
        cotizacionRepo.save(c);
        return toDetalleDto(c, emailActual);
    }

    /**
     * Actualiza incluido y detalle_puntual de los bloques sin re-resolver.
     */
    @Transactional
    public CotizacionDetalleDto actualizarBloques(
            Integer cotizacionId, Integer itemId,
            ActualizarBloquesRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPermiso(c, emailActual);

        for (ActualizarBloquesRequestDto.BloqueUpdateDto upd : dto.bloques()) {
            BloqueResuelto br = bloqueResueltoRepo.findById(upd.bloqueResueltoId())
                    .orElseThrow(() -> new NoSuchElementException(
                            "BloqueResuelto no encontrado: " + upd.bloqueResueltoId()));
            br.setIncluido(upd.incluido());
            br.setDetallePuntual(upd.detallePuntual());
            bloqueResueltoRepo.save(br);
        }

        cotizacionRepo.save(c);
        return toDetalleDto(c, emailActual);
    }

    // ── Notas ────────────────────────────────────────────────────────────────

    /**
     * Reemplaza la lista completa de notas de la cotización.
     */
    @Transactional
    public CotizacionDetalleDto actualizarNotas(
            Integer cotizacionId, ActualizarNotasRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPermiso(c, emailActual);

        notaRepo.deleteByCotizacionId(cotizacionId);

        if (dto.notas() != null) {
            dto.notas().forEach(n -> {
                CotizacionNota nota = new CotizacionNota();
                nota.setCotizacionId(cotizacionId);
                nota.setTipo(n.tipo());
                nota.setOrigen(n.origen());
                nota.setNotaBibliotecaId(n.notaBibliotecaId());
                nota.setTexto(n.texto());
                nota.setOrden(n.orden());
                notaRepo.save(nota);
            });
        }

        cotizacionRepo.save(c);
        return toDetalleDto(c, emailActual);
    }

    // ── Transiciones de estado ───────────────────────────────────────────────

    /**
     * Envía la cotización a comercial: {@code borrador_tecnico} → {@code pendiente_precio}.
     * Solo puede ejecutarlo el creador o un ADMIN.
     *
     * @throws ConflictException si el estado actual no permite la transición
     */
    @Transactional
    public CotizacionResumenDto enviarAComercial(
            Integer cotizacionId, EnviarComercialRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPropietarioOAdmin(c, emailActual);

        if (!"borrador_tecnico".equals(c.getEstado())) {
            throw new ConflictException(
                    "Solo se puede enviar a comercial desde borrador_tecnico. Estado actual: " + c.getEstado());
        }

        String estadoAnterior = c.getEstado();
        c.setEstado("pendiente_precio");
        cotizacionRepo.save(c);

        registrarAuditoria(c, emailActual, "cambio_estado", estadoAnterior, "pendiente_precio",
                dto != null && dto.comentario() != null ? Map.of("comentario", dto.comentario()) : null);

        log.info("Cotización id={} enviada a comercial por {}", cotizacionId, emailActual);
        return toResumenDto(c, itemRepo.countByCotizacionId(cotizacionId), false);
    }

    /**
     * Reenvía la cotización a comercial: {@code en_revision} → {@code pendiente_precio}.
     */
    @Transactional
    public CotizacionResumenDto reenviar(
            Integer cotizacionId, EnviarComercialRequestDto dto, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        verificarPropietarioOAdmin(c, emailActual);

        if (!"en_revision".equals(c.getEstado())) {
            throw new ConflictException(
                    "Solo se puede reenviar desde en_revision. Estado actual: " + c.getEstado());
        }

        String estadoAnterior = c.getEstado();
        c.setEstado("pendiente_precio");
        cotizacionRepo.save(c);
        itemRepo.findByCotizacionIdOrderByOrden(cotizacionId).forEach(item -> item.setCorreccionPedida(null));

        registrarAuditoria(c, emailActual, "cambio_estado", estadoAnterior, "pendiente_precio",
                dto != null && dto.comentario() != null ? Map.of("comentario", dto.comentario()) : null);

        return toResumenDto(c, itemRepo.countByCotizacionId(cotizacionId), false);
    }

    /**
     * Un técnico toma una cotización devuelta que quedó sin destinatario.
     *
     * @throws ConflictException si no está devuelta o ya la tomó otra persona
     */
    @Transactional
    public CotizacionDetalleDto tomar(Integer cotizacionId, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        Usuario usuario = buscarUsuarioPorEmail(emailActual);

        if (!"en_revision".equals(c.getEstado())) {
            throw new ConflictException("Solo se puede tomar una cotización devuelta para corregir");
        }
        if (c.getAsignadoA() != null && !c.getAsignadoA().getId().equals(usuario.getId())) {
            throw new ConflictException("Ya la tomó " + c.getAsignadoA().getNombre());
        }

        c.setAsignadoA(usuario);
        cotizacionRepo.save(c);
        registrarAuditoria(c, emailActual, "toma", null, null, null);
        return toDetalleDto(c, emailActual);
    }

    // ── Consultas ────────────────────────────────────────────────────────────

    /**
     * Recorrido de la cotización: quién la armó y cada paso posterior, del más viejo al más nuevo.
     * Las descargas de PDF no se listan.
     */
    @Transactional(readOnly = true)
    public List<EventoHistorialDto> historial(Integer cotizacionId) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        List<Auditoria> eventos = auditoriaRepo.findByCotizacionIdOrderByIdAsc(cotizacionId).stream()
                .filter(a -> !"generacion_pdf".equals(a.getEvento()))
                .toList();
        Map<Integer, String> nombres = usuarioRepo.findAllById(
                        eventos.stream().map(Auditoria::getUsuarioId).filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Usuario::getId, Usuario::getNombre));

        List<EventoHistorialDto> historial = new ArrayList<>();
        historial.add(new EventoHistorialDto("creacion", null, "borrador_tecnico",
                c.getCreadoPor().getNombre(), Map.of(), c.getCreadoAt()));
        eventos.forEach(a -> historial.add(new EventoHistorialDto(
                a.getEvento(), a.getEstadoAnterior(), a.getEstadoNuevo(),
                nombres.get(a.getUsuarioId()), detalleDe(a), a.getCreadoAt())));
        return historial;
    }

    private Map<String, Object> detalleDe(Auditoria a) {
        if (a.getDetalle() == null) return Map.of();
        try {
            return objectMapper.readValue(a.getDetalle(), new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    /**
     * Lista cotizaciones con filtros opcionales, paginada.
     * Marcar {@code esEditable=true} solo para cotizaciones del usuario actual.
     *
     * @param estado      filtrar por estado exacto; {@code null} = todos
     * @param tecnicoId   filtrar por {@code creado_por}; {@code null} = todos
     * @param clienteId   filtrar por cliente; {@code null} = todos
     * @param q           búsqueda parcial en {@code referencia_interna} y {@code proyecto}; {@code null} = sin filtro
     * @param pageable    paginación sin Sort (ORDER BY embebido en la query)
     * @param emailActual email del usuario autenticado
     * @return página de resúmenes
     */
    @Transactional(readOnly = true)
    public Page<CotizacionResumenDto> listar(
            String estado, Integer tecnicoId, Integer clienteId, String q,
            Pageable pageable, String emailActual) {
        Usuario usuarioActual = buscarUsuarioPorEmail(emailActual);
        Page<Cotizacion> page = cotizacionRepo.buscarConFiltros(
                estado, tecnicoId, clienteId, q, pageable);
        return page.map(c -> {
            long count = itemRepo.countByCotizacionId(c.getId());
            return toResumenDto(c, count, esEditable(c, usuarioActual));
        });
    }

    /**
     * Obtiene el detalle completo de una cotización incluyendo ítems, bloques resueltos y notas.
     *
     * @param cotizacionId id de la cotización
     * @param emailActual  email del usuario autenticado
     * @return detalle de la cotización
     * @throws java.util.NoSuchElementException si la cotización no existe
     */
    @Transactional(readOnly = true)
    public CotizacionDetalleDto obtenerDetalle(Integer cotizacionId, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotizacionId);
        return toDetalleDto(c, emailActual);
    }

    // ── Helpers privados ─────────────────────────────────────────────────────

    private Cotizacion obtenerCotizacion(Integer id) {
        return cotizacionRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Cotización no encontrada: " + id));
    }

    private Usuario buscarUsuarioPorEmail(String email) {
        return usuarioRepo.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + email));
    }

    /**
     * Exige que el usuario pueda modificar la cotización y que siga en el sector técnico.
     * Deja asentado en el historial quién la modificó.
     */
    private void verificarPermiso(Cotizacion c, String emailActual) {
        Usuario u = verificarPropietarioOAdmin(c, emailActual);
        if (!ESTADOS_EDITABLES.contains(c.getEstado())) {
            throw new ConflictException("generada".equals(c.getEstado())
                    ? "La oferta ya fue generada y queda como se emitió. Para cambiarla creá una nueva revisión."
                    : "La cotización está en Comercial; para modificarla tiene que ser devuelta.");
        }
        registrarModificacion(c, u);
    }

    /** Pueden operar la cotización quien la armó, quien la tiene derivada y ADMIN. */
    private Usuario verificarPropietarioOAdmin(Cotizacion c, String emailActual) {
        Usuario u = buscarUsuarioPorEmail(emailActual);
        if (!esResponsable(c, u)) {
            throw new AccessDeniedException("Solo el técnico propietario o ADMIN puede editar esta cotización");
        }
        return u;
    }

    private boolean esResponsable(Cotizacion c, Usuario u) {
        return esAdmin(u)
                || c.getCreadoPor().getId().equals(u.getId())
                || (c.getAsignadoA() != null && c.getAsignadoA().getId().equals(u.getId()));
    }

    private boolean esEditable(Cotizacion c, Usuario u) {
        return ESTADOS_EDITABLES.contains(c.getEstado()) && esResponsable(c, u);
    }

    // Un evento por tanda: el asistente guarda cada cambio y no interesa uno por llamada.
    // El armado inicial de quien la creó no cuenta como modificación.
    private void registrarModificacion(Cotizacion c, Usuario u) {
        boolean armadoInicial = "borrador_tecnico".equals(c.getEstado()) && c.getCreadoPor().getId().equals(u.getId());
        if (armadoInicial) return;
        boolean yaAsentada = auditoriaRepo.findFirstByCotizacionIdOrderByIdDesc(c.getId())
                .filter(a -> EVENTO_MODIFICACION.equals(a.getEvento()) && u.getId().equals(a.getUsuarioId()))
                .isPresent();
        if (!yaAsentada) {
            registrarAuditoria(c, u.getEmail(), EVENTO_MODIFICACION, null, null, null);
        }
    }

    private boolean esAdmin(Usuario u) {
        return u.hasRol(ar.mirbla.cotizador.auth.entity.Rol.ADMIN);
    }

    private String generarReferencia(Integer clienteId) {
        String iniciales = "COT";
        if (clienteId != null) {
            Optional<Cliente> cliente = clienteRepo.findById(clienteId);
            if (cliente.isPresent()) {
                iniciales = extraerIniciales(cliente.get().getRazonSocial());
            }
        }
        return iniciales + LocalDate.now().format(FECHA_FMT);
    }

    private String extraerIniciales(String razonSocial) {
        if (razonSocial == null || razonSocial.isBlank()) return "COT";
        String[] palabras = razonSocial.trim().toUpperCase().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : palabras) {
            if (!p.isBlank() && sb.length() < 6) {
                sb.append(p.charAt(0));
            }
        }
        return sb.length() > 0 ? sb.toString() : "COT";
    }

    private Cotizacion copiarEncabezado(Cotizacion origen, Usuario nuevoCreador) {
        Cotizacion c = new Cotizacion();
        c.setCreadoPor(nuevoCreador);
        c.setEstado("borrador_tecnico");
        c.setClienteId(origen.getClienteId());
        c.setClienteFinalId(origen.getClienteFinalId());
        c.setContactoId(origen.getContactoId());
        c.setContacto(origen.getContacto());
        c.setProyecto(origen.getProyecto());
        c.setTipoPropuesta(origen.getTipoPropuesta());
        c.setAlcance(origen.getAlcance());
        c.setUnidadPresion(origen.getUnidadPresion());
        c.setUnidadCaudal(origen.getUnidadCaudal());
        c.setGarantiaIncluida(origen.isGarantiaIncluida());
        c.setCiudad(origen.getCiudad());
        c.setCondiciones(new ArrayList<>(origen.getCondiciones()));
        return c;
    }

    private void copiarItemsYResolver(Integer origenId, Cotizacion destino) {
        List<Item> itemsOrigen = itemRepo.findByCotizacionIdOrderByOrden(origenId);
        for (Item itemOrigen : itemsOrigen) {
            Item nuevoItem = new Item();
            nuevoItem.setCotizacionId(destino.getId());
            nuevoItem.setOrden(itemOrigen.getOrden());
            nuevoItem.setPlantillaId(itemOrigen.getPlantillaId());
            nuevoItem.setRelacion(itemOrigen.getRelacion());
            nuevoItem.setItemPadreId(itemOrigen.getItemPadreId());
            nuevoItem.setCantidad(itemOrigen.getCantidad());
            nuevoItem.setTag(itemOrigen.getTag());
            nuevoItem.setImagenUrl(itemOrigen.getImagenUrl());
            nuevoItem.setDetallePuntual(itemOrigen.getDetallePuntual());
            nuevoItem.setCampos(new HashMap<>(itemOrigen.getCampos()));
            nuevoItem.setBombaFamiliaId(itemOrigen.getBombaFamiliaId());
            nuevoItem.setBombaModeloId(itemOrigen.getBombaModeloId());
            nuevoItem.setBombaGolpes(itemOrigen.getBombaGolpes());
            nuevoItem.setBombaCabezalCodigo(itemOrigen.getBombaCabezalCodigo());

            itemRepo.save(nuevoItem);
            agregarOpciones(nuevoItem, itemOrigen.getOpciones().stream()
                    .collect(Collectors.toMap(ItemOpcion::getEjeId, ItemOpcion::getValorEjeId)));

            // Re-resolver con catálogo actual
            if (nuevoItem.getPlantillaId() != null) {
                try {
                    Map<String, String> opciones = new HashMap<>();
                    nuevoItem.getOpciones().forEach(op -> opciones.put(op.getEjeId(), op.getValorEjeId()));

                    BombaSeleccionadaDto bomba = nuevoItem.getBombaModeloId() != null
                            ? new BombaSeleccionadaDto(
                                    nuevoItem.getBombaFamiliaId(), nuevoItem.getBombaModeloId(),
                                    nuevoItem.getBombaGolpes() != null ? nuevoItem.getBombaGolpes() : 0,
                                    nuevoItem.getBombaCabezalCodigo())
                            : null;

                    ItemResolverInputDto input = new ItemResolverInputDto(
                            nuevoItem.getPlantillaId(), opciones, bomba,
                            new UnidadesDto(destino.getUnidadPresion(), destino.getUnidadCaudal()),
                            nuevoItem.getCampos());

                    ItemResueltoDto resuelto = resolucionService.resolverItem(input, "");
                    aplicarResuelto(nuevoItem, resuelto);
                    itemRepo.save(nuevoItem);
                    guardarBloquesResueltos(nuevoItem, resuelto, AjustesBloques.de(itemOrigen), null);
                } catch (Exception e) {
                    log.warn("No se pudo re-resolver ítem plantilla={}: {}", nuevoItem.getPlantillaId(), e.getMessage());
                }
            }
        }
        renumerarItems(destino.getId());
    }

    /**
     * Copia las notas de la cotización origen a la cotización destino, preservando orden y texto.
     */
    private void copiarNotas(Integer origenId, Integer destinoId) {
        List<CotizacionNota> notasOrigen = notaRepo.findByCotizacionIdOrderByOrden(origenId);
        for (CotizacionNota notaOrigen : notasOrigen) {
            CotizacionNota nuevaNota = new CotizacionNota();
            nuevaNota.setCotizacionId(destinoId);
            nuevaNota.setTipo(notaOrigen.getTipo());
            nuevaNota.setOrigen(notaOrigen.getOrigen());
            nuevaNota.setNotaBibliotecaId(notaOrigen.getNotaBibliotecaId());
            nuevaNota.setTexto(notaOrigen.getTexto());
            nuevaNota.setOrden(notaOrigen.getOrden());
            notaRepo.save(nuevaNota);
        }
    }

    private ItemResueltoDto resolverItem(AgregarItemRequestDto dto, Cotizacion cotizacion) {
        Map<String, String> opciones = dto.opciones() != null ? dto.opciones() : Map.of();

        BombaSeleccionadaDto bomba = null;
        if (dto.bomba() != null) {
            bomba = new BombaSeleccionadaDto(
                    dto.bomba().familiaId(), dto.bomba().modeloId(),
                    dto.bomba().golpes(), dto.bomba().cabezal());
        }

        ItemResolverInputDto input = new ItemResolverInputDto(
                dto.plantillaId(), opciones, bomba,
                new UnidadesDto(cotizacion.getUnidadPresion(), cotizacion.getUnidadCaudal()),
                dto.campos());

        return resolucionService.resolverItem(input, "");
    }

    private void agregarOpciones(Item item, Map<String, String> opciones) {
        if (opciones == null) return;
        opciones.forEach((ejeId, valorId) -> {
            ItemOpcion op = new ItemOpcion();
            op.setItemId(item.getId());
            op.setEjeId(ejeId);
            op.setValorEjeId(valorId);
            item.getOpciones().add(op);
        });
    }

    private void exigirReglas(AgregarItemRequestDto dto) {
        if (dto.opciones() == null) return;
        List<String> incumplidas = resolucionService.reglasIncumplidas(dto.opciones());
        if (!incumplidas.isEmpty()) {
            throw new IllegalArgumentException(
                    "La selección no cumple las reglas del nomenclador. " + String.join(". ", incumplidas));
        }
    }

    /** El front y la numeración hablan de "alternativa"; la tabla la guarda como {@code alternativa_de}. */
    private static String relacionGuardada(String relacion) {
        String guardada = "alternativa".equals(relacion) ? "alternativa_de" : relacion;
        if (!RELACIONES.contains(guardada)) {
            throw new IllegalArgumentException("Relación inválida: " + relacion);
        }
        return guardada;
    }

    private static void aplicarResuelto(Item item, ItemResueltoDto resuelto) {
        item.setTitulo(resuelto.titulo());
        item.setIntro(resuelto.intro());
        item.setCodigoConfiguracionGenerado(resuelto.codigoConfiguracion());
    }

    /** Lo que el usuario ajustó sobre las secciones del ítem: cuáles sacó y qué aclaración les puso. */
    private record AjustesBloques(Set<String> excluidos, Map<String, String> detalles) {

        static AjustesBloques de(AgregarItemRequestDto dto) {
            return new AjustesBloques(
                    dto.bloquesExcluidos() != null ? Set.copyOf(dto.bloquesExcluidos()) : Set.of(),
                    dto.detallesBloque() != null ? dto.detallesBloque() : Map.of());
        }

        static AjustesBloques de(Item origen) {
            Set<String> excluidos = new HashSet<>();
            Map<String, String> detalles = new HashMap<>();
            for (BloqueResuelto br : origen.getBloquesResueltos()) {
                if (!br.isIncluido()) excluidos.add(br.getBloqueId());
                if (br.getDetallePuntual() != null) detalles.put(br.getBloqueId(), br.getDetallePuntual());
            }
            return new AjustesBloques(excluidos, detalles);
        }
    }

    private void guardarBloquesResueltos(Item item, ItemResueltoDto resuelto, AjustesBloques ajustes,
                                         Map<String, String> textosEditados) {
        if (resuelto.bloques() == null) return;
        // Solo se guardan las secciones que llegan al documento; el resto del catálogo no se imprime.
        List<BloqueResueltoDto> impresos = resuelto.bloques().stream()
                .filter(BloqueResueltoDto::activadoPorCondicion)
                .toList();
        for (int i = 0; i < impresos.size(); i++) {
            var bloqueDto = impresos.get(i);
            String detalle = ajustes.detalles().get(bloqueDto.bloqueId());
            BloqueResuelto br = new BloqueResuelto();
            br.setItemId(item.getId());
            br.setBloqueId(bloqueDto.bloqueId());
            br.setTitulo(bloqueDto.titulo());
            br.setOrden((short) i);
            br.setIncluido(!ajustes.excluidos().contains(bloqueDto.bloqueId()));
            br.setDetallePuntual(detalle == null || detalle.isBlank() ? null : detalle.trim());
            String textoResuelto = construirTextoResuelto(bloqueDto.parrafos(), bloqueDto.bullets());
            br.setTextoResuelto(textoResuelto);
            String flags = construirFlags(bloqueDto.flagAConfirmar(),
                    bloqueDto.flagNotaImportante(), bloqueDto.flagDesvio());
            br.setFlags(flags);
            if (textosEditados != null) {
                String textoEditado = textosEditados.get(bloqueDto.bloqueId());
                br.setTextoEditado(textoEditado == null || textoEditado.isBlank() ? null : textoEditado);
            }
            item.getBloquesResueltos().add(br);
        }
        itemRepo.save(item);
    }

    private String construirTextoResuelto(List<String> parrafos, List<java.util.Map<String, Object>> bullets) {
        try {
            Map<String, Object> content = new LinkedHashMap<>();
            if (parrafos != null) content.put("parrafos", parrafos);
            if (bullets != null) content.put("bullets", bullets);
            return objectMapper.writeValueAsString(content);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String construirFlags(boolean confirmar, boolean importante, boolean desvio) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "confirmar", confirmar, "importante", importante, "desvio", desvio));
        } catch (Exception e) {
            return "{}";
        }
    }

    private void renumerarItems(Integer cotizacionId) {
        List<Item> items = itemRepo.findByCotizacionIdOrderByOrden(cotizacionId);
        List<ItemNumeracionInputDto> inputs = items.stream()
                .map(i -> new ItemNumeracionInputDto(String.valueOf(i.getId()), i.getRelacion()))
                .toList();
        List<String> etiquetas = numeracionService.numerar(inputs);
        for (int i = 0; i < items.size(); i++) {
            String etiqueta = etiquetas.get(i);
            String numeroDisplay = etiqueta != null ? etiqueta.replace("ITEM ", "") : String.valueOf(i + 1);
            items.get(i).setNumeroDisplay(numeroDisplay);
            items.get(i).setOrden((short) i);
            itemRepo.save(items.get(i));
        }
    }

    private void registrarAuditoria(Cotizacion c, String emailActual, String evento,
                                     String estadoAnterior, String estadoNuevo, Map<String, ?> detalle) {
        try {
            Auditoria a = new Auditoria();
            a.setCotizacionId(c.getId());
            a.setEvento(evento);
            a.setEstadoAnterior(estadoAnterior);
            a.setEstadoNuevo(estadoNuevo);
            if (detalle != null) {
                a.setDetalle(objectMapper.writeValueAsString(detalle));
            }
            Usuario u = usuarioRepo.findByEmail(emailActual).orElse(null);
            if (u != null) a.setUsuarioId(u.getId());
            auditoriaRepo.save(a);
        } catch (Exception e) {
            log.warn("No se pudo registrar auditoría: {}", e.getMessage());
        }
    }

    // ── Mappers ──────────────────────────────────────────────────────────────

    private CotizacionResumenDto toResumenDto(Cotizacion c, long itemsCount, boolean esEditable) {
        CotizacionResumenDto.ClienteRefDto clienteRef = null;
        if (c.getClienteId() != null) {
            String razonSocial = clienteRepo.findById(c.getClienteId())
                    .map(Cliente::getRazonSocial).orElse("");
            clienteRef = new CotizacionResumenDto.ClienteRefDto(c.getClienteId(), razonSocial);
        }
        CotizacionResumenDto.ClienteRefDto clienteFinalRef = null;
        if (c.getClienteFinalId() != null) {
            String razonSocial = clienteFinalRepo.findById(c.getClienteFinalId())
                    .map(ClienteFinal::getRazonSocial).orElse("");
            clienteFinalRef = new CotizacionResumenDto.ClienteRefDto(c.getClienteFinalId(), razonSocial);
        }
        var creadoPorRef = new CotizacionResumenDto.UsuarioRefDto(
                c.getCreadoPor().getId(), c.getCreadoPor().getNombre());
        return new CotizacionResumenDto(
                c.getId(), c.getReferenciaInterna(), c.getPrNumero(), c.getRevision(),
                c.getFecha(), c.getEstado(), c.getTipoPropuesta(), c.getAlcance(),
                clienteRef, clienteFinalRef, c.getProyecto(), esEditable, creadoPorRef,
                itemsCount, c.getActualizadoAt(), motivoVigente(c), asignadoARef(c));
    }

    private CotizacionDetalleDto toDetalleDto(Cotizacion c, String emailActual) {
        Usuario usuarioActual = buscarUsuarioPorEmail(emailActual);
        boolean esEditable = esEditable(c, usuarioActual);

        CotizacionResumenDto.ClienteRefDto clienteRef = null;
        if (c.getClienteId() != null) {
            String razonSocial = clienteRepo.findById(c.getClienteId())
                    .map(Cliente::getRazonSocial).orElse("");
            clienteRef = new CotizacionResumenDto.ClienteRefDto(c.getClienteId(), razonSocial);
        }
        CotizacionResumenDto.ClienteRefDto clienteFinalRef = null;
        if (c.getClienteFinalId() != null) {
            String razonSocial = clienteFinalRepo.findById(c.getClienteFinalId())
                    .map(ClienteFinal::getRazonSocial).orElse("");
            clienteFinalRef = new CotizacionResumenDto.ClienteRefDto(c.getClienteFinalId(), razonSocial);
        }

        var creadoPorRef = new CotizacionResumenDto.UsuarioRefDto(
                c.getCreadoPor().getId(), c.getCreadoPor().getNombre());

        List<Item> items = itemRepo.findByCotizacionIdOrderByOrden(c.getId());
        List<CotizacionDetalleDto.ItemDetalleDto> itemDtos = items.stream()
                .map(this::toItemDetalleDto)
                .toList();

        List<CotizacionNota> notas = notaRepo.findByCotizacionIdOrderByOrden(c.getId());
        List<CotizacionDetalleDto.NotaDto> notaDtos = notas.stream()
                .map(n -> new CotizacionDetalleDto.NotaDto(
                        n.getId(), n.getTipo(), n.getOrigen(),
                        n.getNotaBibliotecaId(), n.getTexto(), n.getOrden()))
                .toList();

        return new CotizacionDetalleDto(
                c.getId(), c.getReferenciaInterna(), c.getPrNumero(), c.getRevision(),
                c.getFecha(), c.getCiudad(), c.getEstado(), c.getTipoPropuesta(), c.getAlcance(),
                clienteRef, clienteFinalRef, c.getContactoId(), c.getContacto(),
                c.getAsignadoA() != null ? c.getAsignadoA().getId() : null,
                c.getProyecto(),
                c.getIntroEditada() != null ? c.getIntroEditada() : introService.generarIntro(c),
                c.getTextoPuenteEditado() != null ? c.getTextoPuenteEditado() : introService.generarTextoPuente(c, items),
                c.getIntroEditada(), c.getTextoPuenteEditado(),
                c.isGarantiaIncluida(), c.isGarantiaManual(),
                c.getUnidadPresion(), c.getUnidadCaudal(), c.getCondiciones(),
                esEditable, creadoPorRef,
                itemDtos, notaDtos,
                c.getCreadoAt(), c.getActualizadoAt(), motivoVigente(c), asignadoARef(c));
    }

    private CotizacionResumenDto.UsuarioRefDto asignadoARef(Cotizacion c) {
        return c.getAsignadoA() == null ? null
                : new CotizacionResumenDto.UsuarioRefDto(c.getAsignadoA().getId(), c.getAsignadoA().getNombre());
    }

    /** El motivo queda guardado después del reenvío; solo se informa mientras la cotización sigue devuelta. */
    private String motivoVigente(Cotizacion c) {
        return "en_revision".equals(c.getEstado()) ? c.getMotivoDevolucion() : null;
    }

    // ── Edición de texto ─────────────────────────────────────────────────────

    /**
     * Actualiza o limpia el texto editado de un bloque resuelto.
     * {@code textoEditado == null} restaura el texto original del catálogo.
     */
    @Transactional
    public void editarBloque(Integer cotId, Integer bloqueResueltoId, String textoEditado, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotId);
        verificarPermiso(c, emailActual);
        BloqueResuelto br = bloqueResueltoRepo.findById(bloqueResueltoId)
                .orElseThrow(() -> new NoSuchElementException("BloqueResuelto no encontrado: " + bloqueResueltoId));
        // Verificar que el bloque pertenece a esta cotización vía su ítem.
        Item item = itemRepo.findById(br.getItemId())
                .orElseThrow(() -> new NoSuchElementException("Ítem no encontrado: " + br.getItemId()));
        if (!item.getCotizacionId().equals(cotId)) {
            throw new IllegalArgumentException("El bloque no pertenece a la cotización indicada");
        }
        br.setTextoEditado(textoEditado == null || textoEditado.isBlank() ? null : textoEditado);
        bloqueResueltoRepo.save(br);
    }

    /**
     * Actualiza o limpia los textos de intro y/o texto puente de la cotización.
     * {@code null} restaura el texto generado automáticamente.
     */
    @Transactional
    public void editarTextosCotizacion(Integer cotId, String introEditada, String textoPuenteEditado, String emailActual) {
        Cotizacion c = obtenerCotizacion(cotId);
        verificarPermiso(c, emailActual);
        if (introEditada != null) {
            c.setIntroEditada(introEditada.isBlank() ? null : introEditada);
        }
        if (textoPuenteEditado != null) {
            c.setTextoPuenteEditado(textoPuenteEditado.isBlank() ? null : textoPuenteEditado);
        }
        cotizacionRepo.save(c);
    }

    private CotizacionDetalleDto.ItemDetalleDto toItemDetalleDto(Item item) {
        Map<String, String> opciones = new LinkedHashMap<>();
        item.getOpciones().forEach(op -> opciones.put(op.getEjeId(), op.getValorEjeId()));

        List<CotizacionDetalleDto.BloqueResueltoDetalleDto> bloques =
                item.getBloquesResueltos().stream()
                        .map(br -> new CotizacionDetalleDto.BloqueResueltoDetalleDto(
                                br.getId(), br.getBloqueId(), br.getTitulo(), br.getOrden(),
                                br.isIncluido(), br.getTextoResuelto(),
                                br.getDetallePuntual(), br.getFlags(),
                                br.getTextoEditado(), br.getTextoEditado() != null))
                        .toList();

        String imagenClave = item.getImagenUrl();
        String imagenPreviewUrl = presignedUrlParaItem(imagenClave);

        return new CotizacionDetalleDto.ItemDetalleDto(
                item.getId(), item.getOrden(), item.getNumeroDisplay(), item.getRelacion(),
                item.getItemPadreId(), item.getPlantillaId(), item.getTitulo(), item.getIntro(),
                item.getCantidad(),
                item.getTag(), item.getDetallePuntual(), item.getCodigoConfiguracionGenerado(),
                item.getBombaFamiliaId(), item.getBombaModeloId(),
                item.getBombaGolpes(), item.getBombaCabezalCodigo(),
                opciones, item.getCampos(), bloques, item.getCorreccionPedida(),
                imagenClave, imagenPreviewUrl);
    }

    private String presignedUrlParaItem(String clave) {
        if (clave == null || clave.isBlank() || !r2StorageService.estaConfigurado()) return null;
        try {
            return r2StorageService.generarPresignedUrl(clave, 3_600L);
        } catch (Exception e) {
            log.warn("No se pudo generar presigned URL para imagen '{}': {}", clave, e.getMessage());
            return null;
        }
    }
}
