package ar.mirbla.cotizador.nomenclador.dto;

import jakarta.validation.constraints.Size;

public record PublicarRequestDto(@Size(max = 300) String nota) {}
