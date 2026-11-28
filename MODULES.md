# Cotizador Mirbla — Backend: módulos BE-03, BE-05, BE-09

Referencia de los tres módulos nuevos. Complementa el README raíz con detalles de endpoints, variables de entorno, decisiones no obvias y cómo correr/testear.

---

## Módulo BE-03 — Admin catálogo (`ar.mirbla.cotizador.admin.catalogo`)

### Qué hace

CRUD completo del árbol del catálogo:

```
TipoItem → FamiliaBomba → ModeloBomba → TablaDesempeno
Eje → ValorEje
Bloque → VarianteBloque
PlantillaSistema ← PlantillaFamilia / PlantillaEje / PlantillaBloque
```

Todos los endpoints requieren `ROLE_ADMIN`. Las eliminaciones son **lógicas** (soft-delete via `activo=false`) salvo:
- Filas de `tabla_desempeno`: borrado físico.
- Variantes de bloque: borrado físico.
- Relaciones plantilla-familia / eje / bloque: borrado físico.

Intentar eliminar una entidad referenciada devuelve `409 Conflict`.

### Endpoints

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/api/v1/admin/catalogo/tipos` | Crear tipo de ítem |
| PUT | `/api/v1/admin/catalogo/tipos/{id}` | Actualizar |
| DELETE | `/api/v1/admin/catalogo/tipos/{id}` | Soft-delete (409 si tiene plantillas) |
| POST | `/api/v1/admin/catalogo/familias` | Crear familia |
| PUT/DELETE | `/api/v1/admin/catalogo/familias/{id}` | Actualizar / soft-delete |
| POST | `/api/v1/admin/catalogo/modelos` | Crear modelo |
| PUT/DELETE | `/api/v1/admin/catalogo/modelos/{id}` | Actualizar / soft-delete |
| POST | `/api/v1/admin/catalogo/modelos/{id}/desempeno/import` | Importar CSV |
| POST | `/api/v1/admin/catalogo/ejes` | Crear eje |
| PUT/DELETE | `/api/v1/admin/catalogo/ejes/{id}` | Actualizar / soft-delete |
| POST | `/api/v1/admin/catalogo/ejes/{ejeId}/valores` | Crear valor de eje |
| PUT/DELETE | `/api/v1/admin/catalogo/ejes/{ejeId}/valores/{id}` | Actualizar / soft-delete |
| POST | `/api/v1/admin/catalogo/bloques` | Crear bloque |
| PUT/DELETE | `/api/v1/admin/catalogo/bloques/{id}` | Actualizar / soft-delete |
| POST | `/api/v1/admin/catalogo/bloques/{id}/variantes` | Agregar variante |
| PUT/DELETE | `/api/v1/admin/catalogo/bloques/{id}/variantes/{vid}` | Actualizar / eliminar |
| POST | `/api/v1/admin/catalogo/plantillas` | Crear plantilla |
| PUT/DELETE | `/api/v1/admin/catalogo/plantillas/{id}` | Actualizar / soft-delete |
| POST/DELETE | `/api/v1/admin/catalogo/plantillas/{id}/familias/{fId}` | Asociar / quitar familia |
| POST | `/api/v1/admin/catalogo/plantillas/{id}/ejes` | Asociar eje (body: `ejeId`, `orden`, `defaultValorId`) |
| DELETE | `/api/v1/admin/catalogo/plantillas/{id}/ejes/{ejeId}` | Quitar eje |
| POST | `/api/v1/admin/catalogo/plantillas/{id}/bloques` | Asociar bloque (body: `bloqueId`, `orden`, `incluidoDefault`) |
| DELETE | `/api/v1/admin/catalogo/plantillas/{id}/bloques/{bId}` | Quitar bloque |

#### Importar CSV de desempeño

```
POST /api/v1/admin/catalogo/modelos/{modeloId}/desempeno/import
Content-Type: multipart/form-data
Campo: file

Cabecera del CSV (obligatoria):
golpes,cabezal,cabezal_descripcion,caudal_min,caudal_max,presion_max

