package ar.mirbla.cotizador.shared.exception;

/**
 * Excepción de negocio para situaciones de conflicto (HTTP 409).
 * Usada cuando no se puede eliminar un recurso porque está referenciado,
 * o cuando se intenta una transición de estado inválida.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
