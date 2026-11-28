-- =============================================================================
-- V3__seed_catalogo.sql
-- Motor: PostgreSQL 16
-- Datos iniciales del catálogo Mirbla.
-- Fuentes:
--   · demo/src/data/catalogo/ejes.js        → ejes y valores de la demo
--   · demo/src/data/catalogo/bombas.js      → familias, modelos, desempeño
--   · demo/src/data/catalogo/bloques.js     → bloques y variantes
--   · demo/src/data/catalogo/plantillas.js  → plantillas, tipos de ítem
--   · demo/src/data/catalogo/parametros.js  → parámetros de proceso
--   · demo/src/data/textos.js               → notas de biblioteca
--   · db.xlsm hoja "CONFIGURACION BASICA"   → ejes pos.4-15 con sub-códigos
--   · db.xlsm hoja "Descripciones Comerciales" → textos comerciales
-- Requiere V1 y V2 aplicados.
-- =============================================================================

-- ---------------------------------------------------------------------------
-- PASO 2 — PARÁMETROS DE PROCESO
-- Fuente: demo/src/data/catalogo/parametros.js → PARAMETROS_PROCESO (14 items)
-- ---------------------------------------------------------------------------
INSERT INTO parametro_proceso (nombre, unidad_canonica, descripcion, orden) VALUES
    ('Químico a dosificar',           NULL,     'Texto libre: nombre del producto a dosificar',                               1),
    ('Concentración',                 NULL,     'Texto libre: ej. 0,025 % P/P',                                               2),
    ('Densidad',                      'kg/m³',  'Densidad del producto a dosificar',                                          3),
    ('Viscosidad',                    NULL,     'Texto libre: ej. 800 a 1.000 cP',                                            4),
    ('Caudal mínimo',                 'l/h',    'Caudal mínimo requerido en unidad canónica l/h',                             5),
    ('Caudal máximo',                 'l/h',    'Caudal máximo requerido; usado para selección de bomba',                     6),
    ('Caudal de solución diluida',    'l/h',    'Caudal de solución ya diluida (sistemas de polímero)',                       7),
    ('Caudal de polvo',               'kg/h',   'Caudal de polvo seco para sistemas DPC/SPP',                                 8),
    ('Presión de succión',            'bar',    'Presión de succión en unidad canónica bar',                                  9),
    ('Presión de descarga',           'bar',    'Presión de descarga del proceso; usada para verificar PSV',                 10),
    ('Presión de aire disponible',    'bar',    'Presión de aire comprimido disponible en sitio',                            11),
    ('Temperatura de operación',      '°C',     'Temperatura del fluido a dosificar',                                        12),
    ('Energía eléctrica disponible',  NULL,     'Texto libre: ej. 220/380 V, 50 Hz',                                        13),
    ('Clasificación de área',         NULL,     'Opción: Área explosiva (Exd) | Área no clasificada',                        14);


-- ---------------------------------------------------------------------------
-- PASO 3 — TIPOS DE ÍTEM
-- Fuente: demo/src/data/catalogo/plantillas.js → TIPOS_BASE (7 tipos)
-- ---------------------------------------------------------------------------
INSERT INTO tipo_item (nombre, descripcion) VALUES
    ('Sistemas de dosificación',   'Skids completos con bomba, tanque, tablero y líneas'),
    ('Bombas dosificadoras',       'Bombas sueltas con motor, sin skid'),
    ('Sistemas de polímero',       'Preparación y dosificación de polímero seco'),
    ('Agitadores',                 'Módulos de agitación para depósitos de polímero'),
    ('Tableros de comando',        'Tableros eléctricos de potencia e instrumentación'),
    ('Servicios',                  'Start-up, entrenamiento y kits de repuestos'),
    ('Adicionales y deducciones',  'Adicionales técnicos y deducciones por alternativas');

-- IDs asignados: sistemas=1, bombas=2, polimero=3, agitadores=4, tableros=5, servicios=6, adicionales=7


-- ---------------------------------------------------------------------------
-- PASO 4 — EJES DE LA DEMO (8 ejes)
-- Fuente: demo/src/data/catalogo/ejes.js → EJES_BASE
-- Los IDs de los valores usan el patrón eje_id:local_id.
-- ---------------------------------------------------------------------------

-- 4a. Ejes (sin valor_default_id aún; se actualiza al final de este paso)
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('cantidadBombas', 'Bombas',              'Configuración simple (1 activa) o dual (1+1 stand-by)', true,  1),
    ('materialLinea',  'Material de líneas',  'Material de tubing/cañería de succión e impulsión',     true,  3),
    ('clasePresion',   'Presión de impulsión','Clase de presión del sistema: baja, media o alta',       true,  NULL),
    ('area',           'Área clasificada',    'Clasificación eléctrica: Exd (zona 2) o estándar IP55', true,  NULL),
    ('tanque',         'Depósito químico',    'Modelo y capacidad del depósito de producto',           true,  8),
    ('tablero',        'Tablero de potencia', 'Tipo de comando eléctrico: ON-OFF o variador',          true,  NULL),
    ('caudalimetro',   'Caudalímetro',        'Tecnología de medición de caudal',                      false, NULL),
    ('materialTanque', 'Material del tanque', 'Material de construcción del tanque de preparación',   false, NULL);

-- 4b. Valores — cantidadBombas
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('cantidadBombas:1', 'cantidadBombas', '1 activa',            'SQS',
     'Sistema de dosificación compuesto por 1 bomba dosificadora activa, equipo diseñado para 1 punto de inyección.', 0),
    ('cantidadBombas:2', 'cantidadBombas', '1 activa + 1 stand-by', 'SQD',
     'Sistema de dosificación compuesto por 1 bomba dosificadora activa + 1 bomba stand-by para reemplazo de la anterior, llegado el caso de requerir mantenimiento la misma; equipo diseñado para 1 punto de inyección.', 1);

-- 4c. Valores — materialLinea
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('materialLinea:AISI316', 'materialLinea', 'AISI 316 tubing',      'S6', 'acero inoxidable AISI 316', 0),
    ('materialLinea:PP',      'materialLinea', 'Polipropileno / PVC',  'PV', 'material sintético (polipropileno)', 1);

-- 4d. Valores — clasePresion
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('clasePresion:1000', 'clasePresion', 'Baja < 1.000 PSI',  'BP', 'BAJA PRESIÓN < 1.000 PSI',  0),
    ('clasePresion:3100', 'clasePresion', 'Media < 3.100 PSI', 'MP', 'MEDIA PRESIÓN < 3.100 PSI', 1),
    ('clasePresion:6000', 'clasePresion', 'Alta < 6.000 PSI',  'AP', 'ALTA PRESIÓN < 6.000 PSI',  2);

-- 4e. Valores — area
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('area:EXD', 'area', 'Exd (ATEX / IECEx)', 'EX', 'Área clasificada zona 2 GR IIA T3', 0),
    ('area:STD', 'area', 'Estándar IP55',       'ST', 'Área no clasificada, motor IP55',    1);

-- 4f. Valores — tanque
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('tanque:TQ1000',  'tanque', 'TQ1000 PEAD 1.000 L',       'TQ1000',   'Tanque de 1000 litros de capacidad.',     0),
    ('tanque:TQ2000',  'tanque', 'TQ2000 AISI 316 2.000 L',   'TQ2000S6', 'Tanque de 2000 litros de capacidad.',     1),
    ('tanque:BIN1000', 'tanque', 'BIN1000 cúbico 1.000 L',    'BIN1000',  'Tanque cúbico de 1000 litros (BIN).', 2);

-- 4g. Valores — tablero
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('tablero:ONOFF', 'tablero', 'Marcha-parada ON-OFF',   'M1', NULL, 0),
    ('tablero:VDF',   'tablero', 'Variador de frecuencia', 'M3', NULL, 1);

-- 4h. Valores — caudalimetro
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('caudalimetro:MICROMOTION', 'caudalimetro', 'Micromotion Elite CMF', 'CM', NULL, 0),
    ('caudalimetro:RUEDAS',      'caudalimetro', 'Ruedas ovaladas LC',    'LC', NULL, 1),
    ('caudalimetro:NINGUNO',     'caudalimetro', 'Sin caudalímetro',      '',   NULL, 2);

-- 4i. Valores — materialTanque
INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, orden) VALUES
    ('materialTanque:INOX', 'materialTanque', 'Acero inoxidable AISI 304', 'INOXIDABLE',    'acero inoxidable AISI 304', 0),
    ('materialTanque:PP',   'materialTanque', 'Polipropileno',             'POLIPROPILENO', 'polipropileno',              1);

-- 4j. Actualizar defaults de los ejes de la demo
UPDATE eje SET valor_default_id = 'cantidadBombas:1' WHERE id = 'cantidadBombas';
UPDATE eje SET valor_default_id = 'materialLinea:AISI316' WHERE id = 'materialLinea';
UPDATE eje SET valor_default_id = 'clasePresion:1000' WHERE id = 'clasePresion';
UPDATE eje SET valor_default_id = 'area:EXD' WHERE id = 'area';
UPDATE eje SET valor_default_id = 'tanque:TQ1000' WHERE id = 'tanque';
UPDATE eje SET valor_default_id = 'tablero:ONOFF' WHERE id = 'tablero';
UPDATE eje SET valor_default_id = 'caudalimetro:MICROMOTION' WHERE id = 'caudalimetro';
UPDATE eje SET valor_default_id = 'materialTanque:INOX' WHERE id = 'materialTanque';


-- ---------------------------------------------------------------------------
-- PASO 5 — EJES DEL EXCEL (11 ejes, posiciones 4-15 del nomenclador)
-- Fuente: db.xlsm hoja "CONFIGURACION BASICA" y "Descripciones Comerciales"
-- Los textos con XXX se cargan con texto_draft = true.
-- ---------------------------------------------------------------------------

-- 5a. operacion (pos. 4) — M / A
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('operacion', 'Operación', 'Modo de operación del equipo: manual o automatizado', false, 4);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('operacion:M', 'operacion', 'Manual',      'M', 'Equipo operado manualmente.', false, 0),
    ('operacion:A', 'operacion', 'Automático',  'A', 'Equipo de operación automatizada', false, 1);

UPDATE eje SET valor_default_id = 'operacion:M' WHERE id = 'operacion';

