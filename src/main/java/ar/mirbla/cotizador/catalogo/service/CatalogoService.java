package ar.mirbla.cotizador.catalogo.service;

import ar.mirbla.cotizador.catalogo.dto.*;
import ar.mirbla.cotizador.catalogo.entity.*;
import ar.mirbla.cotizador.catalogo.repository.*;
import ar.mirbla.cotizador.nomenclador.service.NomencladorPublicacionService;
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

    private static final String BLOQUE_DE_NOMENCLADOR = "nomenclador";

    private static final Logger log = LoggerFactory.getLogger(CatalogoService.class);

    private final TipoItemRepository tipoItemRepo;
    private final NodoCatalogoRepository nodoRepo;
    private final TablaDesempenoRepository tablaRepo;
    private final EjeRepository ejeRepo;
    private final ValorEjeRepository valorEjeRepo;
    private final BloqueRepository bloqueRepo;
    private final VarianteBloqueRepository varianteRepo;
    private final PlantillaSistemaRepository plantillaRepo;
    private final PlantillaEjeRepository plantillaEjeRepo;
    private final PlantillaBloqueRepository plantillaBloqueRepo;
    private final PlantillaNodoRepository plantillaNodoRepo;
    private final NomencladorPublicacionService nomencladorPublicado;
    private final ObjectMapper objectMapper;

    public CatalogoService(
            TipoItemRepository tipoItemRepo,
            NodoCatalogoRepository nodoRepo,
            TablaDesempenoRepository tablaRepo,
            EjeRepository ejeRepo,
            ValorEjeRepository valorEjeRepo,
            BloqueRepository bloqueRepo,
            VarianteBloqueRepository varianteRepo,
            PlantillaSistemaRepository plantillaRepo,
            PlantillaEjeRepository plantillaEjeRepo,
            PlantillaBloqueRepository plantillaBloqueRepo,
            PlantillaNodoRepository plantillaNodoRepo,
            NomencladorPublicacionService nomencladorPublicado,
            ObjectMapper objectMapper
    ) {
        this.tipoItemRepo = tipoItemRepo;
        this.nodoRepo = nodoRepo;
        this.tablaRepo = tablaRepo;
        this.ejeRepo = ejeRepo;
        this.valorEjeRepo = valorEjeRepo;
        this.bloqueRepo = bloqueRepo;
        this.varianteRepo = varianteRepo;
        this.plantillaRepo = plantillaRepo;
        this.plantillaEjeRepo = plantillaEjeRepo;
        this.plantillaBloqueRepo = plantillaBloqueRepo;
        this.plantillaNodoRepo = plantillaNodoRepo;
        this.nomencladorPublicado = nomencladorPublicado;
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
        var tablas = tablaRepo.findAll();
        var plantillaEjes = plantillaEjeRepo.findAll();
        var plantillaBloques = plantillaBloqueRepo.findAll();
        var plantillaNodos = plantillaNodoRepo.findAll();
        List<String> clavesNomenclador = nomencladorPublicado.arbol().stream()
                .map(OpcionSistemaDto::nombreClave)
                .toList();

        // 2. Indexar por clave
        Map<String, List<TablaDesempeno>> tablasByNodo = tablas.stream()
                .collect(Collectors.groupingBy(TablaDesempeno::getModeloId));

        Map<String, List<PlantillaEje>> ejesByPlantilla = plantillaEjes.stream()
                .collect(Collectors.groupingBy(PlantillaEje::getPlantillaId));

        Map<String, List<PlantillaBloque>> bloquesByPlantilla = plantillaBloques.stream()
                .collect(Collectors.groupingBy(PlantillaBloque::getPlantillaId));

        Map<String, List<PlantillaNodo>> nodosByPlantilla = plantillaNodos.stream()
                .collect(Collectors.groupingBy(PlantillaNodo::getPlantillaId));

        // 3. Mapear tipo id entero → slug
        Map<Integer, String> tipoSlugById = tipos.stream()
                .collect(Collectors.toMap(TipoItem::getId, TipoItem::getSlug));

        // 4. Construir DTOs de plantillas agrupados por slug de tipo
        Map<String, List<PlantillaDto>> plantillasByTipo = new LinkedHashMap<>();
        for (PlantillaSistema p : plantillas) {
            List<String> ejesOrdenados = ejesByPlantilla
                    .getOrDefault(p.getId(), List.of())
                    .stream()
                    .sorted(Comparator.comparingInt(pe -> (int) pe.getOrden()))
                    .map(PlantillaEje::getEjeId)
                    .collect(Collectors.toCollection(ArrayList::new));
            if (p.isUsaNomenclador()) {
                ejesOrdenados.addAll(clavesNomenclador);
            }

            List<String> bloquesOrdenados = bloquesByPlantilla
                    .getOrDefault(p.getId(), List.of())
                    .stream()
                    .sorted(Comparator.comparingInt(pb -> (int) pb.getOrden()))
                    .map(PlantillaBloque::getBloqueId)
                    .toList();

            List<String> nodosPermitidos = nodosByPlantilla
                    .getOrDefault(p.getId(), List.of())
                    .stream()
                    .map(PlantillaNodo::getNodoId)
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
                    nodosPermitidos,
                    defaults,
                    p.isUsaNomenclador(),
                    p.isMandatorio()
            );

            if (tipoSlug != null) {
                plantillasByTipo.computeIfAbsent(tipoSlug, k -> new ArrayList<>()).add(dto);
            }
        }

        // 5. Construir árbol final con nodos genéricos
        List<ArbolDto.TipoItemDto> tiposDto = tipos.stream()
                .map(t -> new ArbolDto.TipoItemDto(
                        t.getSlug(),
                        t.getId(),
                        t.getNombre(),
                        t.getDescripcion(),
                        t.getColor(),
                        plantillasByTipo.getOrDefault(t.getSlug(), List.of())
                ))
                .toList();

        List<NodoCatalogoDto> nodosDto = buildNodosTree(tipos, tablasByNodo);

        log.debug("Árbol construido: {} tipos, {} plantillas, {} nodos raíz",
                tiposDto.size(), plantillas.size(),
                nodosDto.size());

        return new ArbolDto(tiposDto, nodosDto);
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
     * Opciones que se pueden mantener y ofrecer: deja afuera las que pasaron a ser posiciones
     * del nomenclador y ya no usa ningún producto. El motor sigue leyendo {@link #getEjes()}
     * para resolver cotizaciones cargadas con esas opciones.
     */
    @Transactional(readOnly = true)
    public List<EjeDto> getEjesVigentes() {
        Set<String> enUso = plantillaEjeRepo.findAll().stream()
                .map(PlantillaEje::getEjeId)
                .collect(Collectors.toSet());
        return getEjes().stream()
                .filter(e -> e.posicionNomenclador() == null || enUso.contains(e.id()))
                .toList();
    }

    /**
     * Retorna todos los bloques activos con sus variantes.
     */
    @Transactional(readOnly = true)
    public List<BloqueDto> getBloques() {
        // Los bloques de las posiciones del nomenclador solo llevan el título al PDF; se mantienen desde Sistemas.
        var bloques = bloqueRepo.findByActivoTrue().stream()
                .filter(b -> !BLOQUE_DE_NOMENCLADOR.equals(b.getEspecial()))
                .toList();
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
     * Retorna nodos raíz activos con sus hijos y tabla de desempeño.
     * Usado por el admin y el motor de resolución de cotizaciones.
     */
    @Transactional(readOnly = true)
    public List<NodoCatalogoDto> getNodos() {
        var tipos = tipoItemRepo.findByActivoTrue();
        var tablas = tablaRepo.findAll();
        Map<String, List<TablaDesempeno>> tablasByNodo = tablas.stream()
                .collect(Collectors.groupingBy(TablaDesempeno::getModeloId));
        return buildNodosTree(tipos, tablasByNodo);
    }

    /**
     * Retorna todas las familias de bomba activas con sus modelos y tabla de desempeño.
     * Mantiene compatibilidad con el motor de resolución de cotizaciones (ItemResolver).
     */
    @Transactional(readOnly = true)
    public List<FamiliaBombaDto> getFamilias() {
        var tipos = tipoItemRepo.findByActivoTrue();
        var tablas = tablaRepo.findAll();
        Map<String, List<TablaDesempeno>> tablasByNodo = tablas.stream()
                .collect(Collectors.groupingBy(TablaDesempeno::getModeloId));
        Map<Integer, TipoItem> tiposById = tipos.stream()
                .collect(Collectors.toMap(TipoItem::getId, t -> t));

        var nodoRaices = nodoRepo.findByPadreIdIsNullAndActivoTrue();
        var todosNodos = nodoRepo.findByActivoTrue();
        Map<String, List<NodoCatalogo>> hijosByPadre = todosNodos.stream()
                .filter(n -> n.getPadreId() != null)
                .collect(Collectors.groupingBy(NodoCatalogo::getPadreId));

        return nodoRaices.stream().map(raiz -> {
            List<NodoCatalogo> hijos = hijosByPadre.getOrDefault(raiz.getId(), List.of());
            List<ModeloBombaDto> modelosDtos = hijos.stream()
                    .map(h -> nodoToModeloDto(h, tablasByNodo.getOrDefault(h.getId(), List.of())))
                    .toList();
            List<TablaDesempeno> tablasRaiz = hijos.stream()
                    .flatMap(h -> tablasByNodo.getOrDefault(h.getId(), List.of()).stream())
                    .toList();
            Map<String, Object> campos = parseCampos(raiz.getCampos());
            return new FamiliaBombaDto(
                    raiz.getId(),
                    raiz.getNombre(),
                    stringVal(campos, "norma"),
                    stringVal(campos, "svg_key"),
                    stringVal(campos, "motor"),
                    parseStringList(jsonVal(campos, "descripcion")),
                    parseStringList(jsonVal(campos, "caracteristicas")),
                    modelosDtos,
                    buildCabezalesMap(tablasRaiz)
            );
        }).toList();
    }

    // ── Construcción del árbol de nodos genérico ────────────────────────────

    private List<NodoCatalogoDto> buildNodosTree(
            List<TipoItem> tipos,
            Map<String, List<TablaDesempeno>> tablasByNodo) {

        Map<Integer, TipoItem> tiposById = tipos.stream()
                .collect(Collectors.toMap(TipoItem::getId, t -> t));

        var todosNodos = nodoRepo.findByActivoTrue();
        Map<String, List<NodoCatalogo>> hijosByPadre = todosNodos.stream()
                .filter(n -> n.getPadreId() != null)
                .collect(Collectors.groupingBy(NodoCatalogo::getPadreId));

        return todosNodos.stream()
                .filter(n -> n.getPadreId() == null)
                .map(raiz -> toNodoDto(raiz, tiposById, hijosByPadre, tablasByNodo))
                .toList();
    }

    private NodoCatalogoDto toNodoDto(
            NodoCatalogo nodo,
            Map<Integer, TipoItem> tiposById,
            Map<String, List<NodoCatalogo>> hijosByPadre,
            Map<String, List<TablaDesempeno>> tablasByNodo) {

        TipoItem tipo = tiposById.get(nodo.getTipoItemId());
        TipoItem tipoHijo = (tipo != null && tipo.getTipoHijoId() != null)
                ? tiposById.get(tipo.getTipoHijoId()) : null;

        List<NodoCatalogoDto> hijos = hijosByPadre.getOrDefault(nodo.getId(), List.of())
                .stream()
                .map(h -> toNodoDto(h, tiposById, hijosByPadre, tablasByNodo))
                .toList();

        List<TablaDesempenoDto> tablas = tablasByNodo.getOrDefault(nodo.getId(), List.of())
                .stream()
                .map(t -> new TablaDesempenoDto(
                        t.getId(), t.getModeloId(), t.getGolpesPorMinuto(),
                        t.getCabezalCodigo(), t.getCabezalDescripcion(),
                        t.getCaudalMinLh(), t.getCaudalMaxLh(), t.getPresionMaxBar()))
                .toList();

        return new NodoCatalogoDto(
                nodo.getId(),
                nodo.getNombre(),
                nodo.getTipoItemId(),
                tipo != null ? tipo.getNombre() : null,
                tipo != null ? tipo.getSlug() : null,
                tipo != null ? tipo.getTipoHijoId() : null,
                tipoHijo != null ? tipoHijo.getSlug() : null,
                parseSchemaNodo(tipo != null ? tipo.getSchemaNodo() : null),
                nodo.getPadreId(),
                parseCampos(nodo.getCampos()),
                tablas,
                hijos
        );
    }

    // ── mappers ─────────────────────────────────────────────────────────────

    private ModeloBombaDto nodoToModeloDto(NodoCatalogo nodo, List<TablaDesempeno> tablas) {
        List<TablaDesempenoDto> tablasDtos = tablas.stream()
                .map(t -> new TablaDesempenoDto(
                        t.getId(), t.getModeloId(), t.getGolpesPorMinuto(),
                        t.getCabezalCodigo(), t.getCabezalDescripcion(),
                        t.getCaudalMinLh(), t.getCaudalMaxLh(), t.getPresionMaxBar()
                ))
                .toList();
        Map<String, Object> campos = parseCampos(nodo.getCampos());
        boolean altaPresion = Boolean.TRUE.equals(campos.get("alta_presion"));
        java.math.BigDecimal pesoKg = parseBD(campos.get("peso_kg"));
        java.math.BigDecimal potencia = parseBD(campos.get("potencia_motor_kw"));
        return new ModeloBombaDto(
                nodo.getId(), nodo.getPadreId(), nodo.getNombre(),
                altaPresion, pesoKg, potencia,
                tablasDtos
        );
    }

    private EjeDto toEjeDto(Eje e, List<ValorEje> valores) {
        List<ValorEjeDto> valoresDtos = valores.stream()
                .sorted(Comparator.comparingInt(v -> (int) v.getOrden()))
                .map(v -> new ValorEjeDto(
                        v.getId(), v.getEjeId(), v.getEtiqueta(),
                        v.getCodigoCorto(), v.getTextoComercial(),
                        v.isTextoDraft(), v.getSubCodigo(),
                        v.getCondicion() != null ? v.getCondicion() : java.util.Map.of(),
                        v.getOrden()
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

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseCampos(String json) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("Error parseando campos jsonb: {}", json);
            return new LinkedHashMap<>();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseSchemaNodo(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("Error parseando schema_nodo: {}", json);
            return List.of();
        }
    }

    private String stringVal(Map<String, Object> campos, String key) {
        Object v = campos.get(key);
        return v instanceof String s ? s : null;
    }

    private String jsonVal(Map<String, Object> campos, String key) {
        Object v = campos.get(key);
        if (v == null) return null;
        if (v instanceof String s) return s;
        try { return objectMapper.writeValueAsString(v); } catch (Exception e) { return null; }
    }

    private java.math.BigDecimal parseBD(Object v) {
        if (v == null) return null;
        try { return new java.math.BigDecimal(v.toString()); } catch (Exception e) { return null; }
    }
}