Respuesta 200: {"filasImportadas": N}
```

Las filas existentes del modelo **no se borran**; las nuevas se acumulan.

#### Variante de bloque — campos `condicion`, `parrafos`, `bullets`

- `condicion`: JSON object `{"eje_id": "valor_id", ...}`. Validado con Jackson antes de persistir; JSON inválido → 400.
- `parrafos`: JSON array de strings. Columna `NOT NULL DEFAULT '[]'`. Si el DTO no envía este campo, se conserva el default `"[]"`.
- `bullets`: JSON array de objetos `{n, t, flags?}`. Mismo comportamiento que `parrafos`.

---

## Módulo BE-05 — API cotización técnica (`ar.mirbla.cotizador.cotizacion`)

### Qué hace

Gestiona el ciclo de vida completo de una cotización:

1. **Crear**: `nueva` / `basada_en` (copia con nueva referencia) / `nueva_revision` (misma referencia, revisión +1).
2. **Encabezado**: actualizar campos descriptivos (cliente, proyecto, unidades, etc.).
3. **Ítems**: agregar, actualizar, eliminar, reordenar; cada cambio re-resuelve con el motor.
4. **Bloques**: actualizar `incluido` y `detalle_puntual` sin re-resolver el texto.
5. **Notas**: reemplazar la lista completa de notas de la cotización.
6. **Transiciones**: `borrador_tecnico` → `pendiente_precio` (enviar a comercial); `en_revision` → `pendiente_precio` (reenviar).

### Guard granular

Editar una cotización requiere ser el `creado_por` o tener `ROLE_ADMIN`. Se lanza `403` si no cumple ninguna condición. La verificación se realiza en el servicio, no en el controller.

### Endpoints

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/api/v1/cotizaciones` | Listar paginado (filtros: `estado`, `tecnicoId`, `clienteId`, `q`, `page`, `size`) |
| GET | `/api/v1/cotizaciones/{id}` | Detalle completo |
| POST | `/api/v1/cotizaciones` | Crear cotización |
| PUT | `/api/v1/cotizaciones/{id}/encabezado` | Actualizar encabezado |
| POST | `/api/v1/cotizaciones/{id}/items` | Agregar ítem |
| PUT | `/api/v1/cotizaciones/{id}/items/{itemId}` | Actualizar ítem |
| DELETE | `/api/v1/cotizaciones/{id}/items/{itemId}` | Eliminar ítem |
| PUT | `/api/v1/cotizaciones/{id}/items/orden` | Reordenar ítems (body: `itemIds: [...]`) |
| PUT | `/api/v1/cotizaciones/{id}/items/{itemId}/bloques` | Actualizar bloques resueltos |
| PUT | `/api/v1/cotizaciones/{id}/notas` | Reemplazar notas |
| POST | `/api/v1/cotizaciones/{id}/enviar-comercial` | Transición → `pendiente_precio` |
| POST | `/api/v1/cotizaciones/{id}/reenviar` | Re-transición desde `en_revision` |

#### Formato de respuesta paginada

```json
{
  "content": [...],
  "totalElements": 42,
  "totalPages": 3,
  "page": 0,
  "size": 20
}
```

Spring no serializa `page` y `size` en su `Page` por defecto; se usa `PageDto<T>` como wrapper.

#### Referencia interna

Generada al crear: iniciales de la razón social del cliente (hasta 6 caracteres) + fecha en formato `ddMMyy`. Ejemplo: `SACDE211126`. Las revisiones posteriores conservan la misma referencia.

#### Native query + Pageable

`CotizacionRepository.buscarConFiltros` es una native query con `ORDER BY c.actualizado_at DESC` embebido. No se debe pasar `Sort` en el `Pageable` porque Spring Data mapea los nombres de campo Java (`actualizadoAt`) en la cláusula, que no coinciden con la columna SQL.

---

## Módulo BE-09 — Admin usuarios, clientes y parametrías (`ar.mirbla.cotizador.admin`)

### Qué hace

- **Usuarios**: alta con contraseña temporal aleatoria (12 chars, UUID truncado), cambio de rol, soft-delete.
- **Clientes y clientes finales**: CRUD; soft-delete con guarda de conflicto si tiene cotizaciones asociadas.
- **Contactos**: CRUD anidado bajo cliente; borrado físico.
- **Parametrías**: upsert clave-valor con auditoría de modificador y timestamp.
- **Notas de biblioteca**: CRUD con validación de tipo (`aclaracion` | `desvio`), soft-delete.
- **Auditoría**: consulta del log append-only con filtros opcionales por cotización, usuario e intervalo de fecha.

### Endpoints

