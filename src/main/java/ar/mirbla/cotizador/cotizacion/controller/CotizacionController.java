package ar.mirbla.cotizador.cotizacion.controller;

import ar.mirbla.cotizador.cotizacion.dto.*;
import ar.mirbla.cotizador.cotizacion.service.CotizacionService;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/cotizaciones")
@PreAuthorize("hasAnyRole('TECNICO', 'COMERCIAL', 'ADMIN')")
public class CotizacionController {

    private final CotizacionService cotizacionService;

    public CotizacionController(CotizacionService cotizacionService) {
        this.cotizacionService = cotizacionService;
    }

    @GetMapping
    public PageDto<CotizacionResumenDto> listar(
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer tecnicoId,
            @RequestParam(required = false) Integer clienteId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Principal principal) {
        Page<CotizacionResumenDto> resultado = cotizacionService.listar(
                estado, tecnicoId, clienteId, q,
                PageRequest.of(page, size),
                principal.getName());
        return new PageDto<>(
                resultado.getContent(),
                resultado.getTotalElements(),
                resultado.getTotalPages(),
                resultado.getNumber(),
                resultado.getSize());
    }

    @GetMapping("/{id}")
    public CotizacionDetalleDto obtener(
            @PathVariable Integer id,
            Principal principal) {
        return cotizacionService.obtenerDetalle(id, principal.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CotizacionResumenDto crear(
            @Valid @RequestBody CrearCotizacionRequestDto dto,
            Principal principal) {
        return cotizacionService.crearCotizacion(dto, principal.getName());
    }

    @PutMapping("/{id}/encabezado")
    public CotizacionDetalleDto actualizarEncabezado(
            @PathVariable Integer id,
            @RequestBody ActualizarEncabezadoRequestDto dto,
            Principal principal) {
        return cotizacionService.actualizarEncabezado(id, dto, principal.getName());
    }

    @PostMapping("/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CotizacionDetalleDto agregarItem(
            @PathVariable Integer id,
            @Valid @RequestBody AgregarItemRequestDto dto,
            Principal principal) {
        return cotizacionService.agregarItem(id, dto, principal.getName());
    }

    @PutMapping("/{id}/items/{itemId}")
    public CotizacionDetalleDto actualizarItem(
            @PathVariable Integer id,
            @PathVariable Integer itemId,
            @Valid @RequestBody AgregarItemRequestDto dto,
            Principal principal) {
        return cotizacionService.actualizarItem(id, itemId, dto, principal.getName());
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public CotizacionDetalleDto eliminarItem(
            @PathVariable Integer id,
            @PathVariable Integer itemId,
            Principal principal) {
        return cotizacionService.eliminarItem(id, itemId, principal.getName());
    }

    @PutMapping("/{id}/items/orden")
    public CotizacionDetalleDto reordenarItems(
            @PathVariable Integer id,
            @RequestBody ReordenarItemsRequestDto dto,
            Principal principal) {
        return cotizacionService.reordenarItems(id, dto, principal.getName());
    }

    @PutMapping("/{id}/items/{itemId}/bloques")
    public CotizacionDetalleDto actualizarBloques(
            @PathVariable Integer id,
            @PathVariable Integer itemId,
            @RequestBody ActualizarBloquesRequestDto dto,
            Principal principal) {
        return cotizacionService.actualizarBloques(id, itemId, dto, principal.getName());
    }

    @PutMapping("/{id}/notas")
    public CotizacionDetalleDto actualizarNotas(
            @PathVariable Integer id,
            @RequestBody ActualizarNotasRequestDto dto,
            Principal principal) {
        return cotizacionService.actualizarNotas(id, dto, principal.getName());
    }

    @PostMapping("/{id}/enviar-comercial")
    public CotizacionResumenDto enviarAComercial(
            @PathVariable Integer id,
            @RequestBody(required = false) EnviarComercialRequestDto dto,
            Principal principal) {
        return cotizacionService.enviarAComercial(id, dto, principal.getName());
    }

    @PostMapping("/{id}/reenviar")
    public CotizacionResumenDto reenviar(
            @PathVariable Integer id,
            @RequestBody(required = false) EnviarComercialRequestDto dto,
            Principal principal) {
        return cotizacionService.reenviar(id, dto, principal.getName());
    }

    @PostMapping("/{id}/tomar")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    public CotizacionDetalleDto tomar(@PathVariable Integer id, Principal principal) {
        return cotizacionService.tomar(id, principal.getName());
    }

    @GetMapping("/{id}/historial")
    public List<EventoHistorialDto> historial(@PathVariable Integer id) {
        return cotizacionService.historial(id);
    }

    @PostMapping("/{id}/duplicar")
    @ResponseStatus(HttpStatus.CREATED)
    public CotizacionResumenDto duplicar(
            @PathVariable Integer id,
            Principal principal) {
        return cotizacionService.duplicar(id, principal.getName());
    }

    @PostMapping("/{id}/nueva-revision")
    @ResponseStatus(HttpStatus.CREATED)
    public CotizacionResumenDto nuevaRevision(
            @PathVariable Integer id,
            Principal principal) {
        var dto = new CrearCotizacionRequestDto("nueva_revision", id, null, null, null, null);
        return cotizacionService.crearCotizacion(dto, principal.getName());
    }

    @PatchMapping("/{cotId}/bloques/{bloqueResueltoId}")
    public ResponseEntity<Void> editarBloque(
            @PathVariable Integer cotId,
            @PathVariable Integer bloqueResueltoId,
            @RequestBody EditarBloqueRequestDto dto,
            Principal principal) {
        cotizacionService.editarBloque(cotId, bloqueResueltoId, dto.textoEditado(), principal.getName());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{cotId}/textos")
    public ResponseEntity<Void> editarTextos(
            @PathVariable Integer cotId,
            @RequestBody EditarTextosCotizacionRequestDto dto,
            Principal principal) {
        cotizacionService.editarTextosCotizacion(cotId, dto.introEditada(), dto.textoPuenteEditado(), principal.getName());
        return ResponseEntity.noContent().build();
    }
}
