package ar.mirbla.cotizador.nomenclador.service;

import ar.mirbla.cotizador.catalogo.dto.OpcionSistemaDto;
import ar.mirbla.cotizador.nomenclador.dto.EstadoPublicacionDto;
import ar.mirbla.cotizador.nomenclador.dto.PublicacionDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Las tablas {@code nomenclador_*} son el borrador; el configurador y la oferta leen la
 * última fila de {@code nomenclador_publicacion}.
 */
@Service
@Transactional
public class NomencladorPublicacionService {

    private static final List<String> TABLAS_EN_ORDEN_DE_CARGA = List.of(
            "nomenclador_posicion", "nomenclador_lista_sub", "nomenclador_subcodigo",
            "nomenclador_codigo", "nomenclador_regla");

    private static final String SQL_DATOS_BORRADOR = TABLAS_EN_ORDEN_DE_CARGA.stream()
            .map(t -> "'%s', (SELECT coalesce(jsonb_agg(to_jsonb(t) ORDER BY t.id), '[]'::jsonb) FROM %s t)"
                    .formatted(t, t))
            .collect(java.util.stream.Collectors.joining(", ", "SELECT jsonb_build_object(", ")"));

    private static final String SQL_ULTIMA = "SELECT %s FROM nomenclador_publicacion ORDER BY id DESC LIMIT 1";

    private static final RowMapper<PublicacionDto> PUBLICACION = (rs, i) -> new PublicacionDto(
            rs.getLong("id"), rs.getObject("fecha", OffsetDateTime.class),
            rs.getString("usuario"), rs.getString("nota"));

    private final JdbcTemplate jdbc;
    private final EntityManager entityManager;
    private final NomencladorConsultaService consultaService;
    private final ObjectMapper objectMapper;

    public NomencladorPublicacionService(JdbcTemplate jdbc, EntityManager entityManager,
                                         NomencladorConsultaService consultaService, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.entityManager = entityManager;
        this.consultaService = consultaService;
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void publicarCargaInicial() {
        if (jdbc.queryForObject("SELECT count(*) FROM nomenclador_publicacion", Long.class) == 0) {
            publicar("Carga inicial del BT.0001", "sistema");
        }
    }

    @Transactional(readOnly = true)
    public List<OpcionSistemaDto> arbol() {
        return leer(jdbc.queryForObject(SQL_ULTIMA.formatted("arbol::text"), String.class), new TypeReference<>() {});
    }

    @Transactional(readOnly = true)
    public List<ReglaDto> reglas() {
        return leer(jdbc.queryForObject(SQL_ULTIMA.formatted("reglas::text"), String.class), new TypeReference<>() {});
    }

    @Transactional(readOnly = true)
    public EstadoPublicacionDto estado() {
        boolean pendiente = Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT (" + SQL_DATOS_BORRADOR + ") IS DISTINCT FROM (" + SQL_ULTIMA.formatted("datos") + ")",
                Boolean.class));
        return new EstadoPublicacionDto(pendiente, versiones(1).get(0));
    }

    @Transactional(readOnly = true)
    public List<PublicacionDto> versiones(int cuantas) {
        return jdbc.query(
                "SELECT id, fecha, usuario, nota FROM nomenclador_publicacion ORDER BY id DESC LIMIT ?",
                PUBLICACION, cuantas);
    }

    public void publicar(String nota, String usuario) {
        entityManager.flush();
        Long id = jdbc.queryForObject(
                "INSERT INTO nomenclador_publicacion (usuario, nota, arbol, reglas, datos) "
                        + "VALUES (?, ?, ?::jsonb, ?::jsonb, (" + SQL_DATOS_BORRADOR + ")) RETURNING id",
                Long.class, usuario, nota == null || nota.isBlank() ? null : nota.trim(),
                escribir(consultaService.arbolBorrador()), escribir(consultaService.reglas()));
        // Las cotizaciones anteriores a guardar el título de cada sección lo toman de acá al generar el PDF.
        jdbc.update("INSERT INTO bloque (id, titulo, tipo_bloque, especial, orden_sugerido) "
                + "SELECT 'nom_' || id, etiqueta, 'especial', 'nomenclador', 100 + numero FROM nomenclador_posicion "
                + "ON CONFLICT (id) DO UPDATE SET titulo = EXCLUDED.titulo");
        registrar(id, "publicacion", usuario);
    }

    public void descartarBorrador(String usuario) {
        restaurar(versiones(1).get(0).id(), usuario);
    }

    // Una publicación anterior a que se agregara una columna no la trae: se completa con el default de la tabla.
    private String columnasCompletandoDefaults(String tabla) {
        return String.join(", ", jdbc.query(
                "SELECT column_name, column_default FROM information_schema.columns "
                        + "WHERE table_schema = current_schema() AND table_name = ? ORDER BY ordinal_position",
                (rs, i) -> rs.getString("column_default") == null
                        ? "r." + rs.getString("column_name")
                        : "coalesce(r.%s, %s)".formatted(rs.getString("column_name"), rs.getString("column_default")),
                tabla));
    }

    /** Deja el borrador igual a una publicación; no publica. */
    public void restaurar(long publicacionId, String usuario) {
        if (jdbc.queryForObject("SELECT count(*) FROM nomenclador_publicacion WHERE id = ?",
                Long.class, publicacionId) == 0) {
            throw new NoSuchElementException("Publicación no encontrada: " + publicacionId);
        }
        entityManager.flush();
        TABLAS_EN_ORDEN_DE_CARGA.reversed().forEach(tabla -> jdbc.update("DELETE FROM " + tabla));
        TABLAS_EN_ORDEN_DE_CARGA.forEach(tabla -> jdbc.update(
                "INSERT INTO %s SELECT %s FROM jsonb_populate_recordset(null::%s, "
                        .formatted(tabla, columnasCompletandoDefaults(tabla), tabla)
                        + "(SELECT datos -> ? FROM nomenclador_publicacion WHERE id = ?)) r",
                tabla, publicacionId));
        entityManager.clear();
        registrar(publicacionId, "restauracion", usuario);
    }

    private void registrar(long publicacionId, String accion, String usuario) {
        jdbc.update("INSERT INTO nomenclador_historial (entidad, entidad_id, accion, usuario) VALUES (?, ?, ?, ?)",
                "publicacion", String.valueOf(publicacionId), accion, usuario);
    }

    private <T> T leer(String json, TypeReference<T> tipo) {
        try {
            return objectMapper.readValue(json, tipo);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("La publicación del nomenclador no se puede leer", e);
        }
    }

    private String escribir(Object valor) {
        return objectMapper.valueToTree(valor).toString();
    }
}