-- 5b. modoControl (pos. 5) — FL / VF / NTA
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('modoControl', 'Modo de control', 'Controlador de dosificación FL, vigilador de flujo VF o nivel de tanque automático NTA', false, 5);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('modoControl:FL',  'modoControl', 'FL – Controlador de dosificación', 'FL',
     'Controlador de dosificación. Señal para dosificación proporcional (50 pulsos/min — 1 bomba).', false, 0),
    ('modoControl:VF',  'modoControl', 'VF – Vigilador de flujo',          'VF',
     'Vigilador de Flujo.', false, 1),
    ('modoControl:NTA', 'modoControl', 'NTA – Nivel de tanque automático', 'NTA',
     'Nivel de Tanque Automático: Se detiene el sistema cuando el nivel del tanque da alarma de nivel bajo.', false, 2);

UPDATE eje SET valor_default_id = 'modoControl:FL' WHERE id = 'modoControl';

-- 5c. senalControl (pos. 6) — N / PE1 / PE2 / PE3 / PLC / TEM / IN
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('senalControl', 'Señal de control', 'Tipo de señal de control de la bomba dosificadora', false, 6);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('senalControl:N',   'senalControl', 'N – Neumático',                   'N',
     'Neumático (3 ÷ 15 PSI) (6 ÷ 30 PSI).', false, 0),
    ('senalControl:PE1', 'senalControl', 'PE1 – Señal eléctrica constante', 'PE1',
     'Se enciende el sistema con una señal eléctrica constante, y se apaga el sistema cuando no hay señal eléctrica.', false, 1),
    ('senalControl:PE2', 'senalControl', 'PE2 – Pulsos eléctricos',         'PE2',
     'Los pulsos eléctricos comandan el régimen de pulsaciones de la bomba.', false, 2),
    ('senalControl:PE3', 'senalControl', 'PE3 – Bi-estable',                'PE3',
     'Con placa Bi-Estable, el 1º Pulso activa el sistema, el 2º para el sistema.', false, 3),
    ('senalControl:PLC', 'senalControl', 'PLC – Controlador lógico',        'PLC',
     'Controlador Lógico Programable.', false, 4),
    ('senalControl:TEM', 'senalControl', 'TEM – Temporizador',              'TEM',
     'Temporizador.', false, 5),
    ('senalControl:IN',  'senalControl', 'IN – Incrementador de señales',   'IN',
     'Módulo Incrementador de Señales', false, 6);

UPDATE eje SET valor_default_id = 'senalControl:PE1' WHERE id = 'senalControl';

-- 5d. suministroElectrico (pos. 7) — SR / EEX / PS  con sub-códigos B/F
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('suministroElectrico', 'Suministro eléctrico', 'Tipo de suministro eléctrico del tablero', false, 7);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, sub_codigo, orden) VALUES
    ('suministroElectrico:SR_B',  'suministroElectrico', 'SR – Red + batería',          'SR',  'Suministro Eléctrico de red. Estanco con batería.', false,  'B', 0),
    ('suministroElectrico:SR_F',  'suministroElectrico', 'SR – Red + fuente',           'SR',  'Suministro Eléctrico de red. Estanco con fuente.',  false,  'F', 1),
    ('suministroElectrico:EEX',   'suministroElectrico', 'EEX – A prueba de explosión', 'EEX', 'Suministro eléctrico a prueba de Explosión con fuente.', false, NULL, 2),
    ('suministroElectrico:PS',    'suministroElectrico', 'PS – Panel solar',            'PS',  'Panel Solar.', false, NULL, 3);

UPDATE eje SET valor_default_id = 'suministroElectrico:SR_F' WHERE id = 'suministroElectrico';

-- 5e. indicadorNivel (pos. 9) — NT / CMN / CMNL / LS / LT / SNTC / NMV
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('indicadorNivel', 'Indicador de nivel de tanque', 'Instrumento para medición/control de nivel del depósito químico', false, 9);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('indicadorNivel:NT',   'indicadorNivel', 'NT – Nivel de vidrio pirex',         'NT',
     'Nivel de tanque, de vidrio pirex con protección mecánica de acero al carbono revestido con pintura epoxi, con válvulas de bloqueo en ambos extremos de cierre automático por ruptura del vidrio construidas en acero inoxidable AISI 316.',
     false, 0),
    ('indicadorNivel:CMN',  'indicadorNivel', 'CMN – Control magnético de nivel',   'CMN',
     'Control Magnético de Nivel, de bajo y muy bajo nivel, instalado en el depósito de producto, construido en Ac. Inoxidable AISI 316 con carcasa APE apta para áreas clasificadas. Entrega alarmas que podrán ser enviadas al panel de control para su posterior supervisión.',
     false, 1),
    ('indicadorNivel:CMNL', 'indicadorNivel', 'CMNL – Control magnético lateral',  'CMNL',
     'Control magnético de nivel, lateral.', false, 2),
    ('indicadorNivel:LS',   'indicadorNivel', 'LS – Level Switch (horquilla)',      'LS',
     'Level Switch (Horquilla Vibrante), para instalarse en el depósito de producto y sensar el nivel del mismo.',
     false, 3),
    ('indicadorNivel:LT',   'indicadorNivel', 'LT – Transmisor de nivel',          'LT',
     'Transmisor de Nivel Diferencial con Salida de señal analógica.', false, 4),
    ('indicadorNivel:SNTC', 'indicadorNivel', 'SNTC – Sensor capacitivo',          'SNTC',
     'Sensor de Nivel de Tanque Capacitivo', false, 5),
    ('indicadorNivel:NMV',  'indicadorNivel', 'NMV – Nivel magnético visual',      'NMV',
     'Nivel Magnético con Indicador Visual expresado en porcentaje. (Sólo aplica en tanques de 50 litros)',
     false, 6);

UPDATE eje SET valor_default_id = 'indicadorNivel:CMN' WHERE id = 'indicadorNivel';

-- 5f. valvulaTanque (pos. 10) — VCU / VCUF / OBT
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('valvulaTanque', 'Válvula de tanque', 'Válvula de protección montada en la parte superior del depósito químico', false, 10);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('valvulaTanque:VCU',  'valvulaTanque', 'VCU – Sobrepresión y vacío',                  'VCU',
     'Válvula de Tanque: Válvula de sobrepresión y vacío, componente de seguridad diseñado para proteger el tanque contra la ruptura o implosión, se monta en parte superior del Tanque de producto.',
     false, 0),
    ('valvulaTanque:VCUF', 'valvulaTanque', 'VCUF – Sobrepresión con arrestallama',        'VCUF',
     'Válvula de Tanque: Válvula de sobrepresión y vacío con arrestallama, componente de seguridad diseñado para proteger el tanque contra la ruptura o implosión, se monta en parte superior del Tanque de producto.',
     false, 1),
    ('valvulaTanque:OBT',  'valvulaTanque', 'OBT – Válvula con obturador',                'OBT',
     'Válvula de Tanque: Válvula con obturador.', false, 2);

UPDATE eje SET valor_default_id = 'valvulaTanque:VCU' WHERE id = 'valvulaTanque';

-- 5g. valvulaSeguridad (pos. 11) — SV / SVI / SV2
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('valvulaSeguridad', 'Válvula de seguridad', 'Módulo PSV instalado en línea de impulsión', false, 11);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('valvulaSeguridad:SV',  'valvulaSeguridad', 'SV – Válvula de alivio',                   'SV',
     'Módulo de Válvula de alivio externa: PSV tipo instrumentación instalada en la línea de impulsión, seteada a un 20% por encima de la presión de descarga, fabricada en Acero Inoxidable 316, con retorno al tanque mediante tubería AISI 316.',
     false, 0),
    ('valvulaSeguridad:SVI', 'valvulaSeguridad', 'SVI – Alivio con bloqueo de raíz',         'SVI',
     'Módulo de Válvula de alivio externa con bloqueo: PSV tipo instrumentación con válvula de bloqueo de raíz para deshabilitar la PSV por mantenimiento.',
     false, 1),
    ('valvulaSeguridad:SV2', 'valvulaSeguridad', 'SV2 – Alivio en línea de suministro',      'SV2',
     'Módulo válvula de Seguridad y Alivio en Línea de suministro: PSV instalada en la línea de suministro para limitar la presión de entrada a la bomba dosificadora.',
     false, 2);

UPDATE eje SET valor_default_id = 'valvulaSeguridad:SV' WHERE id = 'valvulaSeguridad';

-- 5h. indicadorPresion (pos. 12) — IP / PTI  con sub-código 0/1/2/3
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('indicadorPresion', 'Indicador de presión', 'Instrumento de medición de presión en línea de descarga', false, 12);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, sub_codigo, orden) VALUES
    ('indicadorPresion:IP_0',  'indicadorPresion', 'IP – Manómetro s/bloqueo',               'IP',
     'Módulo de Indicador de presión en línea de descarga: Manómetro Ø 4'' con glicerina, carcaza AISI 304, rango 0 a 30 Kg/cm², sin válvula de bloqueo.',
     false, '0', 0),
    ('indicadorPresion:IP_1',  'indicadorPresion', 'IP – Manómetro c/bloqueo',               'IP',
     'Módulo de Indicador de presión en línea de descarga: Manómetro Ø 4'' con glicerina, carcaza AISI 304, con válvula de bloqueo.',
     false, '1', 1),
    ('indicadorPresion:IP_2',  'indicadorPresion', 'IP – Manómetro c/manifold',              'IP',
     'Módulo de Indicador de presión en línea de descarga: Manómetro con Manifold de bloqueo y purga.',
     false, '2', 2),
    ('indicadorPresion:IP_3',  'indicadorPresion', 'IP – Manómetro c/bloqueo y manifold',   'IP',
     'Módulo de Indicador de presión en línea de descarga: Manómetro con válvula de bloqueo y Manifold de bloqueo y purga.',
     false, '3', 3),
    ('indicadorPresion:PTI_0', 'indicadorPresion', 'PTI – Transmisor s/bloqueo',             'PTI',
     'Módulo de Transmisor de Presión en línea de descarga, con display y salida analógica, sin válvula de bloqueo.',
     false, '0', 4),
    ('indicadorPresion:PTI_1', 'indicadorPresion', 'PTI – Transmisor c/bloqueo',             'PTI',
     'Módulo de Transmisor de Presión en línea de descarga, con display y salida analógica, con válvula de bloqueo.',
     false, '1', 5),
    ('indicadorPresion:PTI_2', 'indicadorPresion', 'PTI – Transmisor c/manifold',            'PTI',
     'Módulo de Transmisor de Presión con Manifold de bloqueo y purga.',
     false, '2', 6),
    ('indicadorPresion:PTI_3', 'indicadorPresion', 'PTI – Transmisor c/bloqueo y manifold', 'PTI',
     'Módulo de Transmisor de Presión con válvula de bloqueo y Manifold de bloqueo y purga.',
     false, '3', 7);

