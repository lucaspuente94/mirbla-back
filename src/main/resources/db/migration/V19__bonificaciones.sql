-- Bonificación por ítem (%) en la oferta comercial
ALTER TABLE precio_item ADD COLUMN IF NOT EXISTS bonificacion_pct NUMERIC(5,2);

-- Bonificación general (%) aplicada al total antes del IVA
ALTER TABLE oferta_comercial ADD COLUMN IF NOT EXISTS bonificacion_general_pct NUMERIC(5,2);
