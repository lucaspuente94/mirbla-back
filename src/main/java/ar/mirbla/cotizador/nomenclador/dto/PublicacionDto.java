package ar.mirbla.cotizador.nomenclador.dto;

import java.time.OffsetDateTime;

public record PublicacionDto(long id, OffsetDateTime fecha, String usuario, String nota) {}
