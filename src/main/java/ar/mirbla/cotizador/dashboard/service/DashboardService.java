package ar.mirbla.cotizador.dashboard.service;

import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.dashboard.dto.DashboardDto;
import ar.mirbla.cotizador.dashboard.dto.DashboardDto.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** Arma los indicadores de inicio según el perfil. Los promedios y rankings miran los últimos 90 días. */
@Service
public class DashboardService {

    private static final String FILA = """
            SELECT c.id, c.referencia_interna, cl.razon_social, c.proyecto, c.estado, %s AS nota, %s AS dias
            FROM cotizacion c
            LEFT JOIN cliente cl ON cl.id = c.cliente_id
            LEFT JOIN usuario asignado ON asignado.id = c.asignado_a
            LEFT JOIN oferta_comercial oc ON oc.cotizacion_id = c.id
            """;
    private static final String DIAS_QUIETA = "EXTRACT(DAY FROM now() - c.actualizado_at)::int";
    private static final String PRIMER_ENVIO = """
            (SELECT MIN(a.creado_at) FROM auditoria a
              WHERE a.cotizacion_id = c.id AND a.estado_nuevo = 'pendiente_precio')""";
    private static final String GENERACION = """
            (SELECT MIN(a.creado_at) FROM auditoria a
              WHERE a.cotizacion_id = c.id AND a.estado_nuevo = 'generada')""";
    private static final String HORAS = "SELECT AVG(EXTRACT(EPOCH FROM (%s - %s)) / 3600) FROM cotizacion c WHERE %s >= now() - interval '90 days'";
    private static final RowMapper<FilaDto> A_FILA = (rs, i) -> new FilaDto(
            rs.getInt("id"), rs.getString("referencia_interna"), rs.getString("razon_social"),
            rs.getString("proyecto"), rs.getString("estado"), rs.getString("nota"), rs.getInt("dias"));
    private static final RowMapper<ConteoDto> A_CONTEO = (rs, i) -> new ConteoDto(rs.getString(1), rs.getInt(2));

    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarioRepo;

    public DashboardService(JdbcTemplate jdbc, UsuarioRepository usuarioRepo) {
        this.jdbc = jdbc;
        this.usuarioRepo = usuarioRepo;
    }

    @Transactional(readOnly = true)
    public DashboardDto paraUsuario(String email) {
        Usuario u = usuarioRepo.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado: " + email));
        boolean admin = u.hasRol(Rol.ADMIN);
        return new DashboardDto(
                u.hasRol(Rol.TECNICO) ? tecnico(u.getId()) : null,
                u.hasRol(Rol.COMERCIAL) || admin ? comercial() : null,
                admin ? general() : null);
    }

    private TecnicoDto tecnico(Integer usuarioId) {
        List<FilaDto> paraCorregir = jdbc.query(
                FILA.formatted("COALESCE('Para ' || asignado.nombre, 'Sin tomar') || ': ' || c.motivo_devolucion", DIAS_QUIETA) + """
                        WHERE c.estado = 'en_revision'
                          AND (c.asignado_a = ? OR c.asignado_a IS NULL OR c.creado_por = ?)
                        ORDER BY c.actualizado_at""", A_FILA, usuarioId, usuarioId);
        List<FilaDto> borradores = jdbc.query(
                FILA.formatted("NULL", DIAS_QUIETA) + """
                        WHERE c.estado = 'borrador_tecnico' AND c.creado_por = ?
                        ORDER BY c.actualizado_at LIMIT 8""", A_FILA, usuarioId);
        String delMes = """
                SELECT COUNT(*) FROM auditoria a JOIN cotizacion c ON c.id = a.cotizacion_id
                WHERE c.creado_por = ? AND a.creado_at >= date_trunc('month', now()) AND\s""";
        int enviadas = contar(delMes + "a.estado_anterior = 'borrador_tecnico' AND a.estado_nuevo = 'pendiente_precio'", usuarioId);
        int devueltas = contar(delMes + "a.evento = 'devolucion'", usuarioId);
        Double horasArmado = jdbc.queryForObject(
                HORAS.formatted(PRIMER_ENVIO, "c.creado_at", PRIMER_ENVIO) + " AND c.creado_por = ?", Double.class, usuarioId);
        return new TecnicoDto(paraCorregir, borradores, enviadas, devueltas, horasArmado);
    }

