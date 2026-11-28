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

    private final TipoItemRepository tipoItemRepo;
    private final FamiliaBombaRepository familiaRepo;
    private final ModeloBombaRepository modeloRepo;
    private final TablaDesempenoRepository tablaRepo;
    private final EjeRepository ejeRepo;
    private final ValorEjeRepository valorEjeRepo;
    private final BloqueRepository bloqueRepo;
    private final VarianteBloqueRepository varianteRepo;
    private final PlantillaSistemaRepository plantillaRepo;
    private final PlantillaFamiliaRepository plantillaFamiliaRepo;
    private final PlantillaEjeRepository plantillaEjeRepo;
    private final PlantillaBloqueRepository plantillaBloqueRepo;
    private final ObjectMapper objectMapper;

    public AdminCatalogoService(
            TipoItemRepository tipoItemRepo,
            FamiliaBombaRepository familiaRepo,
            ModeloBombaRepository modeloRepo,
            TablaDesempenoRepository tablaRepo,
            EjeRepository ejeRepo,
            ValorEjeRepository valorEjeRepo,
            BloqueRepository bloqueRepo,
            VarianteBloqueRepository varianteRepo,
            PlantillaSistemaRepository plantillaRepo,
            PlantillaFamiliaRepository plantillaFamiliaRepo,
            PlantillaEjeRepository plantillaEjeRepo,
            PlantillaBloqueRepository plantillaBloqueRepo,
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
        this.plantillaFamiliaRepo = plantillaFamiliaRepo;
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
            throw new ConflictException("El tipo de ítem tiene plantillas activas y no puede eliminarse");
        }
        t.setActivo(false);
        tipoItemRepo.save(t);
    }

    // ── FamiliaBomba ─────────────────────────────────────────────────────────

    /**
     * Crea una nueva familia de bomba.
     *
     * @param dto datos de la familia
     * @return entidad persistida
     */
    @Transactional
    public FamiliaBomba crearFamilia(FamiliaBombaRequestDto dto) {
        FamiliaBomba f = new FamiliaBomba();
        aplicarDatosFamilia(f, dto);
        return familiaRepo.save(f);
    }

    /**
     * Actualiza los datos de una familia de bomba existente.
     *
     * @param id  id de la familia
     * @param dto nuevos datos
     * @return entidad actualizada
     * @throws java.util.NoSuchElementException si la familia no existe
     */
    @Transactional
    public FamiliaBomba actualizarFamilia(String id, FamiliaBombaRequestDto dto) {
        FamiliaBomba f = familiaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("FamiliaBomba no encontrada: " + id));
        aplicarDatosFamilia(f, dto);
        return familiaRepo.save(f);
    }

    /**
     * Desactiva (soft-delete) una familia de bomba.
     *
     * @param id id de la familia
     * @throws ar.mirbla.cotizador.shared.exception.ConflictException si tiene modelos activos
     */
    @Transactional
    public void eliminarFamilia(String id) {
        FamiliaBomba f = familiaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("FamiliaBomba no encontrada: " + id));
        if (familiaRepo.tieneModelosActivos(id)) {
            throw new ConflictException("La familia tiene modelos activos y no puede eliminarse");
        }
        f.setActivo(false);
        familiaRepo.save(f);
    }

    // ── ModeloBomba ──────────────────────────────────────────────────────────

    /**
     * Crea un nuevo modelo de bomba.
     *
     * @param dto datos del modelo
     * @return entidad persistida
     */
    @Transactional
    public ModeloBomba crearModelo(ModeloBombaRequestDto dto) {
        ModeloBomba m = new ModeloBomba();
        aplicarDatosModelo(m, dto);
        return modeloRepo.save(m);
    }

    /**
     * Actualiza los datos de un modelo de bomba existente.
     *
     * @param id  id del modelo
     * @param dto nuevos datos
     * @return entidad actualizada
     */
    @Transactional
    public ModeloBomba actualizarModelo(String id, ModeloBombaRequestDto dto) {
        ModeloBomba m = modeloRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("ModeloBomba no encontrado: " + id));
        aplicarDatosModelo(m, dto);
        return modeloRepo.save(m);
    }

    /**
     * Desactiva (soft-delete) un modelo de bomba.
     *
     * @param id id del modelo
     * @throws ar.mirbla.cotizador.shared.exception.ConflictException si tiene filas de desempeño
     */
    @Transactional
    public void eliminarModelo(String id) {
        ModeloBomba m = modeloRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("ModeloBomba no encontrado: " + id));
        if (modeloRepo.tieneTablaDesempeno(id)) {
            throw new ConflictException("El modelo tiene datos de desempeño y no puede eliminarse sin borrarlos primero");
        }
        m.setActivo(false);
        modeloRepo.save(m);
    }

    // ── TablaDesempeno ───────────────────────────────────────────────────────

    /**
     * Agrega una fila a la tabla de desempeño de un modelo.
     *
     * @param modeloId id del modelo propietario
     * @param fila     datos de la fila (sin {@code modeloId}, se asigna aquí)
     * @return fila persistida
     */
    @Transactional
    public TablaDesempeno crearFila(String modeloId, TablaDesempeno fila) {
        modeloRepo.findById(modeloId)
                .orElseThrow(() -> new NoSuchElementException("ModeloBomba no encontrado: " + modeloId));
        fila.setModeloId(modeloId);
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
    public TablaDesempeno actualizarFila(Integer filaId, TablaDesempeno datos) {
        TablaDesempeno t = tablaRepo.findById(filaId)
                .orElseThrow(() -> new NoSuchElementException("Fila de desempeño no encontrada: " + filaId));
        t.setGolpesPorMinuto(datos.getGolpesPorMinuto());
        t.setCabezalCodigo(datos.getCabezalCodigo());
        t.setCabezalDescripcion(datos.getCabezalDescripcion());
        t.setCaudalMinLh(datos.getCaudalMinLh());
        t.setCaudalMaxLh(datos.getCaudalMaxLh());
        t.setPresionMaxBar(datos.getPresionMaxBar());
        return tablaRepo.save(t);
    }

    /**
     * Elimina físicamente una fila de la tabla de desempeño.
     *
     * @param filaId id de la fila
     */
    @Transactional
    public void eliminarFila(Integer filaId) {
        TablaDesempeno t = tablaRepo.findById(filaId)
                .orElseThrow(() -> new NoSuchElementException("Fila de desempeño no encontrada: " + filaId));
        tablaRepo.delete(t);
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
        modeloRepo.findById(modeloId)
                .orElseThrow(() -> new NoSuchElementException("ModeloBomba no encontrado: " + modeloId));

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
        Eje e = new Eje();
        aplicarDatosEje(e, dto);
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
        ValorEje v = new ValorEje();
        v.setId(dto.id());
        v.setEjeId(ejeId);
        aplicarDatosValorEje(v, dto);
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
        v.setActivo(false);
        valorEjeRepo.save(v);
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
        Bloque b = new Bloque();
        aplicarDatosBloque(b, dto);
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
            throw new ConflictException("El bloque está referenciado por plantillas y no puede eliminarse");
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
        PlantillaSistema p = new PlantillaSistema();
        aplicarDatosPlantilla(p, dto);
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
            throw new ConflictException("La plantilla tiene ítems activos en cotizaciones y no puede eliminarse");
        }
        p.setActivo(false);
        plantillaRepo.save(p);
    }

    // ── Relaciones plantilla ─────────────────────────────────────────────────

    /**
     * Asocia una familia de bomba a una plantilla de sistema.
     *
     * @param plantillaId id de la plantilla
     * @param familiaId   id de la familia
     */
    @Transactional
    public void agregarFamiliaAPlantilla(String plantillaId, String familiaId) {
        plantillaRepo.findById(plantillaId)
                .orElseThrow(() -> new NoSuchElementException("PlantillaSistema no encontrada: " + plantillaId));
        PlantillaFamilia pf = new PlantillaFamilia();
        pf.setPlantillaId(plantillaId);
        pf.setFamiliaId(familiaId);
        plantillaFamiliaRepo.save(pf);
    }

    /**
     * Quita la asociación entre una familia de bomba y una plantilla de sistema.
     *
     * @param plantillaId id de la plantilla
     * @param familiaId   id de la familia
     */
    @Transactional
    public void quitarFamiliaAPlantilla(String plantillaId, String familiaId) {
        plantillaFamiliaRepo.deleteById(new PlantillaFamiliaId(plantillaId, familiaId));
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
        pe.setOrden(dto.orden());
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
        pb.setOrden(dto.orden());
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
            objectMapper.readTree(condicion);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("La condición no es JSON válido: " + e.getOriginalMessage());
        }
    }

    private void aplicarDatosFamilia(FamiliaBomba f, FamiliaBombaRequestDto dto) {
        f.setId(dto.id());
        if (dto.tipoItemId() != null) f.setTipoItemId(dto.tipoItemId());
        f.setNombre(dto.nombre());
        if (dto.parrafoEstandar() != null) f.setParrafoEstandar(dto.parrafoEstandar());
        if (dto.caracteristicasFijas() != null) f.setCaracteristicasFijas(dto.caracteristicasFijas());
        if (dto.esquemaPintura() != null) f.setEsquemaPintura(dto.esquemaPintura());
        if (dto.motorEstandar() != null) f.setMotorEstandar(dto.motorEstandar());
        if (dto.norma() != null) f.setNorma(dto.norma());
        if (dto.svgKey() != null) f.setSvgKey(dto.svgKey());
    }

    private void aplicarDatosModelo(ModeloBomba m, ModeloBombaRequestDto dto) {
        m.setId(dto.id());
        m.setFamiliaId(dto.familiaId());
        m.setNombre(dto.nombre());
        m.setAltaPresion(dto.altaPresion());
        m.setDimensionesMm(dto.dimensionesMm());
        m.setPesoKg(dto.pesoKg());
        m.setPotenciaMotorKw(dto.potenciaMotorKw());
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
        v.setOrden(dto.orden());
    }

    private void aplicarDatosBloque(Bloque b, BloqueRequestDto dto) {
        b.setId(dto.id());
        b.setTitulo(dto.titulo());
        if (dto.tipoBloque() != null) b.setTipoBloque(dto.tipoBloque());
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

    private void aplicarDatosPlantilla(PlantillaSistema p, PlantillaRequestDto dto) {
        p.setId(dto.id());
        p.setTipoItemId(dto.tipoItemId());
        p.setNombre(dto.nombre());
        p.setDescripcion(dto.descripcion());
        p.setRequiereBomba(dto.requiereBomba());
        p.setSvgKey(dto.svgKey());
        p.setFormulaTitulo(dto.formulaTitulo());
        p.setFormulaCodigoConfig(dto.formulaCodigoConfig());
        p.setFormulaIntro(dto.formulaIntro());
        p.setCamposAdicionales(dto.camposAdicionales());
        p.setSoportaEquipos(dto.soportaEquipos());
    }
}
