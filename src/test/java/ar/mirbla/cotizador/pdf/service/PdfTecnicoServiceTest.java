package ar.mirbla.cotizador.pdf.service;

import ar.mirbla.cotizador.admin.repository.ClienteFinalRepository;
import ar.mirbla.cotizador.admin.repository.ClienteRepository;
import ar.mirbla.cotizador.catalogo.repository.BloqueRepository;
import ar.mirbla.cotizador.catalogo.repository.NodoCatalogoRepository;
import ar.mirbla.cotizador.catalogo.repository.TablaDesempenoRepository;
import ar.mirbla.cotizador.cotizacion.entity.Cotizacion;
import ar.mirbla.cotizador.cotizacion.entity.Item;
import ar.mirbla.cotizador.cotizacion.repository.*;
import ar.mirbla.cotizador.cotizacion.service.IntroService;
import ar.mirbla.cotizador.pdf.config.PdfProperties;
import ar.mirbla.cotizador.pdf.config.StorageProperties;
import ar.mirbla.cotizador.pdf.dto.UrlFirmadaDto;
import ar.mirbla.cotizador.pdf.exception.PdfTokenExpiradoException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios del PdfTecnicoService.
 * No conectan a BD real. Todas las dependencias son mocks de Mockito.
 */
@ExtendWith(MockitoExtension.class)
class PdfTecnicoServiceTest {

    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private ItemRepository itemRepo;
    @Mock private BloqueResueltoRepository bloqueResueltoRepo;
    @Mock private AuditoriaRepository auditoriaRepo;
    @Mock private CotizacionNotaRepository notaRepo;
    @Mock private BloqueRepository bloqueRepo;
    @Mock private ClienteRepository clienteRepo;
    @Mock private ClienteFinalRepository clienteFinalRepo;
    @Mock private StorageService storageService;
    @Mock private SpringTemplateEngine templateEngine;
    @Mock private NodoCatalogoRepository nodoCatalogoRepo;
    @Mock private TablaDesempenoRepository tablaDesempenoRepo;

    private PdfTecnicoService service;
    private StorageService realStorageService;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        IntroService introService = new IntroService();
        service = new PdfTecnicoService(
                cotizacionRepo, itemRepo, bloqueResueltoRepo, auditoriaRepo,
                notaRepo, bloqueRepo, clienteRepo, clienteFinalRepo,
                storageService, templateEngine, objectMapper, introService,
                nodoCatalogoRepo, tablaDesempenoRepo);

