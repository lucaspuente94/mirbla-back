-- =============================================================================
-- V7__completar_nomenclador_xlsx.sql
-- Motor: PostgreSQL 16
-- Fuente: db.xlsm hojas "CONFIGURACION BASICA" y "Descripciones Comerciales"
--
-- Completa el catálogo con todo el nomenclador de 15 posiciones del Excel:
--   1. modoControl — desagrega FL genérico en FL50/FL150/FL250/FL500
--   2. cantidadBombas — agrega SQM, SOS, SOS X1, SOD, SOM
--   3. moduloConfig (nuevo eje) — M1/M2/M3 con texto completo del XLSX
--   4. materialLinea — agrega sub-variantes TS6/WS6/PVC/PO
--   5. tanque — agrega TQ50 → TQ2500 con sub-códigos de material
--   6. accesoriosAdicionales — nuevo eje PCV90/BI/CAB1-5
--   7. plantilla_eje — vincula todos los ejes del nomenclador a la plantilla SQ
--   8. variante_bloque — omite lineaImpulsion para M1; agrega retención para M3
-- Requiere V1–V6 aplicados.
-- =============================================================================


-- ---------------------------------------------------------------------------
-- 1. modoControl — desagregar FL en cuatro variantes de controlador
--    Fuente: CONFIGURACION BASICA filas 24-27 (subcódigos 50/150/250/500)
-- ---------------------------------------------------------------------------

-- Renombrar el FL genérico existente → FL50 (1 bomba, señal proporcional)
UPDATE valor_eje
SET etiqueta        = 'FL50 – Controlador (1 bomba, dosificación proporcional)',
    sub_codigo      = '50',
    texto_comercial = 'Controlador de dosificación FL50. Señal para dosificación proporcional en equipos de una bomba.'
WHERE id = 'modoControl:FL';

-- FL150 — 1 bomba + alarma de falla
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
(
    'modoControl:FL_150', 'modoControl',
    'FL150 – Controlador (1 bomba, dosificación proporcional + alarma de falla)',
    'FL', '150',
    'Controlador de dosificación FL150. Para equipos de una bomba, señal para dosificación proporcional, y alarma de falla de bomba.',
    false, 1
);

-- FL250 — 2 bombas + alarma + conmutación automática
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
(
    'modoControl:FL_250', 'modoControl',
    'FL250 – Controlador (2 bombas, dosificación proporcional + alarma + conmutación)',
    'FL', '250',
    'Controlador de dosificación FL250. Para equipos de dos bombas, señal para dosificación proporcional, y alarma de falla de bomba (con conmutación de bomba).',
    false, 2
);

-- FL500 — 2 bombas + alarma + conmutación + parámetros remotos
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
(
    'modoControl:FL_500', 'modoControl',
    'FL500 – Controlador (2 bombas, señal proporcional + alarma + conmutación + parámetros remotos)',
    'FL', '500',
    'Controlador de dosificación FL500. Para equipos de dos bombas, señal para dosificación proporcional, alarma de falla de bomba (con conmutación de bomba), y modificación de parámetros remotamente.',
    false, 3
);

-- VF y NTA quedan en orden 4/5 (ya insertados en V3, se reordenan)
UPDATE valor_eje SET orden = 4 WHERE id = 'modoControl:VF';
UPDATE valor_eje SET orden = 5 WHERE id = 'modoControl:NTA';


