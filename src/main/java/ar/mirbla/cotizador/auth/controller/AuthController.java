package ar.mirbla.cotizador.auth.controller;

import ar.mirbla.cotizador.auth.dto.CambiarPasswordRequestDto;
import ar.mirbla.cotizador.auth.dto.LoginRequestDto;
import ar.mirbla.cotizador.auth.dto.LoginResponseDto;
import ar.mirbla.cotizador.auth.dto.RefreshRequestDto;
import ar.mirbla.cotizador.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Endpoints de autenticación: login, refresh, logout y cambio de contraseña.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Autentica un usuario y retorna par de tokens.
     *
     * @param request email y contraseña
     * @return 200 con tokens y datos del usuario; 401 si las credenciales son incorrectas; 429 si acumuló intentos fallidos
     */
    @PostMapping("/login")
    public LoginResponseDto login(@Valid @RequestBody LoginRequestDto request, HttpServletRequest http) {
        return authService.login(request.email(), request.password(), http.getRemoteAddr());
    }

    /**
     * Genera un nuevo token de acceso a partir de un refresh token.
     *
     * @param request refresh token
     * @return 200 con nuevo token de acceso; 401 si el token es inválido o revocado
     */
    @PostMapping("/refresh")
    public Map<String, String> refresh(@Valid @RequestBody RefreshRequestDto request) {
        LoginResponseDto result = authService.refresh(request.refreshToken());
        return Map.of("accessToken", result.accessToken(), "refreshToken", result.refreshToken());
    }

    /**
     * Revoca el refresh token (logout). Idempotente; si no se envía body devuelve 204 sin revocar.
     *
     * @return 204 No Content
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshRequestDto request) {
        if (request != null && request.refreshToken() != null) {
            authService.logout(request.refreshToken());
        }
        return ResponseEntity.noContent().build();
    }

    /**
     * Cambia la contraseña del usuario autenticado.
     *
     * @param email   email extraído del JWT por el filtro
     * @param request contraseña actual y nueva
     * @return 204 No Content
     */
    @PostMapping("/cambiar-password")
    public ResponseEntity<Void> cambiarPassword(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody CambiarPasswordRequestDto request
    ) {
        authService.cambiarPassword(email, request.actual(), request.nueva());
        return ResponseEntity.noContent().build();
    }
}
