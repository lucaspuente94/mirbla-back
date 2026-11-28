package ar.mirbla.cotizador.pdf.service;

import ar.mirbla.cotizador.admin.repository.ClienteFinalRepository;
import ar.mirbla.cotizador.admin.repository.ClienteRepository;
import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.catalogo.repository.BloqueRepository;
import ar.mirbla.cotizador.comercial.entity.OfertaComercial;
import ar.mirbla.cotizador.comercial.repository.OfertaComercialRepository;
import ar.mirbla.cotizador.comercial.repository.PrecioItemRepository;
import ar.mirbla.cotizador.cotizacion.entity.Cotizacion;
import ar.mirbla.cotizador.cotizacion.repository.*;
import ar.mirbla.cotizador.pdf.dto.UrlFirmadaDto;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios del PdfComercialService.
 * No conectan a BD real. Todas las dependencias son mocks de Mockito.
 */
@ExtendWith(MockitoExtension.class)
class PdfComercialServiceTest {

    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private ItemRepository itemRepo;
    @Mock private BloqueRepository bloqueRepo;
    @Mock private OfertaComercialRepository ofertaRepo;
    @Mock private PrecioItemRepository precioItemRepo;
    @Mock private AuditoriaRepository auditoriaRepo;
    @Mock private ClienteRepository clienteRepo;
    @Mock private ClienteFinalRepository clienteFinalRepo;
    @Mock private StorageService storageService;
    @Mock private SpringTemplateEngine templateEngine;