-- ---------------------------------------------------------------------------
-- 2. cantidadBombas — tipos de sistema faltantes del pos. 1 del nomenclador
--    Fuente: CONFIGURACION BASICA filas 2-8 y Descripciones Comerciales filas 9-15
-- ---------------------------------------------------------------------------

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
(
    'cantidadBombas:SQM', 'cantidadBombas',
    'SQM – Múltiple (N activas + N stand-by)',
    'SQM',
    'Sistema de dosificación compuesto por XXX bombas dosificadoras activas + XXX bombas stand-by para reemplazo de las activas correspondientes llegado el caso de requirieran mantenimiento, equipo diseñado para XXX puntos de inyección.',
    true, 2
),
(
    'cantidadBombas:SOS', 'cantidadBombas',
    'SOS – Odorizador simple (1 activa)',
    'SOS',
    'Sistema de odorización compuesto por 1 bomba odorizadora activa, equipo diseñado para 1 punto de inyección.',
    false, 3
),
(
    'cantidadBombas:SOS_X1', 'cantidadBombas',
    'SOS X1 – Odorizador compacto (1 activa)',
    'SOS X1',
    'Sistema de odorización compacto, compuesto por 1 bomba odorizadora activa, equipo diseñado para 1 punto de inyección.',
    false, 4
),
(
    'cantidadBombas:SOD', 'cantidadBombas',
    'SOD – Odorizador dual (1 activa + 1 stand-by)',
    'SOD',
    'Sistema de odorización compuesto por 1 bomba odorizadora activa + 1 bomba stand-by para reemplazo de la anterior llegado el caso de requerir mantenimiento, equipo diseñado para 1 punto de inyección.',
    false, 5
),
(
    'cantidadBombas:SOM', 'cantidadBombas',
    'SOM – Odorizador múltiple (N activas + N stand-by)',
    'SOM',
    'Sistema de odorización compuesto por XXX bombas odorizadoras activas + XXX bombas stand-by para reemplazo de las activas correspondientes llegado el caso de requirieran mantenimiento, equipo diseñado para XXX puntos de inyección.',
    true, 6
);


-- ---------------------------------------------------------------------------
-- 3. moduloConfig — nuevo eje: M1 / M2 / M3
--    Fuente: CONFIGURACION BASICA filas 10-21 y Descripciones Comerciales filas 17-27
--    texto_draft = true porque los textos provienen del XLSX y tienen marcas pendientes
-- ---------------------------------------------------------------------------

INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
(
    'moduloConfig',
    'Módulo de succión / impulsión',
    'Configuración de las líneas de proceso: M1 (solo succión), M2 (succión + impulsión), M3 (succión + impulsión + retención)',
    false, 3
);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
(
    'moduloConfig:M1', 'moduloConfig',
    'M1 – Succión simple (sin línea de impulsión)',
    'M1',
    'LÍNEA DE SUCCIÓN, compuesta por:
Dos Válvulas de bloqueo tipo esférica; una instalada a la entrada del sistema para bloqueo general; y otra antes de la bureta, para que en caso de ruptura de la misma, se pueda cerrar la válvula, y la dosificación no sea interrumpida.
Filtro tipo "Y" / "C", para evitar que sólidos del producto químico ingresen al sistema, se encuentra instalado al comienzo del sistema.
Nivel / Bureta de calibración: para verificar y/o controlar el volumen del tanque, y el desplazado por embolada de la bomba.
Tubería de interconexión con accesorios de unión del tipo cierre de doble virola / soldados / bridados del mismo material, desde el suministro hasta la bomba.
Los accesorios instalados en la línea de succión, tienen una Presión de Diseño Máxima de 10 bar.

LÍNEA DE SUMINISTRO DE AIRE (aplica solo en bombas neumáticas):
Válvula esférica para habilitar el suministro al equipo.
Tubería de interconexión de línea de aire construida en Acero inoxidable AISI 316 sin costura.',
    true, 0
),
(
    'moduloConfig:M2', 'moduloConfig',
    'M2 – Succión + impulsión (con línea de descarga)',
    'M2',
    'LÍNEA DE SUCCIÓN, compuesta por:
Dos Válvulas de bloqueo tipo esférica; una instalada a la entrada del sistema para bloqueo general; y otra antes de la bureta, para que en caso de ruptura de la misma, se pueda cerrar la válvula, y la dosificación no sea interrumpida.
Filtro tipo "Y" / "C", para evitar que sólidos del producto químico ingresen al sistema, se encuentra instalado al comienzo del sistema.
Nivel / Bureta de calibración: para verificar y/o controlar el volumen del tanque, y el desplazado por embolada de la bomba.
Tubería de interconexión con accesorios de unión del tipo cierre de doble virola / soldados / bridados del mismo material, desde el suministro hasta la bomba.
Los accesorios instalados en la línea de succión, tienen una Presión de Diseño Máxima de 10 bar.

LÍNEA DE SUMINISTRO DE AIRE (aplica solo en bombas neumáticas):
Válvula esférica para habilitar el suministro al equipo.
Tubería de interconexión de línea de aire construida en Acero inoxidable AISI 316 sin costura.

LÍNEA DE IMPULSIÓN, compuesta por:
Válvula(s) de bloqueo tipo esférica instalada a la descarga de la bomba.
Tubería de interconexión con accesorios de unión del tipo cierre de doble virola / soldados / bridados del mismo material, desde la bomba hasta el proceso.
Los accesorios montados en la línea de impulsión son aptos para trabajar a una presión de 70 bar.',
    true, 1
),
(
    'moduloConfig:M3', 'moduloConfig',
    'M3 – Succión + impulsión + válvula de retención',
    'M3',
    'LÍNEA DE SUCCIÓN, compuesta por:
Dos Válvulas de bloqueo tipo esférica; una instalada a la entrada del sistema para bloqueo general; y otra antes de la bureta, para que en caso de ruptura de la misma, se pueda cerrar la válvula, y la dosificación no sea interrumpida.
Filtro tipo "Y" / "C", para evitar que sólidos del producto químico ingresen al sistema, se encuentra instalado al comienzo del sistema.
Nivel / Bureta de calibración: para verificar y/o controlar el volumen del tanque, y el desplazado por embolada de la bomba.
Tubería de interconexión con accesorios de unión del tipo cierre de doble virola / soldados / bridados del mismo material, desde el suministro hasta la bomba.
Los accesorios instalados en la línea de succión, tienen una Presión de Diseño Máxima de 10 bar.

LÍNEA DE SUMINISTRO DE AIRE (aplica solo en bombas neumáticas):
Válvula esférica para habilitar el suministro al equipo.
Tubería de interconexión de línea de aire construida en Acero inoxidable AISI 316 sin costura.

LÍNEA DE IMPULSIÓN, compuesta por:
Válvula(s) de bloqueo tipo esférica instalada a la descarga de la bomba.
Válvula(s) de retención instalada a la descarga de la bomba.
Tubería de interconexión con accesorios de unión del tipo cierre de doble virola / soldados / bridados del mismo material, desde la bomba hasta el proceso.
Los accesorios montados en la línea de impulsión son aptos para trabajar a una presión de 70 bar.',
    true, 2
);

UPDATE eje SET valor_default_id = 'moduloConfig:M2' WHERE id = 'moduloConfig';


-- ---------------------------------------------------------------------------
-- 4. materialLinea — completar con sub-variantes TS6/WS6/PVC/PO del Excel
--    Fuente: CONFIGURACION BASICA sub-códigos de pos. 3 (filas 10-21)
-- ---------------------------------------------------------------------------

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
(
    'materialLinea:TS6', 'materialLinea',
    'TS6 – Tubing AISI 316 (doble virola)',
    'S6', 'TS6',
    'Tubería de interconexión construida en acero inoxidable AISI 316 sin costura, con accesorios tipo cierre de doble virola del mismo material, según norma ASTM A 269 o A 213, dureza HRB 80 máx.',
    false, 2
),
(
    'materialLinea:WS6', 'materialLinea',
    'WS6 – Cañería soldada AISI 316',
    'S6', 'WS6',
    'Tubería de interconexión construida en acero inoxidable AISI 316, conexiones soldadas.',
    false, 3
),
(
    'materialLinea:PVC', 'materialLinea',
    'PVC – Cañería de PVC',
    'PV', 'PVC',
    'Tubería de interconexión construida en PVC, con accesorios bridados o encolados del mismo material.',
    false, 4
),
(
    'materialLinea:PO', 'materialLinea',
    'PO – Cañería de Polipropileno',
    'PV', 'PO',
    'Tubería de interconexión construida en polipropileno, con accesorios soldados por termofusión.',
    false, 5
);


