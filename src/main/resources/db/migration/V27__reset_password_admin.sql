UPDATE usuario
SET password_hash = '$2b$12$9QH7dKs5ssQk04jxnFZ5GOXHo.eMRx3KgxSGRpkVxEMuU3tJAtF4K',
    actualizado_at = now()
WHERE email = 'admin';
