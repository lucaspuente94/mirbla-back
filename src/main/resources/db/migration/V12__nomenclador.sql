-- Fuente: BT.0001 rev.00 - Nomenclador de sistemas.xlsm (hoja "Descripciones Comerciales";
-- descripciones cortas de la hoja "CONFIGURACION BASICA"). Los textos son literales del xlsx.
-- Reemplaza opcion_sistema: los sub-códigos pasan a listas compartidas entre códigos.

CREATE TABLE nomenclador_posicion (
    id           varchar(10)  PRIMARY KEY,
    numero       smallint     NOT NULL UNIQUE,
    nombre_clave varchar(50)  NOT NULL UNIQUE,
    etiqueta     varchar(200) NOT NULL,
    seleccion    varchar(10)  NOT NULL DEFAULT 'unica',
    orden        smallint     NOT NULL DEFAULT 0,
    activo       bool         NOT NULL DEFAULT true,
    CONSTRAINT chk_nomenclador_posicion_seleccion CHECK (seleccion IN ('unica','multiple'))
);

CREATE TABLE nomenclador_lista_sub (
    id     serial       PRIMARY KEY,
    nombre varchar(100) NOT NULL UNIQUE
);

CREATE TABLE nomenclador_subcodigo (
    id                    serial       PRIMARY KEY,
    lista_id              int          NOT NULL REFERENCES nomenclador_lista_sub(id),
    codigo                varchar(50)  NOT NULL,
    descripcion_corta     text         NOT NULL,
    descripcion_comercial text,
    valor_numerico        int,
    orden                 smallint     NOT NULL DEFAULT 0,
    activo                bool         NOT NULL DEFAULT true,
    UNIQUE (lista_id, codigo)
);

CREATE TABLE nomenclador_codigo (
    id                    varchar(100) PRIMARY KEY,
    posicion_id           varchar(10)  NOT NULL REFERENCES nomenclador_posicion(id),
    codigo                varchar(50)  NOT NULL,
    descripcion_corta     text         NOT NULL,
    descripcion_comercial text,
    valor_numerico        int,
    lista_sub_id          int          REFERENCES nomenclador_lista_sub(id),
    orden                 smallint     NOT NULL DEFAULT 0,
    activo                bool         NOT NULL DEFAULT true,
    UNIQUE (posicion_id, codigo)
);

CREATE INDEX idx_nomenclador_codigo_posicion ON nomenclador_codigo(posicion_id, orden);
CREATE INDEX idx_nomenclador_subcodigo_lista ON nomenclador_subcodigo(lista_id, orden);

CREATE TABLE nomenclador_regla (
    id          serial       PRIMARY KEY,
    objetivo    varchar(160) NOT NULL,
    tipo        varchar(10)  NOT NULL,
    posicion_id varchar(10)  NOT NULL REFERENCES nomenclador_posicion(id),
    codigos     jsonb        NOT NULL DEFAULT '[]',
    nota        varchar(300),
    CONSTRAINT chk_nomenclador_regla_tipo CHECK (tipo IN ('solo_si','no_si'))
);

COMMENT ON COLUMN nomenclador_regla.objetivo IS 'Id de posición (P9), de código (P9.NMV) o de sub-código (P15.BC.S) al que aplica la regla';
COMMENT ON COLUMN nomenclador_regla.codigos  IS 'Códigos de posicion_id que disparan la regla; "FL.150" apunta a un sub-código; [] = cualquier selección';

