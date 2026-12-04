-- =============================================================================
-- V9__nodo_catalogo.sql
-- Motor: PostgreSQL 16
-- Reemplaza familia_bomba + modelo_bomba con nodo_catalogo genérico.
-- · tipo_item gana schema_nodo (define qué campos tiene un nodo de ese tipo)
--   y tipo_hijo_id (qué tipo tienen los nodos hijos).
-- · nodo_catalogo es recursivo (padre_id nullable → raíz sin padre).
-- · plantilla_nodo reemplaza plantilla_familia con FK a nodo_catalogo.
-- · tabla_desempeno y item migran sus FK a nodo_catalogo.
-- Los datos existentes se conservan con los mismos IDs.
-- =============================================================================

-- ---------------------------------------------------------------------------
-- 1. Extender tipo_item
-- ---------------------------------------------------------------------------
ALTER TABLE tipo_item
    ADD COLUMN schema_nodo  jsonb   NOT NULL DEFAULT '[]',
    ADD COLUMN tipo_hijo_id integer REFERENCES tipo_item(id);

COMMENT ON COLUMN tipo_item.schema_nodo  IS 'Array de {key,label,tipo} que define los campos de un nodo de este tipo';
COMMENT ON COLUMN tipo_item.tipo_hijo_id IS 'Tipo que se asigna automáticamente al crear un nodo hijo';

-- ---------------------------------------------------------------------------
-- 2. Crear nodo_catalogo
-- ---------------------------------------------------------------------------
CREATE TABLE nodo_catalogo (
    id           varchar(50)  PRIMARY KEY,
    tipo_item_id integer      NOT NULL REFERENCES tipo_item(id),
    padre_id     varchar(50)  REFERENCES nodo_catalogo(id),
    nombre       varchar(150) NOT NULL,
    campos       jsonb        NOT NULL DEFAULT '{}',
    activo       bool         NOT NULL DEFAULT true
);

CREATE INDEX idx_nodo_padre ON nodo_catalogo(padre_id);
CREATE INDEX idx_nodo_tipo  ON nodo_catalogo(tipo_item_id);

COMMENT ON TABLE  nodo_catalogo          IS 'Árbol genérico del catálogo. Reemplaza familia_bomba y modelo_bomba.';
COMMENT ON COLUMN nodo_catalogo.campos   IS 'Valores de los campos según schema_nodo del tipo. Claves = campo.key';

-- ---------------------------------------------------------------------------
-- 3. Insertar tipos para nodos (familia y modelo de bomba)
--    Usamos CTEs para capturar los IDs generados por serial.
-- ---------------------------------------------------------------------------
WITH ins_familia AS (
    INSERT INTO tipo_item (nombre, slug, descripcion, schema_nodo)
    VALUES (
        'Familia de bomba',
        'familia-bomba',
        'Agrupa modelos con la misma tecnología constructiva',
        '[
            {"key":"descripcion",    "label":"Descripción",          "tipo":"parrafos"},
            {"key":"caracteristicas","label":"Características fijas", "tipo":"bullets"},
            {"key":"motor",          "label":"Motor estándar",        "tipo":"texto"},
            {"key":"svg_key",        "label":"Clave SVG",             "tipo":"texto"},
            {"key":"norma",          "label":"Norma",                 "tipo":"texto"}
        ]'::jsonb
    )
    RETURNING id
),
ins_modelo AS (
    INSERT INTO tipo_item (nombre, slug, descripcion, schema_nodo)
    VALUES (
        'Modelo de bomba',
        'modelo-bomba',
        'Variante específica dentro de una familia',
        '[
            {"key":"alta_presion",       "label":"Alta presión",          "tipo":"booleano"},
            {"key":"dimensiones_mm",     "label":"Dimensiones (mm)",      "tipo":"texto"},
            {"key":"peso_kg",            "label":"Peso (kg)",             "tipo":"numero"},
            {"key":"potencia_motor_kw",  "label":"Potencia motor (kW)",   "tipo":"numero"}
        ]'::jsonb
    )
    RETURNING id
)
UPDATE tipo_item
SET tipo_hijo_id = (SELECT id FROM ins_modelo)
WHERE id = (SELECT id FROM ins_familia);

