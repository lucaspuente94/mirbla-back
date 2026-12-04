-- Lo que se edita en las tablas nomenclador_* es el borrador. El configurador y la oferta
-- leen la última publicación; "datos" guarda las filas completas para poder volver a ella.
CREATE TABLE nomenclador_publicacion (
    id      bigserial    PRIMARY KEY,
    fecha   timestamptz  NOT NULL DEFAULT now(),
    usuario varchar(200) NOT NULL,
    nota    varchar(300),
    arbol   jsonb        NOT NULL,
    reglas  jsonb        NOT NULL,
    datos   jsonb        NOT NULL
);