UPDATE eje SET valor_default_id = 'indicadorPresion:IP_0' WHERE id = 'indicadorPresion';

-- 5i. transmissorCaudal (pos. 13) — TDC / MCT / MCM
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('transmissorCaudal', 'Transmisor de caudal', 'Instrumento para medición de caudal en línea de descarga', false, 13);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('transmissorCaudal:TDC', 'transmissorCaudal', 'TDC – Transmisor diferencial', 'TDC',
     'Transmisor de Caudal tipo diferencial de caudal', false, 0),
    ('transmissorCaudal:MCT', 'transmissorCaudal', 'MCT – Medidor a turbina',      'MCT',
     'Transmisor de Caudal tipo Medidor a turbina.', false, 1),
    ('transmissorCaudal:MCM', 'transmissorCaudal', 'MCM – Medidor másico',         'MCM',
     'Transmisor de Caudal tipo Medidor Másico, para ser instalado sobre la Línea de descarga.', false, 2);

UPDATE eje SET valor_default_id = 'transmissorCaudal:TDC' WHERE id = 'transmissorCaudal';

-- 5j. montajeSistema (pos. 14) — EST / GAB  con sub-código FE/S4
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('montajeSistema', 'Montaje del sistema', 'Tipo de estructura de montaje del skid', false, 14);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, sub_codigo, orden) VALUES
    ('montajeSistema:EST_FE', 'montajeSistema', 'EST – Estructura acero al carbono',      'EST',
     'Base del equipo: Estructura tipo skid, en perfil de Acero al Carbono.', false, 'FE', 0),
    ('montajeSistema:EST_S4', 'montajeSistema', 'EST – Estructura AISI 304',              'EST',
     'Base del equipo: Estructura tipo skid, en perfil de Acero Inoxidable AISI 304.', false, 'S4', 1),
    ('montajeSistema:GAB_FE', 'montajeSistema', 'GAB – Estructura c/gabinete (carbono)', 'GAB',
     'Base del equipo: Estructura tipo skid, en perfil de Acero al Carbono, con gabinete estanco para bombas.', false, 'FE', 2),
    ('montajeSistema:GAB_S4', 'montajeSistema', 'GAB – Estructura c/gabinete (AISI 304)', 'GAB',
     'Base del equipo: Estructura tipo skid, en perfil de Acero Inoxidable AISI 304, con gabinete estanco para bombas.', false, 'S4', 3);

UPDATE eje SET valor_default_id = 'montajeSistema:EST_FE' WHERE id = 'montajeSistema';

-- 5k. accesoriosEspeciales (pos. 15) — AMO / EVS / VF / VR / FTE / MME / SI / BC-S / BC-D
-- Este eje es de flags múltiples (se pueden combinar); se modela igual que el resto.
INSERT INTO eje (id, nombre, descripcion, requerido, posicion_nomenclador) VALUES
    ('accesoriosEspeciales', 'Accesorios especiales', 'Accesorios opcionales de la posición 15 del nomenclador; se pueden combinar', false, 15);

INSERT INTO valor_eje (id, eje_id, etiqueta, codigo_corto, texto_comercial, texto_draft, orden) VALUES
    ('accesoriosEspeciales:AMO',  'accesoriosEspeciales', 'AMO – Amortiguador de pulsaciones', 'AMO',
     'Modulo de amortiguador de pulsaciones instalado en la línea de impulsión. Estabiliza el caudal variable generado en cada ciclo alternativo de las bombas dosificadoras. Contempla una válvula de bloqueo para sacar de servicio.',
     false, 0),
    ('accesoriosEspeciales:EVS',  'accesoriosEspeciales', 'EVS – Electroválvula solenoide',    'EVS',
     'Modulo de Válvula Solenoide para comando de la bomba dosificadora, según certificación INTI-CITEI para áreas de trabajo clasificadas. Instalada sobre la línea de suministro de aire/gas.',
     false, 1),
    ('accesoriosEspeciales:VF',   'accesoriosEspeciales', 'VF – Variador de frecuencia',       'VF',
     'Variador de frecuencia para motor eléctrico', false, 2),
    ('accesoriosEspeciales:VR',   'accesoriosEspeciales', 'VR – Válvula de retención',         'VR',
     'Modulo de Válvula de retención (para los módulos M1 y M2 únicamente). Su instalación sobre la línea de descarga asegura una correcta dosificación independizando las presiones o velocidades de flujo del proceso.',
     false, 3),
    ('accesoriosEspeciales:FTE',  'accesoriosEspeciales', 'FTE – Filtro T en impulsión',       'FTE',
     'Filtro "T" para evitar que sólidos del producto químico ingresen al líquido a dosificar, instalado en la línea de impulsión del sistema.',
     false, 4),
    ('accesoriosEspeciales:MME',  'accesoriosEspeciales', 'MME – Módulo de mando de emergencia', 'MME',
     'Modulo de Mando de Emergencia (MK): opera la bomba en caso de falta de energía al controlador FL. Permite comandar el régimen de pulsos de inyección del equipo en caso de falta de energía.',
     false, 5),
    ('accesoriosEspeciales:SI',   'accesoriosEspeciales', 'SI – Sensor de inyección',          'SI',
     'Sensor de inyección: instrumento especialmente diseñado para estimar el caudal inyectado por la bomba mediante el cálculo de tiempo entre pulsos × volumen desplazado. Recomendado para verificar a distancia los pulsos de la bomba dosadora.',
     false, 6),
    ('accesoriosEspeciales:BC_S', 'accesoriosEspeciales', 'BC-S – Bandeja para salpicaduras',  'BC-S',
     'Batea de contención: bandeja para salpicaduras.', false, 7),
    ('accesoriosEspeciales:BC_D', 'accesoriosEspeciales', 'BC-D – Bandeja contenedora 110%',   'BC-D',
     'Batea de contención: bandeja contenedora de derrames al 110%.', false, 8);

-- No se fija un default para accesoriosEspeciales (es multi-selección)


-- ---------------------------------------------------------------------------
-- PASO 6 — FAMILIAS DE BOMBA
-- Fuente: demo/src/data/catalogo/bombas.js → FAMILIAS_BASE
-- tipo_item_id = 2 (bombas dosificadoras)
-- ---------------------------------------------------------------------------

-- 6a. FA — Serie FA (émebolo buzo STD)
INSERT INTO familia_bomba (id, tipo_item_id, nombre, parrafo_estandar, caracteristicas_fijas, esquema_pintura, motor_estandar, norma, svg_key) VALUES
(
    'FA',
    2,
    'Serie FA',
    '[
        "La bomba está equipada con un cabezal de inyección a émbolo buzo. El volumen desplazado por embolada puede regularse mediante un tornillo que ajusta la carrera de desplazamiento. Esta operación puede realizarse de forma segura con la bomba en funcionamiento, permitiendo al operador ajustarlo en cualquier momento según sea necesario.",
        "Las válvulas de succión e impulsión de esta serie cuentan con doble cierre, asegurando un sellado óptimo y mayor confiabilidad. Asimismo, el cabezal incorpora una purga integrada que mejora la operabilidad del sistema y facilita las tareas de mantenimiento."
    ]'::jsonb,
    '["Apta para alta presión","Válvulas doble bolilla en AISI 316","Bajo costo de mantenimiento","Diseñada para operar en la intemperie","Alta compatibilidad química","Cuerpo de aluminio","Cabezal construido en AISI 316 o PVC","Pistón de cerámica","Caudal ajustable por carrera o variador de frecuencia"]'::jsonb,
    '[{"n":2,"t":"Cabezal: acero inoxidable (S6) o PVC (PV) según modelo."},{"n":2,"t":"Reductor: color violeta PANTONE 2627C."}]'::jsonb,
    'Motor trifásico 0,37 kW, 50 Hz, 230/400 V (UNEL-MEC STD, 4 polos, IP55, Cl. F, IEC 34-1)',
    NULL,
    'bomba-embolo'
);

-- 6b. BE2AP — Serie BE2 AP (émbolo buzo API 675)
INSERT INTO familia_bomba (id, tipo_item_id, nombre, parrafo_estandar, caracteristicas_fijas, esquema_pintura, motor_estandar, norma, svg_key) VALUES
(
    'BE2AP',
    2,
    'Serie BE2 AP',
    '[
        "La bomba está equipada con un cabezal de inyección a émbolo buzo y está diseñada conforme a la Norma API 675, lo que garantiza altos estándares de precisión y rendimiento. Diseñada para trabajos de muy alta presión, es ideal para procesos críticos que requieren dosificación precisa y constante, incluso en condiciones operativas extremas.",
        "El sistema de válvulas de retención de doble cierre asegura un error de dosificación inferior al 1 %. Gracias a su diseño robusto, la bomba permite un funcionamiento continuo de 24 horas al día, los 365 días del año, con mínimo mantenimiento, en cumplimiento con los requisitos de la norma API 675. El volumen desplazado por embolada se regula mediante un tornillo que ajusta la carrera, operación que puede realizarse con la bomba en funcionamiento."
    ]'::jsonb,
    '["Conforme API 675","Error de dosificación inferior al 1 %","Mecanismo de retorno mecánico","Servicio continuo 24/365"]'::jsonb,
    '[{"n":2,"t":"Cabezal: acero inoxidable (S6) o PVC (PV) según modelo."},{"n":2,"t":"Reductor: color violeta PANTONE 2627C."}]'::jsonb,
    'Motor trifásico 0,37 kW, 50 Hz, 230/400 V (IP55, Cl. F)',
    'API 675',
    'bomba-embolo'
);

-- 6c. SVM — Serie SVM (diafragma STD)
INSERT INTO familia_bomba (id, tipo_item_id, nombre, parrafo_estandar, caracteristicas_fijas, esquema_pintura, motor_estandar, norma, svg_key) VALUES
(
    'SVM',
    2,
    'Serie SVM',
    '[
        "La bomba está equipada con un cabezal de inyección a diafragma directo. El volumen desplazado por embolada puede regularse mediante un tornillo que ajusta la carrera de desplazamiento. Esta operación puede realizarse de forma segura con la bomba en funcionamiento, permitiendo al operador ajustarlo en cualquier momento según sea necesario."
    ]'::jsonb,
    '["Cabezal a diafragma directo","Apta para químicos agresivos (biocidas)","Bajo costo de mantenimiento"]'::jsonb,
    '[{"n":2,"t":"Cabezal: acero inoxidable o plástico según modelo."},{"n":2,"t":"Reductor: color violeta PANTONE 2627C."}]'::jsonb,
    'Motor trifásico 0,37 kW, 50 Hz, 230/400 V (IP55, Cl. F)',
    NULL,
    'bomba-diafragma'
);

