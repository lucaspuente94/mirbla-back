package ar.mirbla.cotizador.resolucion.dto;

import java.math.BigDecimal;
import java.util.List;

public record SugerenciaBombaInputDto(
        BigDecimal caudalMin,
        BigDecimal caudalMax,
        BigDecimal presionBar,
        List<String> familiasPermitidas
) {}