-- ---------------------------------------------------------------------------
-- 5. tanque — completar con todas las capacidades del Excel + sub-códigos de material
--    Fuente: CONFIGURACION BASICA filas 41-48 y Descripciones Comerciales filas 47-55
--    Materiales:  S6 (AISI316 ASME VIII), C6 (AISI316 cúbico), PE (polietileno),
--                 PRFV (PP reforzado con fibra de vidrio), FE (acero al carbono)
-- ---------------------------------------------------------------------------

-- TQ50 — solo PE (estándar para pequeños volúmenes)
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ50_PE', 'tanque', 'TQ50 – 50 L · Polietileno', 'TQ50', 'PE',
 'Tanque de 50 litros de capacidad, construido en polietileno.', false, 3);

-- TQ100
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ100_PE',   'tanque', 'TQ100 – 100 L · Polietileno',         'TQ100', 'PE',   'Tanque de 100 litros de capacidad, construido en polietileno.',                               false, 4),
('tanque:TQ100_S6',   'tanque', 'TQ100 – 100 L · AISI 316 (ASME VIII)','TQ100', 'S6',   'Tanque de 100 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 5),
('tanque:TQ100_PRFV', 'tanque', 'TQ100 – 100 L · PP c/fibra de vidrio','TQ100', 'PRFV', 'Tanque de 100 litros de capacidad, construido en polipropileno reforzado con fibra de vidrio.',false, 6);

-- TQ200
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ200_PE',   'tanque', 'TQ200 – 200 L · Polietileno',         'TQ200', 'PE',   'Tanque de 200 litros de capacidad, construido en polietileno.',                               false, 7),
('tanque:TQ200_S6',   'tanque', 'TQ200 – 200 L · AISI 316 (ASME VIII)','TQ200', 'S6',   'Tanque de 200 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 8),
('tanque:TQ200_PRFV', 'tanque', 'TQ200 – 200 L · PP c/fibra de vidrio','TQ200', 'PRFV', 'Tanque de 200 litros de capacidad, construido en polipropileno reforzado con fibra de vidrio.',false, 9);

-- TQ300
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ300_PE',   'tanque', 'TQ300 – 300 L · Polietileno',         'TQ300', 'PE',   'Tanque de 300 litros de capacidad, construido en polietileno.',                               false, 10),
('tanque:TQ300_S6',   'tanque', 'TQ300 – 300 L · AISI 316 (ASME VIII)','TQ300', 'S6',   'Tanque de 300 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 11),
('tanque:TQ300_PRFV', 'tanque', 'TQ300 – 300 L · PP c/fibra de vidrio','TQ300', 'PRFV', 'Tanque de 300 litros de capacidad, construido en polipropileno reforzado con fibra de vidrio.',false, 12);

-- TQ500
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ500_PE',   'tanque', 'TQ500 – 500 L · Polietileno',         'TQ500', 'PE',   'Tanque de 500 litros de capacidad, construido en polietileno.',                               false, 13),
('tanque:TQ500_S6',   'tanque', 'TQ500 – 500 L · AISI 316 (ASME VIII)','TQ500', 'S6',   'Tanque de 500 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 14),
('tanque:TQ500_PRFV', 'tanque', 'TQ500 – 500 L · PP c/fibra de vidrio','TQ500', 'PRFV', 'Tanque de 500 litros de capacidad, construido en polipropileno reforzado con fibra de vidrio.',false, 15),
('tanque:TQ500_FE',   'tanque', 'TQ500 – 500 L · Acero al carbono',    'TQ500', 'FE',   'Tanque de 500 litros de capacidad, construido en acero al carbono.',                          false, 16);

-- TQ1000 (ya existe TQ1000 sin sub-código → se mantiene; agrego variantes con material)
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ1000_S6',  'tanque', 'TQ1000 – 1000 L · AISI 316 (ASME VIII)',  'TQ1000', 'S6',  'Tanque de 1000 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 17),
('tanque:TQ1000_C6',  'tanque', 'TQ1000 – 1000 L · AISI 316 cúbico',       'TQ1000', 'C6',  'Tanque cúbico de 1000 litros de capacidad, construido en acero inoxidable AISI 316.', false, 18),
('tanque:TQ1000_PE',  'tanque', 'TQ1000 – 1000 L · Polietileno',            'TQ1000', 'PE',  'Tanque de 1000 litros de capacidad, construido en polietileno.', false, 19),
('tanque:TQ1000_FE',  'tanque', 'TQ1000 – 1000 L · Acero al carbono',       'TQ1000', 'FE',  'Tanque de 1000 litros de capacidad, construido en acero al carbono.', false, 20);

-- TQ1500
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ1500_PE',  'tanque', 'TQ1500 – 1500 L · Polietileno',            'TQ1500', 'PE',  'Tanque de 1500 litros de capacidad, construido en polietileno.', false, 21),
('tanque:TQ1500_S6',  'tanque', 'TQ1500 – 1500 L · AISI 316 (ASME VIII)',  'TQ1500', 'S6',  'Tanque de 1500 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 22),
('tanque:TQ1500_FE',  'tanque', 'TQ1500 – 1500 L · Acero al carbono',       'TQ1500', 'FE',  'Tanque de 1500 litros de capacidad, construido en acero al carbono.', false, 23);

-- TQ2000 (ya existe TQ2000 sin sub-código → se mantiene; agrego variantes)
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ2000_S6',  'tanque', 'TQ2000 – 2000 L · AISI 316 (ASME VIII)',  'TQ2000', 'S6',  'Tanque de 2000 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 24),
('tanque:TQ2000_C6',  'tanque', 'TQ2000 – 2000 L · AISI 316 cúbico',       'TQ2000', 'C6',  'Tanque cúbico de 2000 litros de capacidad, construido en acero inoxidable AISI 316.', false, 25),
('tanque:TQ2000_PE',  'tanque', 'TQ2000 – 2000 L · Polietileno',            'TQ2000', 'PE',  'Tanque de 2000 litros de capacidad, construido en polietileno.', false, 26),
('tanque:TQ2000_FE',  'tanque', 'TQ2000 – 2000 L · Acero al carbono',       'TQ2000', 'FE',  'Tanque de 2000 litros de capacidad, construido en acero al carbono.', false, 27);

-- TQ2500
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, sub_codigo, texto_comercial, texto_draft, orden) VALUES
('tanque:TQ2500_S6',  'tanque', 'TQ2500 – 2500 L · AISI 316 (ASME VIII)',  'TQ2500', 'S6',  'Tanque de 2500 litros de capacidad, construido en acero inoxidable AISI 316 según ASME VIII.', false, 28),
('tanque:TQ2500_C6',  'tanque', 'TQ2500 – 2500 L · AISI 316 cúbico',       'TQ2500', 'C6',  'Tanque cúbico de 2500 litros de capacidad, construido en acero inoxidable AISI 316.', false, 29),
('tanque:TQ2500_PE',  'tanque', 'TQ2500 – 2500 L · Polietileno',            'TQ2500', 'PE',  'Tanque de 2500 litros de capacidad, construido en polietileno.', false, 30),
('tanque:TQ2500_FE',  'tanque', 'TQ2500 – 2500 L · Acero al carbono',       'TQ2500', 'FE',  'Tanque de 2500 litros de capacidad, construido en acero al carbono.', false, 31);


-- ---------------------------------------------------------------------------
-- 6. accesoriosAdicionales — nuevo eje para los adicionales fuera del sistema
--    Fuente: CONFIGURACION BASICA filas 88-93 y Descripciones Comerciales filas 96-102
--    PCV90, BI, CAB1, CAB2, CAB3, CAB4, CAB5
-- ---------------------------------------------------------------------------

INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
(
    'accesoriosAdicionales',
    'Adicionales',
    'Opcionales con códigos de ingeniería propios: módulo de regulación de alta presión, boquillas de inyección, cabinas metálicas',
    false, NULL
);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
(
    'accesoriosAdicionales:PCV90', 'accesoriosAdicionales',
    'PCV90 – Módulo de regulación alta presión (90 bar)',
    'PCV90',
    'Módulo de regulación de alta presión, apto para 90 bar, para alimentación al sistema de odorización. Permite tomar gas a alta presión para suministro del equipo. Incluye los soportes y montaje en el sistema de regulación de baja del odorizador.',
    false, 0
),
(
    'accesoriosAdicionales:BI', 'accesoriosAdicionales',
    'BI – Boquilla de inyección',
    'BI',
    'Boquilla de inyección para dispersar el químico dentro de la cañería. Permite por su diseño una correcta difusión en forma de "Spray" del químico a inyectar. Sistema de inyección tipo retráctil bajo presión, construida en Acero Inoxidable AISI 316.',
    false, 1
),
(
    'accesoriosAdicionales:CAB1', 'accesoriosAdicionales',
    'CAB1 – Cabina metálica para SOS X1 (sin SBC)',
    'CAB1',
    'Cabina metálica para Sistema Odorizador X1 sin SBC. Su diseño permite que el operador no deba ingresar al habitáculo evitando así emanaciones accidentales de vapores de odorante. Aprobada por ENARSA y ENARGAS. Gabinete IP54, construcción modular, perfil en chapa galvanizada, ventilación con extractor 6" y filtro de carbono activo, esquema de pintura poliéster en polvo color RAL 7032. Medidas externas aprox.: 1100 × 1100 × 1700 mm. Incluye módulo de interconexión (kits de tubing y eléctrico). Instalación final en obra.',
    false, 2
),
(
    'accesoriosAdicionales:CAB2', 'accesoriosAdicionales',
    'CAB2 – Cabina metálica para SOS X1 (SBC 100 L)',
    'CAB2',
    'Cabina metálica para Sistema Odorizador X1 con SBC 100 L. Mismas características constructivas que CAB1. Incluye módulo de interconexión (kits de tubing y eléctrico). Instalación final en obra.',
    false, 3
),
(
    'accesoriosAdicionales:CAB3', 'accesoriosAdicionales',
    'CAB3 – Cabina metálica para SOS X1 (SBC 450 L)',
    'CAB3',
    'Cabina metálica para Sistema Odorizador X1 con SBC 450 L. Mismas características constructivas que CAB1. Incluye módulo de interconexión (kits de tubing y eléctrico). Instalación final en obra.',
    false, 4
),
(
    'accesoriosAdicionales:CAB4', 'accesoriosAdicionales',
    'CAB4 – Cabina metálica para SOD (SBC 450 L)',
    'CAB4',
    'Cabina metálica para Sistema Odorizador SOD con SBC 450 L. Mismas características constructivas que CAB1 con dimensiones adaptadas al equipo dual. Incluye módulo de interconexión (kits de tubing y eléctrico). Instalación final en obra.',
    false, 5
),
(
    'accesoriosAdicionales:CAB5', 'accesoriosAdicionales',
    'CAB5 – Cabina metálica para SOD (SBC 1100 L)',
    'CAB5',
    'Cabina metálica para Sistema Odorizador SOD con SBC 1100 L. Mismas características constructivas que CAB1 con dimensiones adaptadas al equipo dual de mayor capacidad. Incluye módulo de interconexión (kits de tubing y eléctrico). Instalación final en obra.',
    false, 6
);


-- ---------------------------------------------------------------------------
-- 7. plantilla_eje — vincular todos los ejes del nomenclador a la plantilla SQ
--    Los ejes de pos. 4-15 ya existen en la tabla eje (V3) pero NO estaban
--    vinculados a ninguna plantilla. Con estos registros aparecen en el wizard.
--    Los existentes en V3 (cantidadBombas/materialLinea/tanque/etc.) ya tienen
--    orden 0-6; los nuevos continúan a partir de 7.
-- ---------------------------------------------------------------------------

INSERT INTO plantilla_eje (plantilla_id, eje_id, default_valor_id, orden) VALUES
-- pos. 3a (nuevo eje)
('SQ', 'moduloConfig',          'moduloConfig:M2',           7),
-- pos. 4
('SQ', 'operacion',             'operacion:M',               8),
-- pos. 5
('SQ', 'modoControl',           'modoControl:FL',            9),
-- pos. 6
('SQ', 'senalControl',          'senalControl:PE1',         10),
-- pos. 7
('SQ', 'suministroElectrico',   'suministroElectrico:SR_F', 11),
-- pos. 9
('SQ', 'indicadorNivel',        'indicadorNivel:CMN',       12),
-- pos. 10
('SQ', 'valvulaTanque',         'valvulaTanque:VCU',        13),
-- pos. 11
('SQ', 'valvulaSeguridad',      'valvulaSeguridad:SV',      14),
-- pos. 12
('SQ', 'indicadorPresion',      'indicadorPresion:IP_0',    15),
-- pos. 13
('SQ', 'transmissorCaudal',     'transmissorCaudal:TDC',    16),
-- pos. 14
('SQ', 'montajeSistema',        'montajeSistema:EST_FE',    17),
-- pos. 15 (ya tenía valores en DB; multi-selección sin default único)
('SQ', 'accesoriosEspeciales',  NULL,                       18),
-- adicionales fuera del sistema (nuevo eje; multi-selección sin default)
('SQ', 'accesoriosAdicionales', NULL,                       19);


-- ---------------------------------------------------------------------------
-- 8. variante_bloque — M1 no lleva línea de impulsión; M3 lleva retención
--
--    La lógica de selección usa orden ascendente (menor = mayor prioridad).
--    Las variantes existentes en V3 para lineaImpulsion son:
--      orden 0: {"materialLinea":"PP"} → PP content
--      orden 1: {}                     → default (AISI316)
--    Se agregan variantes negativas para que M1/M3 se evalúen primero.
-- ---------------------------------------------------------------------------

-- M1: omitir lineaImpulsion (M1 no tiene línea de descarga)
INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, omitir, orden) VALUES
(
    'lineaImpulsion',
    '{"moduloConfig": "M1"}'::jsonb,
    '[]'::jsonb,
    '[]'::jsonb,
    true,
    -3
);

-- M3 + PP: impulsión con material sintético e incluye válvula de retención
INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, omitir, orden) VALUES
(
    'lineaImpulsion',
    '{"moduloConfig": "M3", "materialLinea": "PP"}'::jsonb,
    '[]'::jsonb,
    '[
        {"n":1,"t":"Tubería de interconexión construida en material sintético Hidro 3 tricapa con accesorios soldados por termofusión"},
        {"n":1,"t":"{cantidadValvulasImpulsion} válvulas de bloqueo tipo esférica en material sintético (polipropileno), la primera instalada a la salida del sistema"},
        {"n":1,"t":"Válvula de retención a la salida de químico del sistema, que asegura una correcta dosificación independizando las presiones o velocidades de flujo del proceso"},
        {"n":1,"t":"Válvula de alivio seteada según TAG, con Pset 10 % por encima de la presión máxima indicada en la línea","flags":["confirmar"]},
        {"n":1,"t":"Manómetro"},
        {"n":1,"t":"Máxima presión de trabajo en la línea de impulsión: {presionImpulsion}"}
    ]'::jsonb,
    false,
    -2
);

-- M3 + AISI316: impulsión estándar e incluye válvula de retención
INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, omitir, orden) VALUES
(
    'lineaImpulsion',
    '{"moduloConfig": "M3"}'::jsonb,
    '[]'::jsonb,
    '[
        {"n":1,"t":"Tubería de interconexión construida en acero inoxidable AISI 316 sin costura, con accesorios de interconexión tipo cierre de doble virola del mismo material, según norma ASTM A 269 o A 213, dureza HRB 80 máx."},
        {"n":1,"t":"{cantidadValvulasImpulsion} válvula(s) de bloqueo tipo esférica de cuerpo forjado y bolilla en acero inoxidable AISI 316 (marca INDAVE), la primera instalada a la salida del sistema"},
        {"n":1,"t":"Válvula de retención a la salida de químico del sistema, que asegura una correcta dosificación independizando las presiones o velocidades de flujo del proceso"},
        {"n":1,"t":"Válvula de alivio seteada según TAG, con Pset 10 % por encima de la presión máxima indicada en la línea","flags":["confirmar"]},
        {"n":1,"t":"Manómetro"},
        {"n":1,"t":"Máxima presión de trabajo en la línea de impulsión: {presionImpulsion}"}
    ]'::jsonb,
    false,
    -1
);
