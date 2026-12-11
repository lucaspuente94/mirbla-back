package ar.mirbla.cotizador.nomenclador.service;

import ar.mirbla.cotizador.cotizacion.dto.PageDto;
import ar.mirbla.cotizador.nomenclador.dto.CodigoRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.HistorialDto;
import ar.mirbla.cotizador.nomenclador.dto.ListaSubRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.CodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.ListaSubDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.PosicionDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.SubcodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.PosicionRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaRequestDto;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorCodigo;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorHistorial;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorListaSub;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorPosicion;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorRegla;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorSubcodigo;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorCodigoRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorHistorialRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorListaSubRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorPosicionRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorReglaRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorSubcodigoRepository;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/** Altas y ediciones del nomenclador. Cada cambio queda en {@code nomenclador_historial}. */
@Service
@Transactional
public class NomencladorAdminService {

    private final NomencladorPosicionRepository posicionRepo;
    private final NomencladorCodigoRepository codigoRepo;
    private final NomencladorListaSubRepository listaRepo;
    private final NomencladorSubcodigoRepository subcodigoRepo;
    private final NomencladorReglaRepository reglaRepo;
    private final NomencladorHistorialRepository historialRepo;
    private final ObjectMapper objectMapper;

    public NomencladorAdminService(
            NomencladorPosicionRepository posicionRepo,
            NomencladorCodigoRepository codigoRepo,
            NomencladorListaSubRepository listaRepo,
            NomencladorSubcodigoRepository subcodigoRepo,
            NomencladorReglaRepository reglaRepo,
            NomencladorHistorialRepository historialRepo,
            ObjectMapper objectMapper
    ) {
        this.posicionRepo = posicionRepo;
        this.codigoRepo = codigoRepo;
        this.listaRepo = listaRepo;
        this.subcodigoRepo = subcodigoRepo;
        this.reglaRepo = reglaRepo;
        this.historialRepo = historialRepo;
        this.objectMapper = objectMapper;
    }

    public PosicionDto crearPosicion(PosicionRequestDto dto, String usuario) {
        int numero = posicionRepo.findAll().stream().mapToInt(NomencladorPosicion::getNumero).max().orElse(0) + 1;
        NomencladorPosicion nueva = new NomencladorPosicion();
        nueva.setId("P" + numero);
        nueva.setNumero((short) numero);
        nueva.setNombreClave("posicion" + numero);
        nueva.setEtiqueta(dto.etiqueta().trim());
        nueva.setSeleccion(dto.seleccion());
        nueva.setOrden((short) numero);
        nueva.setActivo(dto.activo());
        nueva.setObligatorio(dto.obligatorio());
        posicionRepo.save(nueva);
        registrar("posicion", nueva.getId(), "alta", null, json(nueva), usuario);
        return new PosicionDto(nueva.getId(), nueva.getNumero(), nueva.getNombreClave(), nueva.getEtiqueta(),
                nueva.getSeleccion(), nueva.isActivo(), nueva.isObligatorio(), List.of());
    }

    public void actualizarPosicion(String id, PosicionRequestDto dto, String usuario) {
        NomencladorPosicion posicion = posicion(id);
        String antes = json(posicion);
        if (posicion.isActivo() && !dto.activo() && reglaRepo.findAll().stream().anyMatch(r -> r.getPosicionId().equals(id))) {
            throw new ConflictException("Hay reglas que dependen de la posición " + posicion.getNumero()
                    + ". Cambiá o borrá esas reglas antes de desactivarla.");
        }
        posicion.setEtiqueta(dto.etiqueta().trim());
        posicion.setSeleccion(dto.seleccion());
        posicion.setActivo(dto.activo());
        posicion.setObligatorio(dto.obligatorio());
        posicionRepo.save(posicion);
        registrar("posicion", id, "edicion", antes, json(posicion), usuario);
    }

