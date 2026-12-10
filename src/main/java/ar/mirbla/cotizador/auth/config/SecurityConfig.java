package ar.mirbla.cotizador.auth.config;

import ar.mirbla.cotizador.auth.filter.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración de Spring Security para la aplicación SPA + JWT.
 *
 * <ul>
 *   <li>CSRF deshabilitado (SPA con JWT stateless).
 *   <li>Sesión stateless (ningún estado HTTP en servidor).
 *   <li>{@code /api/v1/auth/**} abierto sin autenticación.
 *   <li>{@code /swagger-ui/**} y {@code /api-docs/**} abiertos (solo dev).
 *   <li>Todo lo demás requiere autenticación.
 *   <li>Los endpoints de Actuator están deshabilitados en este perfil.
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        // La descarga se abre en otra pestaña, sin cabecera de sesión: la protege el token firmado.
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/pdf/download/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/api-docs/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated()
                )
                // Sin esto Spring responde 403 al token vencido y el front no distingue "renová la sesión" de "sin permiso".
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
