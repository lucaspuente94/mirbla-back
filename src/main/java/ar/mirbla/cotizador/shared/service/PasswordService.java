package ar.mirbla.cotizador.shared.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Servicio de hashing de contraseñas con BCrypt strength 12.
 */
@Service
public class PasswordService {

    private static final int STRENGTH = 12;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(STRENGTH);

    /**
     * Genera el hash BCrypt de una contraseña en texto plano.
     *
     * @param raw contraseña en texto plano
     * @return hash BCrypt
     */
    public String hash(String raw) {
        return encoder.encode(raw);
    }

    /**
     * Verifica si una contraseña en texto plano coincide con su hash.
     *
     * @param raw  contraseña en texto plano
     * @param hash hash BCrypt almacenado
     * @return true si coinciden
     */
    public boolean verificar(String raw, String hash) {
        return encoder.matches(raw, hash);
    }
}