    /** Borra la posición con sus códigos. Las cotizaciones ya emitidas conservan su texto. */
    public void eliminarPosicion(String id, String usuario) {
        NomencladorPosicion posicion = posicion(id);
        if (SeleccionNomenclador.CLAVE_MODELO_BOMBA.equals(posicion.getNombreClave())) {
            throw new ConflictException("La posición del modelo de bomba forma parte del código y no puede eliminarse.");
        }
        boolean enReglas = reglaRepo.findAll().stream()
                .anyMatch(r -> r.getPosicionId().equals(id) || esODesciendeDe(r.getObjetivo(), id));
        if (enReglas) {
            throw new ConflictException("Hay reglas que usan la posición " + posicion.getNumero()
                    + ". Cambiá o borrá esas reglas primero.");
        }
        codigoRepo.deleteAll(codigoRepo.findByPosicionIdOrderByOrden(id));
        codigoRepo.flush();
        posicionRepo.delete(posicion);
        registrar("posicion", id, "baja", json(posicion), null, usuario);
    }

    public CodigoDto crearCodigo(String posicionId, CodigoRequestDto dto, String usuario) {
        posicion(posicionId);
        String codigo = codigoRequerido(dto);
        String id = NomencladorConsultaService.idHijo(posicionId, codigo);
        if (codigoRepo.existsById(id)) {
            throw new ConflictException("Ya existe el código " + codigo + " en la posición " + posicionId);
        }
        NomencladorCodigo nuevo = new NomencladorCodigo();
        nuevo.setId(id);
        nuevo.setPosicionId(posicionId);
        nuevo.setCodigo(codigo);
        nuevo.setOrden(alFinal(codigoRepo.findByPosicionIdOrderByOrden(posicionId).stream().map(NomencladorCodigo::getOrden)));
        aplicar(nuevo, dto);
        codigoRepo.save(nuevo);
        registrar("codigo", id, "alta", null, json(nuevo), usuario);
        return NomencladorConsultaService.toCodigoDto(nuevo);
    }

    public CodigoDto actualizarCodigo(String id, CodigoRequestDto dto, String usuario) {
        NomencladorCodigo codigo = codigoRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Código no encontrado: " + id));
        String antes = json(codigo);
        if (cambiaElCodigo(dto, codigo.getCodigo())) {
            codigo = renombrado(codigo, codigoRequerido(dto));
        }
        exigirReglasVigentes(codigo, dto);
        aplicar(codigo, dto);
        codigoRepo.save(codigo);
        registrar("codigo", codigo.getId(), "edicion", antes, json(codigo), usuario);
        return NomencladorConsultaService.toCodigoDto(codigo);
    }

    public void eliminarCodigo(String id, String usuario) {
        NomencladorCodigo codigo = codigoRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Código no encontrado: " + id));
        exigirSinReglas(codigo);
        codigoRepo.delete(codigo);
        registrar("codigo", id, "baja", json(codigo), null, usuario);
    }

    public void reordenarCodigos(String posicionId, List<String> idsEnOrden, String usuario) {
        List<NomencladorCodigo> codigos = codigoRepo.findByPosicionIdOrderByOrden(posicionId);
        reordenar(codigos, idsEnOrden, NomencladorCodigo::getId, NomencladorCodigo::setOrden);
        codigoRepo.saveAll(codigos);
        registrar("posicion", posicionId, "reorden", null, json(idsEnOrden), usuario);
    }

    public ListaSubDto crearLista(ListaSubRequestDto dto, String usuario) {
        String nombre = dto.nombre().trim();
        if (listaRepo.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictException("Ya existe una lista de sub-códigos llamada " + nombre);
        }
        NomencladorListaSub lista = new NomencladorListaSub();
        lista.setNombre(nombre);
        listaRepo.save(lista);
        registrar("lista", String.valueOf(lista.getId()), "alta", null, json(lista), usuario);
        return new ListaSubDto(lista.getId(), lista.getNombre(), List.of());
    }

    public void renombrarLista(Integer id, ListaSubRequestDto dto, String usuario) {
        NomencladorListaSub lista = lista(id);
        String antes = json(lista);
        String nombre = dto.nombre().trim();
        if (!nombre.equalsIgnoreCase(lista.getNombre()) && listaRepo.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictException("Ya existe una lista de sub-códigos llamada " + nombre);
        }
        lista.setNombre(nombre);
        listaRepo.save(lista);
        registrar("lista", String.valueOf(id), "edicion", antes, json(lista), usuario);
    }

