package ar.mirbla.cotizador.admin.catalogo.service;

import ar.mirbla.cotizador.admin.catalogo.dto.*;
import ar.mirbla.cotizador.catalogo.entity.*;
import ar.mirbla.cotizador.catalogo.repository.*;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Servicio CRUD del catálogo de productos.
 *
 * <p>Gestiona el árbol completo: tipos de ítem → familias de bomba → modelos → tabla de desempeño,
 * ejes de variación → valores, bloques de texto → variantes condicionales,
 * y plantillas de sistema con sus relaciones familia/eje/bloque.</p>
 *
 * <p>Todos los endpoints que lo consumen requieren rol {@code ADMIN}.
 * Las eliminaciones son lógicas (soft-delete) salvo para filas de {@code tabla_desempeno},
 * variantes de bloque y relaciones de plantilla (borrado físico).
 * Un intento de eliminar una entidad referenciada lanza {@link ar.mirbla.cotizador.shared.exception.ConflictException}.</p>
 *
 * <p><b>Decisión de diseño:</b> {@code aplicarDatosVariante} no sobreescribe
 * {@code condicion}, {@code parrafos} ni {@code bullets} cuando el DTO envía {@code null},
 * porque esas columnas tienen {@code NOT NULL DEFAULT} en la BD y los defaults Java
 * ({@code "{}"} / {@code "[]"}) deben preservarse en inserciones.</p>
 */
@Service
public class AdminCatalogoService {

    private static final Logger log = LoggerFactory.getLogger(AdminCatalogoService.class);
    private static final Set<String> TIPOS_DE_BLOQUE = Set.of("parrafo", "tabla", "imagen", "titulo", "especial");

    private final TipoItemRepository tipoItemRepo;
    private final NodoCatalogoRepository nodoRepo;
    private final TablaDesempenoRepository tablaRepo;
    private final EjeRepository ejeRepo;
    private final ValorEjeRepository valorEjeRepo;
    private final BloqueRepository bloqueRepo;
    private final VarianteBloqueRepository varianteRepo;
    private final PlantillaSistemaRepository plantillaRepo;
    private final PlantillaNodoRepository plantillaNodoRepo;
    private final PlantillaEjeRepository plantillaEjeRepo;
    private final PlantillaBloqueRepository plantillaBloqueRepo;
    private final ObjectMapper objectMapper;

    public AdminCatalogoService(
            TipoItemRepository tipoItemRepo,
            NodoCatalogoRepository nodoRepo,
            TablaDesempenoRepository tablaRepo,
            EjeRepository ejeRepo,
            ValorEjeRepository valorEjeRepo,
            BloqueRepository bloqueRepo,
            VarianteBloqueRepository varianteRepo,
            PlantillaSistemaRepository plantillaRepo,
            PlantillaNodoRepository plantillaNodoRepo,
            PlantillaEjeRepository plantillaEjeRepo,
            PlantillaBloqueRepository plantillaBloqueRepo,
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
        this.plantillaNodoRepo = plantillaNodoRepo;
        this.plantillaEjeRepo = plantillaEjeRepo;
        this.plantillaBloqueRepo = plantillaBloqueRepo;
        this.objectMapper = objectMapper;
    }

    // ── TipoItem ─────────────────────────────────────────────────────────────

    /**
     * Crea un nuevo tipo de ítem.
     *
     * @param dto datos del tipo
     * @return entidad persistida
     */
    @Transactional
    public TipoItem crearTipoItem(TipoItemRequestDto dto) {
        TipoItem t = new TipoItem();
        t.setNombre(dto.nombre());
        t.setDescripcion(dto.descripcion());
        t.setSlug(dto.slug() != null ? dto.slug() : slugDe(dto.nombre()));
        if (tipoItemRepo.existsBySlug(t.getSlug())) {
            throw new ConflictException("Ya existe una categoría con ese nombre.");
        }
        return tipoItemRepo.save(t);
    }

