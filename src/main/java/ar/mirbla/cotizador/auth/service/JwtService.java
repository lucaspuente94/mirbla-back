package ar.mirbla.cotizador.auth.service;

import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Servicio de generación y verificación de tokens JWT usando JJWT 0.12.x.
 *
 * <p>Los tokens de acceso duran {@code app.jwt.expiration-ms} (default 1h).
 * Los tokens de refresh duran {@code app.jwt.refresh-expiration-ms} (default 7d)
 * y llevan el claim {@code tipo=refresh}.
 *
 * <p>La clave de firma se configura por perfil. En producción debe ser
 * una clave Base64 de al menos 256 bits inyectada por variable de entorno.
 */
@Service
public class JwtService {

    private final String secret;
    private final long expirationMs;
    private final long refreshExpirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs,
            @Value("${app.jwt.refresh-expiration-ms}") long refreshExpirationMs
    ) {
        this.secret = secret;
        this.expirationMs = expirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    /**
     * Genera un JWT de acceso con duración de 1h.
     *
     * @param usuario usuario autenticado
     * @return token JWT firmado
     */
    public String generarToken(Usuario usuario) {
        return buildToken(usuario, expirationMs, false);
    }

    /**
     * Genera un JWT de refresh con duración de 7d.
     *
     * @param usuario usuario autenticado
     * @return refresh token JWT firmado
     */
    public String generarRefreshToken(Usuario usuario) {
        return buildToken(usuario, refreshExpirationMs, true);
    }

    /**
     * Verifica la firma y vigencia de un token y retorna sus claims.
     *
     * @param token JWT a verificar
     * @return claims del token
     * @throws io.jsonwebtoken.JwtException si el token es inválido o expiró
     */
    public Claims verificarToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Extrae el email (subject) del token sin verificar su vigencia.
     * Usar solo después de {@link #verificarToken(String)}.
     */
    public String extraerEmail(String token) {
        return verificarToken(token).getSubject();
    }

    /**
     * Extrae el JTI del token como UUID.
     */
    public UUID extraerJti(String token) {
        return UUID.fromString(verificarToken(token).getId());
    }

    @SuppressWarnings("unchecked")
    public Set<Rol> extraerRoles(String token) {
        List<String> rolesStr = (List<String>) verificarToken(token).get("roles");
        if (rolesStr == null) return Set.of();
        return rolesStr.stream().map(Rol::valueOf).collect(Collectors.toSet());
    }

    /** Devuelve el primer rol del token. Atajo para usuarios con un solo rol. */
    public Rol extraerRol(String token) {
        return extraerRoles(token).stream().findFirst().orElseThrow();
    }

    // ── privados ────────────────────────────────────────────────────────────

    private String buildToken(Usuario usuario, long ttlMs, boolean esRefresh) {
        var builder = Jwts.builder()
                .subject(usuario.getEmail())
                .claim("roles", usuario.getRoles().stream().map(Rol::name).toList())
                .claim("nombre", usuario.getNombre())
                .id(UUID.randomUUID().toString())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ttlMs))
                .signWith(getSigningKey());

        if (esRefresh) {
            builder.claim("tipo", "refresh");
        }

        return builder.compact();
    }

    private SecretKey getSigningKey() {
        // La clave se almacena en Base64 en la config. Si no está en Base64 válido,
        // usamos los bytes UTF-8 directamente (solo para dev; en prod siempre Base64).
        try {
            byte[] keyBytes = Decoders.BASE64.decode(secret);
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (Exception e) {
            // fallback para secrets de desarrollo que no son Base64
            byte[] keyBytes = secret.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            // Pad a 32 bytes si es más corto
            if (keyBytes.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
                keyBytes = padded;
            }
            return Keys.hmacShaKeyFor(keyBytes);
        }
    }
}