-- ---------------------------------------------------------------------------
-- 4. Migrar familia_bomba → nodo_catalogo (nodos raíz, padre_id NULL)
-- ---------------------------------------------------------------------------
INSERT INTO nodo_catalogo (id, tipo_item_id, padre_id, nombre, campos, activo)
SELECT
    f.id,
    (SELECT id FROM tipo_item WHERE slug = 'familia-bomba'),
    NULL,
    f.nombre,
    jsonb_strip_nulls(jsonb_build_object(
        'descripcion',     COALESCE(f.parrafo_estandar,     '[]'::jsonb),
        'caracteristicas', COALESCE(f.caracteristicas_fijas,'[]'::jsonb),
        'motor',           f.motor_estandar,
        'svg_key',         f.svg_key,
        'norma',           f.norma
    )),
    f.activo
FROM familia_bomba f;

-- ---------------------------------------------------------------------------
-- 5. Migrar modelo_bomba → nodo_catalogo (nodos hijos, padre_id = familia_id)
-- ---------------------------------------------------------------------------
INSERT INTO nodo_catalogo (id, tipo_item_id, padre_id, nombre, campos, activo)
SELECT
    m.id,
    (SELECT id FROM tipo_item WHERE slug = 'modelo-bomba'),
    m.familia_id,
    m.nombre,
    jsonb_strip_nulls(jsonb_build_object(
        'alta_presion',      m.alta_presion,
        'dimensiones_mm',    m.dimensiones_mm,
        'peso_kg',           m.peso_kg::text,
        'potencia_motor_kw', m.potencia_motor_kw::text
    )),
    m.activo
FROM modelo_bomba m;

-- ---------------------------------------------------------------------------
-- 6. plantilla_nodo reemplaza plantilla_familia
-- ---------------------------------------------------------------------------
CREATE TABLE plantilla_nodo (
    plantilla_id varchar(30) NOT NULL REFERENCES plantilla_sistema(id) ON DELETE CASCADE,
    nodo_id      varchar(50) NOT NULL REFERENCES nodo_catalogo(id)     ON DELETE CASCADE,
    PRIMARY KEY (plantilla_id, nodo_id)
);

COMMENT ON TABLE plantilla_nodo IS 'Nodos raíz habilitados para cada plantilla (reemplaza plantilla_familia)';

INSERT INTO plantilla_nodo (plantilla_id, nodo_id)
SELECT pf.plantilla_id, pf.familia_id
FROM plantilla_familia pf
WHERE EXISTS (SELECT 1 FROM nodo_catalogo nc WHERE nc.id = pf.familia_id);

-- ---------------------------------------------------------------------------
-- 7. Migrar FK de tabla_desempeno → nodo_catalogo
-- ---------------------------------------------------------------------------
ALTER TABLE tabla_desempeno
    DROP CONSTRAINT tabla_desempeno_modelo_id_fkey;

ALTER TABLE tabla_desempeno
    ADD CONSTRAINT tabla_desempeno_modelo_id_fkey
        FOREIGN KEY (modelo_id) REFERENCES nodo_catalogo(id) ON DELETE CASCADE;

-- ---------------------------------------------------------------------------
-- 8. Migrar FKs de item → nodo_catalogo
--    Los IDs de familia y modelo se conservan, solo cambia la tabla referenciada.
-- ---------------------------------------------------------------------------
ALTER TABLE item
    DROP CONSTRAINT IF EXISTS item_bomba_familia_id_fkey,
    DROP CONSTRAINT IF EXISTS item_bomba_modelo_id_fkey;

ALTER TABLE item
    ADD CONSTRAINT item_bomba_familia_id_fkey
        FOREIGN KEY (bomba_familia_id) REFERENCES nodo_catalogo(id),
    ADD CONSTRAINT item_bomba_modelo_id_fkey
        FOREIGN KEY (bomba_modelo_id) REFERENCES nodo_catalogo(id);

-- ---------------------------------------------------------------------------
-- 9. Renombrar tablas viejas (soft-delete, no drop — por si acaso)
--    Se pueden eliminar en V10 tras verificar en producción.
-- ---------------------------------------------------------------------------
ALTER TABLE plantilla_familia RENAME TO _plantilla_familia_bak;
ALTER TABLE familia_bomba     RENAME TO _familia_bomba_bak;
ALTER TABLE modelo_bomba      RENAME TO _modelo_bomba_bak;
