-- =============================================================================
-- V2__schema_sistema_cotizacion.sql
-- Motor: PostgreSQL 16
-- Tablas de sistema (usuarios, parametrías) y del flujo de cotización
-- (clientes, cotizaciones, ítems, bloques resueltos, oferta comercial, auditoría).
-- Requiere V1 aplicado previamente.
-- =============================================================================


-- ---------------------------------------------------------------------------
-- 1. USUARIO
-- ---------------------------------------------------------------------------
CREATE TABLE usuario (
    id                  serial          PRIMARY KEY,
    nombre              varchar(100)    NOT NULL,
    email               varchar(200)    NOT NULL UNIQUE,
    password_hash       varchar(255)    NOT NULL,
    rol                 varchar(20)     NOT NULL,
    activo              bool            NOT NULL DEFAULT true,
    password_temporal   bool            NOT NULL DEFAULT false,  -- true: forzar cambio en próximo login
    creado_at           timestamptz     NOT NULL DEFAULT now(),
    actualizado_at      timestamptz     NOT NULL DEFAULT now(),
    CONSTRAINT chk_usuario_rol CHECK (rol IN ('ADMIN','TECNICO','COMERCIAL'))
);

COMMENT ON TABLE  usuario                    IS 'Usuarios internos del sistema; autenticación JWT propia';
COMMENT ON COLUMN usuario.password_temporal  IS 'Si true, el sistema fuerza el cambio de contraseña en el próximo login';
COMMENT ON COLUMN usuario.rol                IS 'ADMIN | TECNICO | COMERCIAL; controla permisos de acceso';


-- ---------------------------------------------------------------------------
-- 2. REFRESH TOKEN REVOCADO
--    Revocación explícita de tokens JWT (blocklist por jti).
-- ---------------------------------------------------------------------------
CREATE TABLE refresh_token_revocado (
    jti             uuid            PRIMARY KEY,
    usuario_id      int             NOT NULL REFERENCES usuario(id),
    revocado_at     timestamptz     NOT NULL DEFAULT now()
);

COMMENT ON TABLE refresh_token_revocado IS 'Blocklist de JWT por jti; los tokens aquí listados son inválidos independientemente de su expiración';

CREATE INDEX idx_rtr_usuario ON refresh_token_revocado(usuario_id);


-- ---------------------------------------------------------------------------
-- 3. PARAMETRÍA
--    Tabla de configuración del sistema: ciudad, moneda, textos legales, etc.
-- ---------------------------------------------------------------------------
CREATE TABLE parametria (
    clave           varchar(100)    PRIMARY KEY,
    valor           text            NOT NULL,
    descripcion     varchar(255),
    actualizado_at  timestamptz     NOT NULL DEFAULT now(),
    actualizado_por int             REFERENCES usuario(id)
);

COMMENT ON TABLE  parametria                IS 'Configuración clave-valor del sistema: defaults de ciudad, moneda, textos legales, etc.';
COMMENT ON COLUMN parametria.clave          IS 'Identificador único de la parametría (ej. ''ciudad'', ''garantia_estandar'')';
COMMENT ON COLUMN parametria.actualizado_por IS 'Usuario que realizó el último cambio; nullable (puede editarse en seed sin usuario)';


-- ---------------------------------------------------------------------------
-- 4. PARÁMETRO DE PROCESO
--    Catálogo de las condiciones de operación que el vendedor carga por cotización.
-- ---------------------------------------------------------------------------
CREATE TABLE parametro_proceso (
    id          serial          PRIMARY KEY,
    nombre      varchar(150)    NOT NULL,
    unidad_canonica varchar(30),          -- 'l/h', 'bar', 'kg/m³', '°C', etc.
    descripcion varchar(255),
    orden       smallint        NOT NULL DEFAULT 0
);

COMMENT ON TABLE  parametro_proceso              IS 'Catálogo de parámetros de proceso (condiciones de operación); valores en unidades canónicas';
COMMENT ON COLUMN parametro_proceso.unidad_canonica IS 'Unidad de almacenamiento interno: l/h, bar, kg/m³, °C; null para texto libre';