-- 6d. BE5H — Serie BE5H (diafragma hidráulico API 675)
INSERT INTO familia_bomba (id, tipo_item_id, nombre, parrafo_estandar, caracteristicas_fijas, esquema_pintura, motor_estandar, norma, svg_key) VALUES
(
    'BE5H',
    2,
    'Serie BE5H',
    '[
        "La bomba dosificadora eléctrica a diafragma hidráulico serie BE5H está diseñada para aplicaciones industriales que requieren altos caudales y condiciones operativas exigentes. Su diafragma accionado hidráulicamente ofrece una dosificación precisa incluso en aplicaciones de alto caudal, con una vida útil de hasta 30.000 horas.",
        "Incluye válvula de alivio interna configurada según la presión del proceso y sistema de doble diafragma con indicador de ruptura, que permite continuar operando ante la falla de uno de los diafragmas."
    ]'::jsonb,
    '["Conforme API 675","Doble diafragma con indicador de ruptura","Válvula de alivio interna","Diafragmas PTFE, asientos y bolillas AISI 316L"]'::jsonb,
    '[{"n":2,"t":"Cabezal: acero inoxidable (S6) o PVC (PV) según modelo."},{"n":2,"t":"Reductor: color violeta PANTONE 2627C."}]'::jsonb,
    'Motor trifásico hasta 4 kW',
    'API 675',
    'bomba-diafragma'
);


-- ---------------------------------------------------------------------------
-- PASO 7 — MODELOS Y TABLAS DE DESEMPEÑO
-- Fuente: demo/src/data/catalogo/bombas.js → modelos y función fila()
-- Cabezal S6 = AISI 316, PV = PVC; unidades: l/h y bar
-- ---------------------------------------------------------------------------

-- Familia FA — 9 modelos
INSERT INTO modelo_bomba (id, familia_id, nombre, alta_presion) VALUES
    ('FA 6',     'FA', 'FA 6',     false),
    ('FA 12',    'FA', 'FA 12',    false),
    ('FA 15',    'FA', 'FA 15',    false),
    ('FA 20',    'FA', 'FA 20',    false),
    ('FA 25',    'FA', 'FA 25',    false),
    ('FA 30',    'FA', 'FA 30',    false),
    ('FA 40',    'FA', 'FA 40',    false),
    ('FA 6 AP',  'FA', 'FA 6 AP',  true),
    ('FA 12 AP', 'FA', 'FA 12 AP', true);

-- FA 6 (S6: 200 bar; PV: 10 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 6',  25, 'S6', 'AISI 316', 0.05, 0.7,  200),
    ('FA 6',  25, 'PV', 'PVC',      0.05, 0.7,   10),
    ('FA 6',  36, 'S6', 'AISI 316', 0.08, 1.0,  200),
    ('FA 6',  36, 'PV', 'PVC',      0.08, 1.0,   10),
    ('FA 6',  70, 'S6', 'AISI 316', 0.16, 2.0,  200),
    ('FA 6',  70, 'PV', 'PVC',      0.16, 2.0,   10),
    ('FA 6', 115, 'S6', 'AISI 316', 0.26, 3.3,  200),
    ('FA 6', 115, 'PV', 'PVC',      0.26, 3.3,   10);

-- FA 12 (S6: 100 bar; PV: 10 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 12',  36, 'S6', 'AISI 316', 0.32,  4.0, 100),
    ('FA 12',  36, 'PV', 'PVC',      0.32,  4.0,  10),
    ('FA 12',  70, 'S6', 'AISI 316', 0.63,  7.9, 100),
    ('FA 12',  70, 'PV', 'PVC',      0.63,  7.9,  10),
    ('FA 12', 115, 'S6', 'AISI 316', 1.04, 13.0, 100),
    ('FA 12', 115, 'PV', 'PVC',      1.04, 13.0,  10);

-- FA 15 (S6: 100 bar; PV: 10 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 15',  36, 'S6', 'AISI 316', 0.57,  6.4, 100),
    ('FA 15',  36, 'PV', 'PVC',      0.57,  6.4,  10),
    ('FA 15',  70, 'S6', 'AISI 316', 1.11, 12.4, 100),
    ('FA 15',  70, 'PV', 'PVC',      1.11, 12.4,  10),
    ('FA 15', 115, 'S6', 'AISI 316', 1.83, 24.0, 100),
    ('FA 15', 115, 'PV', 'PVC',      1.83, 24.0,  10);

-- FA 20 (S6: 90 bar; PV: 10 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 20',  36, 'S6', 'AISI 316', 0.82,  9.2, 90),
    ('FA 20',  36, 'PV', 'PVC',      0.82,  9.2, 10),
    ('FA 20',  70, 'S6', 'AISI 316', 1.61, 18.0, 90),
    ('FA 20',  70, 'PV', 'PVC',      1.61, 18.0, 10),
    ('FA 20', 115, 'S6', 'AISI 316', 2.61, 29.0, 90),
    ('FA 20', 115, 'PV', 'PVC',      2.61, 29.0, 10);

-- FA 25 (S6: 50 bar; PV: 10 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 25',  36, 'S6', 'AISI 316',  1.47, 14.76, 50),
    ('FA 25',  36, 'PV', 'PVC',       1.47, 14.76, 10),
    ('FA 25',  70, 'S6', 'AISI 316',  2.88, 28.0,  50),
    ('FA 25',  70, 'PV', 'PVC',       2.88, 28.0,  10),
    ('FA 25', 115, 'S6', 'AISI 316',  4.71, 47.0,  50),
    ('FA 25', 115, 'PV', 'PVC',       4.71, 47.0,  10);

-- FA 30 (S6: 30 bar; PV: 10 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 30',  36, 'S6', 'AISI 316', 2.29, 25.0, 30),
    ('FA 30',  36, 'PV', 'PVC',      2.29, 25.0, 10),
    ('FA 30',  70, 'S6', 'AISI 316', 4.5,  50.0, 30),
    ('FA 30',  70, 'PV', 'PVC',      4.5,  50.0, 10),
    ('FA 30', 115, 'S6', 'AISI 316', 7.38, 82.0, 30),
    ('FA 30', 115, 'PV', 'PVC',      7.38, 82.0, 10);

-- FA 40 (S6: 20 bar; PV: 10 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 40',  36, 'S6', 'AISI 316',  3.33,  37.0, 20),
    ('FA 40',  36, 'PV', 'PVC',       3.33,  37.0, 10),
    ('FA 40',  70, 'S6', 'AISI 316',  6.48,  72.0, 20),
    ('FA 40',  70, 'PV', 'PVC',       6.48,  72.0, 10),
    ('FA 40', 115, 'S6', 'AISI 316', 10.62, 118.0, 20),
    ('FA 40', 115, 'PV', 'PVC',      10.62, 118.0, 10);

-- FA 6 AP (solo S6; hasta 400 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 6 AP',  36, 'S6', 'AISI 316', 0.06, 1.0,  400),
    ('FA 6 AP',  70, 'S6', 'AISI 316', 0.12, 2.0,  400),
    ('FA 6 AP', 115, 'S6', 'AISI 316', 0.19, 3.33, 400);

-- FA 12 AP (solo S6; hasta 200 bar)
INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('FA 12 AP',  36, 'S6', 'AISI 316', 0.3,  4.0,  200),
    ('FA 12 AP',  70, 'S6', 'AISI 316', 0.59, 7.9,  200),
    ('FA 12 AP', 115, 'S6', 'AISI 316', 0.97, 13.0, 200);

-- Familia BE2AP — 1 modelo
INSERT INTO modelo_bomba (id, familia_id, nombre, alta_presion) VALUES
    ('BE2 12 AP', 'BE2AP', 'BE2 12 AP', true);

INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('BE2 12 AP',  50, 'S6', 'AISI 316', 0.5,  4.5, 250),
    ('BE2 12 AP', 100, 'S6', 'AISI 316', 0.8, 13.0, 250);

-- Familia SVM — 2 modelos
INSERT INTO modelo_bomba (id, familia_id, nombre, alta_presion) VALUES
    ('SVM 9',  'SVM', 'SVM 9',  false),
    ('SVM 12', 'SVM', 'SVM 12', false);

INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('SVM 9',  25,  'S6', 'AISI 316', 0.63,  7.0, 12),
    ('SVM 9',  25,  'PV', 'PVC',      0.63,  7.0, 12),
    ('SVM 12', 115, 'S6', 'AISI 316', 1.0,  24.0, 80);

-- Familia BE5H — 1 modelo
INSERT INTO modelo_bomba (id, familia_id, nombre, alta_presion) VALUES
    ('BE5H 100', 'BE5H', 'BE5H 100', false);

INSERT INTO tabla_desempeno (modelo_id, golpes_por_minuto, cabezal_codigo, cabezal_descripcion, caudal_min_lh, caudal_max_lh, presion_max_bar) VALUES
    ('BE5H 100', 82, 'S6', 'AISI 316L', 185.0, 1850.0, 13);


-- ---------------------------------------------------------------------------
-- PASO 8 — BLOQUES Y VARIANTES
-- Fuente: demo/src/data/catalogo/bloques.js → BLOQUES_BASE (31 bloques)
-- Las condiciones JS {eje: valor} → jsonb {"eje_id": "local_id"}
-- Los flags JS ['confirmar'] → flag_a_confirmar=true, etc.
-- ---------------------------------------------------------------------------

-- ── Bloques sin variantes explícitas (especial='familia') ──
INSERT INTO bloque (id, titulo, tipo_bloque, especial, orden_sugerido) VALUES
    ('bomba', 'Bomba dosificadora', 'especial', 'familia', 1);

-- ── caracteristicas ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('caracteristicas', 'Características técnicas', 'parrafo', 2);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'caracteristicas', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Caudal máximo: {caudalMax}"},
        {"n":1,"t":"Caudal mínimo: {caudalMin}"},
        {"n":1,"t":"Presión máxima: {presionMax}"},
        {"n":1,"t":"Golpes por minuto: {golpes}"},
        {"n":1,"t":"Materiales del cabezal: {materialCabezal}"}
    ]'::jsonb,
    0
);

-- ── motor ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('motor', 'Motor', 'parrafo', 3);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'motor', '{"area":"EXD"}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Motor de la bomba que cumple con norma Exd apto Zona 2 GR IIA T3"},
        {"n":2,"t":"Línea W22Xdb, a prueba de explosión, Efficiency Level IE3"},
        {"n":2,"t":"Plan de pintura 212P (C5 y CX según ISO 12944), color final RAL 5010"},
        {"n":2,"t":"Carcaza IP65 y caja de borneras IP65"},
        {"n":2,"t":"Termistor 150 °C, desconexión por devanado"},
        {"n":2,"t":"Ventilador de aluminio, con sombrerete"},
        {"n":2,"t":"Placa adicional para arranque con convertidor de frecuencia"},
        {"n":2,"t":"Placa de bornera de 6 terminales, placa sentido de rotación"},
        {"n":2,"t":"Carga: par constante. Sello: retén sin resorte"},
        {"n":2,"t":"Certificación IECEx / ATEX"},
        {"n":2,"t":"Doble puesta a tierra: una exterior en la carcasa y una interior en la caja de conexiones"},
        {"n":2,"t":"Doble impregnación de poliéster. Brida FF (IEC) o D (NEMA)"},
        {"n":1,"t":"Los motores incluyen ensayo de rutina y ensayo de tipo, sin inspector"}
    ]'::jsonb,
    0
),
(
    'motor', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"{motorEstandar}"},
        {"n":1,"t":"Los motores incluyen ensayo de rutina y ensayo de tipo, sin inspector"}
    ]'::jsonb,
    1
);

-- ── lineaSuccion ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('lineaSuccion', 'Línea de succión, compuesta por:', 'parrafo', 4);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'lineaSuccion', '{"materialLinea":"PP"}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"{cantidadValvulasSuccion} válvulas de bloqueo tipo esférica en material sintético (polipropileno)"},
        {"n":2,"t":"La primera se encuentra instalada a la entrada del sistema para bloqueo y limpieza de filtro"},
        {"n":2,"t":"La segunda antes de la bureta; en caso de ruptura del vidrio se cierra la válvula y la dosificación no se interrumpe"},
        {"n":2,"t":"La tercera en la admisión de la bureta para seleccionar si se aspira desde la bureta o desde el tanque"},
        {"n":2,"t":"{valvulasBombaTexto}"},
        {"n":1,"t":"Filtro tipo \"Y\" para evitar que sólidos del producto químico ingresen al sistema, construido en material sintético (PVC)"},
        {"n":1,"t":"Tubería de interconexión construida en material sintético Hidro 3 tricapa con accesorios soldados por termofusión"},
        {"n":1,"t":"Bureta de calibración para verificar y/o controlar el volumen desplazado por embolada de la bomba, fabricada en vidrio PIREX con protección mecánica del vidrio en acero al carbono con revestimiento epoxi pintado según procedimiento interno PMI 010 STD. Escala graduada en cm³."},
        {"n":1,"t":"Presión de trabajo en la línea de succión: {presionSuccion}"}
    ]'::jsonb,
    0
),
(
    'lineaSuccion', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"{cantidadValvulasSuccion} válvulas de bloqueo tipo esférica de cuerpo forjado y bolilla en acero inoxidable AISI 316 (marca INDAVE)"},
        {"n":2,"t":"La primera se encuentra instalada a la entrada del sistema para bloqueo y limpieza de filtro"},
        {"n":2,"t":"La segunda antes de la bureta; en caso de ruptura del vidrio se cierra la válvula y la dosificación no se interrumpe"},
        {"n":2,"t":"La tercera en la admisión de la bureta para seleccionar si se aspira desde la bureta o desde el tanque"},
        {"n":2,"t":"{valvulasBombaTexto}"},
        {"n":1,"t":"Filtro tipo \"Y\" para evitar que sólidos del producto químico ingresen al sistema, instalado al comienzo del sistema, cuerpo en acero inoxidable AISI 316 y elemento filtrante de malla de acero inoxidable"},
        {"n":1,"t":"Tubería de interconexión construida en acero inoxidable AISI 316 sin costura de 3/8\", con accesorios de interconexión tipo cierre de doble virola del mismo material, según norma ASTM A 269 o A 213, dureza HRB 80 máx., desde el suministro hasta la bomba"},
        {"n":1,"t":"Bureta de calibración para verificar y/o controlar el volumen desplazado por embolada de la bomba, fabricada en vidrio PIREX con protección mecánica del vidrio en acero al carbono con revestimiento epoxi pintado según procedimiento interno PMI 010 STD. Escala graduada en cm³."},
        {"n":1,"t":"Presión de trabajo en la línea de succión: {presionSuccion}"}
    ]'::jsonb,
    1
);

