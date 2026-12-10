package ar.mirbla.cotizador.resolucion.engine;

import ar.mirbla.cotizador.catalogo.dto.*;
import ar.mirbla.cotizador.resolucion.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests unitarios del motor de resolución. Sin dependencias de Spring ni base de datos.
 * Los datos hardcodeados equivalen al preset POSCO ítem 1 (SQ, FA 6, S6 115, SQS, Exd, TQ1000).
 */
class ItemResolverTest {

    private List<EjeDto> ejes;
    private List<BloqueDto> bloques;
    private List<FamiliaBombaDto> familias;

    @BeforeEach
    void setUp() {
        // ── Valores de eje ──────────────────────────────────────────────
        ValorEjeDto cb1 = new ValorEjeDto("cantidadBombas:1", "cantidadBombas",
                "1 activa", "SQS", "Sistema simple", false, null, Map.of(), 0);
        ValorEjeDto cb2 = new ValorEjeDto("cantidadBombas:2", "cantidadBombas",
                "1+1 stand-by", "SQD", "Sistema dual", false, null, Map.of(), 1);
        EjeDto ejeCantidad = new EjeDto("cantidadBombas", "Bombas", null,
                true, 1, "cantidadBombas:1", List.of(cb1, cb2));

        ValorEjeDto ml1 = new ValorEjeDto("materialLinea:AISI316", "materialLinea",
                "AISI 316", "S6", "acero inoxidable AISI 316", false, null, Map.of(), 0);
        ValorEjeDto ml2 = new ValorEjeDto("materialLinea:PP", "materialLinea",
                "Polipropileno", "PV", "polipropileno", false, null, Map.of(), 1);
        EjeDto ejeMaterial = new EjeDto("materialLinea", "Material", null,
                true, 3, "materialLinea:AISI316", List.of(ml1, ml2));

        ValorEjeDto cp1 = new ValorEjeDto("clasePresion:1000", "clasePresion",
                "Baja < 1.000 PSI", "BP", "BAJA PRESIÓN < 1.000 PSI", false, null, Map.of(), 0);
        EjeDto ejeClasePresion = new EjeDto("clasePresion", "Clase Presión", null,
                true, null, "clasePresion:1000", List.of(cp1));

        ValorEjeDto ar1 = new ValorEjeDto("area:EXD", "area",
                "Exd (ATEX/IECEx)", "EX", "Área clasificada zona 2", false, null, Map.of(), 0);
        ValorEjeDto ar2 = new ValorEjeDto("area:STD", "area",
                "Estándar IP55", "ST", "Área no clasificada", false, null, Map.of(), 1);
        EjeDto ejeArea = new EjeDto("area", "Área", null,
                true, null, "area:EXD", List.of(ar1, ar2));

        ValorEjeDto tq1 = new ValorEjeDto("tanque:TQ1000", "tanque",
                "TQ1000 1.000 L", "TQ1000", "Tanque 1000L", false, null, Map.of(), 0);
        EjeDto ejeTanque = new EjeDto("tanque", "Tanque", null,
                true, 8, "tanque:TQ1000", List.of(tq1));

        ValorEjeDto tb1 = new ValorEjeDto("tablero:ONOFF", "tablero",
                "Marcha-parada", "M1", null, false, null, Map.of(), 0);
        EjeDto ejeTablero = new EjeDto("tablero", "Tablero", null,
                true, null, "tablero:ONOFF", List.of(tb1));

        ValorEjeDto cau1 = new ValorEjeDto("caudalimetro:MICROMOTION", "caudalimetro",
                "Micromotion Elite CMF", "CM", null, false, null, Map.of(), 0);
        EjeDto ejeCaudalimetro = new EjeDto("caudalimetro", "Caudalímetro", null,
                false, null, "caudalimetro:MICROMOTION", List.of(cau1));

        ejes = List.of(ejeCantidad, ejeMaterial, ejeClasePresion, ejeArea,
                ejeTanque, ejeTablero, ejeCaudalimetro);

        // ── Tablas de desempeño FA 6 ────────────────────────────────────
        TablaDesempenoDto td1 = new TablaDesempenoDto(1, "FA 6", 115, "S6", "AISI 316",
                new BigDecimal("0.26"), new BigDecimal("3.3"), new BigDecimal("200"));
        TablaDesempenoDto td2 = new TablaDesempenoDto(2, "FA 6", 25, "S6", "AISI 316",
                new BigDecimal("0.05"), new BigDecimal("0.7"), new BigDecimal("200"));

        ModeloBombaDto modeloFA6 = new ModeloBombaDto("FA 6", "FA", "FA 6",
                false, null, null, List.of(td1, td2));

        // Tablas FA 40 para test de sugerencia
        TablaDesempenoDto tdFA40 = new TablaDesempenoDto(10, "FA 40", 115, "S6", "AISI 316",
                new BigDecimal("10.62"), new BigDecimal("118.0"), new BigDecimal("20"));
        TablaDesempenoDto tdFA30 = new TablaDesempenoDto(11, "FA 30", 115, "S6", "AISI 316",
                new BigDecimal("7.38"), new BigDecimal("82.0"), new BigDecimal("30"));

        ModeloBombaDto modeloFA40 = new ModeloBombaDto("FA 40", "FA", "FA 40",
                false, null, null, List.of(tdFA40));
        ModeloBombaDto modeloFA30 = new ModeloBombaDto("FA 30", "FA", "FA 30",
                false, null, null, List.of(tdFA30));

        FamiliaBombaDto familiaFA = new FamiliaBombaDto(
                "FA", "Serie FA", null, "bomba-embolo",
                "Motor trifásico 0,37 kW, 50 Hz, 230/400 V (IP55)",
                List.of("La bomba está equipada con un cabezal de inyección a émbolo buzo."),
                List.of("Apta para alta presión", "Válvulas doble bolilla en AISI 316"),
                List.of(modeloFA6, modeloFA40, modeloFA30),
                Map.of("S6", "AISI 316", "PV", "PVC")
        );

        familias = List.of(familiaFA);

        // ── Bloques mínimos ──────────────────────────────────────────────
        BloqueDto bloqueCaracteristicas = new BloqueDto(
                "caracteristicas", "Características técnicas", "parrafo", null, 2,
                List.of(new VarianteBloqueDto(1, Map.of(), List.of(),
                        List.of(
                                Map.of("n", 1, "t", "Caudal máximo: {caudalMax}"),
                                Map.of("n", 1, "t", "Caudal mínimo: {caudalMin}"),
                                Map.of("n", 1, "t", "Presión máxima: {presionMax}"),
                                Map.of("n", 1, "t", "Golpes por minuto: {golpes}")
                        ),
                        false, false, false, false, 0))
        );

        BloqueDto bloqueMotor = new BloqueDto(
                "motor", "Motor", "parrafo", null, 3,
                List.of(
                        new VarianteBloqueDto(2, Map.of("area", "EXD"),
                                List.of(), List.of(Map.of("n", 1, "t", "Motor Exd zona 2")),
                                false, false, false, false, 0),
                        new VarianteBloqueDto(3, Map.of(),
                                List.of(), List.of(Map.of("n", 1, "t", "{motorEstandar}")),
                                false, false, false, false, 1)
                )
        );

        BloqueDto bloqueBomba = new BloqueDto(
                "bomba", "Bomba dosificadora", "especial", "familia", 1,
                List.of()
        );

        bloques = List.of(bloqueBomba, bloqueCaracteristicas, bloqueMotor);
    }

