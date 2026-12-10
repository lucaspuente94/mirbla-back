ALTER TABLE cliente ADD COLUMN provincia      varchar(100);
ALTER TABLE cliente ADD COLUMN pais           varchar(100);
ALTER TABLE cliente ADD COLUMN condicion_iva  varchar(30);
ALTER TABLE cliente ADD COLUMN sitio_web      varchar(200);
ALTER TABLE cliente ADD COLUMN observaciones  text;

ALTER TABLE cliente ADD CONSTRAINT chk_cliente_condicion_iva CHECK (condicion_iva IS NULL OR condicion_iva IN
    ('responsable_inscripto', 'monotributo', 'exento', 'consumidor_final', 'exterior'));

COMMENT ON COLUMN cliente.observaciones IS 'Nota interna de Mirbla sobre el cliente; no se imprime en la oferta';