    public void eliminarLista(Integer id, String usuario) {
        NomencladorListaSub lista = lista(id);
        List<NomencladorCodigo> usos = codigoRepo.findByListaSubId(id);
        if (!usos.isEmpty()) {
            throw new ConflictException("La lista " + lista.getNombre() + " la usan los códigos "
                    + usos.stream().map(NomencladorCodigo::getCodigo).collect(Collectors.joining(", "))
                    + ". Quitásela a esos códigos primero.");
        }
        subcodigoRepo.deleteAll(subcodigoRepo.findByListaIdOrderByOrden(id));
        subcodigoRepo.flush();
        listaRepo.delete(lista);
        registrar("lista", String.valueOf(id), "baja", json(lista), null, usuario);
    }

    public SubcodigoDto crearSubcodigo(Integer listaId, CodigoRequestDto dto, String usuario) {
        lista(listaId);
        String codigo = codigoRequerido(dto);
        if (subcodigoRepo.existsByListaIdAndCodigoIgnoreCase(listaId, codigo)) {
            throw new ConflictException("Ya existe el sub-código " + codigo + " en la lista");
        }
        NomencladorSubcodigo nuevo = new NomencladorSubcodigo();
        nuevo.setListaId(listaId);
        nuevo.setCodigo(codigo);
        nuevo.setOrden(alFinal(subcodigoRepo.findByListaIdOrderByOrden(listaId).stream().map(NomencladorSubcodigo::getOrden)));
        aplicar(nuevo, dto);
        subcodigoRepo.save(nuevo);
        registrar("subcodigo", String.valueOf(nuevo.getId()), "alta", null, json(nuevo), usuario);
        return NomencladorConsultaService.toSubcodigoDto(nuevo);
    }

    public SubcodigoDto actualizarSubcodigo(Integer id, CodigoRequestDto dto, String usuario) {
        NomencladorSubcodigo subcodigo = subcodigoRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Sub-código no encontrado: " + id));
        String antes = json(subcodigo);
        if (cambiaElCodigo(dto, subcodigo.getCodigo())) {
            String nuevo = codigoRequerido(dto);
            exigirSinReglas(subcodigo);
            if (subcodigoRepo.existsByListaIdAndCodigoIgnoreCase(subcodigo.getListaId(), nuevo)) {
                throw new ConflictException("Ya existe el sub-código " + nuevo + " en la lista");
            }
            subcodigo.setCodigo(nuevo);
        }
        if (subcodigo.isActivo() && !dto.activo()) {
            exigirSinReglas(subcodigo);
        }
        aplicar(subcodigo, dto);
        subcodigoRepo.save(subcodigo);
        registrar("subcodigo", String.valueOf(id), "edicion", antes, json(subcodigo), usuario);
        return NomencladorConsultaService.toSubcodigoDto(subcodigo);
    }

    public void eliminarSubcodigo(Integer id, String usuario) {
        NomencladorSubcodigo subcodigo = subcodigoRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Sub-código no encontrado: " + id));
        exigirSinReglas(subcodigo);
        subcodigoRepo.delete(subcodigo);
        registrar("subcodigo", String.valueOf(id), "baja", json(subcodigo), null, usuario);
    }

    public void reordenarSubcodigos(Integer listaId, List<Integer> idsEnOrden, String usuario) {
        List<NomencladorSubcodigo> subcodigos = subcodigoRepo.findByListaIdOrderByOrden(listaId);
        reordenar(subcodigos, idsEnOrden, NomencladorSubcodigo::getId, NomencladorSubcodigo::setOrden);
        subcodigoRepo.saveAll(subcodigos);
        registrar("lista", String.valueOf(listaId), "reorden", null, json(idsEnOrden), usuario);
    }

    public ReglaDto crearRegla(ReglaRequestDto dto, String usuario) {
        NomencladorRegla regla = new NomencladorRegla();
        aplicar(regla, dto);
        reglaRepo.save(regla);
        registrar("regla", String.valueOf(regla.getId()), "alta", null, json(regla), usuario);
        return toReglaDto(regla);
    }

    public ReglaDto actualizarRegla(Integer id, ReglaRequestDto dto, String usuario) {
        NomencladorRegla regla = regla(id);
        String antes = json(regla);
        aplicar(regla, dto);
        reglaRepo.save(regla);
        registrar("regla", String.valueOf(id), "edicion", antes, json(regla), usuario);
        return toReglaDto(regla);
    }

