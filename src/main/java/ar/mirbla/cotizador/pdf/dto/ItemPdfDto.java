package ar.mirbla.cotizador.pdf.dto;

import java.util.List;

/**
 * Datos de un ítem para renderizar en el template PDF.
 *
 * @param etiqueta             número de display del ítem (ej. "1", "1A")
 * @param titulo               título del ítem ya resuelto
 * @param intro                párrafo de presentación del ítem; puede ser null
 * @param cantidad             cantidad de unidades
 * @param tag                  tag de ingeniería; puede ser null
 * @param detallePuntual       texto libre del vendedor; puede ser null
 * @param bloques              bloques resueltos incluidos del ítem
 * @param codigoConfiguracion  código de nomenclador generado; puede ser null
 * @param imagenUrl            data URI base64 de la imagen adjunta; null si no hay imagen o si el adjunto es un PDF
 * @param imagenClave          clave R2 del adjunto (imagen o PDF); null si no hay adjunto
 */
public record ItemPdfDto(
        String etiqueta,
        String titulo,
        String intro,
        short cantidad,
        String tag,
        String detallePuntual,
        List<BloquePdfDto> bloques,
        String codigoConfiguracion,
        String imagenUrl,
        String imagenClave
) {}
