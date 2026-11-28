package ar.mirbla.cotizador;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Clase base para tests de integración.
 *
 * <p>Cuando Docker Desktop está disponible, se puede activar el perfil "tc"
 * para usar Testcontainers. Por defecto usa la BD local {@code mirbla_test}
 * configurada en {@code application-test.properties}.
 *
 * <p>Para ejecutar con Testcontainers: activar {@code @ActiveProfiles("tc")}
 * y asegurarse de que Docker esté corriendo.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class TestcontainersBase {
    // La configuración de datasource viene de application-test.properties
}