-- ── lineaImpulsion ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('lineaImpulsion', 'Línea de impulsión, compuesta por:', 'parrafo', 5);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'lineaImpulsion', '{"materialLinea":"PP"}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Tubería de interconexión construida en material sintético Hidro 3 tricapa con accesorios soldados por termofusión"},
        {"n":1,"t":"{cantidadValvulasImpulsion} válvulas de bloqueo tipo esférica en material sintético (polipropileno), la primera instalada a la salida del sistema"},
        {"n":1,"t":"Válvula de retención a la salida de químico del sistema, que asegura una correcta dosificación independizando las presiones o velocidades de flujo del proceso"},
        {"n":1,"t":"Válvula de alivio seteada según TAG, con Pset 10 % por encima de la presión máxima indicada en la línea","flags":["confirmar"]},
        {"n":1,"t":"Manómetro"},
        {"n":1,"t":"Máxima presión de trabajo en la línea de impulsión: {presionImpulsion}"}
    ]'::jsonb,
    0
),
(
    'lineaImpulsion', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Tubería de interconexión construida en acero inoxidable AISI 316 sin costura, con accesorios de interconexión tipo cierre de doble virola del mismo material, según norma ASTM A 269 o A 213, dureza HRB 80 máx."},
        {"n":1,"t":"{cantidadValvulasImpulsion} válvula(s) de bloqueo tipo esférica de cuerpo forjado y bolilla en acero inoxidable AISI 316 (marca INDAVE), la primera instalada a la salida del sistema"},
        {"n":1,"t":"Válvula de retención a la salida de químico del sistema, que asegura una correcta dosificación independizando las presiones o velocidades de flujo del proceso"},
        {"n":1,"t":"Válvula de alivio seteada según TAG, con Pset 10 % por encima de la presión máxima indicada en la línea","flags":["confirmar"]},
        {"n":1,"t":"Manómetro"},
        {"n":1,"t":"Máxima presión de trabajo en la línea de impulsión: {presionImpulsion}"}
    ]'::jsonb,
    1
);

-- ── caudalimetro ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('caudalimetro', 'Medición de caudal', 'parrafo', 6);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, omitir, flag_a_confirmar, orden) VALUES
    ('caudalimetro', '{"caudalimetro":"NINGUNO"}'::jsonb, '[]'::jsonb, '[]'::jsonb, true,  false, 0),
    ('caudalimetro', '{"caudalimetro":"RUEDAS"}'::jsonb, '[]'::jsonb,
     '[{"n":1,"t":"Caudalímetro de ruedas ovaladas modelo LC con indicador local y salida de pulsos"}]'::jsonb,
     false, false, 1),
    ('caudalimetro', '{}'::jsonb, '[]'::jsonb,
     '[{"n":1,"t":"Caudalímetro másico línea Elite CMF de Micromotion (Emerson)","flags":["confirmar"]},{"n":1,"t":"Transmisor modelo 2700","flags":["confirmar"]}]'::jsonb,
     false, true, 2);

-- ── deposito ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('deposito', 'Depósito químico', 'parrafo', 7);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'deposito', '{"tanque":"TQ2000"}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Depósito de producto de 2.000 L de capacidad, configuración cilíndrica horizontal con fondo y tapa toriesféricos"},
        {"n":1,"t":"Construido en acero inoxidable AISI 316, revestimiento exterior poliuretánico alifático color blanco, pintado según procedimiento interno PMI 010 STD"},
        {"n":1,"t":"Válvulas de bloqueo tipo esférica de cuerpo forjado y bolilla en acero inoxidable AISI 316 para purga y carga"},
        {"n":1,"t":"Conexión de carga de químico ¾\" NPT H con válvula esférica"},
        {"n":1,"t":"Medición de nivel por transmisor de presión (marca ABB)"}
    ]'::jsonb,
    0
),
(
    'deposito', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Tipo contenedor, montado sobre estructura de caño tubular, apto para presión atmosférica, construido en polietileno de alta densidad por rotomoldeo, capacidad de reserva de {litrosTanque} L. Válvulas de bloqueo en salida del químico, válvula de drenaje y malla metálica"},
        {"n":1,"t":"Medición de nivel por transmisor de presión (marca ABB)"},
        {"n":1,"t":"Venteo atmosférico rompe vacío"},
        {"n":1,"t":"Carga superior con tapa roscada con junta O-ring"},
        {"n":1,"t":"Conexión para indicador visual de nivel"},
        {"n":1,"t":"Peso del depósito: 80 kg. Dimensiones: 1.000 × 1.200 × 1.160 mm"}
    ]'::jsonb,
    1
);

-- ── batea ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('batea', 'Batea de contención', 'parrafo', 8);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'batea', '{}'::jsonb,
    '["Recipiente rectangular con base plana, elaborado en polietileno, con capacidad del 120 % del volumen del tanque más cañerías ({litrosBatea} L). Cubre toda la superficie del recinto de la bomba y el tanque, permitiendo contener la totalidad del químico del depósito ante un eventual derrame. Cuenta con malla anti-pájaros metálica y purga mediante tapón Ø ½\"."]'::jsonb,
    '[]'::jsonb,
    0
);

-- ── skid ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('skid', 'Skid (tanque, bomba, batea)', 'parrafo', 9);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'skid', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Construido en caño estructural revestido según esquema de pintura del pliego del cliente"},
        {"n":1,"t":"Cáncamos de izaje"},
        {"n":1,"t":"Escalera en la parte posterior al cuadro de bomba para recarga del tanque"}
    ]'::jsonb,
    0
);

