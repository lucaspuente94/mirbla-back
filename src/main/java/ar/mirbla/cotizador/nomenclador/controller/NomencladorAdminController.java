package ar.mirbla.cotizador.nomenclador.controller;

import ar.mirbla.cotizador.cotizacion.dto.PageDto;
import ar.mirbla.cotizador.nomenclador.dto.CodigoRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.HistorialDto;
import ar.mirbla.cotizador.nomenclador.dto.ListaSubRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.CodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.ListaSubDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.SubcodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.PosicionRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaRequestDto;
import ar.mirbla.cotizador.nomenclador.service.NomencladorAdminService;
import ar.mirbla.cotizador.nomenclador.service.NomencladorConsultaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/nomenclador")
@PreAuthorize("hasAnyRole('ADMIN','GESTOR')")
public class NomencladorAdminController {

    private final NomencladorConsultaService consultaService;
    private final NomencladorAdminService adminService;

    public NomencladorAdminController(NomencladorConsultaService consultaService,
                                      NomencladorAdminService adminService) {
        this.consultaService = consultaService;
        this.adminService = adminService;
    }

    @GetMapping
    public NomencladorAdminDto obtener() {
        return consultaService.vistaAdmin();
    }

    @PutMapping("/posiciones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarPosicion(@PathVariable String id, @Valid @RequestBody PosicionRequestDto dto,
                                   Principal principal) {
        adminService.actualizarPosicion(id, dto, principal.getName());
    }

    @PostMapping("/posiciones/{posicionId}/codigos")
    @ResponseStatus(HttpStatus.CREATED)
    public CodigoDto crearCodigo(@PathVariable String posicionId, @Valid @RequestBody CodigoRequestDto dto,
                                 Principal principal) {
        return adminService.crearCodigo(posicionId, dto, principal.getName());
    }

    @PutMapping("/posiciones/{posicionId}/codigos/orden")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reordenarCodigos(@PathVariable String posicionId, @RequestBody List<String> ids,
                                 Principal principal) {
        adminService.reordenarCodigos(posicionId, ids, principal.getName());
    }

    @PutMapping("/codigos/{id}")
    public CodigoDto actualizarCodigo(@PathVariable String id, @Valid @RequestBody CodigoRequestDto dto,
                                      Principal principal) {
        return adminService.actualizarCodigo(id, dto, principal.getName());
    }

    @PostMapping("/listas")
    @ResponseStatus(HttpStatus.CREATED)
    public ListaSubDto crearLista(@Valid @RequestBody ListaSubRequestDto dto, Principal principal) {
        return adminService.crearLista(dto, principal.getName());
    }

    @PutMapping("/listas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renombrarLista(@PathVariable Integer id, @Valid @RequestBody ListaSubRequestDto dto,
                               Principal principal) {
        adminService.renombrarLista(id, dto, principal.getName());
    }

    @PostMapping("/listas/{listaId}/subcodigos")
    @ResponseStatus(HttpStatus.CREATED)
    public SubcodigoDto crearSubcodigo(@PathVariable Integer listaId, @Valid @RequestBody CodigoRequestDto dto,
                                       Principal principal) {
        return adminService.crearSubcodigo(listaId, dto, principal.getName());
    }

    @PutMapping("/listas/{listaId}/subcodigos/orden")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reordenarSubcodigos(@PathVariable Integer listaId, @RequestBody List<Integer> ids,
                                    Principal principal) {
        adminService.reordenarSubcodigos(listaId, ids, principal.getName());
    }

    @PutMapping("/subcodigos/{id}")
    public SubcodigoDto actualizarSubcodigo(@PathVariable Integer id, @Valid @RequestBody CodigoRequestDto dto,
                                            Principal principal) {
        return adminService.actualizarSubcodigo(id, dto, principal.getName());
    }

    @PostMapping("/reglas")
    @ResponseStatus(HttpStatus.CREATED)
    public ReglaDto crearRegla(@Valid @RequestBody ReglaRequestDto dto, Principal principal) {
        return adminService.crearRegla(dto, principal.getName());
    }

    @PutMapping("/reglas/{id}")
    public ReglaDto actualizarRegla(@PathVariable Integer id, @Valid @RequestBody ReglaRequestDto dto,
                                    Principal principal) {
        return adminService.actualizarRegla(id, dto, principal.getName());
    }

    @DeleteMapping("/reglas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarRegla(@PathVariable Integer id, Principal principal) {
        adminService.eliminarRegla(id, principal.getName());
    }

    @GetMapping("/historial")
    public PageDto<HistorialDto> historial(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "30") int size) {
        return adminService.historial(PageRequest.of(page, Math.min(size, 100)));
    }
}
