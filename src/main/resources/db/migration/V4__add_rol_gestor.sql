-- =============================================================================
-- V4__add_rol_gestor.sql
-- Agrega el rol GESTOR al constraint de usuario.rol.
-- GESTOR: puede editar el catálogo técnico (tipos, familias, modelos,
--         bloques, variantes). No cotiza ni accede a precios.
-- =============================================================================

ALTER TABLE usuario
    DROP CONSTRAINT chk_usuario_rol;

ALTER TABLE usuario
    ADD CONSTRAINT chk_usuario_rol
        CHECK (rol IN ('ADMIN','TECNICO','COMERCIAL','GESTOR'));

COMMENT ON COLUMN usuario.rol IS 'ADMIN | TECNICO | COMERCIAL | GESTOR; controla permisos de acceso';
