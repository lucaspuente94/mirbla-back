package ar.mirbla.cotizador.shared.exception;

/**
 * Ingreso bloqueado por acumulación de intentos fallidos (HTTP 429).
 */
public class DemasiadosIntentosException extends RuntimeException {
    public DemasiadosIntentosException(String message) {
        super(message);
    }
}
