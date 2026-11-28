package ar.mirbla.cotizador.auth.service;

import ar.mirbla.cotizador.auth.entity.Rol;
import ar.mirbla.cotizador.auth.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests unitarios de JwtService. Sin dependencias de Spring.
 */
class JwtServiceTest {

    // Clave de test: 64+ caracteres UTF-8
    private static final String SECRET = "mirbla-cotizador-secret-key-para-tests-unitarios-2026-minimo32";
    private static final long EXP_MS = 3_600_000L;      // 1h
    private static final long REFRESH_MS = 604_800_000L; // 7d

    private JwtService jwtService;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, EXP_MS, REFRESH_MS);

        usuario = new Usuario();
        usuario.setId(1);
        usuario.setEmail("tecnico@mirbla.com");
        usuario.setNombre("Carlos Técnico");
        usuario.setRol(Rol.TECNICO);
        usuario.setActivo(true);
    }

    @Test
    @DisplayName("Token de acceso: generar y verificar exitosamente")
    void generarToken_verificarClaims() {
        String token = jwtService.generarToken(usuario);

        assertThat(token).isNotBlank();
        Claims claims = jwtService.verificarToken(token);

        assertThat(claims.getSubject()).isEqualTo("tecnico@mirbla.com");
        assertThat(claims.get("rol", String.class)).isEqualTo("TECNICO");
        assertThat(claims.get("nombre", String.class)).isEqualTo("Carlos Técnico");
        assertThat(claims.getId()).isNotBlank();
        // No debe tener claim "tipo"
        assertThat(claims.get("tipo")).isNull();
    }

    @Test
    @DisplayName("extraerEmail devuelve el subject correcto")
    void extraerEmail_ok() {
        String token = jwtService.generarToken(usuario);
        assertThat(jwtService.extraerEmail(token)).isEqualTo("tecnico@mirbla.com");
    }

    @Test
    @DisplayName("extraerRol devuelve el enum correcto")
    void extraerRol_ok() {
        String token = jwtService.generarToken(usuario);
        assertThat(jwtService.extraerRol(token)).isEqualTo(Rol.TECNICO);
    }

    @Test
    @DisplayName("extraerJti devuelve UUID parseado")
    void extraerJti_ok() {
        String token = jwtService.generarToken(usuario);
        UUID jti = jwtService.extraerJti(token);
        assertThat(jti).isNotNull();
    }

    @Test
    @DisplayName("Token de refresh tiene claim tipo=refresh")
    void refreshToken_tieneTipoRefresh() {
        String refresh = jwtService.generarRefreshToken(usuario);
        Claims claims = jwtService.verificarToken(refresh);
        assertThat(claims.get("tipo", String.class)).isEqualTo("refresh");
    }

    @Test
    @DisplayName("Token de acceso y refresh tienen JTIs diferentes")
    void tokenYRefresh_jtisDiferentes() {
        String token = jwtService.generarToken(usuario);
        String refresh = jwtService.generarRefreshToken(usuario);
        assertThat(jwtService.extraerJti(token)).isNotEqualTo(jwtService.extraerJti(refresh));
    }

    @Test
    @DisplayName("Token expirado lanza JwtException")
    void tokenExpirado_lanzaExcepcion() {
        JwtService serviceConExpiracion1ms = new JwtService(SECRET, 1L, 1L);
        String token = serviceConExpiracion1ms.generarToken(usuario);

        // Esperar que expire (aunque 1ms, necesitamos que el clock avance)
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        assertThatThrownBy(() -> serviceConExpiracion1ms.verificarToken(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Token con firma alterada lanza JwtException")
    void tokenAlterado_lanzaExcepcion() {
        String token = jwtService.generarToken(usuario);
        // Alterar el payload
        String[] parts = token.split("\\.");
        String tokenAlterado = parts[0] + "." + parts[1] + "ALTERADO." + parts[2];

        assertThatThrownBy(() -> jwtService.verificarToken(tokenAlterado))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Token generado con clave distinta lanza JwtException")
    void tokenClaveDistinta_lanzaExcepcion() {
        JwtService otroService = new JwtService("otra-clave-completamente-diferente-minimo-32chars-aqui", EXP_MS, REFRESH_MS);
        String tokenDeOtroServicio = otroService.generarToken(usuario);

        assertThatThrownBy(() -> jwtService.verificarToken(tokenDeOtroServicio))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Dos tokens consecutivos tienen JTIs únicos")
    void dosTokens_jtiUnicos() {
        String t1 = jwtService.generarToken(usuario);
        String t2 = jwtService.generarToken(usuario);
        assertThat(jwtService.extraerJti(t1)).isNotEqualTo(jwtService.extraerJti(t2));
    }
}
