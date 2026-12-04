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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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

    // ── Ítems ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("El ítem guarda relación, detalle, título y lo que el usuario ajustó sobre sus secciones")
    void agregarItem_guardaLoQueImprimeElPdf() {
        Integer cotizacionId = crearCotizacion();
        agregarItem(cotizacionId, itemSistema(Map.of("cantidadBombas", "P1.SQS", "tanque", "P8.TQ1000")));

        Map<String, Object> alternativa = new HashMap<>(
                itemSistema(Map.of("cantidadBombas", "P1.SQD", "accesoriosEspeciales", "P15.VR")));
        alternativa.put("relacion", "alternativa");
        alternativa.put("detallePuntual", "Entrega en obra");
        alternativa.put("bloquesExcluidos", List.of("nom_P15"));
        alternativa.put("detallesBloque", Map.of("nom_P1", "Con bomba de reserva"));
        JsonNode detalle = agregarItem(cotizacionId, alternativa).getBody();

        JsonNode item = detalle.get("items").get(1);
        assertThat(item.get("relacion").asText()).isEqualTo("alternativa_de");
        assertThat(item.get("numeroDisplay").asText()).isEqualTo("1b");
        assertThat(item.get("detallePuntual").asText()).isEqualTo("Entrega en obra");
        assertThat(item.get("titulo").asText()).startsWith("SISTEMA DE DOSIFICACIÓN SQD");
        assertThat(seccion(item, "nom_P15").get("incluido").asBoolean()).isFalse();
        assertThat(seccion(item, "nom_P1").get("detallePuntual").asText()).isEqualTo("Con bomba de reserva");
        assertThat(seccion(item, "nom_P1").get("titulo").asText()).isNotBlank();
    }

    @Test
    @DisplayName("El servidor rechaza una combinación que las reglas del nomenclador no permiten")
    void agregarItem_combinacionProhibida_retorna400() {
        Integer cotizacionId = crearCotizacion();

        ResponseEntity<JsonNode> resp = agregarItem(cotizacionId,
                itemSistema(Map.of("moduloConfig", "P3.M3", "accesoriosEspeciales", "P15.VR")));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody().get("error").asText()).contains("VR no aplica");
    }

    @Test
    @DisplayName("Actualizar un ítem reemplaza sus opciones y conserva los ajustes que se reenvían")
    void actualizarItem_reemplazaOpciones() {
        Integer cotizacionId = crearCotizacion();
        JsonNode creado = agregarItem(cotizacionId,
                itemSistema(Map.of("cantidadBombas", "P1.SQS", "tanque", "P8.TQ500"))).getBody();
        int itemId = creado.get("items").get(0).get("id").asInt();

        Map<String, Object> cambio = new HashMap<>(
                itemSistema(Map.of("cantidadBombas", "P1.SQD", "tanque", "P8.TQ1000")));
        cambio.put("bloquesExcluidos", List.of("nom_P8"));
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/cotizaciones/" + cotizacionId + "/items/" + itemId, HttpMethod.PUT,
                new HttpEntity<>(cambio, headersConToken(tecnicoAToken)), JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode item = resp.getBody().get("items").get(0);
        assertThat(item.get("opciones").get("cantidadBombas").asText()).isEqualTo("P1.SQD");
        assertThat(item.get("titulo").asText()).contains("SQD").contains("TQ1000");
        assertThat(seccion(item, "nom_P8").get("incluido").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("Duplicar conserva las secciones excluidas y las condiciones de operación")
    void duplicar_conservaAjustes() {
        HttpHeaders headers = headersConToken(tecnicoAToken);
        Integer cotizacionId = crearCotizacion();
        restTemplate.exchange("/api/v1/cotizaciones/" + cotizacionId + "/encabezado", HttpMethod.PUT,
                new HttpEntity<>(Map.of("garantiaIncluida", true, "condiciones", List.of(Map.of(
                        "parametroId", "caudalMax", "valor", 10, "parametro", "Caudal máximo",
                        "valorTexto", "10 l/h"))), headers), JsonNode.class);
        Map<String, Object> item = new HashMap<>(itemSistema(Map.of("cantidadBombas", "P1.SQS", "tanque", "P8.TQ500")));
        item.put("bloquesExcluidos", List.of("nom_P8"));
        agregarItem(cotizacionId, item);

        Integer copiaId = restTemplate.exchange("/api/v1/cotizaciones/" + cotizacionId + "/duplicar",
                HttpMethod.POST, new HttpEntity<>(headers), JsonNode.class).getBody().get("id").asInt();
        JsonNode copia = restTemplate.exchange("/api/v1/cotizaciones/" + copiaId,
                HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class).getBody();

        assertThat(copia.get("condiciones").get(0).get("valorTexto").asText()).isEqualTo("10 l/h");
        assertThat(seccion(copia.get("items").get(0), "nom_P8").get("incluido").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("Resolver un ítem avisa lo que falta elegir y lo que ya no existe en el catálogo")
    void resolverItem_devuelveAvisos() {
        Map<String, Object> input = Map.of("plantillaId", "SQ",
                "opciones", Map.of("cantidadBombas", "P1.SQS", "tanque", "P8.YA_NO_ESTA"));

        JsonNode resuelto = restTemplate.exchange("/api/v1/resolucion/item", HttpMethod.POST,
                new HttpEntity<>(input, headersConToken(tecnicoAToken)), JsonNode.class).getBody();

        List<String> avisos = new ArrayList<>();
        resuelto.get("avisos").forEach(a -> avisos.add(a.asText()));
        assertThat(avisos).anyMatch(a -> a.contains("P8.YA_NO_ESTA ya no existe"));
        assertThat(avisos).anyMatch(a -> a.startsWith("Sin elegir:") && a.contains("Tanque"));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Integer crearCotizacion() {
        return restTemplate.exchange("/api/v1/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(Map.of("origen", "nueva", "clienteId", clienteId), headersConToken(tecnicoAToken)),
                JsonNode.class).getBody().get("id").asInt();
    }

    private Map<String, Object> itemSistema(Map<String, String> opciones) {
        return Map.of("plantillaId", "SQ", "cantidad", 1, "opciones", opciones);
    }

    private ResponseEntity<JsonNode> agregarItem(Integer cotizacionId, Map<String, Object> item) {
        return restTemplate.exchange("/api/v1/cotizaciones/" + cotizacionId + "/items", HttpMethod.POST,
                new HttpEntity<>(item, headersConToken(tecnicoAToken)), JsonNode.class);
    }

    private JsonNode seccion(JsonNode item, String bloqueId) {
        for (JsonNode bloque : item.get("bloques")) {
            if (bloqueId.equals(bloque.get("bloqueId").asText())) return bloque;
        }
        throw new AssertionError("El ítem no tiene la sección " + bloqueId);
    }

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