    private ComercialDto comercial() {
        List<FilaDto> pendientes = jdbc.query(
                FILA.formatted("NULL", DIAS_QUIETA) + "WHERE c.estado = 'pendiente_precio' ORDER BY c.actualizado_at LIMIT 10", A_FILA);
        List<MontoDto> montoMes = jdbc.query("""
                SELECT CAST(oc.moneda AS text), SUM(pi.precio_unitario * i.cantidad), COUNT(DISTINCT c.id)
                FROM cotizacion c
                JOIN oferta_comercial oc ON oc.cotizacion_id = c.id
                JOIN precio_item pi ON pi.oferta_comercial_id = oc.id AND pi.incluido_en_total AND pi.precio_unitario IS NOT NULL
                JOIN item i ON i.id = pi.item_id
                WHERE c.estado = 'generada' AND %s >= date_trunc('month', now())
                GROUP BY oc.moneda ORDER BY 2 DESC""".formatted(GENERACION),
                (rs, i) -> new MontoDto(rs.getString(1), rs.getBigDecimal(2), rs.getInt(3)));
        String vence = "(c.fecha + oc.validez_dias)";
        List<FilaDto> porVencer = jdbc.query(
                FILA.formatted("to_char(" + vence + ", 'DD/MM/YYYY')", "(" + vence + " - current_date)") + """
                        WHERE c.estado = 'generada' AND oc.validez_dias IS NOT NULL
                          AND %s BETWEEN current_date AND current_date + 7
                        ORDER BY %s""".formatted(vence, vence), A_FILA);
        return new ComercialDto(pendientes,
                contar("SELECT COUNT(*) FROM cotizacion WHERE estado = 'en_proceso_comercial'"),
                contar("SELECT COUNT(*) FROM cotizacion WHERE estado = 'lista_para_generar'"),
                montoMes,
                jdbc.queryForObject(HORAS.formatted(GENERACION, PRIMER_ENVIO, GENERACION), Double.class),
                porVencer);
    }

    private GeneralDto general() {
        Map<String, Integer> porEstado = new LinkedHashMap<>();
        jdbc.query("SELECT estado, COUNT(*) FROM cotizacion GROUP BY estado",
                rs -> { porEstado.put(rs.getString(1), rs.getInt(2)); });
        List<ConteoDto> productos = jdbc.query("""
                SELECT ps.nombre, COUNT(*) FROM item i
                JOIN plantilla_sistema ps ON ps.id = i.plantilla_id
                JOIN cotizacion c ON c.id = i.cotizacion_id
                WHERE c.creado_at >= now() - interval '90 days'
                GROUP BY ps.nombre ORDER BY 2 DESC, 1 LIMIT 5""", A_CONTEO);
        List<ConteoDto> clientes = jdbc.query("""
                SELECT cl.razon_social, COUNT(*) FROM cotizacion c
                JOIN cliente cl ON cl.id = c.cliente_id
                WHERE c.creado_at >= now() - interval '90 days'
                GROUP BY cl.razon_social ORDER BY 2 DESC, 1 LIMIT 5""", A_CONTEO);
        List<DevolucionesDto> devoluciones = jdbc.query("""
                SELECT u.nombre,
                       COUNT(*) FILTER (WHERE a.estado_anterior = 'borrador_tecnico' AND a.estado_nuevo = 'pendiente_precio'),
                       COUNT(*) FILTER (WHERE a.evento = 'devolucion')
                FROM auditoria a
                JOIN cotizacion c ON c.id = a.cotizacion_id
                JOIN usuario u ON u.id = c.creado_por
                WHERE a.creado_at >= now() - interval '90 days'
                GROUP BY u.nombre HAVING COUNT(*) FILTER (WHERE a.estado_nuevo = 'pendiente_precio') > 0
                ORDER BY 3 DESC, 1""",
                (rs, i) -> new DevolucionesDto(rs.getString(1), rs.getInt(2), rs.getInt(3)));
        List<MotivoDto> motivos = jdbc.query("""
                SELECT c.id, c.referencia_interna, a.detalle ->> 'motivo', to_char(a.creado_at, 'DD/MM/YYYY')
                FROM auditoria a JOIN cotizacion c ON c.id = a.cotizacion_id
                WHERE a.evento = 'devolucion'
                ORDER BY a.creado_at DESC LIMIT 5""",
                (rs, i) -> new MotivoDto(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
        return new GeneralDto(porEstado,
                jdbc.queryForObject(HORAS.formatted(PRIMER_ENVIO, "c.creado_at", PRIMER_ENVIO), Double.class),
                jdbc.queryForObject(HORAS.formatted(GENERACION, PRIMER_ENVIO, GENERACION), Double.class),
                jdbc.queryForObject(HORAS.formatted(GENERACION, "c.creado_at", GENERACION), Double.class),
                productos, clientes, devoluciones, motivos);
    }

    private int contar(String sql, Object... parametros) {
        Integer n = jdbc.queryForObject(sql, Integer.class, parametros);
        return n == null ? 0 : n;
    }
}
