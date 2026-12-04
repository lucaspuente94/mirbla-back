package ar.mirbla.cotizador.auth.controller;

import ar.mirbla.cotizador.TestcontainersBase;
import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.RefreshTokenRevocadoRepository;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.shared.service.PasswordService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración del AuthController con Testcontainers PostgreSQL.
 */
class AuthControllerTest extends TestcontainersBase {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UsuarioRepository usuarioRepo;

    @Autowired
    private RefreshTokenRevocadoRepository revocadoRepo;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String EMAIL = "test@mirbla.com";
    private static final String PASSWORD = "password123";

    @BeforeEach
    void setUp() {
        // Eliminar usuario de test previo si existe (primero sus tokens revocados por FK)
        usuarioRepo.findByEmail(EMAIL).ifPresent(u -> {
            revocadoRepo.deleteAll(
                revocadoRepo.findAll().stream()
                    .filter(t -> t.getUsuarioId().equals(u.getId()))
                    .toList()
            );
            usuarioRepo.delete(u);
        });

        // Crear usuario de prueba
        Usuario u = new Usuario();
        u.setNombre("Test User");
        u.setEmail(EMAIL);
        u.setPasswordHash(passwordService.hash(PASSWORD));
        u.setRol(Rol.TECNICO);
        u.setActivo(true);
        usuarioRepo.save(u);
    }

    @Test
    @DisplayName("Login correcto retorna 200 con JWT válido")
    void login_correcto_retornaJwt() {
        Map<String, String> body = Map.of("email", EMAIL, "password", PASSWORD);

        ResponseEntity<Map> resp = restTemplate.postForEntity(
                "/api/v1/auth/login", body, Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("accessToken");
        assertThat(resp.getBody()).containsKey("refreshToken");
        assertThat(resp.getBody()).containsKey("email");

        String token = (String) resp.getBody().get("accessToken");
        assertThat(token).isNotBlank();
        // El token debe tener 3 partes separadas por punto
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    @DisplayName("Login con credenciales incorrectas retorna 401")
    void login_incorrecto_retorna401() {
        Map<String, String> body = Map.of("email", EMAIL, "password", "wrongpassword");

        ResponseEntity<Map> resp = restTemplate.postForEntity(
                "/api/v1/auth/login", body, Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("Login con email no existente retorna 401")
    void login_emailNoExistente_retorna401() {
        Map<String, String> body = Map.of("email", "noexiste@mirbla.com", "password", PASSWORD);

        ResponseEntity<Map> resp = restTemplate.postForEntity(
                "/api/v1/auth/login", body, Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("Refresh con token válido retorna nuevo token de acceso")
    void refresh_valido_retornaToken() {
        // Primero hacer login
        Map<String, String> loginBody = Map.of("email", EMAIL, "password", PASSWORD);
        ResponseEntity<Map> loginResp = restTemplate.postForEntity(
                "/api/v1/auth/login", loginBody, Map.class);
        String refreshToken = (String) loginResp.getBody().get("refreshToken");

        // Hacer refresh
        Map<String, String> refreshBody = Map.of("refreshToken", refreshToken);
        ResponseEntity<Map> refreshResp = restTemplate.postForEntity(
                "/api/v1/auth/refresh", refreshBody, Map.class);

        assertThat(refreshResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(refreshResp.getBody()).containsKey("accessToken");
        String nuevoToken = (String) refreshResp.getBody().get("accessToken");
        assertThat(nuevoToken).isNotBlank();
    }

    @Test
    @DisplayName("Refresh revocado (después de logout) retorna 401")
    void refresh_despuesDeLogout_retorna401() {
        // Login
        Map<String, String> loginBody = Map.of("email", EMAIL, "password", PASSWORD);
        ResponseEntity<Map> loginResp = restTemplate.postForEntity(
                "/api/v1/auth/login", loginBody, Map.class);
        String refreshToken = (String) loginResp.getBody().get("refreshToken");

        // Logout
        Map<String, String> logoutBody = Map.of("refreshToken", refreshToken);
        ResponseEntity<Void> logoutResp = restTemplate.postForEntity(
                "/api/v1/auth/logout", logoutBody, Void.class);
        assertThat(logoutResp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Intentar refresh con token revocado
        Map<String, String> refreshBody = Map.of("refreshToken", refreshToken);
        ResponseEntity<Map> refreshResp = restTemplate.postForEntity(
                "/api/v1/auth/refresh", refreshBody, Map.class);

        assertThat(refreshResp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("Acceso a endpoint protegido sin JWT retorna 403 o 401")
    void endpointProtegido_sinJwt_retornaError() {
        ResponseEntity<String> resp = restTemplate.getForEntity(
                "/api/v1/catalogo/arbol", String.class);

        assertThat(resp.getStatusCode().value()).isIn(401, 403);
    }

    @Test
    @DisplayName("Acceso a endpoint protegido con JWT válido es permitido")
    void endpointProtegido_conJwt_esPermitido() {
        // Login
        Map<String, String> loginBody = Map.of("email", EMAIL, "password", PASSWORD);
        ResponseEntity<Map> loginResp = restTemplate.postForEntity(
                "/api/v1/auth/login", loginBody, Map.class);
        String token = (String) loginResp.getBody().get("accessToken");

        // Llamar endpoint con JWT
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<String> resp = restTemplate.exchange(
                "/api/v1/catalogo/arbol", HttpMethod.GET, request, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("Login con payload inválido retorna 400")
    void login_payloadInvalido_retorna400() {
        Map<String, String> body = Map.of("email", "no-es-un-email", "password", "");

        ResponseEntity<Map> resp = restTemplate.postForEntity(
                "/api/v1/auth/login", body, Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
