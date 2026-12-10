package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;

/**
 * Nodo del árbol del nomenclador que consume el configurador:
 * posición (nivel 1) → código (nivel 2) → sub-código (nivel 3).
 * {@code seleccion} solo viene en el nivel 1.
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
        String seleccion,
        boolean obligatorio,
        List<OpcionSistemaDto> hijos
) {}
