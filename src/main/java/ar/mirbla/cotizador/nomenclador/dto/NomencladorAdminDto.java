package ar.mirbla.cotizador.nomenclador.dto;

import java.util.List;

/** Nomenclador completo para la pantalla de administración, incluyendo lo inactivo. */
public record NomencladorAdminDto(
        List<PosicionDto> posiciones,
        List<ListaSubDto> listas,
        List<ReglaDto> reglas
) {

    public record PosicionDto(
            String id,
            short numero,
            String nombreClave,
            String etiqueta,
            String seleccion,
            boolean activo,
            boolean obligatorio,
            List<CodigoDto> codigos
    ) {}

    public record CodigoDto(
            String id,
            String codigo,
            String descripcionCorta,
            String descripcionComercial,
            Integer valorNumerico,
            Integer listaSubId,
            short orden,
            boolean activo
    ) {}

    public record ListaSubDto(
            Integer id,
            String nombre,
            List<SubcodigoDto> subcodigos
    ) {}

    public record SubcodigoDto(
            Integer id,
            String codigo,
            String descripcionCorta,
            String descripcionComercial,
            Integer valorNumerico,
            short orden,
            boolean activo
    ) {}
}
