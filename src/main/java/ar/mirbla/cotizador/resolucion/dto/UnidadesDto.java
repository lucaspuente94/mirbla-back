package ar.mirbla.cotizador.resolucion.dto;

/**
 * Unidades de visualización de la cotización.
 * presion: 'bar' | 'psi' | 'kgcm2'
 * caudal: 'lh' | 'ld' | 'm3h'
 */
public record UnidadesDto(
        String presion,
        String caudal
) {
    public static UnidadesDto defaults() {
        return new UnidadesDto("bar", "lh");
    }
}
