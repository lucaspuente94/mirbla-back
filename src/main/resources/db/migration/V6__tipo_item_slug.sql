ALTER TABLE tipo_item ADD COLUMN slug  varchar(50);
ALTER TABLE tipo_item ADD COLUMN color varchar(20);

UPDATE tipo_item SET slug = 'sistemas',    color = '#7B2D8B' WHERE nombre = 'Sistemas de dosificación';
UPDATE tipo_item SET slug = 'bombas',      color = '#2458A6' WHERE nombre = 'Bombas dosificadoras';
UPDATE tipo_item SET slug = 'polimero',    color = '#1B6CA8' WHERE nombre = 'Sistemas de polímero';
UPDATE tipo_item SET slug = 'agitadores',  color = '#C85A00' WHERE nombre = 'Agitadores';
UPDATE tipo_item SET slug = 'tableros',    color = '#334155' WHERE nombre = 'Tableros de comando';
UPDATE tipo_item SET slug = 'servicios',   color = '#1A7A4A' WHERE nombre = 'Servicios';
UPDATE tipo_item SET slug = 'adicionales', color = '#6B7385' WHERE nombre = 'Adicionales y deducciones';

ALTER TABLE tipo_item ALTER COLUMN slug SET NOT NULL;
CREATE UNIQUE INDEX uq_tipo_item_slug ON tipo_item (slug);
