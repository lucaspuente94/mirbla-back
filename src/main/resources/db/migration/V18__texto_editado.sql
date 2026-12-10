-- V18: texto_editado en bloque_resuelto e intro/puente editados en cotizacion
ALTER TABLE bloque_resuelto
    ADD COLUMN texto_editado TEXT;

ALTER TABLE cotizacion
    ADD COLUMN intro_editada        TEXT,
    ADD COLUMN texto_puente_editado TEXT;
