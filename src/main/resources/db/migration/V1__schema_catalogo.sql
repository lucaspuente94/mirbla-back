-- =============================================================================
-- V1__schema_catalogo.sql
-- Motor: PostgreSQL 16
-- Tablas del catálogo de productos: tipos de ítem, familias y modelos de bomba,
-- ejes de variación, bloques de descripción y plantillas de ítem.
-- Sin dependencias previas; corre desde cero.
-- =============================================================================

-- ---------------------------------------------------------------------------
-- 1. TIPO DE ÍTEM
--    Categoría comercial de primer nivel (sistemas, bombas, polímero, etc.)
-- ---------------------------------------------------------------------------
CREATE TABLE tipo_item (
    id          serial       PRIMARY KEY,
    nombre      varchar(100) NOT NULL,
    descripcion text,
    activo      bool         NOT NULL DEFAULT true,
    creado_at   timestamptz  NOT NULL DEFAULT now()
);

COMMENT ON TABLE  tipo_item              IS 'Categorías de alto nivel para agrupar plantillas de ítem (sistemas, bombas, etc.)';
COMMENT ON COLUMN tipo_item.nombre       IS 'Etiqueta visible en el selector del configurador';


-- ---------------------------------------------------------------------------
-- 2. FAMILIA DE BOMBA
--    Cada familia agrupa modelos con la misma tecnología constructiva.
-- ---------------------------------------------------------------------------
CREATE TABLE familia_bomba (
    id                  varchar(20)  PRIMARY KEY,   -- 'FA', 'BE2AP', 'SVM', 'BE5H'
    tipo_item_id        int          NOT NULL REFERENCES tipo_item(id),
    nombre              varchar(100) NOT NULL,
    parrafo_estandar    jsonb        NOT NULL DEFAULT '[]',  -- array de strings: descripción larga
    caracteristicas_fijas jsonb      NOT NULL DEFAULT '[]', -- array de strings: viñetas fijas
    esquema_pintura     jsonb        NOT NULL DEFAULT '[]',  -- array de {n,t}: viñetas de pintura
    motor_estandar      text,                               -- texto libre del motor por defecto
    norma               varchar(50),                        -- 'API 675' o null
    svg_key             varchar(50),                        -- clave para SVG inline en el PDF
    imagen_path         varchar(255),
    activo              bool         NOT NULL DEFAULT true
);

COMMENT ON TABLE  familia_bomba                   IS 'Familias de bomba dosificadora; cada familia comparte cabezal y tecnología';
COMMENT ON COLUMN familia_bomba.parrafo_estandar  IS 'Array JSON de strings; párrafos descriptivos de la familia para el PDF';
COMMENT ON COLUMN familia_bomba.esquema_pintura   IS 'Array JSON de {n:int, t:string}: viñetas del esquema de pintura';
COMMENT ON COLUMN familia_bomba.svg_key           IS 'Clave usada por el front para elegir el SVG de diagrama';


-- ---------------------------------------------------------------------------
-- 3. MODELO DE BOMBA
-- ---------------------------------------------------------------------------
CREATE TABLE modelo_bomba (
    id              varchar(30)     PRIMARY KEY,   -- 'FA 6', 'FA 12 AP', etc.
    familia_id      varchar(20)     NOT NULL REFERENCES familia_bomba(id),
    nombre          varchar(100)    NOT NULL,
    alta_presion    bool            NOT NULL DEFAULT false,
    dimensiones_mm  jsonb,                         -- {ancho, profundidad, alto} en mm
    peso_kg         numeric(8,2),
    potencia_motor_kw numeric(6,2),
    conexiones      jsonb,                         -- descripción libre de conexiones
    imagen_path     varchar(255),
    activo          bool            NOT NULL DEFAULT true
);

COMMENT ON TABLE  modelo_bomba            IS 'Modelos específicos dentro de una familia; cada uno tiene su tabla de desempeño';
COMMENT ON COLUMN modelo_bomba.alta_presion IS 'true: modelo AP; condiciona los cabezales disponibles en tabla_desempeno';


