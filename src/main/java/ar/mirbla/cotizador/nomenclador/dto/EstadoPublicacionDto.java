package ar.mirbla.cotizador.nomenclador.dto;

/** {@code pendiente}: el borrador difiere de lo que hoy ven los cotizadores. */
public record EstadoPublicacionDto(boolean pendiente, PublicacionDto ultima) {}