-- ---------------------------------------------------------------------------
-- 5. NOTA DE BIBLIOTECA
--    Texto reutilizable para cláusulas de aclaración o desvío.
-- ---------------------------------------------------------------------------
CREATE TABLE nota_biblioteca (
    id      serial          PRIMARY KEY,
    titulo  varchar(200)    NOT NULL,
    texto   text            NOT NULL,
    tipo    varchar(20),
    activo  bool            NOT NULL DEFAULT true,
    CONSTRAINT chk_nota_tipo CHECK (tipo IN ('aclaracion','desvio') OR tipo IS NULL)
);

COMMENT ON TABLE  nota_biblioteca       IS 'Biblioteca de textos predefinidos para notas de aclaración o desvíos técnicos';
COMMENT ON COLUMN nota_biblioteca.tipo  IS '''aclaracion'': nota informativa; ''desvio'': desviación formal al pliego del cliente';


-- ---------------------------------------------------------------------------
-- 6. CLIENTE y CLIENTE FINAL
--    Son entidades separadas: cliente = empresa que compra a Mirbla;
--    cliente_final = empresa propietaria del proceso (puede ser distinta).
-- ---------------------------------------------------------------------------
CREATE TABLE cliente (
    id              serial          PRIMARY KEY,
    razon_social    varchar(200)    NOT NULL,
    cuit            varchar(20),
    email           varchar(200),
    telefono        varchar(50),
    ciudad          varchar(100),
    direccion       text,
    activo          bool            NOT NULL DEFAULT true
);

COMMENT ON TABLE  cliente       IS 'Empresa que contrata a Mirbla (emite la orden de compra)';
COMMENT ON COLUMN cliente.cuit  IS 'CUIT argentino; sin validación de formato en BD';

CREATE TABLE cliente_final (
    id              serial          PRIMARY KEY,
    razon_social    varchar(200)    NOT NULL,
    cuit            varchar(20),
    email           varchar(200),
    telefono        varchar(50),
    ciudad          varchar(100),
    direccion       text,
    activo          bool            NOT NULL DEFAULT true
);

COMMENT ON TABLE cliente_final IS 'Empresa propietaria del proceso/instalación; puede diferir del cliente que compra';


-- ---------------------------------------------------------------------------
-- 7. CONTACTO
--    Persona de contacto dentro de un cliente.
-- ---------------------------------------------------------------------------
CREATE TABLE contacto (
    id          serial          PRIMARY KEY,
    cliente_id  int             NOT NULL REFERENCES cliente(id),
    nombre      varchar(150)    NOT NULL,
    email       varchar(200),
    telefono    varchar(50),
    cargo       varchar(100)
);

COMMENT ON TABLE contacto IS 'Persona de contacto en un cliente; se adjunta a la cotización para el encabezado del PDF';

CREATE INDEX idx_contacto_cliente ON contacto(cliente_id);


-- ---------------------------------------------------------------------------
-- 8. COTIZACIÓN
--    Documento central del flujo; recorre un workflow de estados.
-- ---------------------------------------------------------------------------
CREATE TABLE cotizacion (
    id                          serial          PRIMARY KEY,
    referencia_interna          varchar(50),    -- número interno Mirbla
    pr_numero                   varchar(50),    -- número de PR del cliente
    revision                    smallint        NOT NULL DEFAULT 1,
    fecha                       date            NOT NULL DEFAULT CURRENT_DATE,
    ciudad                      varchar(100),
    estado                      varchar(40)     NOT NULL DEFAULT 'borrador_tecnico',
    tipo_propuesta              varchar(20)     NOT NULL DEFAULT 'firme',
    alcance                     varchar(30)     NOT NULL DEFAULT 'solo_tecnica',
    creado_por                  int             NOT NULL REFERENCES usuario(id),
    asignado_a                  int             REFERENCES usuario(id),
    cliente_id                  int             REFERENCES cliente(id),
    cliente_final_id            int             REFERENCES cliente_final(id),
    contacto_id                 int             REFERENCES contacto(id),
    proyecto                    varchar(200),
    intro_generada              text,           -- párrafo introductorio generado automáticamente
    texto_puente_generado       text,           -- texto puente entre condiciones e ítems
    garantia_incluida           bool            NOT NULL DEFAULT true,
    garantia_manual             bool            NOT NULL DEFAULT false,  -- true: el usuario editó la garantía
    unidad_presion              varchar(10)     NOT NULL DEFAULT 'bar',
    unidad_caudal               varchar(10)     NOT NULL DEFAULT 'lh',
    motivo_devolucion           text,           -- motivo de devolución al estado anterior
    snapshot_generado_at        timestamptz,    -- momento en que se generó el PDF final
    creado_at                   timestamptz     NOT NULL DEFAULT now(),
    actualizado_at              timestamptz     NOT NULL DEFAULT now(),
    CONSTRAINT chk_cot_estado CHECK (estado IN (
        'borrador_tecnico','pendiente_precio','en_proceso_comercial',
        'en_revision','lista_para_generar','generada'
    )),
    CONSTRAINT chk_cot_propuesta CHECK (tipo_propuesta IN ('firme','budget')),
    CONSTRAINT chk_cot_alcance   CHECK (alcance IN ('solo_tecnica','tecnica_y_comercial')),
    CONSTRAINT chk_cot_unidad_p  CHECK (unidad_presion IN ('bar','psi','kgcm2')),
    CONSTRAINT chk_cot_unidad_c  CHECK (unidad_caudal IN ('lh','ld','m3h'))
);

COMMENT ON TABLE  cotizacion                      IS 'Documento central del flujo de ventas; contiene encabezado, condiciones, ítems y oferta comercial';
COMMENT ON COLUMN cotizacion.estado               IS 'Estado del workflow: borrador_tecnico → pendiente_precio → en_proceso_comercial → en_revision → lista_para_generar → generada';
COMMENT ON COLUMN cotizacion.garantia_manual      IS 'true cuando el usuario modificó manualmente el texto de garantía; impide que el sistema la pise';
COMMENT ON COLUMN cotizacion.snapshot_generado_at IS 'Fecha/hora en que se tomó el snapshot del catálogo para el PDF; null mientras está en borrador';
COMMENT ON COLUMN cotizacion.texto_puente_generado IS 'Párrafo generado automáticamente entre las condiciones de proceso y la lista de ítems';

CREATE INDEX idx_cotizacion_creado_por  ON cotizacion(creado_por);
CREATE INDEX idx_cotizacion_cliente     ON cotizacion(cliente_id);
CREATE INDEX idx_cotizacion_estado      ON cotizacion(estado);


-- ---------------------------------------------------------------------------
-- 9. CONDICIÓN DE COTIZACIÓN
--    Valores de los parámetros de proceso cargados por el vendedor.
-- ---------------------------------------------------------------------------
CREATE TABLE cotizacion_condicion (
    id              serial      PRIMARY KEY,
    cotizacion_id   int         NOT NULL REFERENCES cotizacion(id) ON DELETE CASCADE,
    parametro_id    int         NOT NULL REFERENCES parametro_proceso(id),
    valor_numerico  numeric,    -- para parámetros numéricos en unidad canónica
    observacion     varchar(300),
    orden           smallint    NOT NULL DEFAULT 0
);

COMMENT ON TABLE  cotizacion_condicion              IS 'Condiciones de operación de una cotización (caudal, presión, temperatura, etc.)';
COMMENT ON COLUMN cotizacion_condicion.valor_numerico IS 'Valor numérico en unidad canónica; null si el parámetro es de texto';

CREATE INDEX idx_cot_condicion_cotizacion ON cotizacion_condicion(cotizacion_id);


-- ---------------------------------------------------------------------------
-- 10. NOTA DE COTIZACIÓN
--     Notas de aclaración y desvíos adjuntos a la cotización.
-- ---------------------------------------------------------------------------
CREATE TABLE cotizacion_nota (
    id                  serial      PRIMARY KEY,
    cotizacion_id       int         NOT NULL REFERENCES cotizacion(id) ON DELETE CASCADE,
    tipo                varchar(20),
    origen              varchar(20),
    nota_biblioteca_id  int         REFERENCES nota_biblioteca(id),
    texto               text        NOT NULL,
    orden               smallint    NOT NULL DEFAULT 0,
    CONSTRAINT chk_cot_nota_tipo   CHECK (tipo   IN ('aclaracion','desvio') OR tipo IS NULL),
    CONSTRAINT chk_cot_nota_origen CHECK (origen IN ('biblioteca','especifica') OR origen IS NULL)
);

COMMENT ON TABLE  cotizacion_nota                 IS 'Notas de aclaración o desvío adjuntas a la cotización';
COMMENT ON COLUMN cotizacion_nota.origen          IS '''biblioteca'': copiada de nota_biblioteca; ''especifica'': escrita ad-hoc para esta cotización';
COMMENT ON COLUMN cotizacion_nota.nota_biblioteca_id IS 'Referencia a la nota de origen; null para notas específicas';