    private PdfComercialService service;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        service = new PdfComercialService(
                cotizacionRepo, itemRepo, bloqueRepo, ofertaRepo, precioItemRepo,
                auditoriaRepo, clienteRepo, clienteFinalRepo,
                storageService, templateEngine, objectMapper);
    }

    // ── Guard de estado ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Cotización en en_proceso_comercial → 422 ConflictException")
    void generarPdfComercial_enProceso_lanzaConflict() {
        Cotizacion c = cotizacionEjemplo("en_proceso_comercial");
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.generarPdfComercial(1, "comercial@test.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("en_proceso_comercial");
    }

    @Test
    @DisplayName("Cotización en borrador_tecnico → ConflictException")
    void generarPdfComercial_enBorrador_lanzaConflict() {
        Cotizacion c = cotizacionEjemplo("borrador_tecnico");
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.generarPdfComercial(1, "comercial@test.com"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Cotización en pendiente_precio → ConflictException")
    void generarPdfComercial_pendientePrecio_lanzaConflict() {
        Cotizacion c = cotizacionEjemplo("pendiente_precio");
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.generarPdfComercial(1, "comercial@test.com"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Cotización en en_revision → ConflictException")
    void generarPdfComercial_enRevision_lanzaConflict() {
        Cotizacion c = cotizacionEjemplo("en_revision");
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.generarPdfComercial(1, "comercial@test.com"))
                .isInstanceOf(ConflictException.class);
    }

    // ── Generación exitosa ────────────────────────────────────────────────────

    @Test
    @DisplayName("Cotización lista_para_generar produce PDF y cambia estado a generada")
    void generarPdfComercial_listaParaGenerar_generaPdfYCambiaEstado() {
        Cotizacion c = cotizacionEjemplo("lista_para_generar");
        OfertaComercial oferta = ofertaEjemplo(c);

        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));
        when(ofertaRepo.findByCotizacionId(1)).thenReturn(Optional.of(oferta));
        when(itemRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(precioItemRepo.findByOfertaComercialId(any())).thenReturn(List.of());
        when(bloqueRepo.findAll()).thenReturn(List.of());
        when(clienteRepo.findById(any())).thenReturn(Optional.empty());

        when(templateEngine.process(eq("pdf/comercial"), any()))
                .thenReturn(htmlMinimo("Oferta Comercial"));
        when(storageService.guardar(anyString(), any(byte[].class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(storageService.firmarUrl(anyString()))
                .thenReturn(new UrlFirmadaDto("/api/v1/pdf/download/token_com", "token_com", 600_000L));

        // Act
        UrlFirmadaDto result = service.generarPdfComercial(1, "comercial@test.com");

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.url()).contains("download");

        // Verificar que el estado cambió a generada
        verify(cotizacionRepo).save(argThat(cot -> "generada".equals(cot.getEstado())));
        verify(storageService).guardar(anyString(), any(byte[].class));
        verify(storageService).firmarUrl(anyString());
    }

    @Test
    @DisplayName("Cotización ya en estado generada produce PDF sin cambiar estado")
    void generarPdfComercial_yaGenerada_noCambiaEstado() {
        Cotizacion c = cotizacionEjemplo("generada");
        OfertaComercial oferta = ofertaEjemplo(c);

        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));
        when(ofertaRepo.findByCotizacionId(1)).thenReturn(Optional.of(oferta));
        when(itemRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(precioItemRepo.findByOfertaComercialId(any())).thenReturn(List.of());
        when(bloqueRepo.findAll()).thenReturn(List.of());
        when(clienteRepo.findById(any())).thenReturn(Optional.empty());

        when(templateEngine.process(eq("pdf/comercial"), any()))
                .thenReturn(htmlMinimo("Oferta Comercial Regenerada"));
        when(storageService.guardar(anyString(), any(byte[].class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(storageService.firmarUrl(anyString()))
                .thenReturn(new UrlFirmadaDto("/api/v1/pdf/download/tok2", "tok2", 600_000L));

        // Act
        service.generarPdfComercial(1, "comercial@test.com");

        // Assert: NO debe llamar a save con cambio de estado (ya estaba en generada)
        verify(cotizacionRepo, never()).save(any());
    }

    @Test
    @DisplayName("Sin oferta comercial cargada → ConflictException")
    void generarPdfComercial_sinOferta_lanzaConflict() {
        Cotizacion c = cotizacionEjemplo("lista_para_generar");
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));
        when(ofertaRepo.findByCotizacionId(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generarPdfComercial(1, "comercial@test.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("oferta comercial");
    }

    @Test
    @DisplayName("Totales calculados correctamente: subtotal + IVA = total")
    void generarPdfComercial_calculaTotalesCorrectamente() {
        // Este test verifica que el template recibe los totales correctos
        // mediante captura del contexto Thymeleaf
        Cotizacion c = cotizacionEjemplo("lista_para_generar");
        OfertaComercial oferta = ofertaEjemplo(c);
        oferta.setIvaPct(new BigDecimal("21.00"));

        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));
        when(ofertaRepo.findByCotizacionId(1)).thenReturn(Optional.of(oferta));
        when(itemRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(precioItemRepo.findByOfertaComercialId(any())).thenReturn(List.of());
        when(bloqueRepo.findAll()).thenReturn(List.of());
        when(clienteRepo.findById(any())).thenReturn(Optional.empty());

        // Capturar el contexto pasado al template
        when(templateEngine.process(eq("pdf/comercial"), any()))
                .thenAnswer(inv -> {
                    org.thymeleaf.context.Context ctx = inv.getArgument(1);
                    BigDecimal subtotal = (BigDecimal) ctx.getVariable("subtotalSinIva");
                    BigDecimal iva = (BigDecimal) ctx.getVariable("ivaMonto");
                    BigDecimal total = (BigDecimal) ctx.getVariable("totalConIva");

                    // Con cero ítems: subtotal=0, iva=0, total=0
                    assertThat(subtotal).isEqualByComparingTo(BigDecimal.ZERO);
                    assertThat(iva).isEqualByComparingTo(BigDecimal.ZERO);
                    assertThat(total).isEqualByComparingTo(BigDecimal.ZERO);

                    return htmlMinimo("Test Totales");
                });

        when(storageService.guardar(anyString(), any(byte[].class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(storageService.firmarUrl(anyString()))
                .thenReturn(new UrlFirmadaDto("/api/v1/pdf/download/tok3", "tok3", 600_000L));

        service.generarPdfComercial(1, "comercial@test.com");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Cotizacion cotizacionEjemplo(String estado) {
        Cotizacion c = new Cotizacion();
        c.setId(1);
        c.setReferenciaInterna("TEST211121");
        c.setEstado(estado);
        c.setFecha(LocalDate.of(2026, 11, 21));
        c.setTipoPropuesta("firme");
        c.setAlcance("tecnica_y_comercial");
        c.setClienteId(5);
        c.setGarantiaIncluida(true);
        return c;
    }

    private OfertaComercial ofertaEjemplo(Cotizacion cotizacion) {
        OfertaComercial o = new OfertaComercial();
        o.setId(1);
        o.setCotizacion(cotizacion);
        o.setMoneda("USD");
        o.setIvaPct(new BigDecimal("21.00"));
        o.setFormaPago("30 días");
        o.setPlazoEntregaDias(90);
        o.setLugarEntrega("Nuestra planta");
        o.setValidezDias(25);
        return o;
    }

    private String htmlMinimo(String titulo) {
        return "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"/>" +
               "<style>@page{size:A4;margin:20mm;} body{font-family:Arial;}</style>" +
               "</head><body><h1>" + titulo + "</h1><p>Test.</p></body></html>";
    }
}