CREATE TABLE nomenclador_historial (
    id         bigserial    PRIMARY KEY,
    entidad    varchar(20)  NOT NULL,
    entidad_id varchar(160) NOT NULL,
    accion     varchar(20)  NOT NULL,
    antes      jsonb,
    despues    jsonb,
    usuario    varchar(200) NOT NULL,
    fecha      timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_nomenclador_historial_fecha ON nomenclador_historial(fecha DESC);

INSERT INTO nomenclador_posicion (id, numero, nombre_clave, etiqueta, seleccion, orden) VALUES
('P1', 1, 'cantidadBombas', $t$Tipo de Sistema de Inyección$t$, 'unica', 1),
('P2', 2, 'modeloBomba', $t$Modelo de bomba$t$, 'unica', 2),
('P3', 3, 'moduloConfig', $t$Configuración$t$, 'unica', 3),
('P4', 4, 'operacion', $t$Tipo de operación$t$, 'unica', 4),
('P5', 5, 'modoControl', $t$Modo de control$t$, 'unica', 5),
('P6', 6, 'senalControl', $t$Señal de control$t$, 'unica', 6),
('P7', 7, 'suministroElectrico', $t$Suministro eléctrico$t$, 'unica', 7),
('P8', 8, 'tanque', $t$Tanque (capacidad en litros)$t$, 'unica', 8),
('P9', 9, 'nivelTanque', $t$Indicador de nivel de tanque$t$, 'unica', 9),
('P10', 10, 'valvulaTanque', $t$Válvula para tanque$t$, 'unica', 10),
('P11', 11, 'valvulaSeguridad', $t$Válvula de seguridad$t$, 'unica', 11),
('P12', 12, 'indicadorPresion', $t$Indicador de presión$t$, 'unica', 12),
('P13', 13, 'caudalimetro', $t$Transmisor de caudal$t$, 'unica', 13),
('P14', 14, 'montaje', $t$Montaje del sistema$t$, 'unica', 14),
('P15', 15, 'accesoriosEspeciales', $t$Accesorios especiales$t$, 'multiple', 15),
('P16', 16, 'adicionales', $t$Adicionales$t$, 'multiple', 16);

INSERT INTO nomenclador_lista_sub (id, nombre) VALUES
(1, $t$Tipo de cañería$t$),
(2, $t$Modelo de FL$t$),
(3, $t$Tipo de suministro eléctrico de red$t$),
(4, $t$Tipo de tanque$t$),
(5, $t$Configuración de manómetro$t$),
(6, $t$Tipo de transmisor diferencial$t$),
(7, $t$Tipo de medidor a turbina$t$),
(8, $t$Material de skid$t$),
(9, $t$Tipo de bandeja$t$);

SELECT setval(pg_get_serial_sequence('nomenclador_lista_sub','id'), 9);

INSERT INTO nomenclador_subcodigo (lista_id, codigo, descripcion_corta, descripcion_comercial, valor_numerico, orden) VALUES
(1, $t$TS6$t$, $t$Cañeria en tubing AISI 316$t$, $t$MATERIALES: Tubing de Acero inoxidable AISI 316 sin costura, respondiendo a la norma ASTM - A 269 o A 213, válvulas, filtro y accesorios de acero inoxidable AISI 316.$t$, NULL, 0),
(1, $t$WS6$t$, $t$Cañería soldada AISI 316$t$, $t$MATERIALES: Cañería soldada de Acero inoxidable AISI 316L, válvulas, filtro y accesorios de acero inoxidable AISI 316L.$t$, NULL, 1),
(1, $t$PVC$t$, $t$Cañería de PVC$t$, $t$MATERIALES: Cañería, válvulas, filtro y accesorios  en PVC.$t$, NULL, 2),
(1, $t$PO$t$, $t$Cañería de Polipropileno$t$, $t$MATERIALES: Cañería, válvulas, filtro y accesorios  en polipropileno.$t$, NULL, 3),
(2, $t$50$t$, $t$Para equipos de una bomba, señal para dosificación proporcional.$t$, $t$Modo de control con FL 50. Sistema de control microprocesador modelo FL 50 aprobado según norma seguridad intrínseca Exx ia  bII B T4  apto para áreas  Clase 1 Div 1 y 2  según Norma IEC certificada por INTI CITEI  norma europea Case I zonas 1 y 2 Grupos II B -  IIA , norma Americana Apta para  Clase 1 Div 1 y  2 grupos C, D.     
 Acepta según configuración del equipo los siguientes modos de funcionamiento:
_Modo  Proporcional al Caudal: Actúa a la bomba en forma proporcional a la señal de proceso.
_Modo Manual Eléctrico (Proporcional al Tiempo): en caso de falta de señal de proceso se puede colocar al controlador en modo manual, y darle a la bomba un valor de frecuencia de pulsos fija, ingresada por el operador desde el teclado. 
_Modo CS  (Caudal de seguridad) su función es automática, opera a la bomba en una frecuencia fija, cuando el valor de la señal de control de proceso esta por debajo de su rango, el valor al que puede controlar la bomba es configurable por el operador.     
_Modo RCT (Temporizador de Ciclos Repetitivos) caso de falta ó falla de la señal de control  opera la bomba a una frecuencia prefijada por el operador.
o Modo  Horario: En caso de no tener disponible una señal de control se puede setear un valor fijo, para cada una de las 24 hs de los días de semana, y un caudal fijo para cada una de las 24 hs de los días sábados y domingos. Es decir que se pueden programar 24 caudales para cada día diferenciando los días de semana de los fines de semana.

_Electro válvula solenoide para comando de bomba de 12 Vcc  aprobadas según norma seguridad intrínseca Eex ia IICT4 apta para áreas  Clase 1 div II según Norma IEC certificada por INTI CITEI  norma europea Case I zonas 0,1 ,  2 Grupos II C II B y IIA , norma Americana Apta para  Clase 1 Div 1 y 2 grupos A, B, C, D.
 _Mando manual de emergencia  MKII
Opera a la bomba en caso de falta de energía al controlador FL, éste dispositivo permite comandar el régimen de pulsos de inyección del equipo en caso de falta de energía consiguiendo un sistema dosificador seguro que permite seguir dosificando.$t$, 50, 0),
(2, $t$150$t$, $t$Para equipos de una bomba, señal para dosificación proporcional, y alarma de falla de bomba.$t$, $t$Modo de control con FL 150. Sistema de control microprocesador según certificación del INTI-CITEI para áreas de trabajo clasificadas como Clase 1 Div. II T4 Alojado en gabinete de Aluminio, su configuración permite:
_Modo  Proporcional: Actúa a la bomba en forma proporcional a la señal de proceso.
_Modo RCT (Temporizador de Ciclos Repetitivos) caso de falta ó falla de la señal de control  opera la bomba a una frecuencia prefijada por el operador.
_Modo CS  (Caudal de seguridad) su función es automática, opera a la bomba en una frecuencia fija, cuando el valor de la señal de control de proceso esta por debajo de su rango, el valor al que puede controlar la bomba es configurable por el operador.          

Este controlador incorpora el SDF Sistema Detector de Falla, su función en caso de falla de la bomba cierra un contacto de alarma. 
Entradas:                                                                                          Analógica:  Lineal o Cuadrática 
Digital :   Pulsos correspondientes a caudal.
                  Pulsos del SI (Sensor de Inyección).
Salidas:  Digital:  Para comando de bomba dosificadora.   
Alarma : Por mal funcionamiento de bomba.

_Electro válvula solenoide para comando de bomba de 12 Vcc  aprobadas según norma seguridad intrínseca Eex ia IICT4 apta para áreas  Clase 1 div II según Norma IEC certificada por INTI CITEI  norma europea Case I zonas 0,1 ,  2 Grupos II C II B y IIA , norma Americana Apta para  Clase 1 Div 1 y 2 grupos A, B, C, D.
  
_Mando manual de emergencia  MKII
Opera a la bomba en caso de falta de energía al controlador FL, éste dispositivo permite comandar el régimen de pulsos de inyección del equipo en caso de falta de energía consiguiendo un sistema dosificador seguro que permite seguir dosificando.

_Sensor de Inyección Serie SI, instalado en la impulsión de la bomba. Este instrumento, con carcaza APE, cierra un contacto cada vez que la bomba toma producto químico para inyectar a proceso,$t$, 150, 1),
(2, $t$250$t$, $t$Para equipos de dos bombas, señal para dosificación proporcional, y alarma de falla de bomba (con conmutación de bomba).$t$, $t$Modo de control con FL 250. Sistema de control microprocesador según certificación del INTI-CITEI  para áreas de trabajo clasificadas como Clase 1 Div. II T4 Alojado en gabinete de Aluminio, su configuración permite:
 
_Modo  Proporcional: Actúa a la bomba en forma proporcional a la señal de proceso. 
_Modo RCT (Temporizador de Ciclos Repetitivos) caso de falta ó falla de la señal de control  opera la bomba a una frecuencia prefijada por el operador.
_Modo CS   (Caudal de seguridad) su función es automática, opera a la bomba en una frecuencia fija, cuando el valor de la señal de control de proceso esta por debajo de su rango, el valor al que puede controlar la bomba es configurable por el operador.        

Este controlador al ser diseñado para equipos de dos bombas, incorpora el SDF Sistema Detector de Falla, su función en caso de falla de la bomba titular la reemplazará en forma automática por la bomba en stand by, cerrando un contacto de alarma de falla de bomba.  
Entradas:                                                                                                             Analógica:  Lineal o Cuadrática 
Digital :   Pulsos correspondientes a caudal.
                  Pulsos del SI (Sensor de Inyección).
Salidas:  Digital:  Para comando de bomba dosificadora.   
Alarma : Por mal funcionamiento de bomba.

_Electro válvula solenoide para comando de bomba de 12 Vcc  aprobadas según norma seguridad intrínseca Eex ia IICT4 apta para áreas  Clase 1 div II según Norma IEC certificada por INTI CITEI  norma europea Case I zonas 0,1 ,  2 Grupos II C II B y IIA , norma Americana Apta para  Clase 1 Div 1 y 2 grupos A, B, C, D.
  
_Mando manual de emergencia  MKII
Opera a la bomba en caso de falta de energía al controlador FL, éste dispositivo permite comandar el régimen de pulsos de inyección del equipo en caso de falta de energía consiguiendo un sistema dosificador seguro que permite seguir dosificando.

_Sensor de Inyección Serie SI, instalado en la impulsión de la bomba. Este instrumento, con carcaza APE, cierra un contacto cada vez que la bomba toma producto químico para inyectar a proceso.$t$, 250, 2),
(2, $t$500$t$, $t$Para equipos de dos bombas, señal para dosificación proporcional, alarma de falla de bomba (con conmutación de bomba), y modificación de parámetros remotamente.$t$, $t$Modo de control con FL 500. Sistema de control microprocesador según certificación del INTI-CITEI  para áreas de trabajo clasificadas como Clase 1 Div. II T4. Alojado en gabinete de Aluminio, su configuración permite:
_Transmisión de datos y modificación de variables por puertos de comunicación RS-232 o RS-485.
_Modem telefónico.
_Almacenar los eventos del equipo durante los últimos 120 días
_Modo  Proporcional
_Modo RCT (Temporizador de Ciclos Repetitivos) 
_Modo CS   (Caudal de seguridad)    
Este controlador al ser diseñado para equipos de dos bombas, incorpora el SDF Sistema Detector de Falla, su función en caso de falla de la bomba titular la reemplazará en forma automática por la bomba en stand by, cerrando un contacto de alarma de falla de bomba.  
Entradas: Analógica:  Lineal o Cuadrática 
Digital :   Pulsos correspondientes a caudal.
                  Pulsos del SI (Sensor de Inyección).
Salidas:  Digital:  Para comando de bomba dosificadora.   
Alarma : Por mal funcionamiento de bomba.

Comandos posibles de realización vía remota (Puerto Serie):

Visualización de los siguientes parámetros:
Inyección de químico promedio actual
Inyección de químico promedio en la última hora
Visualización de Estado de DL400 Data Logger y capacidad utilizada
Tiempo entre los pulsos en modo Automático
Acumulador de químico inyectado

Visualización y modificación de los siguientes parámetros:
Tiempo entre pulsos en modo manual
Inyección de químico seteada
Volumen de bomba seteado
Span de la señal de proceso
Frecuencia de pulsos de señal para máximo caudal de proceso
Dosificación asumida en modo RCT

Posibilidad de realizar las siguientes acciones:
Visualización y Cambio de modo de operación (STOP – AUTO – MANUAL)
Reset de acumulador de químico inyectado

Posibilidad de visualizar las siguientes alarmas:
Falla de bomba 1
Falla de bomba 2
Batería Baja
Modo RCT activo, falla de sensor de señal de proceso
El lapso de bombeo es menor al posible, usa el MAX
Falla en DL400 Data-Logger

Comandos posibles de realización localmente (FL500):

Visualización de los siguientes parámetros:
Inyección de químico promedio actual
Inyección de químico promedio en la última hora
Visualización de Estado de Data Logger y capacidad utilizada
Tiempo entre los pulsos en modo Automático

Visualización y modificación de los siguientes parámetros:
Tiempo entre pulsos en modo manual
Inyección de químico seteada
Volumen de bomba seteado
Span de la señal de proceso.
Frecuencia de pulsos para máxima señal de proceso
Dosificación asumida en modo RCT

Posibilidad de visualizar las siguientes alarmas:
Falla de bomba 1
Falla de bomba 2
Batería Baja
Modo RCT activo, falla de sensor de señal de proceso
El lapso de bombeo es menor al posible, usa el MAX
Falla del sensor de nivel de químico
Falla en DL400 Data-Logger

_MCI
Instalado en la línea de succión, para verificar automáticamente el caudal de producto inyectado.

o Electro válvula solenoide para comando de bomba de 12 Vcc  aprobadas según norma seguridad intrínseca Eex ia IICT4 apta para áreas  Clase 1 div II según Norma IEC certificada por INTI CITEI  norma europea Case I zonas 0,1 ,  2 Grupos II C II B y IIA , norma Americana Apta para  Clase 1 Div 1 y 2 grupos A, B, C, D.
  
o Mando manual de emergencia  MKII
Opera a la bomba en caso de falta de energía al controlador FL, éste dispositivo permite comandar el régimen de pulsos de inyección del equipo en caso de falta de energía consiguiendo un sistema dosificador seguro que permite seguir dosificando.$t$, 500, 3),
(3, $t$B$t$, $t$Estanco con batería$t$, $t$Estanco con batería$t$, NULL, 0),
(3, $t$F$t$, $t$Estanco con fuente$t$, $t$Estanco con fuente$t$, NULL, 1),
(4, $t$S6$t$, $t$AISI 316 SEGÚN ASME VIII$t$, $t$Construido según ASME VIII en AISI 316. Configuración cilíndrica horizontal con extremos toriesféricos; cálculo y diseño según norma ASME VIII y construcción según norma ASME IX. Presión de diseño 4 bar. El tanque tiene un revestimiento exterior poliuretánico alifático (pintura epoxi) color blanco. Válvula de bloqueo esférica de Acero Inoxidable AISI 316  para carga y conexión al sistema. Purga mediante tapón.$t$, NULL, 0),
(4, $t$C6$t$, $t$AISI 316 CUBICO$t$, $t$Cúbico construido en AISI 316. Válvulas de bloqueo tipo esférica de Acero Inoxidable AISI 316  para carga, purga y conexión al sistema.$t$, NULL, 1),
(4, $t$PE$t$, $t$POLIETILENO$t$, $t$Material de construcción  Polietileno  XXX Alta / media densidad, con protección UV 
Carga superior por tapa roscada, descarga inferior total con válvula esférica en material sintético$t$, NULL, 2),
(4, $t$PRFV$t$, $t$Polipropileno reforzado c/fibra vidrio.$t$, $t$Material de construcción  PRFV (Plástico reforzado con fibra de vidrio)$t$, NULL, 3),
(4, $t$FE$t$, $t$Acero al Carbono$t$, $t$Material de construcción acero al carbono$t$, NULL, 4),
(5, $t$0$t$, $t$Sin válvula de bloqueo$t$, $t$Sin válvula de bloqueo$t$, NULL, 0),
(5, $t$1$t$, $t$Con válvula de bloqueo$t$, $t$Con válvula de bloqueo de raíz.$t$, NULL, 1),
(5, $t$2$t$, $t$Con Manifold de bloqueo y purga.$t$, $t$Con Manifold de bloqueo y purga, permite liberar la presión del instrumento una vez realizada la medición.$t$, NULL, 2),
(5, $t$3$t$, $t$Con válvula de bloqueo y Manifold de bloqueo y purga.$t$, $t$Con válvula de bloqueo y Manifold de bloqueo y purga.$t$, NULL, 3),
(6, $t$1$t$, $t$Con placa orificio$t$, $t$Con placa orificio$t$, NULL, 0),
(6, $t$2$t$, $t$Con tubo Pitot$t$, $t$Con tubo Pitot$t$, NULL, 1),
(7, $t$1$t$, $t$Tipo engranajes$t$, $t$Tipo engranajes$t$, NULL, 0),
(7, $t$2$t$, $t$Tipo ruedas ovales$t$, $t$Tipo ruedas ovales$t$, NULL, 1),
(8, $t$FE$t$, $t$Acero al Carbono$t$, $t$Fabricado en acero al Carbono con pintura epoxi standard de MIRBLA.$t$, NULL, 0),
(8, $t$S4$t$, $t$Acero inoxidable AISI 304$t$, $t$Fabricado en acero inoxidable AISI 304$t$, NULL, 1),
(9, $t$S$t$, $t$Bandeja para salpicaduras$t$, $t$Bandeja para salpicaduras SOLO PARA ODORIZADORES Abarca la superficie del gabinete y conexiones a tanque, el material de construcción es AISI 304.$t$, NULL, 0),
(9, $t$D$t$, $t$Bandeja Contenedora de derrames 110%$t$, $t$Bandeja Contenedora de derrames 110%. recipiente de base plana de XXX litros de capacidad elaborada en Polietilenp - Acero al Carbono pintado / Acero inoxidable. ESTA BATEA CUBRE TODA LA SUPERFICIE DE LA ESTRUCTURA Y EL TANQUE permitiendo contener la totalidad del químico del deposito ante un eventual derrame.$t$, NULL, 1);

INSERT INTO nomenclador_codigo (id, posicion_id, codigo, descripcion_corta, descripcion_comercial, valor_numerico, lista_sub_id, orden) VALUES
('P1.SQS', 'P1', $t$SQS$t$, $t$Sistema Químico Simple (1 bomba)$t$, $t$Sistema de dosificación compuesto por 1 bomba dosificadora activa, equipo diseñado para 1 punto de inyección.$t$, 1, NULL, 0),
('P1.SQD', 'P1', $t$SQD$t$, $t$Sistema Químico Dual (2 bombas)$t$, $t$Sistema de dosificación compuesto por 1 bomba dosificadora activa + 1 bomba stand-by para reemplazo de la anterior, llegado el caso de requerir mantenimiento la misma; equipo diseñado para 1 punto de inyección.$t$, 2, NULL, 1),
('P1.SQM', 'P1', $t$SQM$t$, $t$Sistema Químico Múltiple de XX bombas y XX puntos de inyección.$t$, $t$Sistema de dosificación compuesto por XXX bomba dosificadora activas + XXX bomba stand-by para reemplazo de las activas correspondientes llegado el caso de requirieran mantenimiento, equipo diseñado para XXX puntos de inyección.$t$, NULL, NULL, 2),
('P1.SOS', 'P1', $t$SOS$t$, $t$Sistema Odorizador Simple (1 bomba)$t$, $t$Sistema de odorización compuesto por 1 bomba odorizadora activa, equipo diseñado para 1 punto de inyección.$t$, 1, NULL, 3),
('P1.SOS_X1', 'P1', $t$SOS X1$t$, $t$Sistema Odorizador Simple compacto$t$, $t$Sistema de odorización compacto, compuesto por 1 bomba odorizadora activa, equipo diseñado para 1 punto de inyección.$t$, 1, NULL, 4),
('P1.SOD', 'P1', $t$SOD$t$, $t$Sistema Odorizador Dual (2 bombas)$t$, $t$Sistema de odorización compuesto por 1 bomba odorizadora activa + 1 bomba stand-by para reemplazo de la anterior llegado el caso de requerir mantenimiento, equipo diseñado para 1 punto de inyección.$t$, 2, NULL, 5),
('P1.SOM', 'P1', $t$SOM$t$, $t$Sistema Odorizador Múltiple de XX bombas.$t$, $t$Sistema de odorización compuesto por XXX bomba odorizadoras activas + XXX bomba stand-by para reemplazo de las activas correspondientes llegado el caso de requirieran mantenimiento, equipo diseñado para XXX puntos de inyección.$t$, NULL, NULL, 6),
('P3.M1', 'P3', $t$M1$t$, $t$Cañería de succión con una válvula de bloqueo, filtro en “Y” y bureta. Si el equipo es neumático, posee una válvula de bloqueo, por cada bomba, en la línea de aire. No posee cañería de impulsión.$t$, $t$LINEA DE SUCCION, compuesta por:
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
Tubería de interconexión de linea de aire construida en Acero inoxidable AISI 316 sin costura, respondiendo a la norma ASTM - A 269 o A 213, desde la bomba hasta la válvula reguladora, con accesorios del tipo cierre de doble virola en acero inoxidable.$t$, NULL, 1, 0),
('P3.M2', 'P3', $t$M2$t$, $t$Cañería de succión con una válvula de bloqueo, y una antes de la bureta (para equipos de mas de una bomba, se colocan válvulas de bloqueo antes de cada bomba), filtro en “Y”, bureta. Línea de impulsión con una válvula de bloqueo. Si el equipo es neumático, posee una válvula de bloqueo (por cada bomba) en la línea de aire, y el filtro secador.$t$, $t$LINEA DE SUCCION, compuesta por:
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
Los accesorios montados en la línea de impulsión son aptos para trabajar a una presión de 70 bar.$t$, NULL, 1, 1),
('P3.M3', 'P3', $t$M3$t$, $t$Posee una válvula de bloqueo en la succión del sistema, una antes de la bureta y una antes de cada bomba, filtro Y, bureta. Línea de impulsión con una válvula de bloqueo y válvula de retención. Si el equipo es neumático posee una válvula de bloqueo (por cada bomba) en la línea de aire y el filtro secador.$t$, $t$LINEA DE SUCCION, compuesta por:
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
Los accesorios montados en la línea de impulsión son aptos para trabajar a una presión de 70 bar.$t$, NULL, 1, 2),
('P4.M', 'P4', $t$M$t$, $t$Equipo operado manualmente.$t$, $t$Tipo de operación: Equipo de funcionamiento manual, de accionamiento únicamente local$t$, NULL, NULL, 0),
('P4.A', 'P4', $t$A$t$, $t$Equipo de operación automatizada$t$, $t$Tipo de operación: Equipo de funcionamiento automático, es decir puede prender / parar según una señal del proceso, o ser de funcionamiento proporcional a una señal de caudal / presión / pH, etc.$t$, NULL, NULL, 1),
('P5.FL', 'P5', $t$FL$t$, $t$Controlador de dosificación$t$, $t$Controlador de dosificación$t$, NULL, 2, 0),
('P5.VF', 'P5', $t$VF$t$, $t$Vigilador de Flujo.$t$, $t$Modo de control mediante vigilador de flujo$t$, NULL, NULL, 1),
('P5.NTA', 'P5', $t$NTA$t$, $t$Nivel de Tanque Automático: Se detiene el sistema cuando el nivel del tanque da alarma de nivel bajo.$t$, $t$Nivel de Tanque Automático: Se detiene el sistema cuando el nivel del tanque da alarma de nivel bajo.$t$, NULL, NULL, 2),
('P6.N', 'P6', $t$N$t$, $t$Neumático (3 ÷ 15 PSI) (6 ÷ 30 PSI).$t$, $t$Señal de control: Neumático (3 ÷ 15 PSI) (6 ÷ 30 PSI).$t$, NULL, NULL, 0),
('P6.PE1', 'P6', $t$PE1$t$, $t$Se enciende el sistema con una señal eléctrica constante, y se apaga el sistema cuando no hay señal eléctrica.$t$, $t$Señal de control: Se enciende el sistema con una señal eléctrica constante, y se apaga cuando no hay señal eléctrica.$t$, NULL, NULL, 1),
('P6.PE2', 'P6', $t$PE2$t$, $t$Los pulsos eléctricos comandan el régimen de pulsaciones de la bomba.$t$, $t$Señal de control: Los pulsos eléctricos comandan el régimen de pulsaciones de la bomba.$t$, NULL, NULL, 2),
('P6.PE3', 'P6', $t$PE3$t$, $t$Con placa Bi‐Estable, el 1º Pulso activa el sistema, el 2º para el sistema.$t$, $t$Señal de control: Con placa Bi‐Estable, el 1º Pulso activa el sistema, el 2º para el sistema.$t$, NULL, NULL, 3),
('P6.PLC', 'P6', $t$PLC$t$, $t$Controlador Lógico Programable.$t$, $t$Señal de control: Controlador Lógico Programable.$t$, NULL, NULL, 4),
('P6.TEM', 'P6', $t$TEM$t$, $t$Temporizador.$t$, $t$Señal de control: Temporizador de arranque parada.$t$, NULL, NULL, 5),
('P6.IN', 'P6', $t$IN$t$, $t$Módulo Incrementador de Señales$t$, $t$Señal de control: Módulo Incrementador de Señales$t$, NULL, NULL, 6),
('P7.SR', 'P7', $t$SR$t$, $t$Suministro Eléctrico de red.$t$, $t$Módulo de Suministro Eléctrico de red, compuesto por:
Caja estanca de material metálico según última revisión de norma IEC, para alojar: 
_Batería sellada - Autonomía 35 días.
Estado Sólido – Electrolito Absorbido 
_Cargador de batería
Contempla Barreras de protección galvánica con salida para seguridad intrínseca para:  XXX SI SE TRATA DE UN FL 500 ENTONCES ESTAS BARRERAS VAN EN OTRA CAJA APARTE Exd
_Alimentación eléctrica  
_Alimentación de señal caudal de gas 
_Alarmas
Queda a cargo del cliente la instalación de esta en Area Segura y la interconexión hacia el equipo. Se entregará el mismo montado sobre pedestal.$t$, NULL, 3, 0),
('P7.EEX', 'P7', $t$EEX$t$, $t$Suministro eléctrico a prueba de Explosión con fuente.$t$, $t$Suministro eléctrico a prueba de Explosión con fuente.$t$, NULL, NULL, 1),
('P7.PS', 'P7', $t$PS$t$, $t$Panel Solar.$t$, $t$Módulo de Panel Solar, compuesto por:
Panel Solar, con regulador de carga + Batería, para suministro de energía eléctrica al controlador automático. Se entregará el mismo montado sobre pedestal.
_Módulo fotovoltaico.
_12 W.
_16.9 V.
_Corriente Máxima: 0.71 A
Contempla Barreras de protección galvánica con salida para seguridad intrínseca para:   XXX SI SE TRATA DE UN FL 500 ENTONCES ESTAS BARRERAS VAN EN OTRA CAJA APARTE Exd
_Alimentación eléctrica  
_Alimentación de señal caudal de gas 
_Alarmas
Queda a cargo del cliente la instalación de esta en Area Segura.$t$, NULL, NULL, 2),
('P8.TQ50', 'P8', $t$TQ50$t$, $t$Tanque de capacidad 50 Lts.$t$, $t$Tanque de  50 litros de capacidad.$t$, 50, 4, 0),
('P8.TQ100', 'P8', $t$TQ100$t$, $t$Tanque de capacidad 100 Lts.$t$, $t$Tanque de  100 litros de capacidad.$t$, 100, 4, 1),
('P8.TQ200', 'P8', $t$TQ200$t$, $t$Tanque de capacidad 200 Lts.$t$, $t$Tanque de  200 litros de capacidad.$t$, 200, 4, 2),
('P8.TQ300', 'P8', $t$TQ300$t$, $t$Tanque de capacidad 300 Lts.$t$, $t$Tanque de  300 litros de capacidad.$t$, 300, 4, 3),
('P8.TQ500', 'P8', $t$TQ500$t$, $t$Tanque de capacidad 500 Lts.$t$, $t$Tanque de  500 litros de capacidad.$t$, 500, 4, 4),
('P8.TQ1000', 'P8', $t$TQ1000$t$, $t$Tanque de capacidad 1000 Lts.$t$, $t$Tanque de  1000 litros de capacidad.$t$, 1000, 4, 5),
('P8.TQ1500', 'P8', $t$TQ1500$t$, $t$Tanque de capacidad 1500 Lts.$t$, $t$Tanque de  1500 litros de capacidad.$t$, 1500, 4, 6),
('P8.TQ2000', 'P8', $t$TQ2000$t$, $t$Tanque cúbico capacidad 2000 Lts.$t$, $t$Tanque de  2000 litros de capacidad.$t$, 2000, 4, 7),
('P8.TQ2500', 'P8', $t$TQ2500$t$, $t$Tanque cúbico capacidad 2500 Lts.$t$, $t$Tanque de  2500 litros de capacidad.$t$, 2500, 4, 8),
('P9.NT', 'P9', $t$NT$t$, $t$Nivel de tanque, de vidrio pirex con protección mecánica de acero al carbono revestido con pintura epoxi, con válvulas de bloqueo en ambos extremos de cierre automático por ruptura del vidrio construidas en acero inoxidable AISI 316.$t$, $t$Nivel de tanque, de vidrio pirex con protección mecánica de acero al carbono revestido con pintura epoxi, con válvulas de bloqueo en ambos extremos de cierre automático por ruptura del vidrio construidas en acero inoxidable AISI 316.$t$, NULL, NULL, 0),
('P9.CMN', 'P9', $t$CMN$t$, $t$Control Magnético de Nivel, de bajo y muy bajo nivel, Instalado en el depósito de producto, construido en Ac. Inoxidable AISI 316 con carcasa APE apta para áreas clasificadas. Entrega alarmas que podrán ser enviadas al panel de control para su posterior supervisión. Se trata de una varilla metálica fija con dos topes metálicos, posee una boya flotante que es accionada dependiendo del volumen del fluído.$t$, $t$Control Magnético de Nivel, de bajo y muy bajo nivel, Instalado en el depósito de producto, construido en Ac. Inoxidable AISI 316 con carcasa APE apta para áreas clasificadas. Entrega alarmas que podrán ser enviadas al panel de control para su posterior supervisión. Se trata de una varilla metálica fija con dos topes metálicos, posee una boya flotante que es accionada dependiendo del volumen del fluído.$t$, NULL, NULL, 1),
('P9.CMNL', 'P9', $t$CMNL$t$, $t$Control magnético de nivel, lateral.$t$, $t$Control magnético de nivel, lateral.$t$, NULL, NULL, 2),
('P9.LS', 'P9', $t$LS$t$, $t$Level Switch (Horquilla Vibrante), para instalarse en el depósito de producto y sensar el nivel del mismo.$t$, $t$Level Switch (Horquilla Vibrante), para instalarse en el depósito de producto y sensar el nivel del mismo.$t$, NULL, NULL, 3),
('P9.LT', 'P9', $t$LT$t$, $t$Transmisor de Nivel Diferencial con Salida de señal analógica.$t$, $t$Transmisor de Nivel Diferencial con Salida de señal analógica.$t$, NULL, NULL, 4),
('P9.SNTC', 'P9', $t$SNTC$t$, $t$Sensor de Nivel de Tanque Capacitivo$t$, $t$Sensor de Nivel de Tanque Capacitivo$t$, NULL, NULL, 5),
('P9.NMV', 'P9', $t$NMV$t$, $t$Nivel Magnético con Indicador Visual expresado en porcentaje. (Sólo aplica en tanques de 50 litros)$t$, $t$Nivel Magnético con Indicador Visual expresado en porcentaje. (Sólo aplica en tanques de 50 litros)$t$, NULL, NULL, 6),
('P10.VCU', 'P10', $t$VCU$t$, $t$Válvula de sobrepresión y vacío.$t$, $t$Válvula de Tanque: Válvula de sobrepresión y vacío, es un componente de seguridad diseñado para proteger el tanque contra la ruptura o implosión, se monta en parte superior del Tanque de producto.$t$, NULL, NULL, 0),
('P10.VCUF', 'P10', $t$VCUF$t$, $t$Válvula de sobrepresión y vacío con arrestallama.$t$, $t$Válvula de Tanque: Válvula de sobrepresión y vacío con arrestallama, es un componente de seguridad diseñado para proteger el tanque contra la ruptura o implosión, se monta en parte superior del Tanque de producto.$t$, NULL, NULL, 1),
('P10.OBT', 'P10', $t$OBT$t$, $t$Válvula con obturador.$t$, $t$Válvula de Tanque: Válvula con obturador.$t$, NULL, NULL, 2),
('P11.SV', 'P11', $t$SV$t$, $t$Válvula de Seguridad y Alivio.$t$, $t$Módulo de Válvula de alivio externa, compuesto por:
PSV (Tipo instrumentación) que se encuentra instalada en la línea de impulsión, seteada a un 20% por encima de la presión de descarga, fabricada en Acero Inoxidable 316, en caso de una sobre-presión cuenta con un retorno al tanque o a la succión, mediante tubería de interconexión en Acero inoxidable AISI 316 sin costura, con accesorios de interconexión del tipo cierre de doble virola del mismo material, respondiendo a la norma ASTM - A 269 o A 213. dureza hrb 80 máx.$t$, NULL, NULL, 0),
('P11.SV1', 'P11', $t$SV1$t$, $t$Válvula de Seguridad y Alivio con bloqueo.$t$, $t$Módulo de Válvula de alivio externa con bloqueo, compuesto por:
PSV (Tipo instrumentación) que se encuentra instalada en la línea de impulsión, seteada a un 20% por encima de la presión de descarga, fabricada en Acero Inoxidable 316, en caso de una sobre-presión cuenta con un retorno al tanque o a la succión mediante tubería de interconexión en Acero inoxidable AISI 316 sin costura, con accesorios de interconexión del tipo cierre de doble virola del mismo material, respondiendo a la norma ASTM - A 269 o A 213. dureza hrb 80 máx.
Contempla una válvula de bloqueo de raíz, para deshabilitar la PSV por mantenimiento.$t$, NULL, NULL, 1),
('P11.SV2', 'P11', $t$SV2$t$, $t$Módulo válvula de Seguridad y Alivio en Línea de suministro, compuesto por:$t$, $t$Módulo válvula de Seguridad y Alivio en Línea de suministro, compuesto por:
Esta PSV (Tipo instrumentación) se instalará en la línea de suministro, fabricadas en Acero Inoxidable 316, de esta manera se puede limitar la presión de suministro a la bomba dosificadora y así estaremos limitando la presión de descarga de la bomba en el eventual caso de falla de la válvula reguladora de presión.$t$, NULL, NULL, 2),
('P12.IP', 'P12', $t$IP$t$, $t$Manómetro$t$, $t$Módulo de Indicador de presión, para ser instalado sobre la Línea de descarga, compuesto por: 
_Manómetro Ø 4’’ con glicerina
Carcaza: AISI 304
Rango: 0 a 30 Kg/cm²$t$, NULL, 5, 0),
('P12.PTI', 'P12', $t$PTI$t$, $t$Transmisor de Presión con display y salida analógica.$t$, $t$Módulo de Transmisor de Presión, para ser instalado sobre la Línea de descarga, con display y salida analógica.$t$, NULL, 5, 1),
('P13.TDC', 'P13', $t$TDC$t$, $t$Transmisor diferencial de caudal.$t$, $t$Transmisor de Caudal tipo diferencial de caudal$t$, NULL, 6, 0),
('P13.MCT', 'P13', $t$MCT$t$, $t$Medidor de Caudal tipo turbina.$t$, $t$Transmisor de Caudal tipo Medidor a turbina.$t$, NULL, 7, 1),
('P13.MCM', 'P13', $t$MCM$t$, $t$Medidor Másico$t$, $t$Transmisor de Caudal tipo Medidor Másico, para ser instalado sobre la Línea de descarga.$t$, NULL, NULL, 2),
('P14.EST', 'P14', $t$EST$t$, $t$Sistema montado en estructura.$t$, $t$Base del equipo: Estructura tipo skid, en perfil de Acero.$t$, NULL, 8, 0),
('P14.GAB', 'P14', $t$GAB$t$, $t$Sistema montado en estructura, con gabinete para bombas.$t$, $t$Base del equipo: Estructura tipo skid, en perfil de Acero. Incluyendo un gabinete estanco para bombas.$t$, NULL, 8, 1),
('P15.AMO', 'P15', $t$AMO$t$, $t$Amortiguador de pulsaciones.$t$, $t$Modulo de amortiguador de pulsaciones, se instala en la línea de impulsión de la bomba. La función del amortiguador de pulsaciones es estabilizar el caudal variable y oscilante generado en cada ciclo alternativo de las bombas dosificadoras. Contempla una válvula de bloqueo para sacar de servicio.$t$, NULL, NULL, 0),
('P15.EVS', 'P15', $t$EVS$t$, $t$Electro válvula solenoide.$t$, $t$Modulo de Válvula Solenoide, para comando de la bomba dosificadora, según certificación del INTI-CITEI  para áreas de trabajo clasificadas. Esta válvula se instala sobre la Línea de suministro de aire/gas.$t$, NULL, NULL, 1),
('P15.VF', 'P15', $t$VF$t$, $t$Variador de frecuencia para motor eléctrico$t$, $t$Variador de frecuencia para motor eléctrico$t$, NULL, NULL, 2),
('P15.VR', 'P15', $t$VR$t$, $t$Válvula de retención para los módulos M1 y M2 únicamente.$t$, $t$Modulo de Válvula de retención (para los módulos M1 y M2 únicamente)
Su instalación sobre la Línea de descarga asegura una correcta dosificación independizando las presiones o velocidades de flujo del proceso.$t$, NULL, NULL, 3),
('P15.FTE', 'P15', $t$FTE$t$, $t$Filtro "T" el linea de impulsión.$t$, $t$Filtro "T", para evitar que sólidos del producto químico ingresen al líquido a dosificar, para ser  instalado en la línea de impulsión del sistema.$t$, NULL, NULL, 4),
('P15.MME', 'P15', $t$MME$t$, $t$Modulo de Mando de Emergencia (MK)$t$, $t$Modulo de Mando de Emergencia (MK), opera a la bomba en caso de falta de energía al controlador FL, éste dispositivo permite comandar el régimen de pulsos de inyección del equipo en caso de falta de energía consiguiendo un sistema dosificador totalmente seguro.$t$, NULL, NULL, 5),
('P15.SI', 'P15', $t$SI$t$, $t$Sensor de inyección.$t$, $t$Sensor de inyección, es un instrumento especialmente diseñado para estimar el caudal inyectado por la bomba, esto se logra haciendo el cálculo de tiempo entre pulsos (detectado por el SI) x volumen desplazado por la bomba (dato conocido previamente).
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
La salida A (alarma) se activará cuando no se detecten pulsos de caudal en una ventana de tiempos predeterminada por la posición del switch rotativo$t$, NULL, NULL, 6),
('P15.BC', 'P15', $t$BC$t$, $t$Bandeja contenedora$t$, $t$Batea de contención de derrames$t$, NULL, 9, 7),
('P16.PCV90', 'P16', $t$PCV90$t$, $t$Modulo de Regulación de Alta presión, apto para 90 Bar.$t$, $t$Modulo de regulacion AP, para alimentación al Sistema de odorización, con el mismo es posible tomar gas para suministro del equipo a Alta Presión, máximo 90 bar. Incluye los soportes y montaje en el sistema de regulación de baja del odorizador.$t$, NULL, NULL, 0),
('P16.BI', 'P16', $t$BI$t$, $t$Boquilla de inyección$t$, $t$Boquilla de inyección, este accesorio se utiliza para dispersar el químico dentro de la cañería. Permitiendo por su diseño una correcta difusión en forma de “Spray” del químico a inyectar. Sistema de inyección tipo Retraible bajo presión, construida en Acero Inoxidable AISI 316.
XXX CONFIRMAR CODIGO - LARGO - CONEXIONES - ETC$t$, NULL, NULL, 1),
('P16.CAB1', 'P16', $t$CAB1$t$, $t$Sistema montado en estructura mas cabina para Equipo Simple sin SBC$t$, $t$Cabina metálica para Sistema Odorizador X1 - Sin SBC
Su diseño permite que el operador no deba ingresar al habitáculo evitando así  emanaciones accidentales de vapores de odorante en caso de existir. 

Ventajas

o Se evita mal intención sobre las bombas Odorizadoras, entonces no se corre riesgos de aumento de odorante, logrando así una sobre odorización que perjudican la metalurgia de las Turbinas, en casos de Centrales Térmicas.
o Menor costo versus a una cabina de mampostería, casi un 40% menos. 
o Su diseño es que el operador no ingrese al recinto y opere el equipo desde el exterior, para eso cuenta con las puertas laterales, así se evita iluminación interna , se evita el extractor de aire forzado que en la  mayoría de las plantas hay que hacer una instalación eléctrica para el motor sabiendo que las plantas están en zonas remotas, por su tamaño  y su ventilación, solo se instala un extractor eólico  
 
Descripción General 

Aprobada por ENARSA y ENARGAS. Cabina armada en un gabinete IP54 (INTEMPERIE) metálica de construcción modular de las siguientes características:
Perfilaría en chapa galvanizada, espesor 2.1 mm (BWG  Nº  14)
Puerta construida en chapa galvanizada de 2,1mm de espesor con bisagras ocultas y una cerradura
Fondo, Lateral de chapa galvanizada espesor 1,6 mm con sus 4 lados plegados
Techo en chapa galvanizada 16 de 1,6 mm con caída a dos aguas
Cerradura a falleba de alta presión con cerradura tipo Yale
Puertas con dos trabas anti viento por puerta, con apertura máxima 90 grados.
Las llaves de todos los cierres serán de igual combinación
Rejillas de ventilación superiores e inferiores
Ventilación con extractor de aire 6" en techo, con filtro de carbono activo
Puesta a tierra de todas las puertas
Burlete de goma autoadhesivo protector del polvo y salpicaduras
Con cáncamos de izaje y sin piso.
Se proveerá  perfil ángulo de 2" para sujetar la estructura al hormigón y las guías para la fijación del equipo Odorizador

Esquema de Pintura aplicable:
Tratamiento previo: Desengrasado - Fosfatizado ( Fosfato de Hierro ) - Pasivado
Pintura  poliester en polvo de acabado texturado, espesor 70 micrones exterior
Color Ral 7032 a confirmar

MEDIDAS EXTERNAS APROXIMADAS: 
Las medidas se confirmarán en etapa de Ingeniería de detalle posterior a la OC.
o Ancho: 1100 mm
o Largo: 1100 mm
o Alto: 1700 mm

• MODULO DE INTERCONEXION ODORIZADOR / CABINA, incluye los siguientes kits de montaje, entre equipo y cabina:
                                                                             
Kit de montaje de Tubing (Cabina / Equipo)                                    
o Tubo 1/4 (6.35) x 0.89 esp. AISI 316 s/costura                   
o Tubo 3/8 (9.52) x 0.89 esp. AISI 316 s/costura                                                  
o Conectores y pasachapas para instalación de tubing entre cabina y equipo       
o Accesorios de montaje de tubbing        
Kit de montaje eléctrico y de instrumentación   
o Cable mallado
o Cable armado 
o Caños, bandejas, grampas y conectores para instalación eléctrica interna y de instrumentos
o Goma aislante para la base y rieles de la cabina, para aislarla de la tierra.
o 2 orejas de puesta a tierra

Los kits se entregarán pre armados, la instalación final se realizará en obra, ya que por razones de protección y seguridad de los componentes, no es posible transportar los equipos + cabinas, con todas las conexiones montadas. 

SE ACLARA QUE PARA QUE ESTA TAREA SEA LLEVADA A CABO SE DEBE ADJUDICAR EL SERVICIO DE ASISTENCIA STAR UP$t$, NULL, NULL, 2),
('P16.CAB2', 'P16', $t$CAB2$t$, $t$Sistema montado en estructura mas cabina para Equipo Simple con SBC 100 Lts.$t$, $t$Cabina metálica para Sistema Odorizador X1 - SBC 100
Su diseño permite que el operador no deba ingresar al habitáculo evitando así  emanaciones accidentales de vapores de odorante en caso de existir. 

Ventajas

o Se evita mal intención sobre las bombas Odorizadoras, entonces no se corre riesgos de aumento de odorante, logrando así una sobre odorización que perjudican la metalurgia de las Turbinas, en casos de Centrales Térmicas.
o Menor costo versus a una cabina de mampostería, casi un 40% menos. 
o Su diseño es que el operador no ingrese al recinto y opere el equipo desde el exterior, para eso cuenta con las puertas laterales, así se evita iluminación interna , se evita el extractor de aire forzado que en la  mayoría de las plantas hay que hacer una instalación eléctrica para el motor sabiendo que las plantas están en zonas remotas, por su tamaño  y su ventilación, solo se instala un extractor eólico  
 
Descripción General 

Aprobada por ENARSA y ENARGAS. Cabina armada en un gabinete IP54 (INTEMPERIE) metálica de construcción modular de las siguientes características:
Perfilaría en chapa galvanizada, espesor 2.1 mm (BWG  Nº  14)
Puerta construida en chapa galvanizada de 2,1mm de espesor con bisagras ocultas y una cerradura
Fondo, Lateral de chapa galvanizada espesor 1,6 mm con sus 4 lados plegados
Techo en chapa galvanizada 16 de 1,6 mm con caída a dos aguas
Cerradura a falleba de alta presión con cerradura tipo Yale
Puertas con dos trabas anti viento por puerta, con apertura máxima 90 grados.
Las llaves de todos los cierres serán de igual combinación
Rejillas de ventilación superiores e inferiores
Ventilación con extractor de aire 6" en techo, con filtro de carbono activo
Puesta a tierra de todas las puertas
Burlete de goma autoadhesivo protector del polvo y salpicaduras
Con cáncamos de izaje y sin piso.
Se proveerán las guías internas para que corra la zorra dentro de la cabina y el perfil ángulo de 2" para sujetar la estructura al hormigón.
Se proveerán las guías para la fijación del equipo Odorizador

2 RIELES EXTERNOS, para remover para el carro SBC al exterior – Longitud 2 metros
Características: UPN 10 con revestimiento Epoxi + Poliuretano.

Esquema de Pintura aplicable:
Tratamiento previo: Desengrasado - Fosfatizado ( Fosfato de Hierro ) - Pasivado
Pintura  poliester en polvo de acabado texturado, espesor 70 micrones exterior
Color Ral 7032 a confirmar

MEDIDAS EXTERNAS APROXIMADAS: 
Las medidas se confirmarán en etapa de Ingeniería de detalle posterior a la OC.
o Ancho: 1250 mm
o Largo: 2000 mm
o Alto: 2700 mm

• MODULO DE INTERCONEXION ODORIZADOR / CABINA, incluye los siguientes kits de montaje, entre equipo y cabina:
                                                                             
Kit de montaje de Tubing (Cabina / Equipo)                                    
o Tubo 1/4 (6.35) x 0.89 esp. AISI 316 s/costura                   
o Tubo 3/8 (9.52) x 0.89 esp. AISI 316 s/costura                                                  
o Conectores y pasachapas para instalación de tubing entre cabina y equipo       
o Accesorios de montaje de tubbing        
Kit de montaje eléctrico y de instrumentación   
o Cable mallado
o Cable armado 
o Caños, bandejas, grampas y conectores para instalación eléctrica interna y de instrumentos
o Goma aislante para la base y rieles de la cabina, para aislarla de la tierra.
o 2 orejas de puesta a tierra

Los kits se entregarán pre armados, la instalación final se realizará en obra, ya que por razones de protección y seguridad de los componentes, no es posible transportar los equipos + cabinas, con todas las conexiones montadas. 

SE ACLARA QUE PARA QUE ESTA TAREA SEA LLEVADA A CABO SE DEBE ADJUDICAR EL SERVICIO DE ASISTENCIA STAR UP$t$, NULL, NULL, 3),
('P16.CAB3', 'P16', $t$CAB3$t$, $t$Sistema montado en estructura mas cabina para Equipo Simple con SBC 450 Lts.$t$, $t$Cabina metálica para Sistema Odorizador X1 - SBC 450
Su diseño permite que el operador no deba ingresar al habitáculo evitando así  emanaciones accidentales de vapores de odorante en caso de existir. 

Ventajas

o Se evita mal intención sobre las bombas Odorizadoras, entonces no se corre riesgos de aumento de odorante, logrando así una sobre odorización que perjudican la metalurgia de las Turbinas, en casos de Centrales Térmicas.
o Menor costo versus a una cabina de mampostería, casi un 40% menos. 
o Su diseño es que el operador no ingrese al recinto y opere el equipo desde el exterior, para eso cuenta con las puertas laterales, así se evita iluminación interna , se evita el extractor de aire forzado que en la  mayoría de las plantas hay que hacer una instalación eléctrica para el motor sabiendo que las plantas están en zonas remotas, por su tamaño  y su ventilación, solo se instala un extractor eólico  
 
Descripción General 

Aprobada por ENARSA y ENARGAS. Cabina armada en un gabinete IP54 (INTEMPERIE) metálica de construcción modular de las siguientes características:
Perfilaría en chapa galvanizada, espesor 2.1 mm (BWG  Nº  14)
Puerta construida en chapa galvanizada de 2,1mm de espesor con bisagras ocultas y una cerradura
Fondo, Lateral de chapa galvanizada espesor 1,6 mm con sus 4 lados plegados
Techo en chapa galvanizada 16 de 1,6 mm con caída a dos aguas
Cerradura a falleba de alta presión con cerradura tipo Yale
Puertas con dos trabas anti viento por puerta, con apertura máxima 90 grados.
Las llaves de todos los cierres serán de igual combinación
Rejillas de ventilación superiores e inferiores
Ventilación con extractor de aire 6" en techo, con filtro de carbono activo
Puesta a tierra de todas las puertas
Burlete de goma autoadhesivo protector del polvo y salpicaduras
Con cáncamos de izaje y sin piso.
Se proveerán las guías internas para que corra la zorra dentro de la cabina y el perfil ángulo de 2" para sujetar la estructura al hormigón.
Se proveerán las guías para la fijación del equipo Odorizador

2 RIELES EXTERNOS, para remover para el carro SBC al exterior – Longitud 2 metros
Características: UPN 10 con revestimiento Epoxi + Poliuretano.

Esquema de Pintura aplicable:
Tratamiento previo: Desengrasado - Fosfatizado ( Fosfato de Hierro ) - Pasivado
Pintura  poliester en polvo de acabado texturado, espesor 70 micrones exterior
Color Ral 7032 a confirmar

MEDIDAS EXTERNAS APROXIMADAS: 
Las medidas se confirmarán en etapa de Ingeniería de detalle posterior a la OC.
o Ancho: 1500 mm
o Largo: 2500 mm
o Alto: 2700 mm

• MODULO DE INTERCONEXION ODORIZADOR / CABINA, incluye los siguientes kits de montaje, entre equipo y cabina:
                                                                             
Kit de montaje de Tubing (Cabina / Equipo)                                    
o Tubo 1/4 (6.35) x 0.89 esp. AISI 316 s/costura                   
o Tubo 3/8 (9.52) x 0.89 esp. AISI 316 s/costura                                                  
o Conectores y pasachapas para instalación de tubing entre cabina y equipo       
o Accesorios de montaje de tubbing        
Kit de montaje eléctrico y de instrumentación   
o Cable mallado
o Cable armado 
o Caños, bandejas, grampas y conectores para instalación eléctrica interna y de instrumentos
o Goma aislante para la base y rieles de la cabina, para aislarla de la tierra.
o 2 orejas de puesta a tierra

Los kits se entregarán pre armados, la instalación final se realizará en obra, ya que por razones de protección y seguridad de los componentes, no es posible transportar los equipos + cabinas, con todas las conexiones montadas. 

SE ACLARA QUE PARA QUE ESTA TAREA SEA LLEVADA A CABO SE DEBE ADJUDICAR EL SERVICIO DE ASISTENCIA STAR UP$t$, NULL, NULL, 4),
('P16.CAB4', 'P16', $t$CAB4$t$, $t$Sistema montado en estructura mas cabina para Equipo Dual con SBC 450 Lts.$t$, $t$Cabina metálica para Sistema Odorizador SOD - SBC 450
Su diseño permite que el operador no deba ingresar al habitáculo evitando así  emanaciones accidentales de vapores de odorante en caso de existir. 

Ventajas

o Se evita mal intención sobre las bombas Odorizadoras, entonces no se corre riesgos de aumento de odorante, logrando así una sobre odorización que perjudican la metalurgia de las Turbinas, en casos de Centrales Térmicas.
o Menor costo versus a una cabina de mampostería, casi un 40% menos. 
o Su diseño es que el operador no ingrese al recinto y opere el equipo desde el exterior, para eso cuenta con las puertas laterales, así se evita iluminación interna , se evita el extractor de aire forzado que en la  mayoría de las plantas hay que hacer una instalación eléctrica para el motor sabiendo que las plantas están en zonas remotas, por su tamaño  y su ventilación, solo se instala un extractor eólico  
 
Descripción General 

Aprobada por ENARSA y ENARGAS. Cabina armada en un gabinete IP54 (INTEMPERIE) metálica de construcción modular de las siguientes características:
Perfilaría en chapa galvanizada, espesor 2.1 mm (BWG  Nº  14)
Puerta construida en chapa galvanizada de 2,1mm de espesor con bisagras ocultas y una cerradura
Fondo, Lateral de chapa galvanizada espesor 1,6 mm con sus 4 lados plegados
Techo en chapa galvanizada 16 de 1,6 mm con caída a dos aguas
Cerradura a falleba de alta presión con cerradura tipo Yale
Puertas con dos trabas anti viento por puerta, con apertura máxima 90 grados.
Las llaves de todos los cierres serán de igual combinación
Rejillas de ventilación superiores e inferiores
Ventilación con extractor de aire 6" en techo, con filtro de carbono activo
Puesta a tierra de todas las puertas
Burlete de goma autoadhesivo protector del polvo y salpicaduras
Con cáncamos de izaje y sin piso.
Se proveerán las guías internas para que corra la zorra dentro de la cabina y el perfil ángulo de 2" para sujetar la estructura al hormigón.
Se proveerán las guías para la fijación del equipo Odorizador

2 RIELES EXTERNOS, para remover para el carro SBC al exterior – Longitud 2 metros
Características: UPN 10 con revestimiento Epoxi + Poliuretano.

Esquema de Pintura aplicable:
Tratamiento previo: Desengrasado - Fosfatizado ( Fosfato de Hierro ) - Pasivado
Pintura  poliester en polvo de acabado texturado, espesor 70 micrones exterior
Color Ral 7032 a confirmar

MEDIDAS EXTERNAS APROXIMADAS: 
Las medidas se confirmarán en etapa de Ingeniería de detalle posterior a la OC.
o Ancho: 2300 mm
o Largo: 3000 mm
o Alto: 2700 mm

• MODULO DE INTERCONEXION ODORIZADOR / CABINA, incluye los siguientes kits de montaje, entre equipo y cabina:
                                                                             
Kit de montaje de Tubing (Cabina / Equipo)                                    
o Tubo 1/4 (6.35) x 0.89 esp. AISI 316 s/costura                   
o Tubo 3/8 (9.52) x 0.89 esp. AISI 316 s/costura                                                  
o Conectores y pasachapas para instalación de tubing entre cabina y equipo       
o Accesorios de montaje de tubbing        
Kit de montaje eléctrico y de instrumentación   
o Cable mallado
o Cable armado 
o Caños, bandejas, grampas y conectores para instalación eléctrica interna y de instrumentos
o Goma aislante para la base y rieles de la cabina, para aislarla de la tierra.
o 2 orejas de puesta a tierra

Los kits se entregarán pre armados, la instalación final se realizará en obra, ya que por razones de protección y seguridad de los componentes, no es posible transportar los equipos + cabinas, con todas las conexiones montadas. 

SE ACLARA QUE PARA QUE ESTA TAREA SEA LLEVADA A CABO SE DEBE ADJUDICAR EL SERVICIO DE ASISTENCIA STAR UP$t$, NULL, NULL, 5),
('P16.CAB5', 'P16', $t$CAB5$t$, $t$Cabina metálica para Sistema Odorizador SOD - SBC 1100$t$, $t$Cabina metálica para Sistema Odorizador SOD - SBC 1100
Su diseño permite que el operador no deba ingresar al habitáculo evitando así  emanaciones accidentales de vapores de odorante en caso de existir. 

Ventajas

o Se evita mal intención sobre las bombas Odorizadoras, entonces no se corre riesgos de aumento de odorante, logrando así una sobre odorización que perjudican la metalurgia de las Turbinas, en casos de Centrales Térmicas.
o Menor costo versus a una cabina de mampostería, casi un 40% menos. 
o Su diseño es que el operador no ingrese al recinto y opere el equipo desde el exterior, para eso cuenta con las puertas laterales, así se evita iluminación interna , se evita el extractor de aire forzado que en la  mayoría de las plantas hay que hacer una instalación eléctrica para el motor sabiendo que las plantas están en zonas remotas, por su tamaño  y su ventilación, solo se instala un extractor eólico  
 
Descripción General 

Aprobada por ENARSA y ENARGAS. Cabina armada en un gabinete IP54 (INTEMPERIE) metálica de construcción modular de las siguientes características:
Perfilaría en chapa galvanizada, espesor 2.1 mm (BWG  Nº  14)
Puerta construida en chapa galvanizada de 2,1mm de espesor con bisagras ocultas y una cerradura
Fondo, Lateral de chapa galvanizada espesor 1,6 mm con sus 4 lados plegados
Techo en chapa galvanizada 16 de 1,6 mm con caída a dos aguas
Cerradura a falleba de alta presión con cerradura tipo Yale
Puertas con dos trabas anti viento por puerta, con apertura máxima 90 grados.
Las llaves de todos los cierres serán de igual combinación
Rejillas de ventilación superiores e inferiores
Ventilación con extractor de aire 6" en techo, con filtro de carbono activo
Puesta a tierra de todas las puertas
Burlete de goma autoadhesivo protector del polvo y salpicaduras
Con cáncamos de izaje y sin piso.
Se proveerán las guías internas para que corra la zorra dentro de la cabina y el perfil ángulo de 2" para sujetar la estructura al hormigón.
Se proveerán las guías para la fijación del equipo Odorizador

2 RIELES EXTERNOS, para remover para el carro SBC al exterior – Longitud 2 metros
Características: UPN 10 con revestimiento Epoxi + Poliuretano.

Esquema de Pintura aplicable:
Tratamiento previo: Desengrasado - Fosfatizado ( Fosfato de Hierro ) - Pasivado
Pintura  poliester en polvo de acabado texturado, espesor 70 micrones exterior
Color Ral 7032 a confirmar

MEDIDAS EXTERNAS APROXIMADAS: 
Las medidas se confirmarán en etapa de Ingeniería de detalle posterior a la OC.
o Ancho: 2300 mm
o Largo: 3300 mm
o Alto: 2700 mm

• MODULO DE INTERCONEXION ODORIZADOR / CABINA, incluye los siguientes kits de montaje, entre equipo y cabina:
                                                                             
Kit de montaje de Tubing (Cabina / Equipo)                                    
o Tubo 1/4 (6.35) x 0.89 esp. AISI 316 s/costura                   
o Tubo 3/8 (9.52) x 0.89 esp. AISI 316 s/costura                                                  
o Conectores y pasachapas para instalación de tubing entre cabina y equipo       
o Accesorios de montaje de tubbing        
Kit de montaje eléctrico y de instrumentación   
o Cable mallado
o Cable armado 
o Caños, bandejas, grampas y conectores para instalación eléctrica interna y de instrumentos
o Goma aislante para la base y rieles de la cabina, para aislarla de la tierra.
o 2 orejas de puesta a tierra

Los kits se entregarán pre armados, la instalación final se realizará en obra, ya que por razones de protección y seguridad de los componentes, no es posible transportar los equipos + cabinas, con todas las conexiones montadas. 

SE ACLARA QUE PARA QUE ESTA TAREA SEA LLEVADA A CABO SE DEBE ADJUDICAR EL SERVICIO DE ASISTENCIA STAR UP$t$, NULL, NULL, 6);

INSERT INTO nomenclador_regla (objetivo, tipo, posicion_id, codigos, nota) VALUES
('P3',       'no_si',   'P1',  '["SOS","SOS X1","SOD","SOM"]', 'En odorizadores dejar en blanco'),
('P9',       'solo_si', 'P8',  '[]',                           'Requiere tanque'),
('P10',      'solo_si', 'P8',  '[]',                           'Requiere tanque'),
('P9.NMV',   'solo_si', 'P8',  '["TQ50"]',                     'Solo aplica en tanques de 50 litros'),
('P15.VR',   'no_si',   'P3',  '["M3"]',                       'Para los módulos M1 y M2 únicamente'),
('P15.MME',  'solo_si', 'P6',  '["N"]',                        'Solo aplica en equipos neumáticos'),
('P15.SI',   'no_si',   'P5',  '["FL.150","FL.250"]',          'FL150 y FL250 ya tienen el sensor, no agregar'),
('P15.BC.S', 'solo_si', 'P1',  '["SOS","SOS X1","SOD","SOM"]', 'Solo para odorizadores');

-- bloque_resuelto.bloque_id referencia a bloque: un bloque por posición lleva el título al PDF.
INSERT INTO bloque (id, titulo, tipo_bloque, especial, orden_sugerido)
SELECT 'nom_' || id, etiqueta, 'especial', 'nomenclador', 100 + numero
FROM nomenclador_posicion;

ALTER TABLE plantilla_sistema ADD COLUMN usa_nomenclador bool NOT NULL DEFAULT false;

UPDATE plantilla_sistema
SET usa_nomenclador = true,
    formula_codigo_config = '{nomenclador}',
    formula_titulo = 'SISTEMA DE DOSIFICACIÓN {sistemaCodigo} {tanque.codigo}'
WHERE id = 'SQ';

-- Las posiciones del nomenclador reemplazan a estos ejes en la plantilla SQ.
DELETE FROM plantilla_eje
WHERE plantilla_id = 'SQ'
  AND eje_id NOT IN ('materialLinea', 'clasePresion', 'area', 'tablero');

UPDATE eje SET activo = false
WHERE id IN ('cantidadBombas','tanque','caudalimetro','moduloConfig','operacion','modoControl',
             'senalControl','suministroElectrico','indicadorNivel','valvulaTanque','valvulaSeguridad',
             'indicadorPresion','transmissorCaudal','montajeSistema','accesoriosEspeciales',
             'accesoriosAdicionales');

-- item_opcion guarda ahora ids del nomenclador (P1.SQS) y, en posiciones de selección
-- múltiple, varios separados por coma.
ALTER TABLE item_opcion DROP CONSTRAINT item_opcion_eje_id_fkey;
ALTER TABLE item_opcion DROP CONSTRAINT item_opcion_valor_eje_id_fkey;
ALTER TABLE item_opcion ALTER COLUMN valor_eje_id TYPE varchar(400);

DROP TABLE opcion_sistema;
