package ar.mirbla.cotizador.nomenclador.service;

import ar.mirbla.cotizador.catalogo.dto.OpcionSistemaDto;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Lee lo elegido en un ítem contra un árbol del nomenclador: código BT.0001 y textos de la oferta. */
public class SeleccionNomenclador {

    public static final String CLAVE_MODELO_BOMBA = "modeloBomba";

    private final List<OpcionSistemaDto> posiciones;
    private final Map<String, OpcionSistemaDto> porId = new HashMap<>();

    public SeleccionNomenclador(List<OpcionSistemaDto> posiciones) {
        this.posiciones = posiciones;
        posiciones.forEach(this::indexar);
    }

    public List<OpcionSistemaDto> posiciones() {
        return posiciones;
    }

    /** Ids elegidos en una posición; las de selección múltiple llegan separados por coma. */
    public List<OpcionSistemaDto> elegidas(String valor) {
        if (valor == null || valor.isBlank()) return List.of();
        return Arrays.stream(valor.split(","))
                .map(String::trim)
                .map(porId::get)
                .filter(Objects::nonNull)
                .toList();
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
                                .map(o -> o.nivel() == 3 ? codigoPadre(o).codigo() + o.codigo() : o.codigo())
                                .collect(Collectors.joining(" ")))
                .filter(tramo -> !tramo.isBlank())
                .collect(Collectors.joining(" "));
    }

    /** Descripciones comerciales de lo elegido en la posición: la del código y, si hay, la del sub-código. */
    public List<String> textos(OpcionSistemaDto posicion, Map<String, String> opciones) {
        return elegidas(opciones.get(posicion.nombreClave())).stream()
                .flatMap(o -> o.nivel() == 3 ? Stream.of(codigoPadre(o), o) : Stream.of(o))
                .map(OpcionSistemaDto::textoPdf)
                .filter(texto -> texto != null && !texto.isBlank())
                .toList();
    }

    private void indexar(OpcionSistemaDto nodo) {
        porId.put(nodo.id(), nodo);
        if (nodo.hijos() != null) nodo.hijos().forEach(this::indexar);
    }
}