    // ── Plantilla SQ mínima ──────────────────────────────────────────────────

    private PlantillaDto crearPlantillaSQ() {
        return new PlantillaDto(
                "SQ", "1", "Sistema de dosificación química",
                "Skid con bomba dosificadora",
                true, "sqs",
                "SISTEMA DE DOSIFICACIÓN {sistemaCodigo} {tablero.codigo} {tanque.codigo}",
                "{sistemaCodigo} {bomba} M {tablero.codigo} {tanque.codigo}",
                "Recomendamos el sistema {cantidadBombasDescripcion}.",
                Map.of("presionSuccionBar", (Object) 10),
                List.of("cantidadBombas", "materialLinea", "clasePresion", "area", "tanque", "tablero", "caudalimetro"),
                List.of("bomba", "caracteristicas", "motor"),
                List.of("FA"),
                Map.of(),
                false, false
        );
    }

    private ItemResolverInputDto crearInputPOSCO1() {
        return new ItemResolverInputDto(
                "SQ",
                Map.of(
                        "cantidadBombas", "cantidadBombas:1",
                        "materialLinea", "materialLinea:AISI316",
                        "clasePresion", "clasePresion:1000",
                        "area", "area:EXD",
                        "tanque", "tanque:TQ1000",
                        "tablero", "tablero:ONOFF",
                        "caudalimetro", "caudalimetro:MICROMOTION"
                ),
                new BombaSeleccionadaDto("FA", "FA 6", 115, "S6"),
                UnidadesDto.defaults(),
                null
        );
    }

