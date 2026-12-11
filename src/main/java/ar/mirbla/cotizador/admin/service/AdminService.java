package ar.mirbla.cotizador.admin.service;

import ar.mirbla.cotizador.admin.dto.*;
import ar.mirbla.cotizador.admin.entity.*;
import ar.mirbla.cotizador.admin.repository.*;
import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.cotizacion.entity.Auditoria;
import ar.mirbla.cotizador.cotizacion.repository.AuditoriaRepository;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import ar.mirbla.cotizador.shared.service.PasswordService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Servicio de administración: usuarios, clientes, parametrías y notas de biblioteca.
 *
 * <p>Responsabilidades:
 * <ul>
 *   <li>Usuarios: alta con contraseña temporal aleatoria, cambio de rol, soft-delete.</li>
 *   <li>Clientes y clientes finales: CRUD completo; el borrado es lógico (soft-delete).
 *       Si un cliente tiene cotizaciones activas no se elimina físicamente.</li>
 *   <li>Contactos: CRUD anidado bajo cliente; borrado físico.</li>
 *   <li>Parametrías: clave-valor upsert con auditoría de modificador.</li>
 *   <li>Notas de biblioteca: CRUD con validación de tipo ({@code aclaracion} | {@code desvio}).</li>
 *   <li>Auditoría: consulta delegada a {@link ar.mirbla.cotizador.cotizacion.repository.AuditoriaRepository}.</li>
 * </ul>
 * Los guards de rol se verifican en el controller mediante {@code @PreAuthorize}.</p>
 */
