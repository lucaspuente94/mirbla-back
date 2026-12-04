package ar.mirbla.cotizador.catalogo.controller;

import ar.mirbla.cotizador.catalogo.dto.*;
import ar.mirbla.cotizador.catalogo.service.CatalogoService;
import ar.mirbla.cotizador.nomenclador.dto.ReglaDto;
import ar.mirbla.cotizador.nomenclador.service.NomencladorPublicacionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API de catálogo de solo lectura. Todos los endpoints requieren autenticación JWT.
 */
@RestController
@RequestMapping("/api/v1/catalogo")
public class CatalogoController {

    private final CatalogoService catalogoService;
    private final NomencladorPublicacionService nomencladorService;

    public CatalogoController(CatalogoService catalogoService, NomencladorPublicacionService nomencladorService) {
        this.catalogoService = catalogoService;
        this.nomencladorService = nomencladorService;
    }

    /**
     * Árbol completo del catálogo: tipos → plantillas → familias → modelos → tablaDesempeño.
     *
     * @return árbol serializable a JSON
     */
    @GetMapping("/arbol")
    public ArbolDto getArbol() {
        return catalogoService.getArbol();
    }

    /**
     * Todos los ejes activos con sus valores posibles, ordenados por posición en nomenclador.
     */
    @GetMapping("/ejes")
    public List<EjeDto> getEjes() {
        return catalogoService.getEjesVigentes();
    }

    /**
     * Biblioteca de bloques activos con sus variantes condicionales.
     */
    @GetMapping("/bloques")
    public List<BloqueDto> getBloques() {
        return catalogoService.getBloques();
    }

    /**
     * Plantillas de sistema activas con sus ejes, bloques y familias habilitadas.
     */
    @GetMapping("/plantillas")
    public List<PlantillaDto> getPlantillas() {
        return catalogoService.getPlantillas();
    }

    /**
     * Familias de bomba activas con sus modelos, tabla de desempeño y mapa de cabezales.
     */
    @GetMapping("/familias")
    public List<FamiliaBombaDto> getFamilias() {
        return catalogoService.getFamilias();
    }

    /**
     * Árbol genérico de nodos del catálogo (raíces con sus hijos anidados).
     */
    @GetMapping("/nodos")
    public List<NodoCatalogoDto> getNodos() {
        return catalogoService.getNodos();
    }

    @GetMapping("/opciones-sistema")
    public List<OpcionSistemaDto> getOpcionesSistema() {
        return nomencladorService.arbol();
    }

    @GetMapping("/nomenclador/reglas")
    public List<ReglaDto> getReglasNomenclador() {
        return nomencladorService.reglas();
    }
}
