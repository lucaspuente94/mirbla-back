package ar.mirbla.cotizador.auth.service;

import ar.mirbla.cotizador.shared.exception.DemasiadosIntentosException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Frena la prueba de contraseñas: cuenta los ingresos fallidos por email y por dirección de origen
 * y bloquea los siguientes hasta que pase la ventana.
 */
@Component
public class IntentosLogin {

    private static final int MAX_POR_EMAIL = 5;
    // Más alto que el de email: detrás de un proxy toda la oficina sale por la misma dirección.
    private static final int MAX_POR_ORIGEN = 30;
    private static final Duration VENTANA = Duration.ofMinutes(15);
    private static final int LIMITE_REGISTROS = 10_000;

    private record Fallos(int cantidad, Instant desde) {
        boolean vencido(Instant ahora) {
            return desde.plus(VENTANA).isBefore(ahora);
        }
    }

    private final Map<String, Fallos> fallosPorClave = new ConcurrentHashMap<>();

    public void exigirDisponible(String email, String origen) {
        exigir(claveEmail(email), MAX_POR_EMAIL);
        exigir(claveOrigen(origen), MAX_POR_ORIGEN);
    }

    public void registrarFallo(String email, String origen) {
        Instant ahora = Instant.now();
        if (fallosPorClave.size() > LIMITE_REGISTROS) {
            fallosPorClave.values().removeIf(f -> f.vencido(ahora));
        }
        sumar(claveEmail(email), ahora);
        sumar(claveOrigen(origen), ahora);
    }

    public void registrarIngreso(String email) {
        fallosPorClave.remove(claveEmail(email));
    }

    private void exigir(String clave, int maximo) {
        Instant ahora = Instant.now();
        Fallos f = fallosPorClave.get(clave);
        if (f == null || f.vencido(ahora) || f.cantidad() < maximo) return;
        long minutos = Math.max(1, Duration.between(ahora, f.desde().plus(VENTANA)).toMinutes() + 1);
        throw new DemasiadosIntentosException(
                "Demasiados intentos fallidos. Probá de nuevo en " + minutos + (minutos == 1 ? " minuto." : " minutos."));
    }

    private void sumar(String clave, Instant ahora) {
        fallosPorClave.merge(clave, new Fallos(1, ahora),
                (previo, nuevo) -> previo.vencido(ahora) ? nuevo : new Fallos(previo.cantidad() + 1, previo.desde()));
    }

    private static String claveEmail(String email) {
        return "email:" + email.trim().toLowerCase(Locale.ROOT);
    }

    private static String claveOrigen(String origen) {
        return "origen:" + origen;
    }
}
