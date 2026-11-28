package ar.mirbla.cotizador.cotizacion.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * DTO de detalle completo de cotización, incluye ítems con bloques resueltos y notas.
 */
public record CotizacionDetalleDto(
        Integer id,
        String referenciaInterna,
        String prNumero,
        short revision,
        LocalDate fecha,
        String ciudad,
        String estado,
        String tipoPropuesta,
        String alcance,
        CotizacionResumenDto.ClienteRefDto cliente,
        CotizacionResumenDto.ClienteRefDto clienteFinal,
        Integer contactoId,
        Integer asignadoAId,
        String proyecto,
        String introGenerada,
        String textoPuenteGenerado,
        boolean garantiaIncluida,
        boolean garantiaManual,
        String unidadPresion,
        String unidadCaudal,
        boolean esEditable,
        CotizacionResumenDto.UsuarioRefDto creadoPor,
        List<ItemDetalleDto> items,
        List<NotaDto> notas,
        OffsetDateTime creadoAt,
        OffsetDateTime actualizadoAt
) {

    public record ItemDetalleDto(
            Integer id,
            short orden,
            String numeroDisplay,
            String relacion,
            Integer itemPadreId,
            String plantillaId,
            short cantidad,
            String tag,
            String detallePuntual,
            String codigoConfiguracionGenerado,
            String bombaFamiliaId,
            String bombaModeloId,
            Integer bombaGolpes,
            String bombaCabezalCodigo,
            Map<String, String> opciones,
            List<BloqueResueltoDetalleDto> bloques
    ) {}

    public record BloqueResueltoDetalleDto(
            Integer id,
            String bloqueId,
            short orden,
            boolean incluido,
            String textoResuelto,
            String detallePuntual,
            String flags
    ) {}

    public record NotaDto(
            Integer id,
            String tipo,
            String origen,
            Integer notaBibliotecaId,
            String texto,
            short orden
    ) {}
}
