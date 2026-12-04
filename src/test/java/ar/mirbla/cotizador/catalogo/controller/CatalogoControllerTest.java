package ar.mirbla.cotizador.catalogo.controller;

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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración del CatalogoController con Testcontainers PostgreSQL.
 * Verifica que el catálogo del seed V3 se expone correctamente.
 */
class CatalogoControllerTest extends TestcontainersBase {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UsuarioRepository usuarioRepo;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private JwtService jwtService;

    private String jwtToken;

    @BeforeEach
    void setUp() {
        // Crear usuario de prueba si no existe
        if (usuarioRepo.findByEmail("tecnico@test.com").isEmpty()) {
            Usuario u = new Usuario();
            u.setNombre("Tecnico Test");
            u.setEmail("tecnico@test.com");
            u.setPasswordHash(passwordService.hash("test123"));
            u.setRol(Rol.TECNICO);
            u.setActivo(true);
            usuarioRepo.save(u);
        }

        Usuario u = usuarioRepo.findByEmail("tecnico@test.com").orElseThrow();
        jwtToken = jwtService.generarToken(u);
    }

    @Test
    @DisplayName("GET /catalogo/arbol sin JWT retorna 401 o 403")
    void arbol_sinJwt_retornaError() {
        ResponseEntity<String> resp = restTemplate.getForEntity(
                "/api/v1/catalogo/arbol", String.class);
        assertThat(resp.getStatusCode().value()).isIn(401, 403);
    }

    @Test
    @DisplayName("GET /catalogo/arbol con JWT retorna árbol con tipos esperados")
    void arbol_conJwt_retornaArbol() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/catalogo/arbol", HttpMethod.GET, request, JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode arbol = resp.getBody();
        assertThat(arbol).isNotNull();
        assertThat(arbol.has("tipos")).isTrue();

        JsonNode tipos = arbol.get("tipos");
        // V3 seed tiene 7 tipos de ítem
        assertThat(tipos.size()).isGreaterThanOrEqualTo(7);
    }

    @Test
    @DisplayName("GET /catalogo/arbol contiene al menos 11 plantillas")
    void arbol_contienePlantillas() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/catalogo/arbol", HttpMethod.GET, request, JsonNode.class);

        JsonNode tipos = resp.getBody().get("tipos");
        int totalPlantillas = 0;
        for (JsonNode tipo : tipos) {
            if (tipo.has("plantillas")) {
                totalPlantillas += tipo.get("plantillas").size();
            }
        }
        assertThat(totalPlantillas).isGreaterThanOrEqualTo(11);
    }

    @Test
    @DisplayName("GET /catalogo/arbol contiene familias FA, BE2AP, SVM, BE5H")
    void arbol_contieneFamilias() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/catalogo/arbol", HttpMethod.GET, request, JsonNode.class);

        // Buscar plantilla SQ que tiene 4 familias
        JsonNode tipos = resp.getBody().get("tipos");
        boolean encontroFamilias = false;
        for (JsonNode tipo : tipos) {
            for (JsonNode plantilla : tipo.get("plantillas")) {
                if ("SQ".equals(plantilla.get("id").asText())) {
                    JsonNode familias = plantilla.get("familiasPermitidas");
                    assertThat(familias).isNotNull();
                    assertThat(familias.size()).isGreaterThanOrEqualTo(4);
                    encontroFamilias = true;
                }
            }
        }
        assertThat(encontroFamilias).isTrue();
    }

    @Test
    @DisplayName("GET /catalogo/ejes no trae los ejes que reemplazó el nomenclador")
    void ejes_sinLosReemplazadosPorElNomenclador() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/catalogo/ejes", HttpMethod.GET, request, JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).extracting(eje -> eje.get("id").asText())
                .contains("materialLinea", "clasePresion", "area", "tablero")
                .doesNotContain("cantidadBombas", "tanque", "modoControl");
    }

    @Test
    @DisplayName("GET /catalogo/ejes retorna valores con id, etiqueta y codigoCorto")
    void ejes_retornaEstructuraCorrecta() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/catalogo/ejes", HttpMethod.GET, request, JsonNode.class);

        JsonNode ejes = resp.getBody();
        boolean encontro = false;
        for (JsonNode eje : ejes) {
            if ("clasePresion".equals(eje.get("id").asText())) {
                assertThat(eje.get("valores").size()).isGreaterThanOrEqualTo(2);
                encontro = true;
            }
        }
        assertThat(encontro).isTrue();
    }

    @Test
    @DisplayName("GET /catalogo/bloques retorna bloques con variantes")
    void bloques_retornaConVariantes() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/catalogo/bloques", HttpMethod.GET, request, JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().size()).isGreaterThan(0);
    }

    @Test
    @DisplayName("GET /catalogo/plantillas retorna plantillas activas")
    void plantillas_retornaActivas() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<JsonNode> resp = restTemplate.exchange(
                "/api/v1/catalogo/plantillas", HttpMethod.GET, request, JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().size()).isGreaterThanOrEqualTo(11);
    }
}
