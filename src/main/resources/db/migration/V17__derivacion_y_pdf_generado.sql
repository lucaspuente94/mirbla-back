ALTER TABLE item ADD COLUMN correccion_pedida text;

ALTER TABLE cotizacion
    ADD COLUMN pdf_tecnico_generado   varchar(255),
    ADD COLUMN pdf_comercial_generado varchar(255);

COMMENT ON COLUMN item.correccion_pedida IS 'Lo que Comercial pidió corregir en el ítem al devolver; NULL si no lo marcó, vacío si lo marcó sin nota';
COMMENT ON COLUMN cotizacion.pdf_tecnico_generado IS 'Archivo del PDF técnico tal como quedó al generar la oferta; después no se vuelve a armar';
COMMENT ON COLUMN cotizacion.pdf_comercial_generado IS 'Archivo del PDF comercial tal como quedó al generar la oferta; después no se vuelve a armar';