CREATE INDEX idx_cot_nota_cotizacion ON cotizacion_nota(cotizacion_id);


-- ---------------------------------------------------------------------------
-- 11. ÍTEM
--     Cada línea de la cotización: un producto o servicio específico.
-- ---------------------------------------------------------------------------
CREATE TABLE item (
    id                              serial          PRIMARY KEY,
    cotizacion_id                   int             NOT NULL REFERENCES cotizacion(id) ON DELETE CASCADE,
    orden                           smallint        NOT NULL,
    numero_display                  varchar(20),    -- '1', '1A', '1 (Opcional)', etc.
    relacion                        varchar(20)     NOT NULL DEFAULT 'principal',
    item_padre_id                   int             REFERENCES item(id),  -- para alternativas/opcionales
    plantilla_id                    varchar(30)     REFERENCES plantilla_sistema(id),
    cantidad                        smallint        NOT NULL DEFAULT 1,
    tag                             varchar(100),   -- tag de ingeniería del equipo
    detalle_puntual                 varchar(300),   -- único texto libre del vendedor
    codigo_configuracion_generado   varchar(200),   -- código del nomenclador generado
    bomba_familia_id                varchar(20)     REFERENCES familia_bomba(id),
    bomba_modelo_id                 varchar(30)     REFERENCES modelo_bomba(id),
    bomba_golpes                    int,
    bomba_cabezal_codigo            varchar(5),     -- 'S6' o 'PV'
    creado_at                       timestamptz     NOT NULL DEFAULT now(),
    CONSTRAINT chk_item_relacion CHECK (relacion IN ('principal','alternativa_de','opcional','adicional','deduccion','servicio'))
);

