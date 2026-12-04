-- =============================================================================
-- V11__opcion_sistema.sql
-- Motor: PostgreSQL 16
-- Fuente: BT.0001 rev.00 - Nomenclador de sistemas.xlsm
-- Crea el árbol de opciones del nomenclador (16 posiciones, 3 niveles).
-- Este modelo reemplaza eje/valor_eje para el catálogo nomenclador.
-- =============================================================================

CREATE TABLE opcion_sistema (
    id              VARCHAR(100) NOT NULL,
    padre_id        VARCHAR(100),
    posicion        SMALLINT     NOT NULL,
    nivel           SMALLINT     NOT NULL,
    nombre_clave    VARCHAR(50),
    codigo          VARCHAR(50)  NOT NULL,
    etiqueta        VARCHAR(300) NOT NULL,
    texto_pdf       TEXT,
    valor_numerico  INT,
    orden           SMALLINT     NOT NULL DEFAULT 0,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_opcion_sistema PRIMARY KEY (id),
    CONSTRAINT fk_opcion_sistema_padre FOREIGN KEY (padre_id) REFERENCES opcion_sistema(id)
);

COMMENT ON TABLE  opcion_sistema             IS 'Árbol de 3 niveles del nomenclador (posición → código → sub-código). Reemplaza eje/valor_eje.';
COMMENT ON COLUMN opcion_sistema.nombre_clave IS 'Solo nivel=1: nombre del eje equivalente para el contexto del resolver (ej: cantidadBombas).';
COMMENT ON COLUMN opcion_sistema.valor_numerico IS 'Para nodos con significado numérico: nBombas en P1, litros en P8, etc.';

CREATE INDEX idx_opcion_sistema_padre     ON opcion_sistema(padre_id);
CREATE INDEX idx_opcion_sistema_posicion  ON opcion_sistema(posicion, nivel, orden);