    public void eliminarRegla(Integer id, String usuario) {
        NomencladorRegla regla = regla(id);
        reglaRepo.delete(regla);
        registrar("regla", String.valueOf(id), "baja", json(regla), null, usuario);
    }

    @Transactional(readOnly = true)
    public PageDto<HistorialDto> historial(Pageable pageable) {
        Page<HistorialDto> pagina = historialRepo.findAllByOrderByFechaDesc(pageable)
                .map(h -> new HistorialDto(h.getId(), h.getEntidad(), h.getEntidadId(), h.getAccion(),
                        h.getAntes(), h.getDespues(), h.getUsuario(), h.getFecha()));
        return new PageDto<>(pagina.getContent(), pagina.getTotalElements(), pagina.getTotalPages(),
                pagina.getNumber(), pagina.getSize());
    }

    private void aplicar(NomencladorCodigo codigo, CodigoRequestDto dto) {
        if (dto.listaSubId() != null) {
            lista(dto.listaSubId());
        }
        codigo.setDescripcionCorta(dto.descripcionCorta().trim());
        codigo.setDescripcionComercial(dto.descripcionComercial());
        codigo.setValorNumerico(dto.valorNumerico());
        codigo.setListaSubId(dto.listaSubId());
        codigo.setActivo(dto.activo());
    }

    private void aplicar(NomencladorSubcodigo subcodigo, CodigoRequestDto dto) {
        subcodigo.setDescripcionCorta(dto.descripcionCorta().trim());
        subcodigo.setDescripcionComercial(dto.descripcionComercial());
        subcodigo.setValorNumerico(dto.valorNumerico());
        subcodigo.setActivo(dto.activo());
    }

    private void aplicar(NomencladorRegla regla, ReglaRequestDto dto) {
        posicion(dto.posicionId());
        String objetivo = dto.objetivo().trim();
        String[] tramos = objetivo.split("\\.");
        posicion(tramos[0]);
        if (tramos[0].equals(dto.posicionId())) {
            throw new IllegalArgumentException("La regla no puede depender de la misma posición a la que aplica.");
        }
        if (tramos.length > 1 && !codigoRepo.existsById(tramos[0] + "." + tramos[1])) {
            throw new IllegalArgumentException("El código al que aplica la regla no existe: " + objetivo);
        }
        dto.codigos().forEach(c -> {
            if (!codigoRepo.existsById(NomencladorConsultaService.idHijo(dto.posicionId(), c.split("\\.")[0]))) {
                throw new IllegalArgumentException("El código " + c + " no existe en la posición de la que depende la regla.");
            }
        });
        regla.setObjetivo(objetivo);
        regla.setTipo(dto.tipo());
        regla.setPosicionId(dto.posicionId());
        regla.setCodigos(dto.codigos());
        regla.setNota(dto.nota());
    }

    private <T, K> void reordenar(List<T> filas, List<K> idsEnOrden,
                                  java.util.function.Function<T, K> id, BiConsumer<T, Short> setOrden) {
        if (idsEnOrden.size() != filas.size() || !filas.stream().map(id).allMatch(idsEnOrden::contains)) {
            throw new IllegalArgumentException("El orden enviado no coincide con las filas existentes");
        }
        filas.forEach(fila -> setOrden.accept(fila, (short) idsEnOrden.indexOf(id.apply(fila))));
    }

    private boolean cambiaElCodigo(CodigoRequestDto dto, String actual) {
        return dto.codigo() != null && !dto.codigo().isBlank() && !codigoRequerido(dto).equals(actual);
    }

    /** El id del código se arma con su texto, así que renombrar es reemplazar la fila. */
    private NomencladorCodigo renombrado(NomencladorCodigo actual, String nuevoCodigo) {
        exigirSinReglas(actual);
        String nuevoId = NomencladorConsultaService.idHijo(actual.getPosicionId(), nuevoCodigo);
        if (codigoRepo.existsById(nuevoId)) {
            throw new ConflictException("Ya existe el código " + nuevoCodigo + " en la posición " + actual.getPosicionId());
        }
        NomencladorCodigo nuevo = new NomencladorCodigo();
        nuevo.setId(nuevoId);
        nuevo.setPosicionId(actual.getPosicionId());
        nuevo.setCodigo(nuevoCodigo);
        nuevo.setOrden(actual.getOrden());
        codigoRepo.delete(actual);
        return nuevo;
    }

