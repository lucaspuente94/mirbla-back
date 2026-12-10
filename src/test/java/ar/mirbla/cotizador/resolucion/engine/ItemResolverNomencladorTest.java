package ar.mirbla.cotizador.resolucion.engine;

import ar.mirbla.cotizador.catalogo.dto.OpcionSistemaDto;
import ar.mirbla.cotizador.catalogo.dto.PlantillaDto;
import ar.mirbla.cotizador.resolucion.dto.BloqueResueltoDto;
import ar.mirbla.cotizador.resolucion.dto.ItemResolverInputDto;
import ar.mirbla.cotizador.resolucion.dto.ItemResueltoDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ItemResolverNomencladorTest {

    private static final PlantillaDto PLANTILLA = new PlantillaDto(
            "SQ", "sistemas", "Sistema de dosificación química", null, false, null,
            "SISTEMA {sistemaCodigo}", "{nomenclador}", null, Map.of(),
            List.of("cantidadBombas", "moduloConfig", "accesoriosEspeciales"), List.of(), List.of(), Map.of(), true, false);

    private static final List<OpcionSistemaDto> ARBOL = List.of(
            posicion(1, "cantidadBombas", "Tipo de Sistema de Inyección", "unica",
                    codigo("P1", 1, "SQD", "Sistema dual.", 2)),
            posicion(3, "moduloConfig", "Configuración", "unica",
                    codigo("P3", 3, "M2", "LINEA DE SUCCION, compuesta por:", null,
                            sub("P3.M2", 3, "TS6", "MATERIALES: Tubing de Acero inoxidable AISI 316."))),
            posicion(15, "accesoriosEspeciales", "Accesorios especiales", "multiple",
                    codigo("P15", 15, "VR", "Modulo de Válvula de retención.", null),
                    codigo("P15", 15, "BC", "Batea de contención de derrames", null,
                            sub("P15.BC", 15, "D", "Bandeja Contenedora de derrames 110%."))));

    private final ItemResolver resolver = new ItemResolver(PLANTILLA, List.of(), List.of(), List.of(), ARBOL);

    @Test
    @DisplayName("El código de nomenclador pega código y sub-código y separa posiciones con espacio")
    void codigoNomenclador_comoElXlsx() {
        ItemResueltoDto resuelto = resolver.resolver(input(Map.of(
                "cantidadBombas", "P1.SQD",
                "moduloConfig", "P3.M2.TS6",
                "accesoriosEspeciales", "P15.VR,P15.BC.D")), "");

        assertThat(resuelto.codigoConfiguracion()).isEqualTo("SQD M2TS6 VR BCD");
        assertThat(resuelto.titulo()).isEqualTo("SISTEMA SQD");
    }

    @Test
    @DisplayName("Cada posición elegida sale como sección con la descripción comercial del código y del sub-código")
    void bloquesPorPosicion_conTextoComercial() {
        ItemResueltoDto resuelto = resolver.resolver(input(Map.of(
                "moduloConfig", "P3.M2.TS6",
                "accesoriosEspeciales", "P15.VR,P15.BC.D")), "");

        assertThat(resuelto.bloques()).extracting(BloqueResueltoDto::bloqueId)
                .containsExactly("nom_P3", "nom_P15");
        assertThat(resuelto.bloques().get(0).titulo()).isEqualTo("CONFIGURACIÓN");
        assertThat(resuelto.bloques().get(0).parrafos()).containsExactly(
                "LINEA DE SUCCION, compuesta por:",
                "MATERIALES: Tubing de Acero inoxidable AISI 316.");
        assertThat(resuelto.bloques().get(1).parrafos()).containsExactly(
                "Modulo de Válvula de retención.",
                "Batea de contención de derrames",
                "Bandeja Contenedora de derrames 110%.");
    }

    @Test
    @DisplayName("Una posición sin selección no genera sección")
    void posicionSinSeleccion_noGeneraBloque() {
        ItemResueltoDto resuelto = resolver.resolver(input(Map.of("cantidadBombas", "P1.SQD")), "");

        assertThat(resuelto.bloques()).extracting(BloqueResueltoDto::bloqueId).containsExactly("nom_P1");
    }

    private static ItemResolverInputDto input(Map<String, String> opciones) {
        return new ItemResolverInputDto("SQ", opciones, null, null, null);
    }

    private static OpcionSistemaDto posicion(int numero, String clave, String etiqueta, String seleccion,
                                             OpcionSistemaDto... codigos) {
        return new OpcionSistemaDto("P" + numero, null, (short) numero, (short) 1, clave,
                String.valueOf(numero), etiqueta, null, null, (short) numero, seleccion, false, List.of(codigos));
    }

    private static OpcionSistemaDto codigo(String posicionId, int numero, String codigo, String texto,
                                           Integer valorNumerico, OpcionSistemaDto... subs) {
        return new OpcionSistemaDto(posicionId + "." + codigo, posicionId, (short) numero, (short) 2, null,
                codigo, codigo, texto, valorNumerico, (short) 0, null, false, List.of(subs));
    }

    private static OpcionSistemaDto sub(String codigoId, int numero, String codigo, String texto) {
        return new OpcionSistemaDto(codigoId + "." + codigo, codigoId, (short) numero, (short) 3, null,
                codigo, codigo, texto, null, (short) 0, null, false, List.of());
    }
}
