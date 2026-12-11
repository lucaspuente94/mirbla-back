package ar.mirbla.cotizador.shared.exception;

import ar.mirbla.cotizador.comercial.service.ComercialValidacionException;
import ar.mirbla.cotizador.pdf.exception.PdfTokenExpiradoException;
import ar.mirbla.cotizador.shared.dto.ErrorResponseDto;
import ar.mirbla.cotizador.shared.dto.ValidacionComercialErrorDto;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * Manejo centralizado de excepciones. No filtra stack traces al cliente.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BadCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponseDto handleBadCredentials(BadCredentialsException ex) {
        log.debug("Credenciales inválidas: {}", ex.getMessage());
        return ErrorResponseDto.of("Credenciales inválidas", "AUTH_001");
    }

    @ExceptionHandler(JwtException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponseDto handleJwtException(JwtException ex) {
        log.debug("Token JWT inválido: {}", ex.getMessage());
        return ErrorResponseDto.of("Token inválido o expirado", "AUTH_002");
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponseDto handleAccessDenied(AccessDeniedException ex) {
        log.debug("Acceso denegado: {}", ex.getMessage());
        return ErrorResponseDto.of("Acceso denegado", "AUTH_003");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDto handleValidation(MethodArgumentNotValidException ex) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.debug("Validación fallida: {}", detalle);
        return ErrorResponseDto.of(detalle, "VALIDATION_001");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDto handleNotReadable(HttpMessageNotReadableException ex) {
        log.debug("Cuerpo de solicitud ausente o malformado: {}", ex.getMessage());
        return ErrorResponseDto.of("Cuerpo de solicitud ausente o malformado", "BAD_REQUEST");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDto handleIllegalArgument(IllegalArgumentException ex) {
        log.debug("Argumento inválido: {}", ex.getMessage());
        return ErrorResponseDto.of(ex.getMessage(), "BAD_REQUEST");
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponseDto handleNotFound(NoSuchElementException ex) {
        log.debug("Recurso no encontrado: {}", ex.getMessage());
        return ErrorResponseDto.of(ex.getMessage(), "NOT_FOUND");
    }

    @ExceptionHandler(ConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponseDto handleConflict(ConflictException ex) {
        log.debug("Conflicto: {}", ex.getMessage());
        return ErrorResponseDto.of(ex.getMessage(), "CONFLICT");
    }

    @ExceptionHandler(DemasiadosIntentosException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public ErrorResponseDto handleDemasiadosIntentos(DemasiadosIntentosException ex) {
        log.warn("Ingreso bloqueado por intentos fallidos");
        return ErrorResponseDto.of(ex.getMessage(), "AUTH_004");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponseDto handleIntegridad(DataIntegrityViolationException ex) {
        log.warn("Restricción de la base violada: {}", ex.getMostSpecificCause().getMessage());
        return ErrorResponseDto.of("No se pudo guardar: el dato ya existe, está en uso o supera el largo permitido.", "CONFLICT");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public ErrorResponseDto handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        log.debug("Archivo demasiado grande: {}", ex.getMessage());
        return ErrorResponseDto.of("Archivo demasiado grande", "FILE_TOO_LARGE");
    }

    @ExceptionHandler(ComercialValidacionException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public ValidacionComercialErrorDto handleComercialValidacion(ComercialValidacionException ex) {
        log.debug("Validación comercial fallida: {}", ex.getMessage());
        return new ValidacionComercialErrorDto(ex.getMessage(), "COMERCIAL_VALIDACION", ex.getItemsSinPrecio());
    }

    @ExceptionHandler(PdfTokenExpiradoException.class)
    @ResponseStatus(HttpStatus.GONE)
    public ErrorResponseDto handlePdfTokenExpirado(PdfTokenExpiradoException ex) {
        log.debug("Token PDF expirado: {}", ex.getMessage());
        return ErrorResponseDto.of("El enlace de descarga expiró", "PDF_TOKEN_EXPIRADO");
    }

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponseDto handleRuntime(RuntimeException ex) {
        log.error("Error interno no controlado [{}]: {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);
        return ErrorResponseDto.of("Ocurrió un error inesperado. Si se repite, avisá al administrador.", "SERVER_ERROR");
    }
}
