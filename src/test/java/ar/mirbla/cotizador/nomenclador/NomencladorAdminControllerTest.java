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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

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
            assertThat(nodo(arbolPublicado(), "P3.M1.TS6").get("textoPdf").asText())
                    .as("el borrador no llega a los cotizadores hasta publicar").isEqualTo(original);
            assertThat(get(ADMIN + "/publicacion", admin).getBody().get("pendiente").asBoolean()).isTrue();

            publicar();
            JsonNode arbol = arbolPublicado();
            assertThat(List.of("P3.M1.TS6", "P3.M2.TS6", "P3.M3.TS6"))
                    .allSatisfy(id -> assertThat(nodo(arbol, id).get("textoPdf").asText()).isEqualTo(editado));
            assertThat(get(ADMIN + "/publicacion", admin).getBody().get("pendiente").asBoolean()).isFalse();
        } finally {
            putSubcodigo(ts6, original);
            publicar();
        }

        JsonNode historial = get(ADMIN + "/historial?size=5", admin).getBody().get("content");
        assertThat(historial).anySatisfy(cambio -> {
            assertThat(cambio.get("entidad").asText()).isEqualTo("subcodigo");
            assertThat(cambio.get("usuario").asText()).isEqualTo("admin_nom@test.com");
        });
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

        publicar();
        assertThat(nodo(arbolPublicado(), "P4." + codigo)).isNotNull();

        Map<String, Object> baja = new HashMap<>(dto);
        baja.put("activo", false);
        restTemplate.exchange(ADMIN + "/codigos/P4." + codigo, HttpMethod.PUT,
                new HttpEntity<>(baja, admin), JsonNode.class);
        publicar();
        assertThat(nodo(arbolPublicado(), "P4." + codigo)).isNull();

        assertThat(restTemplate.exchange(ADMIN + "/codigos/P4." + codigo, HttpMethod.DELETE,
                new HttpEntity<>(admin), Void.class).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        publicar();
    }

    @Test
    @DisplayName("Descartar el borrador deja el nomenclador como la última publicación")
    void descartar_vuelveALoPublicado() {
        Map<String, Object> nueva = Map.of("etiqueta", "Posición de prueba", "seleccion", "unica", "activo", true);
        ResponseEntity<JsonNode> alta = restTemplate.exchange(ADMIN + "/posiciones", HttpMethod.POST,
                new HttpEntity<>(nueva, admin), JsonNode.class);
        assertThat(alta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(alta.getBody().get("id").asText()).isEqualTo("P17");
        assertThat(get(ADMIN + "/publicacion", admin).getBody().get("pendiente").asBoolean()).isTrue();

        assertThat(post(ADMIN + "/descartar", null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(get(ADMIN, admin).getBody().get("posiciones")).hasSize(16);
        assertThat(get(ADMIN + "/publicacion", admin).getBody().get("pendiente").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("Una posición se borra con sus códigos, salvo que la use una regla")
    void eliminarPosicion() {
        Map<String, Object> nueva = Map.of("etiqueta", "Posición a borrar", "seleccion", "unica", "activo", true);
        String id = post(ADMIN + "/posiciones", nueva).getBody().get("id").asText();
        post(ADMIN + "/posiciones/" + id + "/codigos",
                Map.of("codigo", "ZZ", "descripcionCorta", "Código de la posición a borrar", "activo", true));

        assertThat(borrar("/posiciones/" + id)).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get(ADMIN, admin).getBody().get("posiciones")).hasSize(16);
        assertThat(borrar("/posiciones/P1")).as("P1 aparece en reglas").isEqualTo(HttpStatus.CONFLICT);
        post(ADMIN + "/descartar", null);
    }

    @Test
    @DisplayName("Una lista de sub-códigos se borra solo si ningún código la usa")
    void eliminarLista() {
        int usada = StreamSupport.stream(get(ADMIN, admin).getBody().get("listas").spliterator(), false)
                .filter(l -> l.get("nombre").asText().equals("Tipo de cañería")).findFirst().orElseThrow().get("id").asInt();
        int libre = post(ADMIN + "/listas", Map.of("nombre", "Lista a borrar " + System.nanoTime())).getBody().get("id").asInt();
        post(ADMIN + "/listas/" + libre + "/subcodigos",
                Map.of("codigo", "Z1", "descripcionCorta", "Sub-código de la lista a borrar", "activo", true));

        assertThat(borrar("/listas/" + usada)).isEqualTo(HttpStatus.CONFLICT);
        assertThat(borrar("/listas/" + libre)).isEqualTo(HttpStatus.NO_CONTENT);
        post(ADMIN + "/descartar", null);
    }

    @Test
    @DisplayName("La vista previa arma el código y los textos con una combinación de ejemplo")
    void vistaPrevia_codigoYSecciones() {
        JsonNode nomenclador = get(ADMIN, admin).getBody();
        Map<String, String> opciones = Map.of(
                claveDe(nomenclador, "P1"), "P1.SQD",
                claveDe(nomenclador, "P3"), "P3.M2.TS6");

        JsonNode vista = post(ADMIN + "/vista-previa", opciones).getBody();

        assertThat(vista.get("codigo").asText()).isEqualTo("SQD M2TS6");
        assertThat(vista.get("secciones")).extracting(s -> s.get("posicionId").asText()).contains("P1", "P3");
    }

    @Test
    @DisplayName("Un código usado por una regla no se puede renombrar ni borrar")
    void codigoConRegla_noSeRenombraNiBorra() {
        JsonNode vr = codigo(get(ADMIN, admin).getBody(), "P15", "VR");
        Map<String, Object> renombre = Map.of("codigo", "VRX",
                "descripcionCorta", vr.get("descripcionCorta").asText(), "activo", true);

        assertThat(restTemplate.exchange(ADMIN + "/codigos/P15.VR", HttpMethod.PUT,
                new HttpEntity<>(renombre, admin), JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(restTemplate.exchange(ADMIN + "/codigos/P15.VR", HttpMethod.DELETE,
                new HttpEntity<>(admin), JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("Renombrar un código sin reglas cambia su id y conserva los textos")
    void renombrarCodigo() {
        String codigo = "R" + (System.nanoTime() % 1_000_000);
        Map<String, Object> dto = Map.of("codigo", codigo, "descripcionCorta", "Para renombrar", "activo", true);
        restTemplate.exchange(ADMIN + "/posiciones/P4/codigos", HttpMethod.POST,
                new HttpEntity<>(dto, admin), JsonNode.class);
        Map<String, Object> renombre = new HashMap<>(dto);
        renombre.put("codigo", codigo + "B");

        ResponseEntity<JsonNode> resp = restTemplate.exchange(ADMIN + "/codigos/P4." + codigo, HttpMethod.PUT,
                new HttpEntity<>(renombre, admin), JsonNode.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().get("id").asText()).isEqualTo("P4." + codigo + "B");
        assertThat(resp.getBody().get("descripcionCorta").asText()).isEqualTo("Para renombrar");
        post(ADMIN + "/descartar", null);
    }

    @Test
    @DisplayName("Excel: lo exportado se vuelve a importar sin cambios y un archivo inválido da 400")
    void excel_idaYVuelta() {
        byte[] exportado = restTemplate.exchange(ADMIN + "/exportar", HttpMethod.GET,
                new HttpEntity<>(admin), byte[].class).getBody();

        ResponseEntity<JsonNode> importado = importar(exportado);
        assertThat(importado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(importado.getBody().get("creados").asInt()).isZero();
        assertThat(importado.getBody().get("actualizados").asInt()).isZero();
        assertThat(importado.getBody().get("sinCambios").asInt()).isGreaterThan(100);

        assertThat(importar("no soy un excel".getBytes()).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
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

    private JsonNode arbolPublicado() {
        return get("/api/v1/catalogo/opciones-sistema", tecnico).getBody();
    }

    private void publicar() {
        assertThat(post(ADMIN + "/publicar", Map.of()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    private HttpStatusCode borrar(String ruta) {
        return restTemplate.exchange(ADMIN + ruta, HttpMethod.DELETE, new HttpEntity<>(admin), JsonNode.class)
                .getStatusCode();
    }

    private ResponseEntity<JsonNode> post(String url, Object cuerpo) {
        return restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(cuerpo, admin), JsonNode.class);
    }

    private ResponseEntity<JsonNode> importar(byte[] contenido) {
        HttpHeaders multipart = new HttpHeaders();
        multipart.addAll(admin);
        multipart.setContentType(MediaType.MULTIPART_FORM_DATA);
        MultiValueMap<String, Object> cuerpo = new LinkedMultiValueMap<>();
        cuerpo.add("archivo", new ByteArrayResource(contenido) {
            @Override
            public String getFilename() {
                return "nomenclador.xlsx";
            }
        });
        return restTemplate.exchange(ADMIN + "/importar", HttpMethod.POST,
                new HttpEntity<>(cuerpo, multipart), JsonNode.class);
    }

    private static String claveDe(JsonNode nomenclador, String posicionId) {
        return StreamSupport.stream(nomenclador.get("posiciones").spliterator(), false)
                .filter(p -> p.get("id").asText().equals(posicionId))
                .findFirst().orElseThrow().get("nombreClave").asText();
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
