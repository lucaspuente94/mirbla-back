package ar.mirbla.cotizador.comercial.dto;

import java.util.List;

/**
 * Devolución de Comercial al sector técnico.
 *
 * @param destino {@code autor} la deriva a quien la armó; {@code todos} la deja para que la tome cualquier técnico
 * @param items   ítems a corregir, cada uno con una nota opcional
 */
public record DevolverRequestDto(String motivo, String destino, List<CorreccionItemDto> items) {

    public record CorreccionItemDto(Integer itemId, String nota) {}
}
