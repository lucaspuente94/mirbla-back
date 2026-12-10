-- Imagen adjunta a un ítem de cotización (almacenada en Cloudflare R2)
ALTER TABLE item ADD COLUMN imagen_url VARCHAR(500);
