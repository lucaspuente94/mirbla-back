package ar.mirbla.cotizador.catalogo.controller;

import ar.mirbla.cotizador.catalogo.dto.*;
import ar.mirbla.cotizador.catalogo.service.CatalogoService;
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

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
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
        return catalogoService.getEjes();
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

    /**
     * Árbol de opciones del nomenclador (16 posiciones × código × sub-código).
     * Reemplaza /ejes para el nuevo modelo de catálogo.
     */
    @GetMapping("/opciones-sistema")
    public List<OpcionSistemaDto> getOpcionesSistema() {
        return catalogoService.getOpcionesSistema();
    }
}
