package ar.mirbla.cotizador.auth.service;

import ar.mirbla.cotizador.auth.dto.LoginResponseDto;
import ar.mirbla.cotizador.auth.entity.RefreshTokenRevocado;
import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.RefreshTokenRevocadoRepository;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.shared.service.PasswordService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Servicio de autenticación: login, refresh, logout y cambio de contraseña.
 *
 * <p>No expone información de diagnóstico al cliente. Los errores de credenciales
 * siempre retornan {@link BadCredentialsException} independientemente de si el
 * email existe o no (evita enumeración de usuarios).
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UsuarioRepository usuarioRepo;
    private final RefreshTokenRevocadoRepository revocadoRepo;
    private final JwtService jwtService;
    private final PasswordService passwordService;

    public AuthService(
            UsuarioRepository usuarioRepo,
            RefreshTokenRevocadoRepository revocadoRepo,
            JwtService jwtService,
            PasswordService passwordService
    ) {
        this.usuarioRepo = usuarioRepo;
        this.revocadoRepo = revocadoRepo;
        this.jwtService = jwtService;
        this.passwordService = passwordService;
    }

    /**
     * Autentica un usuario con email y contraseña.
     *
     * @param email    email del usuario
     * @param password contraseña en texto plano
     * @return par de tokens y datos básicos del usuario
     * @throws BadCredentialsException si las credenciales son incorrectas o el usuario está inactivo
     */
    @Transactional(readOnly = true)
    public LoginResponseDto login(String email, String password) {
        var usuario = usuarioRepo.findByEmail(email)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));

        if (!passwordService.verificar(password, usuario.getPasswordHash())) {
            log.debug("Contraseña incorrecta para email {}", email);
            throw new BadCredentialsException("Credenciales inválidas");
        }

        return buildResponse(usuario);
    }

    /**
     * Genera un nuevo token de acceso a partir de un refresh token válido.
     *
     * @param refreshToken JWT de tipo refresh
     * @return nuevo token de acceso (el refresh token no cambia)
     * @throws JwtException            si el token es inválido o expiró
     * @throws BadCredentialsException si el token fue revocado
     */
    @Transactional(readOnly = true)
    public LoginResponseDto refresh(String refreshToken) {
        Claims claims = jwtService.verificarToken(refreshToken);

        // Validar que sea de tipo refresh
        String tipo = claims.get("tipo", String.class);
        if (!"refresh".equals(tipo)) {
            throw new JwtException("Token no es de tipo refresh");
        }

        // Verificar que no esté revocado
        UUID jti = UUID.fromString(claims.getId());
        if (revocadoRepo.existsByJti(jti)) {
            throw new BadCredentialsException("Token revocado");
        }

        String email = claims.getSubject();
        var usuario = usuarioRepo.findByEmail(email)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new BadCredentialsException("Usuario inactivo"));

        // Solo genera nuevo token de acceso; el refresh token mantiene su JTI original
        String nuevoToken = jwtService.generarToken(usuario);
        return new LoginResponseDto(nuevoToken, refreshToken, usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getRoles());
    }

    /**
     * Revoca un refresh token insertándolo en la blocklist.
     *
     * @param refreshToken JWT de tipo refresh a invalidar
     */
    @Transactional
    public void logout(String refreshToken) {
        try {
            Claims claims = jwtService.verificarToken(refreshToken);
            UUID jti = UUID.fromString(claims.getId());
            Integer usuarioId = usuarioRepo.findByEmail(claims.getSubject())
                    .map(Usuario::getId)
                    .orElse(null);

            var revocado = new RefreshTokenRevocado();
            revocado.setJti(jti);
            revocado.setUsuarioId(usuarioId);
            revocadoRepo.save(revocado);
            log.debug("Refresh token revocado jti={}", jti);
        } catch (JwtException ex) {
            // Si el token ya expiró, el logout es válido igualmente
            log.debug("Logout con token expirado o inválido: {}", ex.getMessage());
        }
    }

    /**
     * Cambia la contraseña de un usuario verificando la actual.
     *
     * @param email  email del usuario
     * @param actual contraseña actual en texto plano
     * @param nueva  nueva contraseña en texto plano
     * @throws BadCredentialsException si la contraseña actual es incorrecta
     */
    @Transactional
    public void cambiarPassword(String email, String actual, String nueva) {
        var usuario = usuarioRepo.findByEmail(email)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new BadCredentialsException("Usuario no encontrado"));

        if (!passwordService.verificar(actual, usuario.getPasswordHash())) {
            throw new BadCredentialsException("Contraseña actual incorrecta");
        }

        usuario.setPasswordHash(passwordService.hash(nueva));
        usuario.setPasswordTemporal(false);
        usuarioRepo.save(usuario);
        log.info("Contraseña actualizada para usuario id={}", usuario.getId());
    }

    // ── privados ────────────────────────────────────────────────────────────

    private LoginResponseDto buildResponse(Usuario usuario) {
        String token = jwtService.generarToken(usuario);
        String refreshToken = jwtService.generarRefreshToken(usuario);
        return new LoginResponseDto(token, refreshToken, usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getRoles());
    }
}
