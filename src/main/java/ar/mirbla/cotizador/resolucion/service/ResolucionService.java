package ar.mirbla.cotizador.resolucion.service;

import ar.mirbla.cotizador.catalogo.dto.*;
import ar.mirbla.cotizador.catalogo.service.CatalogoService;
import ar.mirbla.cotizador.nomenclador.service.NomencladorPublicacionService;
import ar.mirbla.cotizador.nomenclador.service.SeleccionNomenclador;
import ar.mirbla.cotizador.resolucion.dto.*;
import ar.mirbla.cotizador.resolucion.engine.ItemResolver;
import ar.mirbla.cotizador.resolucion.engine.SugerenciaBomba;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Wrapper Spring para el motor de resolución de ítems.
 * Carga los datos de catálogo desde {@link CatalogoService} y delega a {@link ItemResolver}.
 */
@Service
public class ResolucionService {

    private static final Logger log = LoggerFactory.getLogger(ResolucionService.class);

    private final CatalogoService catalogoService;
    private final NomencladorPublicacionService nomencladorService;

    public ResolucionService(CatalogoService catalogoService, NomencladorPublicacionService nomencladorService) {
        this.catalogoService = catalogoService;
        this.nomencladorService = nomencladorService;
    }

    /**
     * Sugiere la bomba óptima para los parámetros de caudal y presión dados.
     *
     * @param input parámetros de búsqueda: rangos de caudal, presión y familias permitidas
     * @return sugerencia de bomba, o null si no hay candidata
     */
    public SugerenciaBombaResultDto sugerirBomba(SugerenciaBombaInputDto input) {
        List<FamiliaBombaDto> familias = catalogoService.getFamilias();

        List<ModeloBombaDto> modelos = familias.stream()
                .filter(f -> input.familiasPermitidas() == null
                        || input.familiasPermitidas().isEmpty()
                        || input.familiasPermitidas().contains(f.id()))
                .flatMap(f -> f.modelos().stream())
                .toList();
        List<TablaDesempenoDto> tablas = modelos.stream()
                .flatMap(m -> m.tablaDesempeno().stream())
                .toList();
        Map<String, String> familiaPorModelo = modelos.stream()
                .collect(Collectors.toMap(ModeloBombaDto::id, ModeloBombaDto::familiaId, (a, b) -> a));

        log.debug("Sugerencia bomba: caudalMin={} caudalMax={} presion={} tablas={}",
                input.caudalMin(), input.caudalMax(), input.presionBar(), tablas.size());

        return new SugerenciaBomba()
                .sugerir(input.caudalMin(), input.caudalMax(), input.presionBar(),
                        familiaPorModelo, tablas)
                .orElse(null);
    }

    /** Lo elegido que las reglas publicadas del nomenclador no permiten combinar; vacío si la selección es válida. */
    public List<String> reglasIncumplidas(Map<String, String> opciones) {
        return new SeleccionNomenclador(nomencladorService.arbol(), nomencladorService.reglas())
                .reglasIncumplidas(opciones);
    }

    /**
     * Resuelve un ítem con las opciones, bomba y unidades indicadas.
     *
     * @param input    opciones del ítem
     * @param etiqueta etiqueta de numeración (ej. "ITEM 1"), puede ser vacía
     * @return ítem resuelto con texto sin placeholders
     */
    public ItemResueltoDto resolverItem(ItemResolverInputDto input, String etiqueta) {
        List<PlantillaDto> plantillas = catalogoService.getPlantillas();
        PlantillaDto plantilla = plantillas.stream()
                .filter(p -> p.id().equals(input.plantillaId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Plantilla no encontrada: " + input.plantillaId()));

        List<EjeDto> ejes = catalogoService.getEjes();
        List<BloqueDto> bloques = catalogoService.getBloques();
        List<FamiliaBombaDto> familias = catalogoService.getFamilias();
        List<OpcionSistemaDto> opcionesSistema = nomencladorService.arbol();

        log.debug("Resolviendo ítem plantilla={} etiqueta={}", input.plantillaId(), etiqueta);

        ItemResolver resolver = new ItemResolver(plantilla, ejes, bloques, familias, opcionesSistema,
                nomencladorService.reglas());
        return resolver.resolver(input, etiqueta != null ? etiqueta : "");
    }
}
