package ar.mirbla.cotizador.comercial.controller;

import ar.mirbla.cotizador.comercial.dto.*;
import ar.mirbla.cotizador.comercial.service.ComercialService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * API del módulo comercial.
 *
 * <p>Todos los endpoints requieren rol {@code COMERCIAL} o {@code ADMIN}.
 * Prefijo: {@code /api/v1/comercial/cotizaciones}.</p>
 *
 * <ul>
 *   <li>GET  /{id}          — vista comercial completa
 *   <li>PUT  /{id}          — guardar condiciones de la oferta
 *   <li>PUT  /{id}/precios  — cargar/actualizar precios por ítem
 *   <li>POST /{id}/lista    — marcar cotización lista para generar
 *   <li>POST /{id}/devolver — devolver al técnico para revisión
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/comercial/cotizaciones")
@PreAuthorize("hasAnyRole('COMERCIAL', 'ADMIN')")
public class ComercialController {

    private final ComercialService comercialService;

    public ComercialController(ComercialService comercialService) {
        this.comercialService = comercialService;
    }

    /**
     * Devuelve la vista comercial de una cotización con encabezado técnico e ítems con precios.
     *
     * @param id        id de la cotización
     * @param principal usuario autenticado
     * @return vista comercial completa
     */
    @GetMapping("/{id}")
    public ComercialDetalleDto getCotizacion(
            @PathVariable Integer id,
            Principal principal) {
        return comercialService.getCotizacionComercial(id, principal.getName());
    }

    /**
     * Guarda o actualiza las condiciones de la oferta comercial.
     * Si la cotización está en {@code pendiente_precio}, la transiciona a {@code en_proceso_comercial}.
     *
     * @param id        id de la cotización
     * @param dto       condiciones a guardar
     * @param principal usuario autenticado
     * @return 204 No Content
     */
    @GetMapping("/{id}/sugerencias")
    public List<PrecioSugerido> sugerencias(@PathVariable Integer id, Principal principal) {
        return comercialService.sugerenciasDePrecio(id, principal.getName());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> guardarCondiciones(
            @PathVariable Integer id,
            @RequestBody CondicionesComercialDto dto,
            Principal principal) {
        comercialService.guardarCondiciones(id, dto, principal.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Carga o actualiza los precios unitarios de los ítems.
     *
     * @param id        id de la cotización
     * @param precios   lista de precios a actualizar
     * @param principal usuario autenticado
     * @return 204 No Content
     */
    @PutMapping("/{id}/precios")
    public ResponseEntity<Void> guardarPrecios(
            @PathVariable Integer id,
            @RequestBody List<PrecioItemDto> precios,
            Principal principal) {
        comercialService.guardarPrecios(id, precios, principal.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Valida que todos los ítems principales tienen precio y transiciona a {@code lista_para_generar}.
     *
     * @param id        id de la cotización
     * @param principal usuario autenticado
     * @return 204 No Content; 422 si hay ítems sin precio
     */
    @PostMapping("/{id}/lista")
    public ResponseEntity<Void> marcarLista(
            @PathVariable Integer id,
            Principal principal) {
        comercialService.marcarLista(id, principal.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Devuelve la cotización al técnico con un motivo de revisión.
     *
     * @param id        id de la cotización
     * @param dto       motivo, a quién se deriva y los ítems a corregir
     * @param principal usuario autenticado
     * @return 204 No Content; 400 si el motivo es blank
     */
    @PostMapping("/{id}/devolver")
    public ResponseEntity<Void> devolver(
            @PathVariable Integer id,
            @RequestBody DevolverRequestDto dto,
            Principal principal) {
        comercialService.devolver(id, dto, principal.getName());
        return ResponseEntity.noContent().build();
    }
}
