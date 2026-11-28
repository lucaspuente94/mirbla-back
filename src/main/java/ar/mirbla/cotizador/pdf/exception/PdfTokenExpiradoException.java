package ar.mirbla.cotizador.pdf.exception;

/**
 * Excepción lanzada cuando se intenta descargar un PDF con un token expirado o inválido.
 * Se mapea a HTTP 410 Gone en el {@link ar.mirbla.cotizador.shared.exception.GlobalExceptionHandler}.
 */
public class PdfTokenExpiradoException extends RuntimeException {

    public PdfTokenExpiradoException(String message) {
        super(message);
    }
}
