package ar.mirbla.cotizador.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Indicadores de la pantalla de inicio. Cada bloque viene solo si el perfil del usuario lo usa.
 * Los promedios en horas son {@code null} cuando todavía no hay casos para calcularlos.
 */
public record DashboardDto(TecnicoDto tecnico, ComercialDto comercial, GeneralDto general) {

    /** {@code dias}: antigüedad sin movimiento, o días que faltan para vencer en {@code porVencer}. */
    public record FilaDto(Integer id, String referencia, String cliente, String proyecto,
                          String estado, String nota, int dias) {}

    public record TecnicoDto(List<FilaDto> paraCorregir, List<FilaDto> borradores,
                             int enviadasMes, int devueltasMes, Double horasArmado) {}

    public record MontoDto(String moneda, BigDecimal total, int ofertas) {}

    public record ComercialDto(List<FilaDto> pendientes, int enProceso, int listas,
                               List<MontoDto> montoMes, Double horasCiclo, List<FilaDto> porVencer) {}

    public record ConteoDto(String nombre, int cantidad) {}

    public record DevolucionesDto(String tecnico, int enviadas, int devueltas) {}

    public record MotivoDto(Integer cotizacionId, String referencia, String motivo, String fecha) {}

    public record GeneralDto(Map<String, Integer> porEstado, Double horasTecnico, Double horasComercial,
                             Double horasTotal, List<ConteoDto> productos, List<ConteoDto> clientes,
                             List<DevolucionesDto> devoluciones, List<MotivoDto> motivos) {}
}
