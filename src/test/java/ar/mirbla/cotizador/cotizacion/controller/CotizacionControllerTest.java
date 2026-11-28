package ar.mirbla.cotizador.cotizacion.controller;

import ar.mirbla.cotizador.TestcontainersBase;
import ar.mirbla.cotizador.admin.entity.Cliente;
import ar.mirbla.cotizador.admin.repository.ClienteRepository;
import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.auth.service.JwtService;
import ar.mirbla.cotizador.shared.service.PasswordService;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración del CotizacionController.
 * Verifica el ciclo completo de cotizaciones y los guards de seguridad.
 */
class CotizacionControllerTest extends TestcontainersBase {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private ClienteRepository clienteRepo;
    @Autowired private PasswordService passwordService;
    @Autowired private JwtService jwtService;

    private String tecnicoAToken;
    private String tecnicoBToken;
    private String adminToken;
    private Integer clienteId;

    @BeforeEach
    void setUp() {
        tecnicoAToken = obtenerOCrearToken("tecnicoA_cot@test.com", Rol.TECNICO);
        tecnicoBToken = obtenerOCrearToken("tecnicoB_cot@test.com", Rol.TECNICO);
        adminToken = obtenerOCrearToken("admin_cot@test.com", Rol.ADMIN);

        // Crear cliente de prueba si no existe
        Cliente c = clienteRepo.findByActivoTrueOrderByRazonSocial()
                .stream()
                .filter(cl -> "Cliente Test Cotizacion".equals(cl.getRazonSocial()))
                .findFirst()
                .orElseGet(() -> {
                    Cliente nuevo = new Cliente();
                    nuevo.setRazonSocial("Cliente Test Cotizacion");
                    nuevo.setCiudad("Buenos Aires");
                    return clienteRepo.save(nuevo);
                });
        clienteId = c.getId();
    }