-- ---------------------------------------------------------------------------
-- 4. TABLA DE DESEMPEÑO
--    Una fila por combinación (modelo, golpes/min, cabezal).
-- ---------------------------------------------------------------------------
CREATE TABLE tabla_desempeno (
    id                  serial          PRIMARY KEY,
    modelo_id           varchar(30)     NOT NULL REFERENCES modelo_bomba(id) ON DELETE CASCADE,
    golpes_por_minuto   int             NOT NULL,
    cabezal_codigo      varchar(5)      NOT NULL,   -- 'S6' (AISI 316) o 'PV' (PVC)
    cabezal_descripcion varchar(100),
    caudal_min_lh       numeric(10,3)   NOT NULL,   -- l/h (unidad canónica)
    caudal_max_lh       numeric(10,3)   NOT NULL,   -- l/h
    presion_max_bar     numeric(8,2)    NOT NULL,   -- bar (unidad canónica)
    UNIQUE (modelo_id, golpes_por_minuto, cabezal_codigo)
);

COMMENT ON TABLE  tabla_desempeno                  IS 'Datos de desempeño por modelo/velocidad/cabezal; unidades canónicas l/h y bar';
COMMENT ON COLUMN tabla_desempeno.cabezal_codigo   IS '''S6'' = AISI 316, ''PV'' = PVC/polipropileno';
COMMENT ON COLUMN tabla_desempeno.caudal_min_lh    IS 'Caudal mínimo en litros por hora (unidad canónica interna)';
COMMENT ON COLUMN tabla_desempeno.caudal_max_lh    IS 'Caudal máximo en litros por hora';
COMMENT ON COLUMN tabla_desempeno.presion_max_bar  IS 'Presión máxima de trabajo en bar';

CREATE INDEX idx_tabla_desempeno_modelo ON tabla_desempeno(modelo_id);


-- ---------------------------------------------------------------------------
-- 5. EJE DE VARIACIÓN
--    Cada eje representa una dimensión de configuración del ítem
--    (material, área, tanque, etc.). El campo posicion_nomenclador mapea
--    con las 15 posiciones del Excel db.xlsm.
-- ---------------------------------------------------------------------------
CREATE TABLE eje (
    id                   varchar(50)  PRIMARY KEY,   -- camelCase: 'cantidadBombas', etc.
    nombre               varchar(100) NOT NULL,
    descripcion          text,
    requerido            bool         NOT NULL DEFAULT false,
    posicion_nomenclador smallint,                   -- 1-15 del Excel; null si no tiene posición
    valor_default_id     varchar(100),               -- FK a valor_eje (se cierra al final)
    activo               bool         NOT NULL DEFAULT true
);

COMMENT ON TABLE  eje                        IS 'Dimensiones de variación de un ítem; cada eje tiene un conjunto cerrado de valores';
COMMENT ON COLUMN eje.posicion_nomenclador   IS 'Posición 1-15 en el nomenclador del Excel db.xlsm; null para ejes sin posición';
COMMENT ON COLUMN eje.valor_default_id       IS 'FK a valor_eje: valor seleccionado por defecto para este eje';


-- ---------------------------------------------------------------------------
-- 6. VALOR DE EJE
--    id = '<eje_id>:<local_id>' para garantizar unicidad global y legibilidad.
-- ---------------------------------------------------------------------------
CREATE TABLE valor_eje (
    id              varchar(100)    PRIMARY KEY,   -- 'cantidadBombas:1', 'materialLinea:PP', etc.
    eje_id          varchar(50)     NOT NULL REFERENCES eje(id) ON DELETE CASCADE,
    etiqueta        varchar(200)    NOT NULL,       -- texto visible al vendedor
    codigo_corto    varchar(20),                    -- código compacto para nomenclador
    texto_comercial text,                           -- descripción larga del Excel / demo
    texto_draft     bool            NOT NULL DEFAULT false,  -- true si el texto tiene XXX pendientes
    sub_codigo      varchar(50),                    -- sub-código del Excel (B, F, TS6, etc.)
    orden           smallint        NOT NULL DEFAULT 0,
    activo          bool            NOT NULL DEFAULT true
);

COMMENT ON TABLE  valor_eje                IS 'Valores posibles de un eje de variación; id compuesto eje_id:local_id';
COMMENT ON COLUMN valor_eje.texto_draft    IS 'true cuando el texto_comercial proviene del Excel y contiene marcas XXX pendientes de revisión';
COMMENT ON COLUMN valor_eje.sub_codigo     IS 'Sub-código del nomenclador Excel (ej. ''TS6'', ''B'', ''FE'')';

-- FK circular: eje.valor_default_id → valor_eje
ALTER TABLE eje
    ADD CONSTRAINT fk_eje_valor_default
    FOREIGN KEY (valor_default_id) REFERENCES valor_eje(id);

CREATE INDEX idx_valor_eje_eje ON valor_eje(eje_id);


-- ---------------------------------------------------------------------------
-- 7. BLOQUE DE DESCRIPCIÓN
--    Unidad reutilizable de texto en el documento técnico.
-- ---------------------------------------------------------------------------
CREATE TABLE bloque (
    id              varchar(50)     PRIMARY KEY,   -- camelCase: 'bomba', 'lineaSuccion', etc.
    titulo          varchar(200)    NOT NULL,
    tipo_bloque     varchar(20)     NOT NULL DEFAULT 'parrafo',  -- 'parrafo','tabla','imagen','titulo','especial'
    especial        varchar(30),                   -- 'familia': bloque generado dinámicamente por familia
    orden_sugerido  smallint,                      -- orden sugerido dentro de un ítem (referencia)
    activo          bool            NOT NULL DEFAULT true,
    CONSTRAINT chk_bloque_tipo CHECK (tipo_bloque IN ('parrafo','tabla','imagen','titulo','especial'))
);

COMMENT ON TABLE  bloque            IS 'Biblioteca de bloques de descripción reutilizables; cada bloque tiene variantes condicionales';
COMMENT ON COLUMN bloque.especial   IS '''familia'': bloque cuyo contenido se genera dinámicamente a partir de los datos de la familia_bomba';