| Método | Ruta | Roles permitidos |
|--------|------|-----------------|
| GET | `/api/v1/admin/usuarios` | ADMIN |
| POST | `/api/v1/admin/usuarios` | ADMIN |
| PUT | `/api/v1/admin/usuarios/{id}/rol` | ADMIN |
| POST | `/api/v1/admin/usuarios/{id}/deshabilitar` | ADMIN |
| GET | `/api/v1/admin/clientes` | ADMIN, TECNICO, COMERCIAL |
| GET | `/api/v1/admin/clientes/{id}` | ADMIN, TECNICO, COMERCIAL |
| POST | `/api/v1/admin/clientes` | ADMIN, TECNICO |
| PUT | `/api/v1/admin/clientes/{id}` | ADMIN, TECNICO |
| POST | `/api/v1/admin/clientes/{id}/deshabilitar` | ADMIN |
| GET/POST | `/api/v1/admin/clientes/{id}/contactos` | ADMIN, TECNICO (GET también COMERCIAL) |
| PUT/DELETE | `/api/v1/admin/clientes/{cId}/contactos/{id}` | ADMIN, TECNICO |
| GET/POST | `/api/v1/admin/clientes-finales` | ADMIN, TECNICO (GET también COMERCIAL) |
| PUT | `/api/v1/admin/clientes-finales/{id}` | ADMIN, TECNICO |
| POST | `/api/v1/admin/clientes-finales/{id}/deshabilitar` | ADMIN |
| GET | `/api/v1/admin/parametrias` | ADMIN |
| GET | `/api/v1/admin/parametrias/{clave}` | todos los autenticados |
| PUT | `/api/v1/admin/parametrias/{clave}` | ADMIN |
| GET/POST | `/api/v1/admin/notas-biblioteca` | ADMIN |
| PUT | `/api/v1/admin/notas-biblioteca/{id}` | ADMIN |
| POST | `/api/v1/admin/notas-biblioteca/{id}/deshabilitar` | ADMIN |
| GET | `/api/v1/admin/auditoria` | ADMIN |

#### Crear usuario — contraseña temporal

El campo `passwordTemporal: true` en el `UsuarioResumenDto` indica que el usuario debe cambiar su contraseña en el primer login. La contraseña generada **no se devuelve** en la respuesta — debe comunicarse por otro canal.

---

## Variables de entorno relevantes

Todas en `application-prod.yml` referenciadas via `${VAR}` (sin defaults en producción):

| Variable | Descripción |
|----------|-------------|
| `SPRING_DATASOURCE_URL` | JDBC URL de PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | Usuario de BD |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de BD |
| `JWT_SECRET` | Secreto HMAC para tokens JWT |
| `SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE` | Tamaño máximo de CSV (default dev: `5MB`) |

---

## Cómo correr los tests

```bash
# Suite completa
./mvnw test

# Solo los tres módulos nuevos
./mvnw test -Dtest="AdminCatalogoControllerTest,CotizacionControllerTest,AdminControllerTest"

# Un test específico
./mvnw test -Dtest="AdminCatalogoControllerTest#crearVariante_condicionJsonValida_retorna201"
```

Requisito: PostgreSQL corriendo con la base de datos y usuario configurados en `application-test.yml` (o las variables de entorno equivalentes). Las migraciones Flyway se ejecutan automáticamente al arrancar el contexto de test.

---

## Decisiones de diseño no obvias

| Decisión | Razón |
|----------|-------|
| `@JdbcTypeCode(SqlTypes.JSON)` en columnas `jsonb` | Sin esta anotación Hibernate envía `String` a Postgres que espera `jsonb`, resultando en error de tipo. |
| Defaults Java en `VarianteBloque.parrafos/bullets/condicion` | `NOT NULL DEFAULT '[]'` en la BD no aplica cuando Hibernate envía `null` explícito. El default Java garantiza que las inserciones sin esos campos usen el valor correcto. |
| `aplicarDatosVariante` no sobreescribe con `null` | El DTO puede omitir `parrafos`/`bullets`; sobreescribir con `null` violaría la restricción NOT NULL. |
| `Principal` en lugar de `@AuthenticationPrincipal UserDetails` | `JwtAuthFilter` registra un `String` (email) como principal, no un `UserDetails`. Usar `UserDetails` resulta en NPE en runtime. |
| Native query + ORDER BY embebido en `buscarConFiltros` | Spring Data traduce los nombres de Sort usando nombres de campo Java, que difieren de los nombres de columna SQL (`actualizadoAt` vs `actualizado_at`). |
| `PageDto<T>` wrapper | La serialización de `Page<T>` de Spring no incluye los campos `page` y `size`; el frontend necesita ambos. |
| Soft-delete en lugar de borrado físico | Preserva la integridad referencial histórica. Cotizaciones generadas no se ven afectadas por cambios de catálogo posteriores. |