    // ── Crear cotización ─────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /cotizaciones crea cotización en borrador_tecnico")
    void crearCotizacion_retorna201_conEstadoBorrador() {
        HttpHeaders headers = headersConToken(tecnicoAToken);
        Map<String, Object> dto = Map.of(
                "origen", "nueva",
                "clienteId", clienteId,
                "proyecto", "Proyecto Test",
                "tipoPropuesta", "firme",
                "alcance", "solo_tecnica"
        );

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(dto, headers), JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().get("estado").asText()).isEqualTo("borrador_tecnico");
        assertThat(resp.getBody().has("id")).isTrue();
    }

    @Test
    @DisplayName("POST /cotizaciones sin JWT retorna 401 o 403")
    void crearCotizacion_sinJwt_retornaError() {
        Map<String, Object> dto = Map.of("origen", "nueva");
        ResponseEntity<String> resp = restTemplate.postForEntity(
                "/api/v1/cotizaciones", dto, String.class);
        assertThat(resp.getStatusCode().value()).isIn(401, 403);
    }

    // ── Ciclo completo ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Ciclo: crear → GET lista → enviar a comercial → estado pendiente_precio")
    void cicloCompleto_crearYEnviarAComercial() {
        HttpHeaders headers = headersConToken(tecnicoAToken);

        // 1. Crear cotización
        Map<String, Object> cDto = Map.of(
                "origen", "nueva",
                "clienteId", clienteId,
                "proyecto", "Test Ciclo Completo"
        );
        ResponseEntity<JsonNode> cResp = restTemplate.exchange(
                "/api/v1/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(cDto, headers), JsonNode.class);
        assertThat(cResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Integer cotizacionId = cResp.getBody().get("id").asInt();

        // 2. GET lista — debe aparecer la cotización
        ResponseEntity<JsonNode> listaResp = restTemplate.exchange(
                "/api/v1/cotizaciones", HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class);
        assertThat(listaResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listaResp.getBody().has("content")).isTrue();
        assertThat(listaResp.getBody().get("totalElements").asLong()).isGreaterThanOrEqualTo(1L);

        // 3. Enviar a comercial
        ResponseEntity<JsonNode> enviarResp = restTemplate.exchange(
                "/api/v1/cotizaciones/" + cotizacionId + "/enviar-comercial",
                HttpMethod.POST, new HttpEntity<>(headers), JsonNode.class);
        assertThat(enviarResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(enviarResp.getBody().get("estado").asText()).isEqualTo("pendiente_precio");

        // 4. GET detalle — estado correcto
        ResponseEntity<JsonNode> detalleResp = restTemplate.exchange(
                "/api/v1/cotizaciones/" + cotizacionId,
                HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
        assertThat(detalleResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(detalleResp.getBody().get("estado").asText()).isEqualTo("pendiente_precio");
    }

    // ── Guard granular ───────────────────────────────────────────────────────

    @Test
    @DisplayName("TECNICO B no puede enviar a comercial cotización de TECNICO A → 403")
    void enviarComercial_tecnicoBEnCotizacionAjena_retorna403() {
        HttpHeaders headersA = headersConToken(tecnicoAToken);
        HttpHeaders headersB = headersConToken(tecnicoBToken);

        // TECNICO A crea una cotización
        Map<String, Object> dto = Map.of("origen", "nueva", "clienteId", clienteId,
                "proyecto", "Test Guard");
        ResponseEntity<JsonNode> cResp = restTemplate.exchange(
                "/api/v1/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(dto, headersA), JsonNode.class);
        assertThat(cResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Integer cotizacionId = cResp.getBody().get("id").asInt();

        // TECNICO B intenta enviarla a comercial → debe recibir 403
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones/" + cotizacionId + "/enviar-comercial",
                HttpMethod.POST, new HttpEntity<>(headersB), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("ADMIN puede enviar a comercial cotización de cualquier técnico")
    void enviarComercial_admin_puedeSiempre() {
        HttpHeaders headersA = headersConToken(tecnicoAToken);
        HttpHeaders headersAdmin = headersConToken(adminToken);

        Map<String, Object> dto = Map.of("origen", "nueva", "clienteId", clienteId,
                "proyecto", "Test Admin Guard");
        ResponseEntity<JsonNode> cResp = restTemplate.exchange(
                "/api/v1/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(dto, headersA), JsonNode.class);
        Integer cotizacionId = cResp.getBody().get("id").asInt();

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones/" + cotizacionId + "/enviar-comercial",
                HttpMethod.POST, new HttpEntity<>(headersAdmin), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().get("estado").asText()).isEqualTo("pendiente_precio");
    }

    // ── Duplicar ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /cotizaciones/{id}/duplicar crea copia en borrador_tecnico con ref -COPIA")
    void duplicar_creaCopiaBorradorTecnico() {
        HttpHeaders headers = headersConToken(tecnicoAToken);

        // Crear cotización original
        Map<String, Object> cDto = Map.of(
                "origen", "nueva",
                "clienteId", clienteId,
                "proyecto", "Test Duplicar"
        );
        ResponseEntity<JsonNode> cResp = restTemplate.exchange(
                "/api/v1/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(cDto, headers), JsonNode.class);
        assertThat(cResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Integer origenId = cResp.getBody().get("id").asInt();
        String refOrigen = cResp.getBody().get("referenciaInterna").asText();

        // Duplicar
        ResponseEntity<JsonNode> dupResp = restTemplate.exchange(
                "/api/v1/cotizaciones/" + origenId + "/duplicar",
                HttpMethod.POST, new HttpEntity<>(headers), JsonNode.class);

        assertThat(dupResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode body = dupResp.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("estado").asText()).isEqualTo("borrador_tecnico");
        assertThat(body.get("referenciaInterna").asText()).isEqualTo(refOrigen + "-COPIA");
        assertThat(body.get("id").asInt()).isNotEqualTo(origenId);
    }

    @Test
    @DisplayName("POST /cotizaciones/{id}/duplicar con id inexistente → 404")
    void duplicar_idInexistente_retorna404() {
        HttpHeaders headers = headersConToken(tecnicoAToken);
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones/999999/duplicar",
                HttpMethod.POST, new HttpEntity<>(headers), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("POST /cotizaciones/{id}/duplicar sin JWT → 401 o 403")
    void duplicar_sinJwt_retornaError() {
        ResponseEntity<String> resp = restTemplate.postForEntity(
                "/api/v1/cotizaciones/1/duplicar", null, String.class);
        assertThat(resp.getStatusCode().value()).isIn(401, 403);
    }

    // ── Búsqueda por q ────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /cotizaciones?q= filtra por referencia o proyecto")
    void listar_conQ_filtraPorReferenciaOProyecto() {
        HttpHeaders headers = headersConToken(tecnicoAToken);

        // Crear una cotización con proyecto único para buscar
        String proyectoUnico = "POSCO-TEST-UNICO-" + System.currentTimeMillis();
        Map<String, Object> cDto = Map.of(
                "origen", "nueva",
                "clienteId", clienteId,
                "proyecto", proyectoUnico
        );
        ResponseEntity<JsonNode> cResp = restTemplate.exchange(
                "/api/v1/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(cDto, headers), JsonNode.class);
        assertThat(cResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Buscar por parte del proyecto único
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones?q=POSCO-TEST-UNICO",
                HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().get("totalElements").asLong()).isGreaterThanOrEqualTo(1L);
        // Verificar que el resultado contiene el proyecto buscado
        resp.getBody().get("content").forEach(item ->
                assertThat(item.get("proyecto").asText()).contains("POSCO-TEST-UNICO"));
    }

    // ── Renumeración ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /cotizaciones retorna estructura paginada correcta")
    void listar_retornaEstructuraPaginada() {
        HttpHeaders headers = headersConToken(tecnicoAToken);
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones?page=0&size=5",
                HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode body = resp.getBody();
        assertThat(body.has("content")).isTrue();
        assertThat(body.has("totalElements")).isTrue();
        assertThat(body.has("totalPages")).isTrue();
        assertThat(body.has("page")).isTrue();
        assertThat(body.has("size")).isTrue();
    }

    @Test
    @DisplayName("GET /cotizaciones/{id} retorna 404 para id inexistente")
    void obtenerDetalle_idInexistente_retorna404() {
        HttpHeaders headers = headersConToken(tecnicoAToken);
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones/999999",
                HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String obtenerOCrearToken(String email, Rol rol) {
        if (usuarioRepo.findByEmail(email).isEmpty()) {
            Usuario u = new Usuario();
            u.setNombre(rol.name() + " Cot");
            u.setEmail(email);
            u.setPasswordHash(passwordService.hash("test123"));
            u.setRol(rol);
            u.setActivo(true);
            usuarioRepo.save(u);
        }
        return jwtService.generarToken(usuarioRepo.findByEmail(email).orElseThrow());
    }

    private HttpHeaders headersConToken(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }
}