-- ---------------------------------------------------------------------------
-- 8. VARIANTE DE BLOQUE
--    Cada variante tiene una condición ({eje_id: valor_local_id}) que la activa.
--    La primera variante cuya condición matchea gana; sin condición = default.
-- ---------------------------------------------------------------------------
CREATE TABLE variante_bloque (
    id                  serial      PRIMARY KEY,
    bloque_id           varchar(50) NOT NULL REFERENCES bloque(id) ON DELETE CASCADE,
    condicion           jsonb       NOT NULL DEFAULT '{}',  -- {eje_id: valor_local_id, ...}
    parrafos            jsonb       NOT NULL DEFAULT '[]',  -- array de strings
    bullets             jsonb       NOT NULL DEFAULT '[]',  -- array de {n:int, t:string, flags?:[]}
    omitir              bool        NOT NULL DEFAULT false, -- true: bloque excluido si esta variante gana
    flag_a_confirmar    bool        NOT NULL DEFAULT false,
    flag_nota_importante bool       NOT NULL DEFAULT false,
    flag_desvio         bool        NOT NULL DEFAULT false,
    orden               smallint    NOT NULL DEFAULT 0
);

COMMENT ON TABLE  variante_bloque             IS 'Versiones condicionales de un bloque; la condición usa {eje_id: valor_local_id}';
COMMENT ON COLUMN variante_bloque.condicion   IS 'JSON de condición: {eje_id: valor_local_id}; {} = variante default (sin condición)';
COMMENT ON COLUMN variante_bloque.parrafos    IS 'Array JSON de strings: párrafos del bloque';
COMMENT ON COLUMN variante_bloque.bullets     IS 'Array JSON de {n:int, t:string, flags?:string[]}: viñetas del bloque';
COMMENT ON COLUMN variante_bloque.omitir      IS 'Si true, este bloque se excluye del documento cuando esta variante aplica';
COMMENT ON COLUMN variante_bloque.orden       IS 'Orden de evaluación dentro del bloque; la primera variante que matchea gana';

CREATE INDEX idx_variante_bloque_bloque ON variante_bloque(bloque_id);
CREATE INDEX idx_variante_bloque_condicion ON variante_bloque USING GIN (condicion);