-- ── tableroPotencia ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('tableroPotencia', 'Tablero de potencia', 'parrafo', 10);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'tableroPotencia', '{"area":"EXD","tablero":"VDF"}'::jsonb,
    '["El cliente deberá proveer alimentación trifásica 380 V 50 Hz + neutro. Caja Exd de aluminio fundido apta intemperie, con tapa abisagrada y O-ring en la brida de cierre, conteniendo:"]'::jsonb,
    '[
        {"n":1,"t":"{cantidadBombas} variador(es) de frecuencia para comando proporcional según señal de proceso"},
        {"n":1,"t":"Interruptor diferencial tetrapolar 25 A 30 mA"},
        {"n":1,"t":"Guardamotor por bomba y llave termomagnética tetrapolar de corte general"},
        {"n":1,"t":"Borneras de paso y tierra con sujeción a tornillo para riel DIN"},
        {"n":1,"t":"En la tapa: luces testigo (marcha, detenida, falla), selectora ON-OFF y potenciómetro por bomba"}
    ]'::jsonb,
    0
),
(
    'tableroPotencia', '{"area":"EXD"}'::jsonb,
    '["El cliente deberá proveer alimentación trifásica 380 V 50 Hz + neutro. Caja Exd de aluminio fundido apta intemperie (marca DELGA), conteniendo:"]'::jsonb,
    '[
        {"n":1,"t":"Interruptor diferencial tetrapolar 25 A 30 mA"},
        {"n":1,"t":"Guardamotor 1–1,6 A"},
        {"n":1,"t":"Llave termomagnética tetrapolar 6 A"},
        {"n":1,"t":"Borneras de paso y tierra"},
        {"n":1,"t":"Fusibles y portafusibles tipo tabaquera de 6 A"},
        {"n":1,"t":"En la tapa: botonera ON-OFF para la bomba"}
    ]'::jsonb,
    1
),
(
    'tableroPotencia', '{"tablero":"VDF"}'::jsonb,
    '["Caja estanca donde se alojan los siguientes comandos:"]'::jsonb,
    '[
        {"n":1,"t":"{cantidadBombas} variador(es) de frecuencia"},
        {"n":1,"t":"Interruptor termomagnético 4P 16 A y disyuntor diferencial 4P 25 A 30 mA"},
        {"n":1,"t":"Guardamotor regulable 1–1,6 A por bomba"},
        {"n":1,"t":"Fuente de alimentación regulada 24 V 1,25 A"},
        {"n":1,"t":"Borneras de paso y tierra con sujeción a tornillo para riel DIN"},
        {"n":1,"t":"Acometidas en la cara inferior en rosca NPT H"}
    ]'::jsonb,
    2
),
(
    'tableroPotencia', '{}'::jsonb,
    '["Caja estanca donde se alojan los siguientes comandos:"]'::jsonb,
    '[
        {"n":1,"t":"Interruptor termomagnético 4P 16 A"},
        {"n":1,"t":"Disyuntor diferencial 4P 25 A 30 mA"},
        {"n":1,"t":"Guardamotor regulable 1–1,6 A rotativo"},
        {"n":1,"t":"Fuente de alimentación regulada 24 V 1,25 A"},
        {"n":1,"t":"Relés para lógica de conmutación local-remoto"},
        {"n":1,"t":"Borneras de paso y tierra con sujeción a tornillo para riel DIN"},
        {"n":1,"t":"Acometidas en la cara inferior en rosca NPT H"}
    ]'::jsonb,
    3
);

-- ── tableroInstrumentacion ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('tableroInstrumentacion', 'Tablero de instrumentación (Exe)', 'parrafo', 11);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, omitir, orden) VALUES
    ('tableroInstrumentacion', '{"caudalimetro":"NINGUNO"}'::jsonb, '[]'::jsonb, '[]'::jsonb, true, 0),
    ('tableroInstrumentacion', '{}'::jsonb,
     '["Caja de acero inoxidable con tapa abisagrada, destinada a alojar un conversor de señales."]'::jsonb,
     '[{"n":1,"t":"Entradas: señal de nivel del tanque y señal del caudalímetro"},{"n":1,"t":"Salida: comunicación digital mediante protocolo Modbus"}]'::jsonb,
     false, 1);

-- ── dimensiones ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('dimensiones', 'Dimensiones y peso del sistema', 'parrafo', 12);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'dimensiones', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Ancho: {ancho} mm"},
        {"n":1,"t":"Profundidad: {profundidad} mm"},
        {"n":1,"t":"Altura: {alto} mm"},
        {"n":1,"t":"Peso: {peso} kg"}
    ]'::jsonb,
    0
);

-- ── conexiones ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('conexiones', 'Conexiones del sistema', 'parrafo', 13);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'conexiones', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Entrada de químico: boca de tanque"},
        {"n":1,"t":"Salida de químico: conexión NPT H"}
    ]'::jsonb,
    0
);

-- ── Polímero — DPC ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('dpcComposicion', 'Sistema Mirbla modelo DPC compuesto por:', 'parrafo', 1),
    ('dpcFuncionamiento', 'Funcionamiento', 'parrafo', 3),
    ('dpcMaterialPP', 'Material del tanque', 'parrafo', 2);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'dpcComposicion', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Tolva de recepción de 60 kg con resistencia térmica para minimizar la humectación del polímero dentro de la tolva"},
        {"n":1,"t":"Plataforma de carga con escalera de cinco peldaños, construida en caño estructural y revestida con pintura epoxi según procedimiento interno Mirbla"},
        {"n":1,"t":"Sistema dosificador de polímero en acero inoxidable AISI 304, accionado mediante variador de frecuencia. Capacidad de 0,5 a 4,5 kg/h"},
        {"n":1,"t":"Eductor para incorporación gradual del polímero al agua y reducción del riesgo de formación de grumos"},
        {"n":1,"t":"Línea de suministro de agua: filtro tipo Y, válvula esclusa, caudalímetro tipo rotámetro, válvula reguladora de presión y cañería de interconexión en PVC"},
        {"n":1,"t":"Tanque de preparación y maduración de 1.000 L construido en {materialTanque.texto}, dividido en dos compartimientos: preparación/maduración y stock de solución preparada"},
        {"n":1,"t":"Sistema de control con PLC"},
        {"n":1,"t":"Sensor de nivel tipo radar con dos alarmas: bajo nivel y muy bajo nivel"}
    ]'::jsonb,
    0
);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'dpcFuncionamiento', '{}'::jsonb,
    '[
        "La configuración del equipo será automática. Cuando el compartimiento de stock alcance el nivel mínimo, el sistema iniciará un nuevo ciclo de preparación en el compartimiento de preparación/maduración, incorporando agua y polímero en forma proporcional y simultánea. El tornillo dosificador de polvo y el agitador serán comandados por PLC mediante variador de frecuencia; la regulación del agua de preparación y de post-dilución será manual, con medición por rotámetros.",
        "La dosificación a proceso se realizará mediante bomba de tornillo de desplazamiento positivo, adecuada para soluciones viscosas y con sólidos en suspensión. Caudal nominal: 2.000 L/h, con capacidad de ajuste según requerimiento de operación."
    ]'::jsonb,
    '[]'::jsonb,
    0
);

-- dpcMaterialPP: se omite cuando materialTanque = INOX
INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, omitir, orden) VALUES
    ('dpcMaterialPP', '{"materialTanque":"INOX"}'::jsonb, '[]'::jsonb, '[]'::jsonb, true, 0);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, omitir, orden) VALUES
(
    'dpcMaterialPP', '{}'::jsonb,
    '["El tanque construido en polipropileno asegura plena compatibilidad química con el producto a almacenar, ofreciendo resistencia frente a ambientes corrosivos y estabilidad mecánica en servicio continuo. Representa una alternativa más económica respecto de la versión en acero inoxidable, manteniendo las prestaciones requeridas y reduciendo los costos de inversión sin comprometer la seguridad ni la confiabilidad del sistema."]'::jsonb,
    '[]'::jsonb,
    false,
    1
);

-- ── Polímero — SPP ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('sppConcepto',      'Concepto de funcionamiento',                   'parrafo', 1),
    ('sppDosificador',   'Dosificador de polvo',                         'parrafo', 2),
    ('sppPostDilucion',  'Módulo de post-dilución y distribución a proceso', 'parrafo', 3),
    ('sppExperiencia',   'Experiencia Mirbla',                           'parrafo', 4);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'sppConcepto', '{}'::jsonb,
    '["Como alternativa al sistema convencional de preparación directa, Mirbla propone un sistema compacto basado en la preparación de una solución madre de polímero de alta concentración, su etapa de maduración y una posterior post-dilución controlada antes de la dosificación al proceso."]'::jsonb,
    '[]'::jsonb,
    0
),
(
    'sppDosificador', '{}'::jsonb, '[]'::jsonb,
    '[
        {"n":1,"t":"Tolva de 60 kg de capacidad, fabricada en polipropileno, con tapa abisagrada y resistencia térmica"},
        {"n":1,"t":"Sistema dosificador de polímero en acero inoxidable AISI 304, accionado mediante variador de frecuencia. Capacidad de 0,5 a 4,5 kg/h"},
        {"n":1,"t":"Módulo eductor VAC para contacto gradual entre agua y polímero"},
        {"n":1,"t":"Plataforma de carga con escalera de cinco peldaños"},
        {"n":1,"t":"Línea de suministro de agua: filtro tipo Y, válvula esclusa, caudalímetro tipo rotámetro, válvula reguladora de presión y cañería de interconexión en PVC"},
        {"n":1,"t":"Tanque de preparación de solución madre de 250 L en polietileno, dividido en dos compartimientos: preparación/maduración y stock. Tiempo de reposo de al menos 60 minutos"}
    ]'::jsonb,
    0
),
(
    'sppPostDilucion', '{}'::jsonb,
    '["La solución madre concentrada será tomada desde el compartimiento de stock por el módulo de post-dilución, que incorpora agua de manera controlada para entregar una solución final ajustable entre 0,02 y 0,2 %, con una capacidad de producción de hasta 3.000 L/h."]'::jsonb,
    '[
        {"n":1,"t":"Válvulas tipo esclusa de bronce para regular el caudal de entrada"},
        {"n":1,"t":"Válvula reguladora de presión para no superar la presión de trabajo de las bombas volumétricas"},
        {"n":1,"t":"Caudalímetro tipo rotámetro para corroborar el caudal de agua"},
        {"n":1,"t":"Válvula anti retorno para evitar el retroceso del producto hacia el cuadro de regulación"},
        {"n":1,"t":"Cañería de termofusión ¾\" y válvulas de bloqueo para operación de las bombas volumétricas"},
        {"n":1,"t":"1 bomba volumétrica DOSATRON"}
    ]'::jsonb,
    0
),
(
    'sppExperiencia', '{}'::jsonb,
    '["Este sistema utiliza el concepto de \"solución madre\" y post-dilución en línea, una práctica ampliamente aplicada en la industria del Oil & Gas. Nuestra experiencia confirma los excelentes resultados obtenidos en Refinería La Plata (YPF), Refinería Luján de Cuyo (YPF), Raízen y Axion Energy."]'::jsonb,
    '[]'::jsonb,
    0
);

