-- Las publicaciones anteriores a V22 no guardaron "obligatorio" en sus posiciones:
-- sin esto el borrador figura con cambios pendientes aunque nadie lo haya tocado.
UPDATE nomenclador_publicacion p
SET datos = jsonb_set(p.datos, '{nomenclador_posicion}', (
    SELECT coalesce(jsonb_agg('{"obligatorio": false}'::jsonb || fila ORDER BY ord), '[]'::jsonb)
    FROM jsonb_array_elements(p.datos -> 'nomenclador_posicion') WITH ORDINALITY AS t(fila, ord)))
WHERE EXISTS (
    SELECT 1 FROM jsonb_array_elements(p.datos -> 'nomenclador_posicion') fila WHERE NOT fila ? 'obligatorio');