-- ---------------------------------------------------------------------------
-- 9. PLANTILLA DE SISTEMA (ítem)
--    Define qué ejes, bloques y familias aplican a un tipo de ítem del catálogo.
-- ---------------------------------------------------------------------------
CREATE TABLE plantilla_sistema (
    id                      varchar(30)     PRIMARY KEY,   -- 'SQ', 'BOMBA', 'DPC', etc.
    tipo_item_id            int             NOT NULL REFERENCES tipo_item(id),
    nombre                  varchar(150)    NOT NULL,
    descripcion             text,
    requiere_bomba          bool            NOT NULL DEFAULT false,
    svg_key                 varchar(50),
    formula_titulo          text,           -- con placeholders: {sistemaCodigo}, {bomba}, etc.
    formula_codigo_config   text,           -- fórmula para generar el código de configuración
    formula_intro           text,           -- fórmula para el párrafo introductorio del ítem
    campos_adicionales      jsonb           NOT NULL DEFAULT '{}',  -- datos fijos: ancho/prof/alto/peso/presion
    soporta_equipos         bool            NOT NULL DEFAULT false,
    activo                  bool            NOT NULL DEFAULT true
);

COMMENT ON TABLE  plantilla_sistema                    IS 'Plantillas de ítem del catálogo; define la estructura técnica de cada tipo de producto';
COMMENT ON COLUMN plantilla_sistema.formula_titulo     IS 'Plantilla de texto con placeholders {sistemaCodigo}, {bomba}, etc. para el título del ítem';
COMMENT ON COLUMN plantilla_sistema.formula_codigo_config IS 'Fórmula para armar el código de configuración del ítem (nomenclador)';
COMMENT ON COLUMN plantilla_sistema.campos_adicionales IS 'Datos fijos del ítem: {ancho, profundidad, alto, peso, presionSuccionBar}';
COMMENT ON COLUMN plantilla_sistema.soporta_equipos    IS 'true: el ítem puede incluir una lista de equipos (tags) que cubre';


-- ---------------------------------------------------------------------------
-- 10. PLANTILLA ↔ FAMILIA  (relación N:N)
-- ---------------------------------------------------------------------------
CREATE TABLE plantilla_familia (
    plantilla_id    varchar(30) NOT NULL REFERENCES plantilla_sistema(id) ON DELETE CASCADE,
    familia_id      varchar(20) NOT NULL REFERENCES familia_bomba(id) ON DELETE CASCADE,
    PRIMARY KEY (plantilla_id, familia_id)
);

COMMENT ON TABLE plantilla_familia IS 'Familias de bomba habilitadas para cada plantilla que requiere bomba';


-- ---------------------------------------------------------------------------
-- 11. PLANTILLA ↔ EJE  (ejes que aplican a cada plantilla, con default)
-- ---------------------------------------------------------------------------
CREATE TABLE plantilla_eje (
    plantilla_id        varchar(30)     NOT NULL REFERENCES plantilla_sistema(id) ON DELETE CASCADE,
    eje_id              varchar(50)     NOT NULL REFERENCES eje(id) ON DELETE CASCADE,
    default_valor_id    varchar(100)    REFERENCES valor_eje(id),   -- nullable
    orden               smallint        NOT NULL DEFAULT 0,
    PRIMARY KEY (plantilla_id, eje_id)
);

COMMENT ON TABLE  plantilla_eje                IS 'Ejes de variación que aplican a cada plantilla, con su valor default específico';
COMMENT ON COLUMN plantilla_eje.default_valor_id IS 'Valor preseleccionado para este eje en esta plantilla; puede sobreescribirse por ítem';


-- ---------------------------------------------------------------------------
-- 12. PLANTILLA ↔ BLOQUE  (bloques que componen cada plantilla, en orden)
-- ---------------------------------------------------------------------------
CREATE TABLE plantilla_bloque (
    plantilla_id        varchar(30)     NOT NULL REFERENCES plantilla_sistema(id) ON DELETE CASCADE,
    bloque_id           varchar(50)     NOT NULL REFERENCES bloque(id) ON DELETE CASCADE,
    orden               smallint        NOT NULL,
    incluido_default    bool            NOT NULL DEFAULT true,
    PRIMARY KEY (plantilla_id, bloque_id)
);

COMMENT ON TABLE  plantilla_bloque                  IS 'Bloques que componen cada plantilla, con su posición y si están activos por defecto';
COMMENT ON COLUMN plantilla_bloque.orden            IS 'Posición del bloque dentro del documento del ítem (1 = primero)';
COMMENT ON COLUMN plantilla_bloque.incluido_default IS 'Si false, el bloque existe en la plantilla pero no se incluye automáticamente';
