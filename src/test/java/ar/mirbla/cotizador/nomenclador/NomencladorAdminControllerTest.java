package ar.mirbla.cotizador.nomenclador;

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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;

class NomencladorAdminControllerTest extends TestcontainersBase {

    private static final String ADMIN = "/api/v1/admin/nomenclador";

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PasswordService passwordService;
    @Autowired private JwtService jwtService;

    private HttpHeaders admin;
    private HttpHeaders tecnico;

    @BeforeEach
    void setUp() {
        admin = headers("admin_nom@test.com", Rol.ADMIN);
        tecnico = headers("tecnico_nom@test.com", Rol.TECNICO);
    }

    @Test
    @DisplayName("La carga inicial trae los textos literales del xlsx")
    void cargaInicial_textosDelXlsx() {
        JsonNode nomenclador = get(ADMIN, admin).getBody();

        assertThat(nomenclador.get("posiciones")).hasSize(16);
        JsonNode fl50 = subcodigo(nomenclador, "Modelo de FL", "50");
        assertThat(fl50.get("descripcionCorta").asText())
                .isEqualTo("Para equipos de una bomba, señal para dosificación proporcional.");
        assertThat(fl50.get("descripcionComercial").asText()).startsWith("Modo de control con FL 50.");
        assertThat(codigo(nomenclador, "P6", "PE1").get("descripcionComercial").asText()).isEqualTo(
                "Señal de control: Se enciende el sistema con una señal eléctrica constante, "
                        + "y se apaga cuando no hay señal eléctrica.");
    }

    @Test
    @DisplayName("Editar un sub-código de una lista compartida cambia el texto en todos los códigos que la usan")
    void editarSubcodigoCompartido_impactaEnTodosLosCodigos() {
        JsonNode ts6 = subcodigo(get(ADMIN, admin).getBody(), "Tipo de cañería", "TS6");
        String original = ts6.get("descripcionComercial").asText();
        String editado = "MATERIALES: texto editado " + System.nanoTime();

        putSubcodigo(ts6, editado);
        try {
            JsonNode arbol = get("/api/v1/catalogo/opciones-sistema", tecnico).getBody();
            assertThat(List.of("P3.M1.TS6", "P3.M2.TS6", "P3.M3.TS6"))
                    .allSatisfy(id -> assertThat(nodo(arbol, id).get("textoPdf").asText()).isEqualTo(editado));
        } finally {
            putSubcodigo(ts6, original);
        }

        JsonNode ultimo = get(ADMIN + "/historial?size=1", admin).getBody().get("content").get(0);
        assertThat(ultimo.get("entidad").asText()).isEqualTo("subcodigo");
        assertThat(ultimo.get("usuario").asText()).isEqualTo("admin_nom@test.com");
    }

    @Test
    @DisplayName("Alta de código: aparece en la posición y repetirlo da 409")
    void crearCodigo_yDuplicado() {
        String codigo = "T" + (System.nanoTime() % 1_000_000);
        Map<String, Object> dto = Map.of("codigo", codigo, "descripcionCorta", "Código de prueba", "activo", true);

        ResponseEntity<JsonNode> alta = restTemplate.exchange(ADMIN + "/posiciones/P4/codigos",
                HttpMethod.POST, new HttpEntity<>(dto, admin), JsonNode.class);
        assertThat(alta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(alta.getBody().get("id").asText()).isEqualTo("P4." + codigo);

        ResponseEntity<JsonNode> repetido = restTemplate.exchange(ADMIN + "/posiciones/P4/codigos",
                HttpMethod.POST, new HttpEntity<>(dto, admin), JsonNode.class);
        assertThat(repetido.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        Map<String, Object> baja = new HashMap<>(dto);
        baja.put("activo", false);
        restTemplate.exchange(ADMIN + "/codigos/P4." + codigo, HttpMethod.PUT,
                new HttpEntity<>(baja, admin), JsonNode.class);
        JsonNode arbol = get("/api/v1/catalogo/opciones-sistema", tecnico).getBody();
        assertThat(nodo(arbol, "P4." + codigo)).isNull();
    }

    @Test
    @DisplayName("Un técnico no puede administrar el nomenclador pero sí leer las reglas")
    void tecnico_soloLectura() {
        assertThat(get(ADMIN, tecnico).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> reglas = get("/api/v1/catalogo/nomenclador/reglas", tecnico);
        assertThat(reglas.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reglas.getBody()).anySatisfy(r -> {
            assertThat(r.get("objetivo").asText()).isEqualTo("P9.NMV");
            assertThat(r.get("codigos").get(0).asText()).isEqualTo("TQ50");
        });
    }

    private void putSubcodigo(JsonNode subcodigo, String descripcionComercial) {
        Map<String, Object> dto = Map.of(
                "descripcionCorta", subcodigo.get("descripcionCorta").asText(),
                "descripcionComercial", descripcionComercial,
                "activo", true);
        ResponseEntity<JsonNode> resp = restTemplate.exchange(ADMIN + "/subcodigos/" + subcodigo.get("id").asInt(),
                HttpMethod.PUT, new HttpEntity<>(dto, admin), JsonNode.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private ResponseEntity<JsonNode> get(String url, HttpHeaders headers) {
        return restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
    }

    private static JsonNode subcodigo(JsonNode nomenclador, String lista, String codigo) {
        return StreamSupport.stream(nomenclador.get("listas").spliterator(), false)
                .filter(l -> l.get("nombre").asText().equals(lista))
                .flatMap(l -> StreamSupport.stream(l.get("subcodigos").spliterator(), false))
                .filter(s -> s.get("codigo").asText().equals(codigo))
                .findFirst().orElseThrow();
    }

    private static JsonNode codigo(JsonNode nomenclador, String posicionId, String codigo) {
        return StreamSupport.stream(nomenclador.get("posiciones").spliterator(), false)
                .filter(p -> p.get("id").asText().equals(posicionId))
                .flatMap(p -> StreamSupport.stream(p.get("codigos").spliterator(), false))
                .filter(c -> c.get("codigo").asText().equals(codigo))
                .findFirst().orElseThrow();
    }

    private static JsonNode nodo(JsonNode nodos, String id) {
        for (JsonNode n : nodos) {
            if (n.get("id").asText().equals(id)) return n;
            JsonNode enHijos = nodo(n.get("hijos"), id);
            if (enHijos != null) return enHijos;
        }
        return null;
    }

    private HttpHeaders headers(String email, Rol rol) {
        if (usuarioRepo.findByEmail(email).isEmpty()) {
            Usuario u = new Usuario();
            u.setNombre(rol.name() + " Test");
            u.setEmail(email);
            u.setPasswordHash(passwordService.hash("test123"));
            u.setRol(rol);
            u.setActivo(true);
            usuarioRepo.save(u);
        }
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(jwtService.generarToken(usuarioRepo.findByEmail(email).orElseThrow()));
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }
}
