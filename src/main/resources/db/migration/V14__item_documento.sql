-- El ítem guarda lo que imprime el PDF (título, intro, datos propios) y la cotización sus condiciones de operación.
ALTER TABLE item
    ADD COLUMN titulo varchar(300),
    ADD COLUMN intro  text,
    ADD COLUMN campos jsonb NOT NULL DEFAULT '{}';

ALTER TABLE bloque_resuelto ADD COLUMN titulo varchar(300);

-- bloque_resuelto es una foto del texto: no depende de que el bloque siga en el catálogo.
ALTER TABLE bloque_resuelto DROP CONSTRAINT bloque_resuelto_bloque_id_fkey;

ALTER TABLE cotizacion ADD COLUMN condiciones jsonb NOT NULL DEFAULT '[]';

COMMENT ON COLUMN item.titulo            IS 'Título del ítem ya resuelto, como sale en el PDF';
COMMENT ON COLUMN item.campos            IS 'Datos propios del ítem que completan los textos (campos de la plantilla)';
COMMENT ON COLUMN bloque_resuelto.titulo IS 'Título de la sección ya resuelto';
COMMENT ON COLUMN cotizacion.condiciones IS 'Condiciones de operación: [{parametroId, valor, observacion, parametro, valorTexto}]';
