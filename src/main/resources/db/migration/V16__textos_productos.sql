-- El texto del tanque de polipropileno salía para cualquier material que no fuera inoxidable.
UPDATE variante_bloque SET condicion = '{"materialTanque": "PP"}'::jsonb
WHERE bloque_id = 'dpcMaterialPP' AND condicion = '{}'::jsonb;

-- Datos que el producto le pide a quien cotiza; sin ellos {dias} y {anios} quedaban sin completar.
UPDATE plantilla_sistema
SET campos_adicionales = coalesce(campos_adicionales, '{}'::jsonb)
    || '{"campos": [{"id": "dias", "label": "Días estimados", "tipo": "number", "default": 10}]}'::jsonb
WHERE id = 'STARTUP';

UPDATE plantilla_sistema
SET campos_adicionales = coalesce(campos_adicionales, '{}'::jsonb)
    || '{"campos": [{"id": "anios", "label": "Años de cobertura", "tipo": "number", "default": 2}]}'::jsonb
WHERE id = 'KITS';