    @Test
    @DisplayName("Resolver ítem POSCO1: no produce placeholders sin resolver")
    void resolverPOSCO1_sinPlaceholders() {
        PlantillaDto plantilla = crearPlantillaSQ();
        ItemResolver resolver = new ItemResolver(plantilla, ejes, bloques, familias);
        ItemResueltoDto resultado = resolver.resolver(crearInputPOSCO1(), "ITEM 1");

        assertThat(resultado).isNotNull();
        assertThat(resultado.etiqueta()).isEqualTo("ITEM 1");

        // Verificar que ningún texto tenga placeholders sin resolver
        verificarSinPlaceholders("titulo", resultado.titulo());
        verificarSinPlaceholders("intro", resultado.intro());
        verificarSinPlaceholders("codigo", resultado.codigoConfiguracion());

        for (BloqueResueltoDto bloque : resultado.bloques()) {
            for (String parrafo : bloque.parrafos()) {
                verificarSinPlaceholders("parrafo[" + bloque.bloqueId() + "]", parrafo);
            }
            for (var bullet : bloque.bullets()) {
                Object t = bullet.get("t");
                if (t != null) {
                    verificarSinPlaceholders("bullet[" + bloque.bloqueId() + "]", t.toString());
                }
            }
        }
    }

    @Test
    @DisplayName("Resolver ítem POSCO1: título contiene SQS")
    void resolverPOSCO1_tituloContieneSQS() {
        PlantillaDto plantilla = crearPlantillaSQ();
        ItemResolver resolver = new ItemResolver(plantilla, ejes, bloques, familias);
        ItemResueltoDto resultado = resolver.resolver(crearInputPOSCO1(), "ITEM 1");

        assertThat(resultado.titulo()).contains("SQS");
    }

    @Test
    @DisplayName("Resolver ítem POSCO1: código de config contiene modelo de bomba")
    void resolverPOSCO1_codigoContieneBomba() {
        PlantillaDto plantilla = crearPlantillaSQ();
        ItemResolver resolver = new ItemResolver(plantilla, ejes, bloques, familias);
        ItemResueltoDto resultado = resolver.resolver(crearInputPOSCO1(), "ITEM 1");

        assertThat(resultado.codigoConfiguracion()).contains("FA 6");
    }

    @Test
    @DisplayName("Resolver con area=EXD activa variante motor Exd")
    void resolverConExd_activaVarianteMotorExd() {
        PlantillaDto plantilla = crearPlantillaSQ();
        ItemResolver resolver = new ItemResolver(plantilla, ejes, bloques, familias);
        ItemResueltoDto resultado = resolver.resolver(crearInputPOSCO1(), "ITEM 1");

        // El bloque motor con area=EXD debe usar la variante Exd
        resultado.bloques().stream()
                .filter(b -> "motor".equals(b.bloqueId()))
                .findFirst()
                .ifPresent(motor -> {
                    boolean tieneExd = motor.bullets().stream()
                            .anyMatch(b -> b.get("t").toString().contains("Exd"));
                    assertThat(tieneExd).isTrue();
                });
    }

    @Test
    @DisplayName("Resolver con area=STD activa variante motor estándar")
    void resolverConStd_activaVarianteMotorEstandar() {
        PlantillaDto plantilla = crearPlantillaSQ();
        ItemResolver resolver = new ItemResolver(plantilla, ejes, bloques, familias);

        ItemResolverInputDto inputStd = new ItemResolverInputDto(
                "SQ",
                Map.of(
                        "cantidadBombas", "cantidadBombas:1",
                        "materialLinea", "materialLinea:AISI316",
                        "clasePresion", "clasePresion:1000",
                        "area", "area:STD",
                        "tanque", "tanque:TQ1000",
                        "tablero", "tablero:ONOFF",
                        "caudalimetro", "caudalimetro:MICROMOTION"
                ),
                new BombaSeleccionadaDto("FA", "FA 6", 115, "S6"),
                UnidadesDto.defaults(),
                null
        );

        ItemResueltoDto resultado = resolver.resolver(inputStd, "ITEM 1");

        resultado.bloques().stream()
                .filter(b -> "motor".equals(b.bloqueId()))
                .findFirst()
                .ifPresent(motor -> {
                    boolean tieneMotorEstandar = motor.bullets().stream()
                            .anyMatch(b -> b.get("t").toString().contains("Motor trifásico"));
                    assertThat(tieneMotorEstandar).isTrue();
                });
    }