INSERT INTO opcion_sistema (id, padre_id, posicion, nivel, nombre_clave, codigo, etiqueta, texto_pdf, valor_numerico, orden, activo) VALUES
('P1', NULL, 1, 1, 'cantidadBombas', '1', 'Tipo de Sistema de Inyeccion', NULL, NULL, 0, TRUE),
('P1.SQS', 'P1', 1, 2, NULL, 'SQS', 'Sistema Quimico Simple (1 bomba)', 'Sistema de dosificación compuesto por 1 bomba dosificadora activa, equipo diseñado para 1 punto de inyección.', 1, 0, TRUE),
('P1.SQD', 'P1', 1, 2, NULL, 'SQD', 'Sistema Quimico Dual (2 bombas)', 'Sistema de dosificación compuesto por 1 bomba dosificadora activa + 1 bomba stand-by para reemplazo de la anterior, llegado el caso de requerir mantenimiento la misma; equipo diseñado para 1 punto de inyección.', 2, 1, TRUE),
('P1.SQM', 'P1', 1, 2, NULL, 'SQM', 'Sistema Quimico Multiple (N bombas)', 'Sistema de dosificación compuesto por XXX bomba dosificadora activas + XXX bomba stand-by para reemplazo de las activas correspondientes llegado el caso de requirieran mantenimiento, equipo diseñado para XXX puntos de inyección.', NULL, 2, TRUE),
('P1.SOS', 'P1', 1, 2, NULL, 'SOS', 'Sistema Odorizador Simple (1 bomba)', 'Sistema de odorización compuesto por 1 bomba odorizadora activa, equipo diseñado para 1 punto de inyección.', 1, 3, TRUE),
('P1.SOS_X1', 'P1', 1, 2, NULL, 'SOS X1', 'Sistema Odorizador Simple compacto', 'Sistema de odorización compacto, compuesto por 1 bomba odorizadora activa, equipo diseñado para 1 punto de inyección.', 1, 4, TRUE),
('P1.SOD', 'P1', 1, 2, NULL, 'SOD', 'Sistema Odorizador Dual (1+1)', 'Sistema de odorización compuesto por 1 bomba odorizadora activa + 1 bomba stand-by para reemplazo de la anterior llegado el caso de requerir mantenimiento, equipo diseñado para 1 punto de inyección.', 2, 5, TRUE),
('P1.SOM', 'P1', 1, 2, NULL, 'SOM', 'Sistema Odorizador Multiple (N bombas)', 'Sistema de odorización compuesto por XXX bomba odorizadoras activas + XXX bomba stand-by para reemplazo de las activas correspondientes llegado el caso de requirieran mantenimiento, equipo diseñado para XXX puntos de inyección.', NULL, 6, TRUE),
('P2', NULL, 2, 1, 'modeloBomba', '2', 'Modelo de bomba', NULL, NULL, 0, TRUE),
('P3', NULL, 3, 1, 'moduloConfig', '3', 'Modulo de Succion / Impulsion', NULL, NULL, 0, TRUE),
('P3.M1', 'P3', 3, 2, NULL, 'M1', 'M1 - Succion simple', 'LINEA DE SUCCION, compuesta por:
Dos Válvulas de bloqueo tipo esférica; una instalada a la entrada del sistema para bloqueo general; y otra antes de la bureta, para que en caso de ruptura de la misma, se pueda cerrar la válvula, y la dosificación no sea interrumpida. 
Filtro tipo XXX "Y" / "C", para evitar que sólidos del producto químico ingresen al sistema, se encuentra instalado al comienzo del sistema.
Nivel / Bureta de calibración – XXX DEFINIR MODELO Y BORRAR LO QUE NO CORRESPONDA
Para verificar y/o controlar el volumen del tanque, y el desplazado por embolada de la bomba. 
Modelo E: Columna de medición visual fabricada en XXX manguera cristal de PVC / Vidrio pirex, con protección mecánica en Acero Inoxidable, con calcomanía vinílica graduada en cm para medición.
Modelo S: Columna de medición visual fabricada en Vidrio pirex graduado para medición, con protección mecánica en Acero al carbono, revestida con pintura epoxi.
 Tubería de interconexión con accesorios de unión del tipo XXX cierre de doble virola / Soldados / Bridados del mismo material, desde el suministro hasta la bomba. 
Los accesorios instalados en la línea de succión, tienen una Presión de Diseño Máxima de 10 bar.                                                                                                                                                                           LINEA DE SUMINISTRO DE AIRE, compuesta por: XXX VER SI APLICA, Y BORRAR SI NO CORRESPONDE
Válvula esférica, para habilitar el suministro al equipo.
Válvula Reguladora de presión con manómetro de media presión (xx bar) + válvula reguladora de alta presión (xx bar) SOLO SI ES BOMBA LU o MMX.
Tubería de interconexión de linea de aire construida en Acero inoxidable AISI 316 sin costura, respondiendo a la norma ASTM - A 269 o A 213, desde la bomba hasta la válvula reguladora, con accesorios del tipo cierre de doble virola en acero inoxidable.', NULL, 0, TRUE),
('P3.M1.TS6', 'P3.M1', 3, 3, NULL, 'TS6', 'Tubing AISI 316', 'Tubería de interconexión construida en acero inoxidable AISI 316 sin costura, con accesorios tipo cierre de doble virola del mismo material, según norma ASTM A 269 o A 213, dureza HRB 80 máx.', NULL, 0, TRUE),
('P3.M1.WS6', 'P3.M1', 3, 3, NULL, 'WS6', 'Caneria soldada AISI 316', 'Tubería de interconexión construida en acero inoxidable AISI 316, conexiones soldadas.', NULL, 1, TRUE),
('P3.M1.PVC', 'P3.M1', 3, 3, NULL, 'PVC', 'Caneria de PVC', 'Tubería de interconexión construida en PVC, con accesorios bridados o encolados del mismo material.', NULL, 2, TRUE),
('P3.M1.PO', 'P3.M1', 3, 3, NULL, 'PO', 'Caneria de Polipropileno', 'Tubería de interconexión construida en polipropileno, con accesorios soldados por termofusión.', NULL, 3, TRUE),
('P3.M2', 'P3', 3, 2, NULL, 'M2', 'M2 - Succion + impulsion', 'LINEA DE SUCCION, compuesta por:
Dos Válvulas de bloqueo tipo esférica; una instalada a la entrada del sistema para bloqueo general; y otra antes de la bureta, para que en caso de ruptura de la misma, se pueda cerrar la válvula, y la dosificación no sea interrumpida. 
Filtro tipo "Y" / "C", para evitar que sólidos del producto químico ingresen al sistema, se encuentra instalado al comienzo del sistema.
Nivel / Bureta de calibración – XXX DEFINIR MODELO Y BORRAR LO QUE NO CORRESPONDA
Para verificar y/o controlar el volumen del tanque, y el desplazado por embolada de la bomba. 
Modelo E: Columna de medición visual fabricada en XXX manguera cristal de PVC / Vidrio pirex, con protección mecánica en Acero Inoxidable, con calcomanía vinílica graduada en cm para medición.
Modelo S: Columna de medición visual fabricada en Vidrio pirex graduado para medición, con protección mecánica en Acero al carbono, revestida con pintura epoxi.
Tubería de interconexión con accesorios de unión del tipo XXX cierre de doble virola / Soldados / Bridados del mismo material, desde el suministro hasta la bomba. 
Los accesorios instalados en la línea de succión, tienen una Presión de Diseño Máxima de 10 bar.                                                                                                                                                                        LINEA DE SUMINISTRO DE AIRE, compuesta por: XXX VER SI APLICA, Y BORRAR SI NO CORRESPONDE
Válvula esférica, para habilitar el suministro al equipo.
Válvula Reguladora de presión con manómetro de media presión (xx bar) + válvula reguladora de alta presión (xx bar) SOLO SI ES BOMBA LU o MMX.
Tubería de interconexión de linea de aire construida en acero inoxidable AISI 316 sin costura, respondiendo a la norma ASTM - A 269 o A 213, desde la bomba hasta la válvula reguladora, con accesorios del tipo cierre de doble virola en acero inoxidable.                                                                                                                                 LINEA DE IMPULSION, compuesta por:
Válvula / Válvulas de bloqueo de tipo esférica instalada a la descarga de la bomba.
Tubería de interconexión con accesorios de unión del tipo cierre de doble virola / Soldados / Bridados del mismo material, desde la bomba, hasta el proceso. 
Los accesorios montados en la línea de impulsión son aptos para trabajar a una presión de 70 bar.', NULL, 1, TRUE),
('P3.M2.TS6', 'P3.M2', 3, 3, NULL, 'TS6', 'Tubing AISI 316', 'Tubería de interconexión construida en acero inoxidable AISI 316 sin costura, con accesorios tipo cierre de doble virola del mismo material, según norma ASTM A 269 o A 213, dureza HRB 80 máx.', NULL, 0, TRUE),
('P3.M2.WS6', 'P3.M2', 3, 3, NULL, 'WS6', 'Caneria soldada AISI 316', 'Tubería de interconexión construida en acero inoxidable AISI 316, conexiones soldadas.', NULL, 1, TRUE),
('P3.M2.PVC', 'P3.M2', 3, 3, NULL, 'PVC', 'Caneria de PVC', 'Tubería de interconexión construida en PVC, con accesorios bridados o encolados del mismo material.', NULL, 2, TRUE),
('P3.M2.PO', 'P3.M2', 3, 3, NULL, 'PO', 'Caneria de Polipropileno', 'Tubería de interconexión construida en polipropileno, con accesorios soldados por termofusión.', NULL, 3, TRUE),
('P3.M3', 'P3', 3, 2, NULL, 'M3', 'M3 - Succion + impulsion + retencion', 'LINEA DE SUCCION, compuesta por:
Dos Válvulas de bloqueo tipo esférica; una instalada a la entrada del sistema para bloqueo general; y otra antes de la bureta, para que en caso de ruptura de la misma, se pueda cerrar la válvula, y la dosificación no sea interrumpida. 
Filtro tipo XXX "Y" / "C", para evitar que sólidos del producto químico ingresen al sistema, se encuentra instalado al comienzo del sistema.
Nivel / Bureta de calibración – XXX DEFINIR MODELO Y BORRAR LO QUE NO CORRESPONDA
Para verificar y/o controlar el volumen del tanque, y el desplazado por embolada de la bomba. 
Modelo E: Columna de medición visual fabricada en XXX manguera cristal de PVC / Vidrio pirex, con protección mecánica en Acero Inoxidable, con calcomanía vinílica graduada en cm para medición.
Modelo S: Columna de medición visual fabricada en Vidrio pirex graduado para medición, con protección mecánica en Acero al carbono, revestida con pintura epoxi.
Tubería de interconexión con accesorios de unión del tipo XXX cierre de doble virola / Soldados / Bridados del mismo material, desde el suministro hasta la bomba. 
Los accesorios instalados en la línea de succión, tienen una Presión de Diseño Máxima de 10 bar.                                                                                                                                                                       LINEA DE SUMINISTRO DE AIRE, compuesta por: XXX VER SI APLICA, Y BORRAR SI NO CORRESPONDE
Válvula esférica, para habilitar el suministro al equipo.
Válvula Reguladora de presión con manómetro de media presión (xx bar) + válvula reguladora de alta presión (xx bar) SOLO SI ES BOMBA LU o MMX.
Tubería de interconexión de linea de aire construida en Acero inoxidable AISI 316 sin costura, respondiendo a la norma ASTM - A 269 o A 213, desde la bomba hasta la válvula reguladora, con accesorios del tipo cierre de doble virola en acero inoxidable.                                                                                                                                LINEA DE IMPULSION, compuesta por:
Válvula / Válvulas de bloqueo de tipo esférica instalada a la descarga de la bomba.                                                                                                                                                                                    Válvula / Válvulas de retención instalada a la descarga de la bomba.                                                                                                                       
Tubería de interconexión con accesorios de unión del tipo cierre de doble virola / Soldados / Bridados del mismo material, desde la bomba, hasta el proceso. 
Los accesorios montados en la línea de impulsión son aptos para trabajar a una presión de 70 bar.', NULL, 2, TRUE),
('P3.M3.TS6', 'P3.M3', 3, 3, NULL, 'TS6', 'Tubing AISI 316', 'Tubería de interconexión construida en acero inoxidable AISI 316 sin costura, con accesorios tipo cierre de doble virola del mismo material, según norma ASTM A 269 o A 213, dureza HRB 80 máx.', NULL, 0, TRUE),
('P3.M3.WS6', 'P3.M3', 3, 3, NULL, 'WS6', 'Caneria soldada AISI 316', 'Tubería de interconexión construida en acero inoxidable AISI 316, conexiones soldadas.', NULL, 1, TRUE),
('P3.M3.PVC', 'P3.M3', 3, 3, NULL, 'PVC', 'Caneria de PVC', 'Tubería de interconexión construida en PVC, con accesorios bridados o encolados del mismo material.', NULL, 2, TRUE),
('P3.M3.PO', 'P3.M3', 3, 3, NULL, 'PO', 'Caneria de Polipropileno', 'Tubería de interconexión construida en polipropileno, con accesorios soldados por termofusión.', NULL, 3, TRUE),
('P4', NULL, 4, 1, 'operacion', '4', 'Operacion', NULL, NULL, 0, TRUE),
('P4.M', 'P4', 4, 2, NULL, 'M', 'M - Operacion manual', 'Tipo de operación: Equipo de funcionamiento manual, de accionamiento únicamente local', NULL, 0, TRUE),
('P4.A', 'P4', 4, 2, NULL, 'A', 'A - Operacion automatizada', 'Tipo de operación: Equipo de funcionamiento automático, es decir puede prender / parar según una señal del proceso, o ser de funcionamiento proporcional a una señal de caudal / presión / pH, etc.', NULL, 1, TRUE),
('P5', NULL, 5, 1, 'modoControl', '5', 'Modo de control', NULL, NULL, 0, TRUE),
('P5.FL', 'P5', 5, 2, NULL, 'FL', 'FL - Controlador de dosificacion', NULL, NULL, 0, TRUE),
('P5.FL.50', 'P5.FL', 5, 3, NULL, '50', 'FL50 - 1 bomba, dosificacion proporcional', 'Para equipos de una bomba, señal para dosificación proporcional.', 50, 0, TRUE),
('P5.FL.150', 'P5.FL', 5, 3, NULL, '150', 'FL150 - 1 bomba + alarma', 'Para equipos de una bomba, señal para dosificación proporcional, y alarma de falla de bomba.', 150, 1, TRUE),
('P5.FL.250', 'P5.FL', 5, 3, NULL, '250', 'FL250 - 2 bombas + alarma + conmutacion', 'Para equipos de dos bombas, señal para dosificación proporcional, y alarma de falla de bomba (con conmutación de bomba).', 250, 2, TRUE),
('P5.FL.500', 'P5.FL', 5, 3, NULL, '500', 'FL500 - 2 bombas + alarma + conmutacion + parametros remotos', 'Para equipos de dos bombas, señal para dosificación proporcional, alarma de falla de bomba (con conmutación de bomba), y modificación de parámetros remotamente.', 500, 3, TRUE),
('P5.VF', 'P5', 5, 2, NULL, 'VF', 'VF - Vigilador de Flujo', 'Modo de control mediante Vigilador de Flujo.', NULL, 1, TRUE),
('P5.NTA', 'P5', 5, 2, NULL, 'NTA', 'NTA - Nivel de Tanque Automatico', 'Nivel de Tanque Automático: Se detiene el sistema cuando el nivel del tanque da alarma de nivel bajo.', NULL, 2, TRUE),
('P6', NULL, 6, 1, 'senalControl', '6', 'Senal de control', NULL, NULL, 0, TRUE),
('P6.N', 'P6', 6, 2, NULL, 'N', 'N - Neumatico', 'Señal de control: Neumático (3-15 PSI / 6-30 PSI).', NULL, 0, TRUE),
('P6.PE1', 'P6', 6, 2, NULL, 'PE1', 'PE1 - Senal electrica constante', 'Señal de control eléctrica constante.', NULL, 1, TRUE),
('P6.PE2', 'P6', 6, 2, NULL, 'PE2', 'PE2 - Pulsos electricos', 'Señal de control por pulsos eléctricos.', NULL, 2, TRUE),
('P6.PE3', 'P6', 6, 2, NULL, 'PE3', 'PE3 - Bi-Estable', 'Señal Bi-Estable: 1er pulso activa, 2do pulso para el sistema.', NULL, 3, TRUE),
('P6.PLC', 'P6', 6, 2, NULL, 'PLC', 'PLC - Controlador Logico', 'Señal de control: Controlador Lógico Programable.', NULL, 4, TRUE),
('P6.TEM', 'P6', 6, 2, NULL, 'TEM', 'TEM - Temporizador', 'Señal de control: Temporizador de arranque parada.', NULL, 5, TRUE),
('P6.IN', 'P6', 6, 2, NULL, 'IN', 'IN - Modulo Incrementador', 'Señal de control: Módulo Incrementador de Señales.', NULL, 6, TRUE),
('P7', NULL, 7, 1, 'suministroElectrico', '7', 'Suministro Electrico', NULL, NULL, 0, TRUE),
('P7.SR', 'P7', 7, 2, NULL, 'SR', 'SR - Suministro de red', 'Módulo de Suministro Eléctrico de red, compuesto por:
Caja estanca de material metálico según última revisión de norma IEC, para alojar: 
_Batería sellada - Autonomía 35 días.
Estado Sólido – Electrolito Absorbido 
_Cargador de batería
Contempla Barreras de protección galvánica con salida para seguridad intrínseca para:  XXX SI SE TRATA DE UN FL 500 ENTONCES ESTAS BARRERAS VAN EN OTRA CAJA APARTE Exd
_Alimentación eléctrica  
_Alimentación de señal caudal de gas 
_Alarmas
Queda a cargo del cliente la instalación de esta en Area Segura y la interconexión hacia el equipo. Se entregará el mismo montado sobre pedestal.', NULL, 0, TRUE),
('P7.SR.B', 'P7.SR', 7, 3, NULL, 'B', 'B - Estanco con bateria', 'Suministro Eléctrico de red estanco con batería de respaldo.', NULL, 0, TRUE),
('P7.SR.F', 'P7.SR', 7, 3, NULL, 'F', 'F - Estanco con fuente', 'Suministro Eléctrico de red estanco con fuente de alimentación.', NULL, 1, TRUE),
('P7.EEX', 'P7', 7, 2, NULL, 'EEX', 'EEX - A prueba de Explosion', 'Suministro eléctrico a prueba de Explosión con fuente.', NULL, 1, TRUE),
('P7.PS', 'P7', 7, 2, NULL, 'PS', 'PS - Panel Solar', 'Módulo de Panel Solar, compuesto por:
Panel Solar, con regulador de carga + Batería, para suministro de energía eléctrica al controlador automático. Se entregará el mismo montado sobre pedestal.
_Módulo fotovoltaico.
_12 W.
_16.9 V.
_Corriente Máxima: 0.71 A
Contempla Barreras de protección galvánica con salida para seguridad intrínseca para:   XXX SI SE TRATA DE UN FL 500 ENTONCES ESTAS BARRERAS VAN EN OTRA CAJA APARTE Exd
_Alimentación eléctrica  
_Alimentación de señal caudal de gas 
_Alarmas
Queda a cargo del cliente la instalación de esta en Area Segura.', NULL, 2, TRUE),
('P8', NULL, 8, 1, 'tanque', '8', 'Tanque', NULL, NULL, 0, TRUE),
('P8.TQ50', 'P8', 8, 2, NULL, 'TQ50', 'Tanque 50 L', 'Tanque de 50 litros de capacidad.', 50, 0, TRUE),
('P8.TQ50.PE', 'P8.TQ50', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ100', 'P8', 8, 2, NULL, 'TQ100', 'Tanque 100 L', 'Tanque de 100 litros de capacidad.', 100, 1, TRUE),
('P8.TQ100.PE', 'P8.TQ100', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ100.S6', 'P8.TQ100', 8, 3, NULL, 'S6', 'AISI 316 (ASME VIII)', 'Construido en Acero Inoxidable AISI 316 según ASME VIII. Configuración cilíndrica horizontal con tapa torisférica.', NULL, 1, TRUE),
('P8.TQ100.PRFV', 'P8.TQ100', 8, 3, NULL, 'PRFV', 'PP c/fibra de vidrio', 'Construido en Plástico Reforzado con Fibra de Vidrio (PRFV / Polipropileno reforzado).', NULL, 2, TRUE),
('P8.TQ200', 'P8', 8, 2, NULL, 'TQ200', 'Tanque 200 L', 'Tanque de 200 litros de capacidad.', 200, 2, TRUE),
('P8.TQ200.PE', 'P8.TQ200', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ200.S6', 'P8.TQ200', 8, 3, NULL, 'S6', 'AISI 316 (ASME VIII)', 'Construido en Acero Inoxidable AISI 316 según ASME VIII. Configuración cilíndrica horizontal con tapa torisférica.', NULL, 1, TRUE),
('P8.TQ200.PRFV', 'P8.TQ200', 8, 3, NULL, 'PRFV', 'PP c/fibra de vidrio', 'Construido en Plástico Reforzado con Fibra de Vidrio (PRFV / Polipropileno reforzado).', NULL, 2, TRUE),
('P8.TQ300', 'P8', 8, 2, NULL, 'TQ300', 'Tanque 300 L', 'Tanque de 300 litros de capacidad.', 300, 3, TRUE),
('P8.TQ300.PE', 'P8.TQ300', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ300.S6', 'P8.TQ300', 8, 3, NULL, 'S6', 'AISI 316 (ASME VIII)', 'Construido en Acero Inoxidable AISI 316 según ASME VIII. Configuración cilíndrica horizontal con tapa torisférica.', NULL, 1, TRUE),
('P8.TQ300.PRFV', 'P8.TQ300', 8, 3, NULL, 'PRFV', 'PP c/fibra de vidrio', 'Construido en Plástico Reforzado con Fibra de Vidrio (PRFV / Polipropileno reforzado).', NULL, 2, TRUE),
('P8.TQ500', 'P8', 8, 2, NULL, 'TQ500', 'Tanque 500 L', 'Tanque de 500 litros de capacidad.', 500, 4, TRUE),
('P8.TQ500.PE', 'P8.TQ500', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ500.S6', 'P8.TQ500', 8, 3, NULL, 'S6', 'AISI 316 (ASME VIII)', 'Construido en Acero Inoxidable AISI 316 según ASME VIII. Configuración cilíndrica horizontal con tapa torisférica.', NULL, 1, TRUE),
('P8.TQ500.PRFV', 'P8.TQ500', 8, 3, NULL, 'PRFV', 'PP c/fibra de vidrio', 'Construido en Plástico Reforzado con Fibra de Vidrio (PRFV / Polipropileno reforzado).', NULL, 2, TRUE),
('P8.TQ500.FE', 'P8.TQ500', 8, 3, NULL, 'FE', 'Acero al Carbono', 'Construido en Acero al Carbono con pintura epoxi de protección.', NULL, 3, TRUE),
('P8.TQ1000', 'P8', 8, 2, NULL, 'TQ1000', 'Tanque 1000 L', 'Tanque de 1000 litros de capacidad.', 1000, 5, TRUE),
('P8.TQ1000.PE', 'P8.TQ1000', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ1000.S6', 'P8.TQ1000', 8, 3, NULL, 'S6', 'AISI 316 (ASME VIII)', 'Construido en Acero Inoxidable AISI 316 según ASME VIII. Configuración cilíndrica horizontal con tapa torisférica.', NULL, 1, TRUE),
('P8.TQ1000.C6', 'P8.TQ1000', 8, 3, NULL, 'C6', 'AISI 316 cubico', 'Construido en Acero Inoxidable AISI 316, configuración cúbica. Válvulas de bloqueo tipo esférica de Acero Inoxidable en conexiones.', NULL, 2, TRUE),
('P8.TQ1000.PRFV', 'P8.TQ1000', 8, 3, NULL, 'PRFV', 'PP c/fibra de vidrio', 'Construido en Plástico Reforzado con Fibra de Vidrio (PRFV / Polipropileno reforzado).', NULL, 3, TRUE),
('P8.TQ1000.FE', 'P8.TQ1000', 8, 3, NULL, 'FE', 'Acero al Carbono', 'Construido en Acero al Carbono con pintura epoxi de protección.', NULL, 4, TRUE),
('P8.TQ1500', 'P8', 8, 2, NULL, 'TQ1500', 'Tanque 1500 L', 'Tanque de 1500 litros de capacidad.', 1500, 6, TRUE),
('P8.TQ1500.PE', 'P8.TQ1500', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ1500.S6', 'P8.TQ1500', 8, 3, NULL, 'S6', 'AISI 316 (ASME VIII)', 'Construido en Acero Inoxidable AISI 316 según ASME VIII. Configuración cilíndrica horizontal con tapa torisférica.', NULL, 1, TRUE),
('P8.TQ1500.FE', 'P8.TQ1500', 8, 3, NULL, 'FE', 'Acero al Carbono', 'Construido en Acero al Carbono con pintura epoxi de protección.', NULL, 2, TRUE),
('P8.TQ2000', 'P8', 8, 2, NULL, 'TQ2000', 'Tanque 2000 L', 'Tanque de 2000 litros de capacidad.', 2000, 7, TRUE),
('P8.TQ2000.PE', 'P8.TQ2000', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ2000.C6', 'P8.TQ2000', 8, 3, NULL, 'C6', 'AISI 316 cubico', 'Construido en Acero Inoxidable AISI 316, configuración cúbica. Válvulas de bloqueo tipo esférica de Acero Inoxidable en conexiones.', NULL, 1, TRUE),
('P8.TQ2000.FE', 'P8.TQ2000', 8, 3, NULL, 'FE', 'Acero al Carbono', 'Construido en Acero al Carbono con pintura epoxi de protección.', NULL, 2, TRUE),
('P8.TQ2500', 'P8', 8, 2, NULL, 'TQ2500', 'Tanque 2500 L', 'Tanque de 2500 litros de capacidad.', 2500, 8, TRUE),
('P8.TQ2500.PE', 'P8.TQ2500', 8, 3, NULL, 'PE', 'Polietileno', 'Construido en Polietileno de alta densidad. Con protección para rayos UV.', NULL, 0, TRUE),
('P8.TQ2500.C6', 'P8.TQ2500', 8, 3, NULL, 'C6', 'AISI 316 cubico', 'Construido en Acero Inoxidable AISI 316, configuración cúbica. Válvulas de bloqueo tipo esférica de Acero Inoxidable en conexiones.', NULL, 1, TRUE),
('P8.TQ2500.FE', 'P8.TQ2500', 8, 3, NULL, 'FE', 'Acero al Carbono', 'Construido en Acero al Carbono con pintura epoxi de protección.', NULL, 2, TRUE),
('P9', NULL, 9, 1, 'nivelTanque', '9', 'Indicador de nivel de tanque', NULL, NULL, 0, TRUE),
('P9.NT', 'P9', 9, 2, NULL, 'NT', 'NT - Nivel visual (vidrio pirex)', 'Nivel de tanque, de vidrio pirex con protección mecánica de acero al carbono revestido con pintura epoxi, con válvulas de bloqueo en ambos extremos de cierre automático por ruptura del vidrio construidas en acero inoxidable AISI 316.', NULL, 0, TRUE),
('P9.CMN', 'P9', 9, 2, NULL, 'CMN', 'CMN - Control Magnetico de Nivel', 'Control Magnético de Nivel, de bajo y muy bajo nivel, Instalado en el depósito de producto, construido en Ac. Inoxidable AISI 316 con carcasa APE apta para áreas clasificadas. Entrega alarmas que podrán ser enviadas al panel de control para su posterior supervisión. Se trata de una varilla metálica fija con dos topes metálicos, posee una boya flotante que es accionada dependiendo del volumen del fluído.', NULL, 1, TRUE),
('P9.CMNL', 'P9', 9, 2, NULL, 'CMNL', 'CMNL - Control Magnetico lateral', 'Control magnético de nivel, lateral.', NULL, 2, TRUE),
('P9.LS', 'P9', 9, 2, NULL, 'LS', 'LS - Level Switch', 'Level Switch (Horquilla Vibrante), para instalarse en el depósito de producto y sensar el nivel del mismo.', NULL, 3, TRUE),
('P9.LT', 'P9', 9, 2, NULL, 'LT', 'LT - Transmisor de Nivel Diferencial', 'Transmisor de Nivel Diferencial con Salida de señal analógica.', NULL, 4, TRUE),
('P9.SNTC', 'P9', 9, 2, NULL, 'SNTC', 'SNTC - Sensor Capacitivo', 'Sensor de Nivel de Tanque Capacitivo.', NULL, 5, TRUE),
('P9.NMV', 'P9', 9, 2, NULL, 'NMV', 'NMV - Nivel Magnetico Visual', 'Nivel Magnético con Indicador Visual expresado en porcentaje.', NULL, 6, TRUE),
('P10', NULL, 10, 1, 'valvulaTanque', '10', 'Valvula de Tanque', NULL, NULL, 0, TRUE),
('P10.VCU', 'P10', 10, 2, NULL, 'VCU', 'VCU - Valvula sobrepresion/vacio', 'Válvula de Tanque: Válvula de sobrepresión y vacío, es un componente de seguridad diseñado para proteger el tanque contra la ruptura o implosión, se monta en parte superior del Tanque de producto.', NULL, 0, TRUE),
('P10.VCUF', 'P10', 10, 2, NULL, 'VCUF', 'VCUF - Valvula sobrepresion/vacio c/arrestallama', 'Válvula de Tanque: Válvula de sobrepresión y vacío con arrestallama, es un componente de seguridad diseñado para proteger el tanque contra la ruptura o implosión, se monta en parte superior del Tanque de producto.', NULL, 1, TRUE),
('P10.OBT', 'P10', 10, 2, NULL, 'OBT', 'OBT - Valvula con obturador', 'Válvula de Tanque: Válvula con obturador.', NULL, 2, TRUE),
('P11', NULL, 11, 1, 'valvulaSeguridad', '11', 'Valvula de Seguridad', NULL, NULL, 0, TRUE),
('P11.SV', 'P11', 11, 2, NULL, 'SV', 'SV - Valvula de alivio externa', 'Módulo de Válvula de alivio externa, compuesto por:
PSV (Tipo instrumentación) que se encuentra instalada en la línea de impulsión, seteada a un 20% por encima de la presión de descarga, fabricada en Acero Inoxidable 316, en caso de una sobre-presión cuenta con un retorno al tanque o a la succión, mediante tubería de interconexión en Acero inoxidable AISI 316 sin costura, con accesorios de interconexión del tipo cierre de doble virola del mismo material, respondiendo a la norma ASTM - A 269 o A 213. dureza hrb 80 máx.', NULL, 0, TRUE),
('P11.SV1', 'P11', 11, 2, NULL, 'SV1', 'SV1 - Valvula de alivio con bloqueo', 'Módulo de Válvula de alivio externa con bloqueo, compuesto por:
PSV (Tipo instrumentación) que se encuentra instalada en la línea de impulsión, seteada a un 20% por encima de la presión de descarga, fabricada en Acero Inoxidable 316, en caso de una sobre-presión cuenta con un retorno al tanque o a la succión mediante tubería de interconexión en Acero inoxidable AISI 316 sin costura, con accesorios de interconexión del tipo cierre de doble virola del mismo material, respondiendo a la norma ASTM - A 269 o A 213. dureza hrb 80 máx.
Contempla una válvula de bloqueo de raíz, para deshabilitar la PSV por mantenimiento.', NULL, 1, TRUE),
('P11.SV2', 'P11', 11, 2, NULL, 'SV2', 'SV2 - Valvula de Seguridad en linea', 'Módulo válvula de Seguridad y Alivio en Línea de suministro, compuesto por:
Esta PSV (Tipo instrumentación) se instalará en la línea de suministro, fabricadas en Acero Inoxidable 316, de esta manera se puede limitar la presión de suministro a la bomba dosificadora y así estaremos limitando la presión de descarga de la bomba en el eventual caso de falla de la válvula reguladora de presión.', NULL, 2, TRUE),
('P12', NULL, 12, 1, 'indicadorPresion', '12', 'Indicador de presion', NULL, NULL, 0, TRUE),
('P12.IP', 'P12', 12, 2, NULL, 'IP', 'IP - Manometro', 'Módulo de Indicador de presión, para ser instalado sobre la Línea de descarga, compuesto por: 
_Manómetro Ø 4’’ con glicerina
Carcaza: AISI 304
Rango: 0 a 30 Kg/cm²', NULL, 0, TRUE),
('P12.IP.0', 'P12.IP', 12, 3, NULL, '0', 'Sin valvula de bloqueo', 'Sin válvula de bloqueo.', NULL, 0, TRUE),
('P12.IP.1', 'P12.IP', 12, 3, NULL, '1', 'Con valvula de bloqueo', 'Con válvula de bloqueo de raíz.', NULL, 1, TRUE),
('P12.IP.2', 'P12.IP', 12, 3, NULL, '2', 'Con Manifold de bloqueo y purga', 'Con Manifold de bloqueo y purga.', NULL, 2, TRUE),
('P12.IP.3', 'P12.IP', 12, 3, NULL, '3', 'Con valvula de bloqueo y Manifold', 'Con válvula de bloqueo y Manifold de bloqueo y purga.', NULL, 3, TRUE),
('P12.PTI', 'P12', 12, 2, NULL, 'PTI', 'PTI - Transmisor de Presion', 'Módulo de Transmisor de Presión, para ser instalado sobre la Línea de descarga, con display y salida analógica.', NULL, 1, TRUE),
('P12.PTI.0', 'P12.PTI', 12, 3, NULL, '0', 'Sin valvula de bloqueo', 'Sin válvula de bloqueo.', NULL, 0, TRUE),
('P12.PTI.1', 'P12.PTI', 12, 3, NULL, '1', 'Con valvula de bloqueo', 'Con válvula de bloqueo de raíz.', NULL, 1, TRUE),
('P12.PTI.2', 'P12.PTI', 12, 3, NULL, '2', 'Con Manifold de bloqueo y purga', 'Con Manifold de bloqueo y purga.', NULL, 2, TRUE),
('P12.PTI.3', 'P12.PTI', 12, 3, NULL, '3', 'Con valvula de bloqueo y Manifold', 'Con válvula de bloqueo y Manifold de bloqueo y purga.', NULL, 3, TRUE),
('P13', NULL, 13, 1, 'caudalimetro', '13', 'Transmisor de Caudal', NULL, NULL, 0, TRUE),
('P13.TDC', 'P13', 13, 2, NULL, 'TDC', 'TDC - Diferencial de caudal', 'Transmisor de Caudal tipo diferencial de caudal', NULL, 0, TRUE),
('P13.TDC.1', 'P13.TDC', 13, 3, NULL, '1', 'Con placa orificio', 'Con placa orificio.', NULL, 0, TRUE),
('P13.TDC.2', 'P13.TDC', 13, 3, NULL, '2', 'Con tubo Pitot', 'Con tubo Pitot.', NULL, 1, TRUE),
('P13.MCT', 'P13', 13, 2, NULL, 'MCT', 'MCT - Medidor a turbina', 'Transmisor de Caudal tipo Medidor a turbina.', NULL, 1, TRUE),
('P13.MCT.1', 'P13.MCT', 13, 3, NULL, '1', 'Tipo engranajes', 'Tipo engranajes.', NULL, 0, TRUE),
('P13.MCT.2', 'P13.MCT', 13, 3, NULL, '2', 'Tipo ruedas ovales', 'Tipo ruedas ovales.', NULL, 1, TRUE),
('P13.MCM', 'P13', 13, 2, NULL, 'MCM', 'MCM - Medidor Masico', 'Transmisor de Caudal tipo Medidor Másico, para ser instalado sobre la Línea de descarga.', NULL, 2, TRUE),
('P14', NULL, 14, 1, 'montaje', '14', 'Montaje del sistema', NULL, NULL, 0, TRUE),
('P14.EST', 'P14', 14, 2, NULL, 'EST', 'EST - Estructura tipo skid', 'Base del equipo: Estructura tipo skid, en perfil de Acero.', NULL, 0, TRUE),
('P14.EST.FE', 'P14.EST', 14, 3, NULL, 'FE', 'Acero al Carbono (pintura epoxi)', 'Fabricado en acero al Carbono con pintura epoxi estándar Mirbla.', NULL, 0, TRUE),
('P14.EST.S4', 'P14.EST', 14, 3, NULL, 'S4', 'Acero Inoxidable AISI 304', 'Fabricado en acero inoxidable AISI 304.', NULL, 1, TRUE),
('P14.GAB', 'P14', 14, 2, NULL, 'GAB', 'GAB - Skid con gabinete para bombas', 'Base del equipo: Estructura tipo skid, en perfil de Acero. Incluyendo un gabinete estanco para bombas.', NULL, 1, TRUE),
('P14.GAB.FE', 'P14.GAB', 14, 3, NULL, 'FE', 'Acero al Carbono (pintura epoxi)', 'Fabricado en acero al Carbono con pintura epoxi estándar Mirbla.', NULL, 0, TRUE),
('P14.GAB.S4', 'P14.GAB', 14, 3, NULL, 'S4', 'Acero Inoxidable AISI 304', 'Fabricado en acero inoxidable AISI 304.', NULL, 1, TRUE),
('P15', NULL, 15, 1, 'accesoriosEspeciales', '15', 'Accesorios especiales', NULL, NULL, 0, TRUE),
('P15.AMO', 'P15', 15, 2, NULL, 'AMO', 'AMO - Amortiguador de pulsaciones', 'Modulo de amortiguador de pulsaciones, se instala en la línea de impulsión de la bomba. La función del amortiguador de pulsaciones es estabilizar el caudal variable y oscilante generado en cada ciclo alternativo de las bombas dosificadoras. Contempla una válvula de bloqueo para sacar de servicio.', NULL, 0, TRUE),
('P15.EVS', 'P15', 15, 2, NULL, 'EVS', 'EVS - Electrovalvula Solenoide', 'Modulo de Válvula Solenoide, para comando de la bomba dosificadora, según certificación del INTI-CITEI  para áreas de trabajo clasificadas. Esta válvula se instala sobre la Línea de suministro de aire/gas.', NULL, 1, TRUE),
('P15.VF', 'P15', 15, 2, NULL, 'VF', 'VF - Variador de frecuencia', 'Variador de frecuencia para motor eléctrico', NULL, 2, TRUE),
('P15.VR', 'P15', 15, 2, NULL, 'VR', 'VR - Valvula de retencion (M1/M2)', 'Modulo de Válvula de retención (para los módulos M1 y M2 únicamente)
Su instalación sobre la Línea de descarga asegura una correcta dosificación independizando las presiones o velocidades de flujo del proceso.', NULL, 3, TRUE),
('P15.FTE', 'P15', 15, 2, NULL, 'FTE', 'FTE - Filtro T en impulsion', 'Filtro "T", para evitar que sólidos del producto químico ingresen al líquido a dosificar, para ser  instalado en la línea de impulsión del sistema.', NULL, 4, TRUE),
('P15.MME', 'P15', 15, 2, NULL, 'MME', 'MME - Mando de Emergencia (MK)', 'Modulo de Mando de Emergencia (MK), opera a la bomba en caso de falta de energía al controlador FL, éste dispositivo permite comandar el régimen de pulsos de inyección del equipo en caso de falta de energía consiguiendo un sistema dosificador totalmente seguro.', NULL, 5, TRUE),
('P15.SI', 'P15', 15, 2, NULL, 'SI', 'SI - Sensor de inyeccion', 'Sensor de inyección, es un instrumento especialmente diseñado para estimar el caudal inyectado por la bomba, esto se logra haciendo el cálculo de tiempo entre pulsos (detectado por el SI) x volumen desplazado por la bomba (dato conocido previamente).
Su instalación se recomienda para verificar a distancia, los pulsos de la bomba dosadora. Por su diseño, y la electrónica asociada, permite ajustarse dentro de sus rangos de funcionamiento en forma automática, ante cualquier variación de flujo.
Esto es fundamental cuando se instalan en campos ya que ahorra tiempos en la calibración, que para otro tipo de sensores, requiere de personal especializado.
Especificación: 
 Alimentación: +24V
 Consumo típico: <10mA
Salidas: 
 Dos relays de contacto seco, en configuración NO (normal abierto). Ambos relays comparten un borne en común (C).
Los relays son para manejo de baja potencia (30VDC / 1 Amp máximo) siendo la aplicación más típica la conexión a un PLC ó una RTU.
Funcionalidad: 
La salida P (pulsos) cerrará contra el borne común (C) por espacio de 0,5 segs cada vez que un pulso de caudal sea detectado.
La salida A (alarma) se activará cuando no se detecten pulsos de caudal en una ventana de tiempos predeterminada por la posición del switch rotativo', NULL, 6, TRUE),
('P15.BC', 'P15', 15, 2, NULL, 'BC', 'BC - Batea de contencion', 'Batea de contención de derrames', NULL, 7, TRUE),
('P15.BC.S', 'P15.BC', 15, 3, NULL, 'S', 'S - Bandeja para salpicaduras', 'Bandeja para salpicaduras. Abarca la superficie del gabinete del equipo.', NULL, 0, TRUE),
('P15.BC.D', 'P15.BC', 15, 3, NULL, 'D', 'D - Bandeja Contenedora 110%', 'Bandeja Contenedora de derrames 110%.', NULL, 1, TRUE),
('P16', NULL, 16, 1, 'adicionales', '16', 'Adicionales', NULL, NULL, 0, TRUE),
('P16.PCV90', 'P16', 16, 2, NULL, 'PCV90', 'PCV90 - Modulo regulacion alta presion 90 bar', 'Módulo de regulación de Alta Presión, apto para 90 Bar, para alimentación al sistema de odorización.', NULL, 0, TRUE),
('P16.BI', 'P16', 16, 2, NULL, 'BI', 'BI - Boquilla de inyeccion', 'Boquilla de inyección. Accesorio para dispersar el químico dentro del caño del proceso.', NULL, 1, TRUE),
('P16.CAB1', 'P16', 16, 2, NULL, 'CAB1', 'CAB1 - Cabina Odorizador X1 sin SBC', 'Cabina metálica para Sistema Odorizador X1 sin SBC.', NULL, 2, TRUE),
('P16.CAB2', 'P16', 16, 2, NULL, 'CAB2', 'CAB2 - Cabina Odorizador X1 SBC 100L', 'Cabina metálica para Sistema Odorizador X1 con SBC 100L.', NULL, 3, TRUE),
('P16.CAB3', 'P16', 16, 2, NULL, 'CAB3', 'CAB3 - Cabina Odorizador X1 SBC 450L', 'Cabina metálica para Sistema Odorizador X1 con SBC 450L.', NULL, 4, TRUE),
('P16.CAB4', 'P16', 16, 2, NULL, 'CAB4', 'CAB4 - Cabina Odorizador SOD SBC 450L', 'Cabina metálica para Sistema Odorizador SOD con SBC 450L.', NULL, 5, TRUE),
('P16.CAB5', 'P16', 16, 2, NULL, 'CAB5', 'CAB5 - Cabina Odorizador SOD SBC 1100L', 'Cabina metálica para Sistema Odorizador SOD con SBC 1100L.', NULL, 6, TRUE);