    private void exigirSinReglas(NomencladorCodigo codigo) {
        boolean usado = reglaRepo.findAll().stream().anyMatch(r ->
                esODesciendeDe(r.getObjetivo(), codigo.getId())
                        || r.getPosicionId().equals(codigo.getPosicionId())
                        && r.getCodigos().stream().anyMatch(c -> esODesciendeDe(c, codigo.getCodigo())));
        if (usado) {
            throw new ConflictException("Hay una regla que usa el código " + codigo.getCodigo()
                    + ". Cambiá o borrá esa regla primero.");
        }
    }

    /** Quitar la lista de sub-códigos o desactivar el código dejaría reglas apuntando a algo que ya no se puede elegir. */
    private void exigirReglasVigentes(NomencladorCodigo codigo, CodigoRequestDto dto) {
        boolean pierdeSubcodigos = codigo.getListaSubId() != null && !codigo.getListaSubId().equals(dto.listaSubId());
        boolean seDesactiva = codigo.isActivo() && !dto.activo();
        boolean colgada = reglaRepo.findAll().stream().anyMatch(r -> {
            boolean esCondicion = r.getPosicionId().equals(codigo.getPosicionId());
            boolean sobreSubcodigo = r.getObjetivo().startsWith(codigo.getId() + ".")
                    || esCondicion && r.getCodigos().stream().anyMatch(c -> c.startsWith(codigo.getCodigo() + "."));
            boolean sobreElCodigo = esCondicion
                    && r.getCodigos().stream().anyMatch(c -> esODesciendeDe(c, codigo.getCodigo()));
            return pierdeSubcodigos && sobreSubcodigo || seDesactiva && sobreElCodigo;
        });
        if (colgada) {
            throw new ConflictException("Hay una regla que depende del código " + codigo.getCodigo()
                    + ". Cambiá o borrá esa regla primero.");
        }
    }

    private static short alFinal(java.util.stream.Stream<Short> ordenes) {
        return (short) (ordenes.mapToInt(Short::intValue).max().orElse(-1) + 1);
    }

    private void exigirSinReglas(NomencladorSubcodigo subcodigo) {
        List<NomencladorCodigo> padres = codigoRepo.findByListaSubId(subcodigo.getListaId());
        boolean usado = reglaRepo.findAll().stream().anyMatch(r -> padres.stream().anyMatch(padre ->
                r.getObjetivo().equals(NomencladorConsultaService.idHijo(padre.getId(), subcodigo.getCodigo()))
                        || r.getPosicionId().equals(padre.getPosicionId())
                        && r.getCodigos().contains(padre.getCodigo() + "." + subcodigo.getCodigo())));
        if (usado) {
            throw new ConflictException("Hay una regla que usa el sub-código " + subcodigo.getCodigo()
                    + ". Cambiá o borrá esa regla primero.");
        }
    }

    private static boolean esODesciendeDe(String referencia, String base) {
        return referencia.equals(base) || referencia.startsWith(base + ".");
    }

    private String codigoRequerido(CodigoRequestDto dto) {
        if (dto.codigo() == null || dto.codigo().isBlank()) {
            throw new IllegalArgumentException("codigo: es obligatorio");
        }
        return dto.codigo().trim().toUpperCase();
    }

    private NomencladorPosicion posicion(String id) {
        return posicionRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Posición no encontrada: " + id));
    }

    private NomencladorListaSub lista(Integer id) {
        return listaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Lista de sub-códigos no encontrada: " + id));
    }

    private NomencladorRegla regla(Integer id) {
        return reglaRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Regla no encontrada: " + id));
    }

    private ReglaDto toReglaDto(NomencladorRegla r) {
        return new ReglaDto(r.getId(), r.getObjetivo(), r.getTipo(), r.getPosicionId(), r.getCodigos(), r.getNota());
    }

    private void registrar(String entidad, String entidadId, String accion,
                           String antes, String despues, String usuario) {
        NomencladorHistorial h = new NomencladorHistorial();
        h.setEntidad(entidad);
        h.setEntidadId(entidadId);
        h.setAccion(accion);
        h.setAntes(antes);
        h.setDespues(despues);
        h.setUsuario(usuario);
        historialRepo.save(h);
    }

    private String json(Object valor) {
        return objectMapper.valueToTree(valor).toString();
    }
}
