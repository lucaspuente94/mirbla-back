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
        String contacto,
        Integer asignadoAId,
        String proyecto,
        String introGenerada,
        String textoPuenteGenerado,
        String introEditada,
        String textoPuenteEditado,
        boolean garantiaIncluida,
        boolean garantiaManual,
        String unidadPresion,
        String unidadCaudal,
        List<Map<String, Object>> condiciones,
        boolean esEditable,
        CotizacionResumenDto.UsuarioRefDto creadoPor,
        List<ItemDetalleDto> items,
        List<NotaDto> notas,
        OffsetDateTime creadoAt,
        OffsetDateTime actualizadoAt,
        String motivoDevolucion,
        CotizacionResumenDto.UsuarioRefDto asignadoA
) {

    public record ItemDetalleDto(
            Integer id,
            short orden,
            String numeroDisplay,
            String relacion,
            Integer itemPadreId,
            String plantillaId,
            String titulo,
            String intro,
            short cantidad,
            String tag,
            String detallePuntual,
            String codigoConfiguracionGenerado,
            String bombaFamiliaId,
            String bombaModeloId,
            Integer bombaGolpes,
            String bombaCabezalCodigo,
            Map<String, String> opciones,
            Map<String, Object> campos,
            List<BloqueResueltoDetalleDto> bloques,
            String correccionPedida,
            String imagenClave,
            String imagenUrl
    ) {}

    public record BloqueResueltoDetalleDto(
            Integer id,
            String bloqueId,
            String titulo,
            short orden,
            boolean incluido,
            String textoResuelto,
            String detallePuntual,
            String flags,
            String textoEditado,
            boolean esEditado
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
