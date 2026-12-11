package ar.mirbla.cotizador.admin.controller;

import ar.mirbla.cotizador.admin.dto.*;
import ar.mirbla.cotizador.admin.service.AdminService;
import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.cotizacion.entity.Auditoria;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;
    private final UsuarioRepository usuarioRepo;

    public AdminController(AdminService adminService, UsuarioRepository usuarioRepo) {
        this.adminService = adminService;
        this.usuarioRepo = usuarioRepo;
    }

    @GetMapping("/usuarios")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UsuarioResumenDto> listarUsuarios() {
        return adminService.listarUsuarios();
    }

    @PostMapping("/usuarios")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CrearUsuarioResponseDto crearUsuario(@Valid @RequestBody CrearUsuarioRequestDto dto) {
        return adminService.crearUsuario(dto);
    }

    @PutMapping("/usuarios/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResumenDto cambiarRoles(
            @PathVariable Integer id,
            @Valid @RequestBody CambiarRolRequestDto dto) {
        return adminService.cambiarRoles(id, dto.roles());
    }

    @PutMapping("/usuarios/{id}/password")
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResumenDto cambiarPassword(
            @PathVariable Integer id,
            @Valid @RequestBody CambiarPasswordRequestDto dto) {
        return adminService.cambiarPassword(id, dto.nuevaPassword());
    }

    @PostMapping("/usuarios/{id}/deshabilitar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deshabilitarUsuario(@PathVariable Integer id) {
        adminService.deshabilitar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/usuarios/{id}/habilitar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> habilitarUsuario(@PathVariable Integer id) {
        adminService.habilitar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/clientes")
    @PreAuthorize("isAuthenticated()")
    public List<ClienteDto> listarClientes() {
        return adminService.listarClientes();
    }

    @GetMapping("/clientes/{id}")
    @PreAuthorize("isAuthenticated()")
    public ClienteDto obtenerCliente(@PathVariable Integer id) {
        return adminService.obtenerCliente(id);
    }

    @PostMapping("/clientes")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteDto crearCliente(@Valid @RequestBody ClienteRequestDto dto) {
        return adminService.crearCliente(dto);
    }

    @PutMapping("/clientes/{id}")
    @PreAuthorize("isAuthenticated()")
    public ClienteDto actualizarCliente(
            @PathVariable Integer id,
            @Valid @RequestBody ClienteRequestDto dto) {
        return adminService.actualizarCliente(id, dto);
    }

    @PostMapping("/clientes/{id}/deshabilitar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deshabilitarCliente(@PathVariable Integer id) {
        adminService.deshabilitarCliente(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/clientes/{clienteId}/contactos")
    @PreAuthorize("isAuthenticated()")
    public List<ContactoDto> listarContactos(@PathVariable Integer clienteId) {
        return adminService.listarContactos(clienteId);
    }

    @PostMapping("/clientes/{clienteId}/contactos")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    public ContactoDto agregarContacto(
            @PathVariable Integer clienteId,
            @Valid @RequestBody ContactoRequestDto dto) {
        return adminService.agregarContacto(clienteId, dto);
    }

    @PutMapping("/clientes/{clienteId}/contactos/{contactoId}")
    @PreAuthorize("isAuthenticated()")
    public ContactoDto actualizarContacto(
            @PathVariable Integer clienteId,
            @PathVariable Integer contactoId,
            @Valid @RequestBody ContactoRequestDto dto) {
        return adminService.actualizarContacto(clienteId, contactoId, dto);
    }

    @DeleteMapping("/clientes/{clienteId}/contactos/{contactoId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> eliminarContacto(
            @PathVariable Integer clienteId,
            @PathVariable Integer contactoId) {
        adminService.eliminarContacto(clienteId, contactoId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/clientes-finales")
    @PreAuthorize("hasAnyRole('ADMIN','TECNICO','COMERCIAL')")
    public List<ClienteDto> listarClientesFinales() {
        return adminService.listarClientesFinales();
    }

    @PostMapping("/clientes-finales")
    @PreAuthorize("hasAnyRole('ADMIN','TECNICO')")
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteDto crearClienteFinal(@Valid @RequestBody ClienteRequestDto dto) {
        return adminService.crearClienteFinal(dto);
    }

    @PutMapping("/clientes-finales/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TECNICO')")
    public ClienteDto actualizarClienteFinal(
            @PathVariable Integer id,
            @Valid @RequestBody ClienteRequestDto dto) {
        return adminService.actualizarClienteFinal(id, dto);
    }

    @PostMapping("/clientes-finales/{id}/deshabilitar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deshabilitarClienteFinal(@PathVariable Integer id) {
        adminService.deshabilitarClienteFinal(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/parametrias")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> listarParametrias() {
        return adminService.listarParametrias();
    }

    @GetMapping("/parametrias/{clave}")
    @PreAuthorize("hasRole('ADMIN')")
    public String leerParametria(@PathVariable String clave) {
        return adminService.leerParametria(clave);
    }

    @PutMapping("/parametrias/{clave}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> actualizarParametria(
            @PathVariable String clave,
            @Valid @RequestBody ActualizarParametriaRequestDto dto,
            Principal principal) {
        Integer usuarioId = usuarioRepo.findByEmail(principal.getName())
                .map(u -> u.getId())
                .orElse(null);
        adminService.actualizarParametria(clave, dto.valor(), usuarioId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/notas-biblioteca")
    @PreAuthorize("hasAnyRole('ADMIN','TECNICO','GESTOR')")
    public List<NotaBibliotecaDto> listarNotas(
            @RequestParam(required = false) String tipo) {
        return adminService.listarNotasActivas(tipo);
    }

    @PostMapping("/notas-biblioteca")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public NotaBibliotecaDto crearNota(@Valid @RequestBody NotaBibliotecaRequestDto dto) {
        return adminService.crearNota(dto);
    }

    @PutMapping("/notas-biblioteca/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public NotaBibliotecaDto actualizarNota(
            @PathVariable Integer id,
            @Valid @RequestBody NotaBibliotecaRequestDto dto) {
        return adminService.actualizarNota(id, dto);
    }

    @PostMapping("/notas-biblioteca/{id}/deshabilitar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deshabilitarNota(@PathVariable Integer id) {
        adminService.deshabilitarNota(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/auditoria")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<Auditoria> listarAuditoria(
            @RequestParam(required = false) Integer cotizacionId,
            @RequestParam(required = false) Integer usuarioId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return adminService.listarAuditoria(
                cotizacionId, usuarioId, desde, hasta, PageRequest.of(page, size));
    }
}
