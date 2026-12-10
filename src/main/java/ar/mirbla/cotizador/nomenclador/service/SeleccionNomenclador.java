package ar.mirbla.cotizador.nomenclador.service;

import ar.mirbla.cotizador.catalogo.dto.OpcionSistemaDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaDto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Lee lo elegido en un ítem contra un árbol del nomenclador: código BT.0001, textos de la oferta y reglas. */
public class SeleccionNomenclador {

    public static final String CLAVE_MODELO_BOMBA = "modeloBomba";

    private static final String SELECCION_MULTIPLE = "multiple";
    private static final String REGLA_SOLO_SI = "solo_si";

    private final List<OpcionSistemaDto> posiciones;
    private final List<ReglaDto> reglas;
    private final Map<String, OpcionSistemaDto> porId = new HashMap<>();

    public SeleccionNomenclador(List<OpcionSistemaDto> posiciones) {
        this(posiciones, List.of());
    }

    public SeleccionNomenclador(List<OpcionSistemaDto> posiciones, List<ReglaDto> reglas) {
        this.posiciones = posiciones;
        this.reglas = reglas;
        posiciones.forEach(this::indexar);
    }

    public List<OpcionSistemaDto> posiciones() {
        return posiciones;
    }

    /** Ids elegidos en una posición; las de selección múltiple llegan separados por coma. */
    public List<OpcionSistemaDto> elegidas(String valor) {
        return ids(valor).map(porId::get).filter(Objects::nonNull).toList();
    }

    public OpcionSistemaDto codigoPadre(OpcionSistemaDto opcion) {
        return opcion.nivel() == 3 ? porId.get(opcion.padreId()) : opcion;
    }

    /**
     * Código de nomenclador como lo arma el BT.0001: una posición por tramo, código y
     * sub-código pegados ({@code SQS IQE1.2DC175 M2TS6 A FL100 ... VR BC}).
     */
    public String codigo(Map<String, String> opciones, String tramoBomba) {
        return posiciones.stream()
                .map(posicion -> CLAVE_MODELO_BOMBA.equals(posicion.nombreClave())
                        ? tramoBomba
                        : elegidas(opciones.get(posicion.nombreClave())).stream()
                                .map(o -> { OpcionSistemaDto p = codigoPadre(o); return o.nivel() == 3 && p != null ? p.codigo() + o.codigo() : o.codigo(); })
                                .collect(Collectors.joining(" ")))
                .filter(tramo -> !tramo.isBlank())
                .collect(Collectors.joining(" "));
    }

    /** Descripciones comerciales de lo elegido en la posición: la del código y, si hay, la del sub-código. */
    public List<String> textos(OpcionSistemaDto posicion, Map<String, String> opciones) {
        return elegidas(opciones.get(posicion.nombreClave())).stream()
                .flatMap(o -> { OpcionSistemaDto p = codigoPadre(o); return o.nivel() == 3 && p != null ? Stream.of(p, o) : Stream.of(o); })
                .map(OpcionSistemaDto::textoPdf)
                .filter(texto -> texto != null && !texto.isBlank())
                .toList();
    }

    /** Lo elegido que una regla deja fuera, con el motivo de la regla. */
    public List<String> reglasIncumplidas(Map<String, String> opciones) {
        List<String> incumplidas = new ArrayList<>();
        for (OpcionSistemaDto posicion : posiciones) {
            for (OpcionSistemaDto elegida : elegidas(opciones.get(posicion.nombreClave()))) {
                reglaQueExcluye(elegida, opciones).ifPresent(regla -> incumplidas.add(
                        "%s: %s no aplica (%s)".formatted(posicion.etiqueta(), codigoCompleto(elegida), regla.nota())));
            }
        }
        return incumplidas;
    }

    /** Reglas incumplidas, selecciones que ya no están en el nomenclador y posiciones de selección única sin elegir. */
    public List<String> avisos(Map<String, String> opciones) {
        List<String> avisos = new ArrayList<>(reglasIncumplidas(opciones));
        List<String> sinElegir = new ArrayList<>();
        for (OpcionSistemaDto posicion : posiciones) {
            String valor = opciones.get(posicion.nombreClave());
            ids(valor).filter(id -> !porId.containsKey(id)).forEach(id -> avisos.add(
                    "%s: la opción %s ya no existe en el catálogo".formatted(posicion.etiqueta(), id)));
            if (esperaEleccion(posicion, opciones) && elegidas(valor).isEmpty()) sinElegir.add(posicion.etiqueta());
        }
        if (!sinElegir.isEmpty()) avisos.add("Sin elegir: " + String.join(", ", sinElegir));
        return avisos;
    }

    private boolean esperaEleccion(OpcionSistemaDto posicion, Map<String, String> opciones) {
        return !SELECCION_MULTIPLE.equals(posicion.seleccion())
                && !CLAVE_MODELO_BOMBA.equals(posicion.nombreClave())
                && posicion.hijos() != null && !posicion.hijos().isEmpty()
                && reglaQueExcluye(posicion, opciones).isEmpty();
    }

    private Optional<ReglaDto> reglaQueExcluye(OpcionSistemaDto nodo, Map<String, String> opciones) {
        Set<String> cadena = new HashSet<>();
        for (OpcionSistemaDto n = nodo; n != null; n = n.padreId() == null ? null : porId.get(n.padreId())) {
            cadena.add(n.id());
        }
        return reglas.stream()
                .filter(regla -> cadena.contains(regla.objetivo()) && !cumple(regla, opciones))
                .findFirst();
    }

    private boolean cumple(ReglaDto regla, Map<String, String> opciones) {
        OpcionSistemaDto posicion = porId.get(regla.posicionId());
        List<String> elegidos = posicion == null ? List.of()
                : elegidas(opciones.get(posicion.nombreClave())).stream()
                        .flatMap(o -> { OpcionSistemaDto p = codigoPadre(o); return o.nivel() == 3 && p != null ? Stream.of(p.codigo(), codigoCompleto(o)) : Stream.of(o.codigo()); })
                        .toList();
        List<String> codigos = regla.codigos() == null ? List.of() : regla.codigos();
        boolean coincide = codigos.isEmpty() ? !elegidos.isEmpty() : codigos.stream().anyMatch(elegidos::contains);
        return REGLA_SOLO_SI.equals(regla.tipo()) == coincide;
    }

    private String codigoCompleto(OpcionSistemaDto opcion) {
        OpcionSistemaDto p = codigoPadre(opcion);
        return opcion.nivel() == 3 && p != null ? p.codigo() + "." + opcion.codigo() : opcion.codigo();
    }

    private static Stream<String> ids(String valor) {
        if (valor == null || valor.isBlank()) return Stream.empty();
        return Arrays.stream(valor.split(",")).map(String::trim).filter(id -> !id.isEmpty());
    }

    private void indexar(OpcionSistemaDto nodo) {
        porId.put(nodo.id(), nodo);
        if (nodo.hijos() != null) nodo.hijos().forEach(this::indexar);
    }
}
