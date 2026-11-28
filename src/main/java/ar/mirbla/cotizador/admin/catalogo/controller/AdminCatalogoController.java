package ar.mirbla.cotizador.admin.catalogo.controller;

import ar.mirbla.cotizador.admin.catalogo.dto.*;
import ar.mirbla.cotizador.admin.catalogo.service.AdminCatalogoService;
import ar.mirbla.cotizador.catalogo.dto.ArbolDto;
import ar.mirbla.cotizador.catalogo.entity.*;
import ar.mirbla.cotizador.catalogo.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * API CRUD del catálogo de productos. Todos los endpoints requieren rol {@code ADMIN}.
 *
 * <p>Rutas base: {@code /api/v1/admin/catalogo}.</p>
 *
 * <table border="1">
 * <caption>Endpoints principales</caption>
 * <tr><th>Método</th><th>Ruta</th><th>Descripción</th></tr>
 * <tr><td>POST</td><td>/tipos</td><td>Crear tipo de ítem</td></tr>
 * <tr><td>PUT</td><td>/tipos/{id}</td><td>Actualizar tipo de ítem</td></tr>
 * <tr><td>DELETE</td><td>/tipos/{id}</td><td>Desactivar tipo (409 si tiene plantillas activas)</td></tr>
 * <tr><td>POST</td><td>/familias</td><td>Crear familia de bomba</td></tr>
 * <tr><td>POST</td><td>/modelos</td><td>Crear modelo de bomba</td></tr>
 * <tr><td>POST</td><td>/modelos/{id}/desempeno/import</td><td>Importar CSV de desempeño</td></tr>
 * <tr><td>POST</td><td>/ejes</td><td>Crear eje de variación</td></tr>
 * <tr><td>POST</td><td>/ejes/{id}/valores</td><td>Agregar valor a eje</td></tr>
 * <tr><td>POST</td><td>/bloques</td><td>Crear bloque de texto</td></tr>
 * <tr><td>POST</td><td>/bloques/{id}/variantes</td><td>Agregar variante condicional</td></tr>
 * <tr><td>POST</td><td>/plantillas</td><td>Crear plantilla de sistema</td></tr>
 * <tr><td>POST</td><td>/plantillas/{id}/familias/{fId}</td><td>Asociar familia a plantilla</td></tr>
 * <tr><td>POST</td><td>/plantillas/{id}/ejes</td><td>Asociar eje a plantilla</td></tr>
 * <tr><td>POST</td><td>/plantillas/{id}/bloques</td><td>Asociar bloque a plantilla</td></tr>
 * </table>
 */
@RestController
@RequestMapping("/api/v1/admin/catalogo")
@PreAuthorize("hasAnyRole('ADMIN','GESTOR')")
public class AdminCatalogoController {

    private final AdminCatalogoService service;
    private final CatalogoService catalogoService;

    public AdminCatalogoController(AdminCatalogoService service, CatalogoService catalogoService) {
        this.service = service;
        this.catalogoService = catalogoService;
    }

    @GetMapping
    public ArbolDto getCatalogo() {
        return catalogoService.getArbol();
    }

    // ── TipoItem ─────────────────────────────────────────────────────────────

    @PostMapping("/tipos")
    @ResponseStatus(HttpStatus.CREATED)
    public TipoItem crearTipoItem(@Valid @RequestBody TipoItemRequestDto dto) {
        return service.crearTipoItem(dto);
    }

    @PutMapping("/tipos/{id}")
    public TipoItem actualizarTipoItem(
            @PathVariable Integer id,
            @Valid @RequestBody TipoItemRequestDto dto) {
        return service.actualizarTipoItem(id, dto);
    }

    @DeleteMapping("/tipos/{id}")
    public ResponseEntity<Void> eliminarTipoItem(@PathVariable Integer id) {
        service.eliminarTipoItem(id);
        return ResponseEntity.noContent().build();
    }

    // ── FamiliaBomba ─────────────────────────────────────────────────────────

    @PostMapping("/familias")
    @ResponseStatus(HttpStatus.CREATED)
    public FamiliaBomba crearFamilia(@Valid @RequestBody FamiliaBombaRequestDto dto) {
        return service.crearFamilia(dto);
    }

