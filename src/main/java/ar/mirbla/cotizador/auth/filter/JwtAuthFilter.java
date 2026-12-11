package ar.mirbla.cotizador.auth.filter;

import ar.mirbla.cotizador.auth.entity.Usuario;
import ar.mirbla.cotizador.auth.repository.RefreshTokenRevocadoRepository;
import ar.mirbla.cotizador.auth.repository.UsuarioRepository;
import ar.mirbla.cotizador.auth.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

/**
 * Filtro de autenticación JWT. Extrae el Bearer token del header {@code Authorization},
 * verifica la firma y vigencia, comprueba que el JTI no esté revocado y coloca
 * la autenticación en el {@link SecurityContextHolder}.
 *
 * <p>Los roles se leen de la base en cada pedido y no del token: deshabilitar un usuario
 * o cambiarle los roles tiene efecto inmediato, sin esperar a que el token venza.
 *
 * <p>Los tokens de tipo {@code refresh} son rechazados en este filtro; solo se
 * aceptan tokens de acceso.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final RefreshTokenRevocadoRepository revocadoRepo;
    private final UsuarioRepository usuarioRepo;

    public JwtAuthFilter(JwtService jwtService, RefreshTokenRevocadoRepository revocadoRepo, UsuarioRepository usuarioRepo) {
        this.jwtService = jwtService;
        this.revocadoRepo = revocadoRepo;
        this.usuarioRepo = usuarioRepo;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        try {
            Claims claims = jwtService.verificarToken(token);

            // Rechazar tokens de refresh en endpoints de API
            if ("refresh".equals(claims.get("tipo", String.class))) {
                log.debug("Intento de usar refresh token como token de acceso");
                filterChain.doFilter(request, response);
                return;
            }

            // Verificar que el JTI no esté revocado
            UUID jti = UUID.fromString(claims.getId());
            if (revocadoRepo.existsByJti(jti)) {
                log.debug("Token con jti={} está revocado", jti);
                filterChain.doFilter(request, response);
                return;
            }

            Optional<Usuario> usuario = usuarioRepo.findByEmail(claims.getSubject()).filter(Usuario::isActivo);
            if (usuario.isEmpty()) {
                log.debug("Token de un usuario inexistente o deshabilitado");
                filterChain.doFilter(request, response);
                return;
            }

            var authorities = usuario.get().getRoles().stream()
                    .map(r -> new SimpleGrantedAuthority("ROLE_" + r.name()))
                    .toList();

            var auth = new UsernamePasswordAuthenticationToken(
                    usuario.get().getEmail(), null, authorities
            );
            SecurityContextHolder.getContext().setAuthentication(auth);

        } catch (JwtException ex) {
            log.debug("Token JWT inválido: {}", ex.getMessage());
            // No se establece autenticación; Spring Security rechazará la petición si el endpoint lo requiere
        }

        filterChain.doFilter(request, response);
    }
}
