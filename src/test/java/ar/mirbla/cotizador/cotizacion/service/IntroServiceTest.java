package ar.mirbla.cotizador.cotizacion.service;

import ar.mirbla.cotizador.cotizacion.entity.Cotizacion;
import ar.mirbla.cotizador.cotizacion.entity.Item;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitarios para {@link IntroService}.
 * Sin dependencias externas: todos los tests son puros (sin BD ni Spring context).
 */
class IntroServiceTest {

    private IntroService introService;

    @BeforeEach
    void setUp() {
        introService = new IntroService();
    }

    // ── generarIntro — oferta firme con PR ───────────────────────────────────

    @Test
    @DisplayName("Firme + PR + proyecto → incluye 'Atendiendo', número de PR, ref y proyecto")
    void generarIntro_firmeConPrYProyecto() {
        Cotizacion c = cotizacion("firme", "OC-123", "REF001", "Proyecto Alfa");

        String intro = introService.generarIntro(c);

        assertThat(intro).startsWith("Atendiendo a su estimable P.R. N° OC-123");
        assertThat(intro).contains("Oferta Técnica N° REF001");
        assertThat(intro).contains("para el proyecto Proyecto Alfa");
        assertThat(intro).endsWith(".");
    }

    @Test
    @DisplayName("Firme + PR sin proyecto → no incluye 'para el proyecto'")
    void generarIntro_firmeConPrSinProyecto() {
        Cotizacion c = cotizacion("firme", "OC-99", "REF002", null);

        String intro = introService.generarIntro(c);

        assertThat(intro).startsWith("Atendiendo a su estimable P.R. N° OC-99");
        assertThat(intro).contains("REF002");
        assertThat(intro).doesNotContain("para el proyecto");
        assertThat(intro).endsWith(".");
    }

    // ── generarIntro — oferta firme sin PR ──────────────────────────────────

    @Test
    @DisplayName("Firme sin PR + proyecto → empieza con 'Nos complace', incluye proyecto")
    void generarIntro_firmeSinPrConProyecto() {
        Cotizacion c = cotizacion("firme", null, "REF003", "Planta YPF");

        String intro = introService.generarIntro(c);

        assertThat(intro).startsWith("Nos complace presentarles nuestra Oferta Técnica N° REF003");
        assertThat(intro).contains("para el proyecto Planta YPF");
        assertThat(intro).endsWith(".");
        assertThat(intro).doesNotContain("Atendiendo");
    }

    @Test
    @DisplayName("Firme sin PR ni proyecto → texto mínimo sin mención de proyecto")
    void generarIntro_firmeSinPrSinProyecto() {
        Cotizacion c = cotizacion("firme", null, "REF004", null);

        String intro = introService.generarIntro(c);

        assertThat(intro).startsWith("Nos complace");
        assertThat(intro).contains("Oferta Técnica N° REF004");
        assertThat(intro).doesNotContain("para el proyecto");
        assertThat(intro).endsWith(".");
    }

    @Test
    @DisplayName("Firme con PR vacío (blank) → trata como sin PR")
    void generarIntro_firme_prBlank_tratadoComoSinPr() {
        Cotizacion c = cotizacion("firme", "   ", "REF005", null);

        String intro = introService.generarIntro(c);

        assertThat(intro).startsWith("Nos complace");
        assertThat(intro).doesNotContain("Atendiendo");
    }

    // ── generarIntro — oferta budget ─────────────────────────────────────────

    @Test
    @DisplayName("Budget + proyecto → contiene 'Oferta Presupuestaria' y nombre de proyecto")
    void generarIntro_budgetConProyecto() {
        Cotizacion c = cotizacion("budget", null, "REF006", "Expansión SACDE");

        String intro = introService.generarIntro(c);

        assertThat(intro).contains("Oferta Presupuestaria N° REF006");
        assertThat(intro).contains("para el proyecto Expansión SACDE");
        assertThat(intro).endsWith(".");
        assertThat(intro).doesNotContain("Oferta Técnica");
    }

    @Test
    @DisplayName("Budget sin proyecto → contiene 'Oferta Presupuestaria' sin mención de proyecto")
    void generarIntro_budgetSinProyecto() {
        Cotizacion c = cotizacion("budget", null, "REF007", null);

        String intro = introService.generarIntro(c);

        assertThat(intro).contains("Oferta Presupuestaria N° REF007");
        assertThat(intro).doesNotContain("para el proyecto");
        assertThat(intro).endsWith(".");
    }

    @Test
    @DisplayName("Budget con PR → PR se ignora en el texto (budget no menciona PR)")
    void generarIntro_budgetIgnoraPr() {
        Cotizacion c = cotizacion("budget", "PR-999", "REF008", null);

        String intro = introService.generarIntro(c);

        assertThat(intro).doesNotContain("Atendiendo");
        assertThat(intro).doesNotContain("PR-999");
        assertThat(intro).contains("Oferta Presupuestaria");
    }

    // ── generarTextoPuente ───────────────────────────────────────────────────

    @Test
    @DisplayName("Sin ítems → 0 ítems en el texto puente")
    void generarTextoPuente_sinItems() {
        Cotizacion c = cotizacion("firme", null, "REF", null);

        String puente = introService.generarTextoPuente(c, List.of());

        assertThat(puente).contains("0 ítems");
        assertThat(puente).contains("detallados a continuación:");
    }

    @Test
    @DisplayName("1 ítem principal → texto en singular: '1 ítem'")
    void generarTextoPuente_unItem_singular() {
        Cotizacion c = cotizacion("firme", null, "REF", null);
        List<Item> items = List.of(itemPrincipal());

        String puente = introService.generarTextoPuente(c, items);

        assertThat(puente).contains("1 ítem");
        assertThat(puente).doesNotContain("ítems");
    }

    @Test
    @DisplayName("3 ítems principales → texto en plural: '3 ítems'")
    void generarTextoPuente_tresItems_plural() {
        Cotizacion c = cotizacion("firme", null, "REF", null);
        List<Item> items = List.of(itemPrincipal(), itemPrincipal(), itemPrincipal());

        String puente = introService.generarTextoPuente(c, items);

        assertThat(puente).contains("3 ítems");
    }

    @Test
    @DisplayName("Solo ítems alternativos → no se cuentan como principales")
    void generarTextoPuente_soloAlternativos_contaCero() {
        Cotizacion c = cotizacion("firme", null, "REF", null);
        Item alt = new Item();
        alt.setRelacion("alternativa_de");
        List<Item> items = List.of(alt, alt);

        String puente = introService.generarTextoPuente(c, items);

        assertThat(puente).contains("0 ítems");
    }

    @Test
    @DisplayName("Lista null → trata como vacía (0 ítems)")
    void generarTextoPuente_listaNula_cero() {
        Cotizacion c = cotizacion("firme", null, "REF", null);

        String puente = introService.generarTextoPuente(c, null);

        assertThat(puente).contains("0 ítems");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Cotizacion cotizacion(String tipo, String prNumero, String ref, String proyecto) {
        Cotizacion c = new Cotizacion();
        c.setTipoPropuesta(tipo);
        c.setPrNumero(prNumero);
        c.setReferenciaInterna(ref);
        c.setProyecto(proyecto);
        return c;
    }

    private Item itemPrincipal() {
        Item i = new Item();
        i.setRelacion("principal");
        return i;
    }
}
