package ar.mirbla.cotizador.catalogo.service;

import ar.mirbla.cotizador.catalogo.dto.*;
import ar.mirbla.cotizador.catalogo.entity.*;
import ar.mirbla.cotizador.catalogo.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Servicio de catálogo de solo lectura. Construye el árbol completo en memoria
 * cargando todas las tablas en bulk para evitar consultas N+1.
 *
 * <p>Todos los campos JSONB se deserializan con Jackson una vez que están en memoria.
 */
@Service
public class CatalogoService {

    private static final Logger log = LoggerFactory.getLogger(CatalogoService.class);

    private final TipoItemRepository tipoItemRepo;
    private final FamiliaBombaRepository familiaRepo;
    private final ModeloBombaRepository modeloRepo;
    private final TablaDesempenoRepository tablaRepo;
    private final EjeRepository ejeRepo;
    private final ValorEjeRepository valorEjeRepo;
    private final BloqueRepository bloqueRepo;
    private final VarianteBloqueRepository varianteRepo;
    private final PlantillaSistemaRepository plantillaRepo;
    private final PlantillaEjeRepository plantillaEjeRepo;
    private final PlantillaBloqueRepository plantillaBloqueRepo;
    private final PlantillaFamiliaRepository plantillaFamiliaRepo;
    private final ObjectMapper objectMapper;

    public CatalogoService(
            TipoItemRepository tipoItemRepo,
            FamiliaBombaRepository familiaRepo,
            ModeloBombaRepository modeloRepo,
            TablaDesempenoRepository tablaRepo,
            EjeRepository ejeRepo,
            ValorEjeRepository valorEjeRepo,
            BloqueRepository bloqueRepo,
            VarianteBloqueRepository varianteRepo,
            PlantillaSistemaRepository plantillaRepo,
            PlantillaEjeRepository plantillaEjeRepo,
            PlantillaBloqueRepository plantillaBloqueRepo,
            PlantillaFamiliaRepository plantillaFamiliaRepo,
            ObjectMapper objectMapper
    ) {
        this.tipoItemRepo = tipoItemRepo;
        this.familiaRepo = familiaRepo;
        this.modeloRepo = modeloRepo;
        this.tablaRepo = tablaRepo;
        this.ejeRepo = ejeRepo;
        this.valorEjeRepo = valorEjeRepo;
        this.bloqueRepo = bloqueRepo;
        this.varianteRepo = varianteRepo;
        this.plantillaRepo = plantillaRepo;
        this.plantillaEjeRepo = plantillaEjeRepo;
        this.plantillaBloqueRepo = plantillaBloqueRepo;
        this.plantillaFamiliaRepo = plantillaFamiliaRepo;
        this.objectMapper = objectMapper;
    }

