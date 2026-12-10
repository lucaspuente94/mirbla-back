-- Quitar un ítem de la cotización se lleva su precio: sin esto el borrado falla
-- cuando Comercial ya cotizó y devolvió pidiendo sacar el ítem.
ALTER TABLE precio_item DROP CONSTRAINT precio_item_item_id_fkey;
ALTER TABLE precio_item ADD CONSTRAINT precio_item_item_id_fkey
    FOREIGN KEY (item_id) REFERENCES item(id) ON DELETE CASCADE;