-- ── Agitador ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('agitadorComposicion', 'Compuesto por:',   'parrafo', 1),
    ('agitadorNota',        'Nota',              'parrafo', 2);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'agitadorComposicion', '{}'::jsonb,
    '["Apto para depósitos tipo cúbicos de 1.000 L de capacidad (270 gal). Sistema de doble turbina para lograr un mejor mezclado de la emulsión del polímero."]'::jsonb,
    '[
        {"n":1,"t":"Agitador doble cono, eje Ø 25 mm, largo 600 mm, AISI 316"},
        {"n":1,"t":"Motor 1,5 HP 3.000 rpm con reductor 1:10"},
        {"n":1,"t":"Soporte para instalación rápida a BIN1000"}
    ]'::jsonb,
    0
);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, flag_nota_importante, orden) VALUES
(
    'agitadorNota', '{}'::jsonb,
    '["Para lograr una agitación completa, incluyendo los bordes del tanque, la tapa del BIN1000 por donde ingresa el doble cono debe ser de al menos Ø 300 mm."]'::jsonb,
    '[]'::jsonb,
    true,
    0
);

-- ── Tableros independientes (YPF Ductos) ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('tableroVdfExd',    'Comando eléctrico con variador de frecuencia', 'parrafo', 1),
    ('tableroOnOffExd',  'Comando eléctrico ON-OFF',                     'parrafo', 1),
    ('alimentacionAlPie','Atención',                                     'parrafo', 2);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'tableroVdfExd', '{}'::jsonb,
    '["Caja Exd de aluminio fundido pintada, con tapa abisagrada y O-ring en la brida de cierre, incluyendo:"]'::jsonb,
    '[
        {"n":1,"t":"1 variador de frecuencia"},
        {"n":1,"t":"Contactor y guardamotor de protección y corte general"},
        {"n":1,"t":"Relés 220 Vca e interruptor termomagnético de corte general"},
        {"n":1,"t":"Borneras de paso y tierra con sujeción a tornillo para riel DIN"},
        {"n":1,"t":"Cableado hasta el motor mediante cable armado y prensacables de bronce para cable armado"}
    ]'::jsonb,
    0
),
(
    'tableroOnOffExd', '{}'::jsonb,
    '["Tablero eléctrico Exd ON-OFF para comando del agitador, ofrecido como alternativa más económica."]'::jsonb,
    '[]'::jsonb,
    0
);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, flag_nota_importante, orden) VALUES
(
    'alimentacionAlPie', '{}'::jsonb,
    '["Es importante que la alimentación eléctrica esté al pie del tablero."]'::jsonb,
    '[]'::jsonb,
    true,
    0
);

-- ── Servicios y adicionales (SACDE) ──
INSERT INTO bloque (id, titulo, tipo_bloque, orden_sugerido) VALUES
    ('startup',                 'Alcance del servicio',                   'parrafo', 1),
    ('startupCondiciones',      'Condiciones',                            'parrafo', 2),
    ('kits',                    'Kits de repuestos',                      'parrafo', 1),
    ('aislacion',               'Aislación y tracing',                    'parrafo', 1),
    ('aislacionNota',           'Nota',                                   'parrafo', 2),
    ('deduccionCaudalimetro',   'Alternativa de caudalímetro',            'parrafo', 1);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, orden) VALUES
(
    'startup', '{}'::jsonb,
    '["Se considera la visita de 1 (un) técnico de nuestra empresa para realizar las tareas de:"]'::jsonb,
    '[
        {"n":1,"t":"Supervisión de montaje y puesta en marcha del sistema de dosificación"},
        {"n":1,"t":"Entrenamiento teórico-práctico de la unidad"}
    ]'::jsonb,
    0
),
(
    'startupCondiciones', '{}'::jsonb,
    '["El tiempo estimado para los trabajos indicados es de {dias} días. Para el cómputo del tiempo a facturar se considera un costo diario, en día hábil, en el horario de 8 a 17 h. Los costos de pasajes, alojamiento y estadía estarán a cargo del cliente. En caso de que el técnico deba permanecer durante el fin de semana se abonará un valor diario diferencial."]'::jsonb,
    '[]'::jsonb,
    0
),
(
    'kits', '{}'::jsonb,
    '["Para cada skid se contempla el kit de repuestos de la bomba para {anios} años de operación, según la bomba seleccionada en cada equipo."]'::jsonb,
    '[]'::jsonb,
    0
),
(
    'aislacion', '{}'::jsonb,
    '["Sistema de aislamiento y trazado diseñado para la protección y conservación de los fluidos en las tuberías del skid de dosificación."]'::jsonb,
    '[
        {"n":1,"t":"Material de aislamiento: espuma elastomérica (elastómero soft, XPE o neopreno recubierto) de 25 mm de espesor"},
        {"n":1,"t":"Recubrimiento del aislante: chapa de aluminio de 0,6 mm contra daños mecánicos, corrosión y exposición atmosférica"}
    ]'::jsonb,
    0
),
(
    'deduccionCaudalimetro', '{}'::jsonb,
    '[
        "En lugar de instalar un caudalímetro Micromotion línea Elite CMF con transmisor modelo 2700, se propone la incorporación de un caudalímetro de ruedas ovaladas modelo LC. Si bien esta alternativa no se encuentra dentro del vendor list del cliente final, la tecnología de ruedas ovaladas es utilizada actualmente en varias plantas similares, lo que respalda su confiabilidad y desempeño.",
        "La inclusión del caudalímetro de ruedas ovaladas en reemplazo del especificado generará una rebaja en el precio del ítem correspondiente."
    ]'::jsonb,
    '[]'::jsonb,
    0
);

INSERT INTO variante_bloque (bloque_id, condicion, parrafos, bullets, flag_nota_importante, orden) VALUES
(
    'aislacionNota', '{}'::jsonb,
    '["Se cotiza como adicional ya que no se dispone de hoja de datos de los productos químicos para determinar la necesidad."]'::jsonb,
    '[]'::jsonb,
    true,
    0
);


-- ---------------------------------------------------------------------------
-- PASO 9 — PLANTILLAS DE SISTEMA
-- Fuente: demo/src/data/catalogo/plantillas.js → PLANTILLAS_BASE (11 items)
-- IDs de tipo_item: sistemas=1, bombas=2, polimero=3, agitadores=4,
--                   tableros=5, servicios=6, adicionales=7
-- ---------------------------------------------------------------------------

-- SQ — Sistema de dosificación química
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba, svg_key,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales, soporta_equipos)
VALUES (
    'SQ', 1, 'Sistema de dosificación química',
    'Skid con bomba dosificadora, líneas, depósito, batea y tableros. Simple (SQS) o dual (SQD).',
    true, 'sqs',
    'SISTEMA DE DOSIFICACIÓN {sistemaCodigo} {tablero.codigo} {tanque.codigo} – {clasePresion.titulo}',
    '{sistemaCodigo} {bomba} M {tablero.codigo} {tanque.codigo}',
    'Recomendamos el sistema de dosificación química {cantidadBombasDescripcion}, que posee {cantidadBombasTexto} para un punto de inyección.',
    '{"ancho":1500,"profundidad":2000,"alto":2100,"peso":350,"presionSuccionBar":10}'::jsonb,
    true
);

INSERT INTO plantilla_familia (plantilla_id, familia_id) VALUES
    ('SQ','FA'), ('SQ','BE2AP'), ('SQ','SVM'), ('SQ','BE5H');

INSERT INTO plantilla_eje (plantilla_id, eje_id, default_valor_id, orden) VALUES
    ('SQ','cantidadBombas', 'cantidadBombas:1',      0),
    ('SQ','materialLinea',  'materialLinea:AISI316', 1),
    ('SQ','clasePresion',   'clasePresion:1000',     2),
    ('SQ','area',           'area:EXD',              3),
    ('SQ','tanque',         'tanque:TQ1000',         4),
    ('SQ','tablero',        'tablero:ONOFF',         5),
    ('SQ','caudalimetro',   'caudalimetro:MICROMOTION', 6);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('SQ','bomba',                   1, true),
    ('SQ','caracteristicas',         2, true),
    ('SQ','motor',                   3, true),
    ('SQ','lineaSuccion',            4, true),
    ('SQ','lineaImpulsion',          5, true),
    ('SQ','caudalimetro',            6, true),
    ('SQ','deposito',                7, true),
    ('SQ','batea',                   8, true),
    ('SQ','skid',                    9, true),
    ('SQ','tableroPotencia',        10, true),
    ('SQ','tableroInstrumentacion', 11, true),
    ('SQ','dimensiones',            12, true),
    ('SQ','conexiones',             13, true);

-- BOMBA — Bomba dosificadora suelta
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'BOMBA', 2, 'Bomba dosificadora suelta',
    'Bomba sola con motor, sin skid.',
    true,
    '{familia.tipoBomba} {familia.nombre}',
    '{bomba}',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_familia (plantilla_id, familia_id) VALUES
    ('BOMBA','FA'), ('BOMBA','BE2AP'), ('BOMBA','SVM'), ('BOMBA','BE5H');

INSERT INTO plantilla_eje (plantilla_id, eje_id, default_valor_id, orden) VALUES
    ('BOMBA','area','area:STD',0);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('BOMBA','bomba',          1, true),
    ('BOMBA','caracteristicas',2, true),
    ('BOMBA','motor',          3, true);

-- DPC — Sistema DPC de polímero
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba, svg_key,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'DPC', 3, 'Sistema de preparación y dosificación DPC',
    'Preparación directa de polímero con tanque de 1.000 L en dos compartimientos.',
    false, 'dpc',
    'SISTEMA DE PREPARACIÓN Y DOSIFICACIÓN TK {materialTanque.corto} SERIE DPC',
    'DPC 1000 {materialTanque.id}',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_eje (plantilla_id, eje_id, default_valor_id, orden) VALUES
    ('DPC','materialTanque','materialTanque:INOX',0);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('DPC','dpcComposicion',   1, true),
    ('DPC','dpcMaterialPP',    2, true),
    ('DPC','dpcFuncionamiento',3, true);