    /**
     * Construye el árbol completo del catálogo.
     * Estrategia: cargar todas las entidades en bulk y construir en memoria.
     *
     * @return árbol con tipos → plantillas → (ejes, bloques, familias → modelos → tablaDesempeño)
     */
    @Transactional(readOnly = true)
    public ArbolDto getArbol() {
        // 1. Cargar todo en bulk
        var tipos = tipoItemRepo.findByActivoTrue();
        var plantillas = plantillaRepo.findByActivoTrue();
        var familias = familiaRepo.findByActivoTrue();
        var modelos = modeloRepo.findByActivoTrue();
        var tablas = tablaRepo.findAll();
        var plantillaEjes = plantillaEjeRepo.findAll();
        var plantillaBloques = plantillaBloqueRepo.findAll();
        var plantillaFamilias = plantillaFamiliaRepo.findAll();

        // 2. Indexar por clave
        Map<String, List<TablaDesempeno>> tablasByModelo = tablas.stream()
                .collect(Collectors.groupingBy(TablaDesempeno::getModeloId));

        Map<String, List<ModeloBomba>> modelosByFamilia = modelos.stream()
                .collect(Collectors.groupingBy(ModeloBomba::getFamiliaId));

        Map<String, List<PlantillaEje>> ejesByPlantilla = plantillaEjes.stream()
                .collect(Collectors.groupingBy(PlantillaEje::getPlantillaId));

        Map<String, List<PlantillaBloque>> bloquesByPlantilla = plantillaBloques.stream()
                .collect(Collectors.groupingBy(PlantillaBloque::getPlantillaId));

        Map<String, List<PlantillaFamilia>> familiasByPlantilla = plantillaFamilias.stream()
                .collect(Collectors.groupingBy(PlantillaFamilia::getPlantillaId));

        // 3. Construir DTOs de familias con modelos
        Map<String, FamiliaBombaDto> familiasDtoMap = new LinkedHashMap<>();
        for (FamiliaBomba f : familias) {
            List<ModeloBombaDto> modelosDtos = modelosByFamilia
                    .getOrDefault(f.getId(), List.of())
                    .stream()
                    .map(m -> toModeloDto(m, tablasByModelo.getOrDefault(m.getId(), List.of())))
                    .toList();

            List<TablaDesempeno> tablasDeF = modelosByFamilia
                    .getOrDefault(f.getId(), List.of())
                    .stream()
                    .flatMap(m -> tablasByModelo.getOrDefault(m.getId(), List.of()).stream())
                    .toList();

            familiasDtoMap.put(f.getId(), new FamiliaBombaDto(
                    f.getId(),
                    f.getNombre(),
                    f.getNorma(),
                    f.getSvgKey(),
                    f.getMotorEstandar(),
                    parseStringList(f.getParrafoEstandar()),
                    parseStringList(f.getCaracteristicasFijas()),
                    modelosDtos,
                    buildCabezalesMap(tablasDeF)
            ));
        }

        // 4. Mapear tipo id entero → slug
        Map<Integer, String> tipoSlugById = tipos.stream()
                .collect(Collectors.toMap(TipoItem::getId, TipoItem::getSlug));

        // 5. Construir DTOs de plantillas agrupados por slug de tipo
        Map<String, List<PlantillaDto>> plantillasByTipo = new LinkedHashMap<>();
        for (PlantillaSistema p : plantillas) {
            List<String> ejesOrdenados = ejesByPlantilla
                    .getOrDefault(p.getId(), List.of())
                    .stream()
                    .sorted(Comparator.comparingInt(pe -> (int) pe.getOrden()))
                    .map(PlantillaEje::getEjeId)
                    .toList();

            List<String> bloquesOrdenados = bloquesByPlantilla
                    .getOrDefault(p.getId(), List.of())
                    .stream()
                    .sorted(Comparator.comparingInt(pb -> (int) pb.getOrden()))
                    .map(PlantillaBloque::getBloqueId)
                    .toList();

            List<String> familiasPermitidas = familiasByPlantilla
                    .getOrDefault(p.getId(), List.of())
                    .stream()
                    .map(PlantillaFamilia::getFamiliaId)
                    .toList();

            Map<String, String> defaults = ejesByPlantilla
                    .getOrDefault(p.getId(), List.of())
                    .stream()
                    .filter(pe -> pe.getDefaultValorId() != null)
                    .collect(Collectors.toMap(
                            PlantillaEje::getEjeId,
                            pe -> {
                                String vid = pe.getDefaultValorId();
                                int colon = vid.indexOf(':');
                                return colon >= 0 ? vid.substring(colon + 1) : vid;
                            }
                    ));

            String tipoSlug = tipoSlugById.get(p.getTipoItemId());

            PlantillaDto dto = new PlantillaDto(
                    p.getId(),
                    tipoSlug,
                    p.getNombre(),
                    p.getDescripcion(),
                    p.isRequiereBomba(),
                    p.getSvgKey(),
                    p.getFormulaTitulo(),
                    p.getFormulaCodigoConfig(),
                    p.getFormulaIntro(),
                    parseMap(p.getCamposAdicionales()),
                    ejesOrdenados,
                    bloquesOrdenados,
                    familiasPermitidas,
                    defaults
            );

            if (tipoSlug != null) {
                plantillasByTipo.computeIfAbsent(tipoSlug, k -> new ArrayList<>()).add(dto);
            }
        }

        // 6. Construir árbol final
        List<ArbolDto.TipoItemDto> tiposDto = tipos.stream()
                .map(t -> new ArbolDto.TipoItemDto(
                        t.getSlug(),
                        t.getNombre(),
                        t.getDescripcion(),
                        t.getColor(),
                        plantillasByTipo.getOrDefault(t.getSlug(), List.of())
                ))
                .toList();

        log.debug("Árbol construido: {} tipos, {} plantillas, {} familias",
                tiposDto.size(), plantillas.size(), familias.size());

        return new ArbolDto(tiposDto);
    }

    /**
     * Retorna todos los ejes activos con sus valores, ordenados por posición.
     */
    @Transactional(readOnly = true)
    public List<EjeDto> getEjes() {
        var ejes = ejeRepo.findByActivoTrueOrderByPosicionNomenclador();
        // Cargar todos los valores en bulk y agrupar
        var todosLosValores = valorEjeRepo.findByActivoTrue();
        Map<String, List<ValorEje>> valoresByEje = todosLosValores.stream()
                .collect(Collectors.groupingBy(ValorEje::getEjeId));

        return ejes.stream()
                .map(e -> toEjeDto(e, valoresByEje.getOrDefault(e.getId(), List.of())))
                .toList();
    }

    /**
     * Retorna todos los bloques activos con sus variantes.
     */
    @Transactional(readOnly = true)
    public List<BloqueDto> getBloques() {
        var bloques = bloqueRepo.findByActivoTrue();
        var todasLasVariantes = varianteRepo.findAll();
        Map<String, List<VarianteBloque>> variantesByBloque = todasLasVariantes.stream()
                .collect(Collectors.groupingBy(VarianteBloque::getBloqueId));

        return bloques.stream()
                .map(b -> toBloqueDto(b, variantesByBloque.getOrDefault(b.getId(), List.of())))
                .toList();
    }

    /**
     * Retorna todas las plantillas activas con sus ejes, bloques y familias.
     */
    @Transactional(readOnly = true)
    public List<PlantillaDto> getPlantillas() {
        // Reutilizamos la lógica del árbol pero solo para las plantillas
        ArbolDto arbol = getArbol();
        return arbol.tipos().stream()
                .flatMap(t -> t.plantillas().stream())
                .toList();
    }

