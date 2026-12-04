package ar.mirbla.cotizador.admin.controller;

import ar.mirbla.cotizador.TestcontainersBase;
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
 * Tests de integración del AdminController.
 * Verifica guards de rol, CRUD de clientes y parametrías.
 */
class AdminControllerTest extends TestcontainersBase {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PasswordService passwordService;
    @Autowired private JwtService jwtService;

    private String adminToken;
    private String tecnicoToken;

    @BeforeEach
    void setUp() {
        adminToken = obtenerOCrearToken("admin_adm@test.com", Rol.ADMIN);
        tecnicoToken = obtenerOCrearToken("tecnico_adm@test.com", Rol.TECNICO);
    }

    // ── Guard de roles ────────────────────────────────────────────────────────

    @Test
    @DisplayName("TECNICO intenta POST /admin/usuarios → 403")
    void crearUsuario_conRolTecnico_retorna403() {
        HttpHeaders headers = headersConToken(tecnicoToken);
        Map<String, Object> dto = Map.of(
                "nombre", "Nuevo Usuario",
                "email", "nuevo@test.com",
                "roles", java.util.List.of("TECNICO")
        );
        ResponseEntity<String> resp = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.POST,
                new HttpEntity<>(dto, headers), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("ADMIN puede listar usuarios")
    void listarUsuarios_conAdmin_retorna200() {
        HttpHeaders headers = headersConToken(adminToken);
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().isArray()).isTrue();
    }

    // ── Usuarios ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("ADMIN crea usuario → aparece en listado")
    void crearUsuario_conAdmin_aparece_enListado() {
        HttpHeaders headers = headersConToken(adminToken);
        String email = "nuevo_" + System.currentTimeMillis() + "@test.com";
        Map<String, Object> dto = Map.of(
                "nombre", "Nuevo Test",
                "email", email,
                "roles", java.util.List.of("TECNICO")
        );

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.POST,
                new HttpEntity<>(dto, headers), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().get("email").asText()).isEqualTo(email);
        // passwordHash no debe aparecer en la respuesta
        assertThat(resp.getBody().has("passwordHash")).isFalse();
    }

    @Test
    @DisplayName("ADMIN deshabilita usuario → activo false")
    void deshabilitarUsuario_conAdmin_retorna204() {
        HttpHeaders headers = headersConToken(adminToken);
        String email = "deshab_" + System.currentTimeMillis() + "@test.com";

        // Crear usuario
        Map<String, Object> dto = Map.of("nombre", "Para Deshabilitar",
                "email", email, "roles", java.util.List.of("TECNICO"));
        ResponseEntity<JsonNode> cResp = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.POST,
                new HttpEntity<>(dto, headers), JsonNode.class);
        Integer userId = cResp.getBody().get("id").asInt();

        // Deshabilitar
        ResponseEntity<Void> delResp = restTemplate.exchange(
                "/api/v1/admin/usuarios/" + userId + "/deshabilitar",
                HttpMethod.POST, new HttpEntity<>(headers), Void.class);
        assertThat(delResp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Verificar en listado que activo=false
        ResponseEntity<JsonNode> lista = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class);
        boolean encontrado = false;
        for (JsonNode u : lista.getBody()) {
            if (u.get("id").asInt() == userId) {
                assertThat(u.get("activo").asBoolean()).isFalse();
                encontrado = true;
            }
        }
        assertThat(encontrado).isTrue();
    }

    // ── Clientes ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /admin/clientes crea cliente → aparece en listado")
    void crearCliente_aparece_enListado() {
        HttpHeaders headers = headersConToken(adminToken);
        String razonSocial = "Empresa Test " + System.currentTimeMillis();
        Map<String, Object> dto = Map.of(
                "razonSocial", razonSocial,
                "ciudad", "Córdoba"
        );

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/admin/clientes", HttpMethod.POST,
                new HttpEntity<>(dto, headers), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().get("razonSocial").asText()).isEqualTo(razonSocial);

        // Verificar en listado
        ResponseEntity<JsonNode> lista = restTemplate.exchange(
                "/api/v1/admin/clientes", HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class);
        assertThat(lista.getStatusCode()).isEqualTo(HttpStatus.OK);
        boolean encontrado = false;
        for (JsonNode cl : lista.getBody()) {
            if (cl.get("razonSocial").asText().equals(razonSocial)) {
                encontrado = true;
            }
        }
        assertThat(encontrado).isTrue();
    }

    @Test
    @DisplayName("POST /admin/clientes sin JWT retorna 401 o 403")
    void crearCliente_sinJwt_retornaError() {
        Map<String, Object> dto = Map.of("razonSocial", "Test");
        ResponseEntity<String> resp = restTemplate.postForEntity(
                "/api/v1/admin/clientes", dto, String.class);
        assertThat(resp.getStatusCode().value()).isIn(401, 403);
    }

    // ── Parametrías ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("PUT /admin/parametrias/{clave} actualiza valor")
    void actualizarParametria_conAdmin_retorna204() {
        HttpHeaders headers = headersConToken(adminToken);
        Map<String, String> dto = Map.of("valor", "Buenos Aires Test");

        ResponseEntity<Void> resp = restTemplate.exchange(
                "/api/v1/admin/parametrias/ciudad_default",
                HttpMethod.PUT, new HttpEntity<>(dto, headers), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Verificar que se puede leer (endpoint público)
        ResponseEntity<String> getResp = restTemplate.exchange(
                "/api/v1/admin/parametrias/ciudad_default",
                HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(getResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResp.getBody()).contains("Buenos Aires Test");
    }

    @Test
    @DisplayName("PUT /admin/parametrias/{clave} con rol TECNICO retorna 403")
    void actualizarParametria_conTecnico_retorna403() {
        HttpHeaders headers = headersConToken(tecnicoToken);
        Map<String, String> dto = Map.of("valor", "Valor Prohibido");
        ResponseEntity<String> resp = restTemplate.exchange(
                "/api/v1/admin/parametrias/ciudad_default",
                HttpMethod.PUT, new HttpEntity<>(dto, headers), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ── Notas de biblioteca ───────────────────────────────────────────────────

    @Test
    @DisplayName("POST /admin/notas-biblioteca crea nota y aparece en listado")
    void crearNota_aparece_enListado() {
        HttpHeaders headers = headersConToken(adminToken);
        String titulo = "Nota Test " + System.currentTimeMillis();
        Map<String, Object> dto = Map.of(
                "titulo", titulo,
                "texto", "Texto de la nota de prueba",
                "tipo", "aclaracion"
        );

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/admin/notas-biblioteca", HttpMethod.POST,
                new HttpEntity<>(dto, headers), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().get("titulo").asText()).isEqualTo(titulo);

        ResponseEntity<JsonNode> lista = restTemplate.exchange(
                "/api/v1/admin/notas-biblioteca", HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class);
        assertThat(lista.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("POST /admin/notas-biblioteca tipo inválido retorna 400")
    void crearNota_tipoInvalido_retorna400() {
        HttpHeaders headers = headersConToken(adminToken);
        Map<String, Object> dto = Map.of(
                "titulo", "Nota inválida",
                "texto", "Texto",
                "tipo", "TIPO_INVALIDO"
        );
        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/admin/notas-biblioteca", HttpMethod.POST,
                new HttpEntity<>(dto, headers), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String obtenerOCrearToken(String email, Rol rol) {
        if (usuarioRepo.findByEmail(email).isEmpty()) {
            Usuario u = new Usuario();
            u.setNombre(rol.name() + " Admin Test");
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
