package ar.mirbla.cotizador.nomenclador.controller;

import ar.mirbla.cotizador.catalogo.dto.OpcionSistemaDto;
import ar.mirbla.cotizador.cotizacion.dto.PageDto;
import ar.mirbla.cotizador.nomenclador.dto.CodigoRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.EstadoPublicacionDto;
import ar.mirbla.cotizador.nomenclador.dto.HistorialDto;
import ar.mirbla.cotizador.nomenclador.dto.ImportacionDto;
import ar.mirbla.cotizador.nomenclador.dto.ListaSubRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.CodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.ListaSubDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.PosicionDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.SubcodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.PosicionRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.PublicacionDto;
import ar.mirbla.cotizador.nomenclador.dto.PublicarRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.VistaPreviaDto;
import ar.mirbla.cotizador.nomenclador.service.NomencladorAdminService;
import ar.mirbla.cotizador.nomenclador.service.NomencladorConsultaService;
import ar.mirbla.cotizador.nomenclador.service.NomencladorExcelService;
import ar.mirbla.cotizador.nomenclador.service.NomencladorPublicacionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/nomenclador")
@PreAuthorize("hasAnyRole('ADMIN','GESTOR')")
public class NomencladorAdminController {

    private final NomencladorConsultaService consultaService;
    private final NomencladorAdminService adminService;
    private final NomencladorPublicacionService publicacionService;
    private final NomencladorExcelService excelService;

    public NomencladorAdminController(NomencladorConsultaService consultaService,
                                      NomencladorAdminService adminService,
                                      NomencladorPublicacionService publicacionService,
                                      NomencladorExcelService excelService) {
        this.consultaService = consultaService;
        this.adminService = adminService;
        this.publicacionService = publicacionService;
        this.excelService = excelService;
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

    @PostMapping("/posiciones")
    @ResponseStatus(HttpStatus.CREATED)
    public PosicionDto crearPosicion(@Valid @RequestBody PosicionRequestDto dto, Principal principal) {
        return adminService.crearPosicion(dto, principal.getName());
    }

    @DeleteMapping("/posiciones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarPosicion(@PathVariable String id, Principal principal) {
        adminService.eliminarPosicion(id, principal.getName());
    }

    @DeleteMapping("/listas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarLista(@PathVariable Integer id, Principal principal) {
        adminService.eliminarLista(id, principal.getName());
    }

    @DeleteMapping("/codigos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarCodigo(@PathVariable String id, Principal principal) {
        adminService.eliminarCodigo(id, principal.getName());
    }

    @DeleteMapping("/subcodigos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarSubcodigo(@PathVariable Integer id, Principal principal) {
        adminService.eliminarSubcodigo(id, principal.getName());
    }

    @GetMapping("/arbol")
    public List<OpcionSistemaDto> arbolBorrador() {
        return consultaService.arbolBorrador();
    }

    @PostMapping("/vista-previa")
    public VistaPreviaDto vistaPrevia(@RequestBody Map<String, String> opciones) {
        return consultaService.vistaPrevia(opciones);
    }

    @GetMapping("/publicacion")
    public EstadoPublicacionDto estadoPublicacion() {
        return publicacionService.estado();
    }

    @GetMapping("/publicaciones")
    public List<PublicacionDto> publicaciones() {
        return publicacionService.versiones(20);
    }

    @PostMapping("/publicar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void publicar(@Valid @RequestBody PublicarRequestDto dto, Principal principal) {
        publicacionService.publicar(dto.nota(), principal.getName());
    }

    @PostMapping("/descartar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void descartarBorrador(Principal principal) {
        publicacionService.descartarBorrador(principal.getName());
    }

    @PostMapping("/publicaciones/{id}/restaurar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restaurar(@PathVariable long id, Principal principal) {
        publicacionService.restaurar(id, principal.getName());
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"nomenclador.xlsx\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelService.exportar());
    }

    @PostMapping(path = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportacionDto importar(@RequestParam("archivo") MultipartFile archivo, Principal principal)
            throws IOException {
        return excelService.importar(archivo.getInputStream(), principal.getName());
    }
}