COMMENT ON TABLE  item                             IS 'Líneas del documento de cotización; cada ítem corresponde a un producto o servicio del catálogo';
COMMENT ON COLUMN item.relacion                    IS 'Rol del ítem: principal, alternativa_de (ítem padre), opcional, adicional, deduccion, servicio';
COMMENT ON COLUMN item.detalle_puntual             IS 'Único campo de texto libre del vendedor; máx. 300 caracteres; aparece bajo el ítem en el PDF';
COMMENT ON COLUMN item.codigo_configuracion_generado IS 'Código de nomenclador generado al resolver el ítem con sus opciones seleccionadas';

CREATE INDEX idx_item_cotizacion ON item(cotizacion_id);
CREATE INDEX idx_item_padre     ON item(item_padre_id) WHERE item_padre_id IS NOT NULL;


-- ---------------------------------------------------------------------------
-- 12. OPCIÓN DE ÍTEM
--     Valor seleccionado para cada eje de la plantilla en un ítem concreto.
-- ---------------------------------------------------------------------------
CREATE TABLE item_opcion (
    id              serial      PRIMARY KEY,
    item_id         int         NOT NULL REFERENCES item(id) ON DELETE CASCADE,
    eje_id          varchar(50) NOT NULL REFERENCES eje(id),
    valor_eje_id    varchar(100) NOT NULL REFERENCES valor_eje(id),
    UNIQUE (item_id, eje_id)
);

COMMENT ON TABLE  item_opcion IS 'Opciones seleccionadas para cada eje de variación de un ítem; una fila por eje configurado';

CREATE INDEX idx_item_opcion_item ON item_opcion(item_id);


-- ---------------------------------------------------------------------------
-- 13. BLOQUE RESUELTO
--     Snapshot del bloque evaluado para un ítem; se guarda al generar el PDF.
-- ---------------------------------------------------------------------------
CREATE TABLE bloque_resuelto (
    id              serial          PRIMARY KEY,
    item_id         int             NOT NULL REFERENCES item(id) ON DELETE CASCADE,
    bloque_id       varchar(50)     NOT NULL REFERENCES bloque(id),
    orden           smallint        NOT NULL,
    incluido        bool            NOT NULL DEFAULT true,
    texto_resuelto  text,           -- HTML/texto con placeholders ya reemplazados
    detalle_puntual varchar(300),   -- nota específica de este bloque para este ítem
    flags           jsonb           NOT NULL DEFAULT '{}',  -- {confirmar: bool, importante: bool, desvio: bool}
    snapshot_at     timestamptz     -- momento del snapshot
);

