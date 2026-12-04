package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;

/**
 * DTO de un nodo del árbol de opciones del nomenclador.
 * Incluye los hijos directos para construir el árbol en el frontend.
 */
public record OpcionSistemaDto(
        String id,
        String padreId,
        short posicion,
        short nivel,
        String nombreClave,
        String codigo,
        String etiqueta,
        String textoPdf,
        Integer valorNumerico,
        short orden,
        List<OpcionSistemaDto> hijos
) {}
