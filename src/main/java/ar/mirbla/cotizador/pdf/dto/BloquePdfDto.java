package ar.mirbla.cotizador.pdf.dto;

import java.util.List;
import java.util.Map;

/**
 * Datos de un bloque resuelto para renderizar en el template PDF.
 *
 * @param titulo        título del bloque del catálogo
 * @param incluido      si el bloque debe mostrarse
 * @param parrafos      lista de párrafos de texto
 * @param bullets       lista de viñetas con nivel y texto
 * @param detallePuntual nota puntual del vendedor; puede ser null
 * @param flagConfirmar si el bloque tiene la bandera "a confirmar"
 * @param flagImportante si el bloque va destacado como importante
 */
public record BloquePdfDto(
        String titulo,
        boolean incluido,
        List<String> parrafos,
        List<BulletPdfDto> bullets,
        String detallePuntual,
        boolean flagConfirmar,
        boolean flagImportante
) {

    /**
     * Viñeta con nivel de indentación y texto.
     *
     * @param nivel nivel de indentación (1, 2 o 3)
     * @param texto texto de la viñeta
     * @param confirmar si la viñeta queda "a confirmar"
     */
    public record BulletPdfDto(int nivel, String texto, boolean confirmar) {}
}
