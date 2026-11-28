package ar.mirbla.cotizador.auth.entity;

/**
 * Roles de usuario del sistema. Mapeado con EnumType.STRING en la entidad Usuario.
 */
public enum Rol {
    ADMIN,
    TECNICO,
    COMERCIAL,
    /** Gestor de catálogo: puede editar tipos, familias, modelos, bloques y variantes. No cotiza ni ve precios. */
    GESTOR
}