COMMENT ON TABLE  bloque_resuelto              IS 'Snapshot del bloque evaluado para un ítem; persiste el texto definitivo al generar el PDF';
COMMENT ON COLUMN bloque_resuelto.texto_resuelto IS 'Texto del bloque con todos los placeholders ya reemplazados por sus valores reales';
COMMENT ON COLUMN bloque_resuelto.flags         IS 'Flags del bloque resuelto: {confirmar: bool, importante: bool, desvio: bool}';
COMMENT ON COLUMN bloque_resuelto.snapshot_at   IS 'Fecha/hora del snapshot; null mientras el ítem no fue procesado para PDF';

CREATE INDEX idx_bloque_resuelto_item ON bloque_resuelto(item_id);


-- ---------------------------------------------------------------------------
-- 14. OFERTA COMERCIAL
--     Sección comercial de la cotización (precios, condiciones, plazos).
--     Relación 1:1 con cotizacion (UNIQUE en cotizacion_id).
-- ---------------------------------------------------------------------------
CREATE TABLE oferta_comercial (
    id                      serial          PRIMARY KEY,
    cotizacion_id           int             NOT NULL UNIQUE REFERENCES cotizacion(id),
    moneda                  char(3)         NOT NULL DEFAULT 'USD',
    iva_pct                 numeric(5,2)    NOT NULL DEFAULT 21,
    forma_pago              text,
    plazo_entrega_dias      int,
    lugar_entrega           varchar(200),
    validez_dias            int,
    condiciones_generales   text,
    leyenda_oc              text,           -- texto para el campo "descripción de OC"
    nota_comercial          text,
    creado_at               timestamptz     NOT NULL DEFAULT now(),
    actualizado_at          timestamptz     NOT NULL DEFAULT now()
);

COMMENT ON TABLE  oferta_comercial                IS 'Condiciones comerciales de la cotización: moneda, IVA, pagos, plazo, lugar de entrega';
COMMENT ON COLUMN oferta_comercial.leyenda_oc     IS 'Texto que el cliente debe usar en la descripción de la orden de compra';
COMMENT ON COLUMN oferta_comercial.plazo_entrega_dias IS 'Días hábiles de plazo de entrega desde recepción de OC';


-- ---------------------------------------------------------------------------
-- 15. PRECIO POR ÍTEM
-- ---------------------------------------------------------------------------
CREATE TABLE precio_item (
    id                      serial      PRIMARY KEY,
    oferta_comercial_id     int         NOT NULL REFERENCES oferta_comercial(id) ON DELETE CASCADE,
    item_id                 int         NOT NULL REFERENCES item(id),
    precio_unitario         numeric(14,2),
    incluido_en_total       bool        NOT NULL DEFAULT true,
    UNIQUE (oferta_comercial_id, item_id)
);

COMMENT ON TABLE  precio_item                    IS 'Precio unitario por ítem dentro de la oferta comercial';
COMMENT ON COLUMN precio_item.incluido_en_total  IS 'false: el precio existe pero no suma al total (ej. deducción presentada como referencia)';

CREATE INDEX idx_precio_item_oferta ON precio_item(oferta_comercial_id);


-- ---------------------------------------------------------------------------
-- 16. AUDITORÍA
--     Registro inmutable de eventos sobre una cotización.
-- ---------------------------------------------------------------------------
CREATE TABLE auditoria (
    id              serial          PRIMARY KEY,
    cotizacion_id   int             NOT NULL REFERENCES cotizacion(id),
    usuario_id      int             REFERENCES usuario(id),
    evento          varchar(100)    NOT NULL,   -- 'cambio_estado', 'generacion_pdf', etc.
    estado_anterior varchar(40),
    estado_nuevo    varchar(40),
    detalle         jsonb,                      -- datos adicionales del evento
    creado_at       timestamptz     NOT NULL DEFAULT now()
);

COMMENT ON TABLE  auditoria             IS 'Log inmutable de eventos sobre cotizaciones; registra cambios de estado y acciones relevantes';
COMMENT ON COLUMN auditoria.evento      IS 'Tipo de evento: cambio_estado, generacion_pdf, asignacion, devolucion, etc.';
COMMENT ON COLUMN auditoria.detalle     IS 'Datos extra del evento en JSON (ej. motivo de devolución, campos modificados)';

CREATE INDEX idx_auditoria_cotizacion ON auditoria(cotizacion_id);
CREATE INDEX idx_auditoria_usuario    ON auditoria(usuario_id) WHERE usuario_id IS NOT NULL;