        // StorageService real para tests de token (sin disco: se mockea guardar/leer)
        PdfProperties pdfProps = new PdfProperties(600_000L, "test-secret-key-para-tests-unitarios");
        StorageProperties storageProps = new StorageProperties("/tmp/test", "/tmp/test/pdfs", "/tmp/test/imagenes");
        realStorageService = new StorageService(pdfProps, storageProps);
    }

    // ── Generación de PDF ─────────────────────────────────────────────────────

    @Test
    @DisplayName("generarPdfTecnico produce bytes no vacíos y URL firmada")
    void generarPdfTecnico_retornaPdfNoVacioYUrlFirmada() {
        // Arrange
        Cotizacion c = cotizacionEjemplo();
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));
        when(itemRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(bloqueRepo.findAll()).thenReturn(List.of());
        when(notaRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(clienteRepo.findById(any())).thenReturn(Optional.empty());

        // El templateEngine devuelve HTML mínimo válido para OpenHTMLtoPDF
        when(templateEngine.process(eq("pdf/tecnico"), any()))
                .thenReturn(htmlMinimo("Oferta Técnica - Test"));

        when(storageService.guardar(anyString(), any(byte[].class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(storageService.firmarUrl(anyString()))
                .thenReturn(new UrlFirmadaDto("/api/v1/pdf/download/token123", "token123", 600_000L));

        // Act
        UrlFirmadaDto result = service.generarPdfTecnico(1, "tecnico@test.com");

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.url()).isNotBlank();
        assertThat(result.token()).isNotBlank();
        assertThat(result.expiraEnMs()).isGreaterThan(0L);

        // Verificar que se guardó el archivo y se registró en auditoría
        verify(storageService).guardar(anyString(), any(byte[].class));
        verify(storageService).firmarUrl(anyString());
        verify(auditoriaRepo).save(any());
    }

    @Test
    @DisplayName("generarPdfTecnico congela snapshot en bloques sin snapshot_at")
    void generarPdfTecnico_congela_snapshot() {
        // Arrange
        Cotizacion c = cotizacionEjemplo();
        c.setSnapshotGeneradoAt(null); // No tiene snapshot

        Item item = new Item();
        item.setId(10);
        item.setCotizacionId(1);
        item.setNumeroDisplay("1");
        item.setOrden((short) 0);
        item.setRelacion("principal");
        item.setCantidad((short) 1);

        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));
        when(itemRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of(item));
        when(bloqueResueltoRepo.findByItemIdOrderByOrden(10)).thenReturn(List.of());
        when(bloqueRepo.findAll()).thenReturn(List.of());
        when(notaRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(clienteRepo.findById(any())).thenReturn(Optional.empty());

        when(templateEngine.process(eq("pdf/tecnico"), any()))
                .thenReturn(htmlMinimo("Oferta Técnica"));
        when(storageService.guardar(anyString(), any(byte[].class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(storageService.firmarUrl(anyString()))
                .thenReturn(new UrlFirmadaDto("/api/v1/pdf/download/token", "token", 600_000L));

        // Act
        service.generarPdfTecnico(1, "tecnico@test.com");

        // Assert: se guardó la cotización con snapshot
        verify(cotizacionRepo).save(argThat(cot -> cot.getSnapshotGeneradoAt() != null));
    }

    @Test
    @DisplayName("generarPdfTecnico lanza NoSuchElementException para cotización inexistente")
    void generarPdfTecnico_cotizacionInexistente_lanzaExcepcion() {
        when(cotizacionRepo.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generarPdfTecnico(999, "user@test.com"))
                .isInstanceOf(java.util.NoSuchElementException.class)
                .hasMessageContaining("999");
    }

    // ── Token firmado ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Token expirado lanza PdfTokenExpiradoException")
    void tokenExpirado_lanzaPdfTokenExpiradoException() {
        // Generar un token con expiración ya pasada
        // Usamos StorageService real con tiempo negativo mediante reflexión indirecta:
        // creamos un token con expiry en el pasado
        PdfProperties pdfPropsCorto = new PdfProperties(-1L, "test-secret-key-para-tests-unitarios");
        StorageProperties storageProps = new StorageProperties("/tmp/test", "/tmp/test/pdfs", "/tmp/test/imagenes");
        StorageService svc = new StorageService(pdfPropsCorto, storageProps);

        // El token se genera con expiry ya pasado
        UrlFirmadaDto url = svc.firmarUrl("archivo_test.pdf");
        // Esperar 1ms para asegurar expiración
        try { Thread.sleep(5); } catch (InterruptedException ignored) {}

        assertThatThrownBy(() -> svc.resolverToken(url.token()))
                .isInstanceOf(PdfTokenExpiradoException.class);
    }

    @Test
    @DisplayName("Token válido resuelve el nombre del archivo correctamente")
    void tokenValido_resuelveNombreArchivo() {
        UrlFirmadaDto url = realStorageService.firmarUrl("mi_cotizacion_tecnico.pdf");

        String nombreArchivo = realStorageService.resolverToken(url.token());

        assertThat(nombreArchivo).isEqualTo("mi_cotizacion_tecnico.pdf");
    }

    @Test
    @DisplayName("Token con HMAC adulterado lanza PdfTokenExpiradoException")
    void tokenAdulterado_lanzaExcepcion() {
        UrlFirmadaDto url = realStorageService.firmarUrl("archivo.pdf");
        String tokenAdulterado = url.token() + "X"; // Modificar el token

        assertThatThrownBy(() -> realStorageService.resolverToken(tokenAdulterado))
                .isInstanceOf(PdfTokenExpiradoException.class);
    }

    @Test
    @DisplayName("TECNICO B puede generar PDF técnico de cotización de TECNICO A")
    void tecnicoB_puedGenerarPdfTecnico_deCotizacionAjena() {
        // El PDF técnico no tiene guard de propietario — cualquier usuario autenticado puede generarlo
        Cotizacion c = cotizacionEjemplo();
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(c));
        when(itemRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(bloqueRepo.findAll()).thenReturn(List.of());
        when(notaRepo.findByCotizacionIdOrderByOrden(1)).thenReturn(List.of());
        when(clienteRepo.findById(any())).thenReturn(Optional.empty());

        when(templateEngine.process(eq("pdf/tecnico"), any()))
                .thenReturn(htmlMinimo("Oferta"));
        when(storageService.guardar(anyString(), any(byte[].class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(storageService.firmarUrl(anyString()))
                .thenReturn(new UrlFirmadaDto("/api/v1/pdf/download/tok", "tok", 600_000L));

        // Act: tecnicoB genera PDF de cotización del tecnicoA — no debe lanzar excepción
        UrlFirmadaDto result = service.generarPdfTecnico(1, "tecnicoB@test.com");

        assertThat(result).isNotNull();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Cotizacion cotizacionEjemplo() {
        Cotizacion c = new Cotizacion();
        c.setId(1);
        c.setReferenciaInterna("TEST211121");
        c.setEstado("pendiente_precio");
        c.setFecha(LocalDate.of(2026, 11, 21));
        c.setTipoPropuesta("firme");
        c.setAlcance("solo_tecnica");
        c.setClienteId(5);
        c.setGarantiaIncluida(true);
        return c;
    }

    /**
     * HTML mínimo que OpenHTMLtoPDF puede procesar sin errores.
     */
    private String htmlMinimo(String titulo) {
        return "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"/>" +
               "<style>@page{size:A4;margin:20mm;} body{font-family:Arial;}</style>" +
               "</head><body><h1>" + titulo + "</h1><p>Contenido de prueba.</p></body></html>";
    }
}