    @Test
    @DisplayName("Resultado no contiene cadenas inválidas: undefined, NaN, [object Object]")
    void resolver_sinStringsInvalidos() {
        PlantillaDto plantilla = crearPlantillaSQ();
        ItemResolver resolver = new ItemResolver(plantilla, ejes, bloques, familias);
        ItemResueltoDto resultado = resolver.resolver(crearInputPOSCO1(), "ITEM 1");

        String textoCompleto = recolectarTexto(resultado);
        assertThat(textoCompleto).doesNotContain("undefined");
        assertThat(textoCompleto).doesNotContain("NaN");
        assertThat(textoCompleto).doesNotContain("[object Object]");
        assertThat(textoCompleto).doesNotContain("null");
    }

    // ── Tests de sugerencia de bomba ─────────────────────────────────────────

    private static final Map<String, String> FAMILIA_FA = Map.of("FA 6", "FA", "FA 30", "FA", "FA 40", "FA");

    @Test
    @DisplayName("sugerirBomba: el id del modelo no tiene por qué empezar con el de su familia")
    void sugerirBomba_modeloConIdDistintoAlDeLaFamilia_seSugiere() {
        List<TablaDesempenoDto> tablas = List.of(
                new TablaDesempenoDto(1, "BE2 12 AP", 115, "S6", "AISI 316",
                        new BigDecimal("1"), new BigDecimal("12"), new BigDecimal("300")));

        Optional<SugerenciaBombaResultDto> resultado = new SugerenciaBomba().sugerir(
                new BigDecimal("2"), new BigDecimal("10"), new BigDecimal("250"),
                Map.of("BE2 12 AP", "BE2AP"), tablas);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().familiaId()).isEqualTo("BE2AP");
    }

    @Test
    @DisplayName("sugerirBomba: caudal=3 l/h, presión=20 bar → debe sugerir FA 6")
    void sugerirBomba_caudalBajo_sugiereFa6() {
        SugerenciaBomba sugerencia = new SugerenciaBomba();

        // Tablas: FA 6 @115 → caudal_max=3.3, presion=200; FA 40 @115 → caudal_max=118, presion=20
        List<TablaDesempenoDto> tablas = List.of(
                new TablaDesempenoDto(1, "FA 6", 115, "S6", "AISI 316",
                        new BigDecimal("0.26"), new BigDecimal("3.3"), new BigDecimal("200")),
                new TablaDesempenoDto(2, "FA 40", 115, "S6", "AISI 316",
                        new BigDecimal("10.62"), new BigDecimal("118.0"), new BigDecimal("20"))
        );

        Optional<SugerenciaBombaResultDto> resultado = sugerencia.sugerir(
                new BigDecimal("1"), new BigDecimal("3"),
                new BigDecimal("20"), FAMILIA_FA, tablas);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().modeloId()).isEqualTo("FA 6");
    }

    @Test
    @DisplayName("sugerirBomba: caudal=80 l/h, presión=8 bar → sugiere FA 30 o FA 40")
    void sugerirBomba_caudalAlto_sugiereFaGrande() {
        SugerenciaBomba sugerencia = new SugerenciaBomba();

        List<TablaDesempenoDto> tablas = List.of(
                new TablaDesempenoDto(1, "FA 6", 115, "S6", "AISI 316",
                        new BigDecimal("0.26"), new BigDecimal("3.3"), new BigDecimal("200")),
                new TablaDesempenoDto(2, "FA 30", 115, "S6", "AISI 316",
                        new BigDecimal("7.38"), new BigDecimal("82.0"), new BigDecimal("30")),
                new TablaDesempenoDto(3, "FA 40", 115, "S6", "AISI 316",
                        new BigDecimal("10.62"), new BigDecimal("118.0"), new BigDecimal("20"))
        );

        // FA 30 caudal_max=82 >= 80 y presion=30 > 8 → candidata
        // FA 40 caudal_max=118 >= 80 y presion=20 > 8 → candidata
        // Preferir FA 30 por menor caudal_max
        Optional<SugerenciaBombaResultDto> resultado = sugerencia.sugerir(
                new BigDecimal("50"), new BigDecimal("80"),
                new BigDecimal("8"), FAMILIA_FA, tablas);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().modeloId()).isIn("FA 30", "FA 40");
    }

    @Test
    @DisplayName("sugerirBomba: sin candidatas viables retorna empty")
    void sugerirBomba_sinCandidatas_retornaEmpty() {
        SugerenciaBomba sugerencia = new SugerenciaBomba();

        List<TablaDesempenoDto> tablas = List.of(
                new TablaDesempenoDto(1, "FA 6", 115, "S6", "AISI 316",
                        new BigDecimal("0.26"), new BigDecimal("3.3"), new BigDecimal("200"))
        );

        // Pedir 1000 l/h a 500 bar → imposible
        Optional<SugerenciaBombaResultDto> resultado = sugerencia.sugerir(
                new BigDecimal("500"), new BigDecimal("1000"),
                new BigDecimal("500"), FAMILIA_FA, tablas);

        assertThat(resultado).isEmpty();
    }

    // ── Tests de numeración ──────────────────────────────────────────────────

    @Test
    @DisplayName("numerar: principal + alternativa + opcional → etiquetas correctas")
    void numerar_listaCompleja_etiquetasCorrectas() {
        NumeracionService numeracion = new NumeracionService();

        List<ItemNumeracionInputDto> items = List.of(
                new ItemNumeracionInputDto("i1", "principal"),
                new ItemNumeracionInputDto("i2", "alternativa"),
                new ItemNumeracionInputDto("i3", "opcional"),
                new ItemNumeracionInputDto("i4", "opcional"),
                new ItemNumeracionInputDto("i5", "principal")
        );

        List<String> etiquetas = numeracion.numerar(items);

        assertThat(etiquetas).hasSize(5);
        assertThat(etiquetas.get(0)).isEqualTo("ITEM 1a");
        assertThat(etiquetas.get(1)).isEqualTo("ITEM 1b");
        assertThat(etiquetas.get(2)).isEqualTo("ITEM 2 – OPCIONAL A");
        assertThat(etiquetas.get(3)).isEqualTo("ITEM 2 – OPCIONAL B");
        assertThat(etiquetas.get(4)).isEqualTo("ITEM 3");
    }

    @Test
    @DisplayName("numerar: solo principales → numeración simple")
    void numerar_soloPrincipales_numeracionSimple() {
        NumeracionService numeracion = new NumeracionService();

        List<ItemNumeracionInputDto> items = List.of(
                new ItemNumeracionInputDto("i1", "principal"),
                new ItemNumeracionInputDto("i2", "principal"),
                new ItemNumeracionInputDto("i3", "principal")
        );

        List<String> etiquetas = numeracion.numerar(items);

        assertThat(etiquetas).containsExactly("ITEM 1", "ITEM 2", "ITEM 3");
    }

    // ── Tests de conversión de unidades ─────────────────────────────────────

    @Test
    @DisplayName("UnidadesConverter: 10 bar → '10 bar'")
    void unidades_10bar_enBar() {
        UnidadesConverter conv = new UnidadesConverter();
        assertThat(conv.presionToString(new BigDecimal("10"), "bar")).isEqualTo("10 bar");
    }

    @Test
    @DisplayName("UnidadesConverter: 10 bar → '145 PSI' (redondeado)")
    void unidades_10bar_enPsi() {
        UnidadesConverter conv = new UnidadesConverter();
        String resultado = conv.presionToString(new BigDecimal("10"), "psi");
        // 10 * 14.5038 = 145.038 → redondeado a 145 PSI
        assertThat(resultado).isEqualTo("145 PSI");
    }

    @Test
    @DisplayName("UnidadesConverter: 100 l/h → '100 l/h'")
    void unidades_100lh_enLh() {
        UnidadesConverter conv = new UnidadesConverter();
        assertThat(conv.caudalToString(new BigDecimal("100"), "lh")).isEqualTo("100 l/h");
    }

    @Test
    @DisplayName("UnidadesConverter: 100 l/h → '2.400 l/d'")
    void unidades_100lh_enLd() {
        UnidadesConverter conv = new UnidadesConverter();
        assertThat(conv.caudalToString(new BigDecimal("100"), "ld")).isEqualTo("2.400 l/d");
    }

    @Test
    @DisplayName("UnidadesConverter: 100 l/h → '0,1 m³/h'")
    void unidades_100lh_enM3h() {
        UnidadesConverter conv = new UnidadesConverter();
        assertThat(conv.caudalToString(new BigDecimal("100"), "m3h")).isEqualTo("0,1 m³/h");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void verificarSinPlaceholders(String campo, String texto) {
        if (texto != null) {
            assertThat(texto)
                    .as("El campo '%s' no debe contener placeholders sin resolver: %s", campo, texto)
                    .doesNotContainPattern("\\{[\\w.]+}");
        }
    }

    private String recolectarTexto(ItemResueltoDto resultado) {
        StringBuilder sb = new StringBuilder();
        sb.append(resultado.titulo()).append(" ");
        sb.append(resultado.codigoConfiguracion()).append(" ");
        sb.append(resultado.intro()).append(" ");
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