-- SPP — Sistema SPP de polímero
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba, svg_key,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'SPP', 3, 'Sistema automático con solución madre SPP',
    'Solución madre concentrada, maduración y post-dilución en línea. Hasta 3.000 L/h.',
    false, 'spp',
    'SISTEMA AUTOMÁTICO DE PREPARACIÓN DE POLÍMERO CON SOLUCIÓN MADRE Y POST-DILUCIÓN SERIE SPP',
    'SPP 250/3000',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('SPP','sppConcepto',    1, true),
    ('SPP','sppDosificador', 2, true),
    ('SPP','sppPostDilucion',3, true),
    ('SPP','sppExperiencia', 4, true);

-- AGITADOR — Módulo agitador doble cono
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba, svg_key,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'AGITADOR', 4, 'Módulo de agitador doble cono',
    'Agitador para BIN1000 con motor 1,5 HP y reductor 1:10.',
    false, 'agitador',
    'MÓDULO DE AGITADOR DOBLE CONO',
    'AG DC BIN1000',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('AGITADOR','agitadorComposicion',1, true),
    ('AGITADOR','agitadorNota',       2, true);

-- TABLERO_VDF_EXD — Tablero variador Exd
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'TABLERO_VDF_EXD', 5, 'Comando eléctrico con variador Exd',
    'Tablero Exd con variador de frecuencia. Recomendado para regular velocidad.',
    false,
    'COMANDO ELÉCTRICO VARIADOR DE FRECUENCIA',
    'TAB VDF EXD',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('TABLERO_VDF_EXD','tableroVdfExd',    1, true),
    ('TABLERO_VDF_EXD','alimentacionAlPie',2, true);

-- TABLERO_ONOFF_EXD — Tablero ON-OFF Exd
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'TABLERO_ONOFF_EXD', 5, 'Comando eléctrico ON-OFF Exd',
    'Tablero Exd marcha-parada. Alternativa económica.',
    false,
    'COMANDO ELÉCTRICO ON-OFF',
    'TAB ONOFF EXD',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('TABLERO_ONOFF_EXD','tableroOnOffExd',1, true);

-- STARTUP — Start-up y entrenamiento
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'STARTUP', 6, 'Start-up y entrenamiento',
    'Supervisión de montaje, puesta en marcha y capacitación, por día y por técnico.',
    false,
    'START-UP Y ENTRENAMIENTO POR DÍA POR TÉCNICO',
    'SRV STARTUP',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('STARTUP','startup',           1, true),
    ('STARTUP','startupCondiciones',2, true);

-- KITS — Kits de repuestos
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales, soporta_equipos)
VALUES (
    'KITS', 6, 'Kits de repuestos',
    'Kit de repuestos de bomba por skid para N años.',
    false,
    'KITS DE REPARACIÓN {anios} AÑOS',
    'SRV KITS',
    '',
    '{}'::jsonb,
    true
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('KITS','kits',1, true);

-- AISLACION — Aislación y tracing
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'AISLACION', 7, 'Aislación y tracing',
    'Aislamiento elastomérico 25 mm con recubrimiento de aluminio.',
    false,
    'ADICIONAL AISLACIÓN Y TRACING',
    'ADC AISL',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('AISLACION','aislacion',    1, true),
    ('AISLACION','aislacionNota',2, true);

-- DEDUCCION_CAUDALIMETRO — Deducción por caudalímetro alternativo
INSERT INTO plantilla_sistema (id, tipo_item_id, nombre, descripcion, requiere_bomba,
    formula_titulo, formula_codigo_config, formula_intro, campos_adicionales)
VALUES (
    'DEDUCCION_CAUDALIMETRO', 7, 'Deducción por caudalímetro alternativo',
    'Ruedas ovaladas LC en lugar de Micromotion.',
    false,
    'DEDUCCIÓN POR CAUDALÍMETRO NO INCLUIDO EN VENDOR LIST',
    'DED LC',
    '',
    '{}'::jsonb
);

INSERT INTO plantilla_bloque (plantilla_id, bloque_id, orden, incluido_default) VALUES
    ('DEDUCCION_CAUDALIMETRO','deduccionCaudalimetro',1, true);


-- ---------------------------------------------------------------------------
-- PASO 10 — NOTAS DE BIBLIOTECA
-- Fuente: demo/src/data/textos.js → NOTAS_BIBLIOTECA (13 notas)
-- ---------------------------------------------------------------------------
INSERT INTO nota_biblioteca (titulo, texto, tipo, activo) VALUES
    ('Diseño e ingeniería Mirbla',
     'El sistema de dosificación propuesto es diseño e ingeniería de MIRBLA S.A.',
     NULL, true),
    ('Data book estándar',
     'Se considera un DATA BOOK estándar MIRBLA por cada modelo de sistema de dosificación. Cualquier desvío a este documento deberá ser cotizado aparte. Se entregará un manual impreso por modelo de equipo y una copia electrónica por cada equipo entregado.',
     NULL, true),
    ('Pruebas hidráulicas',
     'Se realizarán pruebas hidráulicas y de funcionalidad.',
     NULL, true),
    ('Base de hormigón',
     'Queda a cargo del cliente la base de hormigón para instalación del sistema dosificador.',
     NULL, true),
    ('Cañería de proceso',
     'Queda a cargo del cliente la provisión y tendido de la cañería desde el sistema dosificador hasta el punto de inyección.',
     NULL, true),
    ('Contacto de paro',
     'El cliente debe entregar un contacto de paro o bloqueo de proceso.',
     'aclaracion', true),
    ('Motores IE3 Exd',
     'Se consideran para todos los skids motores que cumplan IE3 y Exd. No se tienen en cuenta PT100 en rodamientos y bobinados ni calentadores, ya que por la aplicación no son requeridos.',
     'desvio', true),
    ('Dilución por caudal mínimo',
     'Las bombas fueron seleccionadas para cumplir con el caudal máximo informado. En los casos en que no alcanzan el caudal mínimo requerido, se recomienda diluir el producto químico y realizar la inyección proporcional correspondiente.',
     'desvio', true),
    ('Boquilla de dosificación progresiva',
     'Para los equipos que trabajan con caudales bajos, recomendamos la utilización de una boquilla de dosificación progresiva para evitar el pulso sobre el fluido y mantener una dosificación continua y estable.',
     NULL, true),
    ('Sin repuestos especiales',
     'No se requieren repuestos ni herramientas especiales para la puesta en marcha.',
     NULL, true),
    ('API 675',
     'Se cotizan todas las bombas respetando la especificación del cliente que solicita que las bombas dosificadoras cumplan con la norma API 675.',
     'desvio', true),
    ('Sin memoria de cálculo',
     'No se considera memoria de cálculo para el skid, solo ensayos de tintas penetrantes en los cáncamos de izaje.',
     'desvio', true),
    ('Sin ensayos de motores',
     'No se consideran ensayos de motores.',
     'desvio', true);


-- ---------------------------------------------------------------------------
-- PASO 11 — PARAMETRÍAS DEFAULT
-- Fuente: demo/src/data/textos.js → GARANTIA_ESTANDAR, COMERCIAL_DEFAULT,
--         EMPRESA, COMERCIAL_TEXTOS, TEXTOS_INTRO
-- ---------------------------------------------------------------------------
INSERT INTO parametria (clave, valor, descripcion) VALUES
    ('ciudad',
     'Buenos Aires',
     'Ciudad que aparece en el encabezado de las cotizaciones'),
    ('unidad_presion',
     'bar',
     'Unidad de presión por defecto para nuevas cotizaciones: bar | psi | kgcm2'),
    ('unidad_caudal',
     'lh',
     'Unidad de caudal por defecto para nuevas cotizaciones: lh | ld | m3h'),
    ('moneda',
     'USD',
     'Moneda por defecto para nuevas ofertas comerciales'),
    ('iva_pct',
     '21',
     'Alícuota de IVA por defecto (porcentaje entero)'),
    ('garantia_estandar',
     'Durante 12 meses a partir de la puesta en marcha o 18 meses desde la fecha de entrega, lo que ocurra primero. Opera por mal funcionamiento o vicios ocultos de los elementos que conforman el sistema de inyección; no incluye componentes eléctricos tales como fusibles, relés, bobinas, etc.',
     'Texto de garantía estándar incluido al pie de la oferta técnica'),
    ('empresa_direccion',
     'Parque Industrial Morón · Valentín Gómez 151 · (B1706FMA) Haedo · Bs. As. Argentina',
     'Dirección de Mirbla S.A. para el footer del PDF'),
    ('empresa_telefono',
     '54 11 4629 0606/2669',
     'Teléfono de Mirbla S.A.'),
    ('empresa_email',
     'info@mirbla-sa.com.ar',
     'Email de contacto de Mirbla S.A.'),
    ('empresa_web',
     'mirbla-sa.com.ar',
     'Sitio web de Mirbla S.A.'),
    ('intro_estandar',
     'Atento a lo solicitado, tenemos el agrado de dirigirnos a Uds. con el motivo de cotizarles nuestra mejor propuesta técnico-comercial por los siguientes componentes.',
     'Párrafo introductorio para cotizaciones sin proyecto asignado'),
    ('intro_proyecto',
     'Atento a lo solicitado, tenemos el agrado de dirigirnos a Uds. con el motivo de cotizarles, según las siguientes condiciones de operación, los equipos para el proyecto {proyecto}.',
     'Párrafo introductorio para cotizaciones con proyecto asignado'),
    ('intro_budget',
     'Por la presente nos dirigimos a Uds. con el fin de realizar la propuesta BUDGET de los equipos detallados a continuación, diseñados especialmente para la aplicación indicada.',
     'Párrafo introductorio para propuestas tipo BUDGET'),
    ('oc_leyenda',
     'En caso de adjudicación se ruega colocar la leyenda "SISTEMA ..." (según corresponda para cada ítem) en la descripción del bien adquirido. Por favor indicar referencia de oferta en la orden de compra. Respetar moneda indicada.',
     'Leyenda para incluir en la descripción de la OC del cliente'),
    ('comercial_forma_pago',
     '30 días',
     'Condición de pago por defecto'),
    ('comercial_plazo_entrega',
     '90 días (dependiendo de carga fabril)',
     'Plazo de entrega por defecto en texto'),
    ('comercial_lugar_entrega',
     'Nuestra planta',
     'Lugar de entrega por defecto'),
    ('comercial_validez_dias',
     '25',
     'Validez de la oferta en días');


-- ---------------------------------------------------------------------------
-- PASO 12 — USUARIO ADMIN INICIAL
INSERT INTO usuario (nombre, email, password_hash, rol, activo, password_temporal) VALUES
(
    'admin',
    'admin',
    '$2b$10$uPsuiustRpxg989OwtsA2OOoI1H2w8an5oFTkXi0aQZIHgzrazCUq',
    'ADMIN',
    true,
    false
);