    @PutMapping("/familias/{id}")
    public FamiliaBomba actualizarFamilia(
            @PathVariable String id,
            @Valid @RequestBody FamiliaBombaRequestDto dto) {
        return service.actualizarFamilia(id, dto);
    }

    @DeleteMapping("/familias/{id}")
    public ResponseEntity<Void> eliminarFamilia(@PathVariable String id) {
        service.eliminarFamilia(id);
        return ResponseEntity.noContent().build();
    }

    // ── ModeloBomba ──────────────────────────────────────────────────────────

    @PostMapping("/modelos")
    @ResponseStatus(HttpStatus.CREATED)
    public ModeloBomba crearModelo(@Valid @RequestBody ModeloBombaRequestDto dto) {
        return service.crearModelo(dto);
    }

    @PutMapping("/modelos/{id}")
    public ModeloBomba actualizarModelo(
            @PathVariable String id,
            @Valid @RequestBody ModeloBombaRequestDto dto) {
        return service.actualizarModelo(id, dto);
    }

    @DeleteMapping("/modelos/{id}")
    public ResponseEntity<Void> eliminarModelo(@PathVariable String id) {
        service.eliminarModelo(id);
        return ResponseEntity.noContent().build();
    }

    // ── Tabla de desempeño (CRUD por fila) ───────────────────────────────────

    @PostMapping("/modelos/{modeloId}/desempeno")
    @ResponseStatus(HttpStatus.CREATED)
    public TablaDesempeno crearFilaDesempeno(
            @PathVariable String modeloId,
            @RequestBody TablaDesempeno fila) {
        return service.crearFila(modeloId, fila);
    }

    @PutMapping("/modelos/{modeloId}/desempeno/{filaId}")
    public TablaDesempeno actualizarFilaDesempeno(
            @PathVariable String modeloId,
            @PathVariable Integer filaId,
            @RequestBody TablaDesempeno fila) {
        return service.actualizarFila(filaId, fila);
    }

