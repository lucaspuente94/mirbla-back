package ar.mirbla.cotizador.resolucion.service;

import ar.mirbla.cotizador.TestcontainersBase;
import ar.mirbla.cotizador.resolucion.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración del motor de resolución con datos reales del seed V3.
 */
class ResolucionServiceIntegrationTest extends TestcontainersBase {

    @Autowired
    private ResolucionService resolucionService;

    @Test
    @DisplayName("Resolver ítem SQ (preset POSCO1): sin placeholders sin resolver")
    void resolverSQ_sinPlaceholders() {
        // Opciones del preset POSCO ítem 1 (SQ, FA 6, S6 115, SQS, Exd, TQ1000)
        ItemResolverInputDto input = new ItemResolverInputDto(
                "SQ",
                Map.of(
                        "cantidadBombas", "P1.SQS",
                        "materialLinea", "AISI316",
                        "clasePresion", "1000",
                        "area", "EXD",
                        "tanque", "P8.TQ1000",
                        "tablero", "ONOFF",
                        "caudalimetro", "P13.MCM"
                ),
                new BombaSeleccionadaDto("FA", "FA 6", 115, "S6"),
                UnidadesDto.defaults(),
                null
        );

        ItemResueltoDto resultado = resolucionService.resolverItem(input, "ITEM 1");

        assertThat(resultado).isNotNull();
        assertThat(resultado.etiqueta()).isEqualTo("ITEM 1");
        assertThat(resultado.titulo()).isNotBlank();
        assertThat(resultado.codigoConfiguracion()).isNotBlank();

        // Verificar que ningún texto tiene placeholders sin resolver
        String textoCompleto = recolectarTexto(resultado);
        assertThat(textoCompleto)
                .as("No debe contener placeholders sin resolver")
                .doesNotContainPattern("\\{[\\w.]+}");
    }

    @Test
    @DisplayName("Resolver ítem SQ dual (SQD): título contiene SQD")
    void resolverSQ_dual_tituloContieneSQD() {
        ItemResolverInputDto input = new ItemResolverInputDto(
                "SQ",
                Map.of(
                        "cantidadBombas", "P1.SQD",
                        "materialLinea", "AISI316",
                        "clasePresion", "1000",
                        "area", "EXD",
                        "tanque", "P8.TQ1000",
                        "tablero", "ONOFF",
                        "caudalimetro", "P13.MCM"
                ),
                new BombaSeleccionadaDto("FA", "FA 12", 115, "S6"),
                UnidadesDto.defaults(),
                null
        );

        ItemResueltoDto resultado = resolucionService.resolverItem(input, "ITEM 1");

        assertThat(resultado.titulo()).contains("SQD");
    }

    @Test
    @DisplayName("Resolver ítem DPC: sin placeholders")
    void resolverDPC_sinPlaceholders() {
        ItemResolverInputDto input = new ItemResolverInputDto(
                "DPC",
                Map.of("materialTanque", "INOX"),
                null,
                UnidadesDto.defaults(),
                null
        );

        ItemResueltoDto resultado = resolucionService.resolverItem(input, "ITEM 1a");

        assertThat(resultado).isNotNull();
        String textoCompleto = recolectarTexto(resultado);
        assertThat(textoCompleto).doesNotContainPattern("\\{[\\w.]+}");
    }

    @Test
    @DisplayName("Resolver ítem SQ con unidades PSI: presionSuccion en PSI")
    void resolverSQ_unidadesPsi() {
        ItemResolverInputDto input = new ItemResolverInputDto(
                "SQ",
                Map.of(
                        "cantidadBombas", "P1.SQS",
                        "materialLinea", "AISI316",
                        "clasePresion", "1000",
                        "area", "STD",
                        "tanque", "P8.TQ1000",
                        "tablero", "ONOFF",
                        "caudalimetro", "P13.MCM"
                ),
                new BombaSeleccionadaDto("FA", "FA 6", 115, "S6"),
                new UnidadesDto("psi", "lh"),
                null
        );

        ItemResueltoDto resultado = resolucionService.resolverItem(input, "ITEM 1");

        // Con unidades PSI, buscar "PSI" en algún bloque
        String textoCompleto = recolectarTexto(resultado);
        assertThat(textoCompleto).contains("PSI");
        // No debe tener placeholders sin resolver
        assertThat(textoCompleto).doesNotContainPattern("\\{[\\w.]+}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"SPP", "AGITADOR", "TABLERO_VDF_EXD", "TABLERO_ONOFF_EXD", "STARTUP", "KITS", "AISLACION", "DEDUCCION_CAUDALIMETRO"})
    @DisplayName("Producto sin nomenclador: sus textos de catálogo salen en la oferta")
    void productoSinNomenclador_imprimeSusTextos(String plantillaId) {
        ItemResolverInputDto input = new ItemResolverInputDto(plantillaId, Map.of(), null, UnidadesDto.defaults(), null);

        ItemResueltoDto resultado = resolucionService.resolverItem(input, "ITEM 1");

        assertThat(resultado.bloques()).anyMatch(BloqueResueltoDto::activadoPorCondicion);
        assertThat(recolectarTexto(resultado)).doesNotContainPattern("\\{[\\w.]+}");
    }

    @Test
    @DisplayName("DPC sin material de tanque: avisa el dato faltante y no deja la llave en el título")
    void resolverDPC_sinMaterial_avisa() {
        ItemResolverInputDto input = new ItemResolverInputDto("DPC", Map.of(), null, UnidadesDto.defaults(), null);

        ItemResueltoDto resultado = resolucionService.resolverItem(input, "ITEM 1");

        assertThat(resultado.titulo()).doesNotContain("{");
        assertThat(resultado.avisos()).anyMatch(a -> a.contains("materialTanque"));
    }

    @Test
    @DisplayName("Resolver plantilla inexistente lanza excepción")
    void resolverPlantillaInexistente_lanzaExcepcion() {
        ItemResolverInputDto input = new ItemResolverInputDto(
                "PLANTILLA_INEXISTENTE",
                Map.of(),
                null,
                UnidadesDto.defaults(),
                null
        );

        assertThat(org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> resolucionService.resolverItem(input, "")
        ).getMessage()).contains("PLANTILLA_INEXISTENTE");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private String recolectarTexto(ItemResueltoDto resultado) {
        StringBuilder sb = new StringBuilder();
        sb.append(resultado.titulo()).append(" ");
        sb.append(resultado.codigoConfiguracion()).append(" ");
        if (resultado.intro() != null) sb.append(resultado.intro()).append(" ");
        for (BloqueResueltoDto bloque : resultado.bloques()) {
            sb.append(bloque.titulo()).append(" ");
            for (String p : bloque.parrafos()) sb.append(p).append(" ");
            for (var b : bloque.bullets()) {
                Object t = b.get("t");
                if (t != null) sb.append(t).append(" ");
            }
        }
        return sb.toString();
    }
}
