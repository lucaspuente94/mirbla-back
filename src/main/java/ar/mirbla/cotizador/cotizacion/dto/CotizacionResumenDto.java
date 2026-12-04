package ar.mirbla.cotizador.cotizacion.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * DTO de resumen de cotización para el listado paginado.
 */
public record CotizacionResumenDto(
        Integer id,
        String referenciaInterna,
        String prNumero,
        short revision,
        LocalDate fecha,
        String estado,
        String tipoPropuesta,
        String alcance,
        ClienteRefDto cliente,
        ClienteRefDto clienteFinal,
        String proyecto,
        boolean esEditable,
        UsuarioRefDto creadoPor,
        long itemsCount,
        OffsetDateTime actualizadoAt,
        String motivoDevolucion,
        UsuarioRefDto asignadoA
) {
    public record ClienteRefDto(Integer id, String razonSocial) {}
    public record UsuarioRefDto(Integer id, String nombre) {}
}