    /**
     * Actualiza nombre y descripción de un tipo de ítem existente.
     *
     * @param id  id del tipo
     * @param dto nuevos datos
     * @return entidad actualizada
     * @throws java.util.NoSuchElementException si el tipo no existe
     */
    @Transactional
    public TipoItem actualizarTipoItem(Integer id, TipoItemRequestDto dto) {
        TipoItem t = tipoItemRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("TipoItem no encontrado: " + id));
        t.setNombre(dto.nombre());
        t.setDescripcion(dto.descripcion());
        if (dto.slug() != null) t.setSlug(dto.slug());
        return tipoItemRepo.save(t);
    }

    /**
     * Elimina (desactiva) un tipo de ítem. No permitido si tiene plantillas activas.
     *
     * @throws ConflictException si tiene plantillas activas
     */
    @Transactional
    public void eliminarTipoItem(Integer id) {
        TipoItem t = tipoItemRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("TipoItem no encontrado: " + id));
        if (tipoItemRepo.tieneItemsActivos(id)) {
            throw new ConflictException("La categoría tiene productos: eliminá o mové sus productos antes de eliminarla.");
        }
        t.setActivo(false);
        tipoItemRepo.save(t);
    }

    // ── FamiliaBomba ─────────────────────────────────────────────────────────

    // ── NodoCatalogo ─────────────────────────────────────────────────────────

    @Transactional
    public NodoCatalogo crearNodo(NodoCatalogoRequestDto dto) {
        NodoCatalogo n = nodoRepo.findById(dto.id()).orElseGet(NodoCatalogo::new);
        if (n.getId() != null && n.isActivo()) {
            throw new ConflictException("Ya existe «" + n.getNombre() + "» con el código " + dto.id() + ".");
        }
        aplicarDatosNodo(n, dto);
        n.setActivo(true);
        return nodoRepo.save(n);
    }

    @Transactional
    public NodoCatalogo actualizarNodo(String id, NodoCatalogoRequestDto dto) {
        NodoCatalogo n = nodoRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("NodoCatalogo no encontrado: " + id));
        aplicarDatosNodo(n, dto);
        return nodoRepo.save(n);
    }

    @Transactional
    public void eliminarNodo(String id) {
        NodoCatalogo n = nodoRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("NodoCatalogo no encontrado: " + id));
        if (nodoRepo.tieneHijosActivos(id)) {
            throw new ConflictException("«" + n.getNombre() + "» tiene modelos: eliminá primero sus modelos.");
        }
        if (nodoRepo.esUsadoPorItems(id)) {
            throw new ConflictException("«" + n.getNombre() + "» está en cotizaciones existentes y no puede eliminarse.");
        }
        n.setActivo(false);
        nodoRepo.save(n);
    }

    private void aplicarDatosNodo(NodoCatalogo n, NodoCatalogoRequestDto dto) {
        n.setId(dto.id());
        n.setTipoItemId(dto.tipoItemId());
        n.setPadreId(dto.padreId());
        n.setNombre(dto.nombre());
        if (dto.campos() != null) n.setCampos(dto.campos());
    }

    // ── Nodo en plantilla ────────────────────────────────────────────────────

    @Transactional
    public void agregarNodoAPlantilla(String plantillaId, String nodoId) {
        plantillaRepo.findById(plantillaId)
                .orElseThrow(() -> new NoSuchElementException("PlantillaSistema no encontrada: " + plantillaId));
        nodoRepo.findById(nodoId)
                .orElseThrow(() -> new NoSuchElementException("NodoCatalogo no encontrado: " + nodoId));
        PlantillaNodo rel = new PlantillaNodo();
        rel.setPlantillaId(plantillaId);
        rel.setNodoId(nodoId);
        plantillaNodoRepo.save(rel);
    }

    @Transactional
    public void quitarNodoAPlantilla(String plantillaId, String nodoId) {
        plantillaNodoRepo.deleteByPlantillaIdAndNodoId(plantillaId, nodoId);
    }

    // ── TablaDesempeno ───────────────────────────────────────────────────────

    /**
     * Agrega una fila a la tabla de desempeño de un nodo (ex-modelo).
     */
    @Transactional
    public TablaDesempeno crearFila(String nodoId, FilaDesempenoRequestDto dto) {
        nodoRepo.findById(nodoId)
                .orElseThrow(() -> new NoSuchElementException("NodoCatalogo no encontrado: " + nodoId));
        TablaDesempeno fila = new TablaDesempeno();
        fila.setModeloId(nodoId);
        aplicarDatosFila(fila, dto);
        return tablaRepo.save(fila);
    }

    /**
     * Actualiza los valores medidos de una fila de desempeño.
     *
     * @param filaId id de la fila
     * @param datos  nuevos valores
     * @return fila actualizada
     */
    @Transactional
    public TablaDesempeno actualizarFila(String nodoId, Integer filaId, FilaDesempenoRequestDto dto) {
        TablaDesempeno t = filaDelModelo(nodoId, filaId);
        aplicarDatosFila(t, dto);
        return tablaRepo.save(t);
    }

    private TablaDesempeno filaDelModelo(String nodoId, Integer filaId) {
        return tablaRepo.findById(filaId)
                .filter(t -> t.getModeloId().equals(nodoId))
                .orElseThrow(() -> new NoSuchElementException("Fila de desempeño no encontrada: " + filaId));
    }

    private void aplicarDatosFila(TablaDesempeno t, FilaDesempenoRequestDto dto) {
        if (dto.caudalMinLh().compareTo(dto.caudalMaxLh()) > 0) {
            throw new IllegalArgumentException("El caudal mínimo no puede superar al máximo.");
        }
        String cabezal = dto.cabezalCodigo().trim();
        boolean repetida = tablaRepo.findByModeloId(t.getModeloId()).stream()
                .anyMatch(otra -> !otra.getId().equals(t.getId())
                        && otra.getGolpesPorMinuto().equals(dto.golpesPorMinuto())
                        && otra.getCabezalCodigo().equals(cabezal));
        if (repetida) {
            throw new ConflictException("Ya hay una fila con " + dto.golpesPorMinuto() + " golpes/min y cabezal " + cabezal + ".");
        }
        t.setGolpesPorMinuto(dto.golpesPorMinuto());
        t.setCabezalCodigo(cabezal);
        // La descripción del cabezal sale impresa en la oferta: si no viaja se conserva la que había.
        if (dto.cabezalDescripcion() != null) {
            t.setCabezalDescripcion(dto.cabezalDescripcion().isBlank() ? null : dto.cabezalDescripcion().trim());
        }
        t.setCaudalMinLh(dto.caudalMinLh());
        t.setCaudalMaxLh(dto.caudalMaxLh());
        t.setPresionMaxBar(dto.presionMaxBar());
    }

    /**
     * Elimina físicamente una fila de la tabla de desempeño.
     *
     * @param filaId id de la fila
     */
    @Transactional
    public void eliminarFila(String nodoId, Integer filaId) {
        tablaRepo.delete(filaDelModelo(nodoId, filaId));
    }

    /**
     * Importa filas de desempeño desde un CSV.
     * Columnas esperadas: {@code golpes,cabezal,cabezal_descripcion,caudal_min,caudal_max,presion_max}.
     * Las filas existentes del modelo NO se eliminan; las nuevas se agregan.
     *
     * @param modeloId id del modelo
     * @param archivo  archivo CSV multipart
     * @return número de filas importadas
     */
    @Transactional
    public int importarCsv(String modeloId, MultipartFile archivo) {
        nodoRepo.findById(modeloId)
                .orElseThrow(() -> new NoSuchElementException("NodoCatalogo no encontrado: " + modeloId));

        List<TablaDesempeno> filas = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {

            String header = reader.readLine();
            if (header == null) {
                throw new IllegalArgumentException("CSV vacío");
            }

            String line;
            int lineNum = 1;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (line.isBlank()) continue;
                String[] cols = line.split(",", -1);
                if (cols.length < 6) {
                    throw new IllegalArgumentException(
                            "Línea " + lineNum + " tiene " + cols.length + " columnas; se esperan 6");
                }
                try {
                    TablaDesempeno t = new TablaDesempeno();
                    t.setModeloId(modeloId);
                    t.setGolpesPorMinuto(Integer.parseInt(cols[0].trim()));
                    t.setCabezalCodigo(cols[1].trim());
                    t.setCabezalDescripcion(cols[2].trim());
                    t.setCaudalMinLh(new BigDecimal(cols[3].trim()));
                    t.setCaudalMaxLh(new BigDecimal(cols[4].trim()));
                    t.setPresionMaxBar(new BigDecimal(cols[5].trim()));
                    filas.add(t);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Error de formato en línea " + lineNum + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Error al leer el CSV: " + e.getMessage());
        }

        tablaRepo.saveAll(filas);
        log.info("Importadas {} filas de desempeño para modelo={}", filas.size(), modeloId);
        return filas.size();
    }

    // ── Eje ──────────────────────────────────────────────────────────────────

    /**
     * Crea un eje de variación.
     *
     * @param dto datos del eje
     * @return entidad persistida
     */
    @Transactional
    public Eje crearEje(EjeRequestDto dto) {
        Eje e = ejeRepo.findById(dto.id()).orElseGet(Eje::new);
        if (e.getId() != null && e.isActivo()) {
            throw new ConflictException("Ya existe la opción «" + e.getNombre() + "» con ese nombre: agregala al producto en lugar de crearla.");
        }
        aplicarDatosEje(e, dto);
        e.setActivo(true);
        return ejeRepo.save(e);
    }

    /**
     * Actualiza los datos de un eje de variación.
     *
     * @param id  id del eje
     * @param dto nuevos datos
     * @return entidad actualizada
     */
    @Transactional
    public Eje actualizarEje(String id, EjeRequestDto dto) {
        Eje e = ejeRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Eje no encontrado: " + id));
        aplicarDatosEje(e, dto);
        return ejeRepo.save(e);
    }

    /**
     * Desactiva (soft-delete) un eje de variación.
     *
     * @param id id del eje
     * @throws ar.mirbla.cotizador.shared.exception.ConflictException si hay {@code item_opcion} activos que lo referencian
     */
    @Transactional
    public void eliminarEje(String id) {
        Eje e = ejeRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Eje no encontrado: " + id));
        if (ejeRepo.tieneItemOpcionActivos(id)) {
            throw new ConflictException(
                    "El eje está usado en cotizaciones activas (item_opcion) y no puede eliminarse");
        }
        e.setActivo(false);
        ejeRepo.save(e);
    }

    // ── ValorEje ─────────────────────────────────────────────────────────────

    /**
     * Agrega un valor posible a un eje de variación.
     *
     * @param ejeId id del eje propietario
     * @param dto   datos del valor
     * @return entidad persistida
     */
    @Transactional
    public ValorEje crearValorEje(String ejeId, ValorEjeRequestDto dto) {
        ejeRepo.findById(ejeId)
                .orElseThrow(() -> new NoSuchElementException("Eje no encontrado: " + ejeId));
        // El motor de resolución busca los valores como "eje:valor".
        String id = dto.id().startsWith(ejeId + ":") ? dto.id() : ejeId + ":" + dto.id();
        if (id.length() > 100) {
            throw new IllegalArgumentException("El código del valor es demasiado largo.");
        }
        ValorEje v = valorEjeRepo.findById(id).orElseGet(ValorEje::new);
        if (v.getId() != null && v.isActivo()) {
            throw new ConflictException("Esa opción ya tiene el valor «" + v.getEtiqueta() + "» con ese código.");
        }
        exigirCodigoCortoLibre(ejeId, id, dto.codigoCorto());
        v.setId(id);
        v.setEjeId(ejeId);
        aplicarDatosValorEje(v, dto);
        v.setActivo(true);
        return valorEjeRepo.save(v);
    }

    /**
     * Actualiza etiqueta, código y textos comerciales de un valor de eje.
     *
     * @param id  id del valor
     * @param dto nuevos datos
     * @return entidad actualizada
     */
    @Transactional
    public ValorEje actualizarValorEje(String id, ValorEjeRequestDto dto) {
        ValorEje v = valorEjeRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("ValorEje no encontrado: " + id));
        if (dto.codigoCorto() != null && !dto.codigoCorto().equalsIgnoreCase(v.getCodigoCorto())) {
            exigirCodigoCortoLibre(v.getEjeId(), id, dto.codigoCorto());
        }
        aplicarDatosValorEje(v, dto);
        return valorEjeRepo.save(v);
    }

    /**
     * Desactiva (soft-delete) un valor de eje.
     *
     * @param id id del valor
     */
    @Transactional
    public void eliminarValorEje(String id) {
        ValorEje v = valorEjeRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("ValorEje no encontrado: " + id));
        if (valorEjeRepo.esUsadoPorItems(id)) {
            throw new ConflictException("«" + v.getEtiqueta() + "» está elegido en cotizaciones existentes y no puede eliminarse.");
        }
        if (valorEjeRepo.esValorPorDefecto(id)) {
            throw new ConflictException("«" + v.getEtiqueta() + "» es el valor por defecto de la opción: elegí otro por defecto antes de eliminarlo.");
        }
        v.setActivo(false);
        valorEjeRepo.save(v);
    }

    private void exigirCodigoCortoLibre(String ejeId, String valorId, String codigoCorto) {
        if (codigoCorto == null || codigoCorto.isBlank()) return;
        valorEjeRepo.findByEjeIdAndActivoTrueOrderByOrden(ejeId).stream()
                .filter(otro -> !otro.getId().equals(valorId) && codigoCorto.equalsIgnoreCase(otro.getCodigoCorto()))
                .findFirst()
                .ifPresent(otro -> {
                    throw new ConflictException("El código " + codigoCorto + " ya lo usa «" + otro.getEtiqueta() + "».");
                });
    }

    // ── Bloque ───────────────────────────────────────────────────────────────

    /**
     * Crea un bloque de texto del catálogo.
     *
     * @param dto datos del bloque
     * @return entidad persistida
     */
    @Transactional
    public Bloque crearBloque(BloqueRequestDto dto) {
        Bloque b = bloqueRepo.findById(dto.id()).orElseGet(Bloque::new);
        if (b.getId() != null && b.isActivo()) {
            throw new ConflictException("Ya existe el texto «" + b.getTitulo() + "» con ese título: agregalo al producto en lugar de crearlo.");
        }
        aplicarDatosBloque(b, dto);
        b.setActivo(true);
        return bloqueRepo.save(b);
    }

    /**
     * Actualiza título y tipo de un bloque de texto.
     *
     * @param id  id del bloque
     * @param dto nuevos datos
     * @return entidad actualizada
     */
    @Transactional
    public Bloque actualizarBloque(String id, BloqueRequestDto dto) {
        Bloque b = bloqueRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Bloque no encontrado: " + id));
        aplicarDatosBloque(b, dto);
        return bloqueRepo.save(b);
    }

    /**
     * Desactiva (soft-delete) un bloque de texto.
     *
     * @param id id del bloque
     * @throws ar.mirbla.cotizador.shared.exception.ConflictException si está referenciado por plantillas
     */
    @Transactional
    public void eliminarBloque(String id) {
        Bloque b = bloqueRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Bloque no encontrado: " + id));
        if (bloqueRepo.esUsadoPorPlantillas(id)) {
            throw new ConflictException("El texto está en uso en productos: quitalo de cada producto antes de eliminarlo.");
        }
        b.setActivo(false);
        bloqueRepo.save(b);
    }

    // ── VarianteBloque ───────────────────────────────────────────────────────

    /**
     * Agrega una variante condicional a un bloque.
     * Valida que {@code condicion} sea JSON válido antes de persistir.
     *
     * @param bloqueId id del bloque propietario
     * @param dto      datos de la variante
     * @return entidad persistida
     * @throws IllegalArgumentException si {@code condicion} no es JSON válido
     */
    @Transactional
    public VarianteBloque crearVariante(String bloqueId, VarianteBloqueRequestDto dto) {
        bloqueRepo.findById(bloqueId)
                .orElseThrow(() -> new NoSuchElementException("Bloque no encontrado: " + bloqueId));
        validarJsonCondicion(dto.condicion());
        VarianteBloque v = new VarianteBloque();
        v.setBloqueId(bloqueId);
        aplicarDatosVariante(v, dto);
        return varianteRepo.save(v);
    }

    /**
     * Actualiza el contenido y la condición de una variante de bloque.
     *
     * @param id  id de la variante
     * @param dto nuevos datos
     * @return entidad actualizada
     * @throws IllegalArgumentException si {@code condicion} no es JSON válido
     */
    @Transactional
    public VarianteBloque actualizarVariante(Integer id, VarianteBloqueRequestDto dto) {
        VarianteBloque v = varianteRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("VarianteBloque no encontrada: " + id));
        validarJsonCondicion(dto.condicion());
        aplicarDatosVariante(v, dto);
        return varianteRepo.save(v);
    }

    /**
     * Elimina físicamente una variante de bloque.
     *
     * @param id id de la variante
     */
    @Transactional
    public void eliminarVariante(Integer id) {
        VarianteBloque v = varianteRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("VarianteBloque no encontrada: " + id));
        varianteRepo.delete(v);
    }

    // ── PlantillaSistema ─────────────────────────────────────────────────────

    /**
     * Crea una plantilla de sistema.
     *
     * @param dto datos de la plantilla
     * @return entidad persistida
     */
    @Transactional
    public PlantillaSistema crearPlantilla(PlantillaRequestDto dto) {
        PlantillaSistema p = plantillaRepo.findById(dto.id()).orElseGet(PlantillaSistema::new);
        if (p.getId() != null && p.isActivo()) {
            throw new ConflictException("Ya existe el producto «" + p.getNombre() + "» con el código " + dto.id() + ".");
        }
        aplicarDatosPlantilla(p, dto);
        p.setActivo(true);
        return plantillaRepo.save(p);
    }

    /**
     * Actualiza los datos de una plantilla de sistema.
     *
     * @param id  id de la plantilla
     * @param dto nuevos datos
     * @return entidad actualizada
     */
    @Transactional
    public PlantillaSistema actualizarPlantilla(String id, PlantillaRequestDto dto) {
        PlantillaSistema p = plantillaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("PlantillaSistema no encontrada: " + id));
        aplicarDatosPlantilla(p, dto);
        return plantillaRepo.save(p);
    }

    /**
     * Desactiva (soft-delete) una plantilla de sistema.
     *
     * @param id id de la plantilla
     * @throws ar.mirbla.cotizador.shared.exception.ConflictException si tiene ítems activos en cotizaciones
     */
    @Transactional
    public void eliminarPlantilla(String id) {
        PlantillaSistema p = plantillaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("PlantillaSistema no encontrada: " + id));
        if (plantillaRepo.tieneItemsActivos(id)) {
            throw new ConflictException("El producto está en cotizaciones existentes y no puede eliminarse.");
        }
        p.setActivo(false);
        plantillaRepo.save(p);
    }

    // ── Relaciones plantilla ─────────────────────────────────────────────────

    /** @deprecated Usar agregarNodoAPlantilla */
    @Transactional
    public void agregarFamiliaAPlantilla(String plantillaId, String familiaId) {
        agregarNodoAPlantilla(plantillaId, familiaId);
    }

    /** @deprecated Usar quitarNodoAPlantilla */
    @Transactional
    public void quitarFamiliaAPlantilla(String plantillaId, String familiaId) {
        quitarNodoAPlantilla(plantillaId, familiaId);
    }

    /**
     * Asocia un eje de variación a una plantilla de sistema.
     *
     * @param plantillaId id de la plantilla
     * @param dto         datos de la relación (ejeId, defaultValorId, orden)
     */
    @Transactional
    public void agregarEjeAPlantilla(String plantillaId, PlantillaRelacionRequestDto dto) {
        plantillaRepo.findById(plantillaId)
                .orElseThrow(() -> new NoSuchElementException("PlantillaSistema no encontrada: " + plantillaId));
        PlantillaEje pe = new PlantillaEje();
        pe.setPlantillaId(plantillaId);
        pe.setEjeId(dto.ejeId());
        pe.setDefaultValorId(dto.defaultValorId());
        pe.setOrden(dto.orden() > 0 ? dto.orden()
                : alFinal(plantillaEjeRepo.findByPlantillaIdOrderByOrden(plantillaId).stream().map(PlantillaEje::getOrden)));
        plantillaEjeRepo.save(pe);
    }

    /**
     * Quita la asociación entre un eje y una plantilla de sistema.
     *
     * @param plantillaId id de la plantilla
     * @param ejeId       id del eje
     */
    @Transactional
    public void quitarEjeAPlantilla(String plantillaId, String ejeId) {
        plantillaEjeRepo.deleteById(new PlantillaEjeId(plantillaId, ejeId));
    }

    /**
     * Asocia un bloque de texto a una plantilla de sistema.
     *
     * @param plantillaId id de la plantilla
     * @param dto         datos de la relación (bloqueId, orden, incluidoDefault)
     */
    @Transactional
    public void agregarBloqueAPlantilla(String plantillaId, PlantillaRelacionRequestDto dto) {
        plantillaRepo.findById(plantillaId)
                .orElseThrow(() -> new NoSuchElementException("PlantillaSistema no encontrada: " + plantillaId));
        PlantillaBloque pb = new PlantillaBloque();
        pb.setPlantillaId(plantillaId);
        pb.setBloqueId(dto.bloqueId());
        pb.setOrden(dto.orden() > 0 ? dto.orden()
                : alFinal(plantillaBloqueRepo.findByPlantillaIdOrderByOrden(plantillaId).stream().map(PlantillaBloque::getOrden)));
        pb.setIncluidoDefault(dto.incluidoDefault());
        plantillaBloqueRepo.save(pb);
    }

    /**
     * Quita la asociación entre un bloque y una plantilla de sistema.
     *
     * @param plantillaId id de la plantilla
     * @param bloqueId    id del bloque
     */
    @Transactional
    public void quitarBloqueAPlantilla(String plantillaId, String bloqueId) {
        plantillaBloqueRepo.deleteById(new PlantillaBloqueId(plantillaId, bloqueId));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void validarJsonCondicion(String condicion) {
        try {
            if (!objectMapper.readTree(condicion).isObject()) {
                throw new IllegalArgumentException("La condición tiene que ser un objeto {\"opción\": \"valor\"}.");
            }
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("La condición no es JSON válido: " + e.getOriginalMessage());
        }
    }

    private static short alFinal(java.util.stream.Stream<Short> ordenes) {
        return (short) (ordenes.mapToInt(Short::intValue).max().orElse(0) + 1);
    }

    private static String slugDe(String nombre) {
        return java.text.Normalizer.normalize(nombre, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }


    private void aplicarDatosEje(Eje e, EjeRequestDto dto) {
        e.setId(dto.id());
        e.setNombre(dto.nombre());
        e.setDescripcion(dto.descripcion());
        e.setRequerido(dto.requerido());
        e.setPosicionNomenclador(dto.posicionNomenclador());
        e.setValorDefaultId(dto.valorDefaultId());
    }

    private void aplicarDatosValorEje(ValorEje v, ValorEjeRequestDto dto) {
        v.setEtiqueta(dto.etiqueta());
        v.setCodigoCorto(dto.codigoCorto());
        v.setTextoComercial(dto.textoComercial());
        v.setTextoDraft(dto.textoDraft());
        v.setSubCodigo(dto.subCodigo());
        v.setCondicion(dto.condicion() != null ? dto.condicion() : new java.util.HashMap<>());
        v.setOrden(dto.orden());
    }

    private void aplicarDatosBloque(Bloque b, BloqueRequestDto dto) {
        b.setId(dto.id());
        b.setTitulo(dto.titulo());
        if (dto.tipoBloque() != null) {
            if (!TIPOS_DE_BLOQUE.contains(dto.tipoBloque())) {
                throw new IllegalArgumentException("Tipo de texto inválido: " + dto.tipoBloque());
            }
            b.setTipoBloque(dto.tipoBloque());
        }
        b.setEspecial(dto.especial());
        b.setOrdenSugerido(dto.ordenSugerido());
    }

    private void aplicarDatosVariante(VarianteBloque v, VarianteBloqueRequestDto dto) {
        // condicion/parrafos/bullets tienen NOT NULL en la DB; si el DTO envía null se mantiene el default Java
        if (dto.condicion() != null) v.setCondicion(dto.condicion());
        if (dto.parrafos()  != null) v.setParrafos(dto.parrafos());
        if (dto.bullets()   != null) v.setBullets(dto.bullets());
        v.setOmitir(dto.omitir());
        v.setFlagAConfirmar(dto.flagAConfirmar());
        v.setFlagNotaImportante(dto.flagNotaImportante());
        v.setFlagDesvio(dto.flagDesvio());
        v.setOrden(dto.orden());
    }

    @Transactional
    public void actualizarParrafosPlantilla(String id, java.util.List<String> parrafos) {
        PlantillaSistema p = plantillaRepo.findById(id)
                .orElseThrow(() -> new java.util.NoSuchElementException("PlantillaSistema no encontrada: " + id));
        try {
            com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
            java.util.Map<String, Object> campos = p.getCamposAdicionales() != null
                    ? om.readValue(p.getCamposAdicionales(), new com.fasterxml.jackson.core.type.TypeReference<java.util.Map<String, Object>>() {})
                    : new java.util.LinkedHashMap<>();
            campos.put("parrafos", parrafos);
            p.setCamposAdicionales(om.writeValueAsString(campos));
        } catch (Exception e) {
            throw new RuntimeException("Error actualizando parrafos de plantilla", e);
        }
        plantillaRepo.save(p);
    }

    private void aplicarDatosPlantilla(PlantillaSistema p, PlantillaRequestDto dto) {
        p.setId(dto.id());
        p.setTipoItemId(dto.tipoItemId());
        p.setNombre(dto.nombre());
        p.setDescripcion(dto.descripcion());
        // La pantalla de Productos solo manda nombre y descripción: lo que no viene se conserva.
        if (dto.requiereBomba() != null) p.setRequiereBomba(dto.requiereBomba());
        if (dto.svgKey() != null) p.setSvgKey(dto.svgKey());
        if (dto.formulaTitulo() != null) p.setFormulaTitulo(dto.formulaTitulo());
        if (dto.formulaCodigoConfig() != null) p.setFormulaCodigoConfig(dto.formulaCodigoConfig());
        if (dto.formulaIntro() != null) p.setFormulaIntro(dto.formulaIntro());
        if (dto.camposAdicionales() != null) p.setCamposAdicionales(dto.camposAdicionales());
        if (dto.soportaEquipos() != null) p.setSoportaEquipos(dto.soportaEquipos());
        if (dto.mandatorio() != null) p.setMandatorio(dto.mandatorio());
    }
}
