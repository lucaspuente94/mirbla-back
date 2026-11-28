-- V8: corrige SVI→SV1 en valvulaSeguridad y agrega tipos de tanque faltantes (C6, PE, PRFV, FE)

-- 1) Renombrar valvulaSeguridad:SVI → valvulaSeguridad:SV1
INSERT INTO valor_eje (id, eje_id, codigo_corto, etiqueta, texto_comercial, texto_draft, sub_codigo, orden, activo)
SELECT
    'valvulaSeguridad:SV1', eje_id, 'SV1', 'SV1 – Alivio con bloqueo de raíz',
    texto_comercial, texto_draft, sub_codigo, orden, activo
FROM valor_eje WHERE id = 'valvulaSeguridad:SVI'
ON CONFLICT (id) DO NOTHING;

DELETE FROM valor_eje WHERE id = 'valvulaSeguridad:SVI';

-- 2) Tipos de tanque faltantes
INSERT INTO valor_eje (id, eje_id, codigo_corto, etiqueta, texto_comercial, texto_draft, orden, activo) VALUES
('materialTanque:C6',   'materialTanque', 'C6',   'C6 – AISI 316 cúbico',                             'Cúbico construido en AISI 316. Válvulas de bloqueo tipo esférica de Acero Inoxidable AISI 316 para carga, purga y conexión al sistema.', false, 2, true),
('materialTanque:PE',   'materialTanque', 'PE',   'PE – Polietileno',                                 'Material de construcción Polietileno, con protección UV. Carga superior por tapa roscada, descarga inferior total con válvula esférica en material sintético.', false, 3, true),
('materialTanque:PRFV', 'materialTanque', 'PRFV', 'PRFV – Polipropileno reforzado c/fibra de vidrio', 'Material de construcción PRFV (Plástico reforzado con fibra de vidrio).', false, 4, true),
('materialTanque:FE',   'materialTanque', 'FE',   'FE – Acero al carbono',                            'Material de construcción acero al carbono.', false, 5, true)
ON CONFLICT (id) DO NOTHING;
