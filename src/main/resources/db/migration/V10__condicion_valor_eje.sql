-- V10: Agrega columna condicion a valor_eje para filtrado jerárquico en el configurador.
-- Formato: {"ejeId": "valorEjeId"} — el valor solo aparece si el eje indicado tiene ese valor seleccionado.
-- {} = sin condición (siempre visible). Mismo patrón que variante_bloque.condicion.

ALTER TABLE valor_eje
    ADD COLUMN condicion jsonb NOT NULL DEFAULT '{}';

CREATE INDEX idx_valor_eje_condicion ON valor_eje USING GIN (condicion);

COMMENT ON COLUMN valor_eje.condicion IS
    'Condición de visibilidad: {"ejeId": "valorEjeId"}; {} = siempre visible. '
    'Mismo formato que variante_bloque.condicion.';

-- ── Modo de control FL: los subtipos (50/150/250/500) solo aparecen cuando se eligió FL ──
-- Estos valores están en el eje modoControl con id modoControl:FL_50, etc. (ver V7)
-- Verificar IDs reales en la DB antes de aplicar condiciones.
-- Por ahora se deja {} para todos y se configura desde el admin UI.
