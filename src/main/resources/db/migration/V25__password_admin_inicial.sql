-- Reemplaza la contraseña inicial del usuario admin sembrado en V3.
-- Solo si sigue siendo la de fábrica: no pisa una contraseña que ya se cambió.
UPDATE usuario
SET password_hash = '$2y$12$3ARj7Pf0wULkj9CEFt.8ROjAEhS6WIwJkhpMERz.Ga.aLDgkkrMzG',
    actualizado_at = now()
WHERE email = 'admin'
  AND password_hash = '$2b$10$uPsuiustRpxg989OwtsA2OOoI1H2w8an5oFTkXi0aQZIHgzrazCUq';