@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final UsuarioRepository usuarioRepo;
    private final ClienteRepository clienteRepo;
    private final ClienteFinalRepository clienteFinalRepo;
    private final ContactoRepository contactoRepo;
    private final ParametriaRepository parametriaRepo;
    private final NotaBibliotecaRepository notaBibliotecaRepo;
    private final AuditoriaRepository auditoriaRepo;
    private final PasswordService passwordService;

    public AdminService(
            UsuarioRepository usuarioRepo,
            ClienteRepository clienteRepo,
            ClienteFinalRepository clienteFinalRepo,
            ContactoRepository contactoRepo,
            ParametriaRepository parametriaRepo,
            NotaBibliotecaRepository notaBibliotecaRepo,
            AuditoriaRepository auditoriaRepo,
            PasswordService passwordService
    ) {
        this.usuarioRepo = usuarioRepo;
        this.clienteRepo = clienteRepo;
        this.clienteFinalRepo = clienteFinalRepo;
        this.contactoRepo = contactoRepo;
        this.parametriaRepo = parametriaRepo;
        this.notaBibliotecaRepo = notaBibliotecaRepo;
        this.auditoriaRepo = auditoriaRepo;
        this.passwordService = passwordService;
    }

    // ── Usuarios ────────────────────────────────────────────────────────────

    /**
     * Crea un usuario con contraseña temporal generada aleatoriamente.
     *
     * @param dto datos del nuevo usuario
     * @return resumen del usuario creado
     */
    @Transactional
    public CrearUsuarioResponseDto crearUsuario(CrearUsuarioRequestDto dto) {
        if (usuarioRepo.findByEmail(dto.email()).isPresent()) {
            throw new ConflictException("Ya existe un usuario con el email: " + dto.email());
        }
        String passwordTemporal = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Usuario u = new Usuario();
        u.setNombre(dto.nombre());
        u.setEmail(dto.email());
        u.setRoles(dto.roles());
        u.setPasswordHash(passwordService.hash(passwordTemporal));
        u.setPasswordTemporal(true);
        u.setActivo(true);
        usuarioRepo.save(u);
        log.info("Usuario creado id={} email={}", u.getId(), u.getEmail());
        return new CrearUsuarioResponseDto(u.getId(), u.getNombre(), u.getEmail(), u.getRoles(),
                u.isActivo(), u.isPasswordTemporal(), u.getCreadoAt(), passwordTemporal);
    }

    /**
     * Lista todos los usuarios sin exponer el hash de contraseña.
     */
    @Transactional(readOnly = true)
    public List<UsuarioResumenDto> listarUsuarios() {
        return usuarioRepo.findAll().stream()
                .map(this::toUsuarioDto)
                .toList();
    }

    /**
     * Cambia el rol de un usuario.
     *
     * @param id  id del usuario
     * @param rol nuevo rol
     */
    @Transactional
    public UsuarioResumenDto cambiarRoles(Integer id, java.util.Set<Rol> roles) {
        Usuario u = usuarioRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + id));
        if (!roles.contains(Rol.ADMIN)) exigirOtroAdministrador(u);
        u.setRoles(roles);
        usuarioRepo.save(u);
        log.info("Roles actualizados usuario id={} roles={}", id, roles);
        return toUsuarioDto(u);
    }

    @Transactional
    public UsuarioResumenDto cambiarPassword(Integer id, String nuevaPassword) {
        Usuario u = usuarioRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + id));
        u.setPasswordHash(passwordService.hash(nuevaPassword));
        u.setPasswordTemporal(false);
        usuarioRepo.save(u);
        log.info("Password actualizado por admin para usuario id={}", id);
        return toUsuarioDto(u);
    }

    /**
     * Deshabilita un usuario (activo=false). No se borra físicamente.
     *
     * @param id id del usuario
     */
    @Transactional
    public void deshabilitar(Integer id) {
        Usuario u = usuarioRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + id));
        exigirOtroAdministrador(u);
        u.setActivo(false);
        usuarioRepo.save(u);
        log.info("Usuario deshabilitado id={}", id);
    }

    private void exigirOtroAdministrador(Usuario u) {
        if (u.isActivo() && u.hasRol(Rol.ADMIN) && !usuarioRepo.hayOtroActivoConRol(Rol.ADMIN, u.getId())) {
            throw new ConflictException(u.getNombre() + " es el único administrador activo: nombrá otro antes de sacarlo.");
        }
    }

    @Transactional
    public void habilitar(Integer id) {
        Usuario u = usuarioRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + id));
        u.setActivo(true);
        usuarioRepo.save(u);
        log.info("Usuario habilitado id={}", id);
    }

    // ── Clientes ────────────────────────────────────────────────────────────

    /**
     * Lista todos los clientes activos ordenados por razón social.
     *
     * @return lista de clientes activos
     */
    @Transactional(readOnly = true)
    public List<ClienteDto> listarClientes() {
        return clienteRepo.findByActivoTrueOrderByRazonSocial().stream()
                .map(this::toClienteDto)
                .toList();
    }

    /**
     * Obtiene un cliente por id.
     *
     * @param id id del cliente
     * @return datos del cliente
     * @throws java.util.NoSuchElementException si el cliente no existe
     */
    @Transactional(readOnly = true)
    public ClienteDto obtenerCliente(Integer id) {
        return clienteRepo.findById(id)
                .map(this::toClienteDto)
                .orElseThrow(() -> new NoSuchElementException("Cliente no encontrado: " + id));
    }

    /**
     * Crea un nuevo cliente.
     *
     * @param dto datos del cliente
     * @return cliente creado
     */
    @Transactional
    public ClienteDto crearCliente(ClienteRequestDto dto) {
        exigirClienteNoRepetido(dto, null);
        Cliente c = new Cliente();
        aplicarDatosCliente(c, dto);
        clienteRepo.save(c);
        return toClienteDto(c);
    }

    /**
     * Actualiza los datos de un cliente existente.
     *
     * @param id  id del cliente
     * @param dto nuevos datos
     * @return cliente actualizado
     */
    @Transactional
    public ClienteDto actualizarCliente(Integer id, ClienteRequestDto dto) {
        Cliente c = clienteRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Cliente no encontrado: " + id));
        exigirClienteNoRepetido(dto, id);
        aplicarDatosCliente(c, dto);
        clienteRepo.save(c);
        return toClienteDto(c);
    }

    /**
     * Deshabilita un cliente: deja de ofrecerse en altas, sus cotizaciones lo conservan.
     *
     * @param id id del cliente
     */
    @Transactional
    public void deshabilitarCliente(Integer id) {
        Cliente c = clienteRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Cliente no encontrado: " + id));
        c.setActivo(false);
        clienteRepo.save(c);
    }

    // ── Contactos ────────────────────────────────────────────────────────────

    /**
     * Lista los contactos de un cliente.
     *
     * @param clienteId id del cliente
     * @return contactos del cliente
     */
    @Transactional(readOnly = true)
    public List<ContactoDto> listarContactos(Integer clienteId) {
        return contactoRepo.findByClienteId(clienteId).stream()
                .map(this::toContactoDto)
                .toList();
    }

    /**
     * Agrega un contacto a un cliente.
     *
     * @param clienteId id del cliente
     * @param dto       datos del contacto
     * @return contacto creado
     * @throws java.util.NoSuchElementException si el cliente no existe
     */
    @Transactional
    public ContactoDto agregarContacto(Integer clienteId, ContactoRequestDto dto) {
        clienteRepo.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("Cliente no encontrado: " + clienteId));
        Contacto c = new Contacto();
        c.setClienteId(clienteId);
        aplicarDatosContacto(c, dto);
        contactoRepo.save(c);
        return toContactoDto(c);
    }

    /**
     * Actualiza nombre, email, teléfono y cargo de un contacto.
     *
     * @param contactoId id del contacto
     * @param dto        nuevos datos
     * @return contacto actualizado
     */
    @Transactional
    public ContactoDto actualizarContacto(Integer clienteId, Integer contactoId, ContactoRequestDto dto) {
        Contacto c = contactoDelCliente(clienteId, contactoId);
        aplicarDatosContacto(c, dto);
        contactoRepo.save(c);
        return toContactoDto(c);
    }

    /**
     * Elimina físicamente un contacto.
     *
     * @param contactoId id del contacto
     */
    @Transactional
    public void eliminarContacto(Integer clienteId, Integer contactoId) {
        Contacto c = contactoDelCliente(clienteId, contactoId);
        if (contactoRepo.estaEnCotizaciones(contactoId)) {
            throw new ConflictException("El contacto figura en cotizaciones y no se puede eliminar.");
        }
        contactoRepo.delete(c);
    }

    private Contacto contactoDelCliente(Integer clienteId, Integer contactoId) {
        return contactoRepo.findById(contactoId)
                .filter(c -> c.getClienteId().equals(clienteId))
                .orElseThrow(() -> new NoSuchElementException("Contacto no encontrado: " + contactoId));
    }

    // ── Clientes finales ─────────────────────────────────────────────────────

    /**
     * Lista todos los clientes finales activos ordenados por razón social.
     *
     * @return lista de clientes finales activos
     */
    @Transactional(readOnly = true)
    public List<ClienteDto> listarClientesFinales() {
        return clienteFinalRepo.findByActivoTrueOrderByRazonSocial().stream()
                .map(this::toClienteFinalDto)
                .toList();
    }

    /**
     * Crea un nuevo cliente final.
     *
     * @param dto datos del cliente final
     * @return cliente final creado
     */
    @Transactional
    public ClienteDto crearClienteFinal(ClienteRequestDto dto) {
        ClienteFinal cf = new ClienteFinal();
        aplicarDatosClienteFinal(cf, dto);
        clienteFinalRepo.save(cf);
        return toClienteFinalDto(cf);
    }

    /**
     * Actualiza los datos de un cliente final.
     *
     * @param id  id del cliente final
     * @param dto nuevos datos
     * @return cliente final actualizado
     */
    @Transactional
    public ClienteDto actualizarClienteFinal(Integer id, ClienteRequestDto dto) {
        ClienteFinal cf = clienteFinalRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("ClienteFinal no encontrado: " + id));
        aplicarDatosClienteFinal(cf, dto);
        clienteFinalRepo.save(cf);
        return toClienteFinalDto(cf);
    }

    /**
     * Desactiva (soft-delete) un cliente final.
     *
     * @param id id del cliente final
     */
    @Transactional
    public void deshabilitarClienteFinal(Integer id) {
        ClienteFinal cf = clienteFinalRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("ClienteFinal no encontrado: " + id));
        cf.setActivo(false);
        clienteFinalRepo.save(cf);
    }

    // ── Parametrías ──────────────────────────────────────────────────────────

    /**
     * Devuelve todas las parametrías como mapa {@code clave → valor}.
     *
     * @return mapa de todas las parametrías del sistema
     */
    @Transactional(readOnly = true)
    public Map<String, String> listarParametrias() {
        return parametriaRepo.findAll().stream()
                .collect(Collectors.toMap(Parametria::getClave, Parametria::getValor));
    }

    /**
     * Lee el valor de una parametría por clave.
     *
     * @param clave clave de la parametría
     * @return valor almacenado
     * @throws java.util.NoSuchElementException si la clave no existe
     */
    @Transactional(readOnly = true)
    public String leerParametria(String clave) {
        return parametriaRepo.findById(clave)
                .map(Parametria::getValor)
                .orElseThrow(() -> new NoSuchElementException("Parametría no encontrada: " + clave));
    }

    /**
     * Crea o actualiza una parametría (upsert).
     * Registra el id del usuario que realizó el cambio y el timestamp.
     *
     * @param clave           clave de la parametría
     * @param valor           nuevo valor
     * @param usuarioActualId id del usuario autenticado que realiza el cambio
     */
    @Transactional
    public void actualizarParametria(String clave, String valor, Integer usuarioActualId) {
        Parametria p = parametriaRepo.findById(clave)
                .orElseGet(() -> {
                    Parametria nueva = new Parametria();
                    nueva.setClave(clave);
                    return nueva;
                });
        p.setValor(valor);
        p.setActualizadoPor(usuarioActualId);
        p.setActualizadoAt(OffsetDateTime.now());
        parametriaRepo.save(p);
        log.info("Parametría actualizada clave={} por usuarioId={}", clave, usuarioActualId);
    }

    // ── Notas de biblioteca ──────────────────────────────────────────────────

    /**
     * Lista las notas de biblioteca activas, opcionalmente filtradas por tipo.
     *
     * @param tipo {@code "aclaracion"}, {@code "desvio"} o {@code null} para todos
     * @return notas activas ordenadas por título
     */
    @Transactional(readOnly = true)
    public List<NotaBibliotecaDto> listarNotasActivas(String tipo) {
        List<NotaBiblioteca> notas = (tipo != null && !tipo.isBlank())
                ? notaBibliotecaRepo.findByActivoTrueAndTipoOrderByTitulo(tipo)
                : notaBibliotecaRepo.findByActivoTrueOrderByTitulo();
        return notas.stream().map(this::toNotaDto).toList();
    }

    /**
     * Crea una nota de biblioteca.
     *
     * @param dto datos de la nota
     * @return nota creada
     * @throws IllegalArgumentException si el tipo no es {@code aclaracion} ni {@code desvio}
     */
    @Transactional
    public NotaBibliotecaDto crearNota(NotaBibliotecaRequestDto dto) {
        validarTipoNota(dto.tipo());
        NotaBiblioteca n = new NotaBiblioteca();
        aplicarDatosNota(n, dto);
        notaBibliotecaRepo.save(n);
        return toNotaDto(n);
    }

    /**
     * Actualiza el contenido de una nota de biblioteca.
     *
     * @param id  id de la nota
     * @param dto nuevos datos
     * @return nota actualizada
     * @throws IllegalArgumentException si el tipo no es válido
     */
    @Transactional
    public NotaBibliotecaDto actualizarNota(Integer id, NotaBibliotecaRequestDto dto) {
        validarTipoNota(dto.tipo());
        NotaBiblioteca n = notaBibliotecaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Nota no encontrada: " + id));
        aplicarDatosNota(n, dto);
        notaBibliotecaRepo.save(n);
        return toNotaDto(n);
    }

    /**
     * Desactiva (soft-delete) una nota de biblioteca.
     *
     * @param id id de la nota
     */
    @Transactional
    public void deshabilitarNota(Integer id) {
        NotaBiblioteca n = notaBibliotecaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Nota no encontrada: " + id));
        n.setActivo(false);
        notaBibliotecaRepo.save(n);
    }

    // ── Auditoría ────────────────────────────────────────────────────────────

    /**
     * Lista el log de auditoría con filtros opcionales.
     *
     * @param cotizacionId filtrar por cotización; {@code null} = todas
     * @param usuarioId    filtrar por usuario; {@code null} = todos
     * @param desde        límite inferior de {@code creado_at}; {@code null} = sin límite
     * @param hasta        límite superior de {@code creado_at}; {@code null} = sin límite
     * @param pageable     paginación
     * @return página de registros de auditoría
     */
    @Transactional(readOnly = true)
    public Page<Auditoria> listarAuditoria(
            Integer cotizacionId, Integer usuarioId,
            OffsetDateTime desde, OffsetDateTime hasta,
            Pageable pageable) {
        return auditoriaRepo.findAll((root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (cotizacionId != null) predicates.add(cb.equal(root.get("cotizacionId"), cotizacionId));
            if (usuarioId != null) predicates.add(cb.equal(root.get("usuarioId"), usuarioId));
            if (desde != null) predicates.add(cb.greaterThanOrEqualTo(root.get("creadoAt"), desde));
            if (hasta != null) predicates.add(cb.lessThanOrEqualTo(root.get("creadoAt"), hasta));
            query.orderBy(cb.desc(root.get("creadoAt")));
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        }, pageable);
    }

    // ── Mappers y helpers ────────────────────────────────────────────────────

    private UsuarioResumenDto toUsuarioDto(Usuario u) {
        return new UsuarioResumenDto(
                u.getId(), u.getNombre(), u.getEmail(), u.getRoles(),
                u.isActivo(), u.isPasswordTemporal(), u.getCreadoAt());
    }

    private ClienteDto toClienteDto(Cliente c) {
        return new ClienteDto(c.getId(), c.getRazonSocial(), c.getCuit(),
                c.getEmail(), c.getTelefono(), c.getCiudad(), c.getDireccion(),
                c.getProvincia(), c.getPais(), c.getCondicionIva(), c.getSitioWeb(), c.getObservaciones(),
                c.isActivo());
    }

    private ClienteDto toClienteFinalDto(ClienteFinal cf) {
        return new ClienteDto(cf.getId(), cf.getRazonSocial(), cf.getCuit(),
                cf.getEmail(), cf.getTelefono(), cf.getCiudad(), cf.getDireccion(),
                null, null, null, null, null, cf.isActivo());
    }

    private ContactoDto toContactoDto(Contacto c) {
        return new ContactoDto(c.getId(), c.getClienteId(),
                c.getNombre(), c.getEmail(), c.getTelefono(), c.getCargo());
    }

    private NotaBibliotecaDto toNotaDto(NotaBiblioteca n) {
        return new NotaBibliotecaDto(n.getId(), n.getTitulo(), n.getTexto(), n.getTipo(), n.isActivo());
    }

    private void aplicarDatosCliente(Cliente c, ClienteRequestDto dto) {
        c.setRazonSocial(dto.razonSocial().trim());
        c.setCuit(enBlancoANull(dto.cuit()));
        c.setEmail(enBlancoANull(dto.email()));
        c.setTelefono(enBlancoANull(dto.telefono()));
        c.setCiudad(enBlancoANull(dto.ciudad()));
        c.setDireccion(enBlancoANull(dto.direccion()));
        c.setProvincia(enBlancoANull(dto.provincia()));
        c.setPais(enBlancoANull(dto.pais()));
        c.setCondicionIva(dto.condicionIva());
        c.setSitioWeb(enBlancoANull(dto.sitioWeb()));
        c.setObservaciones(enBlancoANull(dto.observaciones()));
    }

    private static String enBlancoANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    /** Dos fichas del mismo cliente parten su historial de ofertas: se frena el alta repetida. */
    private void exigirClienteNoRepetido(ClienteRequestDto dto, Integer idPropio) {
        clienteRepo.findFirstByActivoTrueAndRazonSocialIgnoreCase(dto.razonSocial().trim())
                .filter(otro -> !otro.getId().equals(idPropio))
                .ifPresent(otro -> {
                    throw new ConflictException("Ya existe un cliente con esa razón social.");
                });
        String cuit = enBlancoANull(dto.cuit());
        if (cuit == null) return;
        clienteRepo.findFirstByActivoTrueAndCuit(cuit)
                .filter(otro -> !otro.getId().equals(idPropio))
                .ifPresent(otro -> {
                    throw new ConflictException("Ese CUIT ya está cargado en otro cliente: " + otro.getRazonSocial());
                });
    }

    private void aplicarDatosClienteFinal(ClienteFinal cf, ClienteRequestDto dto) {
        cf.setRazonSocial(dto.razonSocial());
        cf.setCuit(dto.cuit());
        cf.setEmail(dto.email());
        cf.setTelefono(dto.telefono());
        cf.setCiudad(dto.ciudad());
        cf.setDireccion(dto.direccion());
    }

    private void aplicarDatosContacto(Contacto c, ContactoRequestDto dto) {
        c.setNombre(dto.nombre());
        c.setEmail(dto.email());
        c.setTelefono(dto.telefono());
        c.setCargo(dto.cargo());
    }

    private void aplicarDatosNota(NotaBiblioteca n, NotaBibliotecaRequestDto dto) {
        n.setTitulo(dto.titulo());
        n.setTexto(dto.texto());
        n.setTipo(dto.tipo());
    }

    private void validarTipoNota(String tipo) {
        if (tipo != null && !tipo.isBlank()
                && !tipo.equals("aclaracion") && !tipo.equals("desvio")) {
            throw new IllegalArgumentException("Tipo de nota inválido: " + tipo
                    + ". Valores válidos: aclaracion, desvio");
        }
    }
}