    @DeleteMapping("/modelos/{modeloId}/desempeno/{filaId}")
    public ResponseEntity<Void> eliminarFilaDesempeno(
            @PathVariable String modeloId,
            @PathVariable Integer filaId) {
        service.eliminarFila(filaId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Importa filas de desempeño desde un CSV multipart.
     * Las filas existentes del modelo se conservan; las nuevas se acumulan.
     *
     * <p>Formato del CSV: {@code golpes,cabezal,cabezal_descripcion,caudal_min,caudal_max,presion_max}
     * (encabezado obligatorio, luego una fila por punto de operación).</p>
     *
     * @param modeloId id del modelo destino
     * @param archivo  archivo CSV como {@code multipart/form-data} con campo {@code file}
     * @return JSON {@code {"filasImportadas": N}}
     */
    @PostMapping(value = "/modelos/{modeloId}/desempeno/import",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importarCsv(
            @PathVariable String modeloId,
            @RequestParam("file") MultipartFile archivo) {
        int importadas = service.importarCsv(modeloId, archivo);
        return Map.of("filasImportadas", importadas);
    }

    // ── Eje ──────────────────────────────────────────────────────────────────

    @PostMapping("/ejes")
    @ResponseStatus(HttpStatus.CREATED)
    public Eje crearEje(@Valid @RequestBody EjeRequestDto dto) {
        return service.crearEje(dto);
    }

    @PutMapping("/ejes/{id}")
    public Eje actualizarEje(
            @PathVariable String id,
            @Valid @RequestBody EjeRequestDto dto) {
        return service.actualizarEje(id, dto);
    }

    @DeleteMapping("/ejes/{id}")
    public ResponseEntity<Void> eliminarEje(@PathVariable String id) {
        service.eliminarEje(id);
        return ResponseEntity.noContent().build();
    }

    // ── ValorEje ─────────────────────────────────────────────────────────────

    @PostMapping("/ejes/{ejeId}/valores")
    @ResponseStatus(HttpStatus.CREATED)
    public ValorEje crearValorEje(
            @PathVariable String ejeId,
            @Valid @RequestBody ValorEjeRequestDto dto) {
        return service.crearValorEje(ejeId, dto);
    }

    @PutMapping("/ejes/{ejeId}/valores/{id}")
    public ValorEje actualizarValorEje(
            @PathVariable String ejeId,
            @PathVariable String id,
            @Valid @RequestBody ValorEjeRequestDto dto) {
        return service.actualizarValorEje(id, dto);
    }

    @DeleteMapping("/ejes/{ejeId}/valores/{id}")
    public ResponseEntity<Void> eliminarValorEje(
            @PathVariable String ejeId,
            @PathVariable String id) {
        service.eliminarValorEje(id);
        return ResponseEntity.noContent().build();
    }

    // ── Bloque ───────────────────────────────────────────────────────────────

    @PostMapping("/bloques")
    @ResponseStatus(HttpStatus.CREATED)
    public Bloque crearBloque(@Valid @RequestBody BloqueRequestDto dto) {
        return service.crearBloque(dto);
    }

    @PutMapping("/bloques/{id}")
    public Bloque actualizarBloque(
            @PathVariable String id,
            @Valid @RequestBody BloqueRequestDto dto) {
        return service.actualizarBloque(id, dto);
    }

    @DeleteMapping("/bloques/{id}")
    public ResponseEntity<Void> eliminarBloque(@PathVariable String id) {
        service.eliminarBloque(id);
        return ResponseEntity.noContent().build();
    }

    // ── VarianteBloque ───────────────────────────────────────────────────────

    @PostMapping("/bloques/{bloqueId}/variantes")
    @ResponseStatus(HttpStatus.CREATED)
    public VarianteBloque crearVariante(
            @PathVariable String bloqueId,
            @Valid @RequestBody VarianteBloqueRequestDto dto) {
        return service.crearVariante(bloqueId, dto);
    }

    @PutMapping("/bloques/{bloqueId}/variantes/{id}")
    public VarianteBloque actualizarVariante(
            @PathVariable String bloqueId,
            @PathVariable Integer id,
            @Valid @RequestBody VarianteBloqueRequestDto dto) {
        return service.actualizarVariante(id, dto);
    }

    @DeleteMapping("/bloques/{bloqueId}/variantes/{id}")
    public ResponseEntity<Void> eliminarVariante(
            @PathVariable String bloqueId,
            @PathVariable Integer id) {
        service.eliminarVariante(id);
        return ResponseEntity.noContent().build();
    }

    // ── PlantillaSistema ─────────────────────────────────────────────────────

    @PostMapping("/plantillas")
    @ResponseStatus(HttpStatus.CREATED)
    public PlantillaSistema crearPlantilla(@Valid @RequestBody PlantillaRequestDto dto) {
        return service.crearPlantilla(dto);
    }

    @PutMapping("/plantillas/{id}")
    public PlantillaSistema actualizarPlantilla(
            @PathVariable String id,
            @Valid @RequestBody PlantillaRequestDto dto) {
        return service.actualizarPlantilla(id, dto);
    }

    @DeleteMapping("/plantillas/{id}")
    public ResponseEntity<Void> eliminarPlantilla(@PathVariable String id) {
        service.eliminarPlantilla(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/plantillas/{id}/familias/{familiaId}")
    public ResponseEntity<Void> agregarFamilia(
            @PathVariable String id,
            @PathVariable String familiaId) {
        service.agregarFamiliaAPlantilla(id, familiaId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/plantillas/{id}/familias/{familiaId}")
    public ResponseEntity<Void> quitarFamilia(
            @PathVariable String id,
            @PathVariable String familiaId) {
        service.quitarFamiliaAPlantilla(id, familiaId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/plantillas/{id}/ejes")
    public ResponseEntity<Void> agregarEje(
            @PathVariable String id,
            @RequestBody PlantillaRelacionRequestDto dto) {
        service.agregarEjeAPlantilla(id, dto);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/plantillas/{id}/ejes/{ejeId}")
    public ResponseEntity<Void> quitarEje(
            @PathVariable String id,
            @PathVariable String ejeId) {
        service.quitarEjeAPlantilla(id, ejeId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/plantillas/{id}/bloques")
    public ResponseEntity<Void> agregarBloque(
            @PathVariable String id,
            @RequestBody PlantillaRelacionRequestDto dto) {
        service.agregarBloqueAPlantilla(id, dto);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/plantillas/{id}/bloques/{bloqueId}")
    public ResponseEntity<Void> quitarBloque(
            @PathVariable String id,
            @PathVariable String bloqueId) {
        service.quitarBloqueAPlantilla(id, bloqueId);
        return ResponseEntity.noContent().build();
    }
}
