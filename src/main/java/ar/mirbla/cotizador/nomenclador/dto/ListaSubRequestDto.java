package ar.mirbla.cotizador.nomenclador.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ListaSubRequestDto(@NotBlank @Size(max = 100) String nombre) {}