    /**
     * Retorna todas las familias de bomba activas con sus modelos y tabla de desempeño.
     * Usado por el motor de resolución.
     */
    @Transactional(readOnly = true)
    public List<FamiliaBombaDto> getFamilias() {
        var familias = familiaRepo.findByActivoTrue();
        var modelos = modeloRepo.findByActivoTrue();
        var tablas = tablaRepo.findAll();

        Map<String, List<TablaDesempeno>> tablasByModelo = tablas.stream()
                .collect(Collectors.groupingBy(TablaDesempeno::getModeloId));

        Map<String, List<ModeloBomba>> modelosByFamilia = modelos.stream()
                .collect(Collectors.groupingBy(ModeloBomba::getFamiliaId));

        return familias.stream()
                .map(f -> {
                    List<ModeloBomba> modelosDeF = modelosByFamilia.getOrDefault(f.getId(), List.of());
                    List<ModeloBombaDto> modelosDtos = modelosDeF.stream()
                            .map(m -> toModeloDto(m, tablasByModelo.getOrDefault(m.getId(), List.of())))
                            .toList();
                    List<TablaDesempeno> tablasDeF = modelosDeF.stream()
                            .flatMap(m -> tablasByModelo.getOrDefault(m.getId(), List.of()).stream())
                            .toList();
                    return new FamiliaBombaDto(
                            f.getId(), f.getNombre(), f.getNorma(), f.getSvgKey(),
                            f.getMotorEstandar(),
                            parseStringList(f.getParrafoEstandar()),
                            parseStringList(f.getCaracteristicasFijas()),
                            modelosDtos,
                            buildCabezalesMap(tablasDeF)
                    );
                })
                .toList();
    }

    // ── mappers ─────────────────────────────────────────────────────────────

    private ModeloBombaDto toModeloDto(ModeloBomba m, List<TablaDesempeno> tablas) {
        List<TablaDesempenoDto> tablasDtos = tablas.stream()
                .map(t -> new TablaDesempenoDto(
                        t.getId(), t.getModeloId(), t.getGolpesPorMinuto(),
                        t.getCabezalCodigo(), t.getCabezalDescripcion(),
                        t.getCaudalMinLh(), t.getCaudalMaxLh(), t.getPresionMaxBar()
                ))
                .toList();
        return new ModeloBombaDto(
                m.getId(), m.getFamiliaId(), m.getNombre(),
                m.isAltaPresion(), m.getPesoKg(), m.getPotenciaMotorKw(),
                tablasDtos
        );
    }

    private EjeDto toEjeDto(Eje e, List<ValorEje> valores) {
        List<ValorEjeDto> valoresDtos = valores.stream()
                .sorted(Comparator.comparingInt(v -> (int) v.getOrden()))
                .map(v -> new ValorEjeDto(
                        v.getId(), v.getEjeId(), v.getEtiqueta(),
                        v.getCodigoCorto(), v.getTextoComercial(),
                        v.isTextoDraft(), v.getSubCodigo(), v.getOrden()
                ))
                .toList();
        return new EjeDto(
                e.getId(), e.getNombre(), e.getDescripcion(),
                e.isRequerido(),
                e.getPosicionNomenclador() != null ? e.getPosicionNomenclador().intValue() : null,
                e.getValorDefaultId(),
                valoresDtos
        );
    }

    private BloqueDto toBloqueDto(Bloque b, List<VarianteBloque> variantes) {
        List<VarianteBloqueDto> variantesDtos = variantes.stream()
                .sorted(Comparator.comparingInt(v -> (int) v.getOrden()))
                .map(v -> new VarianteBloqueDto(
                        v.getId(),
                        parseStringMap(v.getCondicion()),
                        parseStringList(v.getParrafos()),
                        parseBullets(v.getBullets()),
                        v.isOmitir(),
                        v.isFlagAConfirmar(),
                        v.isFlagNotaImportante(),
                        v.isFlagDesvio(),
                        v.getOrden()
                ))
                .toList();
        return new BloqueDto(
                b.getId(), b.getTitulo(), b.getTipoBloque(),
                b.getEspecial(), b.getOrdenSugerido() != null ? b.getOrdenSugerido().intValue() : null,
                variantesDtos
        );
    }

    // ── parsers JSON ────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("Error parseando JSON lista: {}", json);
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> parseStringMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            log.warn("Error parseando JSON mapa: {}", json);
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("Error parseando JSON mapa objeto: {}", json);
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseBullets(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("Error parseando JSON bullets: {}", json);
            return List.of();
        }
    }

    private Map<String, String> buildCabezalesMap(List<TablaDesempeno> tablas) {
        Map<String, String> map = new LinkedHashMap<>();
        for (TablaDesempeno t : tablas) {
            if (t.getCabezalCodigo() != null) {
                map.putIfAbsent(t.getCabezalCodigo(),
                        t.getCabezalDescripcion() != null ? t.getCabezalDescripcion() : t.getCabezalCodigo());
            }
        }
        return map;
    }
}
